package com.model90.metronome.touch;

import android.view.MotionEvent;

/**
 * Knows whether fingers have joined each other on the window. As in browsers none of them taps then, whichever views
 * they are on; dragging and holding goes on. Android tells every view only about the fingers on itself.
 */
public final class Fingers {

    private static boolean several;

    private Fingers() {
    }

    /** Has to see all touches of the window before the views do. */
    static void follow(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) several = false;
        else if (action == MotionEvent.ACTION_POINTER_DOWN) several = true;
    }

    /** Whether there has been more than one finger since the first one came down. */
    public static boolean areSeveral() {
        return several;
    }
}
