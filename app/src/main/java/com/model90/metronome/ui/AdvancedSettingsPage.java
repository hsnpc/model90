package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Settings.Shadows;
import com.model90.metronome.Texts;
import com.model90.metronome.audio.BeatPattern.TickSound;
import com.model90.metronome.ui.PanelLook.Tone;

/** The advanced settings of the mechanical models: first beat, beat sound, pendulum, shadow, scale and audio sync. */
@SuppressLint("ViewConstructor")
final class AdvancedSettingsPage extends SettingsPage {

    private static final float GAP = 6;
    /** Up to this width in dp there is no room for all four beat sounds side by side. */
    private static final float NARROW_SOUNDS = 288;

    private final Settings settings;
    private final ChoiceRow<Boolean> firstBeat;
    private final SettingRow firstBeatRow;
    private final ChoiceRow<TickSound> sounds;
    private final WordButton alternating;
    private final WordButton single;
    private final ChoiceRow<Boolean> singleSound;
    private final ToggleCell swappedSounds;
    private final Stack sound;
    private final SettingRow soundRow;
    private final BadgeCell otherFirstBeat;
    private final BadgeCell nextSound;
    private final ToggleCell tiltToStart;
    private final ToggleCell preSwing;
    private final ToggleCell autoLatch;
    private final ToggleCell tempoMarkings;
    private final Grid cells;
    private final SettingRow cellsRow;
    private final ChoiceRow<Shadows> shadows;
    private final SettingRow shadowsRow;
    private final ToggleCell rodScaleModern;
    private final ToggleCell rodScaleClassic;
    private final SettingRow rodScaleRow;
    private final AudioSyncEntry audioSync;
    /** Whether the window is too narrow to show all four beat sounds side by side. */
    private boolean narrowWindow;

    AdvancedSettingsPage(Context context, Metronome metronome, Runnable openAudioSync) {
        super(context, LAST_STAGE);
        settings = metronome.settings;

        ChoiceRow.OnChoice<Boolean> chooseFirstBeat = right -> {
            metronome.setFirstBeatRight(right);
            metronome.click(3100, 0.18);
        };
        firstBeat = ChoiceRow.words(context, chooseFirstBeat);
        firstBeat.add(false, WordButton.of(context, "Left")).add(true, WordButton.of(context, "Right"));
        firstBeatRow = new SettingRow(context, "First Beat Direction", firstBeat);

        sounds = ChoiceRow.words(context, metronome::setTickSound);
        for (TickSound each : TickSound.values()) {
            sounds.add(each, WordButton.onOneLine(context, nameOf(each), 11.5).cutOff());
        }
        alternating = WordButton.of(context, "Tick-Tock");
        single = WordButton.of(context, "Tick Only");
        singleSound = ChoiceRow.words(context,
            isSingle -> metronome.setTickSound(TickSound.of(isSingle, settings.tickSound.isSwapped())));
        singleSound.add(false, alternating).add(true, single);
        swappedSounds = new ToggleCell(context, "Invert Tick-Tock Sound",
            () -> metronome.setTickSound(TickSound.of(settings.tickSound.isSingle(), !settings.tickSound.isSwapped())));
        sound = new Stack(context, GAP);
        for (Block block : new Block[]{sounds, singleSound, swappedSounds}) sound.add(block);
        soundRow = new SettingRow(context, "Beat Sound", sound);

        otherFirstBeat = BadgeCell.stepping(context, "First Beat",
            () -> chooseFirstBeat.onChoice(!settings.firstBeatRight));
        nextSound = BadgeCell.stepping(context, "Beat Sound", () -> {
            TickSound[] all = TickSound.values();
            metronome.setTickSound(all[(settings.tickSound.ordinal() + 1) % all.length]);
        });
        tiltToStart = new ToggleCell(context, "Tilt to Start", metronome::toggleTiltToStart);
        preSwing = new ToggleCell(context, "Pre-swing", metronome::togglePreSwing);
        autoLatch = new ToggleCell(context, "Auto-latch", metronome::toggleAutoLatch);
        tempoMarkings = new ToggleCell(context, "Tempo Markings", metronome::toggleTempoMarkings);
        cells = new Grid(context, GAP, GAP);
        for (Block cell : cells()) cells.add(cell);
        cellsRow = new SettingRow(context, "Pendulum & Display", cells);

        shadows = ChoiceRow.words(context, metronome::setShadows);
        shadows.add(Shadows.OFF, WordButton.of(context, "ShadowOff"))
            .add(Shadows.SIMPLE, WordButton.of(context, "ShadowSimple"))
            .add(Shadows.COMPLEX, WordButton.of(context, "ShadowComplex"));
        shadowsRow = new SettingRow(context, "Shadow", shadows);

        rodScaleModern = new ToggleCell(context, "Modern", () -> metronome.toggleRodScale(false));
        rodScaleClassic = new ToggleCell(context, "ModelClassic", () -> metronome.toggleRodScale(true));
        Grid rodScales = new Grid(context, GAP, GAP);
        rodScales.add(rodScaleModern);
        rodScales.add(rodScaleClassic);
        rodScaleRow = new SettingRow(context, "Rod Scale Markings", "Rod Scale", rodScales);

        audioSync = new AudioSyncEntry(context, openAudioSync);

        for (Block block : new Block[]{firstBeatRow, soundRow, cellsRow}) add(block);
        for (Block block : new Block[]{shadowsRow, rodScaleRow, audioSync.row}) add(block);
    }

