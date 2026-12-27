package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.StyledText;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

import java.util.ArrayList;
import java.util.List;

/** The offset in the audio sync dialog: its sum, buttons for the coarse part, and a slider for the fine one. */
@SuppressLint("ViewConstructor")
final class SyncOffset extends Panel implements Block {

    // Sizes in dp
    private static final float GAP = 6;
    private static final float COARSE_HEIGHT = 28;
    private static final float SLIDER_SPACE = 1;
    private static final float STEP_BUTTON = 34;
    private static final float SLIDER_TOP = 1;
    private static final float SPACE_BELOW_SLIDER = 13;
    private static final float MARK_TOP = 26;
    private static final float MARK_WIDTH = 2;
    private static final float MARK_HEIGHT = 6;

    private final Settings settings;
    private final Texts texts;
    private final SyncLook look;
    private final SyncSum sum;
    private final Grid coarse;
    private final List<DialogButton> coarseButtons = new ArrayList<>();
    private final StepButton less;
    private final StepButton more;
    private final SyncSlider fine;
    private final TextStyle markStyle;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Space that a browser leaves below a slider that stands in a line of text. */
    private final float lineSpace;
    /** What stands below the left and the right end of the slider. */
    private final StyledText[] ends;

    SyncOffset(Context context, Metronome metronome, SyncLook look, Texts texts) {
        super(context);
        settings = metronome.settings;
        this.texts = texts;
        this.look = look;
        sum = new SyncSum(context, settings, look, texts, metronome.sync::reset);
        coarse = new Grid(context, 4, 0).columns(Settings.COARSE_SYNC.size());
        for (int milliseconds : Settings.COARSE_SYNC) coarse.add(coarseButton(metronome, milliseconds));
        less = new StepButton(context, look, "−", () -> metronome.sync.step(-1));
        more = new StepButton(context, look, "+", () -> metronome.sync.step(1));
        less.setContentDescription(texts.get("Decrease sync by 5 ms"));
        more.setContentDescription(texts.get("Increase sync by 5 ms"));
        int steps = Settings.MAX_FINE_SYNC / Settings.FINE_SYNC_STEP;
        fine = SyncSlider.large(context, look, -steps, steps,
            step -> metronome.sync.setFine(step * Settings.FINE_SYNC_STEP));
        markStyle = TextStyle.sans(800, px(9)).anchor(Anchor.MIDDLE);
        TextStyle line = TextStyle.sans(400, px(16));
        lineSpace = line.lineHeight() - line.ascent("");
        ends = new StyledText[]{end("◀ Screen is late", "(-100)", true), end("Sound is late ▶", "(+100)", false)};
        fine.setContentDescription(texts.get("Sync Offset") + ". " + ends[0] + ", " + ends[1]);
        for (View part : new View[]{sum, coarse, less, fine, more}) addView(part);
        update();
        keepAsTexture();
    }

    private DialogButton coarseButton(Metronome metronome, int milliseconds) {
        String label = (milliseconds > 0 ? "+" : "") + milliseconds;
        Runnable choice = () -> metronome.sync.setCoarse(milliseconds);
        DialogButton button = new DialogButton(getContext(), COARSE_HEIGHT, 2, choice);
        button.font(800, 11, texts.rightToLeft ? 0 : -0.02f * 11).pressedScale(1).changesAtOnce();
        button.setLabel(label);
        button.setContentDescription(texts.get("Coarse sync offset (ms)") + " " + label);
        coarseButtons.add(button);
        return button;
    }

    /** @param numberLast whether the number follows the words */
    private StyledText end(String name, String number, boolean numberLast) {
        TextStyle wordStyle = TextStyle.sans(700, px(10.5)).color(look.soft);
        TextStyle numberStyle = TextStyle.sans(600, px(10)).color(look.faint);
        StyledText end = new StyledText(false);
        if (!numberLast) end.addIsolated(numberStyle, number, false).add(wordStyle, " ");
        end.addIsolated(wordStyle, TextStyle.withPlainTriangles(texts.get(name)), texts.rightToLeft);
        if (numberLast) end.add(wordStyle, " ").addIsolated(numberStyle, number, false);
        return end;
    }

