package com.model90.metronome.graphics;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;

/**
 * Look of a card, button or recess: a rounded box with fill, border, and shadows outside and inside, as in
 * CSS. Sizes are in dp, positions in pixels.
 */
public final class Box {

    private static final class Shadow {
        final float dx;
        final float dy;
        final float blur;
        final float spread;
        final int color;
        final boolean inside;
        /** The blurred picture that was drawn last, and the size of the box it was made for. */
        private SoftShadow picture;
        private float width;
        private float height;

        Shadow(double dx, double dy, double blur, double spread, int color, boolean inside) {
            this.dx = (float) dx;
            this.dy = (float) dy;
            this.blur = (float) blur;
            this.spread = (float) spread;
            this.color = color;
            this.inside = inside;
        }

        /** The picture for a box of the given size, or null if it is needed for the first time. */
        SoftShadow pictureFor(RectF box) {
            return box.width() == width && box.height() == height ? picture : null;
        }

        SoftShadow keep(SoftShadow picture, RectF box) {
            width = box.width();
            height = box.height();
            this.picture = picture;
            return picture;
        }
    }

    private final float density;
    private final float radius;
    private int fill;
    private double angle;
    private int[] gradient;
    private float[] stops;
    /** Centre of a radial gradient as a share of the box, or NaN for a linear one. */
    private float centerX = Float.NaN;
    private float centerY;
    private int glowColor;
    private float glowX;
    private float glowRadiusX;
    private float glowRadiusY;
    private int borderColor;
    private int borderPixels;
    private final ArrayList<Shadow> shadows = new ArrayList<>();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Paint mask = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private final RectF inner = new RectF();
    private final RectF hole = new RectF();
    private final Path path = new Path();

    public Box(float density, double radius) {
        this.density = density;
        this.radius = (float) radius;
    }

    public Box fill(int color) {
        fill = color;
        gradient = null;
        return this;
    }

    /** @param angle direction of the gradient in degrees, 0 upwards and clockwise from there */
    public Box gradient(double angle, int... colors) {
        this.angle = angle;
        gradient = colors;
        stops = null;
        centerX = Float.NaN;
        return this;
    }

    /** A round gradient from the given point, in shares of the box, out to its farthest corner. */
    public Box radial(double centerX, double centerY, int... colors) {
        gradient(0, colors);
        this.centerX = (float) centerX;
        this.centerY = (float) centerY;
        return this;
    }

    /** An oval glow on the fill, vertically centred; position and radii are shares of the box. */
    public Box glow(double x, double radiusX, double radiusY, int color) {
        glowX = (float) x;
        glowRadiusX = (float) radiusX;
        glowRadiusY = (float) radiusY;
        glowColor = color;
        return this;
    }

    public Box stops(float... stops) {
        this.stops = stops;
        return this;
    }

    /** A border of whole pixels: like in a browser, fractions are dropped. */
    public Box border(double width, int color) {
        borderPixels = borderPixels(density, width);
        borderColor = color;
        return this;
    }

    public static int borderPixels(float density, double width) {
        return Math.max(1, (int) (width * density));
    }

    public int borderPixels() {
        return borderPixels;
    }

    public int borderColor() {
        return borderColor;
    }

    public boolean hasGradient() {
        return gradient != null;
    }

    /** The plain fill color; transparent if there is none or a gradient instead. */
    public int fillColor() {
        return gradient == null ? fill : 0;
    }

    public Box shadow(double dx, double dy, double blur, int color) {
        return shadow(dx, dy, blur, 0, color);
    }

    public Box shadow(double dx, double dy, double blur, double spread, int color) {
        shadows.add(new Shadow(dx, dy, blur, spread, color, false));
        return this;
    }

    public Box innerShadow(double dx, double dy, double blur, int color) {
        return innerShadow(dx, dy, blur, 0, color);
    }

    public Box innerShadow(double dx, double dy, double blur, double spread, int color) {
        shadows.add(new Shadow(dx, dy, blur, spread, color, true));
        return this;
    }

    /* --------------------------------------------------------------------------- painting */

