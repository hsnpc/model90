package com.model90.metronome.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings.Background;

/** The screen of one of the two models. It fills the whole window. */
abstract class ModelScreen extends ViewGroup {

    final Metronome metronome;
    final Dialogs dialogs;
    final float density;
    private final Runnable onChanged;
    /** Behind everything else. */
    private final View studio;
    /** The one that the studio shows, null at first. */
    private Background background;

    // Parts of the window covered by system bars or the camera, in pixels
    int safeLeft;
    int safeTop;
    int safeRight;
    int safeBottom;

    /** @param onChanged called when the background or the use of the back key may have changed */
    ModelScreen(Context context, Metronome metronome, Dialogs dialogs, Runnable onChanged) {
        super(context);
        this.metronome = metronome;
        this.dialogs = dialogs;
        this.onChanged = onChanged;
        density = getResources().getDisplayMetrics().density;
        setClipChildren(false);
        studio = new View(context);
        // Its soft light takes the graphics hardware much longer to compute than to copy.
        studio.setLayerType(LAYER_TYPE_HARDWARE, null);
        addView(studio);
    }

    /** Painting the studio takes a while, so nothing happens if it stays as it is. */
    final void setStudio(Background background) {
        if (background == this.background) return;
        this.background = background;
        studio.setBackground(StudioBackground.of(background));
    }

    /** Draws the studio on another canvas, for surfaces that it shines through. */
    final void drawStudio(Canvas canvas) {
        studio.draw(canvas);
    }

    @Override
    protected void onSizeChanged(int width, int height, int formerWidth, int formerHeight) {
        super.onSizeChanged(width, height, formerWidth, formerHeight);
        studio.layout(0, 0, width, height);
    }

    final void setSafeArea(int left, int top, int right, int bottom) {
        safeLeft = left;
        safeTop = top;
        safeRight = right;
        safeBottom = bottom;
        requestLayout();
    }

    final void notifyChanged() {
        onChanged.run();
    }

    final float px(double dp) {
        return (float) dp * density;
    }

    /** Whether the background is light, so that the system bars need dark symbols. */
    abstract boolean isLight();

    /** Whether the back key would change something on this screen instead of leaving the app. */
    abstract boolean canGoBack();

    abstract void goBack();

    /** A button pressed with a key closes the same as a tap on it. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        View focus = findFocus();
        boolean used = super.dispatchKeyEvent(event);
        boolean presses = PushButton.isEnter(event.getKeyCode()) || event.getKeyCode() == KeyEvent.KEYCODE_SPACE;
        if (used && presses && event.getAction() == KeyEvent.ACTION_UP && focus != null) onKeyPress(focus);
        return used;
    }

    /** A button has been pressed with a key and has done what it does. */
    abstract void onKeyPress(View button);

    static boolean isPartOf(ViewGroup group, View view) {
        for (ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            if (parent == group) return true;
        }
        return false;
    }

    /** Notes what is open or hidden, for a screen that will take the place of this one. */
    abstract void saveState(Bundle state);

    abstract void restoreState(Bundle state);

    /**
     * A key of an attached keyboard.
     *
     * @param first false while the key is held and repeats
     * @return whether the key has a meaning here
     */
    abstract boolean onKey(int keyCode, boolean first);
}
