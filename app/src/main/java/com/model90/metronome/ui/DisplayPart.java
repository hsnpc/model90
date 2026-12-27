package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.model90.metronome.touch.Tap;

/**
 * A part of the display that reacts to touch or changes on its own. It works in the units of the drawing, measured from
 * the middle of its area.
 */
abstract class DisplayPart extends View {

    private float middleX;
    private float middleY;
    private float halfWidth;
    private float halfHeight;
    private float unit = 1;
    private final Tap tap;

    DisplayPart(Context context) {
        super(context);
        tap = new Tap(context);
        setSoundEffectsEnabled(false);
        setDefaultFocusHighlightEnabled(false);
    }

    /** Places the part on a panel on which the drawing has the given frame. */
    final void place(DrawingFrame frame, RectF area) {
        unit = frame.unit;
        halfWidth = area.width() / 2;
        halfHeight = area.height() / 2;
        int left = (int) Math.floor(frame.x(area.left));
        int top = (int) Math.floor(frame.y(area.top));
        middleX = frame.x(area.centerX()) - left;
        middleY = frame.y(area.centerY()) - top;
        layout(left, top, (int) Math.ceil(frame.x(area.right)), (int) Math.ceil(frame.y(area.bottom)));
        invalidate();
    }

    final void place(DrawingFrame frame, float x, float y, float radius) {
        place(frame, new RectF(x - radius, y - radius, x + radius, y + radius));
    }

    @Override
    protected final void onDraw(Canvas canvas) {
        canvas.translate(middleX, middleY);
        canvas.scale(unit, unit);
        paint(canvas);
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.save(); // The outline is measured in pixels, not in units.
        super.draw(canvas);
        canvas.restore();
        if (!isFocused()) return;
        float density = getResources().getDisplayMetrics().density;
        KeyboardFocus.draw(canvas, new RectF(0, 0, getWidth(), getHeight()), 0, KeyboardFocus.AMBER, density);
    }

    void paint(Canvas canvas) {
        // Parts that only react to touch are drawn with the rest of the display
    }

    /** Screen readers only visit parts that have a name, and those are buttons. */
    @Override
    public final CharSequence getAccessibilityClassName() {
        return "android.widget.Button";
    }

    /** Converts a position on the view into units, measured from the middle of the area. */
    final float unitsX(float x) {
        return (x - middleX) / unit;
    }

    final float unitsY(float y) {
        return (y - middleY) / unit;
    }

    /** The length in units that appears on the screen as long as the given number of dp. */
    final float unitsFor(float dp) {
        return dp * getResources().getDisplayMetrics().density / ScaledPanel.scaleOf(this) / unit;
    }

    /** Whether a point belongs to the part; what lies outside of it gets the touch instead. */
    boolean contains(float x, float y) {
        return Math.abs(x) <= halfWidth && Math.abs(y) <= halfHeight;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public final boolean onTouchEvent(MotionEvent event) {
        boolean begins = event.getActionMasked() == MotionEvent.ACTION_DOWN;
        if (begins && !contains(unitsX(event.getX()), unitsY(event.getY()))) return false;
        return onTouch(event);
    }

    /** Handles a touch that belongs to the part; by default it can be tapped like any button. */
    boolean onTouch(MotionEvent event) {
        return tap.handle(event, super::onTouchEvent);
    }
}
