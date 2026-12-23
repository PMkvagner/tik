package ru.tik.notes.domain;

import android.content.Context;

import java.util.List;

import ru.tik.notes.data.BoardStats;
import ru.tik.notes.data.TikDao;
import ru.tik.notes.data.TikItem;
import ru.tik.notes.data.TikNote;

/**
 * Application layer ("backend" of the offline app): normalises note data,
 * enforces non-empty notes and delegates persistence to TikDao.
 */
public final class TikRepository {

    private final TikDao dao;

    public TikRepository(Context context) {
        dao = new TikDao(context);
    }

    public List<TikNote> getNotes(boolean archivedOnly) {
        return dao.getNotes(archivedOnly);
    }

    public TikNote findById(long id) {
        return id <= 0 ? null : dao.getById(id);
    }

    public long create(String rawTitle, String colorKey, boolean pinned, boolean archived,
                       List<TikItem> rawItems) {
        String title = TikRules.clean(rawTitle);
        List<TikItem> items = TikRules.cleanItems(rawItems);
        if (TikRules.isBlank(title, items)) {
            throw new IllegalArgumentException("Cannot store an empty note");
        }
        return dao.insertNote(title, TikRules.normalizeColor(colorKey), pinned, archived,
                System.currentTimeMillis(), items);
    }

    public boolean update(long id, String rawTitle, String colorKey,
                          boolean pinned, boolean archived, List<TikItem> rawItems) {
        if (id <= 0) {
            return false;
        }
        String title = TikRules.clean(rawTitle);
        List<TikItem> items = TikRules.cleanItems(rawItems);
        if (TikRules.isBlank(title, items)) {
            return false;
        }
        return dao.updateNote(id, title, TikRules.normalizeColor(colorKey), pinned, archived,
                System.currentTimeMillis(), items);
    }

    public boolean setPinned(long id, boolean pinned) {
        return id > 0 && dao.setPinned(id, pinned);
    }

    public boolean setArchived(long id, boolean archived) {
        return id > 0 && dao.setArchived(id, archived, System.currentTimeMillis());
    }

    public boolean delete(long id) {
        return id > 0 && dao.deleteNote(id);
    }

    public BoardStats getBoardStats(boolean archivedOnly) {
        return dao.getBoardStats(archivedOnly);
    }
}
