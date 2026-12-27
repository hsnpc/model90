package com.model90.metronome.touch;

import android.content.Context;
import android.graphics.Point;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

/**
 * Recognizes a tap that hits none of the given views. A mouse can be released elsewhere than it was pressed; it has
 * hit a view only if it was on it both times.
 */
public final class OutsideTap {

    private final Tap tap;
    private final Runnable onTap;
    private View screen;
    private View[] views;
    /** The view that the current touch has begun on, or null. */
    private View touched;

    public OutsideTap(Context context, Runnable onTap) {
        tap = new Tap(context);
        this.onTap = onTap;
    }

    /**
     * Starts watching with the first touch.
     *
     * @param screen the view to which the positions of all events refer
     */
    public void begin(View screen, MotionEvent down, View... views) {
        this.screen = screen;
        this.views = views;
        tap.begin(down);
        touched = viewAt(down);
        if (touched != null && !tap.isMouse()) tap.giveUp();
    }

    private View viewAt(MotionEvent event) {
        int x = (int) event.getX();
        int y = (int) event.getY();
        Rect area = new Rect();
        Point origin = new Point(); // Some windows have a title bar above the screen.
        screen.getGlobalVisibleRect(area, origin);
        for (View view : views) {
            boolean isVisible = view.isShown() && view.getGlobalVisibleRect(area);
            if (isVisible && area.contains(x + origin.x, y + origin.y)) return view;
        }
        return null;
    }

    /** Whether the current touch can still become such a tap, and its end must not be missed. */
    public boolean isPossible() {
        return tap.isPossible();
    }

    /**
     * A slider has claimed the touch, so it is no tap. With a mouse it remains a click, but one on the slider, wherever
     * it ends.
     */
    public void giveUp() {
        if (!tap.isMouse() || touched != null) tap.giveUp();
    }

    /** Has to see all further events of the touch. */
    public void follow(MotionEvent event) {
        tap.follow(event);
        if (event.getActionMasked() != MotionEvent.ACTION_UP) return;
        if (tap.isPossible() && (touched == null || viewAt(event) != touched)) onTap.run();
        tap.giveUp();
    }
}
