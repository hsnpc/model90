package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

/** A push button for an option that is on or off, with a check mark behind its label. */
@SuppressLint("ViewConstructor")
class CheckButton extends PushButton {

    /** Space in front of the check mark in dp. */
    private final float markGap;
    private CheckMark mark;

    CheckButton(Context context, float gap) {
        super(context);
        markGap = gap;
        gap(gap);
    }

    final void setMark(CheckMark mark, boolean on) {
        this.mark = mark;
        setChecked(on);
        invalidate();
    }

    @Override
    final float trailingWidth() {
        return px(markGap + CheckMark.SIZE);
    }

    @Override
    final void drawTrailing(Canvas canvas, float left, float middle) {
        mark.draw(canvas, left + px(markGap), middle, isChecked());
    }
}
