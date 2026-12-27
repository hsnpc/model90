package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ViewGroup;

import com.model90.metronome.graphics.LiveBlur;
import com.model90.metronome.graphics.Painter;
import com.model90.metronome.touch.OutsideTap;
import com.model90.metronome.touch.TouchAid.Touchable;

/**
 * An open dialog and the shade that it casts on everything behind it. A tap beside the dialog closes it; no touch
 * reaches what lies behind.
 */
@SuppressLint("ViewConstructor")
final class DialogLayer extends ViewGroup implements Touchable {

    /** How much the scenery is blurred behind a translucent dialog, in dp. */
    private static final float BLUR = 12;

    private final DialogPanel dialog;
    /** What lies behind the dialog, in its shade. */
    private final Painter scenery;
    /** Blurs the scenery behind the dialog, null if the dialog is not translucent. */
    private final LiveBlur blur;
    private final OutsideTap besideDialog;
    private final RectF place = new RectF();
    /** Height of the window that is covered by system bars, in pixels. */
    private float covered;

    /** @param behind paints what lies behind the dialog */
    DialogLayer(Context context, DialogPanel dialog, Painter behind) {
        super(context);
        this.dialog = dialog;
        int shade = dialog.look.shade;
        scenery = canvas -> {
            behind.paint(canvas);
            canvas.drawColor(shade);
        };
        float density = dialog.density;
        blur = dialog.look.light
            ? new LiveBlur(DialogPanel.cornerRadius(density), BLUR * density, dialog.look.behind) : null;
        besideDialog = new OutsideTap(context, dialog::close);
        setWillNotDraw(false);
        setClipChildren(false);
        addView(dialog);
    }

    DialogPanel dialog() {
        return dialog;
    }

    void setCoveredHeight(float covered) {
        this.covered = covered;
        requestLayout();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        dialog.placeInMiddle(getWidth(), getHeight(), covered);
        place.set(dialog.getLeft(), dialog.getTop(), dialog.getRight(), dialog.getBottom());
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(dialog.look.shade);
        if (blur != null) blur.draw(canvas, place, scenery);
        dialog.drawShadow(canvas);
    }

    /* ------------------------------------------------------------------------------ touch */

    /**
     * As in browsers, the click of a mouse belongs to whatever holds both the place where it was pressed and the one
     * where it was released. It closes the dialog unless that is one of its parts.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) besideDialog.begin(this, event, dialog.parts());
        super.dispatchTouchEvent(event);
        besideDialog.follow(event);
        return true;
    }

    /** Sliders claim the whole touch for themselves, and so does a page that is scrolled. */
    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallow) {
        if (disallow) besideDialog.giveUp();
        super.requestDisallowInterceptTouchEvent(disallow);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return true;
    }

    /** Not even the wheel of a mouse reaches what lies behind. */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        return true;
    }

    @Override
    public boolean hidesBackground(RectF area) {
        return true;
    }
}
