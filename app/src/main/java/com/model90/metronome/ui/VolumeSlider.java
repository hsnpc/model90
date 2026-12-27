package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.mix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Box;

/** Volume from 0 to 130 percent. A nudge catches at 100; beyond that track and thumb begin to glow. */
@SuppressLint("ViewConstructor")
class VolumeSlider extends Slider {

    static final int FULL_VOLUME = 100;
    private static final float FULL_POSITION = FULL_VOLUME / (float) Settings.MAX_VOLUME;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float barInset;
    /** The glowing thumb of a boosted volume, and the volume that it was made for. */
    private Box boostedThumb;
    private int boostedVolume;

    VolumeSlider(Context context, OnSlide onSlide) {
        this(context, THUMB_RADIUS, THUMB_RADIUS, onSlide);
    }

    /** @param barInset distance of the bar from the ends of the view in dp */
    VolumeSlider(Context context, float thumbRadius, float barInset, OnSlide onSlide) {
        super(context, 0, Settings.MAX_VOLUME, thumbRadius, 0, onSlide);
        this.barInset = barInset * density;
        detentAt(FULL_VOLUME);
    }

    /** How far the volume is boosted, 0 to 1. */
    static float heat(int percent) {
        return Math.max(0, (percent - FULL_VOLUME) / (float) (Settings.MAX_VOLUME - FULL_VOLUME));
    }

    /** Lets a recess glow behind the thumb of a boosted volume. */
    static Box glow(Box well, int percent, float strength) {
        float heat = heat(percent);
        float position = percent / (float) Settings.MAX_VOLUME;
        int color = fade(mix(hex("dc2626"), heat, hex("f97316")), heat * strength);
        return well.glow(0.22f + position * 0.72f, 0.56f, 1.40f, color);
    }

    /** Colors of the bar: up to the full volume, then the beginning and the end of the boosted range. */
    int[] shades() {
        return new int[]{mix(hex("ef6068"), heat(value()), passedColor()), hex("ff963d"), hex("f43f48")};
    }

    /** The mark below the bar at the full volume. */
    void drawMark(Canvas canvas, float left, float top, Paint paint) {
        paint.setColor(hex("a1a1aa"));
        canvas.drawRect(left, top, left + density, top + 3 * density, paint);
    }

    @Override
    void drawTrack(Canvas canvas) {
        float left = barInset;
        float width = getWidth() - 2 * left;
        float middle = getHeight() / 2f;
        float radius = 3 * density;
        paint.setColor(trackColor());
        canvas.drawRoundRect(left, middle - radius, left + width, middle + radius, radius, radius, paint);

        float filled = width * ratio();
        if (filled > 0) {
            int[] shades = shades();
            paint.setColor(0xFF000000);
            paint.setShader(new LinearGradient(left, 0, left + width, 0,
                new int[]{shades[0], shades[0], shades[1], shades[2]},
                new float[]{0, FULL_POSITION, FULL_POSITION, 1}, Shader.TileMode.CLAMP));
            float rounding = Math.min(radius, filled / 2);
            canvas.drawRoundRect(left, middle - radius, left + filled, middle + radius, rounding, rounding, paint);
            paint.setShader(null);
        }

        drawMark(canvas, left + width * FULL_POSITION, middle + radius + 2 * density, paint);
    }

    @Override
    Box thumb() {
        if (value() <= FULL_VOLUME) return super.thumb();
        if (value() != boostedVolume) {
            boostedVolume = value();
            boostedThumb = glowingThumb(heat(boostedVolume));
        }
        return boostedThumb;
    }

    private Box glowingThumb(float heat) {
        return new Box(density, THUMB_RADIUS)
            .radial(0.34f, 0.30f, hex("fff5ce"), mix(hex("ffcf6a"), heat, hex("e8ded3")),
                mix(hex("ff592e"), heat, hex("ce8e63")), mix(hex("a71628"), heat, hex("825b54")))
            .stops(0.05f, 0.30f, 0.62f, 0.88f)
            .border(1, black(0.5))
            .shadow(-2, 1, 8, fade(hex("ff592e"), heat))
            .shadow(0, 2, 6, black(0.5));
    }
}
