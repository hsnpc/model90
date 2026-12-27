package com.model90.metronome.digital;

/** Measures of the OLED, in units of its drawing. Without the tempo bar at the bottom the dial is larger. */
final class OledLayout {

    // Beats
    final float beatY;
    final float beatSpan;
    final float beatStep;
    final double[] beatRadii;

    // Dial: ticks from the inside to the outside, the pointer on them, and the ring that can be touched
    final float dialY;
    final float longTick;
    final float shortTick;
    final float tickEnd;
    final float pointer;
    final float ringInner;
    final float ringOuter;

    // Tempo in the middle of the dial
    final float digitsY;
    final float digitsScale;
    /** Width of the lines in dp, whatever the size of the display. */
    final float digitsLine;
    final float unitY;
    final float unitSize;

    // Swinging light
    final String track;
    final float centreTop;
    final float centreBottom;
    final float swingY;
    final float swingWidth;
    final float swingLift;

    OledLayout(boolean bar) {
        beatY = bar ? 54 : 66;
        beatSpan = bar ? 286 : 298;
        beatStep = bar ? 34 : 41;
        beatRadii = bar ? new double[]{10.5, 9, 7.6} : new double[]{13.2, 11, 8.8};

        dialY = bar ? 156 : 184;
        longTick = bar ? 58.5f : 69.5f;
        shortTick = bar ? 61 : 72.5f;
        tickEnd = bar ? 67.5f : 80.5f;
        pointer = bar ? 63 : 75;
        ringInner = bar ? 34 : 38;
        ringOuter = bar ? 82 : 94;

        digitsY = bar ? 152.5f : 180;
        digitsScale = bar ? 0.75f : 0.89f;
        digitsLine = bar ? 7.5f : 8.9f;
        unitY = bar ? 186 : 220;
        unitSize = bar ? 9.5f : 10.5f;

        track = bar ? "M96 206Q166 222 236 206" : "M86 245Q166 263 246 245";
        centreTop = bar ? 209 : 248;
        centreBottom = bar ? 219 : 260;
        swingY = bar ? 214 : 254;
        swingWidth = bar ? 66 : 76;
        swingLift = bar ? 7.2f : 8.4f;
    }
}
