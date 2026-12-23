package ru.tik.notes.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import ru.tik.notes.data.TikItem;

/**
 * Pure note/checklist rules. No Android imports here, so the JVM unit tests can
 * exercise the exact logic used by the app.
 */
public final class TikRules {

    public static final String UNTITLED = "Без названия";

    public static final String COLOR_YELLOW = "yellow";
    public static final String COLOR_CORAL = "coral";
    public static final String COLOR_SKY = "sky";
    public static final String COLOR_LILAC = "lilac";
    public static final String[] COLORS = {
            COLOR_YELLOW, COLOR_CORAL, COLOR_SKY, COLOR_LILAC
    };

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private TikRules() {
    }

    public static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public static String normalizeColor(String colorKey) {
        if (colorKey != null) {
            for (String color : COLORS) {
                if (color.equals(colorKey)) {
                    return color;
                }
            }
        }
        return COLOR_YELLOW;
    }

    /**
     * Trims checklist text, drops blank rows and renumbers positions so the
     * database never stores empty rows.
     */
    public static List<TikItem> cleanItems(List<TikItem> rawItems) {
        List<TikItem> cleaned = new ArrayList<>();
        if (rawItems == null) {
            return cleaned;
        }
        for (TikItem item : rawItems) {
            if (item == null) {
                continue;
            }
            String text = clean(item.getText());
            if (text.isEmpty()) {
                continue;
            }
            cleaned.add(new TikItem(TikItem.NO_ID, TikItem.NO_ID, text,
                    item.isDone(), cleaned.size()));
        }
        return cleaned;
    }

    public static boolean isBlank(String rawTitle, List<TikItem> rawItems) {
        return clean(rawTitle).isEmpty() && cleanItems(rawItems).isEmpty();
    }

    public static String displayTitle(String rawTitle) {
        String title = WHITESPACE.matcher(clean(rawTitle)).replaceAll(" ");
        return title.isEmpty() ? UNTITLED : title;
    }

    public static int doneCount(List<TikItem> items) {
        int done = 0;
        if (items != null) {
            for (TikItem item : items) {
                if (item != null && item.isDone()) {
                    done++;
                }
            }
        }
        return done;
    }

    public static int percent(int done, int total) {
        if (total <= 0) {
            return 0;
        }
        int safeDone = Math.max(0, Math.min(done, total));
        return Math.round(safeDone * 100f / total);
    }
}
