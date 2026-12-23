package ru.tik.notes.util;

import java.util.Calendar;
import java.util.Locale;

/** Compact numeric date for the sticky-note cards. */
public final class Dates {

    private Dates() {
    }

    public static String boardDate(long millis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(millis);
        return String.format(Locale.ROOT, "%02d.%02d.%02d",
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.YEAR) % 100);
    }
}
