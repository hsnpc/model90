package com.model90.metronome.stage;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import android.graphics.Path;

import com.model90.metronome.Theme;
import com.model90.metronome.graphics.Gradient;
import com.model90.metronome.graphics.Scene;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/**
 * The fixed drawings a metronome is put together from, back to front. All coordinates are in the 460 x 648
 * units of the stage; the pendulum swings around ({@link #PIVOT_X}, {@link #PIVOT_Y}).
 */
final class MetronomeArt {

    static final float WIDTH = 460;
    static final float HEIGHT = 648;
    static final float PIVOT_X = 230;
    static final float PIVOT_Y = 484;

    /** Wing of the Modern winding key, and the recess in it. */
    static final String MODERN_KEY = "M 404 507 C 426 507, 442 517, 442 530 C 442 543, 426 553, 404 553"
        + " C 400 553, 398 549, 399 544 L 402 536 L 402 524 L 399 516 C 398 511, 400 507, 404 507 Z";
    static final String MODERN_KEY_INSET = "M 412 516 C 424 517, 432 523, 432 530 C 432 537, 424 543, 412 544"
        + " C 409 544, 408 541, 408 537 L 408 523 C 408 519, 409 516, 412 516 Z";

    final Scene ground = new Scene();
    /** Pull rod of the bell, drawn at rest; it moves out by the pull distance. */
    final Scene bellRod = new Scene();
    final Scene bellMount = new Scene();
    final Scene keyShaft = new Scene();
    /** Wing of the winding key; it flips around {@link #keyCenterY}. */
    final Scene keyWing = new Scene();
    final Scene keyMount = new Scene();
    final Scene housing = new Scene();
    /** Shadow of the top clip on the latched rod. */
    final Scene clipContact = new Scene();
    final Scene clip = new Scene();
    final Scene front = new Scene();

    /** Direction in which the bell rod is pulled: -1 to the left, 1 to the right. */
    final int bellDirection;
    final float bellLabelX;
    final float bellLabelY;
    final float keyCenterY;
    final float keyLabelX;
    final float keyLabelY;

    private final Theme theme;
    private final boolean simpleShadows;
    private final boolean complexShadows;

    /** @param wideBracket whether the Classic bracket spans the wider scale plate with tempo terms */
    MetronomeArt(Theme theme, boolean simpleShadows, boolean complexShadows, boolean wideBracket) {
        this.theme = theme;
        this.simpleShadows = simpleShadows;
        this.complexShadows = complexShadows;
        if (simpleShadows) {
            ground.ellipse(230, 623, 176, 17).fill(Gradient.radial()
                .stop(0, black(0.88)).stop(0.65, black(0.48)).stop(1, black(0)));
        }
        if (theme.classic) {
            bellDirection = 1;
            bellLabelX = 374;
            bellLabelY = 458;
            keyCenterY = 554;
            keyLabelX = 386;
            keyLabelY = 590;
            classicLevers();
            classicHousing(wideBracket);
            classicClip(wideBracket);
            classicFront();
        } else {
            bellDirection = -1;
            bellLabelX = 76;
            bellLabelY = 507;
            keyCenterY = 530;
            keyLabelX = 383;
            keyLabelY = 498;
            modernLevers();
            modernHousing();
            modernClip();
            modernFront();
        }
    }

    /* ----------------------------------------------------------------------------- Modern */

