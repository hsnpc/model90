package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import com.model90.metronome.DigitalRhythm;
import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.digital.RhythmSymbol;
import com.model90.metronome.graphics.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Choice of the rhythm. The smallest set has a key for each pattern; the larger ones are stepped through or
 * picked from a popover.
 */
@SuppressLint("ViewConstructor")
final class RhythmChooser extends Panel {

    private static final int DIRECT_TIER = 4;

    private final Metronome metronome;
    private final Settings settings;
    private final List<ConsoleKey> patterns = new ArrayList<>();
    private final ConsoleKey previous;
    private final ConsoleKey next;
    /** Shows the rhythm in use and opens the popover. */
    private final PushButton window;
    private ConsoleLook look;
    private Box recess;

    RhythmChooser(Context context, Metronome metronome, Runnable toggleChoice) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        for (DigitalRhythm rhythm : DigitalRhythm.inTier(DIRECT_TIER)) {
            ConsoleKey key = new ConsoleKey(context);
            key.icon(RhythmSymbol.of(rhythm.id), 30);
            key.setOnClickListener(view -> metronome.digital.setRhythm(rhythm.id));
            patterns.add(key);
            addView(key);
        }
        previous = new ConsoleKey(context);
        next = new ConsoleKey(context);
        previous.font(800, 16, 0).setLabel("‹");
        next.font(800, 16, 0).setLabel("›");
        previous.setOnClickListener(view -> metronome.digital.stepRhythm(-1));
        next.setOnClickListener(view -> metronome.digital.stepRhythm(1));
        window = new PushButton(context).pressedScale(1).changesAtOnce();
        window.setOnClickListener(view -> toggleChoice.run());
        for (View part : new View[]{previous, next, window}) addView(part);
    }

    private boolean isDirect() {
        return settings.rhythmTier == DIRECT_TIER;
    }

    PushButton window() {
        return window;
    }

    void setLook(ConsoleLook look) {
        this.look = look;
        recess = look.keyRecess();
        int ink = look.theme.keyInk;
        for (ConsoleKey key : new ConsoleKey[]{previous, next}) {
            key.setSurface(look.key(9, false), look.key(9, true), ink, ink);
        }
        window.setSurface(look.rhythmWindow(), 0, ConsoleLook.RECESS_INK);
        update();
    }

    /** Shows another rhythm, another set or other texts. */
    void update() {
        List<DigitalRhythm> direct = DigitalRhythm.inTier(DIRECT_TIER);
        for (int i = 0; i < patterns.size(); i++) {
            ConsoleKey key = patterns.get(i);
            boolean selected = direct.get(i).id.equals(settings.rhythm);
            int ink = selected ? look.selectedKeyInk() : look.theme.keyInk;
            key.setSurface(selected ? look.selectedKey(false) : look.key(10, false),
                selected ? look.selectedKey(true) : look.key(10, true), ink, ink);
            key.setContentDescription(metronome.texts().get(direct.get(i).name));
            key.setChecked(selected);
            key.setVisibility(isDirect() ? VISIBLE : GONE);
        }
        previous.setContentDescription(metronome.texts().get("Previous rhythm"));
        next.setContentDescription(metronome.texts().get("Next rhythm"));
        window.icon(RhythmSymbol.of(settings.rhythm), 38);
        window.setLabel("");
        window.setContentDescription(metronome.texts().get("Choose rhythm pattern") + ": "
            + metronome.texts().get(DigitalRhythm.byId(settings.rhythm).name));
        for (View part : new View[]{previous, next, window}) part.setVisibility(isDirect() ? GONE : VISIBLE);
        invalidate();
    }

    @Override
    boolean isReady() {
        return look != null;
    }

    @Override
    void arrange() {
        int count = patterns.size();
        float width = (width() - (count - 1) * px(5)) / count;
        for (int i = 0; i < count; i++) place(patterns.get(i), i * (width + px(5)), 0, width, height());

        float edge = hairline() + px(3);
        float top = (height() - px(32)) / 2;
        place(previous, edge, top, px(32), px(32));
        place(window, edge + px(36), top, width() - 2 * (edge + px(36)), px(32));
        place(next, width() - edge - px(32), top, px(32), px(32));
    }

    @Override
    void paint(Canvas canvas) {
        if (!isDirect()) recess.draw(canvas, 0, 0, getWidth(), getHeight());
    }
}
