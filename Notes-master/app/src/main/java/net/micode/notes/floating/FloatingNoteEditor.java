/*
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.micode.notes.floating;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.tool.DataUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 悬浮窗便签编辑器实现
 * 实现NoteEditor接口，处理悬浮窗中的便签编辑逻辑
 * 重用现有DataUtils和NotesProvider进行数据操作
 */
public class FloatingNoteEditor implements NoteEditor {
    private static final String TAG = "FloatingNoteEditor";
    
    // 上下文
    private Context context;
    
    // 内容解析器
    private ContentResolver contentResolver;
    
    // 数据工具
    private DataUtils dataUtils;
    
    // 当前编辑的便签数据
    private long currentNoteId = 0;
    private String currentTitle = "";
    private String currentContent = "";
    private boolean isContentModified = false;
    
    // 监听器列表
    private final List<ContentChangeListener> contentChangeListeners = new ArrayList<>();
    private final List<SaveListener> saveListeners = new ArrayList<>();
    
    // 后台执行器
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    
    // 主线程Handler
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    
    /**
     * 构造函数
     */
    public FloatingNoteEditor(Context context) {
        this.context = context.getApplicationContext();
        this.contentResolver = context.getContentResolver();
        this.dataUtils = new DataUtils();
    }
    
    @Override
    public boolean loadNote(long noteId) {
        Log.i(TAG, "加载便签: " + noteId);
        
        // 重置当前状态
        resetState();
        
        if (noteId == 0) {
            // 新建便签
            currentNoteId = 0;
            currentTitle = "";
            currentContent = "";
            isContentModified = false;
            return true;
        }
        
        // 加载现有便签
        try {
            // 查询便签基本信息
            Uri noteUri = Uri.withAppendedPath(Notes.CONTENT_NOTE_URI, String.valueOf(noteId));
            String[] noteProjection = new String[] {
                    NoteColumns.ID,
                    NoteColumns.TITLE,
                    NoteColumns.SNIPPET
            };
            
            Cursor noteCursor = null;
            try {
                noteCursor = contentResolver.query(noteUri, noteProjection, null, null, null);
                
                if (noteCursor != null && noteCursor.moveToFirst()) {
                    currentNoteId = noteCursor.getLong(noteCursor.getColumnIndexOrThrow(NoteColumns.ID));
                    currentTitle = noteCursor.getString(noteCursor.getColumnIndexOrThrow(NoteColumns.TITLE));
                    
                    // 如果标题为空，使用摘要作为标题
                    if (currentTitle == null || currentTitle.isEmpty()) {
                        currentTitle = noteCursor.getString(noteCursor.getColumnIndexOrThrow(NoteColumns.SNIPPET));
                    }
                } else {
                    return false;
                }
            } finally {
                if (noteCursor != null) {
                    noteCursor.close();
                }
            }
            
            // 查询便签内容
            Uri dataUri = Notes.CONTENT_DATA_URI;
            String[] dataProjection = new String[] {
                    DataColumns.CONTENT
            };
            String selection = DataColumns.NOTE_ID + "=? AND " + DataColumns.MIME_TYPE + "=?";
            String[] selectionArgs = new String[] {
                    String.valueOf(noteId),
                    Notes.DataConstants.NOTE
            };
            
            Cursor dataCursor = null;
            try {
                dataCursor = contentResolver.query(dataUri, dataProjection, selection, selectionArgs, null);
                
                if (dataCursor != null && dataCursor.moveToFirst()) {
                    currentContent = dataCursor.getString(dataCursor.getColumnIndexOrThrow(DataColumns.CONTENT));
                }
            } finally {
                if (dataCursor != null) {
                    dataCursor.close();
                }
            }
            
            isContentModified = false;
            Log.i(TAG, "加载便签成功: " + currentNoteId + ", 标题: " + currentTitle);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "加载便签失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    @Override
    public boolean saveNote(SyncStrategy syncStrategy) {
        if (!isModified()) {
            Log.i(TAG, "内容未修改，无需保存");
            return true;
        }
        
        notifySaveStarted();
        
        // 保存操作在后台执行
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                boolean success = false;
                long savedNoteId = currentNoteId;
                
                try {
                    if (currentNoteId == 0) {
                        // 新建便签
                        savedNoteId = createNewNote();
                    } else {
                        // 更新现有便签
                        success = updateExistingNote();
                    }
                    
                    if (success) {
                        resetModifiedStatus();
                        notifySaveCompleted(true, savedNoteId);
                        notifyDataChanged(savedNoteId);
                    } else {
                        notifySaveFailed("保存失败");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "保存便签异常: " + e.getMessage());
                    notifySaveFailed(e.getMessage());
                }
            }
        });
        
