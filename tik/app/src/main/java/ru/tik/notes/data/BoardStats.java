package ru.tik.notes.data;

/** Aggregate numbers for the active board (archived notes are not counted). */
public final class BoardStats {

    private final int noteCount;
    private final int itemCount;
    private final int doneCount;

    public BoardStats(int noteCount, int itemCount, int doneCount) {
        this.noteCount = noteCount;
        this.itemCount = itemCount;
        this.doneCount = doneCount;
    }

    public int getNoteCount() {
        return noteCount;
    }

    public int getItemCount() {
        return itemCount;
    }

    public int getDoneCount() {
        return doneCount;
    }
}