    private void modernLevers() {
        for (int x : new int[]{100, 324}) {
            ground.rect(x, 608, 36, 12, 5).fill(theme.footFill).stroke(theme.footStroke, 0.85);
            ground.line(x + 4, 612.7, x + 32, 612.7).stroke(theme.footHighlight, 0.85).roundCaps();
        }

        Gradient chrome = Gradient.vertical()
            .stop(0, hex("f3f4f6")).stop(0.30, hex("d1d5db")).stop(0.55, hex("6b7280"))
            .stop(0.82, hex("e5e7eb")).stop(1, hex("4b5563"));
        int notch = hex("374151");
        int deepNotch = hex("1e293b");
        bellRod.rect(71.5, 525, 78, 10, 1.8).fill(chrome).stroke(hex("1f2937"), 0.7);
        for (double x : new double[]{78.8, 83.7, 88.5, 93.4, 103.1, 108.0, 112.8, 122.6, 127.4}) {
            bellRod.line(x, 525, x, 535).stroke(notch, 0.95);
        }
        for (double x : new double[]{98.3, 117.7}) bellRod.line(x, 525, x, 535).stroke(deepNotch, 1.35);
        bellRod.rect(57.5, 518, 14, 24, 3.8).fill(chrome).stroke(notch, 0.9);
        bellRod.line(61.5, 520, 61.5, 540).stroke(white(0.48), 1);
        bellMount.path("M 76 517 L 87 514 L 83 545 L 73 542 Z").fill(theme.shellMid).stroke(theme.shellEdge, 1);

        if (complexShadows) keyShaft.rect(376, 524, 31, 12, 2).stroke(theme.stageHalo, 3.2);
        keyShaft.rect(376, 524, 31, 12, 2).fill(chrome).stroke(hex("1f2937"), 0.8);
        keyShaft.ellipse(406, 530, 3.5, 6).fill(hex("d1d5db")).stroke(notch, 0.8);

        if (complexShadows) keyWing.path(MODERN_KEY).stroke(theme.stageHalo, 3.9).roundJoins();
        keyWing.path(MODERN_KEY).fill(chrome)
            .stroke(complexShadows ? hex("1b222d") : notch, complexShadows ? 1.3 : 1.1);
        keyWing.path(MODERN_KEY_INSET).fill(fade(hex("26292e"), 0.42));
        keyWing.path("M 405 510 C 423 510, 437 518, 439 528").stroke(white(0.75), 1.3).roundCaps();
        keyMount.path("M 373 514 L 384 517 L 387 542 L 377 545 Z").fill(theme.shellLower).stroke(theme.shellEdge, 1);
    }

    private Gradient modernLeftBevel() {
        return Gradient.linear(0, 0, 1, 0.3)
            .stop(0, theme.shellHighlight).stop(0.45, theme.shellUpper).stop(1, theme.shellLower);
    }

    private Gradient modernRightBevel() {
        return Gradient.linear(0, 0, 1, 0.3)
            .stop(0, theme.shellMid).stop(0.55, theme.shellShadow).stop(1, theme.shellEdge);
    }

    private void modernHousing() {
        // Cap and the four faces of the upper pyramid
        housing.polygon("175,24 285,24 294,35.4 282,38.5 178,38.5 166,35.4")
            .fill(Gradient.vertical()
                .stop(0, theme.shellHighlight).stop(0.55, theme.shellMid).stop(1, theme.shellShadow))
            .stroke(theme.shellEdge, 0.5);
        housing.polygon("166,35 178,38 115.1,448 98,448").fill(modernLeftBevel());
        housing.polygon("294,35 282,38 344.9,448 362,448").fill(modernRightBevel());
        housing.polygon("178,38 282,38 344.9,448 115.1,448").fill(Gradient.linear(0.18, 0, 0.82, 1)
            .stop(0, theme.shellUpper).stop(0.35, theme.shellMid)
            .stop(0.80, theme.shellLower).stop(1, theme.shellShadow));
        housing.path("M 166.4 35.2 L 178 38.2 L 282 38.2 L 293.6 35.2").stroke(white(0.32), 0.95);
        housing.line(178, 38, 115.1, 448).stroke(white(0.16), 1);
        housing.line(282, 38, 344.9, 448).stroke(black(0.45), 1);

        // Recess of the scale
        housing.polygon("185,46 275,46 271,50 189,50").fill(black(0.52));
        housing.polygon("185,46 189,50 142,444 129,448").fill(Gradient.linear(0, 0, 1, 0.15)
            .stop(0, theme.cheekLeft).stop(1, theme.shellEdge));
        housing.polygon("275,46 271,50 318,444 331,448").fill(Gradient.linear(0, 0, 1, 0.15)
            .stop(0, theme.cheekRight).stop(1, theme.shellMid));
        housing.polygon("189,50 271,50 318,444 142,444").fill(Gradient.vertical()
            .stop(0, theme.wellLight).stop(0.58, theme.wellDark).stop(1, theme.grooveLight));
        housing.line(185, 46, 129, 448).stroke(white(0.08), 0.9);
        housing.line(189, 50, 142, 444).stroke(black(0.48), 1.2);
        housing.line(271, 50, 318, 444).stroke(white(0.12), 1.0);

        if (simpleShadows) {
            housing.polygon("214,46 251.6,46 248.6,79.2 220.2,79.2 216.2,75.0")
                .fill(fade(theme.umbra, theme.penumbraOpacity));
            housing.polygon("215.5,46.5 250.2,46.5 247.2,77.8 221.2,77.8 217.0,75.0")
                .fill(fade(theme.umbra, theme.umbraOpacity));
        }

        // Slot the rod disappears into
        housing.polygon("131,441 329,441 334,455 126,455").fill(hex("050608"));
        housing.line(132, 442, 328, 442).stroke(black(0.95), 2.2);
    }

