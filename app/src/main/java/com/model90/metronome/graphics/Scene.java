package com.model90.metronome.graphics;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;

/** A vector drawing: filled and outlined shapes, painted in the order they were added. */
public final class Scene {

    private interface Item {
        void draw(Canvas canvas);
    }

    private static final RectF UNIT = new RectF(0, 0, 1, 1);

    private final ArrayList<Item> items = new ArrayList<>();

    public Shape path(Path path) {
        Shape shape = new Shape(path);
        items.add(shape);
        return shape;
    }

    /** @param data path data in SVG syntax */
    public Shape path(String data) {
        return path(SvgPath.parse(data));
    }

    /** @param points corners as {@code "x,y x,y ..."} */
    public Shape polygon(String points) {
        return path(SvgPath.polygon(points));
    }

    public Shape rect(double x, double y, double width, double height, double radius) {
        Path path = new Path();
        RectF box = new RectF((float) x, (float) y, (float) (x + width), (float) (y + height));
        path.addRoundRect(box, (float) radius, (float) radius, Path.Direction.CW);
        return path(path);
    }

    public Shape circle(double x, double y, double radius) {
        Path path = new Path();
        path.addCircle((float) x, (float) y, (float) radius, Path.Direction.CW);
        return path(path);
    }

    public Shape ellipse(double x, double y, double radiusX, double radiusY) {
        Path path = new Path();
        RectF box = new RectF((float) (x - radiusX), (float) (y - radiusY),
            (float) (x + radiusX), (float) (y + radiusY));
        path.addOval(box, Path.Direction.CW);
        return path(path);
    }

    public Shape line(double x1, double y1, double x2, double y2) {
        Path path = new Path();
        path.moveTo((float) x1, (float) y1);
        path.lineTo((float) x2, (float) y2);
        return path(path);
    }

    /** Text with its baseline starting, centred or ending at the given point. */
    public void text(TextStyle style, String text, double x, double y) {
        items.add(canvas -> style.draw(canvas, text, (float) x, (float) y));
    }

    /** Restricts everything added until {@link #endClip} to the given area. */
    public void clip(String polygon) {
        clip(SvgPath.polygon(polygon));
    }

    public void clip(Path area) {
        items.add(canvas -> {
            canvas.save();
            canvas.clipPath(area);
        });
    }

    public void endClip() {
        items.add(Canvas::restore);
    }

    public void draw(Canvas canvas) {
        for (int i = 0; i < items.size(); i++) items.get(i).draw(canvas);
    }

    /** One shape; drawn with its fill first and its outline centred on the edge. */
    public static final class Shape implements Item {
        private final Path path;
        private final RectF box = new RectF();
        private Paint fill;
        private Paint outline;

        private Shape(Path path) {
            this.path = path;
            path.computeBounds(box, true);
        }

        public Shape fill(int color) {
            fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            fill.setColor(color);
            return this;
        }

        public Shape fill(Gradient gradient) {
            return fill(gradient.on(box));
        }

        /** Fills with a gradient whose coordinates are those of the drawing rather than of the shape. */
        public Shape fillInPlace(Gradient gradient) {
            return fill(gradient.on(UNIT));
        }

        public Shape fill(Shader shader) {
            fill(Colors.BLACK);
            fill.setShader(shader);
            return this;
        }

        /** Brightens what is below instead of covering it. */
        public Shape additive() {
            fill.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
            return this;
        }

        public Shape stroke(int color, double width) {
            outline = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            outline.setStyle(Paint.Style.STROKE);
            outline.setColor(color);
            outline.setStrokeWidth((float) width);
            return this;
        }

        public Shape stroke(Gradient gradient, double width) {
            stroke(Colors.BLACK, width);
            outline.setShader(gradient.on(box));
            return this;
        }

        public Shape roundCaps() {
            outline.setStrokeCap(Paint.Cap.ROUND);
            return this;
        }

        public Shape roundJoins() {
            outline.setStrokeJoin(Paint.Join.ROUND);
            return this;
        }

        @Override
        public void draw(Canvas canvas) {
            if (fill != null) canvas.drawPath(path, fill);
            if (outline != null) canvas.drawPath(path, outline);
        }
    }
}
