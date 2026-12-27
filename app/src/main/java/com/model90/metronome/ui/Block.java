package com.model90.metronome.ui;

import android.view.View;

import com.model90.metronome.Texts;

/**
 * A part of a settings panel or dialog, always a view. It takes whatever width it is given and knows how much
 * height it then needs. All sizes are in pixels.
 *
 * <p>Parts without labels that can get smaller leave out {@link #resetLabels} and {@link #fit}. The parts of dialogs
 * are made for one look and language, and their labels keep their size. They have no use for the first four methods at
 * all.
 */
interface Block {

    default void setLook(PanelLook look) {
    }

    default void setTexts(Texts texts) {
    }

    /** Returns all labels to their regular sizes. */
    default void resetLabels() {
    }

    /** Finds sizes for the labels at which they fit into the width. They stay until the next time. */
    default void fit(float width) {
    }

    float heightAt(float width);

    /** Width that the content takes up, which may be more than it is given. */
    default float widthAt(float width) {
        return width;
    }

    /** The width below which the content would stick out; 0 if that does not matter. */
    default float smallestWidth() {
        return 0;
    }

    /** Whether the part takes the whole height of a row, rather than only what it needs itself. */
    default boolean fillsHeight() {
        return true;
    }

    default View view() {
        return (View) this;
    }
}
