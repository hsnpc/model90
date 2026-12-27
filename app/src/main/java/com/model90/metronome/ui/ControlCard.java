package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.white;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/** Start and tap buttons, bell, scale snap, volume, and the way into the settings. */
@SuppressLint("ViewConstructor")
final class ControlCard extends Panel implements Metronome.Listener {

    /** What the buttons of the card open. */
    interface Actions {
        void toggleSettings();

        void hideControls();

        void openAbout();
    }

    private static final int TAP_PULSE_MS = 110;
    /** Greatest step of the extended bell setting. */
    private static final int LAST_BELL_STEP = 11;
    private static final String GESTURES = "Drag weight · Turn key · Pull bell lever";
    private static final String KEYS = "Space · ↑↓ · B · T · S";

    private final Metronome metronome;
    private final Settings settings;
    private final PushButton play;
    private final PushButton tap;
    private final PushButton options;
    private final BellRow bellRow;
    private final SnapButton snap;
    private final VolumeBar volume;
    private final PushButton hide;
    private final PushButton about;
    private final Paint line = new Paint();
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable endTapPulse;

    private CardLook look;
    private Metrics metrics;
    private Box card;
    private boolean settingsOpen;

    // Set by fit(), in pixels
    private float contentWidth;
    private float bellRowHeight;

