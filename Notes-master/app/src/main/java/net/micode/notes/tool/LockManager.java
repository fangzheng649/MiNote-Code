package net.micode.notes.tool;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.text.TextUtils;

import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Manages note locking logic, including password hashing, verification, and state updates.
 * Follows the "High Cohesion" principle by encapsulating all lock-related logic here.
 */
public class LockManager {

    private static LockManager sInstance;
    private Context mContext;

    private LockManager(Context context) {
        mContext = context.getApplicationContext();
    }

    public static synchronized LockManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new LockManager(context);
        }
        return sInstance;
    }

    /**
     * Checks if a specific note is locked.
     */
    public boolean isLocked(long noteId) {
        Cursor cursor = null;
        try {
            cursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    new String[]{NoteColumns.IS_LOCKED},
                    NoteColumns.ID + "=?",
                    new String[]{String.valueOf(noteId)},
                    null
            );
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getInt(0) > 0;
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return false;
    }

    /**
     * Sets a lock on a note with the given password and hint.
     * The password will be hashed before storage.
     */
    public void setLock(long noteId, String password, String hint) {
        if (TextUtils.isEmpty(password)) {
            return;
        }

        String hashedPassword = hashPassword(password);
        ContentValues values = new ContentValues();
        values.put(NoteColumns.IS_LOCKED, 1);
        values.put(NoteColumns.PASSWORD, hashedPassword);
        values.put(NoteColumns.PASSWORD_HINT, hint);

        mContext.getContentResolver().update(
                Notes.CONTENT_NOTE_URI,
                values,
                NoteColumns.ID + "=?",
                new String[]{String.valueOf(noteId)}
        );
    }

    /**
     * Unlocks a note (removes the lock).
     */
    public void unlock(long noteId) {
        ContentValues values = new ContentValues();
        values.put(NoteColumns.IS_LOCKED, 0);
        values.put(NoteColumns.PASSWORD, "");
        values.put(NoteColumns.PASSWORD_HINT, "");

        mContext.getContentResolver().update(
                Notes.CONTENT_NOTE_URI,
                values,
                NoteColumns.ID + "=?",
                new String[]{String.valueOf(noteId)}
        );
    }

    /**
     * Verifies if the input password matches the stored password for the note.
     */
    public boolean checkPassword(long noteId, String inputPassword) {
        if (TextUtils.isEmpty(inputPassword)) {
            return false;
        }

        String storedPassword = getStoredPassword(noteId);
        if (TextUtils.isEmpty(storedPassword)) {
            return false;
        }

        String hashedInput = hashPassword(inputPassword);
        return storedPassword.equals(hashedInput);
    }

    private String getStoredPassword(long noteId) {
        Cursor cursor = null;
        try {
            cursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    new String[]{NoteColumns.PASSWORD},
                    NoteColumns.ID + "=?",
                    new String[]{String.valueOf(noteId)},
                    null
            );
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }
    
    public String getPasswordHint(long noteId) {
        Cursor cursor = null;
        try {
            cursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    new String[]{NoteColumns.PASSWORD_HINT},
                    NoteColumns.ID + "=?",
                    new String[]{String.valueOf(noteId)},
                    null
            );
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return "";
    }

    /**
     * Hashes the password using SHA-256.
     */
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return password; // Fallback (should not happen in standard Android env)
        }
    }
}
