package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.graphics.Paragraph.Breaks;

/** A button of a dialog. It has a fixed height, and its label keeps its size, even if it sticks out then. */
@SuppressLint("ViewConstructor")
final class DialogButton extends PushButton implements Block {

    private final float height;
    private final float padding;
    private Breaks breaks;
    private boolean startsInside;

    /**
     * @param height  in dp
     * @param padding space beside the content in dp
     */
    DialogButton(Context context, float height, float padding, Runnable onClick) {
        super(context);
        this.height = height;
        this.padding = padding;
        setOnClickListener(view -> onClick.run());
    }

    /** Lets a long label continue on another line. */
    DialogButton wrapping(Breaks breaks) {
        this.breaks = breaks;
        return this;
    }

    /** Lets a label that is too high only stick out at the bottom. */
    DialogButton startsInside() {
        startsInside = true;
        return this;
    }

    /** Width in pixels if the button is just as wide as its content. */
    float fullWidth() {
        return naturalWidth() + 2 * (px(padding) + hairline());
    }

    @Override
    public float heightAt(float width) {
        return px(height);
    }

    @Override
    void fitLabel(float inner) {
        float room = inner - 2 * padding;
        if (breaks != null && labelWidth() > room) wrap(room, 0, breaks);
    }

    @Override
    float labelTop(float height) {
        float centred = super.labelTop(height);
        return startsInside ? Math.max(exactTop() + hairline(), centred) : centred;
    }

    @Override
    boolean cutsOffContent() {
        return false;
    }
}
