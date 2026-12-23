package ru.tik.notes.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

import androidx.core.content.ContextCompat;

import ru.tik.notes.R;

/**
 * Builds the neo-brutalist card: a solid fill, a thick ink outline, rounded
 * corners and a hard offset shadow (no blur, no elevation).
 */
public final class CardBackgrounds {

    private CardBackgrounds() {
    }

    public static Drawable card(Context context, int fillColor) {
        return layered(context, fillColor, dp(context, 5), dp(context, 18), dp(context, 2));
    }

    public static Drawable sheet(Context context, int fillColor) {
        return layered(context, fillColor, dp(context, 6), dp(context, 20), dp(context, 2));
    }

    private static Drawable layered(Context context, int fillColor,
                                    int shadow, int radius, int stroke) {
        int ink = ContextCompat.getColor(context, R.color.tik_ink);

        GradientDrawable shadowShape = new GradientDrawable();
        shadowShape.setColor(ink);
        shadowShape.setCornerRadius(radius);

        GradientDrawable front = new GradientDrawable();
        front.setColor(fillColor);
        front.setStroke(stroke, ink);
        front.setCornerRadius(radius);

        LayerDrawable layers = new LayerDrawable(new Drawable[]{shadowShape, front});
        // Shadow is shifted down-right; the front layer leaves room for it.
        layers.setLayerInset(0, shadow, shadow, 0, 0);
        layers.setLayerInset(1, 0, 0, shadow, shadow);
        return layers;
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
