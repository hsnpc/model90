package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;
import android.widget.OverScroller;

import com.model90.metronome.touch.Tap;

/**
 * A window onto a part that can be larger than it. A finger can drag and fling the part, a mouse moves it with the
 * wheel. Only some of these areas have a scroll bar.
 */
@SuppressLint("ViewConstructor")
final class ScrollArea extends Panel {

    /** How far a tap on the scroll bar goes, relative to the height that is in view, and how long that takes. */
    private static final float TURN = 0.875f;
    /** How far an arrow key goes, in dp. */
    private static final float LINE = 40;
    private static final int TURN_MS = 120;

    private final Block content;
    private final OverScroller scroller;
    private final int touchSlop;
    private final int slowestFling;
    private final int fastestFling;
    private final float wheelStep;
    private boolean movesSideways = true;
    /** Null if there is none. It is only there while the content does not fit. */
    private ScrollBar bar;
    /** In whole pixels, taken from the width of the content. */
    private int barWidth;
    private boolean barAtLeft;
    private int rangeX;
    private int rangeY;
    /** Height for which the content has been arranged last. */
    private int arrangedHeight;

    // The current drag
    private VelocityTracker velocity;
    private boolean dragging;
    private float lastX;
    private float lastY;

    ScrollArea(Context context, Block content) {
        super(context);
        this.content = content;
        scroller = new OverScroller(context);
        ViewConfiguration configuration = ViewConfiguration.get(context);
        touchSlop = configuration.getScaledTouchSlop();
        slowestFling = configuration.getScaledMinimumFlingVelocity();
        fastestFling = configuration.getScaledMaximumFlingVelocity();
        wheelStep = configuration.getScaledVerticalScrollFactor();
        addView(content.view());
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES); // So that screen readers can scroll on.
    }

    /** Lets screen readers know that parts are out of sight. Android looks at the view around for that. */
    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ((ViewGroup) getParent()).setClipChildren(true);
    }

    /** Cuts off what is too wide, instead of letting it be dragged into view. */
    ScrollArea onlyUpAndDown() {
        movesSideways = false;
        return this;
    }

    /**
     * Adds a scroll bar.
     *
     * @param width  in dp
     * @param atLeft whether it stands at the left edge, as in languages written from right to left
     */
    ScrollArea withBar(float width, int color, boolean atLeft) {
        bar = new ScrollBar(getContext(), new ScrollBar.Page() {
            @Override
            public void dragTo(int position) {
                scroller.abortAnimation();
                scrollDownTo(position);
            }

            @Override
            public void turn(boolean forward) {
                glide(forward ? page() : -page());
            }
        });
        barWidth = (int) px(width);
        addView(bar);
        setBarStyle(color, atLeft);
        return this;
    }

    /** Changes nothing if there is no scroll bar. */
    void setBarStyle(int color, boolean atLeft) {
        if (bar == null) return;
        bar.setColor(color);
        barAtLeft = atLeft;
    }

    void scrollToStart() {
        scroller.abortAnimation();
        scrollTo(0, 0);
    }

    /** How far the content is scrolled down, in dp. */
    float position() {
        return getScrollY() / density;
    }

    /** Scrolls down to a position in dp. If the content is not that high, the next layout corrects it. */
    void setPosition(float position) {
        scrollToStart();
        scrollTo(0, Math.round(px(position)));
    }

    /** Scrolls just as far as it takes to show a part of the content. */
    void reveal(View part) {
        Rect area = new Rect(0, 0, part.getWidth(), part.getHeight());
        offsetDescendantRectToMyCoords(part, area);
        moveTo(getScrollX(), Math.min(area.top, Math.max(getScrollY(), Math.round(area.bottom - height()))));
    }

    /** Whoever comes back finds the part where it was left, even if it was still moving. */
    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (!isVisible) scroller.abortAnimation();
    }

    /* ----------------------------------------------------------------------------- layout */

    /** Height of the whole content if it has the given width. */
    float contentHeightAt(float width) {
        return content.heightAt(width);
    }

    /** Width of the content in an area of this size. If it does not fit, the scroll bar takes some of the width. */
    float contentWidthIn(float width, float height) {
        boolean needsBar = bar != null && Math.round(content.heightAt(width) - height) > 0;
        return needsBar ? width - barWidth : width;
    }

    @Override
    void arrange() {
        // A page that is not scrolled goes on beginning at its top.
        ReadingPosition position = rangeY > 0 && getScrollY() > 0
            ? new ReadingPosition(this, getScrollY(), getScrollY() + arrangedHeight) : null;
        float width = contentWidthIn(width(), height());
        float contentHeight = content.heightAt(width);
        boolean barShown = width < width();
        place(content.view(), barShown && barAtLeft ? barWidth : 0, 0, content.widthAt(width), contentHeight);
        rangeX = movesSideways ? Math.max(0, rightEdge(content.view()) - getWidth()) : 0;
        rangeY = Math.max(0, Math.round(contentHeight - height()));
        arrangedHeight = getHeight();
        if (bar != null) {
            bar.setVisibility(barShown ? VISIBLE : INVISIBLE);
            int left = barAtLeft ? 0 : getWidth() - barWidth;
            bar.layout(left, 0, left + barWidth, getHeight());
            showPosition();
        }
        moveTo(getScrollX(), getScrollY() + (position != null ? position.movement() : 0));
    }

    /** The bar stays in place while the content moves. */
    private void showPosition() {
        bar.setTranslationX(getScrollX());
        bar.setTranslationY(getScrollY());
        bar.show(getScrollY(), rangeY);
    }

    @Override
    protected void onScrollChanged(int x, int y, int formerX, int formerY) {
        super.onScrollChanged(x, y, formerX, formerY);
        if (bar != null) showPosition();
    }

    /** The right edge of a part within itself, or of whatever sticks out of it. */
    private static int rightEdge(View part) {
        int edge = part.getWidth();
        if (!(part instanceof Panel)) return edge;
        Panel panel = (Panel) part;
        for (int i = 0; i < panel.getChildCount(); i++) {
            View child = panel.getChildAt(i);
            if (child.getVisibility() == VISIBLE) edge = Math.max(edge, child.getLeft() + rightEdge(child));
        }
        return edge;
    }

    private void moveTo(int x, int y) {
        scrollTo(Math.max(0, Math.min(rangeX, x)), Math.max(0, Math.min(rangeY, y)));
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        canvas.save();
        canvas.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
        super.dispatchDraw(canvas);
        canvas.restore();
    }

    @Override
    public boolean cutsOffParts() {
        return true;
    }

    /* ----------------------------------------------------------- keyboard and screen readers */

    /** Distance to the next page. */
    private int page() {
        return Math.round(TURN * getHeight());
    }

    /** Scrolls a little further than to where the content is already on its way. */
    private void glide(int distance) {
        int start = scroller.isFinished() ? getScrollY() : scroller.getFinalY();
        int target = Math.max(0, Math.min(rangeY, start + distance));
        scroller.startScroll(getScrollX(), getScrollY(), 0, target - getScrollY(), TURN_MS);
        postInvalidateOnAnimation();
    }

    /**
     * Scrolls with a key of an attached keyboard. The arrow keys lead from one control to the next if there are any.
     *
     * @return whether the key has a meaning here
     */
    boolean onKey(int keyCode) {
        boolean arrow = keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN;
        if (rangeY == 0 || arrow && !getFocusables(FOCUS_FORWARD).isEmpty()) return false;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                glide(-Math.round(px(LINE)));
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                glide(Math.round(px(LINE)));
                return true;
            case KeyEvent.KEYCODE_PAGE_UP:
                glide(-page());
                return true;
            case KeyEvent.KEYCODE_PAGE_DOWN:
                glide(page());
                return true;
            case KeyEvent.KEYCODE_MOVE_HOME:
                glide(-rangeY);
                return true;
            case KeyEvent.KEYCODE_MOVE_END:
                glide(rangeY);
                return true;
            default:
                return false;
        }
    }

    /** Brings a part into view that the keyboard has reached. */
    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        reveal(focused);
    }

    /** Brings a part into view that a screen reader has reached. */
    @Override
    public boolean requestChildRectangleOnScreen(View child, Rect rectangle, boolean immediate) {
        int top = child.getTop() + rectangle.top;
        int bottom = child.getTop() + rectangle.bottom;
        return scrollDownTo(Math.min(top, Math.max(getScrollY(), bottom - getHeight())));
    }

    /** @return whether that changes anything */
    private boolean scrollDownTo(int y) {
        int before = getScrollY();
        moveTo(getScrollX(), y);
        return getScrollY() != before;
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.ScrollView";
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setScrollable(rangeY > 0);
        if (getScrollY() < rangeY) {
            info.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD);
            info.addAction(AccessibilityAction.ACTION_SCROLL_DOWN);
        }
        if (getScrollY() > 0) {
            info.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD);
            info.addAction(AccessibilityAction.ACTION_SCROLL_UP);
        }
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        boolean down = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
            || action == android.R.id.accessibilityActionScrollDown;
        boolean up = action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            || action == android.R.id.accessibilityActionScrollUp;
        if (!down && !up) return super.performAccessibilityAction(action, arguments);
        return scrollDownTo(getScrollY() + (down ? getHeight() : -getHeight()));
    }

    /* ------------------------------------------------------------------------------ touch */

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (rangeX == 0 && rangeY == 0 || isMouse(event)) return false;
        follow(event);
        return dragging;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isMouse(event)) follow(event);
        return true;
    }

    private static boolean isMouse(MotionEvent event) {
        return Tap.isMouse(event);
    }

    private void follow(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Touching a page in motion only stops it.
                dragging = !scroller.isFinished();
                scroller.abortAnimation();
                lastX = event.getX();
                lastY = event.getY();
                if (velocity == null) velocity = VelocityTracker.obtain();
                velocity.clear();
                velocity.addMovement(event);
                break;
            case MotionEvent.ACTION_MOVE:
                if (velocity == null) break;
                velocity.addMovement(event);
                if (setsOffSideways(event)) endDrag();
                else drag(event.getX(), event.getY());
                break;
            case MotionEvent.ACTION_POINTER_UP:
                // The first of the remaining fingers goes on with the drag.
                int next = event.getActionIndex() == 0 ? 1 : 0;
                lastX = event.getX(next);
                lastY = event.getY(next);
                break;
            case MotionEvent.ACTION_UP:
                if (dragging && velocity != null) {
                    velocity.addMovement(event); // It tells whether the finger has come to rest before.
                    fling();
                }
                endDrag();
                break;
            case MotionEvent.ACTION_CANCEL:
                endDrag();
                break;
            default:
                break;
        }
    }

    /** A page that only moves up and down ignores a finger that starts sideways, whatever it does later. */
    private boolean setsOffSideways(MotionEvent event) {
        if (movesSideways || dragging) return false;
        float dx = Math.abs(event.getX() - lastX);
        float dy = Math.abs(event.getY() - lastY);
        return dx > dy && Math.hypot(dx, dy) > touchSlop;
    }

    private void drag(float x, float y) {
        float dx = rangeX > 0 ? lastX - x : 0;
        float dy = rangeY > 0 ? lastY - y : 0;
        if (!dragging) {
            if (Math.abs(dx) <= touchSlop && Math.abs(dy) <= touchSlop) return;
            dragging = true;
            getParent().requestDisallowInterceptTouchEvent(true);
            // The page starts to move only where the finger has left the tolerance for taps.
            dx = beyondSlop(dx);
            dy = beyondSlop(dy);
        }
        int stepX = Math.round(dx);
        int stepY = Math.round(dy);
        moveTo(getScrollX() + stepX, getScrollY() + stepY);
        // What is left of a pixel counts for the next movement.
        lastX = x + dx - stepX;
        lastY = y + dy - stepY;
    }

    private float beyondSlop(float distance) {
        return Math.signum(distance) * Math.max(0, Math.abs(distance) - touchSlop);
    }

    private void fling() {
        velocity.computeCurrentVelocity(1000, fastestFling);
        float x = velocity.getXVelocity();
        float y = velocity.getYVelocity();
        if (Math.max(Math.abs(x), Math.abs(y)) < slowestFling) return;
        scroller.fling(getScrollX(), getScrollY(), -Math.round(x), -Math.round(y), 0, rangeX, 0, rangeY);
        postInvalidateOnAnimation();
    }

    private void endDrag() {
        dragging = false;
        if (velocity == null) return;
        velocity.recycle();
        velocity = null;
    }

    /** The wheel of a mouse. */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_SCROLL) return super.onGenericMotionEvent(event);
        float notches = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
        moveTo(getScrollX(), getScrollY() - Math.round(notches * wheelStep));
        return true;
    }

    @Override
    public void computeScroll() {
        if (!scroller.computeScrollOffset()) return;
        scrollTo(scroller.getCurrX(), scroller.getCurrY());
        postInvalidateOnAnimation();
    }
}
