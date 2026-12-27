package com.model90.metronome.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * A small picture of the console with its shadow, for the settings through which it can be seen blurred. Drawing the
 * console takes a while; the picture allows the settings to keep up when only the size of the console changes.
 */
final class ConsolePicture {

    /** Size of a pixel of the picture in dp. */
    private static final float PIXEL = 3;
    /** Room for the shadow around the console in dp. */
    private static final float MARGIN = 102;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    /** What the picture shows, in the coordinates of the console. */
    private RectF area = new RectF();
    private Bitmap bitmap;

    /** Has to be called when the console has changed. The picture is then taken anew. */
    void forget() {
        bitmap = null;
    }

    /** Draws the picture on a canvas with the coordinates of the console. */
    void draw(Canvas canvas, Console console, ConsoleOverlay overlay) {
        RectF wanted = new RectF(0, 0, console.getWidth(), console.getHeight());
        wanted.inset(-console.px(MARGIN), -console.px(MARGIN));
        if (bitmap == null || !area.equals(wanted)) {
            area = wanted;
            bitmap = take(console, overlay);
        }
        canvas.drawBitmap(bitmap, null, area, paint);
    }

    private Bitmap take(Console console, ConsoleOverlay overlay) {
        float pixel = console.px(PIXEL);
        Bitmap bitmap = Bitmap.createBitmap(Math.round(area.width() / pixel), Math.round(area.height() / pixel),
            Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(bitmap.getWidth() / area.width(), bitmap.getHeight() / area.height());
        canvas.translate(-area.left, -area.top);
        console.drawShadow(canvas);
        console.draw(canvas);
        overlay.draw(canvas);
        return bitmap;
    }
}
