package com.model90.metronome.ui;

import android.graphics.Canvas;
import android.graphics.RectF;

/** Fits a drawing into an area, as large as possible and centred. All values are in pixels. */
final class DrawingFrame {

    final float left;
    final float top;
    /** Size of a unit of the drawing. */
    final float unit;

    DrawingFrame(RectF area, float drawingWidth, float drawingHeight) {
        unit = Math.min(area.width() / drawingWidth, area.height() / drawingHeight);
        left = area.centerX() - drawingWidth * unit / 2;
        top = area.centerY() - drawingHeight * unit / 2;
    }

    private DrawingFrame(DrawingFrame frame, float dx, float dy) {
        unit = frame.unit;
        left = frame.left + dx;
        top = frame.top + dy;
    }

    /** The same frame as seen from another panel. */
    DrawingFrame movedBy(float dx, float dy) {
        return new DrawingFrame(this, dx, dy);
    }

    float x(float units) {
        return left + units * unit;
    }

    float y(float units) {
        return top + units * unit;
    }

    /** Makes the canvas use the units of the drawing. */
    void applyTo(Canvas canvas) {
        canvas.translate(left, top);
        canvas.scale(unit, unit);
    }
}
