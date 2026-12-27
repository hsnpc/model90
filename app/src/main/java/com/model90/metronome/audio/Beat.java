package com.model90.metronome.audio;

/** A beat as shown by the beat lamps. */
public final class Beat {
    public final double time;
    /** Position within the measure, starting with 0. */
    public final int inBar;
    public final boolean bell;
    /** Accent level of a digital beat, one of the constants in {@link BeatPattern}. */
    public final int level;

    Beat(double time, int inBar, boolean bell, int level) {
        this.time = time;
        this.inBar = inBar;
        this.bell = bell;
        this.level = level;
    }
}
