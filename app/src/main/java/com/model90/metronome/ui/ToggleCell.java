package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

/** A cell for an option that is on or off, shown by a check mark. */
@SuppressLint("ViewConstructor")
final class ToggleCell extends CellButton {

    private static final int WEIGHT_ON = 700;

    private final int weightOff;
    private PanelLook look;
    private CheckMark mark;

    ToggleCell(Context context, String name, Runnable onClick) {
        this(context, name, 600, onClick);
    }

    /** @param weightOff weight of the label while the option is off */
    ToggleCell(Context context, String name, int weightOff, Runnable onClick) {
        super(context, name, weightOff, onClick);
        this.weightOff = weightOff;
        setChecked(false);
    }

    void setOn(boolean on) {
        if (on == isChecked()) return;
        setChecked(on);
        setWeight(on ? WEIGHT_ON : weightOff);
        if (look != null) updateColors();
    }

    private void updateColors() {
        setInk(look.toggleInk(isChecked()));
        mark = look.checkMark(isChecked());
    }

    @Override
    public void setLook(PanelLook look) {
        super.setLook(look);
        this.look = look;
        updateColors();
    }

    @Override
    float endWidth() {
        return px(CheckMark.SIZE);
    }

    @Override
    void drawEnd(Canvas canvas, float left, float middle, boolean mirrored) {
        mark.draw(canvas, left, middle, isChecked());
    }
}
