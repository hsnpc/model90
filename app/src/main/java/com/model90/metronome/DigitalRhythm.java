package com.model90.metronome;

import java.util.ArrayList;
import java.util.List;

/** A rhythm to choose for the digital models: the notes into which every beat is divided. */
public final class DigitalRhythm {

    /** The pattern without subdivisions, which every set contains. */
    public static final String PLAIN = "quarter";

    private static final DigitalRhythm[] ALL = {
        new DigitalRhythm(PLAIN, 4, "Quarter", 0),
        new DigitalRhythm("eighth", 4, "Eighths", 0, 0.5),
        new DigitalRhythm("triplet", 4, "Triplets", 0, 1 / 3.0, 2 / 3.0),
        new DigitalRhythm("sixteenth", 4, "16ths", 0, 0.25, 0.5, 0.75),
        new DigitalRhythm("dotted", 6, "Dotted 8th", 0, 0.75),
        new DigitalRhythm("shuffle", 6, "Shuffle", 0, 2 / 3.0),
        new DigitalRhythm("invDotted", 9, "Scotch Snap", 0, 0.25),
        new DigitalRhythm("e2s", 9, "8th+2×16th", 0, 0.5, 0.75),
        new DigitalRhythm("s2e", 9, "2×16th+8th", 0, 0.25, 0.5),
    };

    public final String id;
    /** The smallest rhythm set (4, 6 or 9 patterns) that contains this one. */
    public final int tier;
    /** English name, which is also the key of its translations. */
    public final String name;
    /** Positions of the notes within one beat. */
    public final double[] notes;

    private DigitalRhythm(String id, int tier, String name, double... notes) {
        this.id = id;
        this.tier = tier;
        this.name = name;
        this.notes = notes;
    }

    /** The pattern with the given id, or null. */
    public static DigitalRhythm byId(String id) {
        for (DigitalRhythm rhythm : ALL) {
            if (rhythm.id.equals(id)) return rhythm;
        }
        return null;
    }

    public static List<DigitalRhythm> inTier(int tier) {
        List<DigitalRhythm> result = new ArrayList<>();
        for (DigitalRhythm rhythm : ALL) {
            if (rhythm.tier <= tier) result.add(rhythm);
        }
        return result;
    }
}
