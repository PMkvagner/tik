package ru.tik.notes.data;

/** One checklist row that belongs to a colourful note. */
public final class TikItem {

    public static final long NO_ID = -1L;

    private final long id;
    private final long noteId;
    private final String text;
    private final boolean done;
    private final int position;

    public TikItem(long id, long noteId, String text, boolean done, int position) {
        this.id = id;
        this.noteId = noteId;
        this.text = text == null ? "" : text;
        this.done = done;
        this.position = position;
    }

    public long getId() {
        return id;
    }

    public long getNoteId() {
        return noteId;
    }

    public String getText() {
        return text;
    }

    public boolean isDone() {
        return done;
    }

    public int getPosition() {
        return position;
    }
}
