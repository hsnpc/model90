package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.Metronome;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.FrameLoop;

/** The part of the audio sync dialog that shows the beat: a small metronome with lamps, and the button for a test. */
@SuppressLint("ViewConstructor")
final class SyncPreview extends Panel {

    private static final double FLASH_SECONDS = 0.095;
    private static final float PADDING_X = 12;

    /** Sizes in dp, which depend on whether the preview stands beside the controls or above them. */
    private enum Form {
        BESIDE(10, 12, 8, 140, 108, Float.MAX_VALUE), ABOVE(9, 10, 7, 118, 88, 94);

        final float paddingTop;
        final float paddingBottom;
        final float gap;
        final float leastStage;
        final float leastDrawing;
        final float greatestDrawing;

        Form(float paddingTop, float paddingBottom, float gap,
             float leastStage, float leastDrawing, float greatestDrawing) {
            this.paddingTop = paddingTop;
            this.paddingBottom = paddingBottom;
            this.gap = gap;
            this.leastStage = leastStage;
            this.leastDrawing = leastDrawing;
            this.greatestDrawing = greatestDrawing;
        }
    }

    private final Metronome metronome;
    private final SyncStage stage;
    private final SyncMotion motion;
    private final SyncLamps lamps;
    private final SyncTestButton button;
    private final Paint background = new Paint();
    private final FrameLoop frames = new FrameLoop(this, this::onFrame);
    private Form form = Form.ABOVE;

    SyncPreview(Context context, Metronome metronome, SyncLook look, Texts texts) {
        super(context);
        this.metronome = metronome;
        background.setColor(look.previewBackground());
        stage = new SyncStage(context, look, metronome.settings.digitalMode);
        stage.setContentDescription(texts.get("Audio sync test preview"));
        motion = new SyncMotion(context, look, metronome.settings);
        lamps = new SyncLamps(context, look, metronome.settings);
        button = new SyncTestButton(context, look, texts, metronome.sync::toggleTest);
        addView(stage);
        addView(motion);
        addView(lamps);
        addView(button);
        update();
    }

    /** Shows other beats, another tempo, or whether a test is running. */
    void update() {
        motion.setTempo();
        lamps.invalidate();
        button.setRunning(metronome.isSounding());
        frames.start();
    }

    private boolean onFrame(long shownAt) {
        int beat = metronome.sync.beatAt(shownAt);
        boolean flash = beat >= 0 && metronome.sync.secondsSinceBeat(beat, shownAt) < FLASH_SECONDS;
        motion.show(metronome.sync.swingAt(shownAt), flash);
        lamps.show(beat);
        return metronome.isSounding();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        frames.start();
    }

    /* ----------------------------------------------------------------------------- layout */

    private static Form form(boolean beside) {
        return beside ? Form.BESIDE : Form.ABOVE;
    }

    /** @param beside whether the preview stands beside the controls rather than above them */
    void setBeside(boolean beside) {
        form = form(beside);
    }

    private float stageWidth(float width) {
        return width - 2 * px(PADDING_X);
    }

    /** Height that the preview needs at least beside the controls or above them, in pixels. */
    float neededHeight(float width, boolean beside) {
        Form sizes = form(beside);
        float inner = stageWidth(width) - 2 * hairline();
        float drawing = inner * SyncStage.DRAWING_HEIGHT / SyncStage.DRAWING_WIDTH;
        drawing = Math.max(px(sizes.leastDrawing), Math.min(px(sizes.greatestDrawing), drawing));
        float stageHeight = Math.max(px(sizes.leastStage), drawing + lamps.heightAt(inner) + 2 * hairline());
        return px(sizes.paddingTop + sizes.gap + SyncTestButton.HEIGHT + sizes.paddingBottom) + stageHeight;
    }

    @Override
    void arrange() {
        float left = px(PADDING_X);
        float top = px(form.paddingTop);
        float stageWidth = stageWidth(width());
        float buttonTop = height() - px(form.paddingBottom + SyncTestButton.HEIGHT);
        float stageHeight = buttonTop - px(form.gap) - top;
        float lampsHeight = lamps.heightAt(stageWidth - 2 * hairline());
        stage.setStripHeight(lampsHeight);
        place(stage, left, top, stageWidth, stageHeight);
        place(motion, left, top, stageWidth, stageHeight);
        motion.setFrame(stage.frame().movedBy(exactX(left) - motion.getLeft(), exactY(top) - motion.getTop()));
        place(lamps, left + hairline(), top + stageHeight - hairline() - lampsHeight,
            stageWidth - 2 * hairline(), lampsHeight);
        place(button, left, buttonTop, stageWidth, px(SyncTestButton.HEIGHT));
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        canvas.drawRect(0, 0, getWidth(), getHeight(), background);
        button.drawShadow(canvas);
    }
}
