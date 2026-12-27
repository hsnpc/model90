package com.model90.metronome.digital;

import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathEffect;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import com.model90.metronome.Settings;
import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.graphics.SvgPath;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/**
 * The OLED: a dial around the tempo, the beats above it and the swinging light below. The tempo can be set with a
 * bar at the bottom; without it the dial is larger and has a button on either side.
 */
public final class OledArt extends DisplayArt {

    public static final float HEIGHT = 292;
    public static final float DIAL_X = WIDTH / 2;
    /** Size of the swinging light with its glow. */
    public static final float SWING_LIGHT_RADIUS = 11.2f;
    /** The scale of the dial reaches this far from the top to either side, in degrees. */
    public static final float DIAL_END = 130;
    public static final float BAR_LEFT = 40;
    public static final float BAR_WIDTH = 252;
    private static final float BAR_Y = 267;

    private static final int TICKS = 41;
    /** Share of the tempo range from which on the dial changes its color. */
    private static final float FAST = 0.72f;
    private static final float BLOOM = 2.4f;

    /** Width and center line of the digits, 48 units high. */
    private static final int[] DIGIT_WIDTHS = {30, 24, 30, 30, 31, 30, 30, 30, 30, 30};
    private static final Path[] DIGITS = paths(
        "M8.5 4L21.5 4L26 8.5L26 39.5L21.5 44L8.5 44L4 39.5L4 8.5Z",
        "M6 9.5L11.5 4L14.5 4L14.5 44M5.5 44L22 44",
        "M4.5 10L9 4L21.5 4L26 8.5L26 19.5L21.5 24L8.5 24L4 28.5L4 44L26.5 44",
        "M4.5 4L21.5 4L26 8.5L26 19.5L21 24L10.5 24M21 24L26 28.5L26 39.5L21.5 44L4.5 44",
        "M21.5 44L21.5 4L18 4L4 30.5L4 32.5L27.5 32.5",
        "M25.5 4L4.5 4L4.5 22.5L21.5 22.5L26 27L26 39.5L21.5 44L4.5 44",
        "M24 4L9 4L4 9L4 39.5L8.5 44L21.5 44L26 39.5L26 27.5L21.5 23L4 23",
        "M4.5 10L4.5 4L26 4L26 8.5L12.5 44",
        "M8.5 4L21.5 4L26 8.5L26 19.5L21.5 24L26 28.5L26 39.5L21.5 44L8.5 44L4 39.5L4 28.5L8.5 24L4 19.5L4 8.5Z"
            + "M8.5 24L21.5 24",
        "M26 25L8.5 25L4 20.5L4 8.5L8.5 4L21.5 4L26 8.5L26 39.5L21.5 44L6 44");
    private static final float DIGIT_HEIGHT = 48;
    private static final float DIGIT_GAP = 5.2f;
    private static final float DIGIT_WIDENING = 1.15f;
    /** Outline of muted beats. */
    private static final PathEffect DASHES = new DashPathEffect(new float[]{2.4f, 2.4f}, 0);

    /** Round buttons for one beat per minute less and more. */
    public final RectF slower;
    public final RectF faster;
    /** Where the bar can be dragged. */
    public final RectF barArea = new RectF(35, 251, 297, 283);
    private final OledLayout layout;
    private final float digitsLine;
    private final TextStyle term;
    private final TextStyle volume;
    private final TextStyle unit;
    private final TextStyle barTitle;
    private final Path track;
    private final RectF rect = new RectF();
    private final Path digit = new Path();
    private final Matrix digitPlace = new Matrix();
    private final Paint swingLightGlow = new Paint(Paint.DITHER_FLAG);
    private final Paint reflection = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final GlowingDot pointer;
    private final GlowingDot fastPointer;
    private final GlowingDot thumb;
    private GlowingDot litBeat;
    private GlowingDot litAccent;
    private float litRadius;

