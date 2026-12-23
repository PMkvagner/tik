package ru.tik.notes.ui;

import android.content.Context;

import androidx.core.content.ContextCompat;

import ru.tik.notes.R;
import ru.tik.notes.domain.TikRules;

/** Maps stored colour keys to the four bright note colours. */
public final class ColorPalette {

    private ColorPalette() {
    }

    public static int colorFor(Context context, String colorKey) {
        switch (TikRules.normalizeColor(colorKey)) {
            case TikRules.COLOR_CORAL:
                return ContextCompat.getColor(context, R.color.tik_coral);
            case TikRules.COLOR_SKY:
                return ContextCompat.getColor(context, R.color.tik_sky);
            case TikRules.COLOR_LILAC:
                return ContextCompat.getColor(context, R.color.tik_lilac);
            case TikRules.COLOR_YELLOW:
            default:
                return ContextCompat.getColor(context, R.color.tik_yellow);
        }
    }
}