    public void draw(Canvas canvas, float left, float top, float right, float bottom) {
        rect.set(left, top, right, bottom);
        drawOuterShadows(canvas, corner(), true);
        drawBody(canvas, corner());
    }

    /** Draws only the shadows around the box. They go on underneath if nothing can be seen through the box. */
    public void drawShadow(Canvas canvas, float left, float top, float right, float bottom) {
        rect.set(left, top, right, bottom);
        drawOuterShadows(canvas, corner(), isTranslucent());
    }

    private boolean isTranslucent() {
        if (gradient == null) return Color.alpha(fill) < 255;
        for (int color : gradient) if (Color.alpha(color) < 255) return true;
        return false;
    }

    /** Draws everything but the shadows around the box. */
    public void drawWithoutShadow(Canvas canvas, float left, float top, float right, float bottom) {
        rect.set(left, top, right, bottom);
        drawBody(canvas, corner());
    }

    /** Limits the canvas to the inside of the box, up to the border and its rounded corners. */
    public void clipToInside(Canvas canvas, float left, float top, float right, float bottom) {
        rect.set(left, top, right, bottom);
        clipToInside(canvas, corner());
    }

    /** Radius of the corners in pixels, for the size in which the box has been drawn last. */
    public float corner() {
        return Math.min(radius * density, Math.min(rect.width(), rect.height()) / 2);
    }

