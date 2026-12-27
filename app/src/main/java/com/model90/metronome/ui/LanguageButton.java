package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A language to choose, by its own or by its English name. */
@SuppressLint("ViewConstructor")
final class LanguageButton extends ChoiceButton implements Landmark {

    private static final float TEXT_SIZE = 12.5f;
    private static final float LINE_HEIGHT = 1.22f;

    private final DialogLook look;
    private final String[] language;
    private final TextStyle style;
    private final float lineHeight;
    private String text;
    private Paragraph name;
    private float nameRoom;

    /** @param language code, own name and English name */
    LanguageButton(Context context, DialogLook look, String[] language) {
        super(context);
        this.look = look;
        this.language = language;
        style = TextStyle.sans(400, px(TEXT_SIZE)).anchor(Anchor.MIDDLE);
        lineHeight = Panel.roundDown(LINE_HEIGHT * px(TEXT_SIZE));
        size(36, 6, 5);
        setLook(look);
    }

    void showEnglishName(boolean english) {
        style.language(english ? "en" : language[0]);
        text = english ? language[2] : language[1];
        setContentDescription(text);
        name = null;
        invalidate();
    }

    @Override
    Box surface(PanelLook look, boolean chosen) {
        return look.frame(chosen);
    }

    /* ----------------------------------------------------------------------------- layout */

    private Paragraph nameIn(float width) {
        float room = width - 2 * (px(paddingX()) + hairline());
        if (name == null || room != nameRoom) {
            name = new Paragraph(style, text, room, Breaks.BETWEEN_WORDS_OR_SPLIT).lineHeight(lineHeight);
            nameRoom = room;
        }
        return name;
    }

    @Override
    public float heightAt(float width) {
        float needed = nameIn(width).height() + 2 * (px(paddingY()) + hairline());
        return Math.max(px(smallestHeight()), needed);
    }

    @Override
    public int pieceBelow(float height) {
        return 0;
    }

    @Override
    public float topOf(int piece) {
        return 0;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawBox(canvas);
        style.color(look.choiceInk(isChecked()));
        Paragraph name = nameIn(exactWidth());
        name.draw(canvas, exactLeft() + exactWidth() / 2, exactTop() + (exactHeight() - name.height()) / 2);
    }
}
