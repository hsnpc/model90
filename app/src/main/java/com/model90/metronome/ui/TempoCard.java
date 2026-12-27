package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import com.model90.metronome.MaelzelScale;
import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** Tempo with its steppers and slider, the Italian term, the beat lamps, and the language and help buttons. */
@SuppressLint("ViewConstructor")
final class TempoCard extends Panel implements Metronome.Listener {

    /** How much a tool button shows. */
    private enum Detail { FULL, TEXT, ICON }

    /** Ways to show the language and the help button, from generous to tight. */
    private static final Detail[][] TOOL_CHOICES = {
        {Detail.FULL, Detail.FULL}, {Detail.TEXT, Detail.TEXT}, {Detail.TEXT, Detail.ICON}, {Detail.ICON, Detail.ICON}
    };

    // Sizes in dp
    /** A slider shorter than this is left out. */
    private static final int MIN_SLIDER = 144;
    private static final int SLIDER_HEIGHT = 24;
    /** Space between the slider and the tools beside it. */
    private static final int SLIDER_GAP = 12;
    private static final int TOOL_GAP = 4;
    /** Space on both sides of the tools together when they stand between the stepper and the term. */
    private static final int TOOLS_MARGIN = 16;

    private final Metronome metronome;
    private final Settings settings;
    private final PushButton slower;
    private final PushButton faster;
    private final PushButton language;
    private final PushButton help;
    private final Slider slider;
    private final TempoStatus status;

    private CardLook look;
    private Metrics metrics;
    private Box card;
    private TextStyle bpmStyle;
    private TextStyle unitStyle;
    private float digits;

    // Set by arrange()
    private float bpmRight;
    private float bpmMiddle;
    private float statusWidth;

