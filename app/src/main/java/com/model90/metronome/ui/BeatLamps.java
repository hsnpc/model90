package com.model90.metronome.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import com.model90.metronome.Settings;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Colors;
import com.model90.metronome.graphics.Transition;

/** A row of dots, one per beat; the one of the current beat lights up and swells. */
final class BeatLamps {

    /** Look of a dot, at rest and lit. */
    static final class Style {
        final int border;
        final int fill;
        final int lit;
        final float litScale;
        /** Width of a soft ring around the lit dot in dp, 0 for none. */
        final float ring;
        final int ringColor;

        Style(int border, int fill, int lit, double litScale, double ring, int ringColor) {
            this.border = border;
            this.fill = fill;
            this.lit = lit;
            this.litScale = (float) litScale;
            this.ring = (float) ring;
            this.ringColor = ringColor;
        }
    }

    private static final int CROWDED = 6;
    private static final Interpolator EASE_OUT = new PathInterpolator(0, 0, 0.58f, 1);

    private final View host;
    private final float density;
    private final boolean large;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Style beatStyle;
    private Style bellStyle;
    private float gap;
    private float padding;

    private int count = 2;
    private boolean bell;
    /** The dots that shine and that stop shining, and whether their beats had a bell. */
    private int lit = -1;
    private boolean litByBell;
    private int fading = -1;
    private boolean fadingFromBell;
    private long changedAt;

    /** @param large the bigger lamps shown while the controls are hidden */
    BeatLamps(View host, boolean large) {
        this.host = host;
        this.large = large;
        density = host.getResources().getDisplayMetrics().density;
        setSpacing(large ? 6 : 8, large ? 1 : 4);
    }

    void setStyles(Style beat, Style bell) {
        beatStyle = beat;
        bellStyle = bell;
        host.invalidate();
    }

    void setSpacing(float gap, float padding) {
        this.gap = gap;
        this.padding = padding;
    }

    /** Matches the number of dots to the bell setting; without a bell two dots alternate. */
    void setBeats(Settings settings, Beat shown) {
        bell = settings.bellBeats > 0;
        count = bell ? settings.bellBeats : 2;
        fading = -1;
        light(shown);
        host.invalidate();
    }

    void show(Beat beat) {
        fading = lit;
        fadingFromBell = litByBell;
        light(beat);
        changedAt = System.nanoTime();
        host.invalidate();
    }

    private void light(Beat beat) {
        lit = beat != null ? beat.inBar % count : -1;
        litByBell = beat != null && beat.bell;
    }

    private boolean isCrowded() {
        return count > CROWDED;
    }

    private float gap() {
        return (isCrowded() ? 3 : gap) * density;
    }

    private float padding() {
        return (!isCrowded() ? padding : large ? 1 : 2) * density;
    }

    private float size(int dot) {
        if (isCrowded()) return (large ? 7.5f : 5) * density;
        if (bell && dot == 0) return (large ? 15 : 10) * density;
        return (large ? 12 : 8) * density;
    }

    float width() {
        float width = 2 * padding() + (count - 1) * gap();
        for (int i = 0; i < count; i++) width += size(i);
        return width;
    }

    /** Draws the row on a canvas whose units are the pixels of the screen. */
    void draw(Canvas canvas, float left, float middle) {
        float progress = Math.min(1, (System.nanoTime() - changedAt) / 1e6f / (large ? 80 : 60));
        float eased = (large ? EASE_OUT : Transition.EASE).getInterpolation(progress);
        float x = left + padding();
        for (int i = 0; i < count; i++) {
            float size = size(i);
            float swelling = i == lit ? eased : i == fading ? 1 - eased : 0;
            float light = large ? (i == lit ? 1 : 0) : swelling;
            // The dot at rest covers whole pixels.
            float start = Math.round(x);
            float end = Math.round(x + size);
            float top = Math.round(middle - size / 2);
            Style atRest = bell && i == 0 ? bellStyle : beatStyle;
            boolean byBell = i == lit ? litByBell : i == fading && fadingFromBell;
            drawDot(canvas, atRest, byBell ? bellStyle : beatStyle, (start + end) / 2, top + (end - start) / 2,
                (end - start) / 2, swelling, light, i == lit);
            x += size + gap();
        }
        if (progress < 1) host.postInvalidateOnAnimation();
        else fading = -1;
    }

    private void drawDot(Canvas canvas, Style atRest, Style shining, float x, float y, float radius,
                         float swelling, float light, boolean isLit) {
        float scale = 1 + (shining.litScale - 1) * swelling;
        float drawn = radius * scale;
        if (isLit && shining.ring > 0) {
            float width = shining.ring * density * scale;
            Ring.draw(canvas, paint, x, y, drawn + width / 2, width, shining.ringColor);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Colors.mix(shining.lit, light, atRest.fill));
        canvas.drawCircle(x, y, drawn, paint);
        float border = Box.borderPixels(density, 1) * scale;
        Ring.draw(canvas, paint, x, y, drawn - border / 2, border, Colors.mix(shining.lit, light, atRest.border));
    }
}
