package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.KeyEvent;
import android.view.MotionEvent;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.Symbol;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;
import com.model90.metronome.touch.Tap;

/**
 * A button with an icon, a label or both, centred on its surface. Labels that are too long for the button,
 * as in some languages, get smaller and finally wrap. The rules work in whole dp, so that the result does not
 * depend on the density of the screen.
 */
@SuppressLint("ViewConstructor")
class PushButton extends BoxButton {

    /** What a button does when it is touched, and again and again while it is held. */
    interface Step {
        /**
         * @param repeats how often the step has been repeated so far, 0 for the touch itself
         * @return whether it makes sense to go on
         */
        boolean run(int repeats);
    }

    private static final int HOLD_MS = 340;
    private static final int REPEAT_MS = 75;
    /** Space beside a label that had to shrink, in dp, and the distance of its lines relative to its size. */
    private static final float TIGHT_GAP = 4;
    private static final float TIGHT_LINE_HEIGHT = 1.08f;
    /** Errors of the calculation that do not make a label too wide, in dp. */
    private static final float ROUNDING = 0.02f;

    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int ink;
    private int iconColor;

    // Content; sizes in dp
    private Symbol icon;
    private float iconSize;
    private float iconScale = 1;
    private boolean iconShrinks;
    private boolean iconAtEnd;
    private String label = "";
    private boolean rightToLeft;
    private int weight = 600;
    private float size = 12;
    private float spacing;
    /** 0 stands for the usual height of a line. */
    private float lineHeight;
    private float smallest = 9.4f;
    private boolean wrapsFirst;
    private float gap = 6;
    private float padding = 6;

    // How the content is fitted into the button; widths in pixels
    private TextStyle style;
    /** The label in several lines, or null if it stays on one. */
    private Paragraph wrapped;
    private float wrappedWidth;
    private float usedGap;
    private float usedIconWidth;
    private boolean iconLeftOut;

    // Repeating while held
    private Step step;
    private int holdTime;
    private int repeatTime;
    private int repeats;
    private float downX;
    private float downY;
    private final Runnable repeat = new Runnable() {
        @Override
        public void run() {
            if (isPressed() && step.run(++repeats)) postDelayed(this, repeatTime);
        }
    };

    PushButton(Context context) {
        super(context);
    }

    /* ------------------------------------------------------------------------- appearance */

    /** @param size in dp */
    PushButton icon(Symbol icon, float size) {
        this.icon = icon;
        iconSize = size;
        invalidate();
        return this;
    }

    PushButton font(int weight, float size, float spacing) {
        this.weight = weight;
        this.size = size;
        this.spacing = spacing;
        return this;
    }

    PushButton lineHeight(float height) {
        lineHeight = height;
        return this;
    }

    PushButton gap(float gap) {
        this.gap = gap;
        return this;
    }

    /** Space between the content and the ends of the button. */
    PushButton padding(float padding) {
        this.padding = padding;
        return this;
    }

    /** Size a long label shrinks to before it is broken into lines at any cost. */
    PushButton smallest(float size) {
        smallest = size;
        return this;
    }

    /** Labels of several words rather wrap than shrink. */
    PushButton wrapsFirst() {
        wrapsFirst = true;
        return this;
    }

    /** The icon gives way to a long label. */
    PushButton iconShrinks() {
        iconShrinks = true;
        return this;
    }

    /** Puts the icon to the right of the label. */
    PushButton iconAtEnd(boolean atEnd) {
        iconAtEnd = atEnd;
        return this;
    }

    @Override
    PushButton pressedScale(float scale) {
        super.pressedScale(scale);
        return this;
    }

    @Override
    PushButton changesAtOnce() {
        super.changesAtOnce();
        return this;
    }

    /** Enlarges the icon around its middle without moving anything else. */
    void setIconScale(float scale) {
        iconScale = scale;
        invalidate();
    }

    void setLabel(String label) {
        setLabel(label, false);
    }

    /** @param rightToLeft for scripts with joined letters, which must not be spaced */
    void setLabel(String label, boolean rightToLeft) {
        this.label = label;
        this.rightToLeft = rightToLeft;
        setContentDescription(label);
        fit();
        invalidate();
    }

    void setSurface(Box box, int ink, int iconColor) {
        this.ink = ink;
        this.iconColor = iconColor;
        fit();
        setBox(box);
    }

    /** Space for something that follows the label, including the gap before it, in pixels. */
    float trailingWidth() {
        return 0;
    }

    void drawTrailing(Canvas canvas, float left, float middle) {
        // Nothing by default
    }

