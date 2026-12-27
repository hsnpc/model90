package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A wide button with a label at one end and the state of the option at the other. */
@SuppressLint("ViewConstructor")
abstract class CellButton extends BoxButton implements Block {

    private String name;
    private final Label label;
    private int ink;
    private boolean mirrored;

    // Sizes in dp
    private float height = 34;
    private float paddingX = 9;
    /** Space above and below a label of several lines. */
    private float paddingY = 4;
    private float gap = 6;

    /** @param name key of the label among the texts */
    CellButton(Context context, String name, int weight, Runnable onClick) {
        super(context);
        this.name = name;
        label = new Label(density, Label.Kind.CELL, weight, 11);
        setOnClickListener(view -> onClick.run());
    }

    /* ------------------------------------------------------------------------- appearance */

    /** @param gap space in front of the state, in dp */
    final void setGap(float gap) {
        this.gap = gap;
    }

    /** Sizes in dp; a label of several lines makes the cell higher and gets the vertical padding. */
    final void setSize(float height, float paddingX, float paddingY, double textSize) {
        this.height = height;
        this.paddingX = paddingX;
        this.paddingY = paddingY;
        label.setSize(textSize);
    }

    final void setInk(int ink) {
        this.ink = ink;
        invalidate();
    }

    final void setWeight(int weight) {
        label.setWeight(weight);
        invalidate();
    }

    /** @param name key of another label among the texts */
    final void setName(String name, Texts texts) {
        this.name = name;
        setTexts(texts);
    }

    @Override
    public void setLook(PanelLook look) {
        setBox(look.cell());
    }

    @Override
    public void setTexts(Texts texts) {
        label.setText(texts.get(name), texts.rightToLeft);
        mirrored = texts.rightToLeft;
        setContentDescription(name());
        invalidate();
    }

    /** The label in the language of the user. */
    final String name() {
        return label.text();
    }

    /** Width of the state at the end of the cell, in pixels. */
    abstract float endWidth();

    abstract void drawEnd(Canvas canvas, float left, float middle, boolean mirrored);

    /* ----------------------------------------------------------------------------- layout */

    private float edge() {
        return px(paddingX) + hairline();
    }

    private float labelRoom(float width) {
        return Math.max(0, width - 2 * edge() - px(gap) - endWidth());
    }

    @Override
    public void resetLabels() {
        label.reset();
    }

    @Override
    public void fit(float width) {
        label.fit(labelRoom(width));
        invalidate();
    }

    @Override
    public float heightAt(float width) {
        if (!label.isWrapped()) return px(height);
        float space = 2 * (px(paddingY) + hairline());
        return Math.max(px(height), label.height(labelRoom(width)) + space);
    }

    @Override
    public float smallestWidth() {
        return 2 * edge() + label.smallestWidth() + px(gap) + endWidth();
    }

    @Override
    public boolean fillsHeight() {
        return label.isWrapped();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawBox(canvas);
        float room = labelRoom(exactWidth());
        float middle = exactTop() + exactHeight() / 2;
        float labelLeft = mirrored ? exactLeft() + exactWidth() - edge() - room : exactLeft() + edge();
        Anchor anchor = mirrored ? Anchor.END : Anchor.START;
        label.drawWithin(canvas, labelLeft, middle - label.height(room) / 2, room, anchor, ink);
        // A state that is too wide sticks out at the far end.
        float endLeft = mirrored ? labelLeft - px(gap) - endWidth() : labelLeft + room + px(gap);
        drawEnd(canvas, endLeft, middle, mirrored);
    }
}
