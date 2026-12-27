package com.model90.metronome.ui;

import android.graphics.Canvas;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.TextStyle;

/** A small framed text that shows the current value of an option, if wanted with arrows for "tap to change". */
final class Badge {

    private static final String ARROWS = "⇄";
    private static final float ARROW_SIZE = 11.5f;
    private static final float ARROW_GAP = 4;
    private static final float PADDING_Y = 2;

    private final float density;
    private final boolean steps;
    private final float paddingX;
    private final float lineHeight;
    private final TextStyle textStyle;
    private final TextStyle arrowStyle;
    private String text = "";
    private Box box;

    /** A value that a tap changes to the next one. */
    static Badge stepping(float density) {
        return new Badge(density, true, 10, 1.1f, 6);
    }

    /** A value that is set elsewhere. */
    static Badge plain(float density) {
        return new Badge(density, false, 11, 1.2f, 7);
    }

    private Badge(float density, boolean steps, float size, float relativeLineHeight, float paddingX) {
        this.density = density;
        this.steps = steps;
        this.paddingX = paddingX;
        lineHeight = size * relativeLineHeight * density;
        textStyle = TextStyle.sans(800, size * density);
        arrowStyle = TextStyle.sans(800, ARROW_SIZE * density);
    }

    void setText(String text) {
        this.text = text;
    }

    void setColors(Box box, int ink) {
        this.box = box;
        textStyle.color(ink);
        arrowStyle.color(ink);
    }

    float width() {
        float arrows = steps ? ARROW_GAP * density + arrowStyle.width(ARROWS) : 0;
        return textStyle.width(text) + arrows + 2 * (paddingX * density + Box.borderPixels(density, 1));
    }

    private float contentHeight() {
        return steps ? Math.max(lineHeight, ARROW_SIZE * density) : lineHeight;
    }

    float height() {
        return contentHeight() + 2 * (PADDING_Y * density + Box.borderPixels(density, 1));
    }

    /** @param mirrored whether the arrows are in front of the text */
    void draw(Canvas canvas, float left, float middle, boolean mirrored) {
        float width = width();
        float top = middle - height() / 2;
        box.draw(canvas, Math.round(left), Math.round(top), Math.round(left + width), Math.round(top + height()));

        float edge = paddingX * density + Box.borderPixels(density, 1);
        float textWidth = textStyle.width(text);
        float textLeft = mirrored ? left + width - edge - textWidth : left + edge;
        textStyle.draw(canvas, text, textLeft, textStyle.baselineIn(middle - lineHeight / 2, lineHeight));
        if (!steps) return;
        float size = ARROW_SIZE * density;
        float arrowLeft = mirrored ? left + edge : textLeft + textWidth + ARROW_GAP * density;
        arrowStyle.draw(canvas, ARROWS, arrowLeft, arrowStyle.baselineIn(middle - size / 2, size));
    }
}
