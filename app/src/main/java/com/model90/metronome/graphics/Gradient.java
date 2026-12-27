package com.model90.metronome.graphics;

import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Arrays;

/**
 * A gradient described relative to the box it fills, with (0,0) as its top left and (1,1) as its bottom
 * right corner. In a box that is not square the gradient is stretched along, as in SVG.
 */
public final class Gradient {

    private final boolean radial;
    private final float x1;
    private final float y1;
    private final float x2;
    private final float y2;
    private float[] offsets = new float[0];
    private int[] colors = new int[0];

    private Gradient(boolean radial, double x1, double y1, double x2, double y2) {
        this.radial = radial;
        this.x1 = (float) x1;
        this.y1 = (float) y1;
        this.x2 = (float) x2;
        this.y2 = (float) y2;
    }

    public static Gradient linear(double x1, double y1, double x2, double y2) {
        return new Gradient(false, x1, y1, x2, y2);
    }

    public static Gradient vertical() {
        return linear(0, 0, 0, 1);
    }

    public static Gradient horizontal() {
        return linear(0, 0, 1, 0);
    }

    /** From the centre of the box to its edges. */
    public static Gradient radial() {
        return new Gradient(true, 0.5, 0.5, 0, 0);
    }

    public Gradient stop(double offset, int color) {
        offsets = Arrays.copyOf(offsets, offsets.length + 1);
        colors = Arrays.copyOf(colors, colors.length + 1);
        offsets[offsets.length - 1] = (float) offset;
        colors[colors.length - 1] = color;
        return this;
    }

    public Shader on(RectF box) {
        Shader shader = radial
            ? new RadialGradient(x1, y1, 0.5f, colors, offsets, Shader.TileMode.CLAMP)
            : new LinearGradient(x1, y1, x2, y2, colors, offsets, Shader.TileMode.CLAMP);
        Matrix matrix = new Matrix();
        matrix.setScale(box.width(), box.height());
        matrix.postTranslate(box.left, box.top);
        shader.setLocalMatrix(matrix);
        return shader;
    }
}
