package com.model90.metronome.graphics;

/** Android describes blurs by a radius, this app by their standard deviation. */
public final class Blur {

    private Blur() {
    }

    /** The radius from which Android calculates the given standard deviation. */
    public static float radius(float deviation) {
        return (deviation - 0.5f) / 0.57735f;
    }
}
