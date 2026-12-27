package com.model90.metronome.stage;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.white;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_X;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;

import com.model90.metronome.MaelzelScale;
import com.model90.metronome.MaelzelScale.Term;
import com.model90.metronome.Theme;
import com.model90.metronome.graphics.Gradient;
import com.model90.metronome.graphics.Scene;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** The tempo scale behind the pendulum, with the marks and the term of the current tempo highlighted. */
final class ScaleArt {

    /** Look of a mark, its number or a term in one of the three states. */
    private static final class Look {
        final int color;
        final float width;

        Look(int color, double alpha, double width) {
            this.color = fade(color, alpha);
            this.width = (float) width;
        }
    }

    private static final int NORMAL = 0;
    private static final int NEAREST = 1;
    private static final int CURRENT = 2;

    /** A term reaches this far above and below its line; marks within that range end beside it. */
    private static final double TERM_REACH = 4.35;

    private final boolean classic;
    private final boolean terms;
    private final ModelShape shape;
    private final Scene plate = new Scene();
    private final Look[] markLooks;
    private final Look[] numberLooks;
    private final Look[] termLooks;

    private final int count = MaelzelScale.MARKS.length;
    private final float[] y = new float[count];
    private final float[] inner = new float[count];
    private final float[] outer = new float[count];
    private final float[] numberX = new float[count];
    private final TextStyle[] numberStyles = new TextStyle[count];
    private final TextStyle[] termStyles = new TextStyle[MaelzelScale.TERMS.length];
    private final float[] termY = new float[MaelzelScale.TERMS.length];
    private final float[] termHalfWidth = new float[MaelzelScale.TERMS.length];

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hairline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path hairlinePath = new Path();

    ScaleArt(Theme theme, boolean terms) {
        this.classic = theme.classic;
        this.terms = terms;
        shape = ModelShape.of(classic);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(classic ? Paint.Cap.BUTT : Paint.Cap.ROUND);
        hairline.setStyle(Paint.Style.STROKE);
        hairline.setStrokeWidth(1.3f);
        hairline.setColor(fade(theme.scaleAccent, 0.9));
        hairline.setPathEffect(new DashPathEffect(new float[]{2, 2}, 0));
        for (int i = 0; i < count; i++) y[i] = rounded(shape.yOf(MaelzelScale.MARKS[i]), 100);
        if (classic) {
            markLooks = new Look[]{new Look(hex("1f1a14"), 0.92, 1.08), new Look(hex("92400e"), 0.96, 1.55),
                new Look(hex("b45309"), 1, 2.05)};
            numberLooks = new Look[]{new Look(hex("1b1611"), 0.95, 0), new Look(hex("78350f"), 0.96, 0),
                new Look(hex("9a3412"), 1, 0)};
            termLooks = new Look[]{new Look(hex("2c241b"), 0.90, 0), null, new Look(hex("9a3412"), 1, 0)};
            layOutClassic(theme);
        } else {
            markLooks = new Look[]{new Look(theme.scaleInk, 0.8, 1.25), new Look(theme.scaleNear, 0.95, 1.6),
                new Look(theme.scaleAccent, 1, 2.1)};
            numberLooks = new Look[]{new Look(theme.scaleInk, 0.84, 0), new Look(theme.scaleNearText, 0.95, 0),
                new Look(theme.scaleAccentText, 1, 0)};
            termLooks = new Look[]{new Look(theme.scaleInk, 0.72, 0), null, new Look(theme.scaleAccentText, 1, 0)};
            layOutModern();
        }
    }

    private static float rounded(double value, int steps) {
        return Math.round(value * steps) / (float) steps;
    }

    private void layOutModern() {
        for (int i = 0; i < MaelzelScale.TERMS.length && terms; i++) {
            Term term = MaelzelScale.TERMS[i];
            float centre = shape.yOf(term.printedAt);
            double spacing = term.name.length() >= 9 ? 0.68 : 0.88;
            termStyles[i] = TextStyle.sans(700, 7.35).spacing(spacing).anchor(Anchor.MIDDLE);
            termY[i] = rounded(centre + 2.55, 100);
            termHalfWidth[i] = termStyles[i].width(term.name) / 2;
        }
        for (int i = 0; i < count; i++) {
            int mark = MaelzelScale.MARKS[i];
            int side = ModelShape.isLeft(mark) ? -1 : 1;
            double span = modernSpan(mark);
            outer[i] = rounded(PIVOT_X + side * span, 10);
            inner[i] = rounded(PIVOT_X + side * Math.min(gapBesideTerm(shape.yOf(mark), 1.2), span - 3.2), 10);
            numberX[i] = rounded(PIVOT_X + side * (span + 4.5), 10);
            numberStyles[i] = TextStyle.sans(600, mark <= 58 ? 7.2 : mark <= 76 ? 7.9 : 8.7)
                .anchor(side < 0 ? Anchor.END : Anchor.START);
        }
    }

    private static double modernSpan(double bpm) {
        return 29.8 + ModelShape.positionOf(bpm) * 10.2;
    }

