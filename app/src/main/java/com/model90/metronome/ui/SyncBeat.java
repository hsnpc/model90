package com.model90.metronome.ui;

import static com.model90.metronome.Numbers.clamp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

import java.util.ArrayList;
import java.util.List;

/** Beats and tempo of the model in use, which can be changed within the audio sync dialog. */
@SuppressLint("ViewConstructor")
final class SyncBeat extends Panel implements Block {

    // Sizes in dp
    private static final float PADDING_X = 9;
    private static final float PADDING_Y = 6;
    private static final float ROW_GAP = 5;
    private static final float LEAST_ROW = 26;
    private static final float LABEL_WIDTH = 44;
    private static final float LABEL_GAP = 7;
    private static final float BELL_BUTTON = 25;

    private final Metronome metronome;
    private final Settings settings;
    private final SyncLook look;
    private final Box well;
    private final boolean mirrored;
    private final String beatsLabel;
    private final String tempoLabel;
    private final TextStyle labelStyle;
    /** Buttons for the traditional bell steps, empty if there is a slider instead. */
    private final List<DialogButton> bellButtons = new ArrayList<>();
    private final Block beats;
    private final SyncStepper tempo;

    SyncBeat(Context context, Metronome metronome, SyncLook look, Texts texts) {
        super(context);
        this.metronome = metronome;
        this.look = look;
        settings = metronome.settings;
        well = look.well();
        mirrored = texts.rightToLeft;
        boolean digital = settings.digitalMode;
        beatsLabel = texts.get(digital ? "BeatsLabel" : "Bell");
        tempoLabel = texts.get("Tempo");
        labelStyle = TextStyle.sans(700, px(11)).color(look.soft).anchor(mirrored ? Anchor.END : Anchor.START);
        beats = digital ? digitalBeats() : settings.extendedBell ? bellSlider() : bellSteps(texts);
        if (beats instanceof SyncStepper) {
            ((SyncStepper) beats).describe(texts, digital ? "BeatsLabel" : "Bell", "Decrease beats", "Increase beats");
        }
        tempo = digital ? digitalTempo() : mechanicalTempo();
        tempo.describe(texts, "Tempo", "Decrease tempo (↓)", "Increase tempo (↑)");
        addView(beats.view());
        addView(tempo);
        update();
        keepAsTexture();
    }

    /* -------------------------------------------------------------------------- controls */

    private Block bellSteps(Texts texts) {
        Grid steps = new Grid(getContext(), 4, 0).columns(Settings.BASIC_BELLS.length);
        for (int beats : Settings.BASIC_BELLS) {
            DialogButton step = new DialogButton(getContext(), BELL_BUTTON, 0, () -> metronome.setBellBeats(beats));
            step.font(800, 11.5f, 0).pressedScale(1).changesAtOnce();
            step.setLabel(String.valueOf(beats));
            step.setContentDescription(texts.get("Bell accent") + " " + beats);
            bellButtons.add(step);
            steps.add(step);
        }
        return steps;
    }

    private SyncStepper bellSlider() {
        int[] steps = settings.bellSteps();
        return new SyncStepper(getContext(), look, 0, steps.length - 1, step -> metronome.setBellBeats(steps[step]),
            direction -> metronome.setBellBeats(steps[clamp(settings.bellStep() + direction, 0, steps.length - 1)]));
    }

    private SyncStepper digitalBeats() {
        return new SyncStepper(getContext(), look, 1, settings.maxBeats,
            beats -> metronome.digital.setBeats(beats, false),
            direction -> metronome.digital.setBeats(settings.accents.length + direction, false));
    }

    private SyncStepper mechanicalTempo() {
        SyncStepper tempo = new SyncStepper(getContext(), look, Settings.MIN_BPM, Settings.MAX_BPM, bpm -> {
            metronome.setBpm(bpm, false);
            showTempo(); // The scale snap may have chosen another one.
        }, metronome::stepBpm);
        return settings.snap ? tempo.stepsWithKeys() : tempo;
    }

    private SyncStepper digitalTempo() {
        return new SyncStepper(getContext(), look, Settings.MIN_DIGITAL_BPM, Settings.MAX_DIGITAL_BPM,
            metronome.digital::setBpm, metronome.digital::stepBpm);
    }

    /** Shows the current beats and tempo. */
    void update() {
        showTempo();
        for (int i = 0; i < bellButtons.size(); i++) {
            boolean chosen = Settings.BASIC_BELLS[i] == settings.bellBeats;
            bellButtons.get(i).setSurface(look.bellButton(chosen), look.bellInk(chosen), 0);
            bellButtons.get(i).setChecked(chosen);
        }
        if (!(beats instanceof SyncStepper)) return;
        SyncStepper slider = (SyncStepper) beats;
        int count = settings.accents.length;
        if (settings.digitalMode) slider.show(count, count, String.valueOf(count));
        else slider.show(settings.bellStep(), settings.bellBeats, metronome.bellDescription());
    }

    private void showTempo() {
        tempo.show(metronome.bpm(), metronome.bpm(), metronome.bpm() + " BPM");
    }

    /* ----------------------------------------------------------------------------- layout */

    private float edgeX() {
        return hairline() + px(PADDING_X);
    }

    private float edgeY() {
        return hairline() + px(PADDING_Y);
    }

    private float controlWidth(float width) {
        return width - 2 * edgeX() - px(LABEL_WIDTH + LABEL_GAP);
    }

    private float rowHeight(String label, Block control, float width) {
        return Math.max(px(LEAST_ROW), Math.max(labelStyle.lineHeight(label), control.heightAt(controlWidth(width))));
    }

    @Override
    public float heightAt(float width) {
        return 2 * edgeY() + rowHeight(beatsLabel, beats, width) + px(ROW_GAP) + rowHeight(tempoLabel, tempo, width);
    }

    /** Middle of the first or the second row. */
    private float middle(boolean second) {
        float first = rowHeight(beatsLabel, beats, width());
        return second ? edgeY() + first + px(ROW_GAP) + rowHeight(tempoLabel, tempo, width()) / 2 : edgeY() + first / 2;
    }

    @Override
    void arrange() {
        placeControl(beats, middle(false));
        placeControl(tempo, middle(true));
        invalidate();
    }

    private void placeControl(Block control, float middle) {
        float width = controlWidth(width());
        float height = control.heightAt(width);
        place(control.view(), mirrored ? edgeX() : width() - edgeX() - width, middle - height / 2, width, height);
    }

    /** A label that is too long continues behind the controls. */
    @Override
    void paint(Canvas canvas) {
        well.draw(canvas, 0, 0, getWidth(), getHeight());
        moveToExactCorner(canvas);
        float x = mirrored ? width() - edgeX() : edgeX();
        labelStyle.drawCentred(canvas, beatsLabel, x, middle(false));
        labelStyle.drawCentred(canvas, tempoLabel, x, middle(true));
    }
}
