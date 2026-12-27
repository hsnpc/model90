package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.Textures;

/** Starts and stops the beat in the audio sync dialog. */
@SuppressLint("ViewConstructor")
final class SyncTestButton extends BoxButton {

    static final float HEIGHT = 34;
    private static final float GAP = 5;

    private final SyncLook look;
    private final Texts texts;
    private final TextStyle style = TextStyle.sans(800, px(12.5));
    private String symbol = "";
    private String label = "";
    private Box surface;

    SyncTestButton(Context context, SyncLook look, Texts texts, Runnable onClick) {
        super(context);
        this.look = look;
        this.texts = texts;
        pressedScale(1);
        setOnClickListener(view -> onClick.run());
        Textures.keepPictureOf(this);
    }

    void setRunning(boolean running) {
        symbol = running ? "■" : TextStyle.withPlainTriangles("▶");
        label = texts.get(running ? "Stop" : "Test");
        style.color(look.testButtonInk(running));
        setContentDescription(label);
        surface = look.testButton(running);
        setBox(surface);
    }

    /** The shadow reaches beyond the button and is therefore drawn by what lies below it. */
    void drawShadow(Canvas canvas) {
        surface.drawShadow(canvas, getLeft(), getTop(), getRight(), getBottom());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawBox(canvas);
        float symbolWidth = style.width(symbol);
        float left = exactLeft() + (exactWidth() - symbolWidth - px(GAP) - style.width(label)) / 2;
        float middle = exactTop() + exactHeight() / 2;
        style.drawCentred(canvas, symbol, left, middle);
        style.drawCentred(canvas, label, left + symbolWidth + px(GAP), middle);
    }
}
