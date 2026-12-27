package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.hex;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;
import android.view.accessibility.AccessibilityNodeInfo.RangeInfo;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.touch.Tap;
import com.model90.metronome.touch.TouchAid.Touchable;

/** A horizontal slider for whole numbers. The track lies in the middle of whatever height the view has. */
@SuppressLint("ViewConstructor")
class Slider extends Control implements Touchable {

    interface OnSlide {
        void onSlide(int value);
    }

    static final float THUMB_RADIUS = 8;
    private static final float TRACK_INSET = 7;
    private static final float TRACK_HEIGHT = 6;
    /** Steps of travel it takes to leave the detent. */
    private static final int DETENT_STEPS = 5;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int min;
    private final int max;
    /** Half the size of the thumb, and the space it leaves at either end of the view, in pixels. */
    private final float thumbRadius;
    private final float margin;
    private final OnSlide onSlide;
    private final Box thumb;
    private int value;
    private String valueText = "";
    private int passedColor;
    private int trackColor;
    private Integer detent;

    // The current touch
    private int finger;
    private float downX;
    private float downY;
    /** Whether the finger has moved by more than it trembles, and whether the thumb goes with it. */
    private boolean moved;
    private boolean sliding;
    /** Where the thumb caught up with the finger last while following it step by step. */
    private float anchor;

    Slider(Context context, int min, int max, OnSlide onSlide) {
        this(context, min, max, THUMB_RADIUS, 0, onSlide);
    }

    /** Thumb radius and margin are given in dp. */
    Slider(Context context, int min, int max, float thumbRadius, float margin, OnSlide onSlide) {
        super(context);
        this.min = min;
        this.max = max;
        this.thumbRadius = thumbRadius * density;
        this.margin = margin * density;
        this.onSlide = onSlide;
        thumb = new Box(density, THUMB_RADIUS).gradient(145, hex("f9fafb"), hex("9ca3af"))
            .border(1, black(0.5)).shadow(0, 2, 6, black(0.5));
        value = min;
        setFocusable(true);
    }

    /** Makes the thumb catch at a value when it is nudged; a finger that slides on passes it freely. */
    final void detentAt(int value) {
        detent = value;
    }

    final void setColors(int passed, int track) {
        passedColor = passed;
        trackColor = track;
        invalidate();
    }

    final int passedColor() {
        return passedColor;
    }

    final int trackColor() {
        return trackColor;
    }

    final void setValue(int value) {
        if (value == this.value) return;
        this.value = value;
        invalidate();
    }

    final int value() {
        return value;
    }

    /** Position of the current value between the two ends of the track, 0 to 1. */
    final float ratio() {
        return (value - min) / (float) (max - min);
    }

    /* --------------------------------------------------------------------------- painting */

    void drawTrack(Canvas canvas) {
        float left = Math.round(TRACK_INSET * density);
        float right = getWidth() - left;
        float top = Math.round((getHeight() - TRACK_HEIGHT * density) / 2);
        float bottom = top + Math.round(TRACK_HEIGHT * density);
        float split = left + (right - left) * ratio();
        paint.setColor(passedColor);
        canvas.drawRect(left, top, split, bottom, paint);
        paint.setColor(trackColor);
        canvas.drawRect(split, top, right, bottom, paint);
    }

    Box thumb() {
        return thumb;
    }

    @Override
    protected final void onDraw(Canvas canvas) {
        drawTrack(canvas);
        float x = Math.round(exactLeft() + margin + ratio() * (exactWidth() - 2 * (margin + thumbRadius)));
        float y = Math.round(exactTop() + exactHeight() / 2 - thumbRadius);
        thumb().draw(canvas, x, y, x + 2 * thumbRadius, y + 2 * thumbRadius);
    }

    /* ------------------------------------------------------------------------------ touch */

