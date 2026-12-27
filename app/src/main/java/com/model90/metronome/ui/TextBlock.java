package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.StyledText;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A text that takes as many lines as it needs. As an item of a list it has a bullet or a number in front of it. */
@SuppressLint("ViewConstructor")
final class TextBlock extends Panel implements Block, Landmark {

    /** Space between a bullet and the text besides what depends on the font, in pixels. */
    private static final int BULLET_GAP = 6;

    private final boolean rightToLeft;
    private final Breaks breaks;
    private final TextStyle regular;
    private final TextStyle strong;
    private final StyledText text;
    private final float lineHeight;
    /** Whether the lines begin or, in a text from left to right, end at the right edge. */
    private boolean atRight;

    // As an item of a list
    private float indent;
    private boolean bullet;
    private Paragraph number;

    private Paragraph paragraph;
    private float paragraphRoom;

    /**
     * @param size       in dp
     * @param lineHeight distance of the lines relative to the size, or 0 for the usual one of the font
     */
    TextBlock(Context context, boolean rightToLeft, Breaks breaks, int weight, double size, double lineHeight) {
        super(context);
        this.rightToLeft = rightToLeft;
        this.breaks = breaks;
        this.lineHeight = roundDown((float) lineHeight * px(size));
        regular = TextStyle.sans(weight, px(size)).naturalDigits();
        strong = TextStyle.sans(700, px(size)).naturalDigits();
        text = new StyledText(rightToLeft);
        lineUpAtRight(rightToLeft);
    }

    /** Lines up the lines at the right edge or at the left one, whatever the direction of the language is. */
    TextBlock lineUpAtRight(boolean atRight) {
        this.atRight = atRight;
        regular.anchor(atRight ? Anchor.END : Anchor.START);
        return this;
    }

    TextBlock write(String words, int ink) {
        text.add(regular.color(ink), words);
        setContentDescription(words);
        return this;
    }

    /** Writes a text in which some parts are emphasized, see {@link StyledText#addMarkup}. */
    TextBlock write(String markup, int ink, int strongInk) {
        text.addMarkup(regular.color(ink), strong.color(strongInk), markup);
        setContentDescription(text.toString());
        return this;
    }

    /** @param indent space in front of the text in dp */
    TextBlock bulleted(float indent) {
        this.indent = px(indent);
        bullet = true;
        return this;
    }

    /** @param indent space in front of the text in dp */
    TextBlock numbered(int number, float indent) {
        this.indent = px(indent);
        this.number = new Paragraph(new StyledText(rightToLeft).add(regular, number + ". ")).lineHeight(lineHeight);
        return this;
    }

    /* ----------------------------------------------------------------------------- layout */

    private Paragraph paragraph(float width) {
        float room = width - indent;
        if (paragraph == null || paragraphRoom != room) {
            paragraph = new Paragraph(text, room, breaks).lineHeight(lineHeight);
            paragraphRoom = room;
        }
        return paragraph;
    }

    @Override
    public float heightAt(float width) {
        return paragraph(width).height();
    }

    /** Width of the text on a single line. */
    float naturalWidth() {
        return new Paragraph(text).width();
    }

    /** Width of the widest piece that stays on one line. */
    float widestWord() {
        return Paragraph.widestWord(text, breaks);
    }

    /** Distance from the top to the baseline of the first line. */
    float firstBaseline(float width) {
        return paragraph(width).firstBaseline();
    }

    @Override
    public int pieceBelow(float height) {
        return paragraph(width()).partBelow(height);
    }

    @Override
    public float topOf(int piece) {
        return paragraph(width()).topOfPart(piece);
    }

    @Override
    void arrange() {
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        moveToExactCorner(canvas);
        float start = atRight ? width() - indent : indent;
        paragraph(width()).draw(canvas, start, 0);
        if (number != null) number.draw(canvas, rightToLeft ? start + number.width() : start - number.width(), 0);
        if (bullet) drawBullet(canvas, start);
    }

    /** Size and position of the bullet depend on the font. They are whole pixels, as in browsers. */
    private void drawBullet(Canvas canvas, float start) {
        int ascent = (int) regular.ascent("");
        int twoThirds = ascent * 2 / 3;
        int size = (twoThirds + 1) / 2;
        float top = paragraph(width()).firstBaseline() - ascent + 3 * (ascent - twoThirds) / 2;
        float distance = twoThirds + BULLET_GAP;
        float left = Math.round(rightToLeft ? start + distance - size : start - distance);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(regular.color());
        canvas.drawCircle(left + size / 2f, Math.round(top) + size / 2f, size / 2f, paint);
    }
}
