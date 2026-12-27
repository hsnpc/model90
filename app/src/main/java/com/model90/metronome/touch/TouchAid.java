package com.model90.metronome.touch;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.MotionEvent.PointerCoords;
import android.view.MotionEvent.PointerProperties;
import android.view.View;
import android.view.ViewGroup;

/**
 * Helps fingers to hit small controls. As in a browser, a touch goes to the control that matches the area under
 * the finger best, even if the middle of the finger has just missed it. Only the first finger is helped.
 *
 * <p>Near the edge at which a page is cut off that can be a control beyond the edge. Only a tap goes there; a finger
 * that is dragged scrolls the page.
 */
public final class TouchAid {

    /** A view that has more to say about touches than whether it is clickable. All areas are in its coordinates. */
    public interface Touchable {

        /** Whether the view takes touches although it is not clickable in the sense of Android. */
        default boolean takesTouches() {
            return false;
        }

        /** Whether a finger with its middle at this point means the view, whatever else is near it. */
        default boolean claims(float x, float y) {
            return false;
        }

        /** An area that draws touches to itself and does nothing with them, like the name of a setting, or null. */
        default RectF decoy() {
            return null;
        }

        /** Whether everything that reaches beyond the view is cut off. */
        default boolean cutsOffParts() {
            return false;
        }

        /** Whether something in front of all parts of the view covers the given area. */
        default boolean hidesParts(RectF area) {
            return false;
        }

        /** Whether the view covers the given area, so that nothing behind it can be meant. */
        default boolean hidesBackground(RectF area) {
            return false;
        }
    }

    private static final Touchable PLAIN = new Touchable() {
    };

    // Size of the area under the finger in dp
    private static final float LEAST_SIZE = 20;
    private static final float LARGEST_SIZE = 32;
    /** Scores that differ by less are equal. */
    private static final float SAME_SCORE = 1e-4f;

    private final float density;
    private final Tap tap;

    /** Whether the present touch comes from another button of a mouse than the main one. */
    private boolean ignored;
    /** Id of the finger that has begun the touch, as long as it is on the screen. */
    private int firstFinger;

    // The touch that has just begun, in the coordinates of the root
    private final PointF finger = new PointF();
    private final PointF aim = new PointF();
    private final RectF area = new RectF();
    private float bestScore;
    /** Whether the finger is on a page and its aim beyond the edge of the page. */
    private boolean beyondEdge;

    public TouchAid(Context context) {
        density = context.getResources().getDisplayMetrics().density;
        tap = new Tap(context);
    }

