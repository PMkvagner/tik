package ru.tik.notes.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A short note with a colour, pin/archive flags and ordered checklist rows. */
public final class TikNote {

    public static final long NO_ID = -1L;

    private final long id;
    private final String title;
    private final String colorKey;
    private final boolean pinned;
    private final boolean archived;
    private final long createdAt;
    private final long updatedAt;
    private final List<TikItem> items;

    public TikNote(long id, String title, String colorKey, boolean pinned, boolean archived,
                   long createdAt, long updatedAt, List<TikItem> items) {
        this.id = id;
        this.title = title == null ? "" : title;
        this.colorKey = colorKey == null ? "yellow" : colorKey;
        this.pinned = pinned;
        this.archived = archived;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.items = items == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(items));
    }

    public TikNote withItems(List<TikItem> newItems) {
        return new TikNote(id, title, colorKey, pinned, archived, createdAt, updatedAt, newItems);
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getColorKey() {
        return colorKey;
    }

    public boolean isPinned() {
        return pinned;
    }

    public boolean isArchived() {
        return archived;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public List<TikItem> getItems() {
        return items;
    }
}
