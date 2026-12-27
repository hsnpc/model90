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
import com.model90.metronome.digital.DigitalTheme;
import com.model90.metronome.graphics.Box;

/** Surfaces of the digital console: soft metal for the OLED model, solid keys with sides for the LCD model. */
final class ConsoleLook {

    /** Lettering on dark recesses, whatever the finish of the housing. */
    static final int RECESS_INK = hex("f8fafc");
    static final int CHOICE_INK = hex("e2e8f0");
    static final int CHOSEN_INK = hex("fef08a");
    private static final int AMBER = hex("fbbf24");

    final DigitalTheme theme;
    final float density;

    ConsoleLook(Settings settings, float density) {
        theme = new DigitalTheme(settings);
        this.density = density;
    }

    private Box box(double radius) {
        return new Box(density, radius);
    }

    /* ---------------------------------------------------------------------------- housing */

    /** Width of the rim in pixels. */
    float rimWidth() {
        return Box.borderPixels(density, theme.lcd ? 4 : 4.5);
    }

    double cornerRadius() {
        return theme.lcd ? 26 : 36;
    }

    /** How round the corners are taken to be when the console is fitted next to other things. */
    float assumedCornerRadius() {
        return theme.lcd ? 22 : 36;
    }

    Box rim(double radius) {
        Box rim = box(radius);
        return theme.lcd
            ? rim.gradient(155, theme.rim).stops(0, 0.55f, 1).shadow(0, 26, 48, black(0.54))
            : rim.gradient(145, theme.rim).stops(0, 0.48f, 1).shadow(0, 26, 50, black(0.52));
    }

    /** The front within the rim. */
    Box front(double radius) {
        Box front = box(radius - rimWidth() / density);
        return theme.lcd
            ? front.gradient(165, theme.body).stops(0, 0.55f, 1)
                .innerShadow(0, 2, 1, white(0.14)).innerShadow(0, -3, 6, black(0.35))
            : front.gradient(155, theme.body).stops(0, 0.52f, 1).innerShadow(0, 1, 1, white(0.16));
    }

    Box screw() {
        return box(4.5).radial(0.35, 0.35, hex("64748b"), hex("1e293b")).stops(0, 0.75f).border(1, black(0.65))
            .innerShadow(0, 1, 1, white(0.22)).shadow(0, 1, 0, white(0.12));
    }

    Box speakerSlot() {
        return box(999).fill(hex("080a0f")).border(1, white(0.08)).innerShadow(0, 1, 2, black(0.90));
    }

    /** Frame around the display. */
    Box bezel() {
        Box bezel = theme.lcd ? box(18).fill(hex("0b0d12")) : box(22).fill(hex("06080d")).border(1, white(0.08));
        return bezel.innerShadow(0, 3, 8, black(0.85)).shadow(0, 1, 0, white(0.10));
    }

    Box glass() {
        return theme.lcd
            ? box(12).gradient(175, theme.glass).innerShadow(0, 3, 9, black(0.28)).shadow(0, 0, 18, theme.glow)
            : box(18).gradient(180, hex("05080f"), hex("03050a"), hex("020306")).stops(0, 0.55f, 1);
    }

    /* ------------------------------------------------------------------------------- keys */

    private Box raised(Box key, boolean pressed) {
        if (!theme.lcd) return key.shadow(0, 3, 8, black(0.32)).innerShadow(0, 1, 0, white(0.10));
        return pressed
            ? key.shadow(0, 1, 0, theme.keySide).innerShadow(0, 1, 2, black(0.30))
            : key.shadow(0, 3, 0, theme.keySide).innerShadow(0, 1, 0, white(0.14));
    }

    Box key(double radius, boolean pressed) {
        return raised(box(radius).gradient(180, theme.key).border(1, theme.keyBorder), pressed);
    }

    /** The key of the rhythm in use. */
    Box selectedKey(boolean pressed) {
        if (theme.lcd) return raised(box(10).gradient(180, theme.glass).border(1, black(0.50)), pressed);
        return box(10).fill(mix(theme.primary, 0.22, hex("141923"))).border(1, theme.primary)
            .shadow(0, 0, 12, theme.primaryDim);
    }

