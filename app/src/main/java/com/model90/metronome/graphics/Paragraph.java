package com.model90.metronome.graphics;

import android.graphics.Canvas;
import android.icu.lang.UCharacter;
import android.icu.lang.UProperty;
import android.icu.text.BreakIterator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A text broken into lines of limited width, by the rules of its script: after a space or hyphen, in some
 * scripts between any two letters, in others at the words of a dictionary.
 */
public final class Paragraph {

    /** Where lines may end. */
    public enum Breaks {
        /** Wherever the script allows it. A word that is wider than the line sticks out. */
        ANYWHERE,
        /** Not between letters or digits, even if the script would allow it. A word that is too wide sticks out. */
        BETWEEN_WORDS,
        /** The same, but a word that is wider than the line is split. */
        BETWEEN_WORDS_OR_SPLIT,
        /** Behind every character, for addresses. */
        EVERYWHERE
    }

    /** Tolerance for sums of letter widths, in pixels. */
    private static final float ROUNDING = 1 / 64f;
    /** Wide brackets, whose second half is empty. At the end of a line it does not need any room. */
    private static final String WIDE_BRACKETS = "）］｝」』】〕〉》";

    private final StyledText content;
    private final String text;
    /** Start and end of each line within the text. */
    private final List<int[]> lines = new ArrayList<>();
    /** 0 stands for the usual height, which depends on the letters of each line. */
    private float lineHeight;

    /** A text on a single line, however long it is. */
    public Paragraph(TextStyle style, String text) {
        this(new StyledText(style, text));
    }

    /** A text on a single line, however long it is. */
    public Paragraph(StyledText content) {
        this.content = content;
        text = content.toString();
        lines.add(new int[]{0, text.length()});
    }

    /** @param width room in pixels */
    public Paragraph(TextStyle style, String text, float width, Breaks breaks) {
        this(new StyledText(style, text), width, breaks);
    }

    /** @param width room in pixels */
    public Paragraph(StyledText content, float width, Breaks breaks) {
        this.content = content;
        text = content.toString();
        // Android takes a moment to learn how a language breaks lines, which adds up in the list of all languages.
        if (fits(0, text.length(), width)) addLine(0, text.length());
        else breakLines(width, breaks);
    }

    private void breakLines(float width, Breaks breaks) {
        int start = 0;
        int end = 0;
        for (int next : positions(text, content.mainStyle().locale(), breaks)) {
            if (!content.mayBreakAt(next)) continue;
            if (end > start && !fits(start, next, width)) {
                addLine(start, end);
                start = end;
            }
            if (breaks == Breaks.BETWEEN_WORDS_OR_SPLIT) start = splitWord(start, next, width);
            end = next;
        }
        addLine(start, text.length());
    }

    /** Adds a line without the spaces around it. */
    private void addLine(int start, int end) {
        lines.add(trimmed(text, start, end));
    }

    private static int[] trimmed(String text, int start, int end) {
        int from = start;
        int to = end;
        while (from < to && text.charAt(from) <= ' ') from++;
        while (to > from && text.charAt(to - 1) <= ' ') to--;
        return new int[]{from, to};
    }

    /** @param pixels distance of the lines, or 0 for the usual one of the font */
    public Paragraph lineHeight(float pixels) {
        lineHeight = pixels;
        return this;
    }

    /* --------------------------------------------------------------------------- breaking */

    /** Width of the widest piece of a text that stays in one line. */
    public static float widestWord(TextStyle style, String text, Breaks breaks) {
        return widestWord(new StyledText(style, text), breaks);
    }

    public static float widestWord(StyledText content, Breaks breaks) {
        String text = content.toString();
        float widest = 0;
        int start = 0;
        for (int end : positions(text, content.mainStyle().locale(), breaks)) {
            int[] word = trimmed(text, start, end);
            widest = Math.max(widest, content.width(word[0], word[1]));
            start = end;
        }
        return widest;
    }

    /** Positions where a line may end, the end of the text included. */
    private static List<Integer> positions(String text, Locale language, Breaks breaks) {
        List<Integer> positions = new ArrayList<>();
        BreakIterator iterator = breaks == Breaks.EVERYWHERE
            ? BreakIterator.getCharacterInstance(language) : BreakIterator.getLineInstance(language);
        iterator.setText(text);
        int allowed = iterator.next();
        for (int i = 1; i <= text.length(); i++) {
            boolean isAllowed = i == allowed;
            if (isAllowed) allowed = iterator.next();
            if (i == text.length() || isBreak(text, i, isAllowed, breaks)) positions.add(i);
        }
        return positions;
    }

