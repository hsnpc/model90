package com.model90.metronome.digital;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.model90.metronome.Settings;

/**
 * What one of the two digital models shows on its display. Sizes and positions are in the units of the drawing, which
 * is fitted into the display as a whole.
 */
public abstract class DisplayArt {

    /** Width of the drawing of both models. */
    public static final float WIDTH = 332;

    private static final String[] TERMS = {
        "GRAVE", "LARGO", "LENTO", "ADAGIO", "ANDANTE", "ANDANTINO", "MODERATO", "ALLEGRETTO", "ALLEGRO", "VIVACE",
        "PRESTO", "PRESTISSIMO", "PRESTISSISSIMO"
    };
    /** The fastest tempo of each term. */
    private static final int[] TERM_ENDS = {39, 47, 53, 62, 71, 83, 99, 115, 143, 167, 195, 239, 300};
    private static final int LONG_TERM = 12;

    /** Where the symbol of the rhythm can be touched, and where the volume. */
    public final RectF rhythmArea;
    public final RectF volumeArea;

    final Settings settings;
    final DigitalTheme theme;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    DisplayArt(Settings settings, DigitalTheme theme, RectF rhythmArea, RectF volumeArea) {
        this.settings = settings;
        this.theme = theme;
        this.rhythmArea = rhythmArea;
        this.volumeArea = volumeArea;
    }

    public abstract float height();

    /** Everything that stands still while the metronome runs, except for the rhythm. */
    public abstract void draw(Canvas canvas, boolean playing);

    /** The symbol of the rhythm, around the middle of its area. */
    public abstract void drawRhythm(Canvas canvas);

    /** Arrangement of the beats for their current number. */
    public abstract BeatRow beatRow();

    /** One beat of the row around the origin. */
    public abstract void drawBeat(Canvas canvas, float radius, int level, boolean lit);

    /** The reflection on the glass, which lies over everything else. */
    public abstract void drawReflection(Canvas canvas);

    /* --------------------------------------------------------------------- shared contents */

    /** The Italian term for the tempo; empty if the markings are switched off. */
    final String term() {
        if (!settings.tempoMarkings) return "";
        int index = 0;
        while (settings.digitalBpm > TERM_ENDS[index]) index++;
        return TERMS[index];
    }

    static boolean isLong(String term) {
        return term.length() > LONG_TERM;
    }

    final boolean isBoosted() {
        return settings.audibleVolume() > 100;
    }

    /** Number of volume bars that are lit; two of them are reserved for a boosted volume. */
    final int litVolumeBars(int all) {
        int volume = settings.audibleVolume();
        if (volume > 115) return all;
        if (volume > 100) return all - 1;
        return (int) Math.ceil(volume / 100.0 * (all - 2));
    }
}
