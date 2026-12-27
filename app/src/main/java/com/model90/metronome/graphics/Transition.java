package com.model90.metronome.graphics;

import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

/**
 * Lets a view change from one look to another within a moment. Android's own animations depend on a system
 * setting that can shorten them or leave them out; a transition always takes the same time.
 */
public final class Transition {

    /** Starts and ends softly. */
    public static final Interpolator EASE = new PathInterpolator(0.25f, 0.1f, 0.25f, 1);

    public interface Step {
        /** @param progress how far the change has come, 0 to 1 */
        void show(float progress);
    }

    private final View view;
    private final float duration;
    private final Interpolator curve;
    private final Runnable frame = this::onFrame;
    private boolean waiting;
    private Step step;
    private long startTime;

    public Transition(View view, int milliseconds) {
        this(view, milliseconds, EASE);
    }

    public Transition(View view, int milliseconds, Interpolator curve) {
        this.view = view;
        this.curve = curve;
        duration = milliseconds;
    }

    /** Starts a change, which takes the place of one that is still going on. */
    public void start(Step step) {
        this.step = step;
        startTime = 0;
        step.show(curve.getInterpolation(0));
        waitForFrame();
    }

    /** Brings a change that is still going on to its end at once. */
    public void finish() {
        if (step == null) return;
        Step last = step;
        step = null;
        last.show(curve.getInterpolation(1));
    }

    private void waitForFrame() {
        if (waiting) return;
        waiting = true;
        view.postOnAnimation(frame);
    }

    private void onFrame() {
        waiting = false;
        if (step == null) return;
        long now = AnimationUtils.currentAnimationTimeMillis();
        if (startTime == 0) startTime = now;
        float progress = (now - startTime) / duration;
        if (progress >= 1) {
            finish();
        } else {
            step.show(curve.getInterpolation(progress));
            waitForFrame();
        }
    }
}
