package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;
import com.model90.metronome.audio.BeatPattern.TickSound;

/** Settings of the mechanical models. */
@SuppressLint("ViewConstructor")
final class MechanicalSettingsPanel extends SettingsPanel implements Metronome.Listener {

    /** Changes that show in the panel. */
    private static final int SHOWN = Metronome.BELL | Metronome.SNAP | Metronome.VOLUME | Metronome.LOOK
        | Metronome.SIZE | Metronome.OPTIONS | Metronome.SYNC;

    private boolean classic;
    private TickSound tickSound;

    MechanicalSettingsPanel(Context context, Metronome metronome, Dialogs dialogs, Runnable onClose) {
        super(context, metronome, dialogs, onClose);
        classic = metronome.settings.classic;
        tickSound = metronome.settings.tickSound;
        metronome.addListener(this);
    }

    @Override
    SettingsPage createMainPage() {
        return new MainSettingsPage(getContext(), metronome);
    }

    @Override
    SettingsPage createAdvancedPage() {
        return new AdvancedSettingsPage(getContext(), metronome, dialogs::openAudioSync);
    }

    @Override
    void onOpenPage(boolean toAdvanced) {
        if (toAdvanced) metronome.click(3100, 0.16);
        else metronome.click(2900, 0.15);
    }

    @Override
    void onReset() {
        metronome.click(2850, 0.16);
        dialogs.confirmReset();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LANGUAGE) != 0) updateTexts();
        if (classic != metronome.settings.classic) {
            classic = metronome.settings.classic;
            measureAgain();
        }
        if (tickSound != metronome.settings.tickSound) {
            tickSound = metronome.settings.tickSound;
            fitAgain();
        }
        if ((what & SHOWN) != 0) update();
    }
}
