package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.DigitalMetronome;
import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.ui.PanelLook.Tone;

/** The advanced settings of the digital models: first beat, muted beats, beat and display options, and audio sync. */
@SuppressLint("ViewConstructor")
final class DigitalAdvancedSettingsPage extends SettingsPage {

    /** What cannot be heard of a muted beat. */
    private enum Muting { NONE, WHOLE_BEAT, HEAD_ONLY }

    private static final float GAP = 6;

    private final Settings settings;
    private final ChoiceRow<Boolean> firstBeat;
    private final BadgeCell otherFirstBeat;
    private final Stack firstBeatControls;
    private final SettingRow firstBeatRow;
    private final WordButton noMuting;
    private final WordButton wholeBeat;
    private final WordButton headOnly;
    private final ChoiceRow<Muting> muting;
    private final SettingRow mutingRow;
    private final ToggleCell accentSingleBeat;
    private final ToggleCell resetOnRhythm;
    private final ToggleCell tempoMarkings;
    private final ToggleCell beatLamps;
    private final ToggleCell oledTempoBar;
    private final ToggleCell swingWhenStopped;
    private final SettingRow cellsRow;
    private final AudioSyncEntry audioSync;

    DigitalAdvancedSettingsPage(Context context, Metronome metronome, int firstTightStage, Runnable openAudioSync) {
        super(context, firstTightStage);
        settings = metronome.settings;
        DigitalMetronome digital = metronome.digital;

        firstBeat = ChoiceRow.words(context, digital::setFirstBeatRight);
        firstBeat.add(false, WordButton.of(context, "Left")).add(true, WordButton.of(context, "Right"));
        otherFirstBeat = BadgeCell.stepping(context, "Pendulum First Beat Direction",
            () -> digital.setFirstBeatRight(!settings.firstBeatRight));
        firstBeatControls = new Stack(context, 0);
        firstBeatControls.add(firstBeat);
        firstBeatControls.add(otherFirstBeat);
        firstBeatRow = new SettingRow(context, "Pendulum First Beat Direction", firstBeatControls);

        noMuting = WordButton.of(context, "MuteOffFull");
        wholeBeat = WordButton.of(context, "Mute Whole Beat");
        headOnly = WordButton.of(context, "Mute Beat Head Only");
        muting = ChoiceRow.words(context, choice -> {
            if (choice == Muting.NONE) digital.disableMuting();
            else digital.enableMuting(choice == Muting.HEAD_ONLY);
        });
        muting.add(Muting.NONE, noMuting).add(Muting.WHOLE_BEAT, wholeBeat).add(Muting.HEAD_ONLY, headOnly);
        mutingRow = new SettingRow(context, "Muted Beats", "Muted Beat", muting).keepWords();

        accentSingleBeat = new ToggleCell(context, "1-Beat Accent", 400, digital::toggleAccentSingleBeat);
        resetOnRhythm = new ToggleCell(context, "Reset on Rhythm", 400, digital::toggleResetAccentsOnRhythm);
        tempoMarkings = new ToggleCell(context, "Tempo Markings", 400, metronome::toggleTempoMarkings);
        beatLamps = new ToggleCell(context, "Top Beat Lamps", 400, digital::toggleBeatLamps);
        oledTempoBar = new ToggleCell(context, "OLED Tempo Bar", 400, digital::toggleOledTempoBar);
        swingWhenStopped = new ToggleCell(context, "Swing When Stopped", 400, digital::toggleSwingWhenStopped);
        Grid grid = new Grid(context, GAP, GAP);
        for (Block cell : cells()) grid.add(cell);
        cellsRow = new SettingRow(context, "Beat & Display", grid);

        audioSync = new AudioSyncEntry(context, openAudioSync);

        for (Block block : new Block[]{firstBeatRow, mutingRow, cellsRow, audioSync.row}) add(block);
    }

    private CellButton[] cells() {
        return new CellButton[]{
            accentSingleBeat, resetOnRhythm, tempoMarkings, beatLamps, oledTempoBar, swingWhenStopped};
    }

    /* ----------------------------------------------------------------------------- stages */

    @Override
    void setStage(int stage) {
        super.setStage(stage);
        boolean folded = stage >= 2;

        if (folded) firstBeatRow.withoutLabel();
        else firstBeatRow.below(12, 5);
        firstBeatControls.show(firstBeat, !folded);
        firstBeat.setButtonSize(28, 4, 4);
        firstBeatControls.show(otherFirstBeat, folded);

        if (folded) mutingRow.beside(11, false, 216, 0.72f);
        else mutingRow.below(11, 5);
        mutingRow.abbreviate(folded);
        muting.setButtonSize(folded ? 24 : 28, folded ? 2 : 4, folded ? 2 : 4);
        noMuting.setName(folded ? "MuteOffShort" : "MuteOffFull", texts);
        wholeBeat.setName(folded ? "MuteWholeShort" : "Mute Whole Beat", texts);
        headOnly.setName(folded ? "MuteHeadShort" : "Mute Beat Head Only", texts);

        if (folded) cellsRow.withoutLabel();
        else cellsRow.below(12, 5);
        resetOnRhythm.setName(stage < 3 ? "Reset on Rhythm" : "ResetOnRhyShort", texts);
        sizeCells(stage, cells());

        audioSync.setStage(stage);
        sizeCells(stage, otherFirstBeat, audioSync.cell);
    }

    @Override
    public void setTexts(Texts texts) {
        super.setTexts(texts);
        mutingRow.setMirrored(texts.rightToLeft);
        muting.setMirrored(texts.rightToLeft);
    }

    /* ----------------------------------------------------------------------------- values */

    @Override
    void update() {
        boolean right = settings.firstBeatRight;
        firstBeat.choose(right);
        otherFirstBeat.showValue(texts.get(right ? "RIGHT" : "LEFT"), look, right ? Tone.AMBER : Tone.EMERALD);
        Muting current = settings.muteHeadOnly ? Muting.HEAD_ONLY : Muting.WHOLE_BEAT;
        muting.choose(settings.muteBeats ? current : Muting.NONE);
        accentSingleBeat.setOn(settings.accentSingleBeat);
        resetOnRhythm.setOn(settings.resetAccentsOnRhythm);
        tempoMarkings.setOn(settings.tempoMarkings);
        beatLamps.setOn(settings.beatLamps);
        oledTempoBar.setOn(settings.oledTempoBar);
        swingWhenStopped.setOn(settings.swingWhenStopped);
        audioSync.update(settings, look);
    }
}
