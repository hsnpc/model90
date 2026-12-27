package com.model90.metronome.digital;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import com.model90.metronome.graphics.Colors;

/**
 * A round light with a rim and a glow around it. The glow is the blurred picture of the light itself, cut off
 * at a square around it.
 */
final class GlowingDot {

    // How finely the blur is worked out
    private static final int STOPS = 20;
    private static final int RINGS = 10;
    private static final int DIRECTIONS = 24;

    /** Lets the square of the glow cover the pixels that it only touches. */
    private static final float ROUNDING = 0.2f;

    private final float radius;
    private final float reach;
    private final Paint core = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.DITHER_FLAG);

    /**
     * @param softness standard deviation of the blur
     * @param reach    distance from the middle to the sides of the square, in radii
     */
    GlowingDot(double radius, int color, int rimColor, double rimWidth, double softness, double reach) {
        this.radius = (float) radius;
        this.reach = (float) (radius * reach);
        core.setColor(color);
        rim.setColor(rimColor);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth((float) rimWidth);

        double farthest = this.reach * Math.sqrt(2);
        int[] colors = new int[STOPS];
        float[] offsets = new float[STOPS];
        for (int i = 0; i < STOPS; i++) {
            offsets[i] = i / (STOPS - 1f);
            double distance = offsets[i] * farthest;
            double inside = blurred(distance, 0, radius - rimWidth / 2, softness);
            double outside = blurred(distance, radius - rimWidth / 2, radius + rimWidth / 2, softness);
            colors[i] = Colors.fade(mixLight(color, inside, rimColor, outside), Math.min(1, inside + outside));
        }
        glow.setShader(new RadialGradient(0, 0, (float) farthest, colors, offsets, Shader.TileMode.CLAMP));
    }

    void draw(Canvas canvas, float x, float y) {
        canvas.save();
        canvas.translate(x, y);
        float side = reach + ROUNDING;
        canvas.drawRect(-side, -side, side, side, glow);
        canvas.drawCircle(0, 0, radius, core);
        canvas.drawCircle(0, 0, radius, rim);
        canvas.restore();
    }

    /** How much light a blurred ring sends to a point at the given distance from its middle. */
    private static double blurred(double distance, double inner, double outer, double softness) {
        double width = (outer - inner) / RINGS;
        double sum = 0;
        for (int i = 0; i < RINGS; i++) {
            double r = inner + (i + 0.5) * width;
            for (int j = 0; j < DIRECTIONS; j++) {
                double square = r * r + distance * distance - 2 * r * distance * Math.cos(2 * Math.PI * j / DIRECTIONS);
                sum += r * Math.exp(-square / (2 * softness * softness));
            }
        }
        return sum * width / (DIRECTIONS * softness * softness);
    }

    /** Mixes two colors as light, i.e. by brightness rather than by their numbers. */
    private static int mixLight(int a, double weightA, int b, double weightB) {
        return Color.rgb(mixChannel(Color.red(a), weightA, Color.red(b), weightB),
            mixChannel(Color.green(a), weightA, Color.green(b), weightB),
            mixChannel(Color.blue(a), weightA, Color.blue(b), weightB));
    }

    private static int mixChannel(int a, double weightA, int b, double weightB) {
        double light = (brightness(a) * weightA + brightness(b) * weightB) / (weightA + weightB);
        double value = light <= 0.0031308 ? light * 12.92 : 1.055 * Math.pow(light, 1 / 2.4) - 0.055;
        return (int) Math.round(value * 255);
    }

    private static double brightness(int value) {
        double share = value / 255.0;
        return share <= 0.04045 ? share / 12.92 : Math.pow((share + 0.055) / 1.055, 2.4);
    }
}
