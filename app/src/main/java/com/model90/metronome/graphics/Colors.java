package com.model90.metronome.graphics;

import android.graphics.Color;

/** Color arithmetic with the rules of CSS. */
public final class Colors {

    public static final int BLACK = 0xFF000000;
    public static final int WHITE = 0xFFFFFFFF;

    private Colors() {
    }

    /** An opaque color from its six hex digits, e.g. {@code "1a2b3c"}. */
    public static int hex(String digits) {
        return 0xFF000000 | Integer.parseInt(digits, 16);
    }

    /** A list of opaque colors with one space between them. */
    public static int[] hexes(String list) {
        String[] parts = list.split(" ");
        int[] colors = new int[parts.length];
        for (int i = 0; i < parts.length; i++) colors[i] = hex(parts[i]);
        return colors;
    }

    public static int rgba(int red, int green, int blue, double alpha) {
        return Color.argb((int) Math.round(alpha * 255), red, green, blue);
    }

    public static int black(double alpha) {
        return rgba(0, 0, 0, alpha);
    }

    public static int white(double alpha) {
        return rgba(255, 255, 255, alpha);
    }

    /** The color with its opacity multiplied, like {@code color-mix(in srgb, color alpha, transparent)}. */
    public static int fade(int color, double alpha) {
        return Color.argb((int) Math.round(Color.alpha(color) * alpha),
            Color.red(color), Color.green(color), Color.blue(color));
    }

    /** {@code color-mix(in srgb, a share, b)}: colors weigh in by their opacity. */
    public static int mix(int a, double share, int b) {
        double weightA = Color.alpha(a) / 255.0 * share;
        double weightB = Color.alpha(b) / 255.0 * (1 - share);
        double alpha = weightA + weightB;
        if (alpha <= 0) return 0;
        return Color.argb((int) Math.round(alpha * 255),
            (int) Math.round((Color.red(a) * weightA + Color.red(b) * weightB) / alpha),
            (int) Math.round((Color.green(a) * weightA + Color.green(b) * weightB) / alpha),
            (int) Math.round((Color.blue(a) * weightA + Color.blue(b) * weightB) / alpha));
    }
}
