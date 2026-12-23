package ru.tik.notes.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import ru.tik.notes.R;

/** Flat rounded progress bar whose fill is clipped to a pill shape. */
public final class StepProgressView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private float fraction;

    public StepProgressView(Context context) {
        super(context);
        init(context);
    }

    public StepProgressView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        trackPaint.setColor(0x33111111);
        fillPaint.setColor(ContextCompat.getColor(context, R.color.tik_ink));
    }

    public void setFraction(float value) {
        float clamped = Math.max(0f, Math.min(1f, value));
        if (Math.abs(clamped - fraction) > 0.0001f) {
            fraction = clamped;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        if (width <= 0f || height <= 0f) {
            return;
        }
        float radius = height / 2f;
        canvas.drawRoundRect(0f, 0f, width, height, radius, radius, trackPaint);
        if (fraction <= 0f) {
            return;
        }
        float fillWidth = width * fraction;
        clip.reset();
        clip.addRoundRect(0f, 0f, fillWidth, height, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        canvas.drawRoundRect(0f, 0f, width, height, radius, radius, fillPaint);
        canvas.restore();
    }
}