    private CellButton[] cells() {
        return new CellButton[]{otherFirstBeat, nextSound, tiltToStart, preSwing, autoLatch, tempoMarkings};
    }

    private static String nameOf(TickSound sound) {
        switch (sound) {
            case TOCK_TICK: return "Tock-Tick";
            case TICK_ONLY: return "Tick Only";
            case TOCK_ONLY: return "Tock Only";
            default: return "Tick-Tock";
        }
    }

    private static Tone toneOf(TickSound sound) {
        switch (sound) {
            case TOCK_TICK: return Tone.AMBER;
            case TICK_ONLY: return Tone.SKY;
            case TOCK_ONLY: return Tone.VIOLET;
            default: return Tone.EMERALD;
        }
    }

    /* ----------------------------------------------------------------------------- stages */

    @Override
    void adaptTo(Metrics metrics) {
        narrowWindow = metrics.pairedSounds;
    }

    @Override
    void setStage(int stage) {
        super.setStage(stage);
        boolean folded = stage >= 3;
        boolean tight = stage == LAST_STAGE;
        float cellHeight = tight ? 30 : 34;
        float cellPadding = tight ? 3 : 4;

        show(firstBeatRow, !folded);
        firstBeatRow.below(12, 5);
        firstBeat.setButtonSize(28, 4, 4);

        show(soundRow, !folded);
        soundRow.below(12, 5);
        sounds.setButtonSize(28, 3, 4);
        singleSound.setButtonSize(28, 4, 4);

        if (folded) cellsRow.withoutLabel();
        else cellsRow.below(12, 5);
        for (CellButton cell : new CellButton[]{otherFirstBeat, nextSound}) {
            cells.show(cell, folded);
            cells.setWide(cell, !tight);
        }
        sizeCells(stage, cells());

        if (stage < 2) shadowsRow.below(12, 5);
        else shadowsRow.beside(11, true, 212, 0.70f);
        shadows.setButtonSize(stage < 2 ? 28 : 26, 4, stage < 2 ? 4 : 2);

        if (folded) rodScaleRow.beside(11, true, 204, 0.68f);
        else rodScaleRow.below(12, 5);
        rodScaleRow.abbreviate(tight);
        for (CellButton cell : new CellButton[]{rodScaleModern, rodScaleClassic}) {
            cell.setSize(cellHeight, folded ? 8 : 9, folded ? 0 : cellPadding, folded ? 11.5 : 11);
        }

        audioSync.setStage(stage);
        sizeCells(stage, audioSync.cell);
    }

    @Override
    public void fit(float width) {
        boolean narrow = narrowWindow || innerWidth(width) <= px(NARROW_SOUNDS);
        sound.show(sounds, !narrow);
        sound.show(singleSound, narrow);
        sound.show(swappedSounds, narrow);
        super.fit(width);
    }

    @Override
    public void setTexts(Texts texts) {
        super.setTexts(texts);
        sounds.setMirrored(texts.rightToLeft);
        singleSound.setMirrored(texts.rightToLeft);
    }

    /* ----------------------------------------------------------------------------- values */

    @Override
    void update() {
        boolean right = settings.firstBeatRight;
        TickSound current = settings.tickSound;
        firstBeat.choose(right);
        otherFirstBeat.showValue(texts.get(right ? "RIGHT" : "LEFT"), look.directionBadge(right),
            look.badgeInk(right ? Tone.AMBER : Tone.EMERALD));
        otherFirstBeat.setContentDescription(texts.get(right ? "First Beat Direction: Right. Switch to Left."
            : "First Beat Direction: Left. Switch to Right."));

        sounds.choose(current);
        alternating.setName(nameOf(TickSound.of(false, current.isSwapped())), texts);
        single.setName(nameOf(TickSound.of(true, current.isSwapped())), texts);
        singleSound.choose(current.isSingle());
        swappedSounds.setOn(current.isSwapped());
        nextSound.showValue(texts.get(nameOf(current)), look, toneOf(current));

        tiltToStart.setOn(settings.tiltToStart);
        preSwing.setOn(settings.preSwing);
        autoLatch.setOn(settings.autoLatch);
        tempoMarkings.setOn(settings.tempoMarkings);
        shadows.choose(settings.shadows);
        rodScaleModern.setOn(settings.rodScaleModern);
        rodScaleClassic.setOn(settings.rodScaleClassic);

        audioSync.update(settings, look);
    }
}
