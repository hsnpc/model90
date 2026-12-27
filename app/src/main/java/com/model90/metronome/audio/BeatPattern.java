package com.model90.metronome.audio;

/** The beats to play, and how they sound. Immutable: a changed setting is applied by handing over a new instance. */
public final class BeatPattern {

    /** Order of the two escapement sounds of the mechanical models. */
    public enum TickSound {
        TICK_TOCK, TOCK_TICK, TICK_ONLY, TOCK_ONLY;

        /** @param swapped whether the tock takes the place of the tick */
        public static TickSound of(boolean single, boolean swapped) {
            if (single) return swapped ? TOCK_ONLY : TICK_ONLY;
            return swapped ? TOCK_TICK : TICK_TOCK;
        }

        /** Whether all beats sound the same. */
        public boolean isSingle() {
            return this == TICK_ONLY || this == TOCK_ONLY;
        }

        public boolean isSwapped() {
            return this == TOCK_TICK || this == TOCK_ONLY;
        }
    }

    /** Levels of a digital beat. */
    public static final int MUTED = 0;
    public static final int NORMAL = 1;
    public static final int ACCENT = 2;

    final boolean digital;

    // Mechanical Model 90
    final boolean wood;
    final TickSound tickSound;
    final int bellBeats;

    // Digital Model 100
    final boolean lcd;
    final int[] accents;
    final double[] subdivisions;
    final boolean muteHeadOnly;

    private BeatPattern(boolean digital, boolean wood, TickSound tickSound, int bellBeats,
                        boolean lcd, int[] accents, double[] subdivisions, boolean muteHeadOnly) {
        this.digital = digital;
        this.wood = wood;
        this.tickSound = tickSound;
        this.bellBeats = bellBeats;
        this.lcd = lcd;
        this.accents = accents;
        this.subdivisions = subdivisions;
        this.muteHeadOnly = muteHeadOnly;
    }

    /** @param bellBeats beats from one bell to the next, 0 for no bell */
    public static BeatPattern mechanical(boolean wood, TickSound tickSound, int bellBeats) {
        return new BeatPattern(false, wood, tickSound, bellBeats, false, null, null, false);
    }

    /**
     * @param accents      one level per beat of the measure
     * @param subdivisions positions within a beat, starting with 0
     * @param muteHeadOnly whether a muted beat still sounds its subdivisions
     */
    public static BeatPattern digital(boolean lcd, int[] accents, double[] subdivisions, boolean muteHeadOnly) {
        return new BeatPattern(true, false, TickSound.TICK_TOCK, 0,
            lcd, accents.clone(), subdivisions.clone(), muteHeadOnly);
    }

    boolean isEvenTick(int beat) {
        boolean even = Math.abs(beat) % 2 == 0;
        switch (tickSound) {
            case TOCK_TICK: return !even;
            case TICK_ONLY: return true;
            case TOCK_ONLY: return false;
            default: return even;
        }
    }
}
