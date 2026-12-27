package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.BLACK;
import static com.model90.metronome.graphics.Colors.WHITE;
import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.mix;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import com.model90.metronome.Settings;
import com.model90.metronome.Theme;
import com.model90.metronome.graphics.Box;

/** Surfaces of the control cards: glass and lacquer for the Modern model, wood and metal for the Classic. */
final class CardLook {

    final Theme theme;
    final float density;
    private final String parts;

    CardLook(Settings settings, float density) {
        theme = new Theme(settings);
        this.density = density;
        parts = settings.parts;
    }

    private Box box(double radius) {
        return new Box(density, radius);
    }

    Box card() {
        if (theme.classic) {
            Box card = box(12).gradient(170, theme.cardTop, theme.cardBottom).border(1, theme.cardBorder);
            return theme.light
                ? card.shadow(0, 12, 26, rgba(42, 28, 14, 0.12))
                    .innerShadow(0, 0, 0, 2, rgba(255, 252, 245, 0.65))
                    .innerShadow(0, 0, 0, 3, fade(theme.metal[2], 0.30))
                : card.shadow(0, 14, 30, black(0.34))
                    .innerShadow(0, 0, 0, 2, fade(theme.woodFront[3], 0.45))
                    .innerShadow(0, 0, 0, 3, fade(theme.metal[1], 0.24));
        }
        Box card = box(14).gradient(165, theme.cardTop, theme.cardBottom).border(1, theme.cardBorder);
        return theme.light
            ? card.shadow(0, 10, 24, rgba(24, 32, 46, 0.11))
                .innerShadow(0, 1, 0, white(0.85)).innerShadow(0, -1, 0, rgba(15, 23, 42, 0.08))
            : card.shadow(0, 18, 38, black(0.56)).innerShadow(0, 1, 0, white(0.05));
    }

    private Box raised(Box button) {
        if (theme.classic) return button.innerShadow(0, 1, 0, fade(theme.metal[0], 0.20));
        return theme.light
            ? button.shadow(0, 2, 0, rgba(15, 23, 42, 0.10)).innerShadow(0, 1, 0, white(0.85))
            : button.shadow(0, 2, 0, black(0.45)).innerShadow(0, 1, 0, white(0.05));
    }

    private double buttonRadius() {
        return theme.classic ? 9 : 10;
    }

    Box button() {
        return raised(box(buttonRadius()).fill(theme.button).border(1, theme.buttonBorder));
    }

    /** A button whose option is switched on or whose panel is open. */
    Box activeButton(boolean toggle) {
        if (theme.classic) {
            Box button = box(9);
            if (theme.light) {
                return button.fill(mix(theme.accent, 0.14, theme.button))
                    .border(1, mix(theme.accent, 0.66, rgba(37, 28, 20, 0.16)))
                    .innerShadow(0, 1, 0, white(0.55));
            }
            return raised(button.fill(mix(theme.metal[1], 0.20, theme.button)).border(1, fade(theme.accent, 0.62)));
        }
        boolean muted = toggle && theme.spark != theme.accent;
        return raised(box(10).fill(mix(theme.spark, muted ? 0.11 : 0.15, theme.button))
            .border(1, mix(theme.spark, muted ? 0.45 : 0.46, theme.buttonBorder)));
    }

    Box playButton(boolean playing) {
        Box button = box(buttonRadius());
        if (playing) {
            return button.gradient(180, hex("de5d74"), hex("c84b61"))
                .shadow(0, 4, 14, rgba(200, 75, 97, 0.30)).innerShadow(0, 1, 0, white(0.24)).border(1, 0);
        }
        if (theme.classic) {
            return button.gradient(135, theme.metal[0], theme.metal[1], theme.metal[2]).stops(0, 0.52f, 1)
                .border(1, mix(theme.metal[2], 0.78, BLACK))
                .shadow(0, 4, 12, black(0.24)).innerShadow(0, 1, 0, white(0.55));
        }
        return button.gradient(180, theme.accentHigh, theme.accent).border(1, 0)
            .shadow(0, 3, 0, mix(theme.accent, 0.62, BLACK)).innerShadow(0, 1, 0, white(0.34));
    }

    int playInk(boolean playing) {
        return playing ? WHITE : theme.classic ? metalInk() : theme.accentInk;
    }

    /** Lettering on polished metal. */
    private int metalInk() {
        switch (parts) {
            case "copper": return hex("1f0c05");
            case "bronze": return hex("171007");
            case "iron": return hex("f4f6f9");
            default: return hex("1a140c");
        }
    }

    /** Recess that holds the bell steps or the volume slider. */
    Box well() {
        return box(buttonRadius()).fill(theme.well).border(1, theme.wellBorder)
            .innerShadow(0, 2, theme.classic ? 5 : 4, black(theme.classic ? 0.20 : 0.14));
    }

    VolumeBar.Style volume() {
        int symbol = fade(theme.ink, 0.78);
        VolumeBar.Style style = new VolumeBar.Style(well(), 0.30f, theme.accent, theme.track)
            .colors(symbol, theme.inkSoft)
            .silent(fade(hex("e11d48"), 0.78), theme.classic ? theme.inkSoft : hex("a1a1aa"));
        if (theme.light) return style.boosted(hex("c2410c"), hex("b91c1c"), 1);
        return theme.classic ? style : style.boosted(hex("fdba74"), hex("f87171"), 0.78);
    }

    Box selectedStep() {
        return theme.classic
            ? box(8).gradient(135, theme.metal[0], theme.metal[1], theme.metal[2]).stops(0, 0.60f, 1)
            : box(8).fill(theme.accent);
    }

    int selectedStepInk() {
        return theme.classic ? metalInk() : theme.accentInk;
    }

    /* ------------------------------------------------------------------------- beat lamps */

    BeatLamps.Style beatLamp() {
        int ink = theme.ink;
        return new BeatLamps.Style(fade(ink, theme.classic ? 0.28 : 0.26), fade(ink, 0.16), ink,
            1.22, 2, fade(ink, theme.classic ? 0.22 : 0.20));
    }

    BeatLamps.Style bellLamp() {
        boolean warm = theme.spark != theme.accent;
        return new BeatLamps.Style(fade(theme.spark, warm ? 0.78 : 0.76), fade(theme.spark, 0.26), theme.spark,
            1.28, 2.5, fade(theme.spark, warm ? 0.32 : 0.34));
    }

    BeatLamps.Style largeBeatLamp() {
        return new BeatLamps.Style(fade(theme.stageInk, 0.70), 0, theme.stageInk, 1.24, 0, 0);
    }

    BeatLamps.Style largeBellLamp() {
        return new BeatLamps.Style(theme.spark, 0, theme.spark, 1.32, 0, 0);
    }

    /* ----------------------------------------------------------------- labels on the stage */

    /** Outlined button that floats over the studio. */
    Box ghostButton() {
        return box(999).fill(fade(theme.accent, 0.06)).border(1.5, fade(theme.accent, 0.78));
    }

    int ghostInk() {
        return theme.light ? mix(theme.accent, 0.84, hex("111827")) : mix(theme.accent, 0.82, WHITE);
    }

    Box termBadge() {
        return box(8).fill(fade(theme.spark, theme.spark != theme.accent ? 0.13 : 0.14))
            .border(1, fade(theme.spark, theme.spark != theme.accent ? 0.45 : 0.42));
    }
}
