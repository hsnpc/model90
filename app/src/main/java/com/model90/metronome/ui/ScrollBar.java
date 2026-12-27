package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import com.model90.metronome.touch.Tap;
import com.model90.metronome.touch.TouchAid.Touchable;

/** Shows which part of a page is in view. A finger can drag the thumb; a tap beside it turns the page. */
@SuppressLint("ViewConstructor")
final class ScrollBar extends View implements Touchable {

    /** What the bar moves. */
    interface Page {

        /** @param position in pixels, which can lie beyond the ends of the page */
        void dragTo(int position);

        /** Goes on by most of what is in view, or back. */
        void turn(boolean forward);
    }

    private final Page page;
    private final Tap tap;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** How far the page can be scrolled, and how far it is scrolled, in pixels. */
    private int range;
    private int position;

    // The current touch
    private boolean onThumb;
    private float downY;
    private int thumbAtDown;

    ScrollBar(Context context, Page page) {
        super(context);
        this.page = page;
        tap = new Tap(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // Screen readers scroll the page itself.
    }

    void setColor(int color) {
        paint.setColor(color);
        invalidate();
    }

    void show(int position, int range) {
        if (position == this.position && range == this.range) return;
        this.position = position;
        this.range = range;
        invalidate();
    }

    private int thumbLength() {
        int track = getHeight();
        return Math.max(getWidth(), Math.round(track * (float) track / (track + range)));
    }

    /** How far the page moves with each pixel that the thumb moves. */
    private float pagePerThumb() {
        return range / (float) Math.max(1, getHeight() - thumbLength());
    }

    /** The thumb leaves the end as soon as the page does. */
    private int thumbStart() {
        return position == 0 ? 0 : Math.max(1, (int) (position / pagePerThumb()));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (range == 0) return;
        float corner = getWidth() / 2f;
        float top = thumbStart();
        canvas.drawRoundRect(0, top, getWidth(), top + thumbLength(), corner, corner, paint);
    }

    /* ------------------------------------------------------------------------------ touch */

    /** The bar is too narrow to be meant by a finger beside it, but one on it does not mean the buttons nearby. */
    @Override
    public boolean claims(float x, float y) {
        return x >= 0 && x < getWidth() && y >= 0 && y < getHeight();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            downY = event.getY();
            thumbAtDown = thumbStart();
            onThumb = downY >= thumbAtDown && downY < thumbAtDown + thumbLength();
        }
        if (!onThumb) return tap.handle(event, this::pressBesideThumb);
        // The thumb stops when the finger slips off the bar, and catches up with it as soon as it is back.
        if (action == MotionEvent.ACTION_MOVE && claims(event.getX(), event.getY())) {
            page.dragTo(Math.round((thumbAtDown + (int) (event.getY() - downY)) * pagePerThumb()));
        }
        return true;
    }

    private boolean pressBesideThumb(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) page.turn(downY > thumbAtDown);
        return true;
    }
}
