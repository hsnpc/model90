package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import com.model90.metronome.graphics.Box;

/**
 * Colors and surfaces of settings panels: frosted white over light backgrounds, almost black over dark ones, and
 * amber for whatever is chosen or switched on. They are the same for all models.
 */
class PanelLook {

    /** Hue of a badge, which tells values apart at a glance. */
    enum Tone { EMERALD, AMBER, SKY, VIOLET }

    /** Radius of the corners of a panel in dp. */
    static final float PANEL_RADIUS = 14;

    final float density;
    final boolean light;
    /** How opaque a panel is over dark backgrounds; over light ones it is always a little translucent. */
    private final double opacity;

    final int title;
    final int label;
    /** Numbers beside a label. */
    final int value;
    final int divider;
    /** Lettering of a cell that opens something or steps through values. */
    final int cellInk;
    final int sliderTrack;
    final int sliderMark;

    PanelLook(boolean light, float density) {
        this(light, density, 1);
    }

    PanelLook(boolean light, float density, double opacity) {
        this.light = light;
        this.density = density;
        this.opacity = opacity;
        title = pick("111827", "f4f4f5");
        label = pick("334155", "d4d4d8");
        value = pick("9a5b13", "fcd34d");
        divider = light ? shade(0.11) : hex("3f3f46");
        cellInk = pick("1e293b", "e4e4e7");
        sliderTrack = light ? shade(0.20) : white(0.12);
        sliderMark = pick("64748b", "a1a1aa");
    }

    final int pick(String onLight, String onDark) {
        return hex(light ? onLight : onDark);
    }

    /** Darkens a light panel a little. */
    static int shade(double alpha) {
        return rgba(15, 23, 42, alpha);
    }

    final Box box(double radius, int fill, int border) {
        return new Box(density, radius).fill(fill).border(1, border);
    }

    /** Thumb of a scroll bar. */
    int scrollBar() {
        return light ? shade(0.28) : hex("52525b");
    }

    /* ------------------------------------------------------------------- panel and header */

    Box panel() {
        return light
            ? box(PANEL_RADIUS, rgba(248, 250, 252, 0.96), shade(0.16))
                .shadow(0, 18, 42, shade(0.20)).innerShadow(0, 1, 0, white(0.85))
            : box(PANEL_RADIUS, rgba(24, 24, 27, opacity), hex("4b4b54")).shadow(0, 12, 30, black(0.40));
    }

    /** Button that closes the panel or goes back. */
    Box plainButton() {
        return light ? box(8, shade(0.055), shade(0.14)) : box(8, white(0.06), white(0.12));
    }

    int plainInk() {
        return pick("1f2937", "f4f4f5");
    }

    Box advancedButton() {
        return light ? box(8, rgba(217, 119, 6, 0.11), rgba(180, 83, 9, 0.34))
            : box(8, rgba(245, 158, 11, 0.12), rgba(251, 191, 36, 0.32));
    }

    int advancedInk() {
        return pick("92400e", "fde68a");
    }

    int advancedIcon() {
        return pick("b45309", "fbbf24");
    }

    Box resetButton() {
        return light ? box(8, rgba(225, 29, 72, 0.09), rgba(225, 29, 72, 0.34))
            : box(8, rgba(244, 63, 94, 0.11), rgba(244, 63, 94, 0.30));
    }

    int resetInk() {
        return pick("be123c", "fda4af");
    }

    int resetIcon() {
        return pick("e11d48", "fb7185");
    }

    /* ---------------------------------------------------------------------------- choices */

    /** Recess in which the words of a choice lie side by side. */
    Box track() {
        return light ? box(11, shade(0.065), shade(0.08)) : box(11, black(0.36), white(0.08));
    }

    Box word(boolean chosen) {
        if (!chosen) return box(8, 0, 0);
        return light ? box(8, rgba(217, 119, 6, 0.14), hex("b45309")) : box(8, hex("3b3020"), hex("fbbf24"));
    }

    int wordInk(boolean chosen) {
        return chosen ? pick("78350f", "fef3c7") : pick("475569", "a1a1aa");
    }

