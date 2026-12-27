package com.model90.metronome;

import java.util.Locale;

/** The traditional metronome scale: 39 tempo marks from 40 to 208 BPM and the Italian tempo terms. */
public final class MaelzelScale {

    /** Marks printed on the left side of the scale. */
    public static final int[] LEFT = {
        40, 44, 48, 52, 56, 60, 66, 72, 80, 88, 96, 104, 112, 120, 132, 144, 160, 176, 192, 208
    };
    /** Marks printed on the right side. */
    private static final int[] RIGHT = {
        42, 46, 50, 54, 58, 63, 69, 76, 84, 92, 100, 108, 116, 126, 138, 152, 168, 184, 200
    };
    /** All marks in ascending order; left and right alternate. */
    public static final int[] MARKS = new int[LEFT.length + RIGHT.length];

    static {
        for (int i = 0; i < LEFT.length; i++) MARKS[2 * i] = LEFT[i];
        for (int i = 0; i < RIGHT.length; i++) MARKS[2 * i + 1] = RIGHT[i];
    }

    /** An Italian tempo term, the tempo it is printed at and the highest one it stands for. */
    public static final class Term {
        public final String name;
        public final int printedAt;
        final int max;

        private Term(String name, int printedAt, int max) {
            this.name = name;
            this.printedAt = printedAt;
            this.max = max;
        }

        /** The term in upper and lower case, e.g. "Allegretto". */
        public String titleCase() {
            return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
        }
    }

    public static final Term[] TERMS = {
        new Term("LARGO", 42, 47),
        new Term("LENTO", 50, 53),
        new Term("ADAGIO", 56, 62),
        new Term("ANDANTE", 69, 71),
        new Term("ANDANTINO", 76, 83),
        new Term("MODERATO", 90, 99),
        new Term("ALLEGRETTO", 104, 115),
        new Term("ALLEGRO", 129, 143),
        new Term("VIVACE", 156, 167),
        new Term("PRESTO", 180, 195),
        new Term("PRESTISSIMO", 204, 208),
    };

    private MaelzelScale() {
    }

    public static Term termFor(int bpm) {
        for (Term term : TERMS) {
            if (bpm <= term.max) return term;
        }
        return TERMS[TERMS.length - 1];
    }

    public static int nearestMark(double bpm) {
        return MARKS[nearestIndex(bpm)];
    }

    /** The next mark above or below, or the same one at the end of the scale. */
    public static int step(int bpm, int direction) {
        return MARKS[Math.max(0, Math.min(MARKS.length - 1, nearestIndex(bpm) + direction))];
    }

    private static int nearestIndex(double bpm) {
        int best = 0;
        for (int i = 1; i < MARKS.length; i++) {
            if (Math.abs(bpm - MARKS[i]) < Math.abs(bpm - MARKS[best])) best = i;
        }
        return best;
    }
}
