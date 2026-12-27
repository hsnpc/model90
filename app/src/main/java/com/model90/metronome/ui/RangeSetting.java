package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A number set with a slider: name and value above, and a small mark below the track where the slider catches. */
@SuppressLint("ViewConstructor")
final class RangeSetting extends Panel implements Block {

    // Sizes in dp
    private static final float TEXT_SIZE = 11;
    private static final float LABEL_GAP = 4;
    private static final float SLIDER_TOP = 3;
    private static final float SLIDER_HEIGHT = 24;
    private static final float SPACE_BELOW = 3;
    private static final float MARK_TOP = 20;
    private static final float MARK_HEIGHT = 5;

    private final String name;
    private final String unit;
    private final float markPosition;
    private final Label label;
    private final TextStyle valueStyle;
    private final Slider slider;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int ink;
    private boolean rightToLeft;

    /**
     * @param name   key of the label among the texts
     * @param unit   follows the number
     * @param detent value at which the slider catches
     */
    RangeSetting(Context context, String name, String unit, int min, int max, int detent, Slider.OnSlide onSlide) {
        super(context);
        this.name = name;
        this.unit = unit;
        markPosition = (detent - min) / (float) (max - min);
        label = new Label(density, Label.Kind.SLIDER, 600, TEXT_SIZE);
        valueStyle = TextStyle.sans(600, px(TEXT_SIZE));
        slider = new PlainSlider(context, min, max, value -> {
            onSlide.onSlide(value);
            showValue();
        });
        slider.detentAt(detent);
        addView(slider);
        showValue();
    }

    void setValue(int value) {
        if (value == slider.value()) return;
        slider.setValue(value);
        showValue();
    }

    private void showValue() {
        slider.setValueText(valueText());
        invalidate();
    }

    private String valueText() {
        return slider.value() + unit;
    }

    /* ------------------------------------------------------------------------------ block */

    @Override
    public void setLook(PanelLook look) {
        ink = look.label;
        valueStyle.color(look.value);
        paint.setColor(look.sliderMark);
        slider.setColors(look.sliderTrack, look.sliderTrack);
        invalidate();
    }

    @Override
    public void setTexts(Texts texts) {
        rightToLeft = texts.rightToLeft;
        label.setText(texts.get(name), rightToLeft);
        slider.setContentDescription(label.text());
        invalidate();
    }

    @Override
    public void resetLabels() {
        label.reset();
    }

    private float labelRoom(float width) {
        return Math.max(0, width - px(LABEL_GAP) - valueStyle.width(valueText()));
    }

    @Override
    public void fit(float width) {
        label.fit(labelRoom(width));
        invalidate();
    }

    @Override
    public float heightAt(float width) {
        float room = labelRoom(width);
        float baseline = baseline(room);
        float belowLabel = label.height(room) - label.baseline(room);
        float belowValue = valueStyle.lineHeight() - valueStyle.ascent("");
        return baseline + Math.max(belowLabel, belowValue) + px(SLIDER_TOP + SLIDER_HEIGHT + SPACE_BELOW);
    }

    /** Name and value share a baseline even if the name had to shrink. */
    private float baseline(float room) {
        return Math.max(label.baseline(room), valueStyle.ascent(""));
    }

    /* ----------------------------------------------------------------------------- layout */

    /** The area for the name beside the value. */
    @Override
    public RectF decoy() {
        float room = labelRoom(width());
        float left = exactX(rightToLeft ? width() - room : 0);
        float top = exactY(baseline(room) - label.baseline(room));
        return new RectF(left, top, left + room, top + label.height(room));
    }

    private float sliderTop() {
        return height() - px(SLIDER_HEIGHT + SPACE_BELOW);
    }

    @Override
    void arrange() {
        place(slider, 0, sliderTop(), width(), px(SLIDER_HEIGHT));
    }

    @Override
    void paint(Canvas canvas) {
        drawMark(canvas);
        moveToExactCorner(canvas);
        float room = labelRoom(width());
        float valueWidth = valueStyle.width(valueText());
        label.drawWithin(canvas, rightToLeft ? width() - room : 0, baseline(room) - label.baseline(room), room,
            rightToLeft ? Anchor.END : Anchor.START, ink);
        valueStyle.draw(canvas, valueText(), rightToLeft ? 0 : width() - valueWidth, baseline(room));
    }

    /** The mark is centred exactly, even if it then covers its outer pixels only in part. */
    private void drawMark(Canvas canvas) {
        float radius = px(Slider.THUMB_RADIUS);
        float position = radius + markPosition * (width() - 2 * radius);
        RectF pixels = snapped(position, sliderTop() + px(MARK_TOP), px(1), px(MARK_HEIGHT));
        pixels.offset(-px(0.5), 0);
        canvas.drawRect(pixels, paint);
    }

    /** A slider with a track of one color, whose ends follow the curve of the thumb's way. */
    private static final class PlainSlider extends Slider {
        private static final float TRACK_HEIGHT = 6;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path track = new Path();

        PlainSlider(Context context, int min, int max, OnSlide onSlide) {
            super(context, min, max, onSlide);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            float thickness = Math.round(TRACK_HEIGHT * density);
            float top = Math.round((height - thickness) / 2);
            Path band = new Path();
            band.addRect(0, top, width, top + thickness, Path.Direction.CW);
            track.rewind();
            track.addRoundRect(0, 0, width, height, height / 2f, height / 2f, Path.Direction.CW);
            track.op(band, Path.Op.INTERSECT);
        }

        @Override
        void drawTrack(Canvas canvas) {
            paint.setColor(trackColor());
            canvas.drawPath(track, paint);
        }
    }
}
