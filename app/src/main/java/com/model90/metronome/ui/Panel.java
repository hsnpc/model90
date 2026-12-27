package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.KeptPicture;
import com.model90.metronome.graphics.Textures;
import com.model90.metronome.touch.TouchAid.Touchable;

/**
 * A surface with controls, laid out at exact, fractional positions. Each edge is rounded to the nearest pixel
 * of the window on its own, so that rounding errors do not add up.
 */
abstract class Panel extends ViewGroup implements Touchable {

    /** Shadows and lights reach this far beyond the parts of a panel, in dp. */
    static final float SHADOW_REACH = 24;

    final float density;
    private float left;
    private float top;
    private float width;
    private float height;
    private final RectF rect = new RectF();
    /** Only used if the panel keeps its picture and the graphics hardware cannot draw it well. */
    private KeptPicture picture;

    Panel(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setClipChildren(false);
    }

    final float px(double dp) {
        return (float) dp * density;
    }

    /** Rounds down to 1/64 pixel. Browsers do this with shares of a width; sums of such numbers are exact. */
    static float roundDown(float pixels) {
        return (float) Math.floor(pixels * 64 + 0.01) / 64;
    }

    /**
     * Start of one of several equal columns, without the gaps between them. As in browsers, each column gets whole
     * 1/64 pixels and hands on the rest to the next one. The few digits of a float are part of this rule: with them the
     * last column often ends 1/64 pixel early, which can decide about a whole pixel.
     */
    static float columnStart(int column, int columns, float room) {
        float share = Math.max(0, roundDown(room)) * 64 / columns;
        float rest = 0;
        int start = 0;
        for (int i = 0; i < column; i++) {
            float exact = share + rest;
            start += (int) exact;
            rest = exact - (int) exact;
        }
        return start / 64f;
    }

    /** Width of a thin line or border in pixels. */
    final float hairline() {
        return Box.borderPixels(density, 1);
    }

    /* ----------------------------------------------------------------------------- layout */

    /** Places the panel in the window, and all its parts. */
    final void placeInWindow(float x, float y, float width, float height) {
        left = x;
        top = y;
        this.width = width;
        this.height = height;
        layout(Math.round(x), Math.round(y), Math.round(x + width), Math.round(y + height));
        if (picture != null) picture.outdate(); // Android does not tell if a part has been hidden.
        if (isReady()) arrange();
    }

    /** Places a part, measured from the exact corner of this panel. */
    final void place(View part, float x, float y, float width, float height) {
        if (part instanceof Control) {
            ((Control) part).setExactBounds(exactX(x) - snapX(x), exactY(y) - snapY(y), width, height);
        }
        if (part instanceof Panel) {
            Panel panel = (Panel) part;
            panel.left = left + x;
            panel.top = top + y;
            panel.width = width;
            panel.height = height;
        }
        part.layout(snapX(x), snapY(y), snapX(x + width), snapY(y + height));
        if (part instanceof Panel && ((Panel) part).isReady()) ((Panel) part).arrange();
    }

    /**
     * Places a part by its distance from the side where the lines begin.
     *
     * @param mirrored whether that is the right side
     */
    final void placeFromStart(View part, boolean mirrored, float start, float y, float width, float height) {
        place(part, leftEdge(mirrored, start, width), y, width, height);
    }

    /** The left edge of something with the given distance from the side where the lines begin. */
    final float leftEdge(boolean mirrored, float start, float width) {
        return mirrored ? this.width - start - width : start;
    }

    private int snapX(float x) {
        return Math.round(left + x) - Math.round(left);
    }

    private int snapY(float y) {
        return Math.round(top + y) - Math.round(top);
    }

    /** Where an exact position lies in the coordinates of this view, whose corner is a whole pixel. */
    final float exactX(float x) {
        return x + left - Math.round(left);
    }

    final float exactY(float y) {
        return y + top - Math.round(top);
    }

    /** Exact position of the right edge in the window. */
    final float windowRight() {
        return left + width;
    }

    /** Exact position of the top edge in the window. */
    final float windowTop() {
        return top;
    }

    final float width() {
        return width;
    }

    final float height() {
        return height;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        // Android skips this when the size stays the same; the parts are placed together with the panel instead.
    }

    /** Whether everything is known that is needed to arrange and paint the panel. */
    boolean isReady() {
        return true;
    }

    /** Places all parts within the exact size of the panel. */
    abstract void arrange();

    /* --------------------------------------------------------------------------- painting */

    /**
     * Keeps the finished picture as a texture, so that motion elsewhere does not cause repainting. Parts may only be
     * hidden together with a new layout.
     */
    final void keepAsTexture() {
        if (Textures.areSharp()) Textures.keepPictureOf(this);
        else picture = new KeptPicture(this, super::draw);
    }

    @Override
    public void draw(Canvas canvas) {
        if (picture != null && canvas.isHardwareAccelerated()) picture.draw(canvas);
        else super.draw(canvas);
    }

    @Override
    public void invalidate() {
        if (picture != null) picture.outdate();
        super.invalidate();
    }

    @Override
    public void onDescendantInvalidated(View child, View target) {
        super.onDescendantInvalidated(child, target);
        if (picture == null) return;
        picture.outdate(target, px(SHADOW_REACH));
        super.invalidate();
    }

    @Override
    protected final void onDraw(Canvas canvas) {
        if (!isReady()) return;
        canvas.save(); // The parts are drawn on the same canvas afterwards.
        paint(canvas);
        canvas.restore();
    }

    /** Paints what lies behind the parts. */
    void paint(Canvas canvas) {
        // Many panels only consist of their parts.
    }

    final void drawBox(Canvas canvas, Box box, float x, float y, float width, float height) {
        box.draw(canvas, snapX(x), snapY(y), snapX(x + width), snapY(y + height));
    }

    /** The pixels covered by an area. */
    final RectF snapped(float x, float y, float width, float height) {
        rect.set(snapX(x), snapY(y), snapX(x + width), snapY(y + height));
        return rect;
    }

    /** Moves the origin to the exact corner of the panel, for text and icons. */
    final void moveToExactCorner(Canvas canvas) {
        canvas.translate(exactX(0), exactY(0));
    }

    /* ------------------------------------------------------------------------------ touch */

    /** Whether touches between the controls are meant for what lies below the panel. */
    boolean letsTouchesThrough() {
        return false;
    }

    @Override
    public boolean hidesBackground(RectF area) {
        return !letsTouchesThrough() && new RectF(0, 0, getWidth(), getHeight()).contains(area);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return !letsTouchesThrough();
    }
}
