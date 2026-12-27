package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;
import com.model90.metronome.graphics.Box;

/** Asks whether all settings should really be reset. */
@SuppressLint("ViewConstructor")
final class ResetDialog extends DialogPanel {

    private static final float GREATEST_WIDTH = 356;

    ResetDialog(Context context, Metronome metronome, DialogLook look, Runnable close) {
        super(context, metronome, look, "Close", close);
        setTitle(texts.get("Reset All Settings"), texts.rightToLeft);
        String question = metronome.settings.digitalUnlocked
            ? "Reset all settings (including unlocked modes) to their factory defaults?"
            : "Reset all settings to their factory defaults?";
        Grid answers = new Grid(context, 8, 0).mirrored(texts.rightToLeft);
        answers.add(answer("Cancel", look.button(12), look.buttonInk(), this::close));
        answers.add(answer("Reset", look.dangerButton(), DialogLook.dangerInk(), () -> {
            close();
            metronome.reset();
        }));
        Stack content = new Stack(context, 0);
        content.setSpacing(14, PADDING, PADDING);
        content.add(text(13, 1.55).write(texts.get(question), look.lead));
        content.add(answers);
        setContent(content);
    }

    private DialogButton answer(String name, Box surface, int ink, Runnable onClick) {
        DialogButton button = new DialogButton(getContext(), 36, 6, onClick).wrapping(breaks());
        button.font(700, 12.5f, 0);
        button.setSurface(surface, ink, ink);
        button.setLabel(texts.get(name), texts.rightToLeft);
        return button;
    }

    @Override
    boolean shrinksTitle() {
        return false;
    }

    @Override
    float widthIn(float window) {
        return Math.min(GREATEST_WIDTH, super.widthIn(window));
    }
}
