package com.model90.metronome.ui;

import android.view.View;
import android.view.ViewGroup;

/**
 * What the eye rests on in a scrolled page: the first landmark in view. If the page is laid out anew, whatever stands
 * above it can take more or fewer lines than before. The page then has to be scrolled as far as the landmark has moved.
 */
final class ReadingPosition {

    private final ViewGroup page;
    private final int top;
    private final int bottom;

    /** Null if nothing suitable is in view. */
    private View landmark;
    private int piece;
    private int formerHeight;

    /**
     * @param page   to which the height of a landmark refers
     * @param top    upper end of the part of the page that can be seen, in pixels
     * @param bottom its lower end
     */
    ReadingPosition(ViewGroup page, int top, int bottom) {
        this.page = page;
        this.top = top;
        this.bottom = bottom;
        if (findIn(page, 0)) formerHeight = height();
    }

    /** @param start height at which the group begins on the page */
    private boolean findIn(ViewGroup group, int start) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            int childStart = start + child.getTop();
            boolean isInView = childStart < bottom && childStart + child.getHeight() > top;
            if (!isInView || child.getVisibility() != View.VISIBLE) continue;
            if (child instanceof Landmark) {
                landmark = child;
                piece = ((Landmark) child).pieceBelow(top - childStart);
                return true;
            }
            // What lies in an area that is scrolled on its own does not move with the page.
            boolean goesDeeper = child instanceof ViewGroup && !(child instanceof ScrollArea);
            if (goesDeeper && findIn((ViewGroup) child, childStart)) return true;
        }
        return false;
    }

    private int height() {
        float height = ((Landmark) landmark).topOf(piece);
        for (View view = landmark; view != page; view = (View) view.getParent()) height += view.getTop();
        return Math.round(height);
    }

    /** How far the landmark has moved down since this position was taken, in pixels. */
    int movement() {
        return landmark != null ? height() - formerHeight : 0;
    }
}
