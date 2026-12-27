package com.model90.metronome.ui;

import android.graphics.Canvas;
import android.graphics.Paint;

/** The outline of something round. */
final class Ring {

    private Ring() {
    }

    /** @param radius distance from the centre to the middle of the line */
    static void draw(Canvas canvas, Paint paint, float x, float y, float radius, float width, int color) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        canvas.drawCircle(x, y, radius, paint);
    }
}
