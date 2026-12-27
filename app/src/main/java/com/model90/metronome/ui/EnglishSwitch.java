package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.mix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.Transition;

/** The option to show the names of all languages in English. It is in English itself, whatever the language is. */
@SuppressLint("ViewConstructor")
final class EnglishSwitch extends BoxButton {

    // Sizes in dp
    static final float SIZE = 16;
    private static final float TICK = 11;
    private static final float GAP = 8;
    private static final int FADE_MS = 120;
    private static final String LABEL = "Show in English";

    private final DialogLook look;
    private final TextStyle style = TextStyle.sans(500, px(12.5));
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Transition fade = new Transition(this, FADE_MS);
    /** How far the colors have changed from those of "off" to those of "on". */
    private float strength;

    EnglishSwitch(Context context, DialogLook look, Runnable onClick) {
        super(context);
        this.look = look;
        style.color(look.label);
        pressedScale(1);
        setContentDescription(LABEL);
        setChecked(false);
        setOutlineColor(look.checkBoxOutline());
        setOnClickListener(view -> onClick.run());
    }

    void setOn(boolean on) {
        if (on == isChecked()) return;
        setChecked(on);
        if (isShown()) fade.start(progress -> showStrength(on ? progress : 1 - progress));
        else showStrength(on ? 1 : 0);
    }

    private void showStrength(float strength) {
        this.strength = strength;
        invalidate();
    }

    /** Width in pixels. */
    float fullWidth() {
        return px(SIZE + GAP) + style.width(LABEL);
    }

    /** The square with the tick, in whole pixels. */
    private RectF square() {
        return new RectF(0, 0, Math.round(exactLeft() + px(SIZE)), getHeight());
    }

    @Override
    void drawOutline(Canvas canvas, int color) {
        KeyboardFocus.draw(canvas, square(), px(DialogLook.CHECK_BOX_CORNER), color, density);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = px(SIZE);
        float middle = exactTop() + exactHeight() / 2;
        Box on = look.checkBox(true);
        Box box = look.checkBox(false);
        RectF square = square();
        box.fill(mix(on.fillColor(), strength, box.fillColor()))
            .border(1, mix(on.borderColor(), strength, box.borderColor()))
            .draw(canvas, square.left, square.top, square.right, square.bottom);
        float tickLeft = exactLeft() + (size - px(TICK)) / 2;
        Icon.TICK.draw(canvas, tickLeft, middle - px(TICK) / 2, px(TICK), fade(look.tick(), strength), paint);
        style.drawCentred(canvas, LABEL, exactLeft() + size + px(GAP), middle);
    }
}
