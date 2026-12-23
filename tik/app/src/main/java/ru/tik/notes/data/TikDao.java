package ru.tik.notes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** SQLite access for notes, rows and aggregate board statistics. */
public final class TikDao {

    private static final String[] NOTE_COLUMNS = {
            TikDatabase.COL_NOTE_ID,
            TikDatabase.COL_TITLE,
            TikDatabase.COL_COLOR,
            TikDatabase.COL_PINNED,
            TikDatabase.COL_ARCHIVED,
            TikDatabase.COL_CREATED,
            TikDatabase.COL_UPDATED
    };

    private static final String[] ITEM_COLUMNS = {
            TikDatabase.COL_ITEM_ID,
            TikDatabase.COL_ITEM_NOTE_ID,
            TikDatabase.COL_ITEM_TEXT,
            TikDatabase.COL_ITEM_DONE,
            TikDatabase.COL_ITEM_POSITION
    };

    private final TikDatabase helper;

    public TikDao(Context context) {
        helper = TikDatabase.get(context);
    }

    public List<TikNote> getNotes(boolean archivedOnly) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<TikNote> notes = new ArrayList<>();
        String selection = TikDatabase.COL_ARCHIVED + " = ?";
        String[] args = {archivedOnly ? "1" : "0"};
        String order = TikDatabase.COL_PINNED + " DESC, "
                + TikDatabase.COL_UPDATED + " DESC, " + TikDatabase.COL_NOTE_ID + " DESC";
        try (Cursor cursor = db.query(TikDatabase.TABLE_NOTES, NOTE_COLUMNS,
                selection, args, null, null, order)) {
            while (cursor.moveToNext()) {
                notes.add(readNote(cursor, Collections.emptyList()));
            }
        }
        for (int i = 0; i < notes.size(); i++) {
            TikNote note = notes.get(i);
            notes.set(i, note.withItems(loadItems(db, note.getId())));
        }
        return notes;
    }

    public TikNote getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.query(TikDatabase.TABLE_NOTES, NOTE_COLUMNS,
                TikDatabase.COL_NOTE_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null, "1")) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            TikNote bare = readNote(cursor, Collections.emptyList());
            return bare.withItems(loadItems(db, bare.getId()));
        }
    }

    private List<TikItem> loadItems(SQLiteDatabase db, long noteId) {
        List<TikItem> items = new ArrayList<>();
        try (Cursor cursor = db.query(TikDatabase.TABLE_ITEMS, ITEM_COLUMNS,
                TikDatabase.COL_ITEM_NOTE_ID + " = ?", new String[]{String.valueOf(noteId)},
                null, null, TikDatabase.COL_ITEM_POSITION + " ASC, " + TikDatabase.COL_ITEM_ID + " ASC")) {
            while (cursor.moveToNext()) {
                items.add(new TikItem(
                        cursor.getLong(cursor.getColumnIndexOrThrow(TikDatabase.COL_ITEM_ID)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(TikDatabase.COL_ITEM_NOTE_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(TikDatabase.COL_ITEM_TEXT)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(TikDatabase.COL_ITEM_DONE)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(TikDatabase.COL_ITEM_POSITION))));
            }
        }
        return items;
    }

    public long insertNote(String title, String colorKey, boolean pinned, boolean archived,
                           long now, List<TikItem> items) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(TikDatabase.COL_TITLE, title);
            values.put(TikDatabase.COL_COLOR, colorKey);
            values.put(TikDatabase.COL_PINNED, pinned ? 1 : 0);
            values.put(TikDatabase.COL_ARCHIVED, archived ? 1 : 0);
            values.put(TikDatabase.COL_CREATED, now);
            values.put(TikDatabase.COL_UPDATED, now);
            long noteId = db.insertOrThrow(TikDatabase.TABLE_NOTES, null, values);
            writeItems(db, noteId, items);
            db.setTransactionSuccessful();
            return noteId;
        } finally {
            db.endTransaction();
        }
    }

    public boolean updateNote(long id, String title, String colorKey,
                              boolean pinned, boolean archived, long updatedAt,
                              List<TikItem> items) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(TikDatabase.COL_TITLE, title);
            values.put(TikDatabase.COL_COLOR, colorKey);
            values.put(TikDatabase.COL_PINNED, pinned ? 1 : 0);
            values.put(TikDatabase.COL_ARCHIVED, archived ? 1 : 0);
            values.put(TikDatabase.COL_UPDATED, updatedAt);
            int changed = db.update(TikDatabase.TABLE_NOTES, values,
                    TikDatabase.COL_NOTE_ID + " = ?", new String[]{String.valueOf(id)});
            if (changed == 0) {
                return false;
            }
            db.delete(TikDatabase.TABLE_ITEMS, TikDatabase.COL_ITEM_NOTE_ID + " = ?",
                    new String[]{String.valueOf(id)});
            writeItems(db, id, items);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public boolean setPinned(long id, boolean pinned) {
        ContentValues values = new ContentValues();
        values.put(TikDatabase.COL_PINNED, pinned ? 1 : 0);
        int changed = helper.getWritableDatabase().update(TikDatabase.TABLE_NOTES, values,
                TikDatabase.COL_NOTE_ID + " = ?", new String[]{String.valueOf(id)});
        return changed > 0;
    }

    public boolean setArchived(long id, boolean archived, long now) {
        ContentValues values = new ContentValues();
        values.put(TikDatabase.COL_ARCHIVED, archived ? 1 : 0);
        values.put(TikDatabase.COL_UPDATED, now);
        int changed = helper.getWritableDatabase().update(TikDatabase.TABLE_NOTES, values,
                TikDatabase.COL_NOTE_ID + " = ?", new String[]{String.valueOf(id)});
        return changed > 0;
    }

    public boolean deleteNote(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String[] args = {String.valueOf(id)};
            db.delete(TikDatabase.TABLE_ITEMS, TikDatabase.COL_ITEM_NOTE_ID + " = ?", args);
            int deleted = db.delete(TikDatabase.TABLE_NOTES,
                    TikDatabase.COL_NOTE_ID + " = ?", args);
            db.setTransactionSuccessful();
            return deleted > 0;
        } finally {
            db.endTransaction();
        }
    }

    public BoardStats getBoardStats(boolean archivedOnly) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String[] args = {archivedOnly ? "1" : "0"};
        int noteCount = 0;
        int itemCount = 0;
        int doneCount = 0;
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) AS note_count FROM " + TikDatabase.TABLE_NOTES
                        + " WHERE " + TikDatabase.COL_ARCHIVED + " = ?", args)) {
            if (cursor.moveToFirst()) {
                noteCount = cursor.getInt(cursor.getColumnIndexOrThrow("note_count"));
            }
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(i." + TikDatabase.COL_ITEM_ID + ") AS item_count, "
                        + "COALESCE(SUM(i." + TikDatabase.COL_ITEM_DONE + "), 0) AS done_count "
                        + "FROM " + TikDatabase.TABLE_ITEMS + " i INNER JOIN "
                        + TikDatabase.TABLE_NOTES + " n ON n." + TikDatabase.COL_NOTE_ID
                        + " = i." + TikDatabase.COL_ITEM_NOTE_ID
                        + " WHERE n." + TikDatabase.COL_ARCHIVED + " = ?", args)) {
            if (cursor.moveToFirst()) {
                itemCount = cursor.getInt(cursor.getColumnIndexOrThrow("item_count"));
                doneCount = cursor.getInt(cursor.getColumnIndexOrThrow("done_count"));
            }
        }
        return new BoardStats(noteCount, itemCount, doneCount);
    }

    private void writeItems(SQLiteDatabase db, long noteId, List<TikItem> items) {
        for (int i = 0; i < items.size(); i++) {
            TikItem item = items.get(i);
            ContentValues values = new ContentValues();
            values.put(TikDatabase.COL_ITEM_NOTE_ID, noteId);
            values.put(TikDatabase.COL_ITEM_TEXT, item.getText());
            values.put(TikDatabase.COL_ITEM_DONE, item.isDone() ? 1 : 0);
            values.put(TikDatabase.COL_ITEM_POSITION, i);
            db.insertOrThrow(TikDatabase.TABLE_ITEMS, null, values);
        }
    }

    private TikNote readNote(Cursor cursor, List<TikItem> items) {
        return new TikNote(
                cursor.getLong(cursor.getColumnIndexOrThrow(TikDatabase.COL_NOTE_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(TikDatabase.COL_TITLE)),
                cursor.getString(cursor.getColumnIndexOrThrow(TikDatabase.COL_COLOR)),
                cursor.getInt(cursor.getColumnIndexOrThrow(TikDatabase.COL_PINNED)) == 1,
                cursor.getInt(cursor.getColumnIndexOrThrow(TikDatabase.COL_ARCHIVED)) == 1,
                cursor.getLong(cursor.getColumnIndexOrThrow(TikDatabase.COL_CREATED)),
                cursor.getLong(cursor.getColumnIndexOrThrow(TikDatabase.COL_UPDATED)),
                items);
    }
}
