package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Bundle;

import com.model90.metronome.Metronome;
import com.model90.metronome.Texts;

import java.util.ArrayList;
import java.util.List;

/** All languages by their own names or, if wanted, in English. The choice takes effect at once. */
@SuppressLint("ViewConstructor")
final class LanguageDialog extends DialogPanel {

    private static final String IN_ENGLISH = "inEnglish";

    // Sizes in dp
    private static final float GAP = 6;
    /** Up to this width of the window there is only room for two columns. */
    private static final float NARROW_WINDOW = 340;

    private final EnglishSwitch english;
    private final List<LanguageButton> buttons = new ArrayList<>();
    private final Grid list;
    /** Whether the chosen language still has to be brought into view, once everything has its place. */
    private boolean justOpened;

    LanguageDialog(Context context, Metronome metronome, DialogLook look, Runnable close) {
        super(context, metronome, look, "Close language list", close);
        setTitle("Language", false);
        english = new EnglishSwitch(context, look, () -> {
            metronome.click(3100, 0.14);
            showInEnglish(!isInEnglish());
        });
        setToolbar(new LanguageToolbar(context, english, look));

        list = new Grid(context, GAP, GAP);
        for (String[] language : Texts.LANGUAGES) {
            LanguageButton button = new LanguageButton(context, look, language);
            button.setOnClickListener(view -> choose(language[0]));
            buttons.add(button);
            list.add(button);
        }
        Stack content = new Stack(context, 0);
        content.setSpacing(0, PADDING, PADDING);
        content.add(list);
        setContent(content);
        body().withBar(SCROLL_BAR, look.scrollBar(), false);
        showInEnglish(false);
        showChoice();
    }

    private boolean isInEnglish() {
        return english.isChecked();
    }

    private void showInEnglish(boolean inEnglish) {
        english.setOn(inEnglish);
        for (LanguageButton button : buttons) button.showEnglishName(inEnglish);
        requestLayout();
    }

    /** Remembers the choice, even if it is the language that the system has suggested. */
    private void choose(String language) {
        metronome.click(3100, 0.16);
        boolean isShown = language.equals(metronome.texts().language);
        metronome.chooseLanguage(isShown ? metronome.texts() : new Texts(getContext(), language));
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LANGUAGE) != 0) showChoice();
    }

    private void showChoice() {
        header().describeButtons(metronome.texts(), "Back", "Close language list");
        LanguageButton chosen = chosen();
        for (LanguageButton button : buttons) button.setChosen(button == chosen);
    }

    private LanguageButton chosen() {
        int index = 0;
        while (!Texts.LANGUAGES[index][0].equals(metronome.texts().language)) index++;
        return buttons.get(index);
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    void onOpen() {
        justOpened = true;
    }

    @Override
    void adaptTo(float windowWidth, float freeHeight) {
        list.columns(windowWidth <= NARROW_WINDOW ? 2 : 3);
    }

    @Override
    void arrange() {
        super.arrange();
        if (justOpened) body().reveal(chosen());
        justOpened = false;
    }

    /* ------------------------------------------------------------------------------ state */

    @Override
    void saveState(Bundle state) {
        super.saveState(state);
        state.putBoolean(IN_ENGLISH, isInEnglish());
    }

    @Override
    void restoreState(Bundle state) {
        super.restoreState(state);
        showInEnglish(state.getBoolean(IN_ENGLISH));
    }
}
