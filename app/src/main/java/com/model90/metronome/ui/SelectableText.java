package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.Selection;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.LineHeightSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;

/**
 * An invisible copy of a drawn text on top of it. A long press selects words, which can then be copied, shared or
 * opened like all texts in Android.
 */
@SuppressLint("ViewConstructor")
final class SelectableText extends TextView {

    // Colors of selected text in browsers
    private static final int ON_LIGHT = 0x6633B5E5;
    private static final int ON_DARK = 0x9955A3FF;

    /** Height of all lines in pixels. */
    private final int lineHeight;

    /**
     * @param size       of the letters in pixels
     * @param lineHeight in pixels
     * @param atRight    whether the lines end at the right edge instead of beginning at the left one
     * @param light      whether the background is light
     */
    SelectableText(Context context, String words, float size, float lineHeight, boolean atRight, boolean light) {
        super(context);
        this.lineHeight = Math.round(lineHeight);
        setTypeface(Typeface.SANS_SERIF);
        setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        // Otherwise Android rounds the width of each letter, and the copy gets wider or narrower than the drawing.
        setPaintFlags(getPaintFlags() | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        setTextColor(Color.TRANSPARENT);
        setHighlightColor(light ? ON_LIGHT : ON_DARK);
        setIncludeFontPadding(false);
        setTextDirection(TEXT_DIRECTION_LTR);
        setGravity(Gravity.TOP | (atRight ? Gravity.END : Gravity.START));
        SpannableString text = new SpannableString(words);
        LineHeightSpan spacing = (all, start, end, top, height, line) -> space(line);
        text.setSpan(spacing, 0, text.length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        setText(text);
        setTextIsSelectable(true);
        setClickable(false); // Only long presses do something, so taps beside it are not meant for it.
    }

    /** Adds the same space above and below the letters of a line, so that a selection is as high as in browsers. */
    private void space(Paint.FontMetricsInt line) {
        int space = lineHeight - (line.descent - line.ascent);
        line.ascent -= space / 2;
        line.descent += space - space / 2;
        line.top = line.ascent;
        line.bottom = line.descent;
    }

    /** Lays out the lines in an area given in pixels. */
    void measure(float width, float height) {
        measure(MeasureSpec.makeMeasureSpec((int) Math.ceil(width), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((int) Math.ceil(height), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onFocusChanged(boolean focused, int direction, Rect previous) {
        super.onFocusChanged(focused, direction, previous);
        if (!focused) Selection.removeSelection((Spannable) getText());
    }

    /** As in browsers, the text is left out when a keyboard moves on from one control to the next. */
    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        // Not added
    }
}