    /**
     * Passes an event on, moved onto the control that the touch is meant for. Has to see all events of a touch.
     *
     * @param views handles the event
     */
    public boolean dispatch(ViewGroup root, MotionEvent event, Tap.Handler views) {
        Fingers.follow(event);
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            int otherButtons = MotionEvent.BUTTON_SECONDARY | MotionEvent.BUTTON_TERTIARY;
            ignored = (event.getButtonState() & otherButtons) != 0;
            firstFinger = event.getPointerId(0);
            findAim(root, event);
            tap.begin(event);
        } else {
            tap.follow(event);
        }
        if (ignored) return true;
        if (beyondEdge) {
            boolean isTap = event.getActionMasked() == MotionEvent.ACTION_UP && tap.isPossible();
            return isTap ? repeatTap(event, views) : views.onTouchEvent(event);
        }
        boolean used = dispatchToAim(event, views);
        boolean leaves = event.getActionMasked() == MotionEvent.ACTION_POINTER_UP;
        if (leaves && event.getPointerId(event.getActionIndex()) == firstFinger) {
            firstFinger = MotionEvent.INVALID_POINTER_ID; // The next finger can get the same id.
        }
        return used;
    }

    private boolean dispatchToAim(MotionEvent event, Tap.Handler views) {
        float dx = aim.x - finger.x;
        float dy = aim.y - finger.y;
        if (dx == 0 && dy == 0 || event.findPointerIndex(firstFinger) < 0) return views.onTouchEvent(event);
        if (event.getPointerCount() > 1) {
            MotionEvent moved = withFirstFingerMoved(event, dx, dy);
            boolean used = views.onTouchEvent(moved);
            moved.recycle();
            return used;
        }
        event.offsetLocation(dx, dy);
        boolean used = views.onTouchEvent(event);
        event.offsetLocation(-dx, -dy);
        return used;
    }

    private MotionEvent withFirstFingerMoved(MotionEvent event, float dx, float dy) {
        int count = event.getPointerCount();
        PointerProperties[] fingers = new PointerProperties[count];
        PointerCoords[] places = new PointerCoords[count];
        for (int i = 0; i < count; i++) {
            fingers[i] = new PointerProperties();
            event.getPointerProperties(i, fingers[i]);
            places[i] = new PointerCoords();
            event.getPointerCoords(i, places[i]);
            if (fingers[i].id != firstFinger) continue;
            places[i].x += dx;
            places[i].y += dy;
        }
        return MotionEvent.obtain(event.getDownTime(), event.getEventTime(), event.getAction(), count, fingers, places,
            event.getMetaState(), event.getButtonState(), event.getXPrecision(), event.getYPrecision(),
            event.getDeviceId(), event.getEdgeFlags(), event.getSource(), event.getFlags());
    }

    /** Takes a tap back from the page and repeats it where it was meant for. */
    private boolean repeatTap(MotionEvent end, Tap.Handler views) {
        end.setAction(MotionEvent.ACTION_CANCEL);
        views.onTouchEvent(end);
        end.setAction(MotionEvent.ACTION_DOWN);
        dispatchToAim(end, views);
        end.setAction(MotionEvent.ACTION_UP);
        return dispatchToAim(end, views);
    }

    private void findAim(ViewGroup root, MotionEvent down) {
        finger.set(down.getX(), down.getY());
        aim.set(finger);
        beyondEdge = false;
        bestScore = Float.MAX_VALUE;
        if (!Tap.isMouse(down) && down.getToolType(0) != MotionEvent.TOOL_TYPE_STYLUS) {
            float half = Math.max(LEAST_SIZE, Math.min(LARGEST_SIZE, down.getTouchMajor() / density)) * density / 2;
            area.set(finger.x - half, finger.y - half, finger.x + half, finger.y + half);
            searchParts(root, new Matrix(), new RectF(0, 0, root.getWidth(), root.getHeight()));
        }
    }

    private boolean searchParts(ViewGroup group, Matrix place, RectF visible) {
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            if (search(group.getChildAt(i), place, visible)) return true;
        }
        return false;
    }

    /**
     * Looks at a view and everything on it, from the front to the back.
     *
     * @param parentPlace from the coordinates of the parent to those of the root
     * @param visible     the area of the root in which the view can be seen
     * @return whether nothing further behind can be meant any more
     */
    private boolean search(View view, Matrix parentPlace, RectF visible) {
        if (view.getVisibility() != View.VISIBLE) return false;
        Matrix place = new Matrix(parentPlace);
        place.preTranslate(view.getLeft(), view.getTop());
        place.preConcat(view.getMatrix());
        RectF bounds = map(place, new RectF(0, 0, view.getWidth(), view.getHeight()));
        Matrix back = new Matrix();
        place.invert(back);
        RectF areaOnView = map(back, area);
        Touchable touchable = view instanceof Touchable ? (Touchable) view : PLAIN;
        if (visible.contains(finger.x, finger.y) && touchable.claims(areaOnView.centerX(), areaOnView.centerY())) {
            aim.set(finger);
            beyondEdge = false;
            return true;
        }

        if (view instanceof ViewGroup && !touchable.hidesParts(areaOnView)) {
            RectF window = new RectF(visible);
            if (touchable.cutsOffParts() && !window.intersect(bounds)) window.setEmpty();
            Matrix inside = new Matrix(place);
            inside.preTranslate(-view.getScrollX(), -view.getScrollY());
            if (searchParts((ViewGroup) view, inside, window)) return true;
        }
        if (view.isClickable() || touchable.takesTouches()) consider(bounds, visible, true);
        RectF decoy = touchable.decoy();
        if (decoy != null) consider(map(place, decoy), visible, false);
        return visible.contains(area) && touchable.hidesBackground(areaOnView);
    }

    private static RectF map(Matrix matrix, RectF rect) {
        RectF mapped = new RectF();
        matrix.mapRect(mapped, rect);
        return mapped;
    }

    /**
     * Remembers a control if it is nearer to the finger and lies more fully below it than all others so far. Where a
     * page is cut off, the hidden controls count like the others: a touch beside the page is not meant for those that
     * can still be seen.
     *
     * @param reacts false for an area that takes touches without using them
     */
    private void consider(RectF control, RectF visible, boolean reacts) {
        RectF covered = new RectF(control);
        if (!RectF.intersects(visible, area) || !covered.intersect(area)) return;
        float dx = Math.max(0, Math.max(control.left - finger.x, finger.x - control.right));
        float dy = Math.max(0, Math.max(control.top - finger.y, finger.y - control.bottom));
        float size = area.width();
        float distance = (dx * dx + dy * dy) / (size * size / 2);
        float possible = Math.min(size, control.width()) * Math.min(size, control.height());
        float score = distance + 1 - covered.width() * covered.height() / possible;
        if (score > bestScore - SAME_SCORE) return;
        bestScore = score;
        if (!reacts || control.contains(finger.x, finger.y)) aim.set(finger);
        else aim.set(covered.centerX(), covered.centerY());
        beyondEdge = visible.contains(finger.x, finger.y) && !visible.contains(aim.x, aim.y);
    }
}