    private double gapBesideTerm(float y, double gap) {
        for (int i = 0; i < MaelzelScale.TERMS.length && terms; i++) {
            if (Math.abs(y - shape.yOf(MaelzelScale.TERMS[i].printedAt)) <= TERM_REACH) {
                gap = Math.max(gap, termHalfWidth[i] + 2.5);
            }
        }
        return gap;
    }

    private void layOutClassic(Theme theme) {
        double halfPlate = terms ? 38 : 32;
        double column = terms ? 17.2 : 7.8;
        double left = PIVOT_X - halfPlate;
        double right = PIVOT_X + halfPlate;
        plate.rect(left + 2.2, 84, halfPlate * 2, 348, 0).fill(black(0.52));
        plate.rect(left, 82, halfPlate * 2, 348, 0).fill(Gradient.horizontal()
            .stop(0, theme.plateMetal[0]).stop(0.20, theme.plateMetal[1]).stop(0.50, theme.plateMetal[2])
            .stop(0.82, theme.plateMetal[3]).stop(1, theme.plateMetal[4])).stroke(hex("4d4436"), 0.9);
        plate.line(left + 1, 83, left + 1, 429).stroke(white(0.65), 0.8);
        if (terms) {
            int rule = hex("2c2620");
            plate.line(PIVOT_X - column, 86, PIVOT_X - column, shape.scaleBottom).stroke(rule, 0.9);
            plate.line(PIVOT_X + column, 86, PIVOT_X + column, shape.scaleBottom).stroke(rule, 0.9);
            plate.line(PIVOT_X - column, shape.scaleBottom, right, shape.scaleBottom).stroke(rule, 0.85);
        } else {
            plate.line(PIVOT_X - column, 86, PIVOT_X - column, 429).stroke(hex("3a3228"), 0.85);
            plate.line(PIVOT_X + column, 86, PIVOT_X + column, 429).stroke(hex("3a3228"), 0.85);
            plate.circle(PIVOT_X, 90, 1.7).fill(hex("575046")).stroke(hex("1f1b16"), 0.5);
        }

        for (int i = 0; i < MaelzelScale.TERMS.length && terms; i++) {
            Term term = MaelzelScale.TERMS[i];
            boolean tight = term.name.length() >= 10;
            TextStyle style = TextStyle.serif(700, true, tight ? 5.95 : 6.35).anchor(Anchor.MIDDLE);
            if (tight) style.stretch(31.4 / style.width(term.titleCase()));
            termStyles[i] = style;
            termY[i] = rounded(shape.yOf(term.printedAt) + 2.0, 100);
        }
        double margin = terms ? 0 : 2.2;
        for (int i = 0; i < count; i++) {
            int mark = MaelzelScale.MARKS[i];
            int side = ModelShape.isLeft(mark) ? -1 : 1;
            inner[i] = rounded(PIVOT_X + side * column, 10);
            outer[i] = rounded(PIVOT_X + side * (halfPlate - margin), 10);
            numberX[i] = rounded(PIVOT_X + side * (column + halfPlate - margin) / 2, 10);
            double size = terms ? (mark <= 58 ? 6.3 : 7.1) : mark <= 58 ? 6.5 : mark <= 76 ? 7.2 : 7.8;
            numberStyles[i] = TextStyle.serif(700, false, size).anchor(Anchor.MIDDLE);
        }
    }

    /** @param snap whether the tempo is tied to the marks; otherwise a hairline shows tempos in between */
    void draw(Canvas canvas, int bpm, boolean snap) {
        plate.draw(canvas);
        Term current = MaelzelScale.termFor(bpm);
        for (int i = 0; i < MaelzelScale.TERMS.length && terms; i++) {
            Term term = MaelzelScale.TERMS[i];
            termStyles[i].color(termLooks[term == current ? CURRENT : NORMAL].color)
                .draw(canvas, classic ? term.titleCase() : term.name, PIVOT_X, termY[i]);
        }
        int nearest = MaelzelScale.nearestMark(bpm);
        for (int i = 0; i < count; i++) {
            int mark = MaelzelScale.MARKS[i];
            int state = mark == bpm ? CURRENT : mark == nearest ? NEAREST : NORMAL;
            line.setColor(markLooks[state].color);
            line.setStrokeWidth(markLooks[state].width);
            canvas.drawLine(inner[i], y[i], outer[i], y[i], line);
            numberStyles[i].color(numberLooks[state].color)
                .draw(canvas, String.valueOf(mark), numberX[i], y[i] + (classic ? -1.25f : 2.65f));
        }
        if (!snap && nearest != bpm) drawHairline(canvas, bpm);
    }

    private void drawHairline(Canvas canvas, int bpm) {
        float at = shape.yOf(bpm);
        double to;
        double from;
        if (classic) {
            to = terms ? 36.8 : 29.8;
            from = terms ? 17.2 : 7.8;
        } else {
            to = modernSpan(bpm);
            from = Math.min(gapBesideTerm(at, 1.6), to - 3.0);
        }
        hairlinePath.rewind();
        hairlinePath.moveTo((float) (PIVOT_X - to), at);
        hairlinePath.lineTo((float) (PIVOT_X - from), at);
        hairlinePath.moveTo((float) (PIVOT_X + from), at);
        hairlinePath.lineTo((float) (PIVOT_X + to), at);
        canvas.drawPath(hairlinePath, hairline);
    }
}