    private void modernClip() {
        clipContact.rect(223.3, 75, 13.4, 3.2, 0).fill(rgba(8, 11, 16, 0.40));
        clip.polygon("212,38 248,38 250,43.2 246,44.8 214,44.8 210,43.2")
            .fill(theme.shellHighlight).stroke(theme.shellEdge, 0.65);
        clip.polygon("210,43.2 214.3,44.5 217.3,75 213.5,73").fill(theme.shellUpper).stroke(theme.shellEdge, 0.55);
        clip.polygon("250,43.2 245.7,44.5 242.7,75 246.5,73").fill(theme.shellShadow).stroke(theme.shellEdge, 0.55);
        clip.polygon("214,44.5 246,44.5 243,75 217,75")
            .fill(Gradient.vertical().stop(0, theme.shellHighlight).stop(0.22, theme.shellMid)
                .stop(0.88, theme.shellShadow).stop(1, theme.shellEdge))
            .stroke(theme.shellEdge, 0.8).roundJoins();
        clip.line(214.5, 45.1, 245.5, 45.1).stroke(white(0.34), 1.05);
        clip.line(217.5, 74.4, 242.5, 74.4).stroke(black(0.45), 0.8);
    }

    private void modernFront() {
        front.polygon("98,448 113.9,456 90,612 72,606").fill(modernLeftBevel());
        front.polygon("362,448 346.1,456 370,612 388,606").fill(modernRightBevel());
        front.path("M 98 448 L 131 448 L 135 453 L 325 453 L 329 448 L 362 448 L 346.1 456.5 L 113.9 456.5 Z")
            .fill(Gradient.vertical()
                .stop(0, theme.shellHighlight).stop(0.62, theme.shellUpper).stop(1, theme.shellMid));
        front.line(135, 452.8, 325, 452.8).stroke(black(0.68), 1.3);
        front.polygon("113.9,456 346.1,456 370,612 90,612").fill(Gradient.linear(0.2, 0, 0.8, 1)
            .stop(0, theme.shellUpper).stop(0.18, theme.shellMid)
            .stop(0.78, theme.shellLower).stop(1, theme.shellShadow));
        front.line(113.9, 456.5, 346.1, 456.5).stroke(white(0.24), 1.15);
        front.line(113.9, 456.5, 90, 612).stroke(white(0.14), 1.0);
        front.line(346.1, 456.5, 370, 612).stroke(black(0.45), 1.0);
        front.line(90, 611.5, 370, 611.5).stroke(black(0.82), 1.5);
        int ink = fade(theme.bodyInk, 0.9);
        front.text(TextStyle.sans(800, 15.8).spacing(2.5).color(ink).anchor(Anchor.MIDDLE), "MAELZEL", 230, 540);
        front.text(TextStyle.sans(600, 7.9).spacing(2.2).color(ink).anchor(Anchor.MIDDLE),
            "MODEL 90 · QUARTZ SYNC", 230, 555);
    }

    /* ---------------------------------------------------------------------------- Classic */

    private Gradient metal() {
        return Gradient.linear(0.1, 0, 0.9, 1)
            .stop(0, theme.metal[0]).stop(0.26, theme.metal[1]).stop(0.65, theme.metal[2]).stop(1, theme.metal[3]);
    }

    private Gradient keyMetal() {
        return Gradient.vertical()
            .stop(0, theme.keyMetal[0]).stop(0.28, theme.keyMetal[1]).stop(0.58, theme.keyMetal[2])
            .stop(0.84, theme.keyMetal[3]).stop(1, theme.keyMetal[4]);
    }

    private Gradient woodLeftBevel() {
        return Gradient.linear(0, 0, 1, 0.25)
            .stop(0, theme.woodBevelLeft[0]).stop(0.48, theme.woodBevelLeft[1]).stop(1, theme.woodBevelLeft[2]);
    }

