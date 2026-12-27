package com.model90.metronome.stage;

import static com.model90.metronome.Numbers.clamp;

import android.graphics.Canvas;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Settings.Shadows;
import com.model90.metronome.Theme;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/**
 * The words beside the levers: how often the bell rings, and what a turn of the winding key does. They get smaller if
 * there is not enough room for them. All sizes and positions are in stage units.
 */
final class LeverLabels {

    private static final double BELL_SIZE = 14.25;
    private static final double KEY_SIZE = 16.5;
    private static final double SMALLEST_SIZE = 9.5;
    /** Excess width that nobody notices. */
    private static final float TOLERANCE = 0.5f;

    private final Metronome metronome;
    private final Settings settings;
    /** The drawing that the words belong to. */
    private MetronomeArt art;
    private String bellText;
    private TextStyle bellStyle;
    private String keyText;
    private TextStyle keyStyle;
    /** Outline that sets the word off from complex shadows; null without them. */
    private TextStyle keyHalo;

    LeverLabels(Metronome metronome) {
        this.metronome = metronome;
        settings = metronome.settings;
    }

    /**
     * Shows the current setting of the bell and whether the metronome runs.
     *
     * @param bellRoom room for the word for the bell, of which 46 units can always be used and 136 at most
     * @param keyRoom  room for the word for the winding key, in the same way from 50 to 140 units
     */
    void update(MetronomeArt art, Theme theme, float bellRoom, float keyRoom) {
        this.art = art;
        updateBell(theme, clamp(bellRoom, 46, 136));
        updateKey(theme, clamp(keyRoom, 50, 140));
    }

    private void updateBell(Theme theme, float room) {
        int beats = settings.bellBeats;
        bellText = beats == 0 ? metronome.texts().get("BELL OFF")
            : metronome.texts().get("BELL {beats}", "beats", beats);
        TextStyle style = TextStyle.sans(700, BELL_SIZE).anchor(art.bellDirection < 0 ? Anchor.END : Anchor.START)
            .color(beats == 0 ? theme.stageInk : settings.extendedBell ? theme.stageBell : theme.stageBasicBell);
        bellStyle = fitted(style, bellText, room, 0.5);
    }

    private void updateKey(Theme theme, float room) {
        boolean playing = metronome.isPlaying();
        keyText = metronome.texts().get(playing ? "STOP" : "START");
        TextStyle style = TextStyle.sans(800, KEY_SIZE).color(playing ? theme.stageStop : theme.stageStart);
        keyStyle = fitted(style, keyText, room, 0.7);
        keyHalo = settings.shadows != Shadows.COMPLEX ? null
            : fitted(TextStyle.sans(800, KEY_SIZE).color(theme.stageHalo).outline(4.2), keyText, room, 0.7);
    }

    /** Shrinks a word step by step until it fits: smaller type, tighter spacing, finally narrower letters. */
    private TextStyle fitted(TextStyle style, String word, float room, double regularSpacing) {
        double spacing = metronome.texts().rightToLeft ? 0 : regularSpacing; // Joined letters must not be spaced.
        float width = style.spacing(spacing).width(word);
        if (width <= room + TOLERANCE) return style;
        double ratio = room / width;
        double fitting = Math.floor(style.size() * ratio * 20) / 20;
        style.size(Math.max(SMALLEST_SIZE, fitting)).spacing(ratio < 0.88 ? 0 : Math.min(spacing, 0.25));
        width = style.width(word);
        return width > room + TOLERANCE ? style.stretch(room / width) : style;
    }

    /* ---------------------------------------------------------------------------- painting */

    void drawBell(Canvas canvas) {
        bellStyle.draw(canvas, bellText, art.bellLabelX, art.bellLabelY);
    }

    void drawKey(Canvas canvas) {
        if (keyHalo != null) keyHalo.draw(canvas, keyText, art.keyLabelX, art.keyLabelY);
        keyStyle.draw(canvas, keyText, art.keyLabelX, art.keyLabelY);
    }

    /* ------------------------------------------------------------------------------- touch */

    /** Whether a point is on the word for the bell. */
    boolean isOnBell(float x, float y) {
        float width = bellStyle.width(bellText);
        float left = art.bellDirection < 0 ? art.bellLabelX - width : art.bellLabelX;
        return isOnLine(x, y, left, left + width, art.bellLabelY, 13);
    }

    /** Whether a point is on the word for the winding key. */
    boolean isOnKey(float x, float y) {
        float right = art.keyLabelX + keyStyle.width(keyText);
        return isOnLine(x, y, art.keyLabelX, right, art.keyLabelY, 15);
    }

    private static boolean isOnLine(float x, float y, float left, float right, float baseline, float height) {
        return x >= left && x <= right && y >= baseline - height && y <= baseline + 4;
    }
}
