package com.model90.metronome.digital;

/** Places of the beats on a display. More beats are drawn smaller and closer together. */
public final class BeatRow {

    public final float radius;
    public final float y;
    private final double start;
    private final double step;

    /** @param radii size of up to six, up to nine and more beats */
    BeatRow(int count, double y, double span, double largestStep, double... radii) {
        double chosen = radii[count <= 6 ? 0 : count <= 9 ? 1 : 2];
        radius = (float) chosen;
        this.y = (float) y;
        step = count == 1 ? 0 : Math.min(largestStep, (span - 2 * chosen) / (count - 1));
        start = DisplayArt.WIDTH / 2 - step * (count - 1) / 2;
    }

    public float x(int beat) {
        return Math.round((start + beat * step) * 10) / 10f;
    }
}
