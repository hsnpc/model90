package com.model90.metronome.graphics;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

/**
 * The finished picture of a view, painted by the processor. Unlike the software layer of Android, it only paints
 * again what has changed. See {@link Textures} for the systems that need it.
 */
public final class KeptPicture {

    private final View view;
    private final Painter painter;
    private final Canvas canvas = new Canvas();
    private final Rect outdated = new Rect();
    private Bitmap bitmap;

    /** @param painter paints the whole view; what lies outside of the clip of the canvas is not needed */
    public KeptPicture(View view, Painter painter) {
        this.view = view;
        this.painter = painter;
    }

    /** Anything in the view can have changed. */
    public void outdate() {
        outdated.union(0, 0, view.getWidth(), view.getHeight());
    }

    /**
     * A part of the view has changed, and nothing else.
     *
     * @param reach how far its shadow and light go beyond its edges, in its own pixels
     */
    public void outdate(View part, float reach) {
        RectF area = new RectF(-reach, -reach, part.getWidth() + reach, part.getHeight() + reach);
        View outer;
        for (View inner = part; inner != view; inner = outer) {
            outer = (View) inner.getParent();
            inner.getMatrix().mapRect(area);
            area.offset(inner.getLeft() - outer.getScrollX(), inner.getTop() - outer.getScrollY());
        }
        Rect pixels = new Rect();
        area.roundOut(pixels);
        outdated.union(pixels);
    }

    /** Brings the picture up to date and shows it. */
    public void draw(Canvas screen) {
        int width = view.getWidth();
        int height = view.getHeight();
        if (width <= 0 || height <= 0) return;
        if (bitmap == null || bitmap.getWidth() != width || bitmap.getHeight() != height) {
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            canvas.setBitmap(bitmap);
            outdate();
        }
        if (outdated.intersect(0, 0, width, height)) paintOutdated();
        outdated.setEmpty();
        screen.drawBitmap(bitmap, 0, 0, null);
    }

    private void paintOutdated() {
        canvas.save();
        canvas.clipRect(outdated);
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
        painter.paint(canvas);
        canvas.restore();
    }
}
