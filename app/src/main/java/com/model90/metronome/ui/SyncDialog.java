package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.KeyEvent;

import com.model90.metronome.Metronome;

/**
 * Brings picture and sound together, which wireless headphones separate. While the dialog is open, it shows the beat
 * instead of the metronome.
 */
@SuppressLint("ViewConstructor")
final class SyncDialog extends DialogPanel {

    // Sizes in dp
    private static final float GREATEST_WIDTH = 556;
    private static final float SIDES = 20;
    private static final float ABOVE_AND_BELOW = 16;

    private static final int BEAT = Metronome.TEMPO | Metronome.BELL | Metronome.BEATS;

    private final SyncPanes panes;

    SyncDialog(Context context, Metronome metronome, DialogLook look, Runnable close) {
        super(context, metronome, look, "Close audio sync", close);
        SyncLook colors = new SyncLook(metronome.settings, density);
        setTitle(texts.get("Audio Sync"), texts.rightToLeft);
        header().setSubtitle(texts.get("Adjust until the beat matches the screen"), colors.soft);
        header().keepAsTexture();
        panes = new SyncPanes(context, metronome, colors, texts);
        setWideContent(panes);
    }

    @Override
    void onOpen() {
        metronome.sync.begin();
    }

    @Override
    void onClose() {
        metronome.sync.end();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & (BEAT | Metronome.PLAYBACK)) != 0) panes.showBeat();
        if ((what & Metronome.SYNC) != 0) panes.showOffset();
        if ((what & (Metronome.BELL | Metronome.BEATS | Metronome.SYNC)) != 0) requestLayout();
    }

    /** The space bar starts and stops the test. */
    @Override
    boolean onKey(int keyCode, boolean first) {
        if (keyCode != KeyEvent.KEYCODE_SPACE) return super.onKey(keyCode, first);
        if (first) metronome.sync.toggleTest();
        return true;
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean shrinksTitle() {
        return false;
    }

    /** The beat moves during a test, so that only parts of the dialog are kept as pictures. */
    @Override
    boolean isStill() {
        return false;
    }

    @Override
    float widthIn(float window) {
        return Math.min(GREATEST_WIDTH, window - SIDES);
    }

    @Override
    float greatestHeightIn(float window, float covered) {
        return window - ABOVE_AND_BELOW;
    }
}
