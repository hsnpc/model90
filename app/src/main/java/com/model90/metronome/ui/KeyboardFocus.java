package com.model90.metronome.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

/** The focus of an attached keyboard, and the outline around the control that has it. */
final class KeyboardFocus {

    /** Usual color of the outline. */
    static final int AMBER = 0xFFFBBF24;
    // Sizes in dp
    private static final float WIDTH = 2;
    private static final float DISTANCE = 2;

    /** Whether the user finds the way with keys. Touch mode does not tell: before Android 11 a mouse ends it, too. */
    private static boolean keysInUse;

    private KeyboardFocus() {
    }

    /** Notes which key is used. Only those that lead from one control to the next count. */
    static void onKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_TAB:
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_MOVE_HOME:
            case KeyEvent.KEYCODE_MOVE_END:
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_PAGE_DOWN:
                keysInUse = true;
                break;
            default:
                break;
        }
    }

    /** Notes that a finger or a mouse has taken over. */
    static void onPress() {
        keysInUse = false;
    }

    /** Whoever uses the keyboard goes on from the given control. */
    static void moveTo(View control) {
        if (keysInUse) control.requestFocus();
    }

    /**
     * Draws the outline.
     *
     * @param area   what it surrounds, in pixels
     * @param corner radius of the corners of the area
     */
    static void draw(Canvas canvas, RectF area, float corner, int color, float density) {
        RectF outline = new RectF(area);
        float reach = (DISTANCE + WIDTH / 2) * density;
        outline.inset(-reach, -reach);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(WIDTH * density);
        paint.setColor(color);
        canvas.drawRoundRect(outline, corner + reach, corner + reach, paint);
    }
}
