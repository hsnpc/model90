package com.model90.metronome.graphics;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;

/** Line and solid icons on a 24 x 24 grid. */
public enum Icon implements Symbol {

    LANGUAGE(1.7, circle(12, 12, 9) + "M8 12a4 9 0 1 0 8 0a4 9 0 1 0-8 0M3 12h18"),
    HELP(1.8, circle(12, 12, 9) + "M9.5 9a2.5 2.5 0 1 1 4.1 1.9c-1 .9-1.6 1.1-1.6 2.4M12 16.4h.01"),
    PLAY(0, "M6 4L20 12L6 20Z"),
    STOP(0, "M8 6h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2Z"),
    TAP(1.9, "M9 14V7a1.75 1.75 0 0 1 3.5 0v5l4.7 1a2.8 2.8 0 0 1 2.2 3.2l-.7 3.8a2 2 0 0 1-2 1.6h-5.3"
        + "a3 3 0 0 1-2.4-1.2l-3.7-4.9a1.6 1.6 0 0 1 2.4-2L9 14.6V14ZM10.75 1.25v1.5M5 4l1.4 1M16.5 4l-1.4 1"),
    SETTINGS(1.7, "M10 3h4l.5 2.7a7 7 0 0 1 1.8 1l2.6-.9 2 3.4-2.1 1.8a8 8 0 0 1 0 2l2.1 1.8-2 3.4-2.6-.9"
        + "a7 7 0 0 1-1.8 1L14 21h-4l-.5-2.7a7 7 0 0 1-1.8-1l-2.6.9-2-3.4 2.1-1.8a8 8 0 0 1 0-2"
        + "L3.1 9.2l2-3.4 2.6.9a7 7 0 0 1 1.8-1L10 3z" + circle(12, 12, 3)),
    BELL(2, "M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341"
        + "C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9"),
    MAGNET_ON_SCALE(1.7, magnet() + "M3 2.5h18v6H3zM7 2.5V5m5-2.5V6m5-3.5V5"),
    MAGNET_OFF(1.7, magnet()) {
        @Override
        void place(Matrix matrix) {
            matrix.setRotate(45, 12, 15);
            matrix.postTranslate(-1, -1.5f);
        }
    },
    SOUND(2, "M11 5L6 9H2v6h4l5 4V5zM15.54 8.46a5 5 0 010 7.07M19.07 4.93a10 10 0 010 14.14"),
    MUTED(2, "M11 5L6 9H2v6h4l5 4V5zM23 9l-6 6M17 9l6 6"),
    HIDE(1.8, "M3 3l18 18M10.6 10.6a2 2 0 0 0 2.8 2.8M9.4 5.4A10 10 0 0 1 12 5c5.6 0 9.5 7 9.5 7a16 16 0 0 1-2.3 3"
        + "M6.2 6.2A17 17 0 0 0 2.5 12s3.9 7 9.5 7a10 10 0 0 0 4.8-1.4"),
    SHOW(1.8, "M2.5 12s3.9-7 9.5-7 9.5 7 9.5 7-3.9 7-9.5 7-9.5-7-9.5-7Z" + circle(12, 12, 2.5)),
    INFO(1.8, circle(12, 12, 9) + "M12 11v5M12 8h.01"),
    /** An arrow back to a small mechanical metronome. */
    MECHANICAL(1.85, "M7 8L3 12l4 4M3.5 12H10M13.5 4.5H18.5L21 20H11ZM16 18.5L20 6.5" + weight()),
    UNLOCKED(2, "M6.5 11h11a2.5 2.5 0 0 1 2.5 2.5v5a2.5 2.5 0 0 1-2.5 2.5h-11a2.5 2.5 0 0 1-2.5-2.5v-5"
        + "a2.5 2.5 0 0 1 2.5-2.5ZM8 11V7a4 4 0 0 1 7.6-1.7"),
    ADVANCED(2, "M4 7h9M17 7h3M14 4v6M4 17h3M11 17h9M8 14v6"),
    RESET(2, "M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5"),
    BACK(2, "M15 18l-6-6 6-6"),
    /** For languages that are read from right to left. */
    BACK_TO_RIGHT(2, "M9 18l6-6-6-6"),
    HISTORY(1.8, circle(12, 12, 9) + "M12 7v5l3 2"),
    SHIELD(1.8, "M12 3l7 3v6c0 4.5-3 7.8-7 9-4-1.2-7-4.5-7-9V6l7-3z"),
    COPY(1.8, "M11 9h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-9a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2Z"
        + "M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"),
    DONE(2.2, "M20 6L9 17l-5-5"),
    TICK(4, "M4.4 12.6L9.6 17.8L19.6 6.6");

    private final float lineWidth;
    private final Path path;

    Icon(double lineWidth, String data) {
        this.lineWidth = (float) lineWidth;
        path = SvgPath.parse(data);
        Matrix matrix = new Matrix();
        place(matrix);
        path.transform(matrix);
    }

    void place(Matrix matrix) {
        // Most icons are drawn as they are
    }

    private static String circle(double x, double y, double radius) {
        return "M" + (x - radius) + " " + y + "a" + radius + " " + radius + " 0 1 0 " + 2 * radius + " 0"
            + "a" + radius + " " + radius + " 0 1 0 " + -2 * radius + " 0Z";
    }

    private static String magnet() {
        return "M5 8.5h3.5v6a3.5 3.5 0 0 0 7 0v-6H19v6a7 7 0 0 1-14 0zM5 12h3.5m7 0H19";
    }

    /** A solid block on the slanted rod: its outline, and a line through the middle that closes the gap inside. */
    private static String weight() {
        return "M18.15 9.25L20.05 9.87A.6 .6 0 0 1 20.44 10.63L20.01 11.96"
            + "A.6 .6 0 0 1 19.25 12.35L17.35 11.73A.6 .6 0 0 1 16.96 10.97L17.39 9.64A.6 .6 0 0 1 18.15 9.25Z"
            + "M17.94 10.55L19.46 11.05";
    }

    /** The same icon drawn with lines of another width. */
    public Symbol withLines(double width) {
        return (canvas, left, top, size, color, paint) -> draw(canvas, left, top, size, color, paint, (float) width);
    }

    @Override
    public void draw(Canvas canvas, float left, float top, float size, int color, Paint paint) {
        draw(canvas, left, top, size, color, paint, lineWidth);
    }

    private void draw(Canvas canvas, float left, float top, float size, int color, Paint paint, float lineWidth) {
        paint.setColor(color);
        paint.setStyle(lineWidth > 0 ? Paint.Style.STROKE : Paint.Style.FILL);
        paint.setStrokeWidth(lineWidth);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        canvas.save();
        canvas.translate(left, top);
        canvas.scale(size / 24, size / 24);
        canvas.drawPath(path, paint);
        canvas.restore();
    }
}