    ControlCard(Context context, Metronome metronome, Actions actions) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        play = new PushButton(context).font(800, 14, 0.35f).smallest(10.2f).wrapsFirst().iconShrinks();
        tap = new PushButton(context).font(800, 12, 0.3f).icon(Icon.TAP, 17).padding(4);
        endTapPulse = () -> tap.setIconScale(1);
        options = new PushButton(context).font(800, 12, 0.3f).icon(Icon.SETTINGS, 17).padding(3).wrapsFirst();
        bellRow = new BellRow(context);
        snap = new SnapButton(context);
        volume = new VolumeBar(context, metronome);
        hide = new PushButton(context).icon(Icon.HIDE, 17);
        about = new PushButton(context).icon(Icon.INFO, 17);
        play.setOnClickListener(view -> metronome.togglePlay());
        tap.setOnClickListener(view -> metronome.tapTempo());
        options.setOnClickListener(view -> actions.toggleSettings());
        hide.setOnClickListener(view -> actions.hideControls());
        about.setOnClickListener(view -> actions.openAbout());
        for (View part : new View[]{play, tap, options, bellRow, snap, volume, hide, about}) addView(part);
        metronome.addListener(this);
        keepAsTexture();
    }

    /** The shadow reaches beyond the card and is therefore drawn by the screen. */
    void drawShadow(Canvas canvas) {
        card.drawShadow(canvas, getLeft(), getTop(), getRight(), getBottom());
    }

    /* ------------------------------------------------------------------------- appearance */

    void setLook(CardLook look) {
        this.look = look;
        card = look.card();
        if (metrics != null) update();
    }

    /** Marks the settings button while its panel is open. */
    void setSettingsOpen(boolean open) {
        settingsOpen = open;
        updateButtons();
    }

    View settingsButton() {
        return options;
    }

    View hideButton() {
        return hide;
    }

    private void update() {
        updateButtons();
        bellRow.update();
        snap.update();
        updateVolume();
        invalidate();
    }

    private void updateButtons() {
        int ink = look.theme.ink;
        boolean playing = metronome.isPlaying();
        play.icon(playing ? Icon.STOP : Icon.PLAY, 20);
        play.setSurface(look.playButton(playing), look.playInk(playing), look.playInk(playing));
        boolean rightToLeft = metronome.texts().rightToLeft;
        play.setLabel(text(playing ? "Stop" : "Start"), rightToLeft);
        tap.setSurface(look.button(), ink, look.theme.spark);
        tap.setLabel(text(contentWidth <= px(320) ? "Tap" : "Tap Tempo"), rightToLeft);
        tap.setContentDescription(text("Tap Tempo"));
        options.setSurface(settingsOpen ? look.activeButton(false) : look.button(), ink,
            settingsOpen ? look.theme.spark : ink);
        options.setLabel(text("Settings"), rightToLeft);
        options.setExpanded(settingsOpen);
        hide.setSurface(look.button(), ink, ink);
        hide.setContentDescription(text("Hide UI"));
        about.setSurface(look.button(), ink, ink);
        about.setContentDescription(text("App information"));
    }

    private void updateVolume() {
        volume.update(look.volume(), metronome.texts(), "Volume");
    }

    private String text(String key) {
        return metronome.texts().get(key);
    }

    @Override
    public void onMetronomeChanged(int what) {
        if (!isReady()) return;
        if ((what & Metronome.TAP) != 0) {
            removeCallbacks(endTapPulse);
            tap.setIconScale(1.15f);
            postDelayed(endTapPulse, TAP_PULSE_MS);
        }
        if ((what & (Metronome.PLAYBACK | Metronome.LANGUAGE)) != 0) updateButtons();
        if ((what & (Metronome.BELL | Metronome.LANGUAGE)) != 0) bellRow.update();
        if ((what & (Metronome.SNAP | Metronome.LANGUAGE)) != 0) snap.update();
        if ((what & (Metronome.VOLUME | Metronome.LANGUAGE)) != 0) updateVolume();
        if ((what & Metronome.LANGUAGE) != 0) requestLayout(); // Labels can need another height.
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return look != null && metrics != null;
    }

    /** Adapts to the window and returns the height the card needs at the given width, both in pixels. */
    float fit(Metrics metrics, float width) {
        this.metrics = metrics;
        contentWidth = width - 2 * edge();
        snap.update();
        float bellHeight = Math.max(px(36), px(metrics.bellButton) + 2 * (px(4) + hairline()));
        bellRowHeight = Math.max(bellHeight, snap.heightAt(column()));
        return 2 * (hairline() + px(metrics.controlPaddingY)) + px(metrics.bigButton) + bellRowHeight + px(36)
            + 2 * px(metrics.controlGap) + (metrics.desktop ? px(metrics.controlGap) + hintHeight() : 0);
    }

    private float edge() {
        return hairline() + px(metrics.controlPadding);
    }

    /** Width of one of three columns. */
    private float column() {
        return (contentWidth - 2 * px(8)) / 3;
    }

    @Override
    void arrange() {
        update();
        float left = edge();
        float column = column();
        float second = left + column + px(8);
        float third = second + column + px(8);
        float y = hairline() + px(metrics.controlPaddingY);

        place(play, left, y, column, px(metrics.bigButton));
        place(tap, second, y, column, px(metrics.bigButton));
        place(options, third, y, column, px(metrics.bigButton));
        y += px(metrics.bigButton) + px(metrics.controlGap);
        place(bellRow, left, y, 2 * column + px(8), bellRowHeight);
        place(snap, third, y, column, bellRowHeight);
        y += bellRowHeight + px(metrics.controlGap);
        place(volume, left, y, 2 * column + px(8), px(36));
        float half = (column - px(6)) / 2;
        place(hide, third, y, half, px(36));
        place(about, third + half + px(6), y, half, px(36));
    }

    @Override
    void paint(Canvas canvas) {
        card.drawWithoutShadow(canvas, 0, 0, getWidth(), getHeight());
        if (metrics.desktop) paintKeyboardHint(canvas);
    }

    /* ---------------------------------------------------------------------- keyboard hint */

    private TextStyle hintStyle() {
        return TextStyle.sans(400, px(10)).color(hex("a1a1aa"));
    }

    private float gestureRoom() {
        return contentWidth - hintStyle().width(text(KEYS)) - px(8);
    }

    /** The gestures give way if there is not enough room for them and the keys. */
    private TextStyle gestureStyle() {
        TextStyle style = hintStyle();
        float room = gestureRoom();
        float width = style.width(text(GESTURES));
        if (width > room + density) {
            double size = Math.max(8.5, Math.floor(10 * room / (width * 0.98) * 10) / 10);
            style.size(px(size)).spacing(-0.02 * px(size));
        }
        return style;
    }

    private float hintHeight() {
        float height = Math.max(hintStyle().lineHeight(text(KEYS)), gestureStyle().lineHeight(text(GESTURES)));
        return hairline() + px(4) + height;
    }

    /** Large screens have room for a line about the gestures and the keys. */
    private void paintKeyboardHint(Canvas canvas) {
        float top = height() - hairline() - px(metrics.controlPaddingY) - hintHeight();
        line.setColor(white(0.05));
        canvas.drawRect(snapped(edge(), top, contentWidth, hairline()), line);

        moveToExactCorner(canvas);
        top += hairline() + px(4);
        TextStyle keyStyle = hintStyle().anchor(Anchor.END);
        keyStyle.draw(canvas, text(KEYS), width() - edge(), top + keyStyle.ascent(text(KEYS)));
        TextStyle gestureStyle = gestureStyle();
        canvas.clipRect(edge(), 0, edge() + gestureRoom(), height());
        gestureStyle.draw(canvas, text(GESTURES), edge(), top + gestureStyle.ascent(text(GESTURES)));
    }

    /* ------------------------------------------------------------------------------- bell */

    /** Beats between two bells, as buttons for the traditional steps or as a slider up to 12. */
    private final class BellRow extends Panel {
        private static final float GAP = 2;
        private static final float SLIDER_HEIGHT = 24;
        private final PushButton[] steps = new PushButton[Settings.BASIC_BELLS.length];
        private final Slider slider;
        private Box well;
        private TextStyle title;
        private TextStyle number;
        private String label = "";

        BellRow(Context context) {
            super(context);
            slider = new Slider(context, 0, LAST_BELL_STEP, step -> metronome.setBellBeats(settings.bellSteps()[step]));
            addView(slider);
            for (int i = 0; i < steps.length; i++) {
                int beats = Settings.BASIC_BELLS[i];
                steps[i] = new PushButton(context).font(700, 12, 0).padding(0).smallest(12).pressedScale(1);
                steps[i].setOnClickListener(view -> metronome.setBellBeats(beats));
                addView(steps[i]);
            }
        }

        void update() {
            well = look.well();
            title = TextStyle.sans(800, px(11.5)).color(look.theme.ink);
            number = TextStyle.sans(700, px(12)).color(look.theme.spark).anchor(Anchor.END);
            label = text("Bell");
            slider.setColors(look.theme.accent, look.theme.track);
            slider.setValue(settings.extendedBell ? settings.bellStep() : 0);
            slider.setValueText(metronome.bellDescription());
            slider.setContentDescription(text("Beats between bells"));
            slider.setVisibility(settings.extendedBell ? VISIBLE : GONE);
            for (int i = 0; i < steps.length; i++) updateStep(steps[i], Settings.BASIC_BELLS[i]);
            if (width() > 0) arrange();
            invalidate();
        }

        private void updateStep(PushButton step, int beats) {
            boolean chosen = beats == settings.bellBeats;
            step.setSurface(chosen ? look.selectedStep() : null,
                chosen ? look.selectedStepInk() : look.theme.inkSoft, 0);
            step.setLabel(String.valueOf(beats));
            step.setContentDescription(text("Bell accent") + " " + beats);
            step.setChecked(chosen);
            step.setVisibility(settings.extendedBell ? GONE : VISIBLE);
        }

        @Override
        boolean isReady() {
            return title != null;
        }

        private float titleLeft() {
            return hairline() + px(8 + 14 + 4);
        }

        private float dividerLeft() {
            return titleLeft() + title.width(label) + px(7);
        }

        private float stepsLeft() {
            return dividerLeft() + hairline() + px(1 + 6);
        }

        private float stepsRight() {
            return width() - hairline() - px(5);
        }

        @Override
        void arrange() {
            float left = stepsLeft() + px(2);
            float valueWidth = px(2.4 * 12);
            place(slider, left, (height() - px(SLIDER_HEIGHT)) / 2, stepsRight() - px(2) - valueWidth - px(5) - left,
                px(SLIDER_HEIGHT));
            float stepWidth = (stepsRight() - stepsLeft() - (steps.length - 1) * px(GAP)) / steps.length;
            float stepHeight = px(metrics.bellButton);
            float stepTop = (height() - stepHeight) / 2;
            for (int i = 0; i < steps.length; i++) {
                place(steps[i], stepsLeft() + i * (stepWidth + px(GAP)), stepTop, stepWidth, stepHeight);
            }
        }

        @Override
        void paint(Canvas canvas) {
            well.draw(canvas, 0, 0, getWidth(), getHeight());
            float middle = height() / 2;
            float half = Math.max(px(14), title.lineHeight(label)) / 2;
            line.setColor(look.theme.classic ? fade(look.theme.metal[1], 0.34) : fade(look.theme.ink, 0.18));
            canvas.drawRect(snapped(dividerLeft(), middle - half, hairline(), 2 * half), line);

            moveToExactCorner(canvas);
            Icon.BELL.draw(canvas, hairline() + px(8), middle - px(7), px(14), look.theme.spark, iconPaint);
            title.drawCentred(canvas, label, titleLeft(), middle);
            if (!settings.extendedBell) return;
            number.drawCentred(canvas, String.valueOf(settings.bellBeats), stepsRight() - px(2), middle);
        }
    }

    /* ------------------------------------------------------------------------- scale snap */

    /** Ties the tempo to the marks of the scale; drops its icon or its label when space gets tight. */
    private final class SnapButton extends CheckButton {
        /** Room for the label in dp. */
        private float room;

        SnapButton(Context context) {
            super(context, 4);
            font(600, 11, 0);
            setOnClickListener(view -> metronome.toggleSnap());
        }

        void update() {
            boolean on = settings.snap;
            boolean iconOnly = contentWidth <= px(240);
            boolean labelOnly = !iconOnly && contentWidth <= px(315);
            setMark(on ? new CheckMark(density, look.theme.spark, look.theme.spark, look.theme.sparkInk)
                : new CheckMark(density, look.theme.checkBorder, 0, 0), on);
            icon(labelOnly ? null : on ? Icon.MAGNET_ON_SCALE : Icon.MAGNET_OFF, 16);
            setSurface(on ? look.activeButton(true) : look.button(),
                on || !look.theme.classic ? look.theme.ink : look.theme.inkSoft,
                on ? look.theme.spark : hex("a1a1aa"));
            setLabel(iconOnly ? "" : text("Scale Snap"), metronome.texts().rightToLeft);
            setContentDescription(text("Scale Snap"));
        }

        /** A long label first shrinks a little, then takes the place of the icon, shrinks again and wraps. */
        @Override
        void fitLabel(float inner) {
            int needed = Math.round(labelWidth());
            room = inner - 2 * 6 - 4 - CheckMark.SIZE - (hasIcon() ? 16 + 4 : 0);
            if (needed <= Math.round(room) + 1) return;
            double fitting = 11 * Math.round(room) / (needed * 0.97);
            if (fitting >= 9.3) {
                useSize(fitting, Label.TIGHT);
                return;
            }
            if (hasIcon()) {
                leaveIconOut();
                room += 16 + 4;
                if (needed <= Math.round(room) + 1) return;
            }
            fitting = 11 * Math.round(room) / (needed * 0.975);
            if (fitting >= 9.2) {
                useSize(fitting, Label.TIGHT);
            } else {
                useSize(9.4, Label.WRAPPED_TIGHT);
                wrap(room, 1.1f, Breaks.BETWEEN_WORDS_OR_SPLIT);
            }
        }

        @Override
        float greatestLabelWidth() {
            return px(room);
        }

        /** Height in pixels that the label needs in a button of the given width. */
        float heightAt(float width) {
            return labelHeightAt(width) + 2 * hairline();
        }
    }
}
