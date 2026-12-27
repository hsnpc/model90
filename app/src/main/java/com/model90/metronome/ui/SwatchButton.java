package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;

/** A choice shown by a round color sample. */
@SuppressLint("ViewConstructor")
final class SwatchButton extends ChoiceButton {

    private final String name;
    private final Swatch swatch;

    /** @param name key of the spoken description among the texts */
    SwatchButton(Context context, String name, Swatch swatch) {
        super(context);
        this.name = name;
        this.swatch = swatch;
    }

    @Override
    public void setTexts(Texts texts) {
        setContentDescription(texts.get(name));
    }

    @Override
    Box surface(PanelLook look, boolean chosen) {
        return look.frame(chosen);
    }

    @Override
    public float heightAt(float width) {
        return px(smallestHeight());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawBox(canvas);
        float x = exactLeft() + exactWidth() / 2;
        float y = exactTop() + exactHeight() / 2;
        swatch.draw(canvas, density, x, y, look().swatchOutline());
    }
}
