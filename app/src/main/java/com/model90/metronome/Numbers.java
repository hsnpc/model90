package com.model90.metronome;

/** Small calculations that are needed in many places. */
public final class Numbers {

    private Numbers() {
    }

    /** The number itself, or the nearest one within the limits. */
    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    /** The number at a share of the way from one to another; 0 stands for the start and 1 for the end. */
    public static float between(float start, float end, float share) {
        return start + (end - start) * share;
    }
}
