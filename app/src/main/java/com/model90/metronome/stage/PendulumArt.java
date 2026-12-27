package com.model90.metronome.stage;

import static com.model90.metronome.graphics.Colors.WHITE;
import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.hexes;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_X;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;

import com.model90.metronome.MaelzelScale;
import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Gradient;
import com.model90.metronome.graphics.Scene;
import com.model90.metronome.graphics.SvgPath;

/** Rod and sliding weight in upright position. */
final class PendulumArt {

    private static final float ROD_LEFT = 223.3f;
    private static final float ROD_WIDTH = 13.4f;
    private static final float ROD_BOTTOM = 488;

    private static final String SHIELD = "M -28.4 0 L 28.4 0 Q 30.0 0 29.8 2.0 L 28.4 41.0"
        + " C 27.6 56.5 15.6 66.0 0 66.0 C -15.6 66.0 -27.6 56.5 -28.4 41.0 L -29.8 2.0 Q -30.0 0 -28.4 0 Z";
    private static final String TRAPEZOID = "M -30.6 0 L 30.6 0 Q 31.6 0 31.3 1.3 L 16.8 57.9 Q 16.5 59.0 15.3 59.0"
        + " L -15.3 59.0 Q -16.5 59.0 -16.8 57.9 L -31.3 1.3 Q -31.6 0 -30.6 0 Z";

    private static final String RAINBOW = "0 f3ce79 .20 c88391 .40 9f69bf .64 4f82cd .84 389eba 1 65bca4";

    private final Scene rod = new Scene();
    private final Scene shade = new Scene();
    /** Drawn with the middle of its top edge at the origin. */
    private final Scene weight = new Scene();
    private final boolean shaded;
    private final float shadeOffset;

    PendulumArt(Settings settings, boolean dragging) {
        ModelShape shape = ModelShape.of(settings.classic);
        shaded = settings.shadows != Settings.Shadows.OFF;
        String color = settings.classic ? settings.parts : settings.pendulum;
        if (settings.classic) {
            Metal metal = metal(color);
            drawRod(shape, metal.rod, 0.9, metal.stroke);
            finishRod(shape, classicGleam(color));
            if (settings.rodScaleClassic) {
                boolean iron = color.equals("iron");
                notches(shape, iron ? rgba(5, 8, 13, 0.68) : rgba(28, 16, 6, 0.52),
                    iron ? rgba(241, 245, 249, 0.44) : rgba(255, 250, 235, 0.55));
            }
            classicWeight(color, metal, dragging);
        } else {
            boolean gray = color.equals("gray");
            boolean black = color.equals("black");
            drawRod(shape, modernRod(color), 1.2, hex(gray ? "1c2028" : black ? "06080b" : "3f4754"));
            if (color.equals("rainbow")) {
                rod.path(softRect(223.6f, 54.3f, 12.8f, 433.4f, 1.0f)).fillInPlace(Gradient.linear(223.6, 0, 236.4, 0)
                    .stop(0, rgba(16, 24, 39, 0.48)).stop(0.18, white(0.52))
                    .stop(0.55, white(0.06)).stop(1, rgba(16, 24, 39, 0.46)));
            }
            finishRod(shape, gray ? rgba(241, 245, 249, 0.54) : white(black ? 0.62 : 0.70));
            if (settings.rodScaleModern) {
                notches(shape, black ? black(0.78) : gray ? rgba(5, 8, 13, 0.68) : rgba(15, 23, 42, 0.46),
                    black ? rgba(203, 213, 225, 0.46) : gray ? rgba(241, 245, 249, 0.44) : white(0.62));
            }
            modernWeight(color, dragging);
        }
        shade.path(SvgPath.polygon("223.3,0 236.7,0 236.7,8.5 223.3,8.5")).fill(Gradient.vertical()
            .stop(0, rgba(6, 9, 15, 0.68)).stop(0.55, rgba(6, 9, 15, 0.28)).stop(1, rgba(6, 9, 15, 0)));
        shadeOffset = shape.weightShadowY;
    }

    void draw(Canvas canvas, float weightY) {
        rod.draw(canvas);
        if (shaded) {
            canvas.save();
            canvas.translate(0, weightY + shadeOffset);
            shade.draw(canvas);
            canvas.restore();
        }
        canvas.save();
        canvas.translate(PIVOT_X, weightY);
        weight.draw(canvas);
        canvas.restore();
    }

    /* -------------------------------------------------------------------------------- rod */

