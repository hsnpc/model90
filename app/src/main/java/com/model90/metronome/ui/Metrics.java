package com.model90.metronome.ui;

import static com.model90.metronome.Numbers.clamp;

/** Sizes that depend on the window, all in dp. */
final class Metrics {

    private final float width;

    /** Metronome on the left and controls on the right, instead of one below the other. */
    final boolean sideBySide;
    /** Second row of the tempo card for the slider and the tool buttons. */
    final boolean toolsBelow;
    /** Large screen in landscape, probably with a keyboard. */
    final boolean desktop;

    // Around and between the cards
    final float paddingX;
    final float paddingY;
    final float gapX;
    final float gapY;

    // Tempo card
    float tempoPaddingX = 14;
    float tempoPaddingY = 8;
    float tempoRowGap = 6;
    float stepButton = 36;
    float stepButtonHeight;
    float stepperGap = 6;
    float readout = 70;
    float bpmSize = 30;
    float unitSize = 10;
    float termSize = 11;
    float termSpacing = 0.05f;
    float termPaddingX = 8;
    float termPaddingY = 2;
    float lampGap = 8;
    float lampPadding = 4;
    float tool = 34;

    // Control card
    float controlPadding = 10;
    float controlPaddingY = 10;
    float controlGap = 8;
    float bigButton = 44;
    float bellButton = 28;

    // Settings panels
    private static final float SETTINGS_WIDTH = 332;
    private static final int SMALLEST_SETTINGS = 156;
    private static final int GREATEST_SETTINGS = 600;
    /** Distance from the right edge of the window while the controls stand beside the metronome. */
    final float settingsRight;
    /** Height of the button for the scale snap or, in the settings of the digital models, of the volume. */
    final float settingsControl;
    /** Whether the header has to do with short labels. */
    final boolean shortSettingsLabels;
    /** Whether the four beat sounds have to be divided into two pairs. */
    final boolean pairedSounds;

    // While the cards are hidden
    final float hiddenUnitSize;
    final float hiddenTopExtra;

    Metrics(float windowWidth, float windowHeight) {
        width = roundAsBrowsers(windowWidth);
        float height = roundAsBrowsers(windowHeight);
        boolean landscape = width > height;
        boolean wide = width >= 640;
        boolean narrow = width <= 360;
        boolean compact = landscape && width >= 480 && (width <= 1023 || height <= 500);
        boolean flat = landscape && height <= 300;
        desktop = landscape && width >= 1024 && !compact;
        sideBySide = desktop || compact;
        toolsBelow = landscape || width <= 450;

        if (wide) {
            tempoPaddingX = 16;
            tempoPaddingY = 12;
            stepButton = 40;
            stepperGap = 10;
            readout = 92;
            bpmSize = 36;
            unitSize = 12;
            termSize = 12;
            termPaddingX = 12;
            termPaddingY = 4;
            controlPadding = 14;
            controlGap = 12;
            bigButton = 48;
            bellButton = 32;
        }
        if (desktop) {
            tempoPaddingX = 20;
            tempoPaddingY = 20;
            bpmSize = 48;
            controlPadding = 20;
            controlGap = 16;
            bigButton = 56;
        }
        if (narrow) {
            tempoPaddingX = 8;
            readout = 66;
            termPaddingX = 5;
            termSize = 10;
        }
        if (compact) {
            tempoPaddingX = 12;
            tempoPaddingY = 8;
            stepButton = 36;
            stepperGap = 6;
            readout = 70;
            bpmSize = 30;
            unitSize = 10;
            termSize = 11;
            termPaddingX = 8;
            termPaddingY = 2;
            controlPadding = 8;
            controlGap = 6;
            bigButton = 42;
        }
        stepButtonHeight = stepButton;
        controlPaddingY = controlPadding;
        if (flat) {
            tempoPaddingY = 5;
            tempoRowGap = 4;
            stepButtonHeight = 32;
            tool = 32;
            controlPaddingY = 5;
            controlGap = 4;
            bigButton = 36;
        }

        paddingX = compact ? 12 : desktop ? 32 : narrow ? 8 : wide ? 20 : 12;
        paddingY = flat ? 4 : compact ? 6 : desktop ? 24 : wide ? 12 : 8;
        gapX = flat ? 12 : compact ? 16 : 40;
        gapY = flat ? 4 : compact ? 6 : desktop ? 16 : wide ? 10 : 6;
        settingsRight = compact ? 12 : 32;
        settingsControl = wide ? 36 : 34;
        shortSettingsLabels = narrow;
        pairedSounds = width <= 340;
        hiddenUnitSize = wide ? 18 : 15;
        hiddenTopExtra = narrow && height <= 700 ? 121 - paddingY : 0;
    }

    /** Browsers measure in steps of 1/64, so a window reaches a limit even if its size is not quite exact. */
    static float roundAsBrowsers(float size) {
        return Math.round(size * 64) / 64f;
    }

    /** Width of the column with the controls when they stand beside the metronome. */
    float controlColumn(float available) {
        if (desktop) return clamp(available * 0.36f + 48, 394, 440);
        return clamp(width * 0.46f, 284, 370);
    }

    /** Width of the settings panel; {@code available} is that of the control card or of the window. */
    float settingsWidth(float available) {
        if (sideBySide && !desktop) return Math.min(SETTINGS_WIDTH, clamp(width * 0.46f, 284, 370));
        return Math.min(SETTINGS_WIDTH, available);
    }

    /** Greatest height of the settings panel in the middle of a window of the given height. */
    int settingsRoom(float height, float safeTop, float safeBottom) {
        float above = paddingY + safeTop;
        float below = paddingY + safeBottom;
        if (width >= 1024) {
            above = Math.max(12, above - 12);
            below = Math.max(12, below - 12);
        }
        return settingsHeight(Math.round(height) - above - below - 4);
    }

    /** Greatest height of the settings panel above the control card, which starts at the given height. */
    int settingsRoomAbove(float cardTop, float safeTop) {
        return settingsHeight(cardTop - paddingY - safeTop - 10);
    }

    /** Greatest height of a settings panel that has the given room. */
    static int settingsHeight(float room) {
        return Math.max(SMALLEST_SETTINGS, (int) Math.floor(Math.min(GREATEST_SETTINGS, room)));
    }

    /** Tightens the tempo card when its content is very narrow. */
    void narrowTempoCard() {
        stepperGap = 5;
        stepButton = 34;
        stepButtonHeight = Math.min(stepButtonHeight, 34);
        readout = 66;
        bpmSize = 28;
        termPaddingX = 6;
        termPaddingY = 2;
        termSize = 10;
        termSpacing = 0.03f;
        lampGap = 5;
        lampPadding = 2;
    }
}
