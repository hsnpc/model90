package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Scene;

/** What stands still behind the beat in the audio sync dialog: the case of a small metronome and a strip for lamps. */
@SuppressLint("ViewConstructor")
final class SyncStage extends Panel {

    /** Size of the drawing, in units of its own. */
    static final float DRAWING_WIDTH = 220;
    static final float DRAWING_HEIGHT = 128;
    private static final float CORNER = 11;

    private final Box box;
    private final int border;
    private final int strip;
    /** The case, or null for a digital model. */
    private final Scene housing;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float stripHeight;

    SyncStage(Context context, SyncLook look, boolean digital) {
        super(context);
        box = look.stage();
        border = look.border;
        strip = look.lampStrip;
        housing = digital ? null : new Scene();
        if (housing != null) {
            housing.polygon("82,12 138,12 160,120 60,120").fill(look.housing)
                .stroke(look.housingOutline, 1.3).roundJoins();
            housing.polygon("92,18 128,18 142,113 78,113").fill(black(0.28));
        }
        keepAsTexture();
    }

    /** @param height of the strip for the lamps in pixels */
    void setStripHeight(float height) {
        stripHeight = height;
        invalidate();
    }

    /** Position of the drawing above the strip, in the coordinates of the panel. */
    DrawingFrame frame() {
        RectF area = new RectF(hairline(), hairline(), width() - hairline(), height() - hairline() - stripHeight);
        return new DrawingFrame(area, DRAWING_WIDTH, DRAWING_HEIGHT);
    }

    @Override
    void arrange() {
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        box.draw(canvas, 0, 0, getWidth(), getHeight());
        drawStrip(canvas);
        if (housing == null) return;
        moveToExactCorner(canvas);
        frame().applyTo(canvas);
        housing.draw(canvas);
    }

    private void drawStrip(Canvas canvas) {
        float edge = hairline();
        float top = height() - edge - stripHeight;
        canvas.save();
        canvas.clipRect(snapped(edge, top, width() - 2 * edge, stripHeight));
        paint.setColor(strip);
        float corner = px(CORNER) - edge;
        canvas.drawRoundRect(edge, edge, getWidth() - edge, getHeight() - edge, corner, corner, paint);
        paint.setColor(border);
        canvas.drawRect(snapped(edge, top, width() - 2 * edge, hairline()), paint);
        canvas.restore();
    }
}