    private void drawRod(ModelShape shape, Gradient metal, double radius, int stroke) {
        rod.path(softRect(ROD_LEFT, shape.rodTop, ROD_WIDTH, ROD_BOTTOM - shape.rodTop, (float) radius))
            .fillInPlace(metal).stroke(stroke, 0.6);
    }

    private void finishRod(ModelShape shape, int gleam) {
        rod.line(224.6, shape.rodTop + 1.5, 224.6, 486).stroke(gleam, 0.85);
        rod.line(235.6, shape.rodTop + 1.5, 235.6, 486).stroke(rgba(15, 23, 42, 0.36), 0.75);
    }

    private void notches(ModelShape shape, int groove, int rim) {
        for (int mark : MaelzelScale.MARKS) {
            float y = shape.yOf(mark);
            rod.line(223.95, y, 236.05, y).stroke(groove, 0.78);
            rod.line(224.2, y + 0.68, 235.8, y + 0.68).stroke(rim, 0.55);
        }
    }

    /** A rectangle with slightly eased corners. */
    private static Path softRect(float x, float y, float width, float height, float radius) {
        Path path = new Path();
        path.moveTo(x + radius, y);
        path.lineTo(x + width - radius, y);
        path.quadTo(x + width, y, x + width, y + radius);
        path.lineTo(x + width, y + height - radius);
        path.quadTo(x + width, y + height, x + width - radius, y + height);
        path.lineTo(x + radius, y + height);
        path.quadTo(x, y + height, x, y + height - radius);
        path.lineTo(x, y + radius);
        path.quadTo(x, y, x + radius, y);
        path.close();
        return path;
    }

    private static Gradient acrossRod(String stops) {
        return stops(Gradient.linear(ROD_LEFT, 0, ROD_LEFT + ROD_WIDTH, 0), stops);
    }

    /** Adds stops written as {@code "offset color offset color ..."}. */
    private static Gradient stops(Gradient gradient, String stops) {
        String[] parts = stops.split(" ");
        for (int i = 0; i < parts.length; i += 2) gradient.stop(Double.parseDouble(parts[i]), hex(parts[i + 1]));
        return gradient;
    }

    private static Gradient modernRod(String color) {
        switch (color) {
            case "red": return acrossRod("0 650b20 .14 ef4754 .28 ff9b98 .54 be2338 .86 ef4754 1 650b20");
            case "blue": return acrossRod("0 102b60 .14 388fda .28 96d8fb .54 225eaf .86 388fda 1 102b60");
            case "gray": return acrossRod("0 323842 .14 9aa3b2 .26 c3cbd8 .50 636c7a .82 525a67 .92 7c8594 1 272c35");
            case "black": return acrossRod("0 07090c .15 7c8698 .23 b6c0d0 .36 161920 .78 1c2028 .90 5d6677 1 06070a");
            case "rainbow": return stops(Gradient.linear(0, 54, 0, 488), RAINBOW);
            default: return acrossRod("0 68707c .12 eef2f6 .24 ffffff .45 cfd6e0 .78 aeb7c4 .92 cbd2dc 1 555d69");
        }
    }

    private static int classicGleam(String parts) {
        switch (parts) {
            case "iron": return white(0.45);
            case "bronze": return rgba(255, 245, 228, 0.58);
            case "copper": return rgba(255, 244, 236, 0.72);
            default: return white(0.70);
        }
    }

    /* ----------------------------------------------------------------------------- weight */

