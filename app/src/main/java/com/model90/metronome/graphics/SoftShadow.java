package com.model90.metronome.graphics;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.LruCache;

/**
 * Picture of a blurred box, or of the blurred surroundings of a hole. It is worked out once, at a resolution that
 * suits its softness, and then reused. Away from the corners a side looks the same everywhere. Long sides are
 * therefore short in the picture and get stretched when it is drawn.
 */
final class SoftShadow {

    /** Draws a shape whose picture has the given size. */
    private interface Shape {
        void addTo(Path path, float width, float height);
    }

    private static final int CACHE_BYTES = 3 << 20;
    private static final LruCache<String, SoftShadow> CACHE = new LruCache<String, SoftShadow>(CACHE_BYTES) {
        @Override
        protected int sizeOf(String key, SoftShadow shadow) {
            return shadow.picture.getAllocationByteCount();
        }
    };
    /** Pixels of the picture for one standard deviation of the blur, and how many deviations it reaches. */
    private static final float DEVIATION_PIXELS = 4;
    private static final int REACH = 3;
    /** Pixels in the middle of a shortened side. */
    private static final int MIDDLE = 2;

    private final Bitmap picture;
    /** Pixels at both ends of a shortened side, which are not stretched; 0 for a side that is drawn as a whole. */
    private final int endX;
    private final int endY;
    /** Length of such an end on the screen. */
    private final float shownEnd;
    private final Rect source = new Rect();
    private final RectF target = new RectF();

    private SoftShadow(Bitmap picture, int endX, int endY, float shownEnd) {
        this.picture = picture;
        this.endX = endX;
        this.endY = endY;
        this.shownEnd = shownEnd;
    }

    /** A blurred box. The picture is larger than it by the {@link #margin} on each side. */
    static SoftShadow of(float width, float height, float radius, float sigma) {
        float margin = margin(sigma);
        String key = key("box", radius, sigma);
        return get(key, width + 2 * margin, height + 2 * margin, 2 * margin + radius, sigma, (path, right, bottom) ->
            path.addRoundRect(margin, margin, right - margin, bottom - margin, radius, radius, Path.Direction.CW));
    }

    static float margin(float sigma) {
        return REACH * sigma;
    }

    /** What lies around a box of the same size after moving, shrinking and blurring it. */
    static SoftShadow around(float width, float height, float radius, float sigma, float dx, float dy, float spread) {
        float moved = Math.abs(dx) + Math.abs(dy) + Math.abs(spread);
        float outside = margin(sigma) + sigma + moved;
        String key = key("hole", radius, sigma, dx, dy, spread);
        return get(key, width, height, moved + radius + margin(sigma), sigma, (path, right, bottom) -> {
            path.addRect(-outside, -outside, right + outside, bottom + outside, Path.Direction.CW);
            path.addRoundRect(dx + spread, dy + spread, right + dx - spread, bottom + dy - spread,
                radius, radius, Path.Direction.CCW);
        });
    }

    private static String key(String kind, float... values) {
        StringBuilder key = new StringBuilder(kind);
        for (float value : values) key.append(' ').append(Math.round(value * 10));
        return key.toString();
    }

    /** @param end distance from a corner from which on the sides look the same everywhere */
    private static SoftShadow get(String shape, float width, float height, float end, float sigma, Shape drawing) {
        float scale = Math.min(1, DEVIATION_PIXELS / sigma);
        int endPixels = (int) Math.ceil(end * scale);
        int shortest = 2 * endPixels + MIDDLE;
        boolean shortenedX = width * scale > shortest;
        boolean shortenedY = height * scale > shortest;
        float drawnWidth = shortenedX ? shortest / scale : width;
        float drawnHeight = shortenedY ? shortest / scale : height;
        String key = key(shape, drawnWidth, drawnHeight);
        SoftShadow shadow = CACHE.get(key);
        if (shadow != null) return shadow;

        Path path = new Path();
        drawing.addTo(path, drawnWidth, drawnHeight);
        Bitmap picture = blur(path, drawnWidth, drawnHeight, sigma, scale);
        shadow = new SoftShadow(picture, shortenedX ? endPixels : 0, shortenedY ? endPixels : 0, endPixels / scale);
        CACHE.put(key, shadow);
        return shadow;
    }

    private static Bitmap blur(Path path, float width, float height, float sigma, float scale) {
        int columns = Math.max(1, Math.round(width * scale));
        int rows = Math.max(1, Math.round(height * scale));
        Bitmap picture = Bitmap.createBitmap(columns, rows, Bitmap.Config.ALPHA_8);
        Canvas canvas = new Canvas(picture);
        canvas.scale(columns / width, rows / height);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float radius = Blur.radius(sigma); // The canvas scales it together with the path.
        if (radius > 0) paint.setMaskFilter(new BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL));
        canvas.drawPath(path, paint);
        return picture;
    }

    /**
     * Fills an area with the shadow, in the color of the paint. The middle of a large area is left out: a box covers
     * its own shadow there, and a hole has none.
     */
    void draw(Canvas canvas, RectF area, Paint paint) {
        boolean hasMiddle = endX > 0 && endY > 0;
        for (int row = 0; row < 3; row++) {
            source.top = cut(row, endY, picture.getHeight());
            source.bottom = cut(row + 1, endY, picture.getHeight());
            if (source.top == source.bottom) continue;
            target.top = area.top + shownCut(row, endY, area.height());
            target.bottom = area.top + shownCut(row + 1, endY, area.height());
            for (int column = 0; column < 3; column++) {
                if (hasMiddle && row == 1 && column == 1) continue;
                source.left = cut(column, endX, picture.getWidth());
                source.right = cut(column + 1, endX, picture.getWidth());
                if (source.left == source.right) continue;
                target.left = area.left + shownCut(column, endX, area.width());
                target.right = area.left + shownCut(column + 1, endX, area.width());
                canvas.drawBitmap(picture, source, target, paint);
            }
        }
    }

    /** Where a side is cut into its two ends and the middle between them: 0 at its start to 3 at its end. */
    private static int cut(int index, int end, int length) {
        switch (index) {
            case 0: return 0;
            case 1: return end;
            case 2: return length - end;
            default: return length;
        }
    }

    /** The same on the screen. */
    private float shownCut(int index, int end, float length) {
        float shown = end > 0 ? shownEnd : 0;
        switch (index) {
            case 0: return 0;
            case 1: return shown;
            case 2: return length - shown;
            default: return length;
        }
    }
}