    private Gradient woodRightBevel() {
        return Gradient.linear(0, 0, 1, 0.25)
            .stop(0, theme.woodBevelRight[0]).stop(0.55, theme.woodBevelRight[1]).stop(1, theme.woodBevelRight[2]);
    }

    private int edge(double alpha) {
        return fade(theme.woodEdge, alpha);
    }

    private void classicLevers() {
        Gradient foot = Gradient.linear(0, 0, 1, 0.4)
            .stop(0, theme.woodFoot[0]).stop(0.45, theme.woodFoot[1]).stop(1, theme.woodFoot[2]);
        ground.polygon("95,610 133,610 130,621 98,621").fill(foot).stroke(hex("190d05"), 0.9).roundJoins();
        ground.line(97, 611.3, 131, 611.3).stroke(edge(0.26), 0.9);
        ground.polygon("327,610 365,610 362,621 330,621").fill(foot).stroke(hex("190d05"), 0.9).roundJoins();
        ground.line(329, 611.3, 363, 611.3).stroke(edge(0.26), 0.9);

        int stroke = theme.metalStroke;
        int notch = hex("1c150c");
        bellRod.rect(300, 473, 77, 10, 1.8).fill(metal()).stroke(stroke, 0.75);
        for (double x : new double[]{370.5, 365.6, 360.8, 355.9, 346.2, 341.3, 336.5, 326.8, 321.9}) {
            bellRod.line(x, 473, x, 483).stroke(fade(notch, 0.55), 0.9);
        }
        for (double x : new double[]{351.1, 331.6}) bellRod.line(x, 473, x, 483).stroke(fade(notch, 0.85), 1.3);
        bellRod.rect(374, 469.5, 4.5, 17, 1.5).fill(keyMetal()).stroke(stroke, 0.7);
        bellRod.rect(378, 466, 12.5, 24, 3.6).fill(metal()).stroke(stroke, 0.9);
        bellRod.line(386.5, 468, 386.5, 488).stroke(white(0.52), 1);
        bellMount.path("M 359.5 463 L 369.5 466 L 372.5 491 L 362.5 493 Z").fill(keyMetal()).stroke(stroke, 0.9);

        if (complexShadows) keyShaft.rect(372, 549.5, 22, 9, 2).stroke(theme.stageHalo, 3.1);
        keyShaft.rect(372, 549.5, 22, 9, 2).fill(keyMetal()).stroke(stroke, 0.8);
        if (complexShadows) {
            keyWing.circle(408, 554, 19.4).stroke(theme.stageHalo, 2.0);
            keyWing.circle(408, 554, 11.8).stroke(theme.stageHalo, 1.4);
        }
        keyWing.circle(408, 554, 15.5).stroke(keyMetal(), 5.4);
        keyWing.circle(408, 554, 18.2).stroke(stroke, 0.85);
        keyWing.circle(408, 554, 12.8).stroke(stroke, 0.8);
        keyWing.circle(392.5, 554, 4.2).fill(keyMetal()).stroke(stroke, 0.8);
        keyWing.path("M 397 542.5 A 15.5 15.5 0 0 1 421 545.5").stroke(white(0.62), 1.15).roundCaps();
        keyMount.path("M 372.5 540 L 381.5 542 L 384.5 566 L 375.5 568 Z").fill(keyMetal()).stroke(stroke, 0.9);
    }

