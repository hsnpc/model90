package com.model90.metronome.ui;

/**
 * A text or button on a page on which the eye can rest. It consists of one or more pieces, which can move against each
 * other when the page gets another width. Heights are measured from the top of the view, in pixels.
 */
interface Landmark {

    /** Number of the first piece that reaches below a height, or 0 if none does. */
    int pieceBelow(float height);

    float topOf(int piece);
}