    private void drawBody(Canvas canvas, float corner) {
        if (gradient != null || Color.alpha(fill) > 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(gradient != null ? Color.BLACK : fill);
            paint.setShader(gradient != null ? gradientShader() : null);
            boolean simple = gradient == null || borderPixels == 0 || isVertical();
            if (simple) canvas.drawRoundRect(rect, corner, corner, paint);
            else drawGradientWithBorder(canvas, corner);
            paint.setShader(null);
        }
        if (Color.alpha(glowColor) > 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.BLACK);
            paint.setShader(glowShader());
            canvas.drawRoundRect(rect, corner, corner, paint);
            paint.setShader(null);
        }
        drawInnerShadows(canvas, corner);
        if (borderPixels > 0 && Color.alpha(borderColor) > 0) {
            float half = borderPixels / 2f;
            inner.set(rect);
            inner.inset(half, half);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(borderPixels);
            paint.setColor(borderColor);
            canvas.drawRoundRect(inner, Math.max(0, corner - half), Math.max(0, corner - half), paint);
        }
    }

    private boolean isVertical() {
        return Float.isNaN(centerX) && angle % 180 == 0;
    }

    /** As in browsers, a gradient spans the area within the border and starts over under the border itself. */
    private void drawGradientWithBorder(Canvas canvas, float corner) {
        float left = rect.left + borderPixels;
        float top = rect.top + borderPixels;
        float right = rect.right - borderPixels;
        float bottom = rect.bottom - borderPixels;
        drawPiece(canvas, corner, left, top, right, bottom, 0, 0);
        drawPiece(canvas, corner, rect.left, rect.top, rect.right, top, 0, top - bottom);
        drawPiece(canvas, corner, rect.left, bottom, rect.right, rect.bottom, 0, bottom - top);
        drawPiece(canvas, corner, rect.left, top, left, bottom, left - right, 0);
        drawPiece(canvas, corner, right, top, rect.right, bottom, right - left, 0);
    }

    /** Fills a part of the box with the gradient moved by the given distance. */
    private void drawPiece(Canvas canvas, float corner, float left, float top, float right, float bottom,
                           float dx, float dy) {
        canvas.save();
        canvas.clipRect(left, top, right, bottom);
        canvas.translate(dx, dy);
        inner.set(rect);
        inner.offset(-dx, -dy);
        canvas.drawRoundRect(inner, corner, corner, paint);
        canvas.restore();
    }

    private Shader glowShader() {
        inner.set(rect);
        inner.inset(borderPixels, borderPixels);
        RadialGradient shader = new RadialGradient(0, 0, 1, glowColor, glowColor & 0xFFFFFF, Shader.TileMode.CLAMP);
        Matrix matrix = new Matrix();
        matrix.setScale(inner.width() * glowRadiusX, inner.height() * glowRadiusY);
        matrix.postTranslate(inner.left + inner.width() * glowX, inner.centerY());
        shader.setLocalMatrix(matrix);
        return shader;
    }

    private Shader gradientShader() {
        inner.set(rect);
        inner.inset(borderPixels, borderPixels);
        if (!Float.isNaN(centerX)) {
            double farthest = Math.hypot(inner.width() * Math.max(centerX, 1 - centerX),
                inner.height() * Math.max(centerY, 1 - centerY));
            return new RadialGradient(inner.left + inner.width() * centerX, inner.top + inner.height() * centerY,
                (float) farthest, gradient, stops, Shader.TileMode.CLAMP);
        }
        double radians = Math.toRadians(angle);
        double x = Math.sin(radians);
        double y = -Math.cos(radians);
        double half = (Math.abs(inner.width() * x) + Math.abs(inner.height() * y)) / 2;
        return new LinearGradient(
            (float) (inner.centerX() - x * half), (float) (inner.centerY() - y * half),
            (float) (inner.centerX() + x * half), (float) (inner.centerY() + y * half),
            gradient, stops, isVertical() ? Shader.TileMode.REPEAT : Shader.TileMode.CLAMP);
    }

    /** @param cut whether nothing of the shadows may show through a translucent box */
    private void drawOuterShadows(Canvas canvas, float corner, boolean cut) {
        boolean clipped = false;
        for (int i = shadows.size() - 1; i >= 0; i--) {
            Shadow shadow = shadows.get(i);
            if (shadow.inside) continue;
            if (cut && !clipped) {
                path.rewind();
                path.addRoundRect(rect, corner, corner, Path.Direction.CW);
                canvas.save();
                canvas.clipOutPath(path);
                clipped = true;
            }
            float spread = shadow.spread * density;
            inner.set(rect);
            inner.inset(-spread, -spread);
            inner.offset(shadow.dx * density, shadow.dy * density);
            float rounding = Math.max(0, corner + spread);
            if (shadow.blur <= 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(shadow.color);
                canvas.drawRoundRect(inner, rounding, rounding, paint);
                continue;
            }
            float sigma = shadow.blur * density / 2;
            SoftShadow picture = shadow.pictureFor(rect);
            if (picture == null) {
                picture = shadow.keep(SoftShadow.of(inner.width(), inner.height(), rounding, sigma), rect);
            }
            inner.inset(-SoftShadow.margin(sigma), -SoftShadow.margin(sigma));
            mask.setColor(shadow.color);
            picture.draw(canvas, inner, mask);
        }
        if (clipped) canvas.restore();
    }

    /** Leaves the area within the border in {@link #inner}, and its outline in {@link #path}. */
    private void clipToInside(Canvas canvas, float corner) {
        inner.set(rect);
        inner.inset(borderPixels, borderPixels);
        float rounding = Math.max(0, corner - borderPixels);
        path.rewind();
        path.addRoundRect(inner, rounding, rounding, Path.Direction.CW);
        canvas.clipPath(path);
    }

    private void drawInnerShadows(Canvas canvas, float corner) {
        for (int i = shadows.size() - 1; i >= 0; i--) {
            Shadow shadow = shadows.get(i);
            if (!shadow.inside) continue;
            float spread = shadow.spread * density;
            float holeRounding = Math.max(0, corner - borderPixels - spread);
            canvas.save();
            clipToInside(canvas, corner);
            if (shadow.blur <= 0) {
                hole.set(inner);
                hole.inset(spread, spread);
                hole.offset(shadow.dx * density, shadow.dy * density);
                path.addRoundRect(hole, holeRounding, holeRounding, Path.Direction.CCW);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(shadow.color);
                canvas.drawPath(path, paint);
            } else {
                SoftShadow picture = shadow.pictureFor(rect);
                if (picture == null) {
                    picture = shadow.keep(SoftShadow.around(inner.width(), inner.height(), holeRounding,
                        shadow.blur * density / 2, shadow.dx * density, shadow.dy * density, spread), rect);
                }
                mask.setColor(shadow.color);
                picture.draw(canvas, inner, mask);
            }
            canvas.restore();
        }
    }
}