    private void classicHousing(boolean wideBracket) {
        // The sides reach a little under the front. Between two soft edges the background would shine through.
        housing.polygon("172.9,47 182.1,51 119.3,436 102.7,436").fill(woodLeftBevel());
        housing.polygon("287.1,47 277.9,51 340.7,436 357.3,436").fill(woodRightBevel());
        String frame = "181.5,51 278.5,51 341.3,436 118.7,436";
        housing.polygon(frame).fill(Gradient.linear(0.12, 0, 0.88, 1)
            .stop(0, theme.woodFront[0]).stop(0.28, theme.woodFront[1])
            .stop(0.68, theme.woodFront[2]).stop(1, theme.woodFront[3]));
        housing.polygon(frame).fill(fade(hex("0c0602"), 0.18));
        housing.clip("172.9,47 187,51 130,436 102.7,436");
        railGrain(181, 116, 0.4);
        housing.endClip();
        housing.clip("273,51 287.1,47 357.3,436 330,436");
        railGrain(279, 344, 1.9);
        housing.endClip();
        housing.line(181.5, 51, 118.7, 436).stroke(edge(0.22), 0.95);
        housing.line(278.5, 51, 341.3, 436).stroke(fade(hex("120903"), 0.55), 0.95);

        // Ebonized recess
        housing.polygon("187,51 190.5,55 139,429 130,433").fill(Gradient.linear(0, 0, 1, 0.1)
            .stop(0, theme.woodInnerLeft[0]).stop(1, theme.woodInnerLeft[1]));
        housing.polygon("273,51 269.5,55 321,429 330,433").fill(Gradient.linear(0, 0, 1, 0.1)
            .stop(0, theme.woodInnerRight[0]).stop(1, theme.woodInnerRight[1]));
        housing.polygon("190.5,55 269.5,55 321,429 139,429").fill(Gradient.vertical()
            .stop(0, hex("221a15")).stop(0.5, hex("15100d")).stop(1, hex("0b0806")));
        housing.clip("187,51 273,51 330,433 130,433");
        for (int i = 0; i < 9; i++) {
            housing.rect(144 + i * 21, 50, 8 + (i % 3) * 3, 392, 0)
                .fill(i % 2 == 0 ? fade(hex("070504"), 0.18) : fade(hex("31231b"), 0.10));
        }
        housing.endClip();
        housing.line(190.5, 55, 139, 429).stroke(black(0.65), 1.3);
        housing.line(269.5, 55, 321, 429).stroke(edge(0.16), 1.0);
        housing.polygon("181,51 279,51 277.5,60 182.5,60").fill(Gradient.vertical()
            .stop(0, fade(hex("090402"), 0.60)).stop(1, fade(hex("090402"), 0)));

        // Protruding pyramid roof
        housing.polygon("172.9,47 177.8,47 181.5,51").fill(hex("1a0d05"));
        housing.polygon("177.8,47 282.2,47 278.5,51 181.5,51").fill(hex("0f0702"));
        housing.polygon("282.2,47 287.1,47 278.5,51").fill(hex("0b0501"));
        housing.polygon("230,19 175,35.5 179.8,34.8").fill(woodLeftBevel());
        housing.polygon("230,19 280.2,34.8 285,35.5").fill(woodRightBevel());
        housing.polygon("230,19 280.2,34.8 179.8,34.8").fill(Gradient.linear(0.15, 0, 0.85, 1)
            .stop(0, theme.woodCap[0]).stop(0.45, theme.woodCap[1])
            .stop(0.88, theme.woodCap[2]).stop(1, theme.woodCap[3]));
        housing.polygon("175,35.5 179.8,34.8 177.8,47 172.9,47").fill(woodLeftBevel());
        housing.polygon("179.8,34.8 280.2,34.8 282.2,47 177.8,47").fill(Gradient.horizontal()
            .stop(0, theme.woodRim[0]).stop(0.26, theme.woodRim[1])
            .stop(0.72, theme.woodRim[2]).stop(1, theme.woodRim[3]));
        housing.polygon("280.2,34.8 285,35.5 287.1,47 282.2,47").fill(woodRightBevel());
        housing.clip("230,19 285,35.5 287.1,47 172.9,47 175,35.5");
        capGrain();
        housing.endClip();
        housing.path("M 175.2 35.5 L 179.8 34.9 L 280.2 34.9 L 284.8 35.5").stroke(edge(0.38), 0.95);
        housing.line(177.8, 46.8, 282.2, 46.8).stroke(edge(0.22), 0.85);
        housing.line(172.9, 47.2, 287.1, 47.2).stroke(hex("140903"), 1.15);

        if (simpleShadows) {
            double top = ModelShape.bracketTop(wideBracket);
            double bottom = ModelShape.bracketBottom(wideBracket);
            housing.path("M " + (232 - top) + " 52 L " + (232 + top) + " 52 L " + (232.2 + bottom)
                + " 89.2 L 240.2 89.2 L 240.2 69.8 L 225.8 69.8 L 225.8 89.2 L " + (232.2 - bottom) + " 89.2 Z")
                .fill(fade(hex("080604"), 0.34));
        }
        housing.polygon("139,428 321,428 326,438 134,438").fill(hex("050403"));
    }

