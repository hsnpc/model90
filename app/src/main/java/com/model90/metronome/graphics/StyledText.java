package com.model90.metronome.graphics;

import android.graphics.Canvas;

import com.model90.metronome.graphics.TextStyle.Anchor;

import java.text.Bidi;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A text whose parts can differ in style. If the language is written from right to left, the words and numbers that
 * run the other way are put into order line by line. Positions count the characters of the whole text.
 */
public final class StyledText {

    // Invisible characters around a part that has a direction of its own
    private static final char LEFT_TO_RIGHT_ISOLATE = '\u2066';
    private static final char RIGHT_TO_LEFT_ISOLATE = '\u2067';
    private static final char END_OF_ISOLATE = '\u2069';

    private static final String STRONG = "<strong>";
    private static final String STRONG_END = "</strong>";
    /** A part that is written from left to right and stays on one line. */
    private static final String ISOLATED = "<bdi>";
    private static final String ISOLATED_END = "</bdi>";

    /** A stretch of the text with one style. */
    private static class Part {
        final int start;
        final int end;
        final TextStyle style;

        Part(int start, int end, TextStyle style) {
            this.start = start;
            this.end = end;
            this.style = style;
        }
    }

    /** A stretch with one style and one direction. The parity of its level stands for the direction. */
    private static final class Run extends Part {
        final byte level;

        Run(int start, int end, TextStyle style, byte level) {
            super(start, end, style);
            this.level = level;
        }

        boolean isRightToLeft() {
            return level % 2 == 1;
        }

        float width(String text) {
            return style.width(text, start, end, isRightToLeft());
        }
    }

    private final StringBuilder text = new StringBuilder();
    private final List<Part> parts = new ArrayList<>();
    /** Start and end of the parts that stay on one line. */
    private final List<int[]> unbroken = new ArrayList<>();
    private final boolean rightToLeft;
    /** Whether there is nothing but one part in a single style, whose direction follows from its first letter. */
    private final boolean plain;
    /** The runs of the whole text, null until they are needed. */
    private List<Run> runs;

    /** A text in a single style. */
    public StyledText(TextStyle style, String text) {
        plain = true;
        rightToLeft = false;
        append(style, text);
    }

    /**
     * An empty text, to which parts can be added.
     *
     * @param rightToLeft direction of the language
     */
    public StyledText(boolean rightToLeft) {
        plain = false;
        this.rightToLeft = rightToLeft;
    }

    private void append(TextStyle style, String part) {
        int start = text.length();
        text.append(part);
        parts.add(new Part(start, text.length(), style));
        runs = null;
    }

    public StyledText add(TextStyle style, String part) {
        append(style, part);
        return this;
    }

    /** Adds a part that has a direction of its own and does not affect the order of what surrounds it. */
    public StyledText addIsolated(TextStyle style, String part, boolean rightToLeft) {
        text.append(rightToLeft ? RIGHT_TO_LEFT_ISOLATE : LEFT_TO_RIGHT_ISOLATE);
        append(style, part);
        text.append(END_OF_ISOLATE);
        return this;
    }

    /**
     * Adds a text that marks emphasized parts with {@code <strong>} and parts with a direction of their own with
     * {@code <bdi>}.
     */
    public StyledText addMarkup(TextStyle regular, TextStyle strong, String markup) {
        String rest = markup.replace("&amp;", "&");
        TextStyle style = regular;
        int isolateStart = 0;
        while (true) {
            int tag = rest.indexOf('<');
            if (tag < 0) return add(style, rest);
            add(style, rest.substring(0, tag));
            rest = rest.substring(tag);
            if (rest.startsWith(STRONG)) {
                style = strong;
            } else if (rest.startsWith(STRONG_END)) {
                style = regular;
            } else if (rest.startsWith(ISOLATED)) {
                isolateStart = text.length();
                text.append(LEFT_TO_RIGHT_ISOLATE);
            } else if (rest.startsWith(ISOLATED_END)) {
                text.append(END_OF_ISOLATE);
                unbroken.add(new int[]{isolateStart, text.length()});
            }
            rest = rest.substring(rest.indexOf('>') + 1);
        }
    }