    private void modernWeight(String color, boolean dragging) {
        Gradient metal;
        switch (color) {
            case "red":
                metal = stops(Gradient.linear(-30, 0, 30, 16),
                    "0 ef4754 .24 ff9b98 .32 650b20 .68 be2338 .74 ef4754 1 650b20");
                break;
            case "blue":
                metal = stops(Gradient.linear(-30, 0, 30, 16),
                    "0 388fda .24 96d8fb .32 102b60 .68 225eaf .74 388fda 1 102b60");
                break;
            case "gray":
                metal = stops(Gradient.linear(-30, 0, 30, 12),
                    "0 727b8a .24 bcc5d3 .31 434a56 .54 5e6775 .69 3d434f .74 9da6b5 .93 58606e 1 2b303a");
                break;
            case "black":
                metal = stops(Gradient.linear(-30, 0, 30, 12),
                    "0 252a34 .21 9aa4b6 .28 0e1015 .58 181c24 .70 0d0f14 .74 7d8799 .91 1d222b 1 07080b");
                break;
            case "rainbow":
                metal = stops(Gradient.linear(-29, 4, 28, 62), RAINBOW);
                break;
            default:
                metal = stops(Gradient.linear(-30, 0, 30, 8), dragging
                    ? "0 dfd7c8 .24 ffffff .30 aba293 .52 c8bfb0 .69 9f9688 .73 f6f1e5 .94 b8b0a2 1 726c61"
                    : "0 cfd6df .24 ffffff .30 8d96a3 .52 aeb7c4 .69 858e9b .73 eef2f7 .93 aeb6c2 1 5d6572");
        }
        boolean gray = color.equals("gray");
        boolean black = color.equals("black");
        weight.path(SHIELD).fillInPlace(metal);
        weight.clip(SvgPath.parse(SHIELD));

        // Slightly recessed middle facet
        weight.rect(-11.8, 2.4, 23.6, 62, 0).fillInPlace(Gradient.linear(0, 2.5, 0, 64)
            .stop(0, rgba(17, 24, 39, 0.20)).stop(0.36, rgba(17, 24, 39, 0.08))
            .stop(0.65, white(0.14)).stop(1, rgba(17, 24, 39, 0.24)));
        weight.line(-11.8, 2.6, -11.3, 61.5).stroke(white(0.42), 0.85);
        weight.line(11.8, 2.6, 11.3, 61.5).stroke(rgba(15, 23, 42, 0.26), 0.85);
        // Top edge, where the tempo is read
        weight.rect(-31, 0, 62, 2.7, 0).fillInPlace(Gradient.linear(0, 0, 0, 2.7)
            .stop(0, WHITE).stop(0.72, rgba(241, 245, 249, 0.88)).stop(1, rgba(30, 41, 59, 0.35)));
        weight.path("M 28.6 39.5 C 27.6 55.2 15.6 63.0 0 63.0 C -15.6 63.0 -27.6 55.2 -28.6 39.5"
                + " L -30 67.5 L 30 67.5 Z")
            .fillInPlace(Gradient.linear(-26, 48, 26, 66)
                .stop(0, rgba(15, 23, 42, 0.34)).stop(0.50, rgba(15, 23, 42, 0.58)).stop(1, rgba(9, 13, 22, 0.72)));
        weight.path("M -28.6 3.0 L -27.3 40.5 C -26.4 53.5 -15.0 62.6 -1.5 63.1")
            .stroke(gray ? rgba(241, 245, 249, 0.42) : white(black ? 0.46 : 0.56), 1.15);
        for (double y : new double[]{24.0, 31.2, 38.4}) {
            double half = 27.6 - (y - 24.0) * 0.05;
            weight.line(-half, y, half, y)
                .stroke(black ? rgba(6, 8, 12, 0.90) : rgba(23, 30, 42, 0.78), 2.35).roundCaps();
            weight.line(-half + 0.3, y + 1.45, half - 0.3, y + 1.45)
                .stroke(gray ? rgba(241, 245, 249, 0.60) : white(black ? 0.58 : 0.88), 1.05).roundCaps();
        }
        if (dragging && !color.equals("silver")) weight.rect(-31, 0, 62, 67, 0).fill(white(0.08)).additive();
        weight.endClip();
        weight.path(SHIELD).stroke(hex(gray ? "1c2028" : black ? "06080b" : "333b48"), 0.95);
    }

