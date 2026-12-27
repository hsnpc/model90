package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.MaelzelScale;
import com.model90.metronome.Settings;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.TextStyle;

/**
 * The Italian term for the tempo, with the beat lamps below it. It lies on top of the tempo card instead of being
 * a part of it, so that the lamps do not have the whole card painted again with every beat.
 */
@SuppressLint("ViewConstructor")
final class TempoStatus extends Panel {

    // Sizes in dp
    private static final float GAP = 6;
    private static final float LAMP_ROW = 16;

    private final Settings settings;
    private final BeatLamps lamps = new BeatLamps(this, false);
    private CardLook look;
    private Metrics metrics;
    private Box badge;
    private TextStyle termStyle;

    TempoStatus(Context context, Settings settings) {
        super(context);
        this.settings = settings;
    }

    void setLook(CardLook look, Beat shown) {
        this.look = look;
        badge = look.termBadge();
        lamps.setStyles(look.beatLamp(), look.bellLamp());
        update(shown);
    }

    /** Shows another tempo or another number of beats. */
    void update(Beat shown) {
        lamps.setBeats(settings, shown);
        invalidate();
    }

    void showBeat(Beat beat) {
        lamps.show(beat);
    }

    /* ----------------------------------------------------------------------------- layout */

    /** Adapts to the size of the window. */
    void fit(Metrics metrics) {
        this.metrics = metrics;
        termStyle = settings.classic
            ? TextStyle.serif(700, true, px(11.5)).spacing(0.04 * px(11.5))
            : TextStyle.sans(700, px(metrics.termSize)).spacing(metrics.termSpacing * px(metrics.termSize));
        termStyle.color(look.theme.spark);
        lamps.setSpacing(metrics.lampGap, metrics.lampPadding);
    }

    private String term() {
        return MaelzelScale.termFor(settings.bpm).name;
    }

    private float termWidth() {
        return termStyle.width(term()) + 2 * (px(metrics.termPaddingX) + hairline());
    }

    private float termHeight() {
        return termStyle.lineHeight() + 2 * (px(metrics.termPaddingY) + hairline());
    }

    /** Width that term and lamps need, in pixels. */
    float neededWidth() {
        return Math.max(lamps.width(), termWidth());
    }

    float neededHeight() {
        return termHeight() + px(GAP + LAMP_ROW);
    }

    @Override
    boolean isReady() {
        return look != null && termStyle != null;
    }

    @Override
    void arrange() {
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        float termLeft = width() - termWidth();
        drawBox(canvas, badge, termLeft, 0, termWidth(), termHeight());
        lamps.draw(canvas, exactX(width() - lamps.width()), exactY(termHeight() + px(GAP + LAMP_ROW / 2)));
        moveToExactCorner(canvas);
        termStyle.drawCentred(canvas, term(), termLeft + hairline() + px(metrics.termPaddingX), termHeight() / 2);
    }

    @Override
    boolean letsTouchesThrough() {
        return true;
    }
}
