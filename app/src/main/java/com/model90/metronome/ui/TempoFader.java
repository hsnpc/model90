package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.white;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Box;

/** The fader below the retro LCD: a polished button in a slot. */
@SuppressLint("ViewConstructor")
final class TempoFader extends Slider {

    private static final float THUMB_RADIUS = 10;
    private static final float SLOT_HEIGHT = 7;

    private final Box slot = new Box(density, 999).fill(hex("0d1016")).border(1, white(0.08))
        .innerShadow(0, 2, 4, black(0.85));
    private final Box thumb = new Box(density, THUMB_RADIUS)
        .radial(0.35, 0.30, hex("f8fafc"), hex("94a3b8"), hex("475569")).stops(0, 0.68f, 1)
        .border(1, black(0.65)).shadow(0, 2, 6, black(0.55));

    TempoFader(Context context, OnSlide onSlide) {
        super(context, Settings.MIN_DIGITAL_BPM, Settings.MAX_DIGITAL_BPM, THUMB_RADIUS, 1, onSlide);
    }

    @Override
    void drawTrack(Canvas canvas) {
        float top = Math.round((getHeight() - SLOT_HEIGHT * density) / 2);
        slot.draw(canvas, 0, top, getWidth(), top + Math.round(SLOT_HEIGHT * density));
    }

    @Override
    Box thumb() {
        return thumb;
    }
}
