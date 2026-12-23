package ru.tik.notes.util;

import java.util.Locale;

/**
 * Russian plural forms picked from the number itself, independent of the
 * phone's system language.
 */
public final class RuText {

    private RuText() {
    }

    public static String plural(int number, String oneFormat, String fewFormat, String manyFormat) {
        String format;
        switch (pluralForm(number)) {
            case 1:
                format = oneFormat;
                break;
            case 2:
                format = fewFormat;
                break;
            default:
                format = manyFormat;
                break;
        }
        return String.format(Locale.ROOT, format, number);
    }

    /** 1 = one, 2 = few, 3 = many. */
    public static int pluralForm(int number) {
        int n = Math.abs(number);
        int mod100 = n % 100;
        int mod10 = n % 10;
        if (mod10 == 1 && mod100 != 11) {
            return 1;
        }
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
            return 2;
        }
        return 3;
    }
}
