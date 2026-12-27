package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.WHITE;
import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.mix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import com.model90.metronome.Settings;
import com.model90.metronome.graphics.SvgPath;
import com.model90.metronome.graphics.Textures;
import com.model90.metronome.graphics.Transition;

/**
 * What moves with the beat in the audio sync dialog: a pendulum or, for the digital models, a swinging light. The line
 * in the middle lights up on every beat. Positions are in the units of {@link SyncStage}.
 */
@SuppressLint("ViewConstructor")
final class SyncMotion extends View {

    private static final float CENTRE = 110;
    /** Where the pendulum turns, and the deflection at the end of its swing in degrees. */
    private static final float PIVOT = 110;
    private static final float SWING = 33;
    private static final float FLASH_NANOS = 50e6f;

    private final SyncLook look;
    private final Settings settings;
    private final boolean digital;
    private DrawingFrame frame;
    private float swing;
    private boolean flash;
    private long flashChangedAt;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guide = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DashPathEffect dashes = new DashPathEffect(new float[]{4, 3}, 0);
    private final Path pointer = SvgPath.polygon("105.5,4 114.5,4 110,11");
    private final Path swingPath = SvgPath.parse("M44 82Q110 100 176 82");
    private final Path weight = new Path();
    private float weightTop;

    SyncMotion(Context context, SyncLook look, Settings settings) {
        super(context);
        this.look = look;
        this.settings = settings;
        digital = settings.digitalMode;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        guide.setStyle(Paint.Style.STROKE);
        // Otherwise enlarged shapes would be blurred, and the line would have no dashes.
        if (!Textures.areSharp()) Textures.keepPictureOf(this);
        setTempo();
    }

    void setFrame(DrawingFrame frame) {
        this.frame = frame;
        invalidate();
    }

    /** Moves the weight to its place for the current tempo. */
    void setTempo() {
        weightTop = 26 + 56 * (settings.bpm - Settings.MIN_BPM) / (float) (Settings.MAX_BPM - Settings.MIN_BPM);
        weight.rewind();
        weight.moveTo(99, weightTop);
        weight.lineTo(121, weightTop);
        weight.lineTo(117.5f, weightTop + 19);
        weight.lineTo(102.5f, weightTop + 19);
        weight.close();
        invalidate();
    }

    /**
     * @param swing position from -1 at the left end to 1 at the right one
     * @param flash whether a beat has just been struck
     */
    void show(float swing, boolean flash) {
        if (flash != this.flash) flashChangedAt = System.nanoTime();
        else if (swing == this.swing) return;
        this.swing = swing;
        this.flash = flash;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (frame == null) return;
        canvas.save();
        frame.applyTo(canvas);
        drawGuide(canvas);
        if (digital) drawSwingingLight(canvas);
        else drawPendulum(canvas);
        canvas.restore();
    }

    private void drawGuide(Canvas canvas) {
        float progress = Math.min(1, (System.nanoTime() - flashChangedAt) / FLASH_NANOS);
        float eased = Transition.EASE.getInterpolation(progress);
        float brightness = flash ? eased : 1 - eased;
        int color = mix(look.guideFlash, brightness, look.guide);
        guide.setColor(color);
        guide.setStrokeWidth(1.8f + (3 - 1.8f) * brightness);
        guide.setPathEffect(flash ? null : dashes);
        canvas.drawLine(CENTRE, 6, CENTRE, 122, guide);
        fill.setColor(color);
        canvas.drawPath(pointer, fill);
        if (progress < 1) postInvalidateOnAnimation();
    }

    private void drawPendulum(Canvas canvas) {
        canvas.save();
        canvas.rotate(SWING * swing, CENTRE, PIVOT);
        drawLine(canvas, 21, 113, 5, look.rodRim);
        drawLine(canvas, 21, 113, 3.6f, look.rod);
        fill.setColor(look.weight);
        canvas.drawPath(weight, fill);
        stroke.setColor(look.weightOutline);
        stroke.setStrokeWidth(1.4f);
        canvas.drawPath(weight, stroke);
        fill.setColor(WHITE);
        canvas.drawRect(99, weightTop + 0.4f, 121, weightTop + 1.6f, fill);
        canvas.restore();
        drawDot(canvas, CENTRE, PIVOT, 4.5f, look.rod, black(0.5), 1.1f);
    }

    private void drawLine(Canvas canvas, float top, float bottom, float width, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
        canvas.drawLine(CENTRE, top, CENTRE, bottom, stroke);
    }

    private void drawSwingingLight(Canvas canvas) {
        stroke.setColor(look.swingPath);
        stroke.setStrokeWidth(2.8f);
        canvas.drawPath(swingPath, stroke);
        fill.setColor(look.swingEnd);
        canvas.drawCircle(44, 82, 2.8f, fill);
        canvas.drawCircle(176, 82, 2.8f, fill);
        float y = 91 - 9 * (float) Math.pow(Math.abs(swing), 1.85);
        drawDot(canvas, CENTRE + 64 * swing, y, 7.5f, look.swingLight, WHITE, 1.5f);
    }

    private void drawDot(Canvas canvas, float x, float y, float radius, int color, int outline, float width) {
        fill.setColor(color);
        canvas.drawCircle(x, y, radius, fill);
        stroke.setColor(outline);
        stroke.setStrokeWidth(width);
        canvas.drawCircle(x, y, radius, stroke);
    }
}
