package com.model90.metronome.ui;

import android.os.SystemClock;
import android.view.View;

/** Shows that a control is pressed, and goes on for a moment after a short tap, which nobody would see otherwise. */
final class PressEffect {

    /** Lets the control look pressed, or as usual again. */
    interface OnChange {
        void onChange(boolean pressed);
    }

    private static final int SHORTEST_MS = 150;

    private final View view;
    private final OnChange onChange;
    private final Runnable release;
    private long pressedAt;

    PressEffect(View view, OnChange onChange) {
        this.view = view;
        this.onChange = onChange;
        release = () -> onChange.onChange(false);
    }

    void setPressed(boolean pressed) {
        view.removeCallbacks(release);
        long now = SystemClock.uptimeMillis();
        if (pressed) {
            pressedAt = now;
            onChange.onChange(true);
        } else {
            view.postDelayed(release, Math.max(0, pressedAt + SHORTEST_MS - now));
        }
    }
}