    int selectedKeyInk() {
        return theme.lcd ? theme.segment : theme.primarySoft;
    }

    /** The settings key while the panel is open. */
    Box openKey(boolean pressed) {
        int upper = mix(AMBER, theme.lcd ? 0.20 : 0.18, theme.key[0]);
        int lower = mix(AMBER, theme.lcd ? 0.14 : 0.12, theme.key[1]);
        return raised(box(10).gradient(180, upper, lower).border(1, AMBER), pressed);
    }

    int openKeyInk() {
        return AMBER;
    }

    Box playKey(boolean playing, boolean pressed) {
        Box key = box(13);
        if (!theme.lcd) {
            key.border(1, 0);
            return playing
                ? key.gradient(180, hex("fb7185"), hex("e11d48")).shadow(0, 6, 16, rgba(244, 63, 94, 0.30))
                : key.gradient(180, mix(theme.primary, 0.88, WHITE), mix(theme.primary, 0.72, BLACK))
                    .shadow(0, 6, 16, theme.primaryDim);
        }
        key.border(1, black(0.45));
        if (playing) {
            return key.gradient(180, hex("f43f5e"), hex("be123c"))
                .shadow(0, 3.5, 0, hex("680921")).innerShadow(0, 1, 0, white(0.30));
        }
        key.gradient(180, hex("f3be4c"), hex("d99b26"));
        return pressed ? raised(key, true) : key.shadow(0, 3.5, 0, hex("78500d")).innerShadow(0, 1, 0, white(0.45));
    }

    int playKeyInk(boolean playing) {
        return playing ? WHITE : hex(theme.lcd ? "1c1917" : "081018");
    }

    /* ----------------------------------------------------------------- recesses and popovers */

    private Box recess(double radius, double border) {
        return box(radius).fill(rgba(12, 15, 22, 0.86)).border(1, white(border)).innerShadow(0, 2, 5, black(0.60));
    }

    /** Recess that holds the beats or the rhythm. */
    Box keyRecess() {
        return recess(12, 0.08);
    }

    Box volumeRecess() {
        return recess(11, 0.07);
    }

    /** Shows the rhythm in use and opens the others. */
    Box rhythmWindow() {
        return box(8).fill(white(0.04)).border(1, white(0.08));
    }

    Box popover(double shadow) {
        return box(14).fill(hex("161922")).border(1, white(0.16)).shadow(0, 14, 30, black(shadow));
    }

    Box choice(double radius) {
        return box(radius).fill(hex("232834")).border(1, white(0.10));
    }

    Box chosen(double radius, double strength) {
        return box(radius).fill(rgba(245, 158, 11, strength)).border(1, AMBER);
    }

    /* ----------------------------------------------------------------------- beat lamps */

    int lampColor(boolean accent) {
        if (theme.lcd) return hex(accent ? "f59e0b" : "22c55e");
        return accent ? theme.accent : theme.primary;
    }

    static int darkLampColor() {
        return hex("181c24");
    }

    private Box lamp() {
        return box(999).border(1, black(0.70));
    }

    Box darkLamp() {
        return lamp().innerShadow(0, 1, 2, black(0.80));
    }

    /** A lit lamp without its color, which fades in. */
    Box litLamp(boolean accent) {
        int color = lampColor(accent);
        return theme.lcd
            ? lamp().shadow(0, 0, 9, fade(color, accent ? 0.90 : 0.85))
            : lamp().shadow(0, 0, 10, color).innerShadow(0, 0, 3, WHITE);
    }

    /* ----------------------------------------------------------------------- floating buttons */

    private Box pill(int fill, int border) {
        return box(999).fill(fill).border(1, border).shadow(0, 6, 18, black(0.22));
    }

    Box returnPill() {
        return pill(theme.pill, theme.pillBorder);
    }

    Box keepPill() {
        return pill(theme.keepPill, theme.keepPillBorder);
    }
}
