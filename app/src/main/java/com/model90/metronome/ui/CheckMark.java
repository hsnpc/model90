package com.model90.metronome.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import com.model90.metronome.graphics.Box;

/** The small square of an on/off option, with a tick while the option is on. */
final class CheckMark {

    /** Edge length in dp. */
    static final float SIZE = 14;

    private final float density;
    private final Box square;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tick = new Path();

    CheckMark(float density, int border, int fill, int ink) {
        this.density = density;
        square = new Box(density, 3).fill(fill).border(1, border);
        paint.setColor(ink);

        // Lower and right edge of a small upright box, turned by 45 degrees
        float line = Box.borderPixels(density, 2) / density;
        tick.moveTo(2.5f - line, -4);
        tick.lineTo(2.5f, -4);
        tick.lineTo(2.5f, 4);
        tick.lineTo(-2.5f, 4);
        tick.lineTo(-2.5f, 4 - line);
        tick.lineTo(2.5f - line, 4 - line);
        tick.close();
    }

    void draw(Canvas canvas, float left, float middle, boolean checked) {
        float size = SIZE * density;
        square.draw(canvas, Math.round(left), Math.round(middle - size / 2),
            Math.round(left + size), Math.round(middle + size / 2));
        if (!checked) return;
        canvas.save();
        canvas.translate(left + size / 2, middle - density);
        canvas.rotate(45);
        canvas.scale(density, density);
        canvas.drawPath(tick, paint);
        canvas.restore();
    }
}
