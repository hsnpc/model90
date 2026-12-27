package com.model90.metronome.touch;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

/**
 * Tells whether a touch is a tap. A finger that moves away, stays for long or is joined by another one means
 * something else, although Android itself would take it for a click if it is lifted on the same view. A mouse may be
 * moved or held.
 */
public final class Tap {

    /** A view's own way to handle touches. */
    public interface Handler {
        boolean onTouchEvent(MotionEvent event);
    }

    private final int touchSlop;
    private boolean mouse;
    private long startTime;
    private float startX;
    private float startY;
    private boolean possible;

    public Tap(Context context) {
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    /** A touchpad scrolls by the same events as a mouse, but without a button. That is like a finger on the screen. */
    public static boolean isMouse(MotionEvent event) {
        return event.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE && event.getButtonState() != 0;
    }

    /** Whether the touch can still become a tap or, once it is over, has been one. */
    public boolean isPossible() {
        return possible && !Fingers.areSeveral();
    }

    public boolean isMouse() {
        return mouse;
    }

    /** The touch turns out to be something else. */
    void giveUp() {
        possible = false;
    }

    /** Starts with the first event of a touch. */
    public void begin(MotionEvent down) {
        mouse = isMouse(down);
        startTime = down.getEventTime(); // The down time can be that of another finger on another view.
        startX = down.getRawX();
        startY = down.getRawY();
        possible = !Fingers.areSeveral();
    }

    /** Has to see all further events. */
    public void follow(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!mouse && hasMovedAway(event)) giveUp();
                break;
            case MotionEvent.ACTION_UP:
                if (!mouse && isLongPress(event)) giveUp();
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                giveUp();
                break;
            default:
                break;
        }
    }

    private boolean hasMovedAway(MotionEvent event) {
        return Math.hypot(event.getRawX() - startX, event.getRawY() - startY) > touchSlop;
    }

    private boolean isLongPress(MotionEvent event) {
        int time = ViewConfiguration.getTapTimeout() + ViewConfiguration.getLongPressTimeout();
        return event.getEventTime() - startTime >= time;
    }

    /** Lets a view that is made for taps handle a touch. For the view it ends as soon as it is no tap any more. */
    public boolean handle(MotionEvent event, Handler view) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) begin(event);
        boolean wasPossible = possible;
        follow(event);
        if (Fingers.areSeveral()) giveUp();
        if (possible) return view.onTouchEvent(event);
        if (wasPossible) {
            int action = event.getAction();
            event.setAction(MotionEvent.ACTION_CANCEL);
            view.onTouchEvent(event);
            event.setAction(action);
        }
        return true;
    }
}
