package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Colors;
import com.model90.metronome.graphics.Transition;
import com.model90.metronome.touch.Tap;

/** A button drawn on a box. It gives way a little while it is pressed, and a new fill fades in. */
abstract class BoxButton extends Control {

    private static final int PRESS_MS = 100;
    private static final int FADE_MS = 120;

    private Box box;
    private final Transition fade = new Transition(this, FADE_MS);
    private final PressEffect pressEffect = new PressEffect(this, this::showPressed);
    private final Transition press = new Transition(this, PRESS_MS);
    private final Tap tap;
    private float pressedScale = 0.97f;
    private boolean fades = true;
    private int outlineColor = KeyboardFocus.AMBER;
    private boolean checkable;
    private boolean checked;
    /** Whether something is open that belongs to the button; null if there is nothing it could open. */
    private Boolean expanded;

    BoxButton(Context context) {
        super(context);
        tap = new Tap(context);
        setClickable(true);
        setSoundEffectsEnabled(false);
    }

    BoxButton pressedScale(float scale) {
        pressedScale = scale;
        return this;
    }

    /** Lets another surface take the place of the old one without fading. */
    BoxButton changesAtOnce() {
        fades = false;
        return this;
    }

    /** @param color of the outline that marks the button for someone who uses a keyboard */
    final void setOutlineColor(int color) {
        outlineColor = color;
    }

    /** Announces the button as an option that is on or off. */
    final void setChecked(boolean checked) {
        checkable = true;
        this.checked = checked;
    }

    final boolean isChecked() {
        return checked;
    }

    /** Announces the button as one that opens and closes another part of the screen. */
    final void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    /* ----------------------------------------------------------------------------- surface */

    /**
     * Gives the button another look. On a visible button the fill usually fades over; the rest changes at once.
     *
     * @param next null for a button without a surface
     */
    final void setBox(Box next) {
        Box last = box;
        box = next;
        if (fades && last != null && next != null && isShown()) fadeOver(last, next);
        invalidate();
    }

    private void fadeOver(Box last, Box next) {
        int oldFill = last.fillColor();
        int oldBorder = last.borderColor();
        fade.finish();
        int newFill = next.fillColor();
        int newBorder = next.borderColor();
        boolean withFill = !next.hasGradient() && oldFill != newFill;
        boolean withBorder = fadesBorder() && oldBorder != newBorder;
        if (!withFill && !withBorder) return;
        fade.start(progress -> {
            if (withFill) next.fill(Colors.mix(newFill, progress, oldFill));
            if (withBorder) next.border(1, Colors.mix(newBorder, progress, oldBorder));
            invalidate();
        });
    }

    /** Whether the border fades together with the fill. */
    boolean fadesBorder() {
        return false;
    }

    final boolean hasBox() {
        return box != null;
    }

    final void drawBox(Canvas canvas) {
        if (box != null) box.draw(canvas, 0, 0, getWidth(), getHeight());
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.save(); // The outline lies outside of what the button cuts off.
        super.draw(canvas);
        canvas.restore();
        if (isFocused()) drawOutline(canvas, outlineColor);
    }

    /** Marks the button as the one that the keyboard has reached. */
    void drawOutline(Canvas canvas, int color) {
        RectF area = new RectF(0, 0, getWidth(), getHeight());
        KeyboardFocus.draw(canvas, area, box != null ? box.corner() : 0, color, density);
    }

    /** Moves something of the given size so that it covers whole pixels as well as it can. */
    static float onWholePixels(float start, float size) {
        return (Math.round(start) + Math.round(start + size) - size) / 2;
    }

    /* ------------------------------------------------------------------- touch and accessibility */

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return tap.handle(event, super::onTouchEvent);
    }

    @Override
    protected final void dispatchSetPressed(boolean pressed) {
        pressEffect.setPressed(pressed);
    }

    void showPressed(boolean pressed) {
        float from = getScaleX();
        float to = pressed ? pressedScale : 1;
        press.start(progress -> {
            float scale = from + (to - from) * progress;
            setScaleX(scale);
            setScaleY(scale);
        });
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return checkable ? "android.widget.ToggleButton" : "android.widget.Button";
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setCheckable(checkable);
        info.setChecked(checked);
        if (expanded != null) {
            info.addAction(expanded ? AccessibilityAction.ACTION_COLLAPSE : AccessibilityAction.ACTION_EXPAND);
        }
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        boolean opens = action == AccessibilityNodeInfo.ACTION_EXPAND
            || action == AccessibilityNodeInfo.ACTION_COLLAPSE;
        return opens ? performClick() : super.performAccessibilityAction(action, arguments);
    }
}
