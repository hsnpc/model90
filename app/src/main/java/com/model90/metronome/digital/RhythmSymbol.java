package com.model90.metronome.digital;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import com.model90.metronome.graphics.SvgPath;
import com.model90.metronome.graphics.Symbol;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A subdivision pattern in musical notation, in a drawing 60 units wide around the origin. */
public final class RhythmSymbol implements Symbol {

    private static final float WIDTH = 60;
    /** Width of the drawing in relation to its height. */
    public static final float PROPORTION = WIDTH / 36;
    /** The notes sit a little above the origin. */
    private static final float MIDDLE_Y = -2;
    private static final float HEAD_TILT = -22;
    private static final float FLAG_WIDTH = 2.2f;
    private static final float BRACKET_WIDTH = 1.6f;

    /** Heads, stems and beams. */
    private final Path notes = new Path();
    private Path flag;
    /** The bracket and the number of a triplet. */
    private Path bracket;
    private TextStyle number;
    private float numberY;

    private RhythmSymbol() {
    }

    /** @param rhythm id of a {@link com.model90.metronome.DigitalRhythm} */
    public static RhythmSymbol of(String rhythm) {
        RhythmSymbol symbol = new RhythmSymbol();
        switch (rhythm) {
            case "eighth":
                return symbol.heads(10, 6, 4.3, -13, 9).stems(9, -13, 2.3, -8, 14).beam(-9.1, -14.5, 24.2, 4.2);
            case "triplet":
                return symbol.heads(11, 5.1, 3.8, -19, 0, 19).stems(10, -10.5, 2.1, -14.5, 4.5, 23.5)
                    .beam(-15.5, -12, 40.1, 3.8).number(9.5, -14.5);
            case "sixteenth":
                return symbol.heads(11, 4.6, 3.4, -22, -8, 6, 20).stems(10, -13, 2, -18, -4, 10, 24)
                    .beam(-19, -14, 44, 3.4).beam(-19, -8.5, 44, 3.2);
            case "dotted":
                return symbol.heads(10, 5.8, 4.2, -14, 13).dot(-4.2).stems(9, -13, 2.2, -9, 18)
                    .beam(-10, -14.2, 29.1, 3.8).beam(8.5, -8.5, 10.6, 3.5);
            case "shuffle":
                symbol.bracket = SvgPath.parse("M-18.5-11.5L-18.5-15.5L-4.5-15.5M8.5-15.5L22.5-15.5L22.5-11.5");
                symbol.flag = SvgPath.parse("M16.4-8.5Q24.5-4.8 21.8 2.6");
                return symbol.heads(11, 5.6, 4.1, -13.5, 11.5).roundStem(-8.6, 10, -8.5, 2.2)
                    .roundStem(16.4, 10, -8.5, 2.2).number(9.2, -12);
            case "invDotted":
                return symbol.heads(10, 5.8, 4.2, -15, 11).dot(21).stems(9, -13, 2.2, -10, 16)
                    .beam(-11.1, -14.2, 28.2, 3.8).beam(-11.1, -8.5, 10.6, 3.5);
            case "e2s":
                return symbol.heads(11, 5, 3.7, -18, 1, 17).stems(10, -12.5, 2.1, -13.6, 5.4, 21.4)
                    .beam(-14.6, -13.8, 37, 3.5).beam(4.4, -8.3, 18, 3.3);
            case "s2e":
                return symbol.heads(11, 5, 3.7, -19, -3, 16).stems(10, -12.5, 2.1, -14.6, 1.4, 20.4)
                    .beam(-15.6, -13.8, 37, 3.5).beam(-15.6, -8.3, 18, 3.3);
            default:
                return symbol.heads(9, 6.8, 4.8, -2).roundStem(3.8, 8, -15, 2.5);
        }
    }

    /* -------------------------------------------------------------------------- its parts */

    private static RectF box(double left, double top, double width, double height) {
        return new RectF((float) left, (float) top, (float) (left + width), (float) (top + height));
    }

    private RhythmSymbol heads(double y, double radiusX, double radiusY, double... positions) {
        for (double x : positions) {
            Path head = new Path();
            head.addOval(box(x - radiusX, y - radiusY, 2 * radiusX, 2 * radiusY), Path.Direction.CW);
            Matrix tilt = new Matrix();
            tilt.setRotate(HEAD_TILT, (float) x, (float) y);
            notes.addPath(head, tilt);
        }
        return this;
    }

    /** The dot that lengthens a note. */
    private RhythmSymbol dot(double x) {
        notes.addCircle((float) x, 9, 2.1f, Path.Direction.CW);
        return this;
    }

    private RhythmSymbol stems(double bottom, double top, double width, double... positions) {
        for (double x : positions) notes.addRect(box(x - width / 2, top, width, bottom - top), Path.Direction.CW);
        return this;
    }

    private RhythmSymbol roundStem(double x, double bottom, double top, double width) {
        float half = (float) width / 2;
        notes.addRoundRect(box(x - half, top - half, width, bottom - top + width), half, half, Path.Direction.CW);
        return this;
    }

    private RhythmSymbol beam(double left, double top, double width, double height) {
        notes.addRect(box(left, top, width, height), Path.Direction.CW);
        return this;
    }

    private RhythmSymbol number(double size, double baseline) {
        number = TextStyle.sans(900, size).anchor(Anchor.MIDDLE);
        numberY = (float) baseline;
        return this;
    }

    /* --------------------------------------------------------------------------- drawing */

    @Override
    public void draw(Canvas canvas, float left, float top, float size, int color, Paint paint) {
        float scale = size / WIDTH;
        canvas.save();
        canvas.translate(left + size / 2, top + size / 2 - MIDDLE_Y * scale);
        canvas.scale(scale, scale);
        draw(canvas, color, paint);
        canvas.restore();
    }

    /** Draws the symbol around the origin in its own size. */
    void draw(Canvas canvas, int color, Paint paint) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(notes, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        if (flag != null) {
            paint.setStrokeWidth(FLAG_WIDTH);
            canvas.drawPath(flag, paint);
        }
        if (bracket != null) {
            paint.setStrokeWidth(BRACKET_WIDTH);
            canvas.drawPath(bracket, paint);
        }
        if (number != null) number.color(color).draw(canvas, "3", 2, numberY);
    }
}
