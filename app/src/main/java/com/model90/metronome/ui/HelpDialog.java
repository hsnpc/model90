package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;

/** Explains how to use the model that is on the screen. */
@SuppressLint("ViewConstructor")
final class HelpDialog extends DialogPanel {

    private static final String[] MECHANICAL = {"play", "tempo", "bell", "lever", "snap", "visibility", "sync"};
    private static final String[] DIGITAL = {"digTempo", "digBeats", "digRhythm", "digModels", "digReturn", "sync"};

    HelpDialog(Context context, Metronome metronome, DialogLook look, Runnable close) {
        super(context, metronome, look, "Close help", close);
        setTitle(texts.get("How to Use"), texts.rightToLeft);
        Stack list = new Stack(context, 0);
        list.setSpacing(10, PADDING, PADDING);
        for (String item : metronome.settings.digitalMode ? DIGITAL : MECHANICAL) {
            list.add(text(13, texts.rightToLeft ? 1.62 : 1.5)
                .write(texts.help(item), look.label, look.strong).bulleted(texts.rightToLeft ? 20 : 18));
        }
        setContent(list);
    }
}
