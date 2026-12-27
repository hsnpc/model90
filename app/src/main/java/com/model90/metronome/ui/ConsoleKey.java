package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Transition;

/** A key of the digital console. It gives way a little under the finger. */
@SuppressLint("ViewConstructor")
final class ConsoleKey extends PushButton {

    /** What a held key does each time it repeats. */
    interface HeldStep {
        /** @return whether there is anything left to change */
        boolean change(int amount);
    }

    private static final int PRESS_MS = 75;
    private static final float PRESSED_SCALE = 0.985f;
    private static final float TRAVEL = 1.5f;
    private static final int HOLD_MS = 320;
    private static final int REPEAT_MS = 68;
    /** From then on a held key moves in larger steps. */
    private static final int SLOW_REPEATS = 12;
    private static final int LARGE_STEP = 5;

    private final Transition motion = new Transition(this, PRESS_MS);
    private Box raised;
    private Box pressed;
    /** How far the key has given way, 0 to 1. */
    private float depth;

    ConsoleKey(Context context) {
        super(context);
        font(800, 13.5f, 0.06f * 13.5f).wrapsFirst().changesAtOnce();
    }

    void setSurface(Box raised, Box pressed, int ink, int iconColor) {
        this.raised = raised;
        this.pressed = pressed;
        setSurface(isPressed() ? pressed : raised, ink, iconColor);
    }

    /** Acts when touched and repeats while held, after a while in larger steps. */
    static <T extends PushButton> T repeating(T key, HeldStep step) {
        key.repeatWhileHeld(HOLD_MS, REPEAT_MS, repeats -> step.change(repeats > SLOW_REPEATS ? LARGE_STEP : 1));
        return key;
    }

    @Override
    void showPressed(boolean pressed) {
        setBox(pressed ? this.pressed : raised);
        float from = depth;
        float to = pressed ? 1 : 0;
        motion.start(progress -> moveTo(from + (to - from) * progress));
    }

    private void moveTo(float depth) {
        this.depth = depth;
        setTranslationY(depth * TRAVEL * density);
        setScaleX(1 + depth * (PRESSED_SCALE - 1));
        setScaleY(1 + depth * (PRESSED_SCALE - 1));
    }
}
