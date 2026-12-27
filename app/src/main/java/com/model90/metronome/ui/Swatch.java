package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.white;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Colors;

/** A round color sample, plain or with a gradient like light on polished metal. */
final class Swatch {

    /** Usual size in dp. */
    static final float DIAMETER = 19;
    private static final int RIM = white(0.22);

    private final double angle;
    private final int[] colors;
    private float[] stops;
    private float diameter = DIAMETER;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private Bitmap pattern;

    /** @param color six hex digits */
    static Swatch plain(String color) {
        return new Swatch(0, color + " " + color);
    }

    /**
     * @param angle  direction in degrees, 0 upwards and clockwise from there
     * @param colors hex digits, separated by spaces
     */
    static Swatch gradient(double angle, String colors) {
        return new Swatch(angle, colors);
    }

    private Swatch(double angle, String colors) {
        this.angle = angle;
        this.colors = Colors.hexes(colors);
    }

    /** Positions of the colors from 0 to 1, unless they are evenly spaced. */
    Swatch stops(float... stops) {
        this.stops = stops;
        return this;
    }

    /** @param diameter in dp */
    Swatch diameter(float diameter) {
        this.diameter = diameter;
        return this;
    }

    /** @param outline color of a thin line around the sample, or 0 for none */
    void draw(Canvas canvas, float density, float x, float y, int outline) {
        float half = diameter * density / 2;
        int left = Math.round(x - half);
        int top = Math.round(y - half);
        int size = Math.round(x + half) - left;
        int rim = Box.borderPixels(density, 1);
        float centreX = left + size / 2f;
        float centreY = top + size / 2f;

        // The gradient fills the area inside the rim and starts over below it.
        BitmapShader shader = new BitmapShader(pattern(size - 2 * rim), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        Matrix matrix = new Matrix();
        matrix.setTranslate(left + rim, top + rim);
        shader.setLocalMatrix(matrix);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Colors.BLACK);
        paint.setShader(shader);
        canvas.drawCircle(centreX, centreY, size / 2f, paint);
        paint.setShader(null);

        Ring.draw(canvas, paint, centreX, centreY, (size - rim) / 2f, rim, RIM);
        if (outline != 0) Ring.draw(canvas, paint, centreX, centreY, (size + density) / 2f, density, outline);
    }

    private Bitmap pattern(int size) {
        if (pattern == null || pattern.getWidth() != size) {
            pattern = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            new Box(1, 0).gradient(angle, colors).stops(stops).draw(new Canvas(pattern), 0, 0, size, size);
        }
        return pattern;
    }
}
