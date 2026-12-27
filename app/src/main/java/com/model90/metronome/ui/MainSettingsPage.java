package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Settings.Background;
import com.model90.metronome.Texts;
import com.model90.metronome.ui.PanelLook.Tone;

/** The usual settings of the mechanical models: model, sizes, colors, control sounds and bell. */
@SuppressLint("ViewConstructor")
final class MainSettingsPage extends SettingsPage {

    /** Space between two cells or two swatches of the background, in dp. */
    private static final float GAP = 6;
    /** Space between two other swatches, in dp. */
    private static final float COLOR_GAP = 5;
    /** A bell mode explains itself with its steps if the row is wider than this, in dp. */
    private static final float HINT_WIDTH = 275;

    private final Settings settings;
    private final ChoiceRow<Boolean> model;
    private final SettingRow modelRow;
    private final RangeSetting swing;
    private final RangeSetting size;
    private final ToggleCell controlSounds;
    private final ToggleCell backgroundPlay;
    private final BadgeCell otherBellMode;
    private final BadgeCell otherModel;
    private final Grid cells;
    private final SnapAndVolume snapAndVolume;
    private final Stack controls;
    private final SettingRow controlsRow;
    private final WordButton basicBell;
    private final WordButton extendedBell;
    private final ChoiceRow<Boolean> bellMode;
    private final SettingRow bellModeRow;
    private final ChoiceRow<Background> background;
    private final SettingRow backgroundRow;
    private final ChoiceRow<String> body;
    private final SettingRow bodyRow;
    private final ChoiceRow<String> wood;
    private final SettingRow woodRow;
    private final ChoiceRow<String> pendulum;
    private final SettingRow pendulumRow;
    private final ChoiceRow<String> parts;
    private final SettingRow partsRow;

    MainSettingsPage(Context context, Metronome metronome) {
        super(context, LAST_STAGE);
        settings = metronome.settings;

        model = ChoiceRow.words(context, metronome::setClassic);
        model.add(false, WordButton.of(context, "Modern")).add(true, WordButton.of(context, "ModelClassic"));
        modelRow = new SettingRow(context, "Model", model).keepWords();

        swing = new RangeSetting(context, "Pendulum Swing", "°",
            Settings.MIN_SWING, Settings.MAX_SWING, 35, metronome::setSwing);
        size = new RangeSetting(context, "Metronome Size", "%",
            Settings.MIN_SIZE, Settings.MAX_SIZE, 100, metronome::setSize);
        Grid sliders = new Grid(context, 12, 0);
        sliders.add(swing);
        sliders.add(size);

        controlSounds = new ToggleCell(context, "Ratchet Sound", metronome::toggleControlSounds);
        backgroundPlay = new ToggleCell(context, "Background Play", metronome::toggleBackgroundPlay);
        otherBellMode = BadgeCell.stepping(context, "Bell Mode",
            () -> metronome.setExtendedBell(!settings.extendedBell));
        otherModel = BadgeCell.stepping(context, "Model", () -> metronome.setClassic(!settings.classic));
        cells = new Grid(context, GAP, GAP);
        for (Block cell : new Block[]{controlSounds, backgroundPlay, otherBellMode, otherModel}) cells.add(cell);
        snapAndVolume = new SnapAndVolume(context, metronome);
        controls = new Stack(context, GAP);
        controls.add(cells);
        controls.add(snapAndVolume);
        controlsRow = new SettingRow(context, "Controls", controls);

        basicBell = WordButton.onOneLine(context, "Basic", 11).hint("(0, 2, 3, 4, 6)");
        extendedBell = WordButton.onOneLine(context, "Extended", 11).hint("(0, 2~12)");
        bellMode = ChoiceRow.words(context, metronome::setExtendedBell);
        bellMode.add(false, basicBell).add(true, extendedBell);
        bellModeRow = new SettingRow(context, "Bell Mode", bellMode);

        background = backgrounds(GAP, Swatch.DIAMETER, choice -> {
            metronome.setBackground(choice);
            metronome.click(3100, 0.18);
        });
        backgroundRow = new SettingRow(context, "Background", background);
        body = bodyColors(metronome);
        bodyRow = new SettingRow(context, "Body Color", body).keepWords();
        wood = woods(metronome);
        woodRow = new SettingRow(context, "Body Color", wood).keepWords();
        pendulum = pendulumColors(metronome);
        pendulumRow = new SettingRow(context, "Pendulum Color", pendulum).keepWords();
        parts = metals(metronome);
        partsRow = new SettingRow(context, "Parts Color", parts).keepWords();

        for (Block block : new Block[]{modelRow, sliders, controlsRow, bellModeRow, backgroundRow}) add(block);
        for (Block block : new Block[]{bodyRow, woodRow, pendulumRow, partsRow}) add(block);
    }

    /* ----------------------------------------------------------------------------- colors */

