package net.micode.notes.ai.tool;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.TextNote;

import java.util.ArrayList;
import java.util.List;

public class NoteTool {
    private static final String TAG = "NoteTool";

    /**
     * Create a new note with optional folder assignment.
     *
     * @param context    Android Context
     * @param title      Note title (can be null, will be part of content or snippet)
     * @param content    Note content
     * @param folderName Target folder name (can be null, defaults to root)
     * @return The URI of the created note, or null if failed.
     */
    public static String createNote(Context context, String title, String content, String folderName) {
        long folderId = Notes.ID_ROOT_FOLDER;
        if (!TextUtils.isEmpty(folderName)) {
            // Handle root folder aliases
            if (isRootFolderAlias(folderName)) {
                folderId = Notes.ID_ROOT_FOLDER;
            } else {
                folderId = getFolderIdByName(context, folderName);
                if (folderId == -1) {
                    // Create folder if it doesn't exist
                    folderId = createFolder(context, folderName);
                }
            }
        }

        ContentValues values = new ContentValues();
        values.put(NoteColumns.TYPE, Notes.TYPE_NOTE);
        values.put(NoteColumns.PARENT_ID, folderId);
        
        // Use snippet for preview/title equivalent if title isn't separate in this DB schema version
        // The current schema uses SNIPPET for the note list display
        String snippet = content;
        if (snippet.length() > 60) {
            snippet = snippet.substring(0, 60);
        }
        values.put(NoteColumns.SNIPPET, snippet);
        
        long now = System.currentTimeMillis();
        values.put(NoteColumns.CREATED_DATE, now);
        values.put(NoteColumns.MODIFIED_DATE, now);

        Uri noteUri = context.getContentResolver().insert(Notes.CONTENT_NOTE_URI, values);
        
        if (noteUri != null) {
            long noteId = ContentUris.parseId(noteUri);
            // Insert the actual content into the DATA table
            if (!TextUtils.isEmpty(content)) {
                ContentValues dataValues = new ContentValues();
                dataValues.put(DataColumns.NOTE_ID, noteId);
                dataValues.put(DataColumns.MIME_TYPE, TextNote.CONTENT_ITEM_TYPE);
                dataValues.put(DataColumns.CONTENT, content);
                dataValues.put(DataColumns.CREATED_DATE, now);
                dataValues.put(DataColumns.MODIFIED_DATE, now);
                // Default mode
                dataValues.put(TextNote.MODE, 0); 
                
                context.getContentResolver().insert(Notes.CONTENT_DATA_URI, dataValues);
            }
            return "Note created successfully in folder: " + (TextUtils.isEmpty(folderName) ? "Root" : folderName);
        }
        return "Failed to create note.";
    }

    private static boolean isRootFolderAlias(String name) {
        if (TextUtils.isEmpty(name)) return true;
        name = name.trim().toLowerCase();
        return name.equals("主文件夹") || name.equals("根目录") || name.equals("root") || name.equals("default") || name.equals("默认");
    }

    public static class NoteSource {
        public long id;
        public String snippet;
        public String content;

        public NoteSource(long id, String snippet, String content) {
            this.id = id;
            this.snippet = snippet;
            this.content = content;
        }
    }