    /** Button around a color swatch. */
    Box frame(boolean chosen) {
        if (!chosen) return light ? box(8, shade(0.045), shade(0.14)) : box(8, hex("27272a"), hex("3f3f46"));
        return light
            ? box(8, rgba(217, 119, 6, 0.13), hex("b45309")).innerShadow(0, 0, 0, 1, rgba(180, 83, 9, 0.22))
            : box(8, hex("3b3020"), hex("fbbf24"));
    }

    /** Thin line around a color swatch. */
    int swatchOutline() {
        return light ? shade(0.22) : 0;
    }

    /* ------------------------------------------------------------------------------ cells */

    Box cell() {
        return box(9, light ? shade(0.052) : white(0.055), 0);
    }

    int toggleInk(boolean on) {
        return on ? pick("0f172a", "f4f4f5") : pick("475569", "a1a1aa");
    }

    CheckMark checkMark(boolean on) {
        int fill = pick("b45309", "fbbf24");
        if (on) return new CheckMark(density, fill, fill, pick("ffffff", "1c1917"));
        return light ? new CheckMark(density, shade(0.30), hex("ffffff"), 0)
            : new CheckMark(density, white(0.28), black(0.32), 0);
    }

    /** Button of the scale snap, which is highlighted while it is on. */
    Box snapButton(boolean on) {
        if (!on) return cell();
        return light ? box(9, rgba(217, 119, 6, 0.12), rgba(180, 83, 9, 0.45))
            : box(9, rgba(251, 191, 36, 0.13), rgba(251, 191, 36, 0.48));
    }

    int snapInk(boolean on) {
        return on ? pick("78350f", "fef3c7") : pick("475569", "a1a1aa");
    }

    int snapIcon(boolean on) {
        return on ? pick("b45309", "fbbf24") : hex("a1a1aa");
    }

    VolumeBar.Style volume() {
        int track = light ? shade(0.18) : white(0.16);
        int ink = pick("334155", "e4e4e7");
        return new VolumeBar.Style(cell(), light ? 0.28f : 0.30f, pick("d97706", "fbbf24"), track)
            .colors(ink, ink)
            .silent(pick("e11d48", "fb7185"), pick("334155", "a1a1aa"))
            .boosted(pick("c2410c", "fdba74"), pick("b91c1c", "f87171"), 1);
    }

    /* ----------------------------------------------------------------------------- badges */

    /** Current value of a cell that steps through values. */
    Box badge(Tone tone) {
        if (!light) return box(5, rgba(9, 9, 11, 0.52), fade(badgeInk(tone), 0.32));
        switch (tone) {
            case AMBER: return box(5, rgba(217, 119, 6, 0.12), rgba(180, 83, 9, 0.32));
            case SKY: return box(5, rgba(2, 132, 199, 0.11), rgba(3, 105, 161, 0.30));
            case VIOLET: return box(5, rgba(124, 58, 237, 0.10), rgba(109, 40, 217, 0.30));
            default: return box(5, rgba(4, 120, 87, 0.10), rgba(4, 120, 87, 0.30));
        }
    }

    /** Badge for the side of the first beat; the right side has a stronger frame. */
    Box directionBadge(boolean right) {
        return right && !light ? box(5, rgba(9, 9, 11, 0.52), hex("76632c")) : badge(right ? Tone.AMBER : Tone.EMERALD);
    }

    int badgeInk(Tone tone) {
        switch (tone) {
            case AMBER: return pick("92400e", "fcd34d");
            case SKY: return pick("0369a1", "38bdf8");
            case VIOLET: return pick("6d28d9", "c4b5fd");
            default: return pick("047857", "6ee7b7");
        }
    }

    /** Current audio sync, highlighted unless it is zero. */
    Box syncBadge(boolean shifted) {
        if (light) {
            return shifted ? box(999, rgba(217, 119, 6, 0.13), hex("d97706")) : box(999, shade(0.06), shade(0.14));
        }
        return shifted ? box(999, hex("3b3020"), hex("fbbf24")) : box(999, rgba(9, 10, 14, 0.55), white(0.12));
    }

    int syncBadgeInk(boolean shifted) {
        return shifted ? pick("b45309", "fde68a") : pick("475569", "a1a1aa");
    }
}