    /** @param dpPerUnit size of a unit on the console; the line of the digits has a fixed width there */
    public OledArt(Settings settings, DigitalTheme theme, float dpPerUnit) {
        super(settings, theme, new RectF(139, 3.5f, 193, 27.5f), new RectF(208, 3, 324, 31));
        layout = new OledLayout(settings.oledTempoBar);
        slower = settings.oledTempoBar ? new RectF(10, 256, 32, 278) : new RectF(13, 165, 51, 203);
        faster = settings.oledTempoBar ? new RectF(300, 256, 322, 278) : new RectF(281, 165, 319, 203);
        digitsLine = layout.digitsLine / dpPerUnit;
        term = TextStyle.sans(800, 10.2).color(theme.accent);
        volume = TextStyle.sans(700, 9.5).anchor(Anchor.END);
        unit = TextStyle.sans(800, layout.unitSize).spacing(2.6).anchor(Anchor.MIDDLE).color(theme.primary);
        barTitle = TextStyle.sans(800, 8.8).spacing(2.4).anchor(Anchor.MIDDLE).color(fade(theme.primary, 0.9));
        track = SvgPath.parse(layout.track);
        pointer = new GlowingDot(4.3, theme.digit, theme.primary, 2, BLOOM, 1.6);
        fastPointer = new GlowingDot(4.3, theme.digit, theme.accent, 2, BLOOM, 1.6);
        thumb = new GlowingDot(6.8, theme.digit, theme.primary, 2.2, BLOOM, 1.6);
        int light = theme.primary;
        swingLightGlow.setShader(new RadialGradient(0, 0, SWING_LIGHT_RADIUS,
            new int[]{fade(light, 0.95), fade(light, 0.52), fade(light, 0.16), fade(light, 0)},
            new float[]{0, 0.36f, 0.68f, 1}, Shader.TileMode.CLAMP));
        reflection.setShader(new LinearGradient(0, 0, 1, 1, new int[]{white(0.05), white(0.01), white(0)},
            new float[]{0, 0.42f, 0.58f}, Shader.TileMode.CLAMP));
        Matrix stretch = new Matrix();
        stretch.setScale(WIDTH, HEIGHT);
        reflection.getShader().setLocalMatrix(stretch);
    }

    private static Path[] paths(String... data) {
        Path[] paths = new Path[data.length];
        for (int i = 0; i < data.length; i++) paths[i] = SvgPath.parse(data[i]);
        return paths;
    }

    /** Position of the tempo between the slowest and the fastest, 0 to 1. */
    private float ratio() {
        return (settings.digitalBpm - Settings.MIN_DIGITAL_BPM)
            / (float) (Settings.MAX_DIGITAL_BPM - Settings.MIN_DIGITAL_BPM);
    }

    @Override
    public float height() {
        return HEIGHT;
    }

    /* ------------------------------------------------------------------------- touch areas */

    public float dialY() {
        return layout.dialY;
    }

    /** Whether a point, measured from the middle of the dial, lies on the ring that sets the tempo. */
    public boolean isOnRing(float x, float y) {
        double distance = Math.hypot(x, y);
        return distance >= layout.ringInner && distance <= layout.ringOuter && y <= Math.abs(x);
    }

    public float ringRadius() {
        return layout.ringOuter;
    }

    /* --------------------------------------------------------------------------- the picture */

    @Override
    public void draw(Canvas canvas, boolean playing) {
        drawTerm(canvas);
        drawVolume(canvas);
        drawDial(canvas);
        drawDigits(canvas);
        unit.draw(canvas, "BPM", DIAL_X, layout.unitY);
        if (isSwingShown(playing)) drawTrack(canvas);
        if (settings.oledTempoBar) drawBar(canvas);
        drawStepper(canvas, slower, false);
        drawStepper(canvas, faster, true);
    }

    private void drawTerm(Canvas canvas) {
        String text = term();
        term.size(isLong(text) ? 9.2 : 10.2).spacing(isLong(text) ? 0.9 : 1.2).draw(canvas, text, 15, 21);
    }

