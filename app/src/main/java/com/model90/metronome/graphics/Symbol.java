package com.model90.metronome.graphics;

import android.graphics.Canvas;
import android.graphics.Paint;

/** A small drawing in a single color that fills a square, e.g. on a button. */
public interface Symbol {

    void draw(Canvas canvas, float left, float top, float size, int color, Paint paint);
}
