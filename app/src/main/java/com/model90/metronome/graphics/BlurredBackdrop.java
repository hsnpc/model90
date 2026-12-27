package com.model90.metronome.graphics;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * What shines through a translucent surface like frosted glass: a blurred picture of everything behind it.
 *
 * <p>The picture is taken at a low resolution, halved several times and enlarged again. Each step mixes neighbouring
 * pixels, which comes very close to a Gaussian blur, on all versions of Android and quickly enough for every change.
 */
public final class BlurredBackdrop {

    private static final int HALVINGS = 3;
    /** Standard deviation of the blur that results, in pixels of the picture. */
    private static final float DEVIATION = 4.61f;

    /** Size of a pixel of the picture in the window. */
    private final float pixelSize;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();

    /** @param deviation standard deviation of the blur in pixels of the window */
    public BlurredBackdrop(float deviation) {
        pixelSize = deviation / DEVIATION;
    }

    /**
     * Takes a picture of what lies behind the given area of the window.
     *
     * @param behind paints everything behind the surface, in the coordinates of the window
     */
    public void update(Painter behind, RectF area) {
        Bitmap picture = Bitmap.createBitmap(pixels(area.width()), pixels(area.height()), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        canvas.scale(1 / pixelSize, 1 / pixelSize);
        canvas.translate(-area.left, -area.top);
        behind.paint(canvas);
        for (int i = 0; i < HALVINGS; i++) picture = resized(picture, picture.getWidth() / 2, picture.getHeight() / 2);
        for (int i = 0; i < HALVINGS; i++) picture = resized(picture, picture.getWidth() * 2, picture.getHeight() * 2);

        BitmapShader shader = new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        matrix.setScale(pixelSize, pixelSize);
        matrix.postTranslate(area.left, area.top);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);
    }

    /** Number of pixels for a length in the window, which can be halved without a remainder. */
    private int pixels(float length) {
        int blocks = (int) Math.ceil(length / pixelSize / (1 << HALVINGS));
        return Math.max(1, blocks) << HALVINGS;
    }

    private static Bitmap resized(Bitmap picture, int width, int height) {
        return Bitmap.createScaledBitmap(picture, width, height, true);
    }

    /** Fills an area of the window, whose corners are rounded with the given radius in pixels. */
    public void draw(Canvas canvas, RectF area, float corner) {
        canvas.drawRoundRect(area, corner, corner, paint);
    }
}