    private void drawVolume(Canvas canvas) {
        boolean silent = settings.audibleVolume() == 0;
        String text = silent ? "MUTE" : (isBoosted() ? "BOOST " : "") + settings.volume + "%";
        int color = silent ? hex("64748b") : isBoosted() ? theme.accent : theme.primarySoft;
        volume.color(color).draw(canvas, text, 268, 20.5f);
        int lit = litVolumeBars(8);
        for (int i = 0; i < 8; i++) {
            fill(i >= lit ? theme.grid : i >= 6 ? theme.accent : theme.primary);
            float left = 273 + i * 5.2f;
            float top = 18 - i * 0.65f;
            rect.set(left, top, left + 3.5f, top + 3.4f + i * 0.65f);
            canvas.drawRoundRect(rect, 1, 1, paint);
        }
    }

    private void drawDial(Canvas canvas) {
        int lit = Math.round(ratio() * (TICKS - 1));
        for (int i = 0; i < TICKS; i++) {
            boolean major = i % 4 == 0;
            stroke(i > lit ? theme.grid : i > TICKS * FAST ? theme.accent : theme.primary, major ? 2.1f : 1.4f);
            double angle = Math.toRadians(DIAL_END * (2.0 * i / (TICKS - 1) - 1));
            float x = (float) Math.sin(angle);
            float y = (float) -Math.cos(angle);
            float start = major ? layout.longTick : layout.shortTick;
            canvas.drawLine(DIAL_X + start * x, layout.dialY + start * y,
                DIAL_X + layout.tickEnd * x, layout.dialY + layout.tickEnd * y, paint);
        }
        double angle = Math.toRadians(DIAL_END * (2.0 * ratio() - 1));
        float x = (float) (DIAL_X + layout.pointer * Math.sin(angle));
        float y = (float) (layout.dialY - layout.pointer * Math.cos(angle));
        (ratio() > FAST ? fastPointer : pointer).draw(canvas, x, y);
    }

    private void drawDigits(Canvas canvas) {
        float scaleY = layout.digitsScale;
        float scaleX = scaleY * DIGIT_WIDENING;
        String number = String.valueOf(settings.digitalBpm);
        float width = (number.length() - 1) * DIGIT_GAP * scaleX;
        for (int i = 0; i < number.length(); i++) width += DIGIT_WIDTHS[number.charAt(i) - '0'] * scaleX;
        float x = DIAL_X - width / 2;
        stroke(theme.digit, digitsLine);
        paint.setStrokeCap(Paint.Cap.SQUARE);
        paint.setStrokeJoin(Paint.Join.MITER);
        paint.setStrokeMiter(3);
        for (int i = 0; i < number.length(); i++) {
            int value = number.charAt(i) - '0';
            digitPlace.setScale(scaleX, scaleY);
            digitPlace.postTranslate(x, layout.digitsY - DIGIT_HEIGHT / 2 * scaleY);
            DIGITS[value].transform(digitPlace, digit);
            canvas.drawPath(digit, paint);
            x += (DIGIT_WIDTHS[value] + DIGIT_GAP) * scaleX;
        }
    }

    private void drawBar(Canvas canvas) {
        barTitle.draw(canvas, "TEMPO", DIAL_X, 250);
        fill(theme.grid);
        rect.set(BAR_LEFT, BAR_Y - 3, BAR_LEFT + BAR_WIDTH, BAR_Y + 3);
        canvas.drawRoundRect(rect, 3, 3, paint);
        float passed = Math.round(ratio() * BAR_WIDTH * 10) / 10f;
        float rounding = Math.min(3, passed / 2);
        fill(theme.primary);
        rect.right = BAR_LEFT + passed;
        canvas.drawRoundRect(rect, rounding, 3, paint);
        thumb.draw(canvas, BAR_LEFT + passed, BAR_Y);
    }

    /** The round buttons with a minus and a plus are small beside the bar and large beside the dial. */
    private void drawStepper(Canvas canvas, RectF area, boolean plus) {
        boolean small = settings.oledTempoBar;
        float x = area.centerX();
        float y = area.centerY();
        fill(white(small ? 0.04 : 0.05));
        canvas.drawCircle(x, y, area.width() / 2, paint);
        stroke(small ? white(0.10) : fade(theme.primary, 0.48), small ? 0.9f : 1.3f);
        canvas.drawCircle(x, y, area.width() / 2, paint);
        stroke(theme.primarySoft, small ? 1.8f : 2.3f);
        float arm = small ? 4 : 7;
        canvas.drawLine(x - arm, y, x + arm, y, paint);
        if (plus) canvas.drawLine(x, y - arm, x, y + arm, paint);
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(color);
        paint.setStrokeWidth(width);
    }