    /** Outline of the inverted-U bracket that holds the rod. */
    static String bracket(boolean wide) {
        double top = ModelShape.bracketTop(wide);
        double bottom = ModelShape.bracketBottom(wide);
        return "M " + (PIVOT_X - top) + " 51.2 L " + (PIVOT_X + top) + " 51.2 L " + (PIVOT_X + bottom)
            + " 88 L 237.6 88 L 237.6 69.8 Q 237.6 68.0 235.8 68.0 L 224.2 68.0 Q 222.4 68.0 222.4 69.8 L 222.4 88 L "
            + (PIVOT_X - bottom) + " 88 Z";
    }

    private void classicClip(boolean wide) {
        clipContact.path("M 223.2 68.0 L 236.8 68.0 L 236.8 70.3 L 225.4 70.3 L 225.4 88 L 223.2 88 Z")
            .fill(rgba(9, 8, 7, 0.42));
        clip.path(bracket(wide)).fill(metal()).stroke(theme.metalStroke, 0.95).roundJoins();
        double top = ModelShape.bracketTop(wide);
        clip.line(PIVOT_X - top + 1, 52.3, PIVOT_X + top - 1, 52.3).stroke(white(0.65), 0.95);
        double offset = wide ? 21.5 : 18.5;
        for (double x : new double[]{PIVOT_X - offset, PIVOT_X + offset}) {
            clip.circle(x + 0.7, 65.8, 4.0).fill(fade(hex("140e06"), 0.38));
            clip.circle(x, 65.0, 3.8).fill(metal()).stroke(theme.metalStroke, 0.8);
            clip.circle(x - 1.1, 63.9, 1.1).fill(white(0.82));
        }
    }

    private void classicFront() {
        front.polygon("102.7,436 118.2,442.5 90.6,612 72,606").fill(woodLeftBevel());
        front.polygon("357.3,436 341.8,442.5 369.4,612 388,606").fill(woodRightBevel());
        front.path("M 102.7 436 L 134 436 L 138 440.2 L 322 440.2 L 326 436 L 357.3 436 L 342.4 442.8 L 117.6 442.8 Z")
            .fill(Gradient.vertical()
                .stop(0, theme.woodLedge[0]).stop(0.55, theme.woodLedge[1]).stop(1, theme.woodLedge[2]));
        front.line(138, 440.0, 322, 440.0).stroke(black(0.68), 1.2);

        String apron = "117.6,442.5 342.4,442.5 370,612 90,612";
        front.polygon(apron).fill(Gradient.linear(0.14, 0, 0.86, 1)
            .stop(0, theme.woodApron[0]).stop(0.24, theme.woodApron[1]).stop(0.66, theme.woodApron[2])
            .stop(0.94, theme.woodApron[3]).stop(1, theme.woodApron[4]));
        front.clip(apron);
        apronGrain();
        front.endClip();
        front.polygon(apron).fill(Gradient.linear(0.08, 0, 0.78, 0.92)
            .stop(0, rgba(255, 232, 201, 0.15)).stop(0.34, rgba(255, 220, 176, 0.04))
            .stop(0.70, black(0.04)).stop(1, black(0.22)));
        front.line(117.6, 442.8, 342.4, 442.8).stroke(edge(0.34), 1.15);
        front.line(117.6, 442.8, 90, 612).stroke(edge(0.16), 0.95);
        front.line(342.4, 442.8, 370, 612).stroke(black(0.45), 0.95);
        front.line(90, 611.5, 370, 611.5).stroke(fade(hex("120903"), 0.85), 1.5);

        // Engraved plaque
        front.polygon("183.5,517.6 278.5,517.6 282.5,521.6 282.5,535.6 278.5,539.6 183.5,539.6 179.5,535.6 179.5,521.6")
            .fill(fade(hex("120903"), 0.45));
        front.polygon("182.5,516 277.5,516 281.5,520 281.5,534 277.5,538 182.5,538 178.5,534 178.5,520")
            .fill(metal()).stroke(theme.metalStroke, 0.9);
        front.polygon("184.5,518.4 275.5,518.4 278.8,521.7 278.8,532.3 275.5,535.6 184.5,535.6 181.2,532.3 181.2,521.7")
            .stroke(fade(theme.metalStroke, 0.55), 0.65);
        front.circle(187.5, 527, 1.35).fill(fade(hex("1b1208"), 0.72));
        front.circle(272.5, 527, 1.35).fill(fade(hex("1b1208"), 0.72));
        front.text(plaqueText(theme.plaqueEtch), "MAELZEL", 230, 530.9);
        front.text(plaqueText(theme.plaqueInk), "MAELZEL", 230, 530.2);
    }

