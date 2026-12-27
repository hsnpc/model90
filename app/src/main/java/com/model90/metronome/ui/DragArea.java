package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;

/** A part of the display that follows a finger, wherever it goes. If there are several, the last one leads. */
@SuppressLint("ViewConstructor")
abstract class DragArea extends DisplayPart {

    private int leader;

    DragArea(Context context) {
        super(context);
    }

    /** A finger has come down. Positions are in units of the drawing, measured from the middle of the area. */
    abstract void begin(float x, float y);

    abstract void follow(float x, float y);

    @Override
    final boolean onTouch(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int index = event.getActionIndex();
            float x = unitsX(event.getX(index));
            float y = unitsY(event.getY(index));
            if (contains(x, y)) {
                leader = event.getPointerId(index);
                begin(x, y);
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            int index = event.findPointerIndex(leader);
            if (index >= 0) follow(unitsX(event.getX(index)), unitsY(event.getY(index)));
        }
        return true;
    }
}
