package com.model90.metronome.graphics;

import android.graphics.Canvas;

/** Paints something on whichever canvas it is given: the screen, a kept picture or one that is going to be blurred. */
public interface Painter {

    void paint(Canvas canvas);
}
