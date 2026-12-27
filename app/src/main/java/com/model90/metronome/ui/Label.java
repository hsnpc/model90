package com.model90.metronome.ui;

import android.graphics.Canvas;
import android.icu.text.BreakIterator;

import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.StyledText;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

import java.util.Locale;

/**
 * The name of a setting or of a value, in a space of limited width. A text that is too long for it, as in some
 * languages, first gets smaller and is then broken into lines. The rules work in whole dp, so that the result does
 * not depend on the density of the screen.
 */
final class Label {

    /** How a kind of label is set, and what happens to it when space is short. */
    enum Kind {
        /** On a wide button, in front of a check mark or a value. */
        CELL(0, 9.1, 0, 0.975, 9.4, 1.14),
        /** Above a slider. */
        SLIDER(0, 9.2, 0, 0.975, 9.5, 1.15),
        /** Beside a control. */
        ROW(0, 9.1, 0, 0.975, 9.3, 1.14),
        /** On a button that stands for one of several values. */
        CHOICE(1.15, 9.2, 2, 0.98, 0, 0),
        /** On top of a panel. */
        TITLE(0, 10.8, 0, 0.98, 0, 0);

        /** Distance of lines relative to the size, or 0 for the usual one of the font. */
        final double lineHeight;
        /** Size in dp down to which a label shrinks. */
        final double smallest;
        /** Room in dp that is kept free beside a shrunk label. */
        final int margin;
        /** Accounts for tightened letters needing less room. */
        final double slack;
        /** Size of a label that is broken into lines because it would have to shrink further; 0 for never. */
        final double wrappedSize;
        final double wrappedLineHeight;

        Kind(double lineHeight, double smallest, int margin, double slack,
             double wrappedSize, double wrappedLineHeight) {
            this.lineHeight = lineHeight;
            this.smallest = smallest;
            this.margin = margin;
            this.slack = slack;
            this.wrappedSize = wrappedSize;
            this.wrappedLineHeight = wrappedLineHeight;
        }
    }

    /** Letter spacing relative to the size once a label has shrunk, and once it is broken into lines. */
    static final double TIGHT = -0.02;
    static final double WRAPPED_TIGHT = -0.015;
    /** Scripts with joined letters and marks need more room between lines. */
    static final double RIGHT_TO_LEFT_LINE_HEIGHT = 1.24;
    private static final String ELLIPSIS = "…";
    /** Tolerance for sums of letter widths, in pixels. */
    private static final float ROUNDING = 1 / 64f;

    private final float density;
    private final Kind kind;
    private String text = "";
    private boolean rightToLeft;
    private int weight;
    private double size;
    private boolean breaksLines;
    private Breaks breaksWhenWrapped = Breaks.BETWEEN_WORDS_OR_SPLIT;

    // Result of fitting
    private double usedSize;
    private double tightness;
    private boolean wrapped;

    /** Style, text in this style, lines and least room that belong to the values above; null until needed. */
    private TextStyle style;
    private StyledText content;
    private Paragraph paragraph;
    private float paragraphRoom;
    private Float smallestWidth;

    /** @param size in dp */
    Label(float density, Kind kind, int weight, double size) {
        this.density = density;
        this.kind = kind;
        this.weight = weight;
        this.size = size;
        reset();
    }

    void setText(String text, boolean rightToLeft) {
        this.text = text;
        this.rightToLeft = rightToLeft;
        style = null;
    }

    /** Changes the regular size, which counts from the next fitting. */
    void setSize(double size) {
        this.size = size;
    }

    /** Lets a long text continue on another line before it gets smaller. */
    void setBreaksLines(boolean breaksLines) {
        if (breaksLines == this.breaksLines) return;
        this.breaksLines = breaksLines;
        style = null;
    }

    /** Lets a word stick out that is too wide for a label broken into lines, instead of splitting it. */
    void keepWords() {
        breaksWhenWrapped = Breaks.BETWEEN_WORDS;
    }

    void setWeight(int weight) {
        if (weight == this.weight) return;
        this.weight = weight;
        style = null;
    }

    String text() {
        return text;
    }

    /** Whether the text had to be broken into lines because even its smallest size was too large. */
    boolean isWrapped() {
        return wrapped;
    }

    /* ----------------------------------------------------------------------------- fitting */

    /** Returns to the regular size. */
    void reset() {
        use(size, 0, false);
    }

    private void use(double size, double tightness, boolean wrapped) {
        if (size == usedSize && tightness == this.tightness && wrapped == this.wrapped) return;
        usedSize = size;
        this.tightness = tightness;
        this.wrapped = wrapped;
        style = null;
    }

