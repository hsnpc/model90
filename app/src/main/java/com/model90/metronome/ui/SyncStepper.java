package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A number in the audio sync dialog, with a slider between two buttons for single steps. */
@SuppressLint("ViewConstructor")
final class SyncStepper extends Panel implements Block {

    // Sizes in dp
    private static final float BUTTON = 24;
    private static final float GAP = 5;
    private static final float LEAST_NUMBER_WIDTH = 32;

    interface OnStep {
        void onStep(int direction);
    }

    private final OnStep onStep;
    private final DialogButton less;
    private final DialogButton more;
    private final SyncSlider slider;
    private final TextStyle style;
    private String number = "";

    SyncStepper(Context context, SyncLook look, int min, int max, Slider.OnSlide onSlide, OnStep onStep) {
        super(context);
        this.onStep = onStep;
        less = button(look, "−", () -> onStep.onStep(-1));
        more = button(look, "+", () -> onStep.onStep(1));
        slider = SyncSlider.small(context, look, min, max, onSlide);
        style = TextStyle.sans(800, px(11.5)).anchor(Anchor.END).color(look.ink);
        addView(less);
        addView(slider);
        addView(more);
    }

    private DialogButton button(SyncLook look, String sign, Runnable onClick) {
        DialogButton button = new DialogButton(getContext(), BUTTON, 0, onClick);
        button.font(700, 13, 0).pressedScale(1);
        button.setSurface(look.button(6), look.ink, 0);
        button.setLabel(sign);
        return button;
    }

    /** Lets the arrow keys take the same steps as the buttons, which may be larger than one. */
    SyncStepper stepsWithKeys() {
        slider.setOnArrowKey(onStep);
        return this;
    }

    /** Names the parts for screen readers; all names are keys among the texts. */
    void describe(Texts texts, String name, String lessName, String moreName) {
        slider.setContentDescription(texts.get(name));
        less.setContentDescription(texts.get(lessName));
        more.setContentDescription(texts.get(moreName));
    }

    /**
     * @param position of the slider
     * @param number   that it stands for
     * @param meaning  of the number in words
     */
    void show(int position, int number, String meaning) {
        this.number = String.valueOf(number);
        slider.setValue(position);
        slider.setValueText(meaning);
        invalidate();
    }

    @Override
    public float heightAt(float width) {
        return px(BUTTON);
    }

    @Override
    void arrange() {
        float numberWidth = Math.max(px(LEAST_NUMBER_WIDTH), style.width(number));
        float moreLeft = width() - numberWidth - px(GAP + BUTTON);
        float sliderLeft = px(BUTTON + GAP);
        float sliderHeight = px(SyncSlider.SMALL_HEIGHT);
        place(less, 0, 0, px(BUTTON), px(BUTTON));
        place(slider, sliderLeft, (height() - sliderHeight) / 2, moreLeft - px(GAP) - sliderLeft, sliderHeight);
        place(more, moreLeft, 0, px(BUTTON), px(BUTTON));
    }

    @Override
    void paint(Canvas canvas) {
        moveToExactCorner(canvas);
        style.drawCentred(canvas, number, width(), height() / 2);
    }
}