    private ChoiceRow<String> bodyColors(Metronome metronome) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, metronome::setBody)
            .add("black", plain("Black", "333741"))
            .add("ivory", plain("Ivory", "e9dec7"))
            .add("pink", plain("Pink", "e0a6ba"))
            .add("blue", plain("Light Blue", "99bad5"))
            .add("light-wood", plain("Light Wood", "cc9d69"))
            .add("dark-wood", plain("Dark Wood", "643e2c"));
    }

    private ChoiceRow<String> woods(Metronome metronome) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, metronome::setWood)
            .add("walnut", shaded("Walnut", "a87444 5c371a"))
            .add("oak", shaded("Light Oak", "dfb478 8f612c"))
            .add("maple", shaded("Maple", "f5dfc0 b89060"))
            .add("cherry", shaded("Cherry", "cd7952 6e2f16"))
            .add("mahogany", shaded("Mahogany", "964331 421209"))
            .add("ebony", shaded("Ebony", "4e4b48 171615"));
    }

    private ChoiceRow<String> pendulumColors(Metronome metronome) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, metronome::setPendulumColor)
            .add("silver", polished("Silver", "7c8490 f9fafb 858d98"))
            .add("gray", polished("Gray", "3c434f c3cbd8 58606e"))
            .add("black", polished("Black", "07090c 9aa4b6 161920", 0, 0.46f, 1))
            .add("red", polished("Red", "760e24 ff676b ad142a"))
            .add("blue", polished("Blue", "103f82 72c9fa 175ca6"))
            .add("rainbow", polished("Rainbow", "efc16c aa71b6 4489ce 4cb5a1", 0, 0.38f, 0.68f, 1));
    }

    private ChoiceRow<String> metals(Metronome metronome) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, metronome::setParts)
            .add("brass", polished("Brass", "8f6d2e fff4d2 b58f44"))
            .add("copper", polished("Copper", "783118 ffe7da bc5d38"))
            .add("bronze", polished("Bronze", "3d2a14 eed7b5 73532d"))
            .add("silver", polished("Silver", "7c8490 f9fafb 858d98"))
            .add("iron", polished("Cast Iron", "1d2026 858e9d 2d323b"));
    }

    private SwatchButton plain(String name, String color) {
        return new SwatchButton(getContext(), name, Swatch.plain(color));
    }

    private SwatchButton shaded(String name, String colors) {
        return new SwatchButton(getContext(), name, Swatch.gradient(135, colors));
    }

    private SwatchButton polished(String name, String colors, float... stops) {
        Swatch swatch = Swatch.gradient(130, colors);
        return new SwatchButton(getContext(), name, stops.length > 0 ? swatch.stops(stops) : swatch);
    }

    /* ----------------------------------------------------------------------------- stages */

    @Override
    void adaptTo(Metrics metrics) {
        snapAndVolume.setSnapHeight(metrics.settingsControl);
    }

    @Override
    void setStage(int stage) {
        super.setStage(stage);
        boolean folded = stage >= 3;
        boolean tight = stage == LAST_STAGE;

        show(modelRow, !tight);
        if (stage < 4) modelRow.below(11, 5);
        else modelRow.beside(11, false, 176, 0.64f);
        model.setButtonSize(stage < 4 ? 28 : 24, 4, stage < 4 ? 4 : 2);
        model.setMirrored(texts.rightToLeft && stage >= 4);

        if (folded) controlsRow.withoutLabel();
        else controlsRow.below(12, 5);
        controls.show(snapAndVolume, stage < 2);
        cells.show(otherBellMode, folded);
        cells.setWide(otherBellMode, !tight);
        cells.show(otherModel, tight);
        sizeCells(stage, controlSounds, backgroundPlay, otherBellMode, otherModel);

        show(bellModeRow, !folded);
        bellModeRow.below(12, 5);
        bellMode.setButtonSize(28, 4, 4);

        backgroundRow.below(11, 0);
        backgroundRow.limitControl(168, 0.60f);

        boolean classic = settings.classic;
        show(bodyRow, !classic);
        show(woodRow, classic);
        show(pendulumRow, !classic);
        show(partsRow, classic);
        arrangeColors(bodyRow, body, tight, 204, 0.70f, 28);
        arrangeColors(woodRow, wood, tight, 204, 0.70f, 28);
        arrangeColors(pendulumRow, pendulum, stage >= 4, 204, 0.70f, 30);
        arrangeColors(partsRow, parts, stage >= 4, 192, 0.66f, 30);
    }

    @Override
    public void setTexts(Texts texts) {
        super.setTexts(texts);
        for (SettingRow row : new SettingRow[]{modelRow, backgroundRow, bodyRow, woodRow, pendulumRow, partsRow}) {
            row.setMirrored(texts.rightToLeft);
        }
    }

    @Override
    public void fit(float width) {
        boolean showHint = innerWidth(width) > px(HINT_WIDTH);
        basicBell.showHint(showHint);
        extendedBell.showHint(showHint);
        super.fit(width);
    }

    /* ----------------------------------------------------------------------------- values */

    @Override
    void update() {
        model.choose(settings.classic);
        swing.setValue(settings.swingDegrees);
        size.setValue(settings.sizePercent);
        controlSounds.setOn(settings.controlSounds);
        backgroundPlay.setOn(settings.backgroundPlay);
        String bell = texts.get(settings.extendedBell ? "Extended" : "Basic");
        otherBellMode.showValue(bell, look, toneOf(settings.extendedBell));
        otherModel.showValue(texts.get(settings.classic ? "ModelClassic" : "Modern"), look, toneOf(settings.classic));
        snapAndVolume.update();
        bellMode.choose(settings.extendedBell);
        background.choose(settings.background());
        body.choose(settings.body);
        wood.choose(settings.wood);
        pendulum.choose(settings.pendulum);
        parts.choose(settings.parts);
    }

    private static Tone toneOf(boolean second) {
        return second ? Tone.AMBER : Tone.EMERALD;
    }
}
