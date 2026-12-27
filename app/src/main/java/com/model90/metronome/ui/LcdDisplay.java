package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;
import com.model90.metronome.digital.DisplayArt;
import com.model90.metronome.digital.LcdArt;

/** The retro LCD. Its large digits can be dragged to the left and right. */
@SuppressLint("ViewConstructor")
final class LcdDisplay extends Display {

    /** Travel on the screen that changes the tempo by one beat per minute, in dp. */
    private static final float TEMPO_STEP = 2.6f;

    private final DisplayPart digits;

    LcdDisplay(Context context, Metronome metronome) {
        super(context, metronome);
        digits = new Digits(context);
        addView(digits);
    }

    @Override
    float bezelWidth() {
        return px(6);
    }

    @Override
    float artHeight() {
        return LcdArt.HEIGHT;
    }

    @Override
    DisplayArt createArt(ConsoleLook look, float dpPerUnit) {
        return new LcdArt(settings, look.theme);
    }

    @Override
    void arrangeAreas(DrawingFrame frame) {
        digits.place(frame, LcdArt.DIGITS_AREA);
    }

    private final class Digits extends DragArea {
        private final SidewaysDrag drag = new SidewaysDrag();

        Digits(Context context) {
            super(context);
        }

        @Override
        void begin(float x, float y) {
            drag.begin(x, unitsFor(TEMPO_STEP));
        }

        @Override
        void follow(float x, float y) {
            int steps = drag.moveTo(x);
            if (steps != 0) metronome.digital.turnTo(settings.digitalBpm + steps, true);
        }
    }
}
