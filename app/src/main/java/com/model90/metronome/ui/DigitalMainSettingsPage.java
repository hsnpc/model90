package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.DigitalMetronome;
import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Settings.Background;
import com.model90.metronome.Texts;
import com.model90.metronome.ui.PanelLook.Tone;

/** The usual settings of the digital models: model, size, beats, rhythms, control sounds, volume and colors. */
@SuppressLint("ViewConstructor")
final class DigitalMainSettingsPage extends SettingsPage {

    // Sizes in dp
    private static final float CELL_GAP = 6;
    private static final float COLOR_GAP = 5;
    private static final float SWATCH = 14;
    /** Width of the cell in front of the size slider. */
    private static final float MODEL_CELL = 126;
    private static final float MODEL_CELL_GAP = 8;

    private static final int FEW_BEATS = 6;
    private static final int MANY_BEATS = 12;

    private final Settings settings;
    private final ChoiceRow<Boolean> model;
    private final SettingRow modelRow;
    private final BadgeCell otherModel;
    private final RangeSetting size;
    private final CellRow sizeRow;
    private final ChoiceRow<Integer> maxBeats;
    private final SettingRow maxBeatsRow;
    private final WordButton basicRhythms;
    private final WordButton standardRhythms;
    private final WordButton extendedRhythms;
    private final ChoiceRow<Integer> rhythms;
    private final SettingRow rhythmsRow;
    private final ToggleCell controlSounds;
    private final ToggleCell backgroundPlay;
    private final BadgeCell otherMaxBeats;
    private final VolumeBar volume;
    private final Grid controls;
    private final SettingRow controlsRow;
    private final ChoiceRow<Background> background;
    private final SettingRow backgroundRow;
    private final ChoiceRow<String> oledBody;
    private final SettingRow oledBodyRow;
    private final ChoiceRow<String> oledScreen;
    private final SettingRow oledScreenRow;
    private final ChoiceRow<String> lcdBody;
    private final SettingRow lcdBodyRow;
    private final ChoiceRow<String> lcdBacklight;
    private final SettingRow lcdBacklightRow;
    private int stage;
    /** Height of the volume in the more generous stages, in dp. */
    private float volumeHeight;

    DigitalMainSettingsPage(Context context, Metronome metronome, int firstTightStage) {
        super(context, firstTightStage);
        settings = metronome.settings;
        DigitalMetronome digital = metronome.digital;

        model = ChoiceRow.words(context, digital::setLcd);
        model.add(false, WordButton.of(context, "OLED")).add(true, WordButton.of(context, "Retro LCD"));
        modelRow = new SettingRow(context, "Digital Model", model).keepWords();
        otherModel = BadgeCell.stepping(context, "Model", () -> digital.setLcd(!settings.lcd));
        size = new RangeSetting(context, "Metronome Size", "%",
            Settings.MIN_SIZE, Settings.MAX_SIZE, 100, digital::setSize);
        sizeRow = new CellRow(context, otherModel, MODEL_CELL, MODEL_CELL_GAP, size);

        maxBeats = ChoiceRow.words(context, digital::setMaxBeats);
        maxBeats.add(FEW_BEATS, WordButton.of(context, "6 Beats")).add(MANY_BEATS, WordButton.of(context, "12 Beats"));
        maxBeatsRow = new SettingRow(context, "Max Beats", maxBeats);
        basicRhythms = WordButton.of(context, "Basic 4");
        standardRhythms = WordButton.of(context, "Standard 6");
        extendedRhythms = WordButton.of(context, "Extended 9");
        rhythms = ChoiceRow.words(context, digital::setRhythmTier);
        rhythms.add(4, basicRhythms).add(6, standardRhythms).add(9, extendedRhythms);
        rhythmsRow = new SettingRow(context, "Rhythm Presets", "Rhythms", rhythms).keepWords();

        controlSounds = new ToggleCell(context, "Button Sound", 400, metronome::toggleControlSounds);
        backgroundPlay = new ToggleCell(context, "Background Play", 400, metronome::toggleBackgroundPlay);
        otherMaxBeats = BadgeCell.stepping(context, "Max Beats Short",
            () -> digital.setMaxBeats(hasManyBeats() ? FEW_BEATS : MANY_BEATS));
        volume = new VolumeBar(context, metronome);
        controls = new Grid(context, CELL_GAP, CELL_GAP);
        for (Block block : new Block[]{controlSounds, backgroundPlay, otherMaxBeats, volume}) controls.add(block);
        controlsRow = new SettingRow(context, "Controls", controls);

        background = backgrounds(COLOR_GAP, SWATCH, digital::setBackground);
        backgroundRow = new SettingRow(context, "Background", background).keepWords().keepSize();
        oledBody = oledBodies(digital);
        oledBodyRow = new SettingRow(context, "Body Color", oledBody).keepWords().keepSize();
        oledScreen = oledScreens(digital);
        oledScreenRow = new SettingRow(context, "OLED Theme", "Screen Color", oledScreen).keepWords().keepSize();
        lcdBody = lcdBodies(digital);
        lcdBodyRow = new SettingRow(context, "Body Color", lcdBody).keepWords().keepSize();
        lcdBacklight = lcdBacklights(digital);
        lcdBacklightRow = new SettingRow(context, "LCD Backlight", "Backlight", lcdBacklight).keepWords().keepSize();

        for (Block block : new Block[]{modelRow, sizeRow, maxBeatsRow, rhythmsRow, controlsRow}) add(block);
        for (SettingRow row : colorRows()) add(row);
    }