    /** Shows the current offset. */
    void update() {
        sum.update();
        fine.setValue(settings.fineSyncMs / Settings.FINE_SYNC_STEP);
        fine.setValueText(settings.fineSyncMs + " ms");
        for (int i = 0; i < coarseButtons.size(); i++) {
            boolean chosen = Settings.COARSE_SYNC.get(i) == settings.coarseSyncMs;
            coarseButtons.get(i).setSurface(look.offsetButton(chosen), look.offsetInk(chosen), 0);
            coarseButtons.get(i).setChecked(chosen);
        }
        invalidate();
    }

    /* ----------------------------------------------------------------------------- layout */

    private float sliderHeight() {
        return px(SLIDER_TOP + SyncSlider.LARGE_HEIGHT + SPACE_BELOW_SLIDER) + lineSpace;
    }

    @Override
    public float smallestWidth() {
        float left = Paragraph.widestWord(ends[0], Breaks.ANYWHERE);
        float right = Paragraph.widestWord(ends[1], Breaks.ANYWHERE);
        return Math.max(sum.smallestWidth(), left + right);
    }

    /** Widths of the texts below the ends of the slider. */
    private float[] endWidths(float width) {
        float[] natural = new float[2];
        float[] least = new float[2];
        for (int i = 0; i < 2; i++) {
            natural[i] = new Paragraph(ends[i]).width();
            least[i] = Paragraph.widestWord(ends[i], Breaks.ANYWHERE);
        }
        return RowWidths.shrink(width, natural, least);
    }

    private Paragraph end(int index, float width) {
        return new Paragraph(ends[index], width, Breaks.ANYWHERE);
    }

    private float endsHeight(float width) {
        float[] widths = endWidths(width);
        return Math.max(end(0, widths[0]).height(), end(1, widths[1]).height());
    }

    @Override
    public float heightAt(float width) {
        return sliderTop(width) + sliderHeight() + px(GAP) + endsHeight(width);
    }

    private float sliderTop(float width) {
        return sum.heightAt(width) + px(GAP + COARSE_HEIGHT + GAP + SLIDER_SPACE);
    }

    @Override
    void arrange() {
        float sumHeight = sum.heightAt(width());
        place(sum, 0, 0, width(), sumHeight);
        place(coarse, 0, sumHeight + px(GAP), width(), px(COARSE_HEIGHT));
        float top = sliderTop(width());
        float button = px(STEP_BUTTON);
        float sliderLeft = button + px(GAP);
        place(less, 0, top, button, button);
        place(fine, sliderLeft, top + px(SLIDER_TOP), width() - 2 * sliderLeft, px(SyncSlider.LARGE_HEIGHT));
        place(more, width() - button, top, button, button);
        invalidate();
    }

    @Override
    void paint(Canvas canvas) {
        moveToExactCorner(canvas);
        float[] widths = endWidths(width());
        float middle = height() - endsHeight(width()) / 2;
        for (int i = 0; i < 2; i++) {
            Paragraph end = end(i, widths[i]);
            end.draw(canvas, i == 0 ? 0 : width() - widths[1], middle - end.height() / 2);
        }
    }

    /** The mark for zero stands in front of the slider. */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        boolean snapped = settings.fineSyncMs == 0;
        int color = snapped ? look.accent : look.faint;
        float top = sliderTop(width()) + px(MARK_TOP);
        RectF mark = snapped(width() / 2 - px(MARK_WIDTH) / 2, top, px(MARK_WIDTH), px(MARK_HEIGHT));
        paint.setColor(color);
        if (snapped) look.markGlow().drawShadow(canvas, mark.left, mark.top, mark.right, mark.bottom);
        canvas.drawRoundRect(mark, px(1), px(1), paint);
        canvas.save();
        moveToExactCorner(canvas);
        float numberTop = top + px(MARK_HEIGHT + 1);
        markStyle.color(color).draw(canvas, "0", width() / 2, markStyle.baselineIn(numberTop, px(9)));
        canvas.restore();
    }

    /** A button for a single step. It gives way downwards. */
    @SuppressLint("ViewConstructor")
    private static final class StepButton extends PushButton {

        StepButton(Context context, SyncLook look, String sign, Runnable onClick) {
            super(context);
            font(700, 17, 0).padding(0);
            setSurface(look.button(8), look.ink, 0);
            setLabel(sign);
            setOnClickListener(view -> onClick.run());
        }

        @Override
        void showPressed(boolean pressed) {
            setTranslationY(pressed ? density : 0);
        }
    }
}