    /** Finds the size for a room given in pixels. */
    void fit(float room) {
        reset();
        fit(Math.round(room / density), Math.round(Math.max(room, width(room)) / density));
    }

    /** Finds the size for a label that needs {@code needed} dp in its regular size, but has {@code available} dp. */
    void fit(int available, int needed) {
        if (available <= 0 || needed <= available + 1) return;
        double fitting = size * (available - kind.margin) / (needed * kind.slack);
        if (fitting < kind.smallest && kind.wrappedSize > 0) use(kind.wrappedSize, WRAPPED_TIGHT, true);
        else use(Math.max(kind.smallest, Math.floor(fitting * 10) / 10), TIGHT, false);
    }

    /* ------------------------------------------------------------------------ measurements */

    private TextStyle style() {
        if (style == null) {
            float pixels = (float) (usedSize * density);
            style = TextStyle.sans(weight, pixels).spacing(rightToLeft ? 0 : tightness * pixels);
            // As a text of several parts, Arabic letters keep the shapes that join them even where a word is split.
            content = rightToLeft ? new StyledText(true).add(style, text) : new StyledText(style, text);
            paragraph = null;
            smallestWidth = null;
        }
        return style;
    }

    private StyledText content() {
        style();
        return content;
    }

    private Paragraph paragraph(float room) {
        TextStyle style = style();
        if (paragraph == null || paragraphRoom != room) {
            if (wrapped || breaksLines) paragraph = new Paragraph(content, Math.max(room, leastRoom()), breaks());
            else paragraph = new Paragraph(style, kind == Kind.TITLE ? shortened(room) : text);
            paragraph.lineHeight(lineHeight());
            paragraphRoom = room;
        }
        return paragraph;
    }

    /** The text, cut off with an ellipsis if it is wider than the room. */
    private String shortened(float room) {
        if (naturalWidth() <= room + ROUNDING) return text;
        BreakIterator letters = BreakIterator.getCharacterInstance(Locale.ROOT);
        letters.setText(text);
        String shortened = ELLIPSIS;
        for (int end = letters.last(); end > 0; end = letters.previous()) {
            shortened = text.substring(0, end) + ELLIPSIS;
            if (style().width(shortened) <= room) break;
        }
        return shortened;
    }

    /** Additional space between letters in pixels. */
    float spacing() {
        return style().spacing();
    }

    /** Width of the whole text on one line. */
    float naturalWidth() {
        return content().width();
    }

    private Breaks breaks() {
        return wrapped ? breaksWhenWrapped : Breaks.ANYWHERE;
    }

    /** Words that must not be split widen the lines if necessary. */
    private float leastRoom() {
        return breaks() == Breaks.BETWEEN_WORDS_OR_SPLIT ? 0 : smallestWidth();
    }

    /** Width that the text takes up in a room, which may be more than it has. */
    float width(float room) {
        float natural = naturalWidth();
        if (natural <= room || !(wrapped || breaksLines)) return natural;
        return Math.max(room, leastRoom());
    }

    /** The least room in which the text does not stick out: that of its widest word if it may be broken into lines. */
    float smallestWidth() {
        StyledText content = content();
        if (smallestWidth == null) {
            smallestWidth = wrapped || breaksLines ? Paragraph.widestWord(content, breaks()) : content.width();
        }
        return smallestWidth;
    }

    /** Distance of the lines in pixels, or 0 for the usual one of the font. */
    private float lineHeight() {
        double relative = !wrapped ? kind.lineHeight : rightToLeft ? RIGHT_TO_LEFT_LINE_HEIGHT : kind.wrappedLineHeight;
        return (float) (relative * usedSize * density);
    }

    float height(float room) {
        return paragraph(room).height();
    }

    /** Distance from the top to the baseline of the first line. */
    float baseline(float room) {
        return paragraph(room).firstBaseline();
    }

    /* ---------------------------------------------------------------------------- painting */

    /** Draws the label and cuts off whatever sticks out of the room. */
    void drawWithin(Canvas canvas, float left, float top, float room, Anchor anchor, int color) {
        canvas.save();
        canvas.clipRect(left, top, left + room, top + height(room));
        draw(canvas, left, top, room, anchor, color);
        canvas.restore();
    }

    /** Draws the label into a room that starts at {@code left}. */
    void draw(Canvas canvas, float left, float top, float room, Anchor anchor, int color) {
        float x = anchor == Anchor.START ? left : anchor == Anchor.END ? left + room : left + room / 2;
        style().color(color).anchor(anchor);
        paragraph(room).draw(canvas, x, top);
    }
}
