package com.model90.metronome.graphics;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.text.LineBreaker;
import android.graphics.text.MeasuredText;
import android.os.Build;
import android.os.LocaleList;
import android.text.StaticLayout;
import android.text.TextPaint;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Font, size, spacing, color and alignment of a single line of text.
 *
 * <p>Android rounds the widths of small letters to whole pixels. The text is therefore laid out enlarged and
 * scaled down while drawing, which puts every letter exactly where it belongs. Only the baseline ends up on a
 * whole pixel of the screen: the renderer sees to that, as letters look blurred otherwise. Labels are on whole
 * pixels of their view as well, so that they do not move against each other when the view is shown scaled.
 */
public final class TextStyle {

    /** Which part of the text sits at the given position. */
    public enum Anchor { START, MIDDLE, END }

    /**
     * Factor by which the text is enlarged for the layout. Up to Android 8.1 the graphics hardware draws letters
     * that are scaled down blurred, and leaves out very large ones.
     */
    private static final float ENLARGEMENT = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? 16 : 1;
    /** Heights of lines are only available as whole numbers and therefore measured at a much larger size. */
    private static final float PRECISION = 256;
    /** A line in which every text fits, in pixels. */
    private static final int ENDLESS = 1 << 24;
    /** Android takes these from the font of the letter in front of them, browsers from the main font. */
    private static final String PUNCTUATION = "!,-.:;?";
    /** Letters that move closer to a space in front of them or behind them. */
    private static final String KERNED_AFTER_SPACE = "T\u0162\u0164";
    private static final String KERNED_BEFORE_SPACE = "T\u0162\u0164\u0166\u03A4\u0422\u04AC";
    // Font features: digits that all have the same width, and those that have their own
    private static final String EQUAL_DIGITS = "tnum";
    private static final String NATURAL_DIGITS = "-tnum";
    /** Invisible sign that asks for the plain form of the symbol in front of it. */
    private static final char PLAIN = '\uFE0E';
    /** Invisible sign that gives a text its direction. */
    private static final char RIGHT_TO_LEFT_MARK = '\u200F';
    private static final List<String> EAST_ASIAN = Arrays.asList("ko", "ja", "zh");
    private static final int SEMI_BOLD = 600;
    private static final int BOLD = 700;

    /**
     * Whether letter spacing is also added in front of the first and behind the last letter, half of it on
     * each side. Android did that up to version 14.
     */
    private static final boolean SPACED_EDGES = hasSpacedEdges();

    /** Language of the user interface. The same letters can have different shapes in different languages. */
    private static Locale language = Locale.ROOT;

    private final TextPaint paint = new TextPaint(
        Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG | Paint.DITHER_FLAG);
    private final int weight;
    /** Distance that a kerned letter moves, relative to the size. */
    private final double kerning;
    private final Typeface typeface;
    private final Typeface bold;
    private Anchor anchor = Anchor.START;
    private float size;
    private float spacing;
    private String digits = EQUAL_DIGITS;
    /** Language of the texts if it is not that of the user interface, otherwise null. */
    private Locale ownLanguage;
    private Locale usedLanguage;
    /** Widths of texts. */
    private final Map<String, Float> widths = new HashMap<>();
    /** Heights of texts above and below the baseline. */
    private final Map<String, float[]> extents = new HashMap<>();
    private final Matrix matrix = new Matrix();
    private final float[] matrixValues = new float[9];

    /** The user interface font. */
    public static TextStyle sans(int weight, double size) {
        return new TextStyle(Typeface.SANS_SERIF, weight, false, size);
    }

    /** The font of engraved numbers and plates on the Classic model. */
    public static TextStyle serif(int weight, boolean italic, double size) {
        return new TextStyle(Typeface.SERIF, weight, italic, size);
    }

    private TextStyle(Typeface family, int weight, boolean italic, double size) {
        this.weight = weight;
        // These numbers are those of the font. Android lays out every word on its own and leaves this kerning out.
        kerning = family != Typeface.SANS_SERIF ? 0 : (weight <= 400 ? 40 : 31.5 + 0.0318 * weight) / 2048;
        typeface = typeface(family, weight, italic);
        bold = typeface(family, BOLD, italic);
        paint.setTypeface(typeface);
        paint.setTextAlign(Paint.Align.LEFT);
        useTallFonts(paint);
        size(size);
    }

    /** Some scripts have a second font with squeezed letters for low lines, which older versions would prefer. */
    @SuppressWarnings("deprecation")
    private static void useTallFonts(TextPaint paint) {
        paint.setElegantTextHeight(true);
    }