    /** Whether nothing of the content is shown beyond the border. */
    boolean cutsOffContent() {
        return true;
    }

    /** Width in pixels at which the end of the label is cut off. */
    float greatestLabelWidth() {
        return Float.MAX_VALUE;
    }

    /* ----------------------------------------------------------------------------- fitting */

    final boolean hasIcon() {
        return icon != null && !iconLeftOut;
    }

    /** Gives the space of the icon to a long label. */
    final void leaveIconOut() {
        iconLeftOut = true;
        usedIconWidth = 0;
    }

    /** Width of icon and label in their regular size, in pixels. */
    final float naturalWidth() {
        float width = hasIcon() ? iconSize * density : 0;
        if (label.isEmpty()) return width;
        return width + (hasIcon() ? gap * density : 0) + style(size, spacing).width(label);
    }

    /** Width that is needed at least if the label is broken into lines, in pixels. */
    final float leastWidth() {
        TextStyle regular = style(size, spacing);
        return naturalWidth() - regular.width(label) + longestWord(regular) * density;
    }

    /** Width of the label at its current size, in dp. */
    final float labelWidth() {
        return style.width(label) / density;
    }

    private TextStyle style(float size, float spacing) {
        return TextStyle.sans(weight, size * density).spacing(rightToLeft ? 0 : spacing * density).color(ink);
    }

    @Override
    void setExactBounds(float left, float top, float width, float height) {
        boolean resized = width != exactWidth();
        super.setExactBounds(left, top, width, height);
        if (resized) fit();
    }

    /** Height that the label needs in a button of the given width, both in pixels. */
    final float labelHeightAt(float width) {
        fit(width);
        float height = wrapped != null ? wrapped.height() : style.lineHeight(label);
        fit();
        return height;
    }

    private void fit() {
        fit(exactWidth());
    }

    private void fit(float width) {
        style = style(size, spacing);
        wrapped = null;
        iconLeftOut = false;
        usedGap = gap * density;
        usedIconWidth = hasIcon() ? iconSize * density : 0;
        float inner = (width - 2 * hairline()) / density;
        if (!label.isEmpty() && inner > 0) fitLabel(inner);
    }

    /** Finds a size for the label at which the content fits between the borders; the width is given in dp. */
    void fitLabel(float inner) {
        int available = Math.round(inner);
        int needed = Math.round(inner / 2 + shareRoom(inner) / 2 + padding);
        if (needed <= available + 1) return;
        usedGap = TIGHT_GAP * density;
        double fitting = size * (available - 2) / (needed * 0.975);
        useSize(Math.max(smallest, fitting), Label.TIGHT);
        shareRoom(inner);
        if (fitting >= smallest) return;
        wrap(Math.max(longestWord(style), room(inner)), TIGHT_LINE_HEIGHT, Breaks.ANYWHERE);
    }

    private float room(float inner) {
        return inner - 2 * padding - (hasIcon() ? (usedIconWidth + usedGap) / density : 0);
    }

    /** Lets icon and label give way if they may, and returns the width they take up together in dp. */
    private float shareRoom(float inner) {
        wrapped = null;
        usedIconWidth = hasIcon() ? iconSize * density : 0;
        float text = labelWidth();
        float missing = text - room(inner);
        if (missing > ROUNDING && (wrapsFirst || iconShrinks)) {
            float least = wrapsFirst ? longestWord(style) : text;
            float share = iconShrinks ? text / (text + iconSize) : 1;
            float width = Math.max(least, text - missing * share);
            if (iconShrinks) usedIconWidth = Math.max(0, usedIconWidth - (missing - (text - width)) * density);
            if (width < text) wrap(width, 0, Breaks.ANYWHERE);
            text = width;
        }
        return text + (hasIcon() ? (usedIconWidth + usedGap) / density : 0);
    }

    /** Width in dp of the widest piece of the label that stays on one line; some scripts have no spaces. */
    private float longestWord(TextStyle style) {
        return Paragraph.widestWord(style, label, Breaks.ANYWHERE) / density;
    }

    /** Sets the size, rounded down to tenths, and the letter spacing relative to it. */
    final void useSize(double fitting, double tightness) {
        float used = (float) (Math.floor(fitting * 10 + 1e-3) / 10);
        style = style(used, (float) tightness * used);
    }

