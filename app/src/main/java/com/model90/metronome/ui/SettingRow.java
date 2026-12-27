package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A setting: its label with the control below it or, to save height, beside it. The label can also be left out. */
@SuppressLint("ViewConstructor")
final class SettingRow extends Panel implements Block {

    private enum Form { BELOW, BESIDE, ALONE }

    private static final float GAP_BESIDE = 8;

    private final Label label;
    private final Block control;
    private final String name;
    private final String shortName;
    private boolean abbreviated;
    private Texts texts;
    private boolean keepsSize;
    private Form form = Form.BELOW;
    /** Space between the label and a control below it, in dp. */
    private float gap;
    private float greatestWidth = Float.MAX_VALUE;
    private float greatestShare = 1;
    private boolean mirrored;
    private int ink;

    /** @param name key of the label among the texts */
    SettingRow(Context context, String name, Block control) {
        this(context, name, name, control);
    }

    /** @param shortName key of a shorter label */
    SettingRow(Context context, String name, String shortName, Block control) {
        super(context);
        this.name = name;
        this.shortName = shortName;
        this.control = control;
        label = new Label(density, Label.Kind.ROW, 600, 11);
        addView(control.view());
    }

    /* ------------------------------------------------------------------------------- form */

    /** Puts the control below the label. Sizes in dp. */
    void below(double labelSize, float gap) {
        form = Form.BELOW;
        this.gap = gap;
        label.setSize(labelSize);
        label.setBreaksLines(true);
        limitControl(Float.MAX_VALUE, 1);
    }

    /**
     * Puts the control beside the label.
     *
     * @param labelSize     in dp
     * @param oneLine       whether the label rather shrinks than continues on a second line
     * @param greatestWidth of the control in dp
     * @param greatestShare of the control in the width of the row
     */
    void beside(double labelSize, boolean oneLine, float greatestWidth, float greatestShare) {
        form = Form.BESIDE;
        label.setSize(labelSize);
        label.setBreaksLines(!oneLine);
        limitControl(greatestWidth, greatestShare);
    }

    /** Cuts off a word that is too wide for the label, rather than continuing it on another line. */
    SettingRow keepWords() {
        label.keepWords();
        return this;
    }

    /** Leaves the label at its regular size. A word that is too wide for its room pushes the control aside. */
    SettingRow keepSize() {
        keepsSize = true;
        return this;
    }

    void withoutLabel() {
        form = Form.ALONE;
    }

    /**
     * Limits the width of the control.
     *
     * @param greatestWidth in dp
     * @param greatestShare of the width of the row
     */
    void limitControl(float greatestWidth, float greatestShare) {
        this.greatestWidth = greatestWidth;
        this.greatestShare = greatestShare;
    }

    /** Puts the control to the left. */
    void setMirrored(boolean mirrored) {
        this.mirrored = mirrored;
    }

    /** Chooses the shorter label. */
    void abbreviate(boolean abbreviated) {
        this.abbreviated = abbreviated;
        updateLabel();
    }

    private void updateLabel() {
        if (texts != null) label.setText(texts.get(abbreviated ? shortName : name), texts.rightToLeft);
        invalidate();
    }

    /* ------------------------------------------------------------------------------ block */

    @Override
    public void setLook(PanelLook look) {
        ink = look.label;
        control.setLook(look);
        invalidate();
    }

    @Override
    public void setTexts(Texts texts) {
        this.texts = texts;
        updateLabel();
        control.setTexts(texts);
    }

    @Override
    public void resetLabels() {
        label.reset();
        control.resetLabels();
    }

    private float controlWidth(float width) {
        // As in browsers, a share that is not exact as a number is a little too small.
        float share = (float) Math.floor(greatestShare * width * 64) / 64;
        return form == Form.ALONE ? width : Math.min(px(greatestWidth), share);
    }

    private float labelRoom(float width) {
        if (form != Form.BESIDE) return width;
        float room = width - px(GAP_BESIDE) - controlWidth(width);
        return keepsSize ? Math.max(room, label.smallestWidth()) : room;
    }

    @Override
    public void fit(float width) {
        label.reset();
        if (form == Form.BESIDE && !keepsSize) label.fit(labelRoom(width));
        control.fit(controlWidth(width));
        setContentDescription(form == Form.ALONE ? null : label.text());
        invalidate();
    }

    @Override
    public float heightAt(float width) {
        float controlHeight = control.heightAt(controlWidth(width));
        if (form == Form.ALONE) return controlHeight;
        float labelHeight = label.height(labelRoom(width));
        return form == Form.BELOW ? labelHeight + px(gap) + controlHeight : Math.max(labelHeight, controlHeight);
    }

    @Override
    public float smallestWidth() {
        return form == Form.BESIDE ? label.smallestWidth() + px(GAP_BESIDE) + control.smallestWidth() : 0;
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return texts != null;
    }

    @Override
    void arrange() {
        float controlWidth = controlWidth(width());
        float controlHeight = control.heightAt(controlWidth);
        float start = form == Form.BESIDE ? labelRoom(width()) + px(GAP_BESIDE) : 0;
        float y = form == Form.BESIDE ? (height() - controlHeight) / 2 : height() - controlHeight;
        placeFromStart(control.view(), mirrored, start, y, controlWidth, controlHeight);
    }

    @Override
    void paint(Canvas canvas) {
        if (form == Form.ALONE) return;
        moveToExactCorner(canvas);
        Anchor anchor = texts.rightToLeft ? Anchor.END : Anchor.START;
        float room = labelRoom(width());
        float left = mirrored ? width() - room : 0;
        float top = form == Form.BESIDE ? (height() - label.height(room)) / 2 : 0;
        label.drawWithin(canvas, left, top, room, anchor, ink);
    }
}
