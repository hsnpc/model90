package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.mix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;

import com.model90.metronome.Settings;
import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Transition;

/** The beats of a measure in the audio sync dialog. The lamp of the current beat lights up and swells. */
@SuppressLint("ViewConstructor")
final class SyncLamps extends Panel {

    // Sizes in dp
    private static final float SIZE = 9.5f;
    private static final float BORDER = 1.5f;
    private static final float GAP = 6;
    private static final float PADDING_X = 8;
    private static final float PADDING_Y = 5;
    private static final float LEAST_HEIGHT = 26;

    private static final float LIT_SCALE = 1.28f;
    private static final float FADE_NANOS = 50e6f;
    private static final float MUTED_OPACITY = 0.35f;

    private final Settings settings;
    private final SyncLook look;
    private final Paint dashed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int lit = -1;
    private int fading = -1;
    private long changedAt;

    SyncLamps(Context context, SyncLook look, Settings settings) {
        super(context);
        this.look = look;
        this.settings = settings;
        dashed.setStyle(Paint.Style.STROKE);
    }

    /** Without a bell two lamps alternate. */
    int count() {
        if (settings.digitalMode) return settings.accents.length;
        return settings.bellBeats > 0 ? settings.bellBeats : 2;
    }

    private boolean isStressed(int lamp) {
        return settings.digitalMode ? settings.accents[lamp] == BeatPattern.ACCENT
            : settings.bellBeats > 0 && lamp == 0;
    }

    private boolean isMuted(int lamp) {
        return settings.digitalMode && settings.accents[lamp] == BeatPattern.MUTED;
    }

    /** @param beat counted from the start of the test, negative for none */
    void show(int beat) {
        int next = beat < 0 ? -1 : beat % count();
        if (next == lit) return;
        fading = lit;
        lit = next;
        changedAt = System.nanoTime();
        invalidate();
    }

    /* ----------------------------------------------------------------------------- layout */

    private int lampsPerRow(float width) {
        return Math.max(1, (int) ((width - 2 * px(PADDING_X) + px(GAP)) / px(SIZE + GAP)));
    }

    float heightAt(float width) {
        int rows = (count() + lampsPerRow(width) - 1) / lampsPerRow(width);
        return Math.max(px(LEAST_HEIGHT), hairline() + 2 * px(PADDING_Y) + rows * px(SIZE + GAP) - px(GAP));
    }

    @Override
    void arrange() {
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        float progress = Math.min(1, (System.nanoTime() - changedAt) / FADE_NANOS);
        float eased = Transition.EASE.getInterpolation(progress);
        int perRow = lampsPerRow(width());
        int rows = (count() + perRow - 1) / perRow;
        float top = hairline() + (height() - hairline() - rows * px(SIZE + GAP) + px(GAP)) / 2;
        for (int lamp = 0; lamp < count(); lamp++) {
            int row = lamp / perRow;
            int inRow = Math.min(perRow, count() - row * perRow);
            float left = (width() - inRow * px(SIZE + GAP) + px(GAP)) / 2 + lamp % perRow * px(SIZE + GAP);
            float brightness = lamp == lit ? eased : lamp == fading ? 1 - eased : 0;
            drawLamp(canvas, lamp, snapped(left, top + row * px(SIZE + GAP), px(SIZE), px(SIZE)), brightness);
        }
        if (progress < 1) postInvalidateOnAnimation();
    }

    private void drawLamp(Canvas canvas, int lamp, RectF area, float brightness) {
        boolean stressed = isStressed(lamp);
        int fill = mix(look.lampLight(stressed), brightness, look.lampFill(stressed));
        int border = lamp == lit ? look.lampLight(stressed) : look.lampBorder(stressed);
        Box box = new Box(density, 999).fill(fill);
        int glow = fade(look.lampGlow(stressed), brightness);
        if (brightness > 0) box.shadow(0, 0, SyncLook.lampGlowSize(stressed), glow);
        if (!isMuted(lamp)) box.border(BORDER, border);
        canvas.save();
        float scale = 1 + (LIT_SCALE - 1) * brightness;
        canvas.scale(scale, scale, area.centerX(), area.centerY());
        if (isMuted(lamp)) canvas.saveLayerAlpha(null, Math.round(MUTED_OPACITY * 255));
        box.draw(canvas, area.left, area.top, area.right, area.bottom);
        if (isMuted(lamp)) {
            drawDashes(canvas, area, border);
            canvas.restore();
        }
        canvas.restore();
    }

    /** The dashes start at the top. Between them are gaps of about half their length, so that they come out even. */
    private void drawDashes(Canvas canvas, RectF area, int color) {
        float width = Box.borderPixels(density, BORDER);
        float radius = (area.width() - width) / 2;
        float length = (float) (2 * Math.PI * radius);
        float dash = width * (width >= 3 ? 2 : 3);
        float wantedGap = width * (width >= 3 ? 1 : 2);
        int count = (int) (length / (dash + wantedGap));
        float gap = length / count - dash;
        float smallerGap = length / (count + 1) - dash;
        if (smallerGap > 0 && Math.abs(smallerGap - wantedGap) <= Math.abs(gap - wantedGap)) gap = smallerGap;
        dashed.setColor(color);
        dashed.setStrokeWidth(width);
        dashed.setPathEffect(new DashPathEffect(new float[]{dash, gap}, 0));
        canvas.rotate(-90, area.centerX(), area.centerY());
        canvas.drawCircle(area.centerX(), area.centerY(), radius, dashed);
    }
}
