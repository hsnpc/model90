package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** The whole offset in the audio sync dialog and what it consists of, with a button that sets it to zero. */
@SuppressLint("ViewConstructor")
final class SyncSum extends Panel implements Block {

    // Sizes in dp
    private static final float GAP = 6;
    private static final float RESET_HEIGHT = 23;
    private static final float RESET_PADDING = 8;
    private static final float DISABLED_OPACITY = 0.38f;

    private final Settings settings;
    private final SyncLook look;
    private final boolean mirrored;
    private final String name;
    private final DialogButton reset;
    private final TextStyle nameStyle;
    private final TextStyle partsStyle;
    private final TextStyle sumStyle;
    private String parts = "";
    private String sum = "";

    SyncSum(Context context, Settings settings, SyncLook look, Texts texts, Runnable onReset) {
        super(context);
        this.settings = settings;
        this.look = look;
        mirrored = texts.rightToLeft;
        name = texts.get("Sync Offset");
        nameStyle = TextStyle.sans(800, px(12)).color(look.ink).anchor(mirrored ? Anchor.END : Anchor.START);
        partsStyle = TextStyle.sans(600, px(10.5)).color(look.faint);
        sumStyle = TextStyle.sans(900, px(20)).spacing(-0.02 * px(20));
        reset = new DialogButton(context, RESET_HEIGHT, RESET_PADDING, onReset)
            .wrapping(Breaks.ANYWHERE).startsInside();
        reset.font(700, 10.5f, 0).pressedScale(1);
        reset.setSurface(look.button(6), look.soft, 0);
        reset.setLabel(texts.get("SyncReset"), mirrored);
        addView(reset);
        setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    /** An offset in milliseconds as it is written everywhere. */
    static String textOf(int offset) {
        return (offset > 0 ? "+" : "") + offset + " ms";
    }

    /** Shows the current offset. */
    void update() {
        int coarse = settings.coarseSyncMs;
        int fine = settings.fineSyncMs;
        boolean mixed = coarse > 0 && fine != 0;
        parts = mixed ? "(" + coarse + (fine > 0 ? " + " : " − ") + Math.abs(fine) + ")" : "";
        sum = textOf(settings.syncMs());
        sumStyle.color(settings.syncMs() == 0 ? look.ink : look.accent);
        setContentDescription(name + " " + sum);
        reset.setEnabled(coarse != 0 || fine != 0);
        reset.setAlpha(reset.isEnabled() ? 1 : DISABLED_OPACITY);
        invalidate();
    }

    /* ----------------------------------------------------------------------------- layout */

    /**
     * Widths of the name, the parts, the sum and the button. If there is not enough room, first the name shrinks along
     * with the rest, and then the rest shares out what it got.
     */
    private float[] widths(float width) {
        float buttonEdges = reset.fullWidth() - reset.naturalWidth();
        float unchanged = 2 * px(GAP) + buttonEdges;
        float[] natural = {partsStyle.width(parts), sumStyle.width(sum), reset.naturalWidth()};
        float[] least = {widest(partsStyle, parts), widest(sumStyle, sum), reset.leastWidth()};
        float[] halves = RowWidths.shrink(width - px(GAP),
            new float[]{nameStyle.width(name), natural[0] + natural[1] + natural[2] + unchanged},
            new float[]{widest(nameStyle, name), least[0] + least[1] + least[2] + unchanged});
        float[] rest = RowWidths.shrink(halves[1] - unchanged, natural, least);
        return new float[]{halves[0], rest[0], rest[1], rest[2] + buttonEdges};
    }

    @Override
    public float smallestWidth() {
        float rest = widest(partsStyle, parts) + widest(sumStyle, sum) + reset.leastWidth();
        float buttonEdges = reset.fullWidth() - reset.naturalWidth();
        return widest(nameStyle, name) + rest + 3 * px(GAP) + buttonEdges;
    }

    private static float widest(TextStyle style, String text) {
        return Paragraph.widestWord(style, text, Breaks.ANYWHERE);
    }

    /** Name, parts and sum in the given widths. */
    private Paragraph[] texts(float[] widths) {
        return new Paragraph[]{new Paragraph(nameStyle, name, widths[0], Breaks.ANYWHERE),
            new Paragraph(partsStyle, parts, widths[1], Breaks.ANYWHERE),
            new Paragraph(sumStyle, sum, widths[2], Breaks.ANYWHERE)};
    }

    /** Height of parts, sum and button; the texts share a baseline. */
    private float numbersHeight(Paragraph[] texts) {
        float below = 0;
        for (int i = 1; i <= 2; i++) below = Math.max(below, texts[i].height() - texts[i].firstBaseline());
        return Math.max(px(RESET_HEIGHT), baseline(texts) + below);
    }

    private static float baseline(Paragraph[] texts) {
        return Math.max(texts[1].firstBaseline(), texts[2].firstBaseline());
    }

    @Override
    public float heightAt(float width) {
        Paragraph[] texts = texts(widths(width));
        return Math.max(texts[0].height(), numbersHeight(texts));
    }

    @Override
    void arrange() {
        float width = widths(width())[3];
        place(reset, mirrored ? 0 : width() - width, (height() - px(RESET_HEIGHT)) / 2, width, px(RESET_HEIGHT));
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        moveToExactCorner(canvas);
        float[] widths = widths(width());
        Paragraph[] texts = texts(widths);
        texts[0].draw(canvas, mirrored ? width() : 0, (height() - texts[0].height()) / 2);
        float baseline = (height() - numbersHeight(texts)) / 2 + baseline(texts);
        float sumStart = width() - widths[3] - px(GAP) - widths[2];
        float partsStart = sumStart - px(GAP) - widths[1];
        // Numbers run from left to right in every language.
        texts[2].draw(canvas, leftEdge(mirrored, sumStart, widths[2]), baseline - texts[2].firstBaseline());
        texts[1].draw(canvas, leftEdge(mirrored, partsStart, widths[1]), baseline - texts[1].firstBaseline());
    }
}
