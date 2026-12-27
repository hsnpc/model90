package com.model90.metronome.ui;

import android.content.Context;
import android.view.View;

import com.model90.metronome.graphics.Box;

/** A button or a slider. Its content lies at an exact position, although its own edges are rounded to whole pixels. */
abstract class Control extends View {

    final float density;

    // Exact position within the whole pixels that the view covers
    private float exactLeft;
    private float exactTop;
    private float exactWidth;
    private float exactHeight;

    Control(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        setDefaultFocusHighlightEnabled(false);
    }

    final float px(double dp) {
        return (float) dp * density;
    }

    /** Width of a thin line or border in pixels. */
    final float hairline() {
        return Box.borderPixels(density, 1);
    }

    /** Tells where the exact edges are in the coordinates of the view, in pixels. */
    void setExactBounds(float left, float top, float width, float height) {
        if (left == exactLeft && top == exactTop && width == exactWidth && height == exactHeight) return;
        exactLeft = left;
        exactTop = top;
        exactWidth = width;
        exactHeight = height;
        invalidate();
    }

    final float exactLeft() {
        return exactLeft;
    }

    final float exactTop() {
        return exactTop;
    }

    final float exactWidth() {
        return exactWidth;
    }

    final float exactHeight() {
        return exactHeight;
    }
}
