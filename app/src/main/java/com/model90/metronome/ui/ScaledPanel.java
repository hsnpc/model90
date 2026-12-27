package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;

import com.model90.metronome.graphics.KeptPicture;
import com.model90.metronome.graphics.Textures;

/**
 * Shows a panel larger or smaller than it is laid out. It can keep the picture as a texture of the final size,
 * while a texture of the panel itself would look blurred.
 */
@SuppressLint("ViewConstructor")
final class ScaledPanel extends ViewGroup {

    private final Panel content;
    /** Only used if the graphics hardware cannot draw the panel well. */
    private KeptPicture picture;

    ScaledPanel(Panel content) {
        super(content.getContext());
        this.content = content;
        setClipChildren(false);
        content.setPivotX(0);
        content.setPivotY(0);
        addView(content);
    }

    ScaledPanel keepAsTexture() {
        if (Textures.areSharp()) Textures.keepPictureOf(this);
        else picture = new KeptPicture(this, super::dispatchDraw);
        return this;
    }

    /** Makes the canvas of the screen use the coordinates of the panel. */
    void applyTo(Canvas canvas) {
        canvas.translate(getLeft(), getTop());
        canvas.scale(content.getScaleX(), content.getScaleY());
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (picture != null && canvas.isHardwareAccelerated()) picture.draw(canvas);
        else super.dispatchDraw(canvas);
    }

    @Override
    public void onDescendantInvalidated(View child, View target) {
        super.onDescendantInvalidated(child, target);
        if (picture == null) return;
        picture.outdate(target, content.px(Panel.SHADOW_REACH));
        invalidate();
    }

    /** Places the panel, whose size is that before scaling, with its corner on a whole pixel. */
    void place(int left, int top, float width, float height, float scale) {
        layout(left, top, left + (int) Math.ceil(width * scale), top + (int) Math.ceil(height * scale));
        content.setScaleX(scale);
        content.setScaleY(scale);
        content.placeInWindow(0, 0, width, height);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        // The panel is placed together with this view.
    }

    /** By how much a view, which may be part of a scaled panel, appears enlarged on the screen. */
    static float scaleOf(View view) {
        for (ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof ScaledPanel) return ((ScaledPanel) parent).content.getScaleX();
        }
        return 1;
    }

    /** How far a finger may move on a view during a tap, in the pixels of the view. */
    static float touchSlopOf(View view) {
        return ViewConfiguration.get(view.getContext()).getScaledTouchSlop() / scaleOf(view);
    }
}