    private static TextStyle plaqueText(int color) {
        return TextStyle.serif(700, false, 9.8).spacing(2.1).color(color).anchor(Anchor.MIDDLE);
    }

    /* ------------------------------------------------------------------------- wood grain */

    /** Smooth diagonal ribbons that never cross, with a fine line along the middle of each. */
    private void apronGrain() {
        int[] levels = {428, 446, 464, 482, 500, 518, 536, 554, 572, 590, 608, 626};
        for (int k = 0; k < levels.length - 1; k++) {
            boolean dark = k % 2 == 0;
            Path ribbon = new Path();
            Path middle = new Path();
            for (int x = 70; x <= 390; x += 10) {
                float upper = apronWave(x, levels[k], k);
                float centre = (upper + apronWave(x, levels[k + 1], k + 1)) / 2;
                if (x == 70) {
                    ribbon.moveTo(x, upper);
                    middle.moveTo(x, centre);
                } else {
                    ribbon.lineTo(x, upper);
                    middle.lineTo(x, centre);
                }
            }
            for (int x = 390; x >= 70; x -= 10) ribbon.lineTo(x, apronWave(x, levels[k + 1], k + 1));
            ribbon.close();
            front.path(ribbon).fill(grain(dark, dark ? 0.072 + (k % 3) * 0.018 : 0.052));
            front.path(middle).stroke(grain(dark, dark ? 0.095 : 0.060), dark ? 1.15 : 0.85).roundCaps();
        }
    }

    private static float apronWave(int x, int level, int index) {
        double u = (x - 70) / 320.0;
        return (float) (level - 26 * (u - 0.5)
            + 11.5 * Math.sin(u * Math.PI * 1.35 + 0.35 + index * 0.16)
            + 4.8 * Math.cos(u * Math.PI * 2.5 - 0.21 + index * 0.11));
    }

    /** Ribbons that follow one of the two sloped rails beside the scale. */
    private void railGrain(double topX, double bottomX, double phase) {
        double halfWidth = 11;
        double[] lanes = {-halfWidth, -halfWidth * 0.52, -halfWidth * 0.08, halfWidth * 0.38, halfWidth * 0.85};
        int steps = 12;
        for (int k = 0; k < lanes.length - 1; k++) {
            Path ribbon = new Path();
            for (int i = 0; i <= steps; i++) {
                float x = railX(topX, bottomX, i / (double) steps, lanes[k], phase);
                if (i == 0) ribbon.moveTo(x, railY(0));
                else ribbon.lineTo(x, railY(i / (double) steps));
            }
            for (int i = steps; i >= 0; i--) {
                ribbon.lineTo(railX(topX, bottomX, i / (double) steps, lanes[k + 1], phase), railY(i / (double) steps));
            }
            ribbon.close();
            boolean dark = k % 2 == 0;
            housing.path(ribbon).fill(grain(dark, dark ? 0.090 : 0.058));
        }
    }

    private static float railX(double topX, double bottomX, double s, double lane, double phase) {
        return (float) (topX + (bottomX - topX) * s + lane * (0.85 + 0.3 * s)
            + Math.sin(s * Math.PI * 1.8 + phase + lane * 0.12) * 1.9);
    }

    private static float railY(double s) {
        return (float) (50 + (436 - 50) * s);
    }

    private void capGrain() {
        double[][] bands = {{22, 27, 0.085}, {28, 33, 0.06}, {35, 38.5, 0.095}, {39, 42.5, 0.06}};
        for (int i = 0; i < bands.length; i++) {
            double top = bands[i][0];
            double bottom = bands[i][1];
            housing.path("M 170 " + top + " Q 230 " + (top - 1.6) + " 290 " + (top + 0.5) + " L 290 " + (bottom + 0.5)
                + " Q 230 " + (bottom - 1.6) + " 170 " + bottom + " Z").fill(grain(i % 2 == 0, bands[i][2]));
        }
    }

    private int grain(boolean dark, double alpha) {
        return fade(dark ? theme.woodGrainDark : theme.woodGrainLight, alpha);
    }
}
