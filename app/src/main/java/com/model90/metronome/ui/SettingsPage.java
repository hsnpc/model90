package com.model90.metronome.ui;

import android.content.Context;

import com.model90.metronome.Settings.Background;
import com.model90.metronome.Texts;

/**
 * Settings below each other. There are six stages from generous to compact, in which more and more of them are
 * folded together or put beside their labels.
 */
abstract class SettingsPage extends Stack {

    static final int STAGES = 6;
    static final int LAST_STAGE = STAGES - 1;

    private final int firstTightStage;
    /** Both are set before the page shows anything. */
    PanelLook look;
    Texts texts;

    /** @param firstTightStage the stage from which on everything moves closer together */
    SettingsPage(Context context, int firstTightStage) {
        super(context, 0);
        this.firstTightStage = firstTightStage;
    }

    @Override
    public void setLook(PanelLook look) {
        super.setLook(look);
        this.look = look;
    }

    @Override
    public void setTexts(Texts texts) {
        super.setTexts(texts);
        this.texts = texts;
    }

    /** All settings are widened if one of them cannot do with the room there is. */
    @Override
    float columnWidth(float width) {
        float column = super.columnWidth(width);
        for (Block block : shownBlocks()) column = Math.max(column, block.smallestWidth());
        return column;
    }

    /** Chooses sizes that depend on the window. They show with the next fitting. */
    void adaptTo(Metrics metrics) {
    }

    /** Arranges the settings for one of the stages, 0 being the most generous. */
    void setStage(int stage) {
        boolean tight = isTight(stage);
        setSpacing(tight ? 6 : 9, tight ? 10 : 12, tight ? 7 : 10);
    }

    final boolean isTight(int stage) {
        return stage >= firstTightStage;
    }

    /** Gives cells the size that belongs to a stage. */
    final void sizeCells(int stage, CellButton... cells) {
        boolean tight = isTight(stage);
        for (CellButton cell : cells) cell.setSize(tight ? 30 : 34, 9, tight ? 3 : 4, 11);
    }

    /**
     * A choice between the backgrounds, which all models share.
     *
     * @param gap      space between the buttons in dp
     * @param diameter of the color samples in dp
     */
    final ChoiceRow<Background> backgrounds(float gap, float diameter, ChoiceRow.OnChoice<Background> onChoice) {
        return ChoiceRow.swatches(getContext(), gap, onChoice)
            .add(Background.LIGHT, background("Light", "f5f7fa cfd6e0", diameter))
            .add(Background.MID_LIGHT, background("Light Gray", "b9c1cd 848e9d", diameter))
            .add(Background.MID_DARK, background("Dark Gray", "525965 2b3038", diameter))
            .add(Background.DARK, background("Black", "252830 090a0d", diameter));
    }

    private SwatchButton background(String name, String colors, float diameter) {
        return new SwatchButton(getContext(), name, Swatch.gradient(135, colors).diameter(diameter));
    }

    /**
     * Puts color samples below their label or, to save height, beside it.
     *
     * @param width  greatest width of the samples beside the label in dp
     * @param share  their greatest share in the width of the row
     * @param height of the buttons beside the label in dp
     */
    static void arrangeColors(SettingRow row, ChoiceRow<String> colors, boolean beside,
                              float width, float share, float height) {
        if (beside) row.beside(11, false, width, share);
        else row.below(11, 5);
        row.abbreviate(beside);
        colors.setButtonSize(beside ? height : 34, 2, 2);
    }

    /** Shows the current values. */
    abstract void update();
}
