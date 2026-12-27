package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.graphics.Box;

/** A slider of the audio sync dialog: a thin bar over the whole width with a round button on it. */
@SuppressLint("ViewConstructor")
final class SyncSlider extends Slider {

    // Sizes in dp
    static final float SMALL_HEIGHT = 23;
    static final float LARGE_HEIGHT = 32;
    private static final float SMALL_BAR = 5;
    private static final float LARGE_BAR = 7;

    private final Box thumb;
    private final float barHeight;
    private final Paint paint = new Paint();
    private SyncStepper.OnStep onArrowKey = super::step;

    static SyncSlider small(Context context, SyncLook look, int min, int max, OnSlide onSlide) {
        return new SyncSlider(context, look, look.smallThumb(), 7.5f, SMALL_BAR, min, max, onSlide);
    }

    static SyncSlider large(Context context, SyncLook look, int min, int max, OnSlide onSlide) {
        return new SyncSlider(context, look, look.largeThumb(), 11, LARGE_BAR, min, max, onSlide);
    }

    private SyncSlider(Context context, SyncLook look, Box thumb, float thumbRadius, float barHeight,
                       int min, int max, OnSlide onSlide) {
        super(context, min, max, thumbRadius, 0, onSlide);
        this.thumb = thumb;
        this.barHeight = barHeight * density;
        paint.setColor(look.border);
    }

    void setOnArrowKey(SyncStepper.OnStep onArrowKey) {
        this.onArrowKey = onArrowKey;
    }

    @Override
    boolean letsPageScroll() {
        return true;
    }

    @Override
    void step(int direction) {
        onArrowKey.onStep(direction);
    }

    @Override
    void drawTrack(Canvas canvas) {
        float top = Math.round((getHeight() - barHeight) / 2);
        canvas.drawRect(0, top, getWidth(), top + Math.round(barHeight), paint);
    }

    @Override
    Box thumb() {
        return thumb;
    }
}