    private void classicWeight(String parts, Metal metal, boolean dragging) {
        boolean iron = parts.equals("iron");
        boolean bronze = parts.equals("bronze");
        weight.path(TRAPEZOID).fillInPlace(metal.weight);
        weight.clip(SvgPath.parse(TRAPEZOID));

        // Guide channel in the middle
        weight.polygon("-9.6,0 9.6,0 7.4,45.2 -7.4,45.2")
            .fill(iron ? black(0.28) : bronze ? rgba(18, 11, 4, 0.26) : rgba(32, 22, 10, 0.20));
        weight.line(-9.6, 1.2, -7.4, 45.0)
            .stroke(iron ? white(0.35) : bronze ? rgba(255, 245, 228, 0.46) : white(0.56), 0.9);
        weight.line(9.6, 1.2, 7.4, 45.0).stroke(rgba(15, 12, 8, 0.42), 0.9);
        // Top edge, where the tempo is read
        weight.rect(-32, 0, 64, 2.3, 0).fillInPlace(Gradient.linear(0, 0, 0, 2.3)
            .stop(0, iron ? white(0.68) : bronze ? rgba(255, 248, 235, 0.88) : WHITE)
            .stop(0.7, iron ? rgba(226, 232, 240, 0.35) : parts.equals("copper") ? rgba(255, 235, 224, 0.75)
                : bronze ? rgba(242, 223, 194, 0.58) : rgba(255, 250, 235, 0.75))
            .stop(1, black(0.28)));
        // Collar with two rivets
        weight.line(-20.2, 45.5, 20.2, 45.5).stroke(metal.stroke, 0.95);
        weight.line(-19.9, 46.6, 19.9, 46.6).stroke(white(0.36), 0.75);
        for (double x : new double[]{-9.2, 9.2}) {
            weight.circle(x + 0.5, 52.8, 2.6).fill(black(0.35));
            weight.circle(x, 52.2, 2.5).fill(dome(x, metal.rivet)).stroke(metal.stroke, 0.7);
        }
        if (dragging) weight.rect(-32, 0, 64, 60, 0).fill(rgba(255, 248, 225, 0.10)).additive();
        weight.endClip();
        weight.path(TRAPEZOID).stroke(metal.stroke, 0.95);
    }

    /** Shading of a rivet head lit from the upper left. */
    private static Shader dome(double x, int[] colors) {
        float[] stops = {0, 0.55f, 1};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return Api31.dome((float) x, colors, stops);
        }
        return new RadialGradient((float) (x - 0.6), 51.6f, 3.1f, colors, stops, Shader.TileMode.CLAMP);
    }

    @TargetApi(Build.VERSION_CODES.S)
    private static final class Api31 {
        static Shader dome(float x, int[] colors, float[] stops) {
            long[] packed = new long[colors.length];
            for (int i = 0; i < colors.length; i++) packed[i] = Color.pack(colors[i]);
            return new RadialGradient(x - 0.9f, 51.3f, 0.3f, x, 52.2f, 2.8f, packed, stops, Shader.TileMode.CLAMP);
        }
    }

    /** Colors of one of the metals of the Classic model. */
    private static final class Metal {
        final Gradient rod;
        final Gradient weight;
        final int[] rivet;
        final int stroke;

        Metal(String rod, String weight, String rivet, String stroke) {
            this.rod = acrossRod(rod);
            this.weight = stops(Gradient.linear(-31.5, 0, 31.5, 10), weight);
            this.rivet = hexes(rivet);
            this.stroke = hex(stroke);
        }
    }

    private static Metal metal(String parts) {
        switch (parts) {
            case "copper":
                return new Metal("0 6e2c15 .16 fad2be .28 fff0e8 .54 d67d56 .84 b85c37 1 54200e",
                    "0 d4835f .22 ffebe0 .31 9e4827 .52 df8c67 .69 8c3c1e .75 fcd9c7 .93 b85e39 1 592210",
                    "ffe9de bc5d38 632611", "4d1d0c");
            case "bronze":
                return new Metal("0 3b2812 .16 dec096 .28 f5e4ca .54 8f6b41 .84 70512d 1 291b0b",
                    "0 967348 .22 f2dfc2 .31 5c4122 .52 a17c50 .69 4f371b .75 dfc298 .93 735430 1 2e1e0c",
                    "f2dfc2 73532d 36230e", "261809");
            case "silver":
                return new Metal("0 646c78 .16 eef2f6 .28 ffffff .54 cdd4de .84 acb5c2 1 505864",
                    "0 cfd6df .22 ffffff .31 8d96a3 .52 b5becb .69 838c99 .75 eef2f7 .93 aeb6c2 1 58606d",
                    "ffffff b8c0cc 4b5563", "374151");
            case "iron":
                return new Metal("0 1e2127 .16 717a88 .28 9aa3b2 .54 434954 .84 5a6270 1 15181d",
                    "0 505866 .22 929ba9 .31 2b3038 .52 474e5a .69 252931 .75 727b8a .93 3c424d 1 16191f",
                    "9aa3b2 474e5a 171a20", "14171c");
            default:
                return new Metal("0 6d5323 .16 f4e2b2 .28 fff6db .54 cfa960 .84 b38b42 1 553f18",
                    "0 cbb070 .22 fff4d2 .31 9c7b3c .52 d8b774 .69 8e6d31 .75 f7e5b7 .93 b5924d 1 5c451a",
                    "fbf0d1 b89249 6b4e1b", "4a3614");
        }
    }
}
