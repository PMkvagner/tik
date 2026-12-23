package ru.tik.notes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema for "ТИК": notes and a child table with ordered checklist rows.
 */
public final class TikDatabase extends SQLiteOpenHelper {

    public static final String TABLE_NOTES = "notes";
    public static final String TABLE_ITEMS = "items";

    public static final String COL_NOTE_ID = "_id";
    public static final String COL_TITLE = "title";
    public static final String COL_COLOR = "color_key";
    public static final String COL_PINNED = "is_pinned";
    public static final String COL_ARCHIVED = "is_archived";
    public static final String COL_CREATED = "created_at";
    public static final String COL_UPDATED = "updated_at";

    public static final String COL_ITEM_ID = "_id";
    public static final String COL_ITEM_NOTE_ID = "note_id";
    public static final String COL_ITEM_TEXT = "text";
    public static final String COL_ITEM_DONE = "is_done";
    public static final String COL_ITEM_POSITION = "position";

    private static final String DB_NAME = "tik.db";
    private static final int DB_VERSION = 1;

    private static volatile TikDatabase instance;

    public static TikDatabase get(Context context) {
        if (instance == null) {
            synchronized (TikDatabase.class) {
                if (instance == null) {
                    instance = new TikDatabase(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private TikDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_NOTES + " ("
                + COL_NOTE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL DEFAULT '', "
                + COL_COLOR + " TEXT NOT NULL DEFAULT 'yellow' "
                + "CHECK (" + COL_COLOR + " IN ('yellow', 'coral', 'sky', 'lilac')), "
                + COL_PINNED + " INTEGER NOT NULL DEFAULT 0 "
                + "CHECK (" + COL_PINNED + " IN (0, 1)), "
                + COL_ARCHIVED + " INTEGER NOT NULL DEFAULT 0 "
                + "CHECK (" + COL_ARCHIVED + " IN (0, 1)), "
                + COL_CREATED + " INTEGER NOT NULL, "
                + COL_UPDATED + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_ITEMS + " ("
                + COL_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ITEM_NOTE_ID + " INTEGER NOT NULL REFERENCES "
                + TABLE_NOTES + "(" + COL_NOTE_ID + ") ON DELETE CASCADE, "
                + COL_ITEM_TEXT + " TEXT NOT NULL, "
                + COL_ITEM_DONE + " INTEGER NOT NULL DEFAULT 0 "
                + "CHECK (" + COL_ITEM_DONE + " IN (0, 1)), "
                + COL_ITEM_POSITION + " INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE INDEX index_tik_notes_sort ON " + TABLE_NOTES
                + " (" + COL_ARCHIVED + ", " + COL_PINNED + " DESC, " + COL_UPDATED + " DESC)");
        db.execSQL("CREATE INDEX index_tik_items_note ON " + TABLE_ITEMS
                + " (" + COL_ITEM_NOTE_ID + ", " + COL_ITEM_POSITION + ")");
        seedFirstRun(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Schema version 1. Future migrations belong here.
    }

    private void seedFirstRun(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        long hour = 60L * 60L * 1000L;

        insertSeed(db, "Идеи для выходных", "yellow", true, false,
                now - 5 * hour, now - 1 * hour,
                new String[]{"Сходить на выставку", "Найти книжный с кофе", "Позвонить бабушке"},
                new boolean[]{true, false, false});

        insertSeed(db, "Не забыть", "coral", false, false,
                now - 6 * hour, now - 2 * hour,
                new String[]{"Забрать посылку", "Купить корм коту", "Продлить подписку"},
                new boolean[]{false, true, false});

        insertSeed(db, "Рабочий план", "sky", false, false,
                now - 7 * hour, now - 3 * hour,
                new String[]{"Собрать заметки в один список", "Ответить на письма",
                        "Созвониться с командой", "Закрыть старые задачи"},
                new boolean[]{true, false, true, false});

        insertSeed(db, "На потом", "lilac", false, true,
                now - 30 * hour, now - 24 * hour,
                new String[]{"Разобрать книжную полку", "Выбрать новый сериал"},
                new boolean[]{false, false});
    }

    private void insertSeed(SQLiteDatabase db, String title, String colorKey,
                            boolean pinned, boolean archived, long createdAt, long updatedAt,
                            String[] itemTexts, boolean[] itemDone) {
        ContentValues note = new ContentValues();
        note.put(COL_TITLE, title);
        note.put(COL_COLOR, colorKey);
        note.put(COL_PINNED, pinned ? 1 : 0);
        note.put(COL_ARCHIVED, archived ? 1 : 0);
        note.put(COL_CREATED, createdAt);
        note.put(COL_UPDATED, updatedAt);
        long noteId = db.insertOrThrow(TABLE_NOTES, null, note);

        for (int i = 0; i < itemTexts.length; i++) {
            ContentValues item = new ContentValues();
            item.put(COL_ITEM_NOTE_ID, noteId);
            item.put(COL_ITEM_TEXT, itemTexts[i]);
            item.put(COL_ITEM_DONE, itemDone[i] ? 1 : 0);
            item.put(COL_ITEM_POSITION, i);
            db.insertOrThrow(TABLE_ITEMS, null, item);
        }
    }
}