    TempoCard(Context context, Metronome metronome, Runnable openLanguages, Runnable openHelp) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        slower = new PushButton(context).font(600, 18, 0).repeatWhileHeld(() -> metronome.stepBpm(-1));
        faster = new PushButton(context).font(600, 18, 0).repeatWhileHeld(() -> metronome.stepBpm(1));
        slower.setLabel("−");
        faster.setLabel("+");
        language = new PushButton(context);
        help = new PushButton(context);
        language.setOnClickListener(view -> openLanguages.run());
        help.setOnClickListener(view -> openHelp.run());
        slider = new Slider(context, Settings.MIN_BPM, Settings.MAX_BPM, this::slideTo) {
            @Override
            void step(int direction) {
                metronome.stepBpm(direction);
            }
        };
        status = new TempoStatus(context, settings);
        for (View part : new View[]{slower, faster, slider, language, help}) addView(part);
        metronome.addListener(this);
        keepAsTexture();
    }

    /** Term and beat lamps, which belong on top of the card and are placed together with it. */
    View status() {
        return status;
    }

    /** The shadow reaches beyond the card and is therefore drawn by the screen. */
    void drawShadow(Canvas canvas) {
        card.drawShadow(canvas, getLeft(), getTop(), getRight(), getBottom());
    }

    private void slideTo(int bpm) {
        metronome.setBpm(bpm);
        slider.setValue(settings.bpm); // The scale snap may have chosen another tempo.
    }

    /* ------------------------------------------------------------------------- appearance */

    void setLook(CardLook look) {
        this.look = look;
        card = look.card();
        int ink = look.theme.ink;
        for (PushButton button : new PushButton[]{slower, faster, language, help}) {
            button.setSurface(look.button(), ink, ink);
        }
        slider.setColors(look.theme.accent, look.theme.track);
        status.setLook(look, metronome.shownBeat());
        invalidate();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if (!isReady()) return;
        if ((what & Metronome.TEMPO) != 0) {
            showTempo();
            invalidate();
        }
        if ((what & (Metronome.TEMPO | Metronome.BELL)) != 0) {
            float before = statusWidth;
            status.update(metronome.shownBeat());
            placeStatus();
            // Beside the stepper, the tools share the room that term and lamps leave.
            if (statusWidth != before && isShown() && !metrics.toolsBelow) requestLayout();
        }
        if ((what & Metronome.LANGUAGE) != 0) requestLayout();
    }

    @Override
    public void onBeat(Beat beat) {
        status.showBeat(beat);
    }

    private void showTempo() {
        String tempo = settings.bpm + " BPM";
        slider.setValue(settings.bpm);
        slider.setValueText(tempo);
        setContentDescription(tempo + ", " + MaelzelScale.termFor(settings.bpm).titleCase());
    }

    private void describe() {
        slider.setContentDescription(metronome.texts().get("Tempo"));
        slower.setContentDescription(metronome.texts().get("Decrease tempo (↓)"));
        faster.setContentDescription(metronome.texts().get("Increase tempo (↑)"));
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return look != null && metrics != null;
    }

    /** Adapts to the window and returns the height the card needs at the given width, both in pixels. */
    float fit(Metrics metrics, float width) {
        this.metrics = metrics;
        if (width - 2 * edge() <= px(288)) metrics.narrowTempoCard();
        boolean classic = settings.classic;
        float bpmSize = px(metrics.bpmSize);
        float tightening = (classic ? 0.01f : 0.04f) * bpmSize;
        bpmStyle = (classic ? TextStyle.serif(700, false, bpmSize) : TextStyle.sans(700, bpmSize))
            .spacing(-tightening).anchor(Anchor.END).color(look.theme.ink);
        digits = 3 * (bpmStyle.width("0") + tightening);
        float unitSize = px(metrics.unitSize);
        unitStyle = TextStyle.sans(600, unitSize).spacing(0.09 * unitSize).color(look.theme.inkSoft);
        status.fit(metrics);

        boolean below = areToolsBelow(width - 2 * edge());
        return 2 * (hairline() + px(metrics.tempoPaddingY)) + firstRow() + px(metrics.tempoRowGap) + secondRow(below);
    }

    private float edge() {
        return hairline() + px(metrics.tempoPaddingX);
    }

    private float firstRow() {
        return Math.max(px(Math.max(metrics.stepButtonHeight, metrics.bpmSize)), status.neededHeight());
    }

    private float secondRow(boolean toolsBelow) {
        return px(toolsBelow ? metrics.tool : SLIDER_HEIGHT);
    }

    private float numberWidth() {
        return digits + px(4) + unitStyle.width("BPM");
    }

    private float readoutWidth() {
        return Math.max(px(metrics.readout), numberWidth());
    }

    private float stepperWidth() {
        return 2 * px(metrics.stepButton + metrics.stepperGap) + readoutWidth();
    }

    /* What fits is decided in whole dp, so that it does not depend on the density of the screen. */

    private int wholeDp(float pixels) {
        return Math.round(pixels / density);
    }

    private int wholeDpUp(float pixels) {
        return (int) Math.ceil(pixels / density - 0.01);
    }

    private boolean areToolsBelow(float content) {
        return metrics.toolsBelow || neededWidth(TOOL_CHOICES[TOOL_CHOICES.length - 1]) > roomBesideStepper(content);
    }

    private int roomBesideStepper(float content) {
        return wholeDp(content) - wholeDp(stepperWidth()) - wholeDp(status.neededWidth()) - TOOLS_MARGIN;
    }

    private void show(PushButton button, String label, Icon icon, Detail detail) {
        button.icon(detail == Detail.TEXT ? null : icon, 17);
        button.setLabel(detail == Detail.ICON ? "" : label);
        button.setContentDescription(label);
    }

    private float toolWidth(PushButton button, Detail detail) {
        return detail == Detail.ICON ? px(34) : button.naturalWidth() + 2 * (px(8) + hairline());
    }

    /** Shows the tools that way and returns the width in dp that they need together. */
    private int neededWidth(Detail[] choice) {
        show(language, "Language", Icon.LANGUAGE, choice[0]);
        show(help, metronome.texts().get("Help"), Icon.HELP, choice[1]);
        return wholeDpUp(toolWidth(language, choice[0])) + TOOL_GAP + wholeDpUp(toolWidth(help, choice[1]));
    }

    /** The most generous choice that fits, preferably one that leaves room for the slider next to the tools. */
    private Detail[] chooseTools(int room, boolean besideSlider) {
        if (besideSlider) {
            for (Detail[] choice : TOOL_CHOICES) {
                if (neededWidth(choice) + SLIDER_GAP + MIN_SLIDER <= room) return choice;
            }
        }
        for (Detail[] choice : TOOL_CHOICES) {
            if (neededWidth(choice) <= room) return choice;
        }
        return TOOL_CHOICES[TOOL_CHOICES.length - 1];
    }

    @Override
    void arrange() {
        showTempo();
        describe();
        placeStatus();
        float left = edge();
        float content = width() - 2 * left;
        float top = hairline() + px(metrics.tempoPaddingY);
        float middle = top + firstRow() / 2;

        float button = px(metrics.stepButton);
        float buttonHeight = px(metrics.stepButtonHeight);
        place(slower, left, middle - buttonHeight / 2, button, buttonHeight);
        float readoutLeft = left + button + px(metrics.stepperGap);
        bpmRight = readoutLeft + (readoutWidth() - numberWidth()) / 2 + digits;
        bpmMiddle = middle;
        place(faster, left + stepperWidth() - button, middle - buttonHeight / 2, button, buttonHeight);

        boolean below = areToolsBelow(content);
        Detail[] choice = chooseTools(below ? wholeDp(content) : roomBesideStepper(content), below);
        int sliderRoom = below ? wholeDp(content) - neededWidth(choice) - SLIDER_GAP : wholeDp(stepperWidth());
        float languageWidth = toolWidth(language, choice[0]);
        float helpWidth = toolWidth(help, choice[1]);
        float tools = languageWidth + px(TOOL_GAP) + helpWidth;
        float gap = content - stepperWidth() - statusWidth;
        float toolsLeft = left + (below ? content - tools : stepperWidth() + (gap - tools) / 2);
        float toolHeight = px(metrics.tool);
        float secondTop = top + firstRow() + px(metrics.tempoRowGap);
        float toolsTop = below ? secondTop : middle - toolHeight / 2;
        place(language, toolsLeft, toolsTop, languageWidth, toolHeight);
        place(help, toolsLeft + languageWidth + px(TOOL_GAP), toolsTop, helpWidth, toolHeight);

        float range = px(wholeDp(stepperWidth()));
        if (below) range = Math.min(range, content - tools - px(SLIDER_GAP));
        slider.setVisibility(Math.min(wholeDp(stepperWidth()), sliderRoom) < MIN_SLIDER ? GONE : VISIBLE);
        place(slider, left, secondTop + (secondRow(below) - px(SLIDER_HEIGHT)) / 2, range, px(SLIDER_HEIGHT));
    }

    /** Puts term and lamps into the upper corner at the end of the card. */
    private void placeStatus() {
        statusWidth = status.neededWidth();
        float middle = hairline() + px(metrics.tempoPaddingY) + firstRow() / 2;
        status.placeInWindow(windowRight() - edge() - statusWidth, windowTop() + middle - status.neededHeight() / 2,
            statusWidth, status.neededHeight());
    }

    /* --------------------------------------------------------------------------- painting */

    @Override
    void paint(Canvas canvas) {
        card.drawWithoutShadow(canvas, 0, 0, getWidth(), getHeight());
        moveToExactCorner(canvas);
        float baseline = bpmStyle.baselineIn(bpmMiddle - px(metrics.bpmSize) / 2, px(metrics.bpmSize));
        bpmStyle.draw(canvas, String.valueOf(settings.bpm), bpmRight, baseline);
        unitStyle.draw(canvas, "BPM", bpmRight + px(4), baseline);
    }
}
