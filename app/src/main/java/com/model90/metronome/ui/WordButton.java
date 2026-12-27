package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Colors;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A choice named by a word, if there is room with a hint behind it. */
@SuppressLint("ViewConstructor")
final class WordButton extends ChoiceButton {

    private static final double HINT_OPACITY = 0.72;
    private static final float HINT_SIZE = 10.5f;
    private static final float HINT_GAP = 4;

    private final Label label;
    private final TextStyle hintStyle;
    private boolean cutsOff;
    private String name;
    private String hint = "";
    private boolean showsHint;
    private boolean mirrored;

    /** A word that may continue on a second line. */
    static WordButton of(Context context, String name) {
        return new WordButton(context, name, 11, true);
    }

    /**
     * A word that always stays on one line.
     *
     * @param size in dp
     */
    static WordButton onOneLine(Context context, String name, double size) {
        return new WordButton(context, name, size, false);
    }

    private WordButton(Context context, String name, double size, boolean breaksLines) {
        super(context);
        this.name = name;
        label = new Label(density, Label.Kind.CHOICE, 400, size);
        label.setBreaksLines(breaksLines);
        hintStyle = TextStyle.sans(600, px(HINT_SIZE));
    }

    WordButton hint(String hint) {
        this.hint = hint;
        return this;
    }

    /** Makes the word keep its distance from the edges, and cuts it off if it is still too long. */
    WordButton cutOff() {
        cutsOff = true;
        return this;
    }

    void showHint(boolean shown) {
        showsHint = shown;
        describe();
    }

    private void describe() {
        setContentDescription(showsHint ? label.text() + " " + hint : label.text());
    }

    /** @param name key among the texts */
    void setName(String name, Texts texts) {
        this.name = name;
        setTexts(texts);
    }

    @Override
    public void setTexts(Texts texts) {
        label.setText(texts.get(name), texts.rightToLeft);
        mirrored = texts.rightToLeft;
        describe();
        invalidate();
    }

    @Override
    Box surface(PanelLook look, boolean chosen) {
        return look.word(chosen);
    }

    /* ----------------------------------------------------------------------------- layout */

    private float edge() {
        return px(paddingX()) + hairline();
    }

    private float hintWidth() {
        return showsHint ? px(HINT_GAP) + hintStyle.width(hint) : 0;
    }

    /** Width of the word in a button of the given width; it is centred together with the hint. */
    private float wordWidth(float width) {
        return label.width(Math.max(0, width - 2 * edge() - hintWidth()));
    }

    @Override
    public void resetLabels() {
        label.reset();
        hintStyle.spacing(0);
    }

    /** The content is centred, so that only half of what sticks out counts as missing. */
    @Override
    public void fit(float width) {
        resetLabels();
        float inner = width - 2 * hairline();
        float content = wordWidth(width) + hintWidth();
        float distance = cutsOff ? px(paddingX()) : 0;
        label.fit(Math.round(inner / density), Math.round(((inner + content) / 2 + distance) / density));
        hintStyle.spacing(label.spacing());
        invalidate();
    }

    @Override
    public float heightAt(float width) {
        float content = label.height(wordWidth(width));
        return Math.max(px(smallestHeight()), content + 2 * (px(paddingY()) + hairline()));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawBox(canvas);
        float border = hairline();
        if (cutsOff) canvas.clipRect(border, border, getWidth() - border, getHeight() - border);
        int ink = look().wordInk(isChecked());
        float word = wordWidth(exactWidth());
        float left = exactLeft() + (exactWidth() - word - hintWidth()) / 2;
        float middle = exactTop() + exactHeight() / 2;
        float wordLeft = mirrored ? left + hintWidth() : left;
        label.draw(canvas, wordLeft, middle - label.height(word) / 2, word, Anchor.MIDDLE, ink);
        if (!showsHint) return;
        float hintLeft = mirrored ? left : left + word + px(HINT_GAP);
        float lineHeight = 1.15f * px(HINT_SIZE);
        hintStyle.color(Colors.fade(ink, HINT_OPACITY))
            .draw(canvas, hint, hintLeft, hintStyle.baselineIn(middle - lineHeight / 2, lineHeight));
    }
}
