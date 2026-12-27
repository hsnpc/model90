package com.model90.metronome.stage;

import com.model90.metronome.MaelzelScale;
import com.model90.metronome.Settings;

/** Measures in which the two mechanical models differ, in stage units. */
final class ModelShape {

    static final ModelShape MODERN = new ModelShape(84, 398, 448, 54, 462, 66, 65.2f, 114, new float[][]{
        {-29.2f, 0, -0.45f, -0.89f}, {0, 0, 0, -1}, {29.2f, 0, 0.45f, -0.89f},
        {29.8f, 3, 1, 0}, {29.1f, 22, 1, 0.04f}, {28.4f, 41, 0.98f, 0.18f},
        {24.4f, 53.5f, 0.84f, 0.54f}, {14.2f, 63, 0.52f, 0.85f}, {0, 66, 0, 1},
        {-14.2f, 63, -0.52f, 0.85f}, {-24.4f, 53.5f, -0.84f, 0.54f}, {-28.4f, 41, -0.98f, 0.18f},
        {-29.1f, 22, -1, 0.04f}, {-29.8f, 3, -1, 0}
    });

    static final ModelShape CLASSIC = new ModelShape(95, 380, 436, 58, 450, 59, 58.2f, 122, new float[][]{
        {-31.2f, 0, -0.45f, -0.89f}, {0, 0, 0, -1}, {31.2f, 0, 0.45f, -0.89f},
        {24, 29.5f, 0.97f, 0.25f}, {16.5f, 59, 0.70f, 0.71f}, {0, 59, 0, 1},
        {-16.5f, 59, -0.70f, 0.71f}, {-24, 29.5f, -0.97f, 0.25f}
    });

    /** Bends the scale slightly, like the arc of a compound pendulum. */
    private static final double CURVE_BASE = 0.93;
    private static final double CURVE_BEND = 1 - CURVE_BASE;

    final float scaleTop;
    final float scaleBottom;
    /** Height of the shelf behind which the rod disappears. */
    final float shelfY;
    final float rodTop;
    /** Lower end of the part of the rod that casts a shadow inside the case. */
    final float rodBottom;
    final float weightHeight;
    /** Where the weight's shadow on the rod begins, below the top of the weight. */
    final float weightShadowY;
    /** The drag label never rises above this. */
    final float highestLabelY;
    /** Outline of the weight: position and outward direction of each corner. */
    final float[][] weightOutline;

    private ModelShape(float scaleTop, float scaleBottom, float shelfY, float rodTop, float rodBottom,
                       float weightHeight, float weightShadowY, float highestLabelY, float[][] weightOutline) {
        this.scaleTop = scaleTop;
        this.scaleBottom = scaleBottom;
        this.shelfY = shelfY;
        this.rodTop = rodTop;
        this.rodBottom = rodBottom;
        this.weightHeight = weightHeight;
        this.weightShadowY = weightShadowY;
        this.highestLabelY = highestLabelY;
        this.weightOutline = weightOutline;
    }

    static ModelShape of(boolean classic) {
        return classic ? CLASSIC : MODERN;
    }

    /**
     * Half the width of the Classic bracket at its top.
     *
     * @param wide whether it spans the scale plate with tempo terms
     */
    static double bracketTop(boolean wide) {
        return wide ? 33 : 28;
    }

    /** Half the width of the Classic bracket at its lower end. */
    static double bracketBottom(boolean wide) {
        return wide ? 39.2 : 34;
    }

    /** Position of a tempo along the scale, from 0 at the slowest to 1 at the fastest. */
    static double positionOf(double bpm) {
        double clamped = Math.max(Settings.MIN_BPM, Math.min(Settings.MAX_BPM, bpm));
        double u = (clamped - Settings.MIN_BPM) / (Settings.MAX_BPM - Settings.MIN_BPM);
        return u * (CURVE_BASE + CURVE_BEND * u);
    }

    /** Height at which the top edge of the weight marks the given tempo. */
    float yOf(double bpm) {
        return (float) (scaleTop + positionOf(bpm) * (scaleBottom - scaleTop));
    }

    double bpmAt(float y) {
        double position = (clampToScale(y) - scaleTop) / (scaleBottom - scaleTop);
        double u = (-CURVE_BASE + Math.sqrt(CURVE_BASE * CURVE_BASE + 4 * CURVE_BEND * position)) / (2 * CURVE_BEND);
        return Settings.MIN_BPM + u * (Settings.MAX_BPM - Settings.MIN_BPM);
    }

    float clampToScale(float y) {
        return Math.max(scaleTop, Math.min(scaleBottom, y));
    }

    static boolean isLeft(int mark) {
        for (int left : MaelzelScale.LEFT) {
            if (left == mark) return true;
        }
        return false;
    }
}
