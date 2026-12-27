package com.model90.metronome.graphics;

import android.graphics.Path;

/** Reads the path data syntax of SVG. */
public final class SvgPath {

    private final String data;
    private int position;
    private final Path path = new Path();
    private float x;
    private float y;
    private float startX;
    private float startY;
    // Second control point of the previous curve, for the smooth commands
    private float controlX;
    private float controlY;

    private SvgPath(String data) {
        this.data = data;
    }

    public static Path parse(String data) {
        return new SvgPath(data).read();
    }

    /** A closed shape from its corner points, {@code "x,y x,y ..."}. */
    public static Path polygon(String points) {
        SvgPath reader = new SvgPath(points);
        reader.path.moveTo(reader.number(), reader.number());
        while (reader.hasNumber()) reader.path.lineTo(reader.number(), reader.number());
        reader.path.close();
        return reader.path;
    }

    private Path read() {
        char command = 0;
        char previous = 0;
        while (true) {
            skipSeparators();
            if (position >= data.length()) return path;
            char c = data.charAt(position);
            if (Character.isLetter(c)) {
                command = c;
                position++;
            } else if (command == 'M') {
                command = 'L';
            } else if (command == 'm') {
                command = 'l';
            }
            segment(command, previous);
            previous = Character.toUpperCase(command);
        }
    }

    private void segment(char command, char previous) {
        boolean relative = Character.isLowerCase(command);
        float baseX = relative ? x : 0;
        float baseY = relative ? y : 0;
        switch (Character.toUpperCase(command)) {
            case 'M':
                startX = baseX + number();
                startY = baseY + number();
                path.moveTo(startX, startY);
                moveTo(startX, startY);
                break;
            case 'L':
                lineTo(baseX + number(), baseY + number());
                break;
            case 'H':
                lineTo(baseX + number(), y);
                break;
            case 'V':
                lineTo(x, baseY + number());
                break;
            case 'C': {
                float x1 = baseX + number();
                float y1 = baseY + number();
                curveTo(x1, y1, baseX + number(), baseY + number(), baseX + number(), baseY + number());
                break;
            }
            case 'S': {
                boolean smooth = previous == 'C' || previous == 'S';
                float x1 = smooth ? 2 * x - controlX : x;
                float y1 = smooth ? 2 * y - controlY : y;
                curveTo(x1, y1, baseX + number(), baseY + number(), baseX + number(), baseY + number());
                break;
            }
            case 'Q': {
                float x1 = baseX + number();
                float y1 = baseY + number();
                float toX = baseX + number();
                float toY = baseY + number();
                path.quadTo(x1, y1, toX, toY);
                moveTo(toX, toY);
                break;
            }
            case 'A': {
                float rx = number();
                float ry = number();
                float rotation = number();
                boolean large = flag();
                boolean sweep = flag();
                arcTo(rx, ry, rotation, large, sweep, baseX + number(), baseY + number());
                break;
            }
            case 'Z':
                path.close();
                moveTo(startX, startY);
                break;
            default:
                throw new IllegalArgumentException("Unknown path command " + command + " in " + data);
        }
    }

    private void moveTo(float toX, float toY) {
        x = toX;
        y = toY;
    }

    private void lineTo(float toX, float toY) {
        path.lineTo(toX, toY);
        moveTo(toX, toY);
    }

    private void curveTo(float x1, float y1, float x2, float y2, float toX, float toY) {
        path.cubicTo(x1, y1, x2, y2, toX, toY);
        controlX = x2;
        controlY = y2;
        moveTo(toX, toY);
    }

    /** Elliptical arc from its end points, as described in the implementation notes of the SVG standard. */
    private void arcTo(double rx, double ry, double rotation, boolean large, boolean sweep, float toX, float toY) {
        if (rx == 0 || ry == 0) {
            lineTo(toX, toY);
            return;
        }
        double angle = Math.toRadians(rotation);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double dx = (x - toX) / 2.0;
        double dy = (y - toY) / 2.0;
        double px = cos * dx + sin * dy;
        double py = -sin * dx + cos * dy;
        double size = px * px / (rx * rx) + py * py / (ry * ry);
        if (size > 1) {
            rx *= Math.sqrt(size);
            ry *= Math.sqrt(size);
        }
        double divisor = rx * rx * py * py + ry * ry * px * px;
        double factor = divisor == 0 ? 0 : Math.sqrt(Math.max(0, rx * rx * ry * ry / divisor - 1));
        if (large == sweep) factor = -factor;
        double cxp = factor * rx * py / ry;
        double cyp = -factor * ry * px / rx;
        double cx = cos * cxp - sin * cyp + (x + toX) / 2.0;
        double cy = sin * cxp + cos * cyp + (y + toY) / 2.0;
        double from = Math.atan2((py - cyp) / ry, (px - cxp) / rx);
        double to = Math.atan2((-py - cyp) / ry, (-px - cxp) / rx);
        double turn = to - from;
        if (sweep && turn < 0) turn += 2 * Math.PI;
        if (!sweep && turn > 0) turn -= 2 * Math.PI;

        int pieces = (int) Math.ceil(Math.abs(turn) / (Math.PI / 2) - 1e-9);
        double step = turn / pieces;
        double handle = 4.0 / 3 * Math.tan(step / 4);
        for (int i = 0; i < pieces; i++) {
            double a = from + i * step;
            double b = a + step;
            double x1 = rx * (Math.cos(a) - handle * Math.sin(a));
            double y1 = ry * (Math.sin(a) + handle * Math.cos(a));
            double x2 = rx * (Math.cos(b) + handle * Math.sin(b));
            double y2 = ry * (Math.sin(b) - handle * Math.cos(b));
            double x3 = rx * Math.cos(b);
            double y3 = ry * Math.sin(b);
            path.cubicTo(
                (float) (cos * x1 - sin * y1 + cx), (float) (sin * x1 + cos * y1 + cy),
                (float) (cos * x2 - sin * y2 + cx), (float) (sin * x2 + cos * y2 + cy),
                (float) (cos * x3 - sin * y3 + cx), (float) (sin * x3 + cos * y3 + cy));
        }
        moveTo(toX, toY);
    }

    /* ------------------------------------------------------------------------------ tokens */

    private void skipSeparators() {
        while (position < data.length() && (data.charAt(position) <= ' ' || data.charAt(position) == ',')) position++;
    }

    private boolean hasNumber() {
        skipSeparators();
        return position < data.length();
    }

    /** Arc flags are single digits and may be written without a separator. */
    private boolean flag() {
        skipSeparators();
        return data.charAt(position++) == '1';
    }

    private float number() {
        skipSeparators();
        int start = position;
        boolean point = false;
        while (position < data.length()) {
            char c = data.charAt(position);
            if (c == '.') {
                if (point) break;
                point = true;
            } else if (c == '-' || c == '+') {
                if (position > start) break;
            } else if (c < '0' || c > '9') {
                break;
            }
            position++;
        }
        return Float.parseFloat(data.substring(start, position));
    }
}
