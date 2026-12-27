package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

/** A small button in the header of a panel. It is square or just as wide as its content. */
@SuppressLint("ViewConstructor")
final class HeaderButton extends PushButton {

    private final boolean square;
    private final int weight;
    // Sizes in dp
    private float height;
    private float padding;

    private HeaderButton(Context context, boolean square, int weight, Runnable onClick) {
        super(context);
        this.square = square;
        this.weight = weight;
        setOnClickListener(view -> onClick.run());
    }

    /** A button with only a symbol. */
    static HeaderButton square(Context context, Runnable onClick) {
        return new HeaderButton(context, true, 400, onClick);
    }

    /** A button with an icon and a label. */
    static HeaderButton wide(Context context, Runnable onClick) {
        return new HeaderButton(context, false, 700, onClick);
    }

    /** Sizes in dp. They show when the button is given another label or another place. */
    void setSize(float height, float textSize, float padding) {
        this.height = height;
        this.padding = padding;
        font(weight, textSize, 0).padding(padding);
    }

    /** Height in pixels. */
    float fullHeight() {
        return px(height);
    }

    /** Width in pixels. */
    float fullWidth() {
        return square ? px(height) : naturalWidth() + 2 * (px(padding) + hairline());
    }
}