    /**
     * Breaks the label into centred lines.
     *
     * @param width      of the lines in dp
     * @param lineHeight relative to the size, or 0 for the usual one
     */
    final void wrap(float width, float lineHeight, Breaks breaks) {
        float relative = lineHeight > 0 && rightToLeft ? (float) Label.RIGHT_TO_LEFT_LINE_HEIGHT : lineHeight;
        wrappedWidth = width * density;
        wrapped = new Paragraph(style.anchor(Anchor.MIDDLE), label, wrappedWidth, breaks)
            .lineHeight(relative * style.size());
    }

    /* ---------------------------------------------------------------------------- painting */

    @Override
    protected void onDraw(Canvas canvas) {
        if (hasBox()) {
            drawBox(canvas);
            float border = hairline();
            if (cutsOffContent()) canvas.clipRect(border, border, getWidth() - border, getHeight() - border);
        }
        float textWidth = wrapped != null ? wrappedWidth : Math.min(style.width(label), greatestLabelWidth());
        float between = hasIcon() && textWidth > 0 ? usedGap : 0;
        float middle = exactTop() + exactHeight() / 2;
        float x = exactLeft() + (exactWidth() - usedIconWidth - between - textWidth - trailingWidth()) / 2;
        if (hasIcon()) drawIcon(canvas, iconAtEnd ? x + textWidth + between : x, middle - usedIconWidth / 2);
        if (!iconAtEnd) x += usedIconWidth + between;
        if (wrapped != null) wrapped.draw(canvas, x + textWidth / 2, labelTop(wrapped.height()));
        else if (textWidth > 0) drawLabel(canvas, x, textWidth, middle);
        drawTrailing(canvas, x + textWidth, middle);
    }

    /** Where a label of several lines begins. It is centred, even if it is too high for the button. */
    float labelTop(float height) {
        return exactTop() + (exactHeight() - height) / 2;
    }

    private void drawIcon(Canvas canvas, float left, float top) {
        float drawn = usedIconWidth * iconScale;
        float inset = (usedIconWidth - drawn) / 2;
        icon.draw(canvas, onWholePixels(left, usedIconWidth) + inset, onWholePixels(top, usedIconWidth) + inset,
            drawn, iconColor, iconPaint);
    }

    private void drawLabel(Canvas canvas, float left, float room, float middle) {
        float width = style.width(label);
        float height = lineHeight > 0 ? lineHeight * density : style.lineHeight(label);
        float top = middle - height / 2;
        float baseline = lineHeight > 0 ? style.baselineIn(top, height) : top + style.ascent(label);
        if (width <= room) {
            style.draw(canvas, label, left, baseline);
            return;
        }
        canvas.save();
        canvas.clipRect(left, 0, left + room, getHeight());
        style.draw(canvas, label, rightToLeft ? left + room - width : left, baseline);
        canvas.restore();
    }

    /* ------------------------------------------------------------------------------- touch */

    /** Acts at once when touched, and repeatedly while held. */
    PushButton repeatWhileHeld(Runnable step) {
        return repeatWhileHeld(HOLD_MS, REPEAT_MS, repeats -> {
            step.run();
            return true;
        });
    }

    /** @param holdTime time after which the button begins to act once per {@code repeatTime}, in milliseconds */
    PushButton repeatWhileHeld(int holdTime, int repeatTime, Step step) {
        this.step = step;
        this.holdTime = holdTime;
        this.repeatTime = repeatTime;
        return this;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (step == null) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                repeats = 0;
                setPressed(true);
                step.run(0);
                postDelayed(repeat, holdTime + repeatTime);
                break;
            case MotionEvent.ACTION_MOVE:
                if (hasLeft(event)) letGo();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                letGo();
                break;
            default:
                break;
        }
        return true;
    }

    /** A finger may move a little, wherever it has come down. A mouse has to stay on the button. */
    boolean hasLeft(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        if (!Tap.isMouse(event)) {
            return Math.hypot(x - downX, y - downY) > ScaledPanel.touchSlopOf(this);
        }
        return x < 0 || x >= getWidth() || y < 0 || y >= getHeight();
    }

    private void letGo() {
        removeCallbacks(repeat);
        if (isPressed()) setPressed(false);
    }

    /** For services and keyboards that press buttons on behalf of the user. */
    @Override
    public boolean performClick() {
        if (step != null) step.run(0);
        return super.performClick();
    }

    /** Holding the Enter key repeats the step at the speed of the keyboard. */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (step == null || !isEnter(keyCode)) return super.onKeyDown(keyCode, event);
        step.run(0);
        return true;
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        return step != null && isEnter(keyCode) || super.onKeyUp(keyCode, event);
    }

    static boolean isEnter(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
            || keyCode == KeyEvent.KEYCODE_DPAD_CENTER;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        letGo();
    }
}