    /** The text as it is read. */
    @Override
    public String toString() {
        return text.toString();
    }

    /* -------------------------------------------------------------------- for the paragraph */

    /** The style that the height of the lines depends on. */
    TextStyle mainStyle() {
        return parts.get(0).style;
    }

    int partCount() {
        return parts.size();
    }

    int startOf(int part) {
        return parts.get(part).start;
    }

    int endOf(int part) {
        return parts.get(part).end;
    }

    /** Whether a line may end at a position at which the script would allow it. */
    boolean mayBreakAt(int position) {
        for (int[] range : unbroken) {
            if (position > range[0] && position < range[1]) return false;
        }
        return true;
    }

    /** Width of the whole text on one line. */
    public float width() {
        return width(0, text.length());
    }

    float width(int start, int end) {
        if (plain) return mainStyle().width(text.substring(start, end));
        String whole = text.toString();
        float width = 0;
        for (Run run : runsBetween(start, end)) width += run.width(whole);
        return width;
    }

    /** Distance from the top of a line to its baseline if the line is as high as its letters. */
    float ascent(int start, int end) {
        if (plain) return mainStyle().ascent(text.substring(start, end));
        float ascent = 0;
        for (Run run : runsBetween(start, end)) {
            ascent = Math.max(ascent, run.style.ascent(text.substring(run.start, run.end)));
        }
        return ascent;
    }

    /** Height of a line that is as high as its letters. */
    float lineHeight(int start, int end) {
        if (plain) return mainStyle().lineHeight(text.substring(start, end));
        float descent = 0;
        for (Run run : runsBetween(start, end)) {
            String letters = text.substring(run.start, run.end);
            descent = Math.max(descent, run.style.lineHeight(letters) - run.style.ascent(letters));
        }
        return ascent(start, end) + descent;
    }

    /** Draws a line; {@code x} is its start, middle or end as set in the main style. */
    void draw(Canvas canvas, int start, int end, float x, float baseline) {
        TextStyle main = mainStyle();
        if (plain) {
            main.draw(canvas, text.substring(start, end), x, baseline);
            return;
        }
        String whole = text.toString();
        float left = x;
        if (main.anchor() != Anchor.START) left -= width(start, end) / (main.anchor() == Anchor.MIDDLE ? 2 : 1);
        for (Run run : inOrder(runsBetween(start, end))) {
            run.style.draw(canvas, whole, run.start, run.end, run.isRightToLeft(), left, baseline);
            left += run.width(whole);
        }
    }

    /* -------------------------------------------------------------------------- directions */

    private List<Run> runs() {
        if (runs == null) {
            runs = new ArrayList<>();
            Bidi bidi = new Bidi(text.toString(),
                rightToLeft ? Bidi.DIRECTION_RIGHT_TO_LEFT : Bidi.DIRECTION_LEFT_TO_RIGHT);
            for (Part part : parts) {
                for (int start = part.start, end; start < part.end; start = end) {
                    int level = bidi.getLevelAt(start);
                    end = start + 1;
                    while (end < part.end && bidi.getLevelAt(end) == level) end++;
                    runs.add(new Run(start, end, part.style, (byte) level));
                }
            }
        }
        return runs;
    }

    /** The runs of a line, those at its ends cut off where the line begins and ends. */
    private List<Run> runsBetween(int start, int end) {
        List<Run> line = new ArrayList<>();
        for (Run run : runs()) {
            int from = Math.max(start, run.start);
            int to = Math.min(end, run.end);
            if (from < to) line.add(new Run(from, to, run.style, run.level));
        }
        return line;
    }

    /** Sorts the runs of a line as they stand on it from left to right. */
    private static List<Run> inOrder(List<Run> line) {
        byte[] levels = new byte[line.size()];
        for (int i = 0; i < levels.length; i++) levels[i] = line.get(i).level;
        Run[] sorted = line.toArray(new Run[0]);
        Bidi.reorderVisually(levels, 0, sorted, 0, sorted.length);
        return Arrays.asList(sorted);
    }
}
