package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.WHITE;
import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.mix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle;

/** The volume on the console: loudspeaker, percentage and slider in a recess. Tapping the loudspeaker mutes. */
@SuppressLint("ViewConstructor")
final class ConsoleVolume extends Panel {

    private static final float PADDING = 9;
    private static final float SYMBOL = 16;
    private static final float GAP = 7;

    private final Metronome metronome;
    private final Settings settings;
    private final PushButton mute;
    private final ConsoleSlider slider;
    private final TextStyle percent = TextStyle.sans(700, px(11));
    private ConsoleLook look;
    private Box recess;

    ConsoleVolume(Context context, Metronome metronome) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        mute = new PushButton(context).pressedScale(1);
        mute.setOnClickListener(view -> {
            metronome.digital.click(2500, 0.14);
            metronome.toggleMute();
        });
        slider = new ConsoleSlider(context);
        addView(mute);
        addView(slider);
    }

    void setLook(ConsoleLook look) {
        this.look = look;
        recess = look.volumeRecess();
        slider.setColors(look.theme.lcd ? hex("889eb5") : look.theme.primary, hex("1f2430"));
        slider.updateBoostedThumb();
        update();
    }

    /** Shows a new volume or language. */
    void update() {
        boolean silent = settings.audibleVolume() == 0;
        mute.icon(silent ? Icon.MUTED : Icon.SOUND, SYMBOL);
        mute.setSurface(null, 0, hex(silent ? "fb7185" : "cbd5e1"));
        mute.setContentDescription(metronome.texts().get("Mute"));
        mute.setChecked(silent);
        slider.setValue(settings.volume);
        slider.setValueText(settings.volume + "%");
        slider.setContentDescription(metronome.texts().get("Volume"));
        slider.invalidate();
        invalidate();
    }

    private boolean isBoosted() {
        return settings.audibleVolume() > VolumeSlider.FULL_VOLUME;
    }

    @Override
    boolean isReady() {
        return look != null;
    }

    private float numberLeft() {
        return hairline() + px(PADDING + SYMBOL + GAP);
    }

    @Override
    void arrange() {
        place(mute, hairline() + px(PADDING), (height() - px(SYMBOL)) / 2, px(SYMBOL), px(SYMBOL));
        float left = numberLeft() + 4.3f * percent.width("0") + px(GAP);
        place(slider, left, (height() - px(28)) / 2, width() - hairline() - px(PADDING) - left, px(28));
    }

    @Override
    void paint(Canvas canvas) {
        recess.draw(canvas, 0, 0, getWidth(), getHeight());
        moveToExactCorner(canvas);
        int boosted = look.theme.lcd
            ? mix(hex("fb7185"), VolumeSlider.heat(settings.volume), hex("fdba74")) : look.theme.accent;
        percent.color(isBoosted() ? boosted : hex("e2e8f0"))
            .drawCentred(canvas, settings.volume + "%", numberLeft(), height() / 2);
    }

    private final class ConsoleSlider extends VolumeSlider {
        private static final float THUMB_RADIUS = 8.5f;

        private final Box thumb = blankThumb()
            .radial(0.35, 0.30, hex("f8fafc"), hex("9ca3af"), hex("4b5563")).stops(0, 0.70f, 1);
        private Box boostedThumb;

        ConsoleSlider(Context context) {
            super(context, THUMB_RADIUS, 9, metronome::setVolume);
        }

        @Override
        int[] shades() {
            if (look.theme.lcd) return super.shades();
            return new int[]{look.theme.primary, look.theme.accent, look.theme.accentSoft};
        }

        @Override
        void drawMark(Canvas canvas, float left, float top, Paint paint) {
            paint.setColor(hex("94a3b8"));
            canvas.drawRect(Math.round(left), Math.round(top), Math.round(left + 1.5f * density),
                Math.round(top + 3.5f * density), paint);
        }

        private Box blankThumb() {
            return new Box(density, THUMB_RADIUS).border(1, black(0.55)).shadow(0, 2, 5, black(0.50));
        }

        void updateBoostedThumb() {
            Box box = blankThumb();
            boostedThumb = look.theme.lcd
                ? box.radial(0.34, 0.30, hex("fff5ce"), hex("fbbf24"), hex("f43f5e")).stops(0.06f, 0.38f, 0.86f)
                : box.radial(0.34, 0.30, WHITE, look.theme.accentSoft, look.theme.accent).stops(0.08f, 0.36f, 0.88f);
        }

        @Override
        Box thumb() {
            return isBoosted() ? boostedThumb : thumb;
        }
    }
}
