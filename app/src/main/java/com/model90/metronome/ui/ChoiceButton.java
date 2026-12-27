package com.model90.metronome.ui;

import android.content.Context;

import com.model90.metronome.graphics.Box;

/** A button that stands for one of several values. The chosen one is highlighted. */
abstract class ChoiceButton extends BoxButton implements Block {

    // Sizes in dp
    private float smallestHeight = 34;
    private float paddingX = 4;
    private float paddingY = 4;

    private PanelLook look;

    ChoiceButton(Context context) {
        super(context);
        setChecked(false);
    }

    /** Sizes in dp. */
    ChoiceButton size(float smallestHeight, float paddingX, float paddingY) {
        this.smallestHeight = smallestHeight;
        this.paddingX = paddingX;
        this.paddingY = paddingY;
        return this;
    }

    final float smallestHeight() {
        return smallestHeight;
    }

    final float paddingX() {
        return paddingX;
    }

    final float paddingY() {
        return paddingY;
    }

    /** Surface of the button, highlighted if it is the chosen one. */
    abstract Box surface(PanelLook look, boolean chosen);

    final PanelLook look() {
        return look;
    }

    @Override
    public final void setLook(PanelLook look) {
        this.look = look;
        setBox(surface(look, isChecked()));
    }

    final void setChosen(boolean chosen) {
        if (chosen == isChecked()) return;
        setChecked(chosen);
        if (look != null) setBox(surface(look, chosen));
    }

    @Override
    final boolean fadesBorder() {
        return true;
    }
}