    /**
     * Search notes for RAG context.
     * @param context Android Context
     * @param query Search query
     * @return List of matching note sources (Top 3 or recent 10 as fallback)
     */
    public static List<NoteSource> searchNotes(Context context, String query) {
        int MAX_RESULTS = 3;
        int FALLBACK_RESULTS = 10;
        List<NoteSource> results = new ArrayList<>();
        if (TextUtils.isEmpty(query)) return results;

        // 1. Try exact match first
        String selection = DataColumns.CONTENT + " LIKE ?";
        String[] selectionArgs = new String[]{"%" + query + "%"};
        
        Cursor cursor = context.getContentResolver().query(
                Notes.CONTENT_DATA_URI,
                new String[]{DataColumns.NOTE_ID, DataColumns.CONTENT},
                selection,
                selectionArgs,
                DataColumns.MODIFIED_DATE + " DESC LIMIT " + MAX_RESULTS
        );

        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    long noteId = cursor.getLong(0);
                    String content = cursor.getString(1);
                    addResult(results, noteId, content);
                }
            } finally {
                cursor.close();
            }
        }
        
        // 2. If few results, try segmentation using BreakIterator
        if (results.size() < MAX_RESULTS) {
            List<String> keywords = new ArrayList<>();
            java.text.BreakIterator iterator = java.text.BreakIterator.getWordInstance(java.util.Locale.getDefault());
            iterator.setText(query);
            int start = iterator.first();
            for (int end = iterator.next(); end != java.text.BreakIterator.DONE; start = end, end = iterator.next()) {
                String word = query.substring(start, end);
                if (word.trim().length() > 1 || word.matches("[a-zA-Z0-9]+")) {
                    keywords.add(word);
                }
            }

            if (!keywords.isEmpty()) {
                String existingIds = "";
                if (!results.isEmpty()) {
                    StringBuilder idSb = new StringBuilder();
                    for (NoteSource ns : results) {
                        if (idSb.length() > 0) idSb.append(",");
                        idSb.append(ns.id);
                    }
                    existingIds = " AND " + DataColumns.NOTE_ID + " NOT IN (" + idSb.toString() + ")";
                }
                
                // Strategy A: Try AND (All keywords must exist)
                if (keywords.size() > 1) {
                    StringBuilder sbAnd = new StringBuilder();
                    List<String> argsAnd = new ArrayList<>();
                    boolean first = true;
                    for (String kw : keywords) {
                        if (!first) sbAnd.append(" AND ");
                        sbAnd.append(DataColumns.CONTENT).append(" LIKE ?");
                        argsAnd.add("%" + kw + "%");
                        first = false;
                    }
                    
                    Cursor andCursor = context.getContentResolver().query(
                            Notes.CONTENT_DATA_URI,
                            new String[]{DataColumns.NOTE_ID, DataColumns.CONTENT},
                            "(" + sbAnd.toString() + ")" + existingIds,
                            argsAnd.toArray(new String[0]),
                            DataColumns.MODIFIED_DATE + " DESC LIMIT " + (MAX_RESULTS - results.size())
                    );
                    
                    if (andCursor != null) {
                        try {
                            while (andCursor.moveToNext()) {
                                long noteId = andCursor.getLong(0);
                                String content = andCursor.getString(1);
                                addResult(results, noteId, content);
                                existingIds += " AND " + DataColumns.NOTE_ID + " <> " + noteId; 
                            }
                        } finally {
                            andCursor.close();
                        }
                    }
                }
                
                // Strategy B: Try OR (Any keyword)
                if (results.size() < MAX_RESULTS) {
                    StringBuilder sbOr = new StringBuilder();
                    List<String> argsOr = new ArrayList<>();
                    boolean first = true;
                    for (String kw : keywords) {
                        if (!first) sbOr.append(" OR ");
                        sbOr.append(DataColumns.CONTENT).append(" LIKE ?");
                        argsOr.add("%" + kw + "%");
                        first = false;
                    }
                    
                    Cursor orCursor = context.getContentResolver().query(
                            Notes.CONTENT_DATA_URI,
                            new String[]{DataColumns.NOTE_ID, DataColumns.CONTENT},
                            "(" + sbOr.toString() + ")" + existingIds,
                            argsOr.toArray(new String[0]),
                            DataColumns.MODIFIED_DATE + " DESC LIMIT " + (MAX_RESULTS - results.size())
                    );
                    
                    if (orCursor != null) {
                        try {
                            while (orCursor.moveToNext()) {
                                long noteId = orCursor.getLong(0);
                                String content = orCursor.getString(1);
                                addResult(results, noteId, content);
                            }
                        } finally {
                            orCursor.close();
                        }
                    }
                }
            }
        }

        // 3. Fallback: If still no results, take the 10 most recently modified notes
        if (results.isEmpty()) {
            Cursor fallbackCursor = context.getContentResolver().query(
                    Notes.CONTENT_DATA_URI,
                    new String[]{DataColumns.NOTE_ID, DataColumns.CONTENT},
                    null,
                    null,
                    DataColumns.MODIFIED_DATE + " DESC LIMIT " + FALLBACK_RESULTS
            );

            if (fallbackCursor != null) {
                try {
                    while (fallbackCursor.moveToNext()) {
                        long noteId = fallbackCursor.getLong(0);
                        String content = fallbackCursor.getString(1);
                        addResult(results, noteId, content);
                    }
                } finally {
                    fallbackCursor.close();
                }
            }
        }
        
        return results;
    }

    private static void addResult(List<NoteSource> results, long noteId, String content) {
        if (!TextUtils.isEmpty(content)) {
            String snippet = content.length() > 20 ? content.substring(0, 20) + "..." : content;
            if (content.length() > 500) {
                content = content.substring(0, 500) + "...";
            }
            results.add(new NoteSource(noteId, snippet, content));
        }
    }

    /**
     * Delete empty notes in root folder or specific folder.
     */
    public static String deleteEmptyNotes(Context context) {
        // Query all text notes
        String selection = DataColumns.MIME_TYPE + "=?";
        String[] selectionArgs = new String[]{TextNote.CONTENT_ITEM_TYPE};
        
        Cursor cursor = context.getContentResolver().query(
                Notes.CONTENT_DATA_URI,
                new String[]{DataColumns.ID, DataColumns.NOTE_ID, DataColumns.CONTENT},
                selection,
                selectionArgs,
                null
        );

        int count = 0;
        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    long dataId = cursor.getLong(0);
                    long noteId = cursor.getLong(1);
                    String content = cursor.getString(2);
                    
                    if (TextUtils.isEmpty(content) || content.trim().isEmpty()) {
                        // Delete the note (which cascades to data)
                        // But wait, we should check if it's in TRASH? 
                        // The delete operation in provider handles system folders check.
                        // We need to delete via CONTENT_NOTE_URI with ID.
                        context.getContentResolver().delete(
                                ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, noteId),
                                null, null
                        );
                        count++;
                    }
                }
            } finally {
                cursor.close();
            }
        }
        
        // Also check notes that have no data at all (orphan notes)
        // This requires a more complex query or assumed covered by normal usage.
        // For simplicity, we stick to empty content check.
        
        return "Deleted " + count + " empty notes.";
    }

    /**
     * Create a new folder.
     *
     * @param context    Android Context
     * @param folderName Folder name
     * @return The ID of the created folder.
     */
    public static long createFolder(Context context, String folderName) {
        ContentValues values = new ContentValues();
        values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
        values.put(NoteColumns.PARENT_ID, Notes.ID_ROOT_FOLDER);
        values.put(NoteColumns.SNIPPET, folderName);
        
        long now = System.currentTimeMillis();
        values.put(NoteColumns.CREATED_DATE, now);
        values.put(NoteColumns.MODIFIED_DATE, now);
        
        Uri uri = context.getContentResolver().insert(Notes.CONTENT_NOTE_URI, values);
        if (uri != null) {
            return ContentUris.parseId(uri);
        }
        return -1;
    }

    /**
     * Get folder ID by name.
     */
    public static long getFolderIdByName(Context context, String folderName) {
        Cursor cursor = context.getContentResolver().query(
                Notes.CONTENT_NOTE_URI,
                new String[]{NoteColumns.ID},
                NoteColumns.TYPE + "=? AND " + NoteColumns.SNIPPET + "=?",
                new String[]{String.valueOf(Notes.TYPE_FOLDER), folderName},
                null
        );

        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    return cursor.getLong(0);
                }
            } finally {
                cursor.close();
            }
        }
        return -1;
    }

    /**
     * Get list of all folder names.
     */
    public static List<String> getFolderList(Context context) {
        List<String> folders = new ArrayList<>();
        Cursor cursor = context.getContentResolver().query(
                Notes.CONTENT_NOTE_URI,
                new String[]{NoteColumns.SNIPPET},
                NoteColumns.TYPE + "=?",
                new String[]{String.valueOf(Notes.TYPE_FOLDER)},
                null
        );

        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    folders.add(cursor.getString(0));
                }
            } finally {
                cursor.close();
            }
        }
        return folders;
    }
}