    @Override
    public final boolean takesTouches() {
        return true;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                boolean mouse = Tap.isMouse(event);
                if (mouse || !letsPageScroll()) getParent().requestDisallowInterceptTouchEvent(true);
                finger = event.getPointerId(0);
                begin(x, event.getY(), mouse);
                return true;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                if (event.getPointerId(0) != finger) return true; // One that came later does not take over.
                if (!moved) noticeDirection(x - downX, event.getY() - downY);
                if (sliding) jumpTo(x);
                else if (detent != null) follow(x);
                return true;
            case MotionEvent.ACTION_CANCEL:
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    /** Whether a finger that sets off up or down on the slider scrolls the page around it. */
    boolean letsPageScroll() {
        return false;
    }

    /** A mouse is precise: it moves the thumb from the first pixel on, and may take hold of it beside its middle. */
    private void begin(float x, float y, boolean mouse) {
        boolean onThumb = Math.abs(x - firstPosition() - (value - min) * stepWidth()) <= thumbRadius;
        if (!mouse || detent == null || !onThumb) jumpTo(x);
        downX = x;
        downY = y;
        anchor = x;
        moved = mouse;
        sliding = mouse && detent == null;
    }

    /** The first real motion decides: the thumb goes with a finger that sets off sideways, not up or down. */
    private void noticeDirection(float dx, float dy) {
        moved = Math.hypot(dx, dy) > ScaledPanel.touchSlopOf(this);
        sliding = moved && Math.abs(dx) >= Math.abs(dy);
    }

    /** Middle of the thumb at the lowest value, as far as touches are concerned. */
    private float firstPosition() {
        return exactLeft() + thumbRadius;
    }

    private float stepWidth() {
        return Math.max(1e-3f, (exactWidth() - 2 * (thumbRadius + margin)) / (max - min));
    }

    private void jumpTo(float x) {
        slideTo(Math.round(min + (x - firstPosition()) / stepWidth()));
    }

    /**
     * Moves the thumb by as much as the finger moves, with a rest at the detent. This is for the small motions
     * before the finger really slides, and measured on the screen, however large the slider is shown.
     */
    private void follow(float x) {
        if (x == anchor) return;
        float end = THUMB_RADIUS * density / ScaledPanel.scaleOf(this);
        float stepWidth = Math.max(1e-3f, (getWidth() - 2 * end) / (max - min));
        int direction = x > anchor ? 1 : -1;
        int to = value;
        while (to + direction >= min && to + direction <= max) {
            float step = stepWidth * (to == detent ? DETENT_STEPS : 1);
            if ((x - anchor) * direction < step - 1e-3f) break;
            anchor += direction * step;
            to += direction;
        }
        if (direction < 0 && x <= end) to = min;
        if (direction > 0 && x >= getWidth() - end) to = max;
        if ((direction < 0 && to == min) || (direction > 0 && to == max)) anchor = x;
        slideTo(to);
    }

    private void slideTo(int to) {
        int clamped = Math.max(min, Math.min(max, to));
        if (clamped == value) return;
        setValue(clamped);
        onSlide.onSlide(clamped);
    }

    /* --------------------------------------------------------------------------- keyboard */

    /** One step up or down with the arrow keys. */
    void step(int direction) {
        slideTo(value + direction);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        float tenth = (max - min) / 10f;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                step(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
                step(-1);
                return true;
            case KeyEvent.KEYCODE_PAGE_UP:
                slideTo(Math.round(value + tenth));
                return true;
            case KeyEvent.KEYCODE_PAGE_DOWN:
                slideTo(Math.round(value - tenth));
                return true;
            case KeyEvent.KEYCODE_MOVE_HOME:
                slideTo(min);
                return true;
            case KeyEvent.KEYCODE_MOVE_END:
                slideTo(max);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    /* ---------------------------------------------------------------------- accessibility */

    /** Tells screen readers what the value means. */
    final void setValueText(String text) {
        if (text.equals(valueText)) return;
        valueText = text;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Api30.setStateDescription(this, text);
        else sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.SeekBar";
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setRangeInfo(RangeInfo.obtain(RangeInfo.RANGE_TYPE_INT, min, max, value));
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            info.setContentDescription(getContentDescription() + ", " + valueText);
        }
        if (value < max) info.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (value > min) info.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        int step = Math.max(1, (max - min) / 20);
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) slideTo(value + step);
        else if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) slideTo(value - step);
        else return super.performAccessibilityAction(action, arguments);
        return true;
    }

    @TargetApi(Build.VERSION_CODES.R)
    private static final class Api30 {
        static void setStateDescription(View view, String text) {
            view.setStateDescription(text);
        }
    }
}
