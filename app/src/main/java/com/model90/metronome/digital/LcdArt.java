package com.model90.metronome.digital;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.white;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathEffect;
import android.graphics.RectF;
import android.graphics.Shader;

import com.model90.metronome.Settings;
import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.graphics.SvgPath;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** The retro LCD with its seven-segment digits. Segments that are switched off shine through faintly. */
public final class LcdArt extends DisplayArt {

    public static final float HEIGHT = 240;
    private static final float DIGITS_X = 45;
    private static final float DIGITS_Y = 46;
    private static final float DIGIT_STEP = 74;
    private static final float BEATS_Y = 206;
    /** Outline of muted beats. */
    private static final PathEffect DASHES = new DashPathEffect(new float[]{2.2f, 2.2f}, 0);

    /** Segments a to g: top, upper right, lower right, bottom, lower left, upper left, middle. */
    private static final Path[] SEGMENTS = {
        SvgPath.polygon("6.5,4 55.5,4 46.5,13 15.5,13"),
        SvgPath.polygon("58,6.5 58,54.5 53.5,55.2 49,50.5 49,15.5"),
        SvgPath.polygon("58,59.5 58,107.5 49,98.5 49,63.5 53.5,58.8"),
        SvgPath.polygon("55.5,110 6.5,110 15.5,101 46.5,101"),
        SvgPath.polygon("4,107.5 4,59.5 8.5,58.8 13,63.5 13,98.5"),
        SvgPath.polygon("4,54.5 4,6.5 13,15.5 13,50.5 8.5,55.2"),
        SvgPath.polygon("10.5,57 15,52.5 47,52.5 51.5,57 47,61.5 15,61.5"),
    };
    /** The segments that make up the digits 0 to 9. */
    private static final String[] DIGITS = {
        "abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgecd", "abc", "abcdefg", "abcdfg"
    };

    /** Where the digits can be dragged. */
    public static final RectF DIGITS_AREA = new RectF(31, 42, 307, 170);

    private final TextStyle term = TextStyle.sans(800, 10.8);
    private final TextStyle volume = TextStyle.sans(900, 7.8).spacing(0.6).anchor(Anchor.END);
    private final TextStyle unit = TextStyle.sans(800, 15.5).spacing(0.8);
    private final Paint reflection = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);

    public LcdArt(Settings settings, DigitalTheme theme) {
        super(settings, theme, new RectF(165, 4, 219, 32), new RectF(220, 4, 326, 32));
        term.color(theme.segment);
        unit.color(theme.segment);
        reflection.setShader(new LinearGradient(0, 0, 0, HEIGHT, white(0.07), black(0.04), Shader.TileMode.CLAMP));
    }

    @Override
    public float height() {
        return HEIGHT;
    }

    private int segment(boolean on) {
        return on ? theme.segment : theme.ghost;
    }

    @Override
    public void draw(Canvas canvas, boolean playing) {
        String text = term();
        term.size(isLong(text) ? 9.6 : 10.8).spacing(isLong(text) ? 0.95 : 1.4).draw(canvas, text, 16, 23);
        drawVolume(canvas);

        String number = String.valueOf(settings.digitalBpm);
        for (int place = 0; place < 3; place++) {
            int index = place - (3 - number.length());
            String lit = index >= 0 ? DIGITS[number.charAt(index) - '0'] : "";
            drawDigit(canvas, DIGITS_X + place * DIGIT_STEP, lit);
        }
        unit.draw(canvas, "BPM", DIGITS_X + 226, DIGITS_Y + 110);
    }

    private void drawDigit(Canvas canvas, float x, String lit) {
        paint.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.translate(x, DIGITS_Y);
        for (int i = 0; i < SEGMENTS.length; i++) {
            paint.setColor(segment(lit.indexOf('a' + i) >= 0));
            canvas.drawPath(SEGMENTS[i], paint);
        }
        canvas.restore();
    }

    private void drawVolume(Canvas canvas) {
        volume.size(7.8).spacing(0.6).color(segment(settings.audibleVolume() > 0)).draw(canvas, "VOLUME", 272, 16.5f);
        volume.size(7.6).spacing(0.6).color(segment(isBoosted())).draw(canvas, "BOOST", 272, 26.2f);
        int lit = litVolumeBars(7);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 7; i++) {
            float left = 276 + i * 5.2f;
            paint.setColor(segment(i < lit));
            canvas.drawRoundRect(left, 22.5f - i * 2.15f, left + 3.6f, 27, 0.5f, 0.5f, paint);
        }
    }

    @Override
    public void drawRhythm(Canvas canvas) {
        canvas.save();
        canvas.scale(0.60f, 0.60f);
        RhythmSymbol.of(settings.rhythm).draw(canvas, theme.segment, paint);
        canvas.restore();
    }

    @Override
    public BeatRow beatRow() {
        return new BeatRow(settings.accents.length, BEATS_Y, 286, 34, 9.5, 8.2, 7);
    }

    @Override
    public void drawBeat(Canvas canvas, float radius, int level, boolean lit) {
        boolean muted = level == BeatPattern.MUTED;
        boolean accented = level == BeatPattern.ACCENT;
        float ring = lit ? radius * 1.12f : radius;
        paint.setColor(fade(theme.segment, muted ? (lit ? 0.85 : 0.42) : lit ? 1 : 0.78));
        if (lit && !muted) {
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(0, 0, ring, paint);
        }
        outline(canvas, ring, accented ? 1.9f : 1.45f, muted);
        if (!accented) return;
        paint.setColor(theme.segment);
        if (lit) {
            outline(canvas, radius * 1.35f, 1.3f, false);
        } else {
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(0, 0, radius * 0.48f, paint);
        }
    }

    private void outline(Canvas canvas, float radius, float width, boolean dashed) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        if (dashed) paint.setPathEffect(DASHES);
        canvas.drawCircle(0, 0, radius, paint);
        paint.setPathEffect(null);
    }

    @Override
    public void drawReflection(Canvas canvas) {
        canvas.drawRoundRect(0, 0, WIDTH, HEIGHT, 12, 12, reflection);
    }
}
