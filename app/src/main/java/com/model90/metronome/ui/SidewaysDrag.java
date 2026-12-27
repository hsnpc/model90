package com.model90.metronome.ui;

/** Counts the steps that a finger makes while it travels to the left or right. */
final class SidewaysDrag {

    private float stepLength;
    private float lastX;
    private float rest;

    void begin(float x, float stepLength) {
        this.stepLength = stepLength;
        lastX = x;
        rest = 0;
    }

    /** Number of steps since the last call, negative to the left. */
    int moveTo(float x) {
        rest += x - lastX;
        lastX = x;
        int steps = (int) (rest / stepLength);
        rest -= steps * stepLength;
        return steps;
    }
}