    /** @param allowed by the rules of the script, which browsers do not follow to the letter */
    private static boolean isBreak(String text, int position, boolean allowed, Breaks breaks) {
        if (breaks == Breaks.EVERYWHERE) return allowed;
        char before = text.charAt(position - 1);
        char after = text.charAt(position);
        if (before == ' ') return after != ' ';
        if (before == '-' && isPlainLetter(after)) return true;
        // Between plain letters, digits and signs browsers break lines only here.
        if (before <= '~' && after <= '~' && before != '-' && before != '?') return false;
        return allowed && (breaks == Breaks.ANYWHERE || !isWithinWord(text, position));
    }

    private static boolean isPlainLetter(char character) {
        return character <= 'z' && Character.isLetter(character);
    }

    private static boolean isWithinWord(String text, int position) {
        int before = position - 1;
        if (before > 0 && Character.getType(text.charAt(before)) == Character.NON_SPACING_MARK) before--;
        return isLetter(text.charAt(before)) && isLetter(text.charAt(position));
    }

    /** Letters and digits, except for scripts without spaces, whose words are found with a dictionary. */
    private static boolean isLetter(char character) {
        return Character.isLetterOrDigit(character)
            && UCharacter.getIntPropertyValue(character, UProperty.LINE_BREAK) != UCharacter.LineBreak.COMPLEX_CONTEXT;
    }

    private float widthOf(int[] line) {
        return content.width(line[0], line[1]);
    }

    private boolean fits(int start, int end, float width) {
        int[] line = trimmed(text, start, end);
        boolean endsWithBracket = line[1] > 0 && WIDE_BRACKETS.indexOf(text.charAt(line[1] - 1)) >= 0;
        float emptySpace = endsWithBracket ? content.mainStyle().size() / 2 : 0;
        return widthOf(line) - emptySpace <= width + ROUNDING;
    }

    /** Fills lines with a word that is too wide for one, and returns where the rest of it starts. */
    private int splitWord(int start, int end, float width) {
        if (fits(start, end, width)) return start;
        BreakIterator letters = BreakIterator.getCharacterInstance(Locale.ROOT);
        letters.setText(text);
        while (!fits(start, end, width)) {
            int split = letters.following(start);
            int next = letters.next();
            while (next != BreakIterator.DONE && next < end && fits(start, next, width)) {
                split = next;
                next = letters.next();
            }
            if (split >= end) break;
            lines.add(new int[]{start, split});
            start = split;
        }
        // The space behind the word does not need a line of its own.
        while (start < end && text.charAt(start) == ' ') start++;
        return start;
    }

    /* ----------------------------------------------------------------------------- layout */

    private float heightOf(int[] line) {
        return lineHeight > 0 ? lineHeight : content.lineHeight(line[0], line[1]);
    }

    /** Distance from the top of a line to its baseline. */
    private float baselineOf(int[] line) {
        return lineHeight > 0 ? content.mainStyle().baselineIn(0, lineHeight) : content.ascent(line[0], line[1]);
    }

    public float height() {
        float height = 0;
        for (int[] line : lines) height += heightOf(line);
        return height;
    }

    /** Width of the longest line. */
    public float width() {
        float width = 0;
        for (int[] line : lines) width = Math.max(width, widthOf(line));
        return width;
    }

    /** Distance from the top to the baseline of the first line. */
    public float firstBaseline() {
        return baselineOf(lines.get(0));
    }

    /* ------------------------------------------------- parts of the text with different styles */

    private int[] lineAt(int position) {
        for (int[] line : lines) {
            if (position < line[1]) return line;
        }
        return lines.get(lines.size() - 1);
    }

    private float topOf(int[] wanted) {
        float top = 0;
        for (int[] line : lines) {
            if (line == wanted) break;
            top += heightOf(line);
        }
        return top;
    }

    /** Distance from the top to the line on which a part of the text begins. */
    public float topOfPart(int part) {
        return topOf(lineAt(trimmed(text, content.startOf(part), content.endOf(part))[0]));
    }

    /** Number of the first part whose letters reach below the given height, or 0 if none does. */
    public int partBelow(float height) {
        TextStyle style = content.mainStyle();
        for (int part = 0; part < content.partCount(); part++) {
            int[] letters = trimmed(text, content.startOf(part), content.endOf(part));
            if (letters[0] == letters[1]) continue;
            int[] last = lineAt(letters[1] - 1);
            if (topOf(last) + baselineOf(last) + style.lineHeight() - style.ascent("") > height) return part;
        }
        return 0;
    }

    /* --------------------------------------------------------------------------- painting */

    /** Draws the lines from {@code top} downwards; {@code x} is their start, middle or end as set in the style. */
    public void draw(Canvas canvas, float x, float top) {
        float y = top;
        for (int[] line : lines) {
            content.draw(canvas, line[0], line[1], x, y + baselineOf(line));
            y += heightOf(line);
        }
    }
}
