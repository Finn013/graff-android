/*
 * Graff: local database of deleted messages and edit history (graff.db).
 *
 * Idea and data model follow AyuGram for Android (com.radolyn.ayugram.database,
 * DeletedMessage / EditedMessage), https://github.com/AyuGram/AyuGram4A
 * Copyright @Radolyn, 2026. Licensed under the GNU GPL v. 3 or later.
 * Rewritten for Graff without Room: a plain SQLiteOpenHelper.
 */

package ir.finni.graff.messages;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.util.ArrayList;

public final class GraffMessagesDb extends SQLiteOpenHelper {

    private static final String DB_NAME = "graff.db";
    private static final int DB_VERSION = 1;

    private static volatile GraffMessagesDb instance;

    public static GraffMessagesDb getInstance() {
        GraffMessagesDb local = instance;
        if (local == null) {
            synchronized (GraffMessagesDb.class) {
                local = instance;
                if (local == null) {
                    instance = local = new GraffMessagesDb();
                }
            }
        }
        return local;
    }

    private GraffMessagesDb() {
        super(ApplicationLoader.applicationContext, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE deleted_messages (account INTEGER NOT NULL, dialog_id INTEGER NOT NULL, mid INTEGER NOT NULL, date INTEGER, deleted_at INTEGER, from_id INTEGER, text TEXT, data BLOB, PRIMARY KEY (account, dialog_id, mid))");
        db.execSQL("CREATE TABLE edited_messages (id INTEGER PRIMARY KEY AUTOINCREMENT, account INTEGER NOT NULL, dialog_id INTEGER NOT NULL, mid INTEGER NOT NULL, date INTEGER, saved_at INTEGER, text TEXT)");
        db.execSQL("CREATE INDEX edited_messages_key ON edited_messages (account, dialog_id, mid)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    // --- deleted ---

    public void insertDeleted(int account, long dialogId, int mid, int date, int deletedAt, long fromId, String text, byte[] data) {
        try {
            ContentValues values = new ContentValues();
            values.put("account", account);
            values.put("dialog_id", dialogId);
            values.put("mid", mid);
            values.put("date", date);
            values.put("deleted_at", deletedAt);
            values.put("from_id", fromId);
            values.put("text", text);
            values.put("data", data);
            getWritableDatabase().insertWithOnConflict("deleted_messages", null, values, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** All saved deleted messages as {account, dialogId, mid}. */
    public ArrayList<long[]> getDeletedKeys() {
        ArrayList<long[]> result = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT account, dialog_id, mid FROM deleted_messages", null)) {
            while (cursor.moveToNext()) {
                result.add(new long[]{cursor.getLong(0), cursor.getLong(1), cursor.getLong(2)});
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return result;
    }

    public int getDeletedCount() {
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM deleted_messages", null)) {
            if (cursor.moveToNext()) {
                return cursor.getInt(0);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return 0;
    }

    public void clearDeleted() {
        try {
            getWritableDatabase().delete("deleted_messages", null, null);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    // --- edits ---

    public void insertEdit(int account, long dialogId, int mid, int date, int savedAt, String text) {
        try {
            ContentValues values = new ContentValues();
            values.put("account", account);
            values.put("dialog_id", dialogId);
            values.put("mid", mid);
            values.put("date", date);
            values.put("saved_at", savedAt);
            values.put("text", text);
            getWritableDatabase().insert("edited_messages", null, values);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public boolean hasEdits(int account, long dialogId, int mid) {
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT 1 FROM edited_messages WHERE account = ? AND dialog_id = ? AND mid = ? LIMIT 1",
                new String[]{String.valueOf(account), String.valueOf(dialogId), String.valueOf(mid)})) {
            return cursor.moveToNext();
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return false;
    }

    /** Old versions of a message, oldest first: {date as String, text}. */
    public ArrayList<String[]> getEdits(int account, long dialogId, int mid) {
        ArrayList<String[]> result = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT date, text FROM edited_messages WHERE account = ? AND dialog_id = ? AND mid = ? ORDER BY id ASC",
                new String[]{String.valueOf(account), String.valueOf(dialogId), String.valueOf(mid)})) {
            while (cursor.moveToNext()) {
                result.add(new String[]{String.valueOf(cursor.getLong(0)), cursor.getString(1)});
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return result;
    }

    public int getEditsCount() {
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM edited_messages", null)) {
            if (cursor.moveToNext()) {
                return cursor.getInt(0);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return 0;
    }

    public void clearEdits() {
        try {
            getWritableDatabase().delete("edited_messages", null, null);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }
}