    /** Lets triangles in a text look like letters. Some phones would draw them as colorful pictures. */
    public static String withPlainTriangles(String text) {
        return text.replace("◀", "◀" + PLAIN).replace("▶", "▶" + PLAIN);
    }

    /** @param language code of the language that texts are written in from now on */
    public static void setLanguage(String language) {
        TextStyle.language = Locale.forLanguageTag(language);
    }

    private static Typeface typeface(Typeface family, int weight, boolean italic) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // The system font has no semi-bold up to version 11. Browsers then use bold, Android would use medium.
            boolean semiBoldIsMissing = weight == SEMI_BOLD && Build.VERSION.SDK_INT < Build.VERSION_CODES.S;
            return Api28.typeface(family, semiBoldIsMissing ? BOLD : weight, italic);
        }
        if (family == Typeface.SANS_SERIF && !italic) {
            if (weight > BOLD) return Typeface.create("sans-serif-black", Typeface.NORMAL);
            if (weight == 500) return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        if (weight >= SEMI_BOLD) return Typeface.create(family, italic ? Typeface.BOLD_ITALIC : Typeface.BOLD);
        return Typeface.create(family, italic ? Typeface.ITALIC : Typeface.NORMAL);
    }

    private static boolean hasSpacedEdges() {
        Paint paint = new Paint();
        paint.setTextSize(100);
        float plain = paint.measureText("HH");
        paint.setLetterSpacing(1);
        return paint.measureText("HH") - plain > 150;
    }

    public TextStyle color(int color) {
        paint.setColor(color);
        return this;
    }

    public int color() {
        return paint.getColor();
    }

    /** @param language code of the language of the texts, whatever that of the user interface is */
    public TextStyle language(String language) {
        ownLanguage = Locale.forLanguageTag(language);
        return this;
    }

    public TextStyle anchor(Anchor anchor) {
        this.anchor = anchor;
        return this;
    }

    public TextStyle size(double size) {
        this.size = asInBrowsers((float) size);
        paint.setTextSize(this.size * ENLARGEMENT);
        forgetMeasurements();
        return spacing(spacing);
    }

    /**
     * The size that letters really get in browsers: it is rounded down to hundredths and then to 1/64. In a line that
     * is almost full, that decides whether the last word still fits.
     */
    private static float asInBrowsers(float size) {
        float hundredths = (float) Math.floor(size * 100) / 100;
        return (float) Math.floor(hundredths * 64) / 64;
    }

    private void forgetMeasurements() {
        widths.clear();
        extents.clear();
    }

    Anchor anchor() {
        return anchor;
    }

    /** The language that the texts are written in. */
    Locale locale() {
        return ownLanguage != null ? ownLanguage : language;
    }

    public float size() {
        return size;
    }

    public float spacing() {
        return spacing;
    }

    /** Extra space behind each letter, in the same unit as the size. */
    public TextStyle spacing(double spacing) {
        this.spacing = (float) spacing;
        paint.setLetterSpacing(this.spacing / size);
        // Spaced letters are not joined. Android forgets this if there is little space between them.
        paint.setFontFeatureSettings(spacing == 0 ? digits : digits + ", -liga, -clig");
        widths.clear();
        return this;
    }

    /** Lets digits be as wide as they are in running texts. Only numbers that change need equal digits. */
    public TextStyle naturalDigits() {
        digits = NATURAL_DIGITS;
        return spacing(spacing);
    }

    /** Narrows or widens the letters. */
    public TextStyle stretch(double factor) {
        paint.setTextScaleX((float) factor);
        widths.clear();
        return this;
    }

    public TextStyle outline(double width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth((float) width * ENLARGEMENT);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        return this;
    }

    /** Width rounded up to 1/64, the unit that browsers calculate with. Sums of such widths are exact. */
    public float width(String text) {
        if (text.isEmpty()) return 0;
        prepareFor(text);
        Float known = widths.get(text);
        if (known != null) return known;
        float width = 0;
        for (int start = 0, end; start < text.length(); start = end) {
            end = endOfPiece(text, start);
            width += width(text, start, end) - kerningAt(text, start);
        }
        width = roundUp(width);
        widths.put(text, width);
        return width;
    }

    private static float roundUp(float width) {
        return (float) Math.ceil(width * 64 - 1e-3) / 64;
    }

    private float width(String text, int start, int end) {
        float width = 0;
        for (float letter : letterWidths(text, start, end)) width += letter;
        width = width / ENLARGEMENT + missingSpace(text, start, end);
        return SPACED_EDGES ? width : width + spacing * paint.getTextScaleX();
    }

    /** Enlarged widths of the letters; marks and other signs that are joined to the letter before have none. */
    private float[] letterWidths(String text, int start, int end) {
        float[] letters = new float[end - start];
        paint.getTextWidths(text, start, end, letters); // The simpler measureText would round up.
        return letters;
    }

    /* ----------------------------------------------------------------- scripts and languages */

    /** Chooses the language, and the typeface that a browser would choose for the script of the text. */
    private void prepareFor(String text) {
        if (usedLanguage != locale()) {
            usedLanguage = locale();
            paint.setTextLocales(withEastAsianLanguage(usedLanguage));
            forgetMeasurements();
        }
        Typeface wanted = needsBoldInstead(text) ? bold : typeface;
        if (paint.getTypeface() != wanted) paint.setTypeface(wanted);
    }

    /**
     * Arrows and notes are in many fonts. If the user reads Korean, Japanese or Chinese, browsers prefer the font of
     * that language, whatever the language of the text is.
     */
    private static LocaleList withEastAsianLanguage(Locale language) {
        LocaleList system = LocaleList.getDefault();
        for (int i = 0; i < system.size(); i++) {
            Locale locale = system.get(i);
            if (!EAST_ASIAN.contains(locale.getLanguage())) continue;
            return locale.equals(language) ? new LocaleList(language) : new LocaleList(language, locale);
        }
        return new LocaleList(language);
    }

    /** Whether the font of the script lacks the weight. Android would then take a lighter one or thicken it itself. */
    private boolean needsBoldInstead(String text) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return weight > BOLD && usesOtherFonts(text);
        return weight == SEMI_BOLD && isBurmese(text);
    }

    private static boolean isBurmese(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) >= 0x1000 && text.charAt(i) < 0x10A0) return true;
        }
        return false;
    }

    /** Whether a letter or symbol may be missing in the main font. */
    private static boolean isOfOtherFont(char letter) {
        return letter >= 0x0530 && letter < 0x1E00 || letter >= 0x2190;
    }

    private static boolean usesOtherFonts(String text) {
        return !lettersOfOtherFonts(text).isEmpty();
    }

    private static String lettersOfOtherFonts(String text) {
        StringBuilder letters = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (isOfOtherFont(text.charAt(i))) letters.append(text.charAt(i));
        }
        return letters.toString();
    }

    /** Whether a letter belongs to a script whose letters hang on a common line, such as Devanagari. */
    private static boolean isHanging(char letter) {
        return letter >= 0x0900 && letter < 0x0A80;
    }

    private static boolean hasHangingLetters(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (isHanging(text.charAt(i))) return true;
        }
        return false;
    }

    /** Space between hanging letters. Android leaves it out even if letters are to be spaced, browsers do not. */
    private float missingSpace(String text, int start, int end) {
        if (spacing == 0 || !hasHangingLetters(text)) return 0;
        float[] letters = letterWidths(text, start, end);
        int hanging = 0;
        boolean isLastHanging = false;
        for (int i = 0; i < letters.length; i++) {
            if (letters[i] == 0) continue;
            isLastHanging = isHanging(text.charAt(start + i));
            if (isLastHanging) hanging++;
        }
        if (isLastHanging && !SPACED_EDGES) hanging--; // The space behind the last letter is always added.
        return hanging * spacing * paint.getTextScaleX();
    }

    private static boolean isRightToLeft(char letter) {
        return letter >= 0x0590 && letter < 0x0900;
    }

    private boolean isKerned(String text, int position) {
        if (kerning == 0 || position == 0 || isRightToLeft(text, 0)) return false;
        char before = text.charAt(position - 1);
        char after = text.charAt(position);
        return before == ' ' && KERNED_AFTER_SPACE.indexOf(after) >= 0
            || after == ' ' && KERNED_BEFORE_SPACE.indexOf(before) >= 0;
    }

    /** By how much the letters from a position on move towards those before it. */
    private float kerningAt(String text, int position) {
        return isKerned(text, position) ? (float) kerning * size * paint.getTextScaleX() : 0;
    }

    /**
     * Texts are divided where letters are kerned, and in front of punctuation that would otherwise come from the font
     * of the letter before.
     */
    private int endOfPiece(String text, int start) {
        for (int i = start + 1; i < text.length(); i++) {
            if (isKerned(text, i)) return i;
            if (PUNCTUATION.indexOf(text.charAt(i)) < 0 || !isOfOtherFont(text.charAt(i - 1))) continue;
            if (isRightToLeft(text, i - 1) == isRightToLeft(text, i)) return i;
        }
        return text.length();
    }

    /** Whether the next letter or digit from a position on belongs to a script written from right to left. */
    private static boolean isRightToLeft(String text, int from) {
        for (int i = from; i < text.length(); i++) {
            if (Character.isLetterOrDigit(text.charAt(i))) return isRightToLeft(text.charAt(i));
        }
        return from > 0 && isRightToLeft(text, 0);
    }

    /* ------------------------------------------------------- lines, for sizes given in pixels */

    /** Whole pixels above and below the baseline. In doubt browsers leave more room below. */
    private static float[] wholePixels(float ascent, float descent) {
        int above = Math.round(ascent);
        int below = Math.round(descent);
        return below < descent ? new float[]{above - 1, below + 1} : new float[]{above, below};
    }

    /** The space above and below the baseline that all fonts of a text need together. Each is rounded on its own. */
    private float[] extent(String text) {
        prepareFor(text);
        float[] extent = extents.get(text);
        if (extent != null) return extent;
        extent = wholePixels(-paint.ascent() / ENLARGEMENT, paint.descent() / ENLARGEMENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && usesOtherFonts(text)) {
            TextPaint large = new TextPaint(paint);
            large.setTextSize(size * PRECISION);
            float[] others = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? Api29.extent(lettersOfOtherFonts(text), large) : Api28.extent(text, large);
            others = wholePixels(others[0] / PRECISION, others[1] / PRECISION);
            extent[0] = Math.max(extent[0], others[0]);
            extent[1] = Math.max(extent[1], others[1]);
        }
        extents.put(text, extent);
        return extent;
    }

    /** Whole pixels above the baseline of a line with this text. */
    public float ascent(String text) {
        return extent(text)[0];
    }

    /** Height of a line with this text. */
    public float lineHeight(String text) {
        return extent(text)[0] + extent(text)[1];
    }

    public float lineHeight() {
        return lineHeight("");
    }

    /** Baseline of a text in the middle of a line of the given height. */
    public float baselineIn(float top, float height) {
        return top + (float) Math.floor((height - lineHeight()) / 2) + extent("")[0];
    }

    /** Draws with the middle of the line at {@code y}. */
    public void drawCentred(Canvas canvas, String text, float x, float y) {
        draw(canvas, text, x, y - lineHeight(text) / 2 + ascent(text));
    }

    /* --------------------------------------------------------------------------- drawing */

    /** Draws with the baseline at {@code y}. */
    public void draw(Canvas canvas, String text, float x, float y) {
        float left = x;
        if (anchor != Anchor.START) left -= anchor == Anchor.MIDDLE ? width(text) / 2 : width(text);
        if (SPACED_EDGES) left -= spacing * paint.getTextScaleX() / 2;
        prepareFor(text);
        canvas.save();
        canvas.translate(left, onWholePixel(canvas, y));
        canvas.scale(1 / ENLARGEMENT, 1 / ENLARGEMENT);
        drawPieces(canvas, text);
        canvas.restore();
    }

    /** The baseline moved to a whole pixel of the view. Texts in a scaled drawing stay where they are. */
    private float onWholePixel(Canvas canvas, float y) {
        canvas.getMatrix(matrix);
        matrix.getValues(matrixValues);
        if (matrixValues[Matrix.MSCALE_Y] != 1 || matrixValues[Matrix.MSKEW_X] != 0) return y;
        float offset = matrixValues[Matrix.MTRANS_Y];
        return (float) Math.floor(y + offset + 0.5f) - offset;
    }

    /** Whether a text belongs to a language written from right to left, although it may begin with Latin letters. */
    private static boolean runsRightToLeft(String text, int start, int end) {
        for (int i = start; i < end; i++) {
            if (isRightToLeft(text.charAt(i))) return true;
        }
        return false;
    }

    /** Draws hanging letters with the space between them that Android leaves out. */
    private void drawOneByOne(Canvas canvas, String text, int start, int end, float x) {
        float gap = spacing * paint.getTextScaleX() * ENLARGEMENT;
        float position = SPACED_EDGES ? x + gap / 2 : x;
        paint.setLetterSpacing(0);
        float[] letters = letterWidths(text, start, end);
        for (int from = 0, to; from < letters.length; from = to) {
            to = from + 1;
            while (to < letters.length && letters[to] == 0) to++;
            canvas.drawTextRun(text, start + from, start + to, start, end, position, 0, false, paint);
            position += letters[from] + gap;
        }
        paint.setLetterSpacing(spacing / size);
    }

    private void drawPiece(Canvas canvas, String text, int start, int end, float x) {
        if (spacing != 0 && hasHangingLetters(text)) {
            drawOneByOne(canvas, text, start, end, x);
        } else if (isRightToLeft(text, start) || !runsRightToLeft(text, start, end)) {
            canvas.drawText(text, start, end, x, 0, paint);
        } else {
            // Android would take the direction from the first letter.
            canvas.drawText(RIGHT_TO_LEFT_MARK + text.substring(start, end), x, 0, paint);
        }
    }

    private void drawPieces(Canvas canvas, String text) {
        int end = endOfPiece(text, 0);
        if (end == text.length()) {
            drawPiece(canvas, text, 0, end, 0);
            return;
        }
        boolean backwards = runsRightToLeft(text, 0, text.length());
        float position = backwards ? width(text) : 0;
        for (int start = 0; start < text.length(); start = end) {
            end = endOfPiece(text, start);
            float width = width(text, start, end);
            position -= backwards ? width : kerningAt(text, start);
            drawPiece(canvas, text, start, end, position * ENLARGEMENT);
            if (!backwards) position += width;
        }
    }

    /* ------------------------------------------- parts of a text that run in one direction */

    /** Width of a part in which all letters and signs run in the given direction. */
    float width(String text, int start, int end, boolean rightToLeft) {
        prepareFor(text.substring(start, end));
        float width = 0;
        for (int from = start, to; from < end; from = to) {
            to = endOfPiece(text, from, end);
            width += pieceWidth(text, from, to, rightToLeft);
            if (from > start) width -= kerningAt(text, from);
        }
        return roundUp(width);
    }

    private float pieceWidth(String text, int start, int end, boolean rightToLeft) {
        float width = paint.getRunAdvance(text, start, end, 0, text.length(), rightToLeft, end) / ENLARGEMENT;
        return SPACED_EDGES ? width : width + spacing * paint.getTextScaleX();
    }

    /** Draws such a part from its left end. Letters at its ends join with those next to them in the whole text. */
    void draw(Canvas canvas, String text, int start, int end, boolean rightToLeft, float left, float baseline) {
        float position = rightToLeft ? width(text, start, end, true) : 0;
        prepareFor(text.substring(start, end));
        float edge = SPACED_EDGES ? spacing * paint.getTextScaleX() / 2 : 0;
        canvas.save();
        canvas.translate(left - edge, onWholePixel(canvas, baseline));
        canvas.scale(1 / ENLARGEMENT, 1 / ENLARGEMENT);
        for (int from = start, to; from < end; from = to) {
            to = endOfPiece(text, from, end);
            float width = pieceWidth(text, from, to, rightToLeft);
            if (rightToLeft) position -= width;
            else if (from > start) position -= kerningAt(text, from);
            canvas.drawTextRun(text, from, to, 0, text.length(), position * ENLARGEMENT, 0, rightToLeft, paint);
            if (!rightToLeft) position += width;
        }
        canvas.restore();
    }

    private int endOfPiece(String text, int start, int end) {
        for (int i = start + 1; i < end; i++) {
            if (isKerned(text, i)) return i;
            if (PUNCTUATION.indexOf(text.charAt(i)) >= 0 && isOfOtherFont(text.charAt(i - 1))) return i;
        }
        return end;
    }

    /** Kept apart, because Android 8 runs a class slowly that names methods it does not know. */
    @TargetApi(Build.VERSION_CODES.P)
    private static final class Api28 {
        static Typeface typeface(Typeface family, int weight, boolean italic) {
            return Typeface.create(family, weight, italic);
        }

        /** The space that the fonts of a text need. The main font always counts as well. */
        static float[] extent(String text, TextPaint paint) {
            StaticLayout line = StaticLayout.Builder.obtain(text, 0, text.length(), paint, ENDLESS)
                .setIncludePad(false).setUseLineSpacingFromFallbacks(true).build();
            return new float[]{-line.getLineAscent(0), line.getLineDescent(0)};
        }
    }

    @TargetApi(Build.VERSION_CODES.Q)
    private static final class Api29 {
        /** The space that the fonts of a text need, without the main font if it has none of the letters. */
        static float[] extent(String text, TextPaint paint) {
            MeasuredText letters = new MeasuredText.Builder(text.toCharArray())
                .appendStyleRun(paint, text.length(), false).build();
            LineBreaker.ParagraphConstraints room = new LineBreaker.ParagraphConstraints();
            room.setWidth(ENDLESS);
            LineBreaker.Result line = new LineBreaker.Builder().build().computeLineBreaks(letters, room, 0);
            return new float[]{-line.getLineAscent(0), line.getLineDescent(0)};
        }
    }
}
