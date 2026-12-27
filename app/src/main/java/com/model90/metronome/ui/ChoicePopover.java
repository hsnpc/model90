package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.hex;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.DigitalRhythm;
import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.digital.RhythmSymbol;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** A small window over the console with all beats or all rhythms to choose from. */
@SuppressLint("ViewConstructor")
abstract class ChoicePopover extends Panel {

    private static final float PADDING = 8;

    final Metronome metronome;
    final Settings settings;
    final ConsoleLook look;
    final float itemHeight;
    private final float gap;
    private final Runnable close;
    private final Box box;

    /** @param shadow strength of the shadow, 0 to 1 */
    private ChoicePopover(Context context, Metronome metronome, ConsoleLook look, Runnable close,
                          float gap, float itemHeight, double shadow) {
        super(context);
        this.metronome = metronome;
        this.look = look;
        this.close = close;
        this.gap = gap;
        this.itemHeight = itemHeight;
        settings = metronome.settings;
        box = look.popover(shadow);
    }

    /** Offers the choices as they are now. */
    final void update() {
        removeAllViews();
        addItems();
        if (width() > 0) arrange();
    }

    abstract void addItems();

    abstract int columns();

    /** Width of the window in dp. */
    abstract float widthDp();

    final float heightDp() {
        int rows = (getChildCount() + columns() - 1) / columns();
        return rows * (itemHeight + gap) - gap + 2 * PADDING + 2 * hairline() / density;
    }

    /** Width of one of the choices in pixels. */
    final float itemWidth() {
        return (px(widthDp() - 2 * PADDING - (columns() - 1) * gap) - 2 * hairline()) / columns();
    }

    @Override
    final void arrange() {
        float edge = hairline() + px(PADDING);
        float width = itemWidth();
        for (int i = 0; i < getChildCount(); i++) {
            place(getChildAt(i), edge + i % columns() * (width + px(gap)), edge + i / columns() * px(itemHeight + gap),
                width, px(itemHeight));
        }
    }

    @Override
    final void paint(Canvas canvas) {
        box.draw(canvas, 0, 0, getWidth(), getHeight());
    }

    /** One of the choices. */
    private abstract class Item extends BoxButton {
        Item(boolean chosen, Box surface, Runnable choose) {
            super(ChoicePopover.this.getContext());
            pressedScale(1);
            setBox(surface);
            setChecked(chosen);
            setOnClickListener(view -> {
                choose.run();
                close.run();
            });
        }

        @Override
        protected final void onDraw(Canvas canvas) {
            drawBox(canvas);
            drawContent(canvas, exactLeft() + exactWidth() / 2, exactTop() + exactHeight() / 2);
        }

        /** Draws a number or a rhythm around the middle of the button. */
        abstract void drawContent(Canvas canvas, float middleX, float middleY);
    }

    /** The numbers of beats up to the chosen maximum. */
    static final class Beats extends ChoicePopover {
        private final TextStyle style = TextStyle.sans(800, px(13)).anchor(Anchor.MIDDLE);

        Beats(Context context, Metronome metronome, ConsoleLook look, Runnable close) {
            super(context, metronome, look, close, 5, 36, 0.62);
        }

        @Override
        int columns() {
            return settings.maxBeats <= 6 ? 3 : 4;
        }

        @Override
        float widthDp() {
            return settings.maxBeats <= 6 ? 154 : 196;
        }

        @Override
        void addItems() {
            for (int beats = 1; beats <= settings.maxBeats; beats++) addItem(beats);
        }

        private void addItem(int beats) {
            boolean chosen = beats == settings.accents.length;
            Box surface = chosen ? look.chosen(8, 0.22) : look.choice(8);
            Item item = new Item(chosen, surface, () -> metronome.digital.setBeats(beats, false)) {
                @Override
                void drawContent(Canvas canvas, float x, float y) {
                    style.color(chosen ? ConsoleLook.CHOSEN_INK : ConsoleLook.CHOICE_INK)
                        .drawCentred(canvas, String.valueOf(beats), x, y);
                }
            };
            item.setContentDescription(String.valueOf(beats));
            addView(item);
        }
    }

    /** The patterns of the chosen set, with their names. */
    static final class Rhythms extends ChoicePopover {
        private static final float SYMBOL_WIDTH = 32;
        private static final float SYMBOL_HEIGHT = 21;
        private static final float NAME_GAP = 2;

        Rhythms(Context context, Metronome metronome, ConsoleLook look, Runnable close) {
            super(context, metronome, look, close, 6, 44, 0.60);
        }

        @Override
        int columns() {
            return 3;
        }

        @Override
        float widthDp() {
            return 228;
        }

        @Override
        void addItems() {
            for (DigitalRhythm rhythm : DigitalRhythm.inTier(settings.rhythmTier)) addItem(rhythm);
        }

        private void addItem(DigitalRhythm rhythm) {
            boolean chosen = rhythm.id.equals(settings.rhythm);
            Box surface = chosen ? look.chosen(9, 0.20) : look.choice(9);
            RhythmSymbol symbol = RhythmSymbol.of(rhythm.id);
            String name = metronome.texts().get(rhythm.name);
            TextStyle style = TextStyle.sans(700, px(8.5)).color(hex("cbd5e1")).anchor(Anchor.MIDDLE);
            float edge = hairline() + px(2);
            Paragraph text = new Paragraph(style, name, itemWidth() - 2 * edge, Breaks.ANYWHERE);
            // A long name takes some of its room away from the symbol.
            float room = px(itemHeight) - 2 * edge - px(NAME_GAP) - text.height();
            float symbolHeight = Math.max(0, Math.min(px(SYMBOL_HEIGHT), room));
            float symbolSize = Math.min(px(SYMBOL_WIDTH), symbolHeight * RhythmSymbol.PROPORTION);
            float sideways = (px(SYMBOL_WIDTH) - symbolSize) / 2;
            Item item = new Item(chosen, surface, () -> metronome.digital.setRhythm(rhythm.id)) {
                private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

                @Override
                void drawContent(Canvas canvas, float x, float y) {
                    float left = onWholePixels(x - px(SYMBOL_WIDTH) / 2, px(SYMBOL_WIDTH)) + sideways;
                    float top = y - (symbolHeight + px(NAME_GAP) + text.height()) / 2;
                    symbol.draw(canvas, left, onWholePixels(top, symbolHeight) + (symbolHeight - symbolSize) / 2,
                        symbolSize, chosen ? ConsoleLook.CHOSEN_INK : ConsoleLook.CHOICE_INK, paint);
                    text.draw(canvas, x, top + symbolHeight + px(NAME_GAP));
                }
            };
            item.setContentDescription(name);
            addView(item);
        }
    }
}