        return true;
    }
    
    /**
     * 创建新便签
     */
    private long createNewNote() {
        Log.i(TAG, "创建新便签: " + currentTitle);
        
        // 使用现有的DataUtils创建便签
        try {
            // 1. 首先创建NOTE表记录
            android.content.ContentValues noteValues = new android.content.ContentValues();
            noteValues.put(NoteColumns.TITLE, currentTitle);
            noteValues.put(NoteColumns.SNIPPET, currentTitle); // 使用标题作为摘要
            noteValues.put(NoteColumns.TYPE, Notes.TYPE_NOTE);
            noteValues.put(NoteColumns.PARENT_ID, Notes.ID_ROOT_FOLDER);
            noteValues.put(NoteColumns.CREATED_DATE, System.currentTimeMillis());
            noteValues.put(NoteColumns.MODIFIED_DATE, System.currentTimeMillis());
            noteValues.put(NoteColumns.LOCAL_MODIFIED, 1);
            
            // 插入便签基本信息
            Uri insertedUri = contentResolver.insert(Notes.CONTENT_NOTE_URI, noteValues);
            if (insertedUri == null) {
                return 0;
            }
            
            long noteId = Long.parseLong(insertedUri.getLastPathSegment());
            
            // 2. 然后创建DATA表记录，存储实际内容
            android.content.ContentValues dataValues = new android.content.ContentValues();
            dataValues.put(DataColumns.NOTE_ID, noteId);
            dataValues.put(DataColumns.MIME_TYPE, Notes.DataConstants.NOTE);
            dataValues.put(DataColumns.CONTENT, currentContent);
            dataValues.put(DataColumns.CREATED_DATE, System.currentTimeMillis());
            dataValues.put(DataColumns.MODIFIED_DATE, System.currentTimeMillis());
            
            // 插入便签内容
            Uri dataInsertedUri = contentResolver.insert(Notes.CONTENT_DATA_URI, dataValues);
            if (dataInsertedUri == null) {
                // 如果插入内容失败，删除刚才创建的便签
                contentResolver.delete(insertedUri, null, null);
                return 0;
            }
            
            currentNoteId = noteId;
            Log.i(TAG, "创建便签成功: " + noteId);
            return noteId;
        } catch (Exception e) {
            Log.e(TAG, "创建便签失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return 0;
    }
    
    /**
     * 更新现有便签
     */
    private boolean updateExistingNote() {
        Log.i(TAG, "更新便签: " + currentNoteId);
        
        try {
            // 1. 更新NOTE表记录（标题和摘要）
            android.content.ContentValues noteValues = new android.content.ContentValues();
            noteValues.put(NoteColumns.TITLE, currentTitle);
            noteValues.put(NoteColumns.SNIPPET, currentTitle); // 更新摘要
            noteValues.put(NoteColumns.MODIFIED_DATE, System.currentTimeMillis());
            noteValues.put(NoteColumns.LOCAL_MODIFIED, 1);
            
            // 更新便签基本信息
            Uri noteUri = Uri.withAppendedPath(Notes.CONTENT_NOTE_URI, String.valueOf(currentNoteId));
            int noteUpdated = contentResolver.update(noteUri, noteValues, null, null);
            
            if (noteUpdated == 0) {
                return false;
            }
            
            // 2. 更新DATA表记录（内容）
            android.content.ContentValues dataValues = new android.content.ContentValues();
            dataValues.put(DataColumns.CONTENT, currentContent);
            dataValues.put(DataColumns.MODIFIED_DATE, System.currentTimeMillis());
            
            // 更新便签内容
            Uri dataUri = Notes.CONTENT_DATA_URI;
            String selection = DataColumns.NOTE_ID + "=? AND " + DataColumns.MIME_TYPE + "=?";
            String[] selectionArgs = new String[] {
                    String.valueOf(currentNoteId),
                    Notes.DataConstants.NOTE
            };
            
            int dataUpdated = contentResolver.update(dataUri, dataValues, selection, selectionArgs);
            
            // 如果DATA表记录不存在，插入一条新记录
            if (dataUpdated == 0) {
                dataValues.put(DataColumns.NOTE_ID, currentNoteId);
                dataValues.put(DataColumns.MIME_TYPE, Notes.DataConstants.NOTE);
                dataValues.put(DataColumns.CREATED_DATE, System.currentTimeMillis());
                
                Uri insertedUri = contentResolver.insert(dataUri, dataValues);
                if (insertedUri == null) {
                    return false;
                }
            }
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "更新便签失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    @Override
    public String getTitle() {
        return currentTitle;
    }
    
    @Override
    public void setTitle(String title) {
        if (title == null) {
            title = "";
        }
        
        if (!title.equals(currentTitle)) {
            currentTitle = title;
            isContentModified = true;
            notifyTitleChanged();
        }
    }
    
    @Override
    public String getContent() {
        return currentContent;
    }
    
    @Override
    public void setContent(String content) {
        if (content == null) {
            content = "";
        }
        
        if (!content.equals(currentContent)) {
            currentContent = content;
            isContentModified = true;
            notifyContentChanged();
        }
    }
    
    @Override
    public long getCurrentNoteId() {
        return currentNoteId;
    }
    
    @Override
    public boolean isModified() {
        return isContentModified;
    }
    
    @Override
    public void resetModifiedStatus() {
        isContentModified = false;
    }
    
    @Override
    public void registerContentChangeListener(ContentChangeListener listener) {
        if (!contentChangeListeners.contains(listener)) {
            contentChangeListeners.add(listener);
        }
    }
    
    @Override
    public void unregisterContentChangeListener(ContentChangeListener listener) {
        contentChangeListeners.remove(listener);
    }
    
    @Override
    public void registerSaveListener(SaveListener listener) {
        if (!saveListeners.contains(listener)) {
            saveListeners.add(listener);
        }
    }
    
    @Override
    public void unregisterSaveListener(SaveListener listener) {
        saveListeners.remove(listener);
    }
    
    @Override
    public void close() {
        // 关闭资源
        executorService.shutdown();
        
        // 清空监听器
        contentChangeListeners.clear();
        saveListeners.clear();
        
        // 重置状态
        resetState();
    }
    
    /**
     * 重置编辑器状态
     */
    private void resetState() {
        currentNoteId = 0;
        currentTitle = "";
        currentContent = "";
        isContentModified = false;
    }
    
    /**
     * 通知标题变化
     */
    private void notifyTitleChanged() {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                for (ContentChangeListener listener : contentChangeListeners) {
                    try {
                        listener.onTitleChanged(FloatingNoteEditor.this);
                    } catch (Exception e) {
                        Log.e(TAG, "标题变化监听器异常: " + e.getMessage());
                    }
                }
            }
        });
    }
    
    /**
     * 通知内容变化
     */
    private void notifyContentChanged() {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                for (ContentChangeListener listener : contentChangeListeners) {
                    try {
                        listener.onContentChanged(FloatingNoteEditor.this);
                    } catch (Exception e) {
                        Log.e(TAG, "内容变化监听器异常: " + e.getMessage());
                    }
                }
            }
        });
    }
    
    /**
     * 通知保存开始
     */
    private void notifySaveStarted() {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                for (SaveListener listener : saveListeners) {
                    try {
                        listener.onSaveStarted(FloatingNoteEditor.this);
                    } catch (Exception e) {
                        Log.e(TAG, "保存监听器异常: " + e.getMessage());
                    }
                }
            }
        });
    }
    
    /**
     * 通知保存完成
     */
    private void notifySaveCompleted(boolean success, long noteId) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                for (SaveListener listener : saveListeners) {
                    try {
                        listener.onSaveCompleted(FloatingNoteEditor.this, success, noteId);
                    } catch (Exception e) {
                        Log.e(TAG, "保存完成监听器异常: " + e.getMessage());
                    }
                }
            }
        });
    }
    
    /**
     * 通知保存失败
     */
    private void notifySaveFailed(String error) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                for (SaveListener listener : saveListeners) {
                    try {
                        listener.onSaveFailed(FloatingNoteEditor.this, error);
                    } catch (Exception e) {
                        Log.e(TAG, "保存失败监听器异常: " + e.getMessage());
                    }
                }
            }
        });
    }
    
    /**
     * 通知数据变化（用于主界面更新）
     */
    private void notifyDataChanged(long noteId) {
        // 发送广播通知主界面更新
        Intent intent = new Intent();
        intent.setAction("net.micode.notes.action.NOTE_UPDATED");
        intent.putExtra("note_id", noteId);
        context.sendBroadcast(intent);
        
        Log.i(TAG, "已发送广播通知数据变化: " + noteId);
    }
}