package com.model90.metronome.graphics;

import android.view.Choreographer;
import android.view.View;

/** Calls back once per display frame for as long as something moves and the view can be seen. */
public final class FrameLoop implements Choreographer.FrameCallback {

    public interface OnFrame {
        /**
         * @param shownAt the moment at which the eye sees what is drawn now
         * @return whether another frame is needed
         */
        boolean onFrame(long shownAt);
    }

    private static final long RATE_CHECK_NANOS = 1_000_000_000L;

    private final Choreographer choreographer = Choreographer.getInstance();
    private final View view;
    private final OnFrame onFrame;
    private boolean waiting;
    private long displayDelay;
    private long rateCheckedAt;

    public FrameLoop(View view, OnFrame onFrame) {
        this.view = view;
        this.onFrame = onFrame;
    }

    /** Asks for the next frame. */
    public void start() {
        if (waiting || view.getWindowVisibility() != View.VISIBLE) return;
        waiting = true;
        choreographer.postFrameCallback(this);
    }

    @Override
    public void doFrame(long frameTime) {
        waiting = false;
        if (view.getWindowVisibility() != View.VISIBLE) return;
        // Up to Android 10 each question for the refresh rate goes to another process.
        if (displayDelay == 0 || frameTime - rateCheckedAt > RATE_CHECK_NANOS) {
            rateCheckedAt = frameTime;
            displayDelay = displayDelay();
        }
        if (onFrame.onFrame(frameTime + displayDelay)) start();
    }

    /** What is drawn now reaches the eye about two display refreshes later. */
    private long displayDelay() {
        float rate = view.getDisplay() != null ? view.getDisplay().getRefreshRate() : 60;
        return (long) (2e9 / Math.max(30, rate));
    }
}