    /* ---------------------------------------------------------------------- the swinging light */

    public boolean isSwingShown(boolean playing) {
        return playing || settings.swingWhenStopped;
    }

    private void drawTrack(Canvas canvas) {
        stroke(theme.grid, 3);
        canvas.drawPath(track, paint);
        stroke(fade(theme.accent, 0.85), 1.5f);
        canvas.drawLine(DIAL_X, layout.centreTop, DIAL_X, layout.centreBottom, paint);
    }

    /** @param swing position from -1 to 1 */
    public float swingLightX(float swing) {
        return DIAL_X + swing * layout.swingWidth;
    }

    public float swingLightY(float swing) {
        return layout.swingY - (float) Math.pow(Math.abs(swing), 1.85) * layout.swingLift;
    }

    /** The light around the origin. */
    public void drawSwingLight(Canvas canvas) {
        canvas.drawCircle(0, 0, SWING_LIGHT_RADIUS, swingLightGlow);
        fill(theme.primary);
        canvas.drawCircle(0, 0, 4.5f, paint);
    }

    /* ----------------------------------------------------------------------- rhythm and beats */

    @Override
    public void drawRhythm(Canvas canvas) {
        canvas.save();
        rect.set(-25, -9.5f, 25, 9.5f);
        fill(white(0.04));
        canvas.drawRoundRect(rect, 6, 6, paint);
        stroke(white(0.08), 0.8f);
        canvas.drawRoundRect(rect, 6, 6, paint);
        canvas.translate(0, 1);
        canvas.scale(0.55f, 0.55f);
        RhythmSymbol.of(settings.rhythm).draw(canvas, theme.primarySoft, paint);
        canvas.restore();
    }

    @Override
    public BeatRow beatRow() {
        return new BeatRow(settings.accents.length, layout.beatY, layout.beatSpan, layout.beatStep, layout.beatRadii);
    }

    @Override
    public void drawBeat(Canvas canvas, float radius, int level, boolean lit) {
        boolean accented = level == BeatPattern.ACCENT;
        if (level == BeatPattern.MUTED) {
            float drawn = lit ? radius * 1.15f : radius;
            if (lit) {
                fill(rgba(148, 163, 184, 0.22));
                canvas.drawCircle(0, 0, drawn, paint);
            }
            stroke(hex(lit ? "94a3b8" : "334155"), 1.5f);
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setPathEffect(DASHES);
            canvas.drawCircle(0, 0, drawn, paint);
            paint.setPathEffect(null);
        } else if (lit) {
            prepareLitBeats(radius);
            (accented ? litAccent : litBeat).draw(canvas, 0, 0);
        } else {
            fill(accented ? theme.accentDim : theme.primaryDim);
            canvas.drawCircle(0, 0, radius, paint);
            stroke(accented ? theme.accent : theme.primary, accented ? 1.85f : 1.75f);
            canvas.drawCircle(0, 0, radius, paint);
            if (!accented) return;
            fill(theme.accent);
            canvas.drawCircle(0, 0, radius * 0.36f, paint);
        }
    }

    private void prepareLitBeats(float radius) {
        if (radius == litRadius) return;
        litRadius = radius;
        litBeat = new GlowingDot(radius * 1.15, theme.primary, theme.primarySoft, 2.2, BLOOM, 1.6);
        litAccent = new GlowingDot(radius * 1.15, theme.accent, theme.accentSoft, 2.3, 2.8, 1.7);
    }

    @Override
    public void drawReflection(Canvas canvas) {
        rect.set(0, 0, WIDTH, HEIGHT);
        canvas.drawRoundRect(rect, 18, 18, reflection);
    }
}
