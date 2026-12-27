package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.graphics.Box;

/** A cell that shows the current value in a badge. A tap goes on to the next value or opens something. */
@SuppressLint("ViewConstructor")
final class BadgeCell extends CellButton {

    private static final int WEIGHT = 600;

    private final Badge badge;

    /** A cell that goes on to the next value. */
    static BadgeCell stepping(Context context, String name, Runnable onClick) {
        return new BadgeCell(context, name, Badge.stepping(densityOf(context)), onClick);
    }

    /** A cell that opens a dialog. */
    static BadgeCell opening(Context context, String name, Runnable onClick) {
        return new BadgeCell(context, name, Badge.plain(densityOf(context)), onClick);
    }

    private static float densityOf(Context context) {
        return context.getResources().getDisplayMetrics().density;
    }

    private BadgeCell(Context context, String name, Badge badge, Runnable onClick) {
        super(context, name, WEIGHT, onClick);
        this.badge = badge;
    }

    void showValue(String value, PanelLook look, PanelLook.Tone tone) {
        showValue(value, look.badge(tone), look.badgeInk(tone));
    }

    void showValue(String value, Box box, int ink) {
        badge.setText(value);
        badge.setColors(box, ink);
        setContentDescription(name() + " " + value);
        invalidate();
    }

    @Override
    public void setLook(PanelLook look) {
        super.setLook(look);
        setInk(look.cellInk);
    }

    @Override
    float endWidth() {
        return badge.width();
    }

    @Override
    void drawEnd(Canvas canvas, float left, float middle, boolean mirrored) {
        badge.draw(canvas, left, middle, mirrored);
    }
}
