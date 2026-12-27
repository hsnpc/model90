package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.Metronome;
import com.model90.metronome.Texts;

/** The halves of the audio sync dialog: the preview, and the controls beside it or, in a narrow dialog, below it. */
@SuppressLint("ViewConstructor")
final class SyncPanes extends Panel implements Block {

    // Sizes in dp
    /** Greatest width at which the halves stand below each other. */
    private static final float NARROW = 460;
    private static final float CONTROLS_SHARE = 1.28f;
    private static final float PREVIEW_SHARE = 0.85f;
    private static final float LEAST_PREVIEW = 176;
    private static final float DIVIDER = 1;
    private static final float PADDING_TOP = 10;
    private static final float PADDING_BOTTOM = 12;

    private final SyncPreview preview;
    private final SyncBeat beat;
    private final SyncOffset offset;
    private final Paint line = new Paint();

    SyncPanes(Context context, Metronome metronome, SyncLook look, Texts texts) {
        super(context);
        preview = new SyncPreview(context, metronome, look, texts);
        beat = new SyncBeat(context, metronome, look, texts);
        offset = new SyncOffset(context, metronome, look, texts);
        line.setColor(look.border);
        addView(preview);
        addView(beat);
        addView(offset);
    }

    /** Shows the current beats and tempo, and whether they can be heard. */
    void showBeat() {
        preview.update();
        beat.update();
    }

    /** Shows the current offset. */
    void showOffset() {
        offset.update();
    }

    /* ----------------------------------------------------------------------------- layout */

    private boolean isNarrow(float width) {
        return width <= px(NARROW);
    }

    private float previewWidth(float width) {
        if (isNarrow(width)) return width;
        float share = roundDown((width - px(DIVIDER)) * PREVIEW_SHARE / (CONTROLS_SHARE + PREVIEW_SHARE));
        return Math.max(px(LEAST_PREVIEW), share);
    }

    /** Width of the half with the controls, its padding included. */
    private float controlsWidth(float width) {
        return isNarrow(width) ? width : roundDown(width - px(DIVIDER) - previewWidth(width));
    }

    private float paddingX(float width) {
        return px(isNarrow(width) ? 12 : 13);
    }

    private float gap(float width) {
        return px(isNarrow(width) ? 9 : 10);
    }

    private float controlsHeight(float width) {
        float inner = controlsWidth(width) - 2 * paddingX(width);
        return px(PADDING_TOP + PADDING_BOTTOM) + beat.heightAt(inner) + gap(width) + offset.heightAt(inner);
    }

    /** Halves below each other can be dragged sideways rather than being squeezed too much. */
    @Override
    public float widthAt(float width) {
        return isNarrow(width) ? Math.max(width, offset.smallestWidth() + 2 * paddingX(width)) : width;
    }

    @Override
    public float heightAt(float room) {
        float width = widthAt(room);
        float previewHeight = preview.neededHeight(previewWidth(width), !isNarrow(width));
        return isNarrow(width) ? previewHeight + controlsHeight(width) + px(DIVIDER)
            : Math.max(previewHeight, controlsHeight(width));
    }

    @Override
    void arrange() {
        boolean narrow = isNarrow(width());
        preview.setBeside(!narrow);
        float previewWidth = previewWidth(width());
        float previewHeight = narrow ? preview.neededHeight(previewWidth, false) : height();
        place(preview, narrow ? 0 : controlsWidth(width()) + px(DIVIDER), 0, previewWidth, previewHeight);

        float left = paddingX(width());
        float inner = controlsWidth(width()) - 2 * left;
        float top = (narrow ? previewHeight : 0) + px(PADDING_TOP);
        float bottom = height() - px(PADDING_BOTTOM) - (narrow ? px(DIVIDER) : 0);
        float offsetHeight = offset.heightAt(inner);
        place(beat, left, top, inner, beat.heightAt(inner));
        place(offset, left, bottom - offsetHeight, inner, offsetHeight);
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        if (isNarrow(width())) {
            canvas.drawRect(snapped(0, height() - px(DIVIDER), width(), px(DIVIDER)), line);
        } else {
            canvas.drawRect(snapped(controlsWidth(width()), 0, px(DIVIDER), height()), line);
        }
    }
}
