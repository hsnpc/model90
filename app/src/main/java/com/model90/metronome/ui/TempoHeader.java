package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import com.model90.metronome.MaelzelScale;
import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** Stands in for the cards while they are hidden: tempo, scale snap, beat lamps, and a button to bring them back. */
@SuppressLint("ViewConstructor")
final class TempoHeader extends Panel implements Metronome.Listener {

    private static final float ROW_GAP = 3;
    private static final float LAMP_ROW = 24;
    private static final float BUTTON_HEIGHT = 36;

    private final Metronome metronome;
    private final Settings settings;
    private final PushButton show;
    private final BeatLamps lamps;
    private final TextStyle bpmStyle = TextStyle.sans(700, px(37.5)).spacing(-0.04 * px(37.5));
    private final TextStyle termStyle = TextStyle.sans(600, px(19.5));
    private final TextStyle snapStyle = TextStyle.sans(600, px(13));
    private TextStyle unitStyle;
    private CardLook look;

    TempoHeader(Context context, Metronome metronome, Runnable showControls) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        show = new PushButton(context).font(700, 12, 0).pressedScale(0.96f);
        show.setOnClickListener(view -> showControls.run());
        addView(show);
        lamps = new BeatLamps(this, true);
        metronome.addListener(this);
        // Not kept as a texture: the lit lamps reach a little beyond the header.
    }

    View showButton() {
        return show;
    }

    void setLook(CardLook look) {
        this.look = look;
        int ink = look.theme.stageInk;
        bpmStyle.color(ink);
        termStyle.color(ink);
        show.setSurface(look.ghostButton(), look.ghostInk(), look.ghostInk());
        show.setOutlineColor(look.theme.accent);
        lamps.setStyles(look.largeBeatLamp(), look.largeBellLamp());
        lamps.setBeats(settings, metronome.shownBeat());
        requestLayout();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & (Metronome.TEMPO | Metronome.SNAP)) != 0) {
            describe();
            invalidate();
        }
        if ((what & Metronome.BELL) != 0) lamps.setBeats(settings, metronome.shownBeat());
        if ((what & Metronome.LANGUAGE) != 0) requestLayout();
    }

    @Override
    public void onBeat(Beat beat) {
        lamps.show(beat);
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return look != null && unitStyle != null;
    }

    /** Adapts to the window and returns the height of the header in pixels. */
    float fit(Metrics metrics) {
        float size = px(metrics.hiddenUnitSize);
        unitStyle = TextStyle.sans(600, size).spacing(0.09 * size).color(look.theme.stageInk);
        return px(37.5) + termStyle.lineHeight() + snapStyle.lineHeight(snapText()) + px(LAMP_ROW) + 3 * px(ROW_GAP);
    }

    private float bpmWidth() {
        return bpmStyle.width(String.valueOf(settings.bpm));
    }

    private float tempoWidth() {
        float number = bpmWidth() + px(4) + unitStyle.width("BPM");
        float texts = Math.max(termStyle.width(term()), snapStyle.width(snapText()));
        return Math.max(Math.max(number, texts), lamps.width());
    }

    private String term() {
        return MaelzelScale.termFor(settings.bpm).titleCase();
    }

    private String snapText() {
        Texts texts = metronome.texts();
        return texts.get("Scale Snap {status}", "status", texts.get(settings.snap ? "ON" : "OFF"));
    }

    private void describe() {
        setContentDescription(settings.bpm + " BPM, " + term() + ", " + snapText());
    }

    /** The button shows icon and label, only the label, or only the icon, depending on the space. */
    @Override
    void arrange() {
        describe();
        String label = metronome.texts().get("Show UI");
        float room = Math.max(px(36), width() - tempoWidth() - px(12));
        float width = buttonWidth(Icon.SHOW, label);
        if (width > room) width = buttonWidth(null, label);
        if (width > room) width = buttonWidth(Icon.SHOW, "");
        show.setContentDescription(label);
        place(show, width() - width, 0, width, px(BUTTON_HEIGHT));
    }

    private float buttonWidth(Icon icon, String label) {
        boolean rightToLeft = metronome.texts().rightToLeft;
        show.icon(icon, 17).iconAtEnd(rightToLeft);
        show.setLabel(label, rightToLeft);
        if (label.isEmpty()) return px(BUTTON_HEIGHT);
        return Math.max(px(36), show.naturalWidth() + 2 * (px(12) + look.ghostButton().borderPixels()));
    }

    /* --------------------------------------------------------------------------- painting */

    @Override
    void paint(Canvas canvas) {
        lamps.draw(canvas, exactX(0), exactY(height() - px(LAMP_ROW) / 2));
        moveToExactCorner(canvas);
        float baseline = bpmStyle.baselineIn(0, px(37.5));
        bpmStyle.draw(canvas, String.valueOf(settings.bpm), 0, baseline);
        unitStyle.draw(canvas, "BPM", bpmWidth() + px(4), baseline);

        float y = px(37.5 + ROW_GAP);
        termStyle.drawCentred(canvas, term(), 0, y + termStyle.lineHeight() / 2);
        y += termStyle.lineHeight() + px(ROW_GAP);
        boolean rightToLeft = metronome.texts().rightToLeft;
        snapStyle.color(settings.snap ? look.theme.spark : look.theme.stageSnapOff)
            .anchor(rightToLeft ? Anchor.END : Anchor.START)
            .drawCentred(canvas, snapText(), rightToLeft ? tempoWidth() : 0, y + snapStyle.lineHeight(snapText()) / 2);
    }

    /** Only the button takes touches; everything else reaches the metronome behind the header. */
    @Override
    boolean letsTouchesThrough() {
        return true;
    }
}
