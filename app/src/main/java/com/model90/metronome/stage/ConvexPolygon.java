package com.model90.metronome.stage;

import android.graphics.Path;

import java.util.Arrays;

/** A small convex polygon that can be cut along a line. Its corners run clockwise on the screen. */
final class ConvexPolygon {

    private static final float NEGLIGIBLE_AREA = 0.02f;

    private float[] points = new float[64];
    private int count;

    void clear() {
        count = 0;
    }

    void add(float x, float y) {
        if (2 * count + 2 > points.length) points = Arrays.copyOf(points, 2 * points.length);
        points[2 * count] = x;
        points[2 * count + 1] = y;
        count++;
    }

    int count() {
        return count;
    }

    float x(int corner) {
        return points[2 * (corner % count)];
    }

    float y(int corner) {
        return points[2 * (corner % count) + 1];
    }

    boolean isNegligible() {
        float twice = 0;
        for (int i = 0; i < count; i++) twice += x(i) * y(i + 1) - x(i + 1) * y(i);
        return count < 3 || Math.abs(twice) < 2 * NEGLIGIBLE_AREA;
    }

    /** Sorts the two parts on either side of the line from (ax, ay) to (bx, by) into other polygons. */
    void cut(float ax, float ay, float bx, float by, ConvexPolygon left, ConvexPolygon right) {
        left.clear();
        right.clear();
        for (int i = 0; i < count; i++) {
            float here = side(ax, ay, bx, by, x(i), y(i));
            float next = side(ax, ay, bx, by, x(i + 1), y(i + 1));
            if (here >= 0) right.add(x(i), y(i));
            if (here <= 0) left.add(x(i), y(i));
            if (here * next < 0) {
                float share = here / (here - next);
                float x = x(i) + (x(i + 1) - x(i)) * share;
                float y = y(i) + (y(i + 1) - y(i)) * share;
                left.add(x, y);
                right.add(x, y);
            }
        }
    }

    /** Positive to the right of the line, seen in its direction on a screen with y pointing down. */
    private static float side(float ax, float ay, float bx, float by, float x, float y) {
        return (bx - ax) * (y - ay) - (by - ay) * (x - ax);
    }

    void addTo(Path path) {
        for (int i = 0; i < count; i++) {
            if (i == 0) path.moveTo(x(0), y(0));
            else path.lineTo(x(i), y(i));
        }
        path.close();
    }
}
