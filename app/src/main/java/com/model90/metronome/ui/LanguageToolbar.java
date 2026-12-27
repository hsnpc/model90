package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

/** The strip above the list of languages, with the option to show their names in English. */
@SuppressLint("ViewConstructor")
final class LanguageToolbar extends Panel implements Block {

    /** Space above and below the option in dp. */
    private static final float PADDING = 8;

    private final EnglishSwitch english;
    private final Paint line = new Paint();

    LanguageToolbar(Context context, EnglishSwitch english, DialogLook look) {
        super(context);
        this.english = english;
        line.setColor(look.toolbarDivider());
        addView(english);
    }

    @Override
    public float heightAt(float width) {
        return px(EnglishSwitch.SIZE + 2 * PADDING) + hairline();
    }

    @Override
    void arrange() {
        place(english, px(DialogPanel.PADDING), px(PADDING), english.fullWidth(), px(EnglishSwitch.SIZE));
    }

    @Override
    void paint(Canvas canvas) {
        canvas.drawRect(snapped(0, height() - hairline(), width(), hairline()), line);
    }
}