    private boolean hasManyBeats() {
        return settings.maxBeats == MANY_BEATS;
    }

    /* ----------------------------------------------------------------------------- colors */

    private SettingRow[] colorRows() {
        return new SettingRow[]{backgroundRow, oledBodyRow, oledScreenRow, lcdBodyRow, lcdBacklightRow};
    }

    private ChoiceRow<String> oledBodies(DigitalMetronome digital) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, digital::setOledBody)
            .add("silver", shaded("Natural Warm Titanium", "b8b4aa 76736b"))
            .add("black", plain("Matte Black", "1e2128"))
            .add("white", shaded("Brushed Aluminum", "dce2eb 8f99a8"))
            .add("navy", plain("Midnight Navy", "253b59"))
            .add("sage", shaded("Champagne Gold", "e5dac2 af9e7d"))
            .add("rose", shaded("Desert Sand Gold", "d7c0aa 9a826c"));
    }

    private ChoiceRow<String> oledScreens(DigitalMetronome digital) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, digital::setOledScreen)
            .add("cyan", divided("Cyan & Amber", "38bdf8 fbbf24"))
            .add("emerald", divided("Emerald & Gold", "34d399 facc15"))
            .add("violet", divided("Violet & Rose", "a78bfa f472b6"))
            .add("ice", divided("Ice White & Sky", "ffffff 38bdf8"))
            .add("crimson", divided("Crimson & Amber", "fb7185 fbbf24"));
    }

    private ChoiceRow<String> lcdBodies(DigitalMetronome digital) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, digital::setLcdBody)
            .add("charcoal", plain("Charcoal Gray", "2f3542"))
            .add("beige", plain("Vintage Beige", "ded6c1"))
            .add("black", plain("Classic Black", "15171c"))
            .add("olive", plain("Olive Drab", "4a5442"))
            .add("navy", plain("Classic Navy", "2b3a52"))
            .add("burgundy", plain("Burgundy", "5e2934"));
    }

    private ChoiceRow<String> lcdBacklights(DigitalMetronome digital) {
        return ChoiceRow.swatches(getContext(), COLOR_GAP, digital::setLcdBacklight)
            .add("sage", plain("Reflective Classic", "c8d1b6"))
            .add("green", plain("EL Green", "8ce890"))
            .add("amber", plain("Amber Glow", "f6bd58"))
            .add("ice", plain("Ice Blue", "93ddfd"))
            .add("white", plain("Pure White", "e8eef5"));
    }

    private SwatchButton plain(String name, String color) {
        return new SwatchButton(getContext(), name, Swatch.plain(color).diameter(SWATCH));
    }

    private SwatchButton shaded(String name, String colors) {
        return new SwatchButton(getContext(), name, Swatch.gradient(135, colors).diameter(SWATCH));
    }

    /** Two colors that meet in the middle. */
    private SwatchButton divided(String name, String colors) {
        return new SwatchButton(getContext(), name, Swatch.gradient(135, colors).stops(0.5f, 0.5f).diameter(SWATCH));
    }

    /* ----------------------------------------------------------------------------- stages */

    @Override
    void adaptTo(Metrics metrics) {
        volumeHeight = metrics.settingsControl;
        sizeVolume();
    }

    private void sizeVolume() {
        volume.setBarHeight(isTight(stage) ? 30 : volumeHeight);
    }

    @Override
    void setStage(int stage) {
        super.setStage(stage);
        this.stage = stage;
        boolean tight = isTight(stage);
        boolean tightest = stage == LAST_STAGE;

        show(modelRow, !tightest);
        if (stage < 3) modelRow.below(11, 5);
        else modelRow.beside(11, false, 184, 0.64f);
        model.setButtonSize(stage < 3 ? 28 : 24, 4, stage < 3 ? 4 : 2);
        sizeRow.show(otherModel, tightest);

        boolean folded = stage >= 2;
        show(maxBeatsRow, !folded);
        maxBeatsRow.below(12, 5);
        maxBeats.setButtonSize(28, 4, 4);
        if (folded) rhythmsRow.beside(11, false, 198, 0.66f);
        else rhythmsRow.below(11, 5);
        rhythmsRow.abbreviate(folded);
        rhythms.setButtonSize(folded ? 24 : 28, folded ? 2 : 4, folded ? 2 : 4);
        basicRhythms.setName(folded ? "Rhy4Short" : "Basic 4", texts);
        standardRhythms.setName(folded ? "Rhy6Short" : "Standard 6", texts);
        extendedRhythms.setName(folded ? "Rhy9Short" : "Extended 9", texts);

        if (stage == 0) controlsRow.below(12, 5);
        else controlsRow.withoutLabel();
        controls.show(otherMaxBeats, folded);
        controls.setWide(otherMaxBeats, !tightest);
        controls.setWide(volume, !folded);
        sizeVolume();
        sizeCells(stage, otherModel, controlSounds, backgroundPlay, otherMaxBeats);

        backgroundRow.beside(11, false, 162, 0.58f);
        background.setButtonSize(tight ? 29 : 30, 2, 2);

        show(oledBodyRow, !settings.lcd);
        show(oledScreenRow, !settings.lcd);
        show(lcdBodyRow, settings.lcd);
        show(lcdBacklightRow, settings.lcd);
        arrangeColors(oledBodyRow, oledBody, tight, 204, 0.70f, 29);
        arrangeColors(lcdBodyRow, lcdBody, tight, 204, 0.70f, 29);
        arrangeColors(oledScreenRow, oledScreen, stage >= 3, 180, 0.65f, 30);
        arrangeColors(lcdBacklightRow, lcdBacklight, stage >= 3, 180, 0.65f, 30);
    }

    @Override
    public void setTexts(Texts texts) {
        super.setTexts(texts);
        model.setMirrored(texts.rightToLeft);
        rhythms.setMirrored(texts.rightToLeft);
        modelRow.setMirrored(texts.rightToLeft);
        rhythmsRow.setMirrored(texts.rightToLeft);
        for (SettingRow row : colorRows()) row.setMirrored(texts.rightToLeft);
    }

    /* ----------------------------------------------------------------------------- values */

    @Override
    void update() {
        model.choose(settings.lcd);
        otherModel.showValue(settings.lcd ? "LCD" : "OLED", look, settings.lcd ? Tone.AMBER : Tone.SKY);
        size.setValue(settings.digitalSizePercent);
        maxBeats.choose(settings.maxBeats);
        otherMaxBeats.showValue(texts.get(hasManyBeats() ? "12BShort" : "6BShort"), look,
            hasManyBeats() ? Tone.AMBER : Tone.EMERALD);
        rhythms.choose(settings.rhythmTier);
        controlSounds.setOn(settings.controlSounds);
        backgroundPlay.setOn(settings.backgroundPlay);
        if (!volume.isUpToDate()) volume.update(look.volume(), texts, "Settings volume");
        background.choose(settings.background());
        oledBody.choose(settings.oledBody);
        oledScreen.choose(settings.oledScreen);
        lcdBody.choose(settings.lcdBody);
        lcdBacklight.choose(settings.lcdBacklight);
    }
}
