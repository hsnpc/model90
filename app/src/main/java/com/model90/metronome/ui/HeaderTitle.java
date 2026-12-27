package com.model90.metronome.ui;

import android.graphics.Canvas;

import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** The title in a header. An explanation can follow it, or stand below it if there is not enough room for both. */
final class HeaderTitle {

    // Sizes in dp
    private static final float GAP = 8;
    private static final float SUBTITLE_SIZE = 11.5f;

    private final Label title;
    private final float gap;
    private final TextStyle subtitleStyle;
    private String subtitle = "";

    HeaderTitle(float density) {
        title = new Label(density, Label.Kind.TITLE, 700, 14);
        gap = GAP * density;
        subtitleStyle = TextStyle.sans(500, SUBTITLE_SIZE * density);
    }

    void setText(String text, boolean rightToLeft) {
        title.setText(text, rightToLeft);
    }

    void setSubtitle(String text, int ink) {
        subtitle = text;
        subtitleStyle.color(ink);
    }

    /** Finds a size at which the title fits into the room. */
    void fit(float room) {
        title.fit(room);
    }

    /** Width of everything on one line in pixels. */
    float naturalWidth() {
        return subtitle.isEmpty() ? title.naturalWidth() : title.naturalWidth() + gap + subtitleStyle.width(subtitle);
    }

    private boolean isOnOneLine(float room) {
        return naturalWidth() <= room;
    }

    private Paragraph subtitleIn(float room) {
        return new Paragraph(subtitleStyle, subtitle, room, Breaks.ANYWHERE);
    }

    /** Distance from the top to the baseline that both parts share on one line. */
    private float baseline(float room) {
        return Math.max(title.baseline(room), subtitleStyle.ascent(subtitle));
    }

    float height(float room) {
        if (subtitle.isEmpty()) return title.height(room);
        if (!isOnOneLine(room)) return title.height(room) + gap + subtitleIn(room).height();
        float belowTitle = title.height(room) - title.baseline(room);
        float belowSubtitle = subtitleStyle.lineHeight(subtitle) - subtitleStyle.ascent(subtitle);
        return baseline(room) + Math.max(belowTitle, belowSubtitle);
    }

    /** Draws everything into a room that starts at {@code left}, or ends on the other side for {@link Anchor#END}. */
    void draw(Canvas canvas, float left, float top, float room, Anchor anchor, int ink) {
        if (subtitle.isEmpty()) {
            title.drawWithin(canvas, left, top, room, anchor, ink);
            return;
        }
        float side = anchor == Anchor.END ? left + room : left;
        subtitleStyle.anchor(anchor);
        if (isOnOneLine(room)) {
            float baseline = baseline(room);
            title.drawWithin(canvas, left, top + baseline - title.baseline(room), room, anchor, ink);
            float distance = title.naturalWidth() + gap;
            float start = anchor == Anchor.END ? side - distance : side + distance;
            subtitleStyle.draw(canvas, subtitle, start, top + baseline);
        } else {
            title.drawWithin(canvas, left, top, room, anchor, ink);
            subtitleIn(room).draw(canvas, side, top + title.height(room) + gap);
        }
    }
}
