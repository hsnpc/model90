package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.os.Bundle;

import com.model90.metronome.Release;
import com.model90.metronome.graphics.Box;

import java.util.ArrayList;
import java.util.List;

/** What was new in each version, in a frame of limited height. The versions for testers are hidden at first. */
@SuppressLint("ViewConstructor")
final class VersionHistory extends Panel implements Block {

    private static final String TESTS_SHOWN = "testsShown";
    private static final String POSITION = "historyPosition";

    // Sizes in dp
    private static final float GREATEST_HEIGHT = 264;
    /** Height of the window that is taken up by everything else. */
    private static final float SURROUNDINGS = 148;
    private static final float PADDING_X = 10;
    private static final float PADDING_Y = 8;
    private static final float RELEASE_GAP = 10;
    private static final float LINE_GAP = 3;

    private final DialogPanel dialog;
    private final Box frame;
    private final Stack releases;
    private final List<Block> tests = new ArrayList<>();
    private final ScrollArea area;
    private boolean testsShown;
    private float greatestHeight = GREATEST_HEIGHT;

    VersionHistory(DialogPanel dialog) {
        super(dialog.getContext());
        this.dialog = dialog;
        frame = dialog.look.history();
        releases = new Stack(getContext(), 0);
        releases.setSpacing(RELEASE_GAP, PADDING_X, PADDING_Y);
        for (Release release : Release.PUBLIC) releases.add(describe(release));
        for (Release release : Release.TESTS) {
            Block notes = describe(release);
            tests.add(notes);
            releases.add(notes);
            releases.show(notes, false);
        }
        area = new ScrollArea(getContext(), releases).onlyUpAndDown()
            .withBar(DialogPanel.SCROLL_BAR, dialog.look.scrollBar(), dialog.texts.rightToLeft);
        addView(area);
    }

    /** The versions for testers are only described in English, from left to right in every language. */
    private Block describe(Release release) {
        boolean rightToLeft = dialog.texts.rightToLeft && !dialog.texts.get(release.news[0]).equals(release.news[0]);
        Stack notes = new Stack(getContext(), LINE_GAP);
        notes.add(dialog.text(rightToLeft, 700, 11.5, 0)
            .write(release.version, dialog.look.releaseInk(release == Release.latest())));
        for (String news : release.news) {
            notes.add(dialog.text(rightToLeft, 400, 12.5, rightToLeft ? 1.55 : 1.45)
                .write(dialog.texts.get(news), dialog.look.label).bulleted(rightToLeft ? 18 : 16));
        }
        return notes;
    }

    boolean areTestsShown() {
        return testsShown;
    }

    void showTests(boolean shown) {
        testsShown = shown;
        for (Block notes : tests) releases.show(notes, shown);
        if (!shown) scrollToStart();
        requestLayout();
    }

    void scrollToStart() {
        area.scrollToStart();
    }

    /** @return whether the key has a meaning for the history */
    boolean onKey(int keyCode) {
        return area.onKey(keyCode);
    }

    /** @param freeHeight of the window without system bars, in dp */
    void adaptTo(float freeHeight) {
        greatestHeight = Math.min(GREATEST_HEIGHT, freeHeight - SURROUNDINGS);
    }

    void saveState(Bundle state) {
        state.putBoolean(TESTS_SHOWN, testsShown);
        state.putFloat(POSITION, area.position());
    }

    void restoreState(Bundle state) {
        showTests(state.getBoolean(TESTS_SHOWN));
        area.setPosition(state.getFloat(POSITION));
    }

    /* ----------------------------------------------------------------------------- layout */

    /** In the lowest windows there is nothing left but the space around the texts. */
    @Override
    public float heightAt(float width) {
        float least = 2 * (px(PADDING_Y) + hairline());
        float needed = area.contentHeightAt(width - 2 * hairline()) + 2 * hairline();
        return Math.max(least, Math.min(px(greatestHeight), needed));
    }

    @Override
    void arrange() {
        place(area, hairline(), hairline(), width() - 2 * hairline(), height() - 2 * hairline());
    }

    @Override
    void paint(Canvas canvas) {
        frame.draw(canvas, 0, 0, getWidth(), getHeight());
    }
}
