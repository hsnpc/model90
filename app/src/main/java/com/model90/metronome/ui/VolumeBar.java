package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.mix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle;

/** The volume in a recess: loudspeaker, percentage and slider. Tapping the loudspeaker mutes. */
@SuppressLint("ViewConstructor")
final class VolumeBar extends Panel implements Block {

    /** Colors of a volume bar. */
    static final class Style {
        final Box well;
        /** How strongly the recess glows at the highest volume. */
        final float glow;
        final int passed;
        final int track;
        private int symbol;
        private int number;
        private int silentSymbol;
        private int silentNumber;
        private boolean showsBoost;
        private int warm;
        private int hot;
        private double boostedSymbolOpacity;

        /**
         * @param passed color of the slider up to its thumb
         * @param track  color of the slider behind its thumb
         */
        Style(Box well, float glow, int passed, int track) {
            this.well = well;
            this.glow = glow;
            this.passed = passed;
            this.track = track;
        }

        Style colors(int symbol, int number) {
            this.symbol = symbol;
            this.number = number;
            return this;
        }

        Style silent(int symbol, int number) {
            silentSymbol = symbol;
            silentNumber = number;
            return this;
        }

        /** Colors just above the full volume and at the highest. */
        Style boosted(int warm, int hot, double symbolOpacity) {
            showsBoost = true;
            this.warm = warm;
            this.hot = hot;
            boostedSymbolOpacity = symbolOpacity;
            return this;
        }
    }

    private static final float SLIDER_HEIGHT = 26;
    private static final float EDGE = 7;
    private static final float SYMBOL = 16;
    private static final float GAP = 5;
    /** Room for the percentage, measured in digits. */
    private static final float DIGITS = 4.5f;

    private final Settings settings;
    private final MuteButton mute;
    private final VolumeSlider slider;
    private final TextStyle percent = TextStyle.sans(700, px(11));
    private Style style;
    private boolean outdated = true;
    /** The volume that number and colors show. While a finger drags the slider, it is ahead of them. */
    private int shownVolume;
    private float barHeight = 34;

    VolumeBar(Context context, Metronome metronome) {
        super(context);
        settings = metronome.settings;
        mute = new MuteButton(context);
        mute.setOnClickListener(view -> metronome.toggleMute());
        slider = new VolumeSlider(context, metronome::setVolume);
        addView(mute);
        addView(slider);
    }

    /** Whether the bar still shows the current volume, in the current look and language. */
    boolean isUpToDate() {
        boolean silent = settings.audibleVolume() == 0;
        return !outdated && shownVolume == settings.volume && mute.isChecked() == silent;
    }

    /**
     * Shows the current volume.
     *
     * @param name what screen readers call the slider; key among the texts
     */
    void update(Style style, Texts texts, String name) {
        this.style = style;
        outdated = false;
        shownVolume = settings.volume;
        boolean silent = settings.audibleVolume() == 0;
        if (!silent) VolumeSlider.glow(style.well, settings.volume, style.glow);
        slider.setColors(style.passed, style.track);
        slider.setValue(settings.volume);
        slider.setValueText(settings.volume + "%");
        slider.setContentDescription(texts.get(name));

        int symbolColor = silent ? style.silentSymbol : style.symbol;
        int numberColor = silent ? style.silentNumber : style.number;
        float heat = VolumeSlider.heat(settings.volume);
        if (!silent && heat > 0 && style.showsBoost) {
            numberColor = mix(style.hot, heat, style.warm);
            symbolColor = fade(numberColor, style.boostedSymbolOpacity);
        }
        mute.setContentDescription(texts.get("Mute"));
        mute.show(silent, symbolColor);
        percent.color(numberColor);
        invalidate();
    }

    /* ------------------------------------------------------------------- as one of many settings */

    /** Height of the recess in dp. */
    void setBarHeight(float height) {
        barHeight = height;
    }

    @Override
    public void setLook(PanelLook look) {
        outdated = true;
    }

    @Override
    public void setTexts(Texts texts) {
        outdated = true;
    }

    @Override
    public float heightAt(float width) {
        return px(barHeight);
    }

    @Override
    public boolean fillsHeight() {
        return false;
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return style != null;
    }

    @Override
    void arrange() {
        place(mute, hairline() + px(EDGE), (height() - px(SYMBOL)) / 2, px(SYMBOL), px(SYMBOL));
        float left = hairline() + px(EDGE + SYMBOL + GAP) + DIGITS * percent.width("0") + px(GAP);
        float width = width() - hairline() - px(EDGE) - left;
        place(slider, left, (height() - px(SLIDER_HEIGHT)) / 2, width, px(SLIDER_HEIGHT));
    }

    @Override
    void paint(Canvas canvas) {
        style.well.draw(canvas, 0, 0, getWidth(), getHeight());
        moveToExactCorner(canvas);
        percent.drawCentred(canvas, settings.volume + "%", hairline() + px(EDGE + SYMBOL + GAP), height() / 2);
    }

    /** The loudspeaker, crossed out while there is no sound. */
    @SuppressLint("ViewConstructor")
    private static final class MuteButton extends BoxButton {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int color;

        MuteButton(Context context) {
            super(context);
            pressedScale(1);
        }

        void show(boolean silent, int color) {
            setChecked(silent);
            this.color = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            (isChecked() ? Icon.MUTED : Icon.SOUND).draw(canvas, exactLeft(), exactTop(), exactWidth(), color, paint);
        }
    }
}
