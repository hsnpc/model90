package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;

import java.util.ArrayList;
import java.util.List;

/** Buttons of equal width side by side, one for each value of a setting: words on a track, or color samples. */
@SuppressLint("ViewConstructor")
final class ChoiceRow<T> extends Panel implements Block {

    interface OnChoice<T> {
        void onChoice(T value);
    }

    private static final float TRACK_PADDING = 3;

    private final boolean onTrack;
    private final float gap;
    private final OnChoice<T> onChoice;
    private final List<T> values = new ArrayList<>();
    private final List<ChoiceButton> buttons = new ArrayList<>();
    private Box track;
    private boolean mirrored;

    /** A choice between words, which lie together on a track. */
    static <T> ChoiceRow<T> words(Context context, OnChoice<T> onChoice) {
        return new ChoiceRow<>(context, true, 3, onChoice);
    }

    /**
     * A choice between color samples.
     *
     * @param gap space between them in dp
     */
    static <T> ChoiceRow<T> swatches(Context context, float gap, OnChoice<T> onChoice) {
        return new ChoiceRow<>(context, false, gap, onChoice);
    }

    private ChoiceRow(Context context, boolean onTrack, float gap, OnChoice<T> onChoice) {
        super(context);
        this.onTrack = onTrack;
        this.gap = gap;
        this.onChoice = onChoice;
    }

    ChoiceRow<T> add(T value, ChoiceButton button) {
        values.add(value);
        buttons.add(button);
        button.setOnClickListener(view -> onChoice.onChoice(value));
        addView(button);
        return this;
    }

    void choose(T value) {
        for (int i = 0; i < buttons.size(); i++) buttons.get(i).setChosen(values.get(i).equals(value));
    }

    /** Size of all buttons in dp; they get higher if a word takes several lines. */
    void setButtonSize(float smallestHeight, float paddingX, float paddingY) {
        for (ChoiceButton button : buttons) button.size(smallestHeight, paddingX, paddingY);
    }

    /** Puts the first value to the right. */
    void setMirrored(boolean mirrored) {
        this.mirrored = mirrored;
        setLayoutDirection(mirrored ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
    }

    /* ------------------------------------------------------------------------------ block */

    @Override
    public void setLook(PanelLook look) {
        track = look.track();
        for (ChoiceButton button : buttons) button.setLook(look);
        invalidate();
    }

    @Override
    public void setTexts(Texts texts) {
        for (ChoiceButton button : buttons) button.setTexts(texts);
    }

    @Override
    public void resetLabels() {
        for (ChoiceButton button : buttons) button.resetLabels();
    }

    @Override
    public void fit(float width) {
        for (int i = 0; i < buttons.size(); i++) buttons.get(i).fit(buttonWidth(i, width));
    }

    @Override
    public float heightAt(float width) {
        float height = 0;
        for (int i = 0; i < buttons.size(); i++) {
            height = Math.max(height, buttons.get(i).heightAt(buttonWidth(i, width)));
        }
        return height + 2 * edge();
    }

    @Override
    public float smallestWidth() {
        return 2 * edge() + (buttons.size() - 1) * px(gap);
    }

    /* ----------------------------------------------------------------------------- layout */

    private float edge() {
        return onTrack ? hairline() + px(TRACK_PADDING) : 0;
    }

    /**
     * Distance of a button from the side where the row begins, without the edge and the gaps. The widths of the buttons
     * can differ by a rounding error.
     */
    private float buttonStart(int index, float width) {
        return columnStart(index, buttons.size(), width - 2 * edge() - (buttons.size() - 1) * px(gap));
    }

    private float buttonWidth(int index, float width) {
        return buttonStart(index + 1, width) - buttonStart(index, width);
    }

    @Override
    boolean isReady() {
        return track != null;
    }

    @Override
    void arrange() {
        for (int i = 0; i < buttons.size(); i++) {
            float start = edge() + buttonStart(i, width()) + i * px(gap);
            float width = buttonWidth(i, width());
            placeFromStart(buttons.get(i), mirrored, start, edge(), width, height() - 2 * edge());
        }
    }

    @Override
    void paint(Canvas canvas) {
        if (onTrack) track.draw(canvas, 0, 0, getWidth(), getHeight());
    }
}
