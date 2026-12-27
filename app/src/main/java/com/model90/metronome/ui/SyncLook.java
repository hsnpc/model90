package com.model90.metronome.ui;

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

/** Colors and surfaces of the audio sync dialog. Its small metronome takes over wood and metal of the Classic model. */
final class SyncLook {

    private final float density;
    private final boolean light;

    final int ink;
    final int soft;
    final int faint;
    final int border;
    final int accent;
    private final int accentHigh;
    private final int accentInk;
    private final int well;
    private final int button;
    private final int buttonBorder;

    // The stage with the small metronome
    private final int stageLight;
    private final int stageShade;
    private final float stageEdge;
    final int lampStrip;
    /** Line in the middle, at rest and on the beat. */
    final int guide;
    final int guideFlash;
    final int housing;
    final int housingOutline;
    final int rod;
    final int rodRim;
    final int weight;
    final int weightOutline;
    /** Path of the light that swings in place of a pendulum. */
    final int swingPath;
    final int swingEnd;
    final int swingLight;

    SyncLook(Settings settings, float density) {
        this.density = density;
        Theme theme = new Theme(settings);
        light = theme.light;
        boolean classic = theme.classic && !settings.digitalMode;
        ink = hex(light ? "0f172a" : "f4f4f6");
        soft = hex(light ? "475569" : "a1a1aa");
        faint = hex(light ? "64748b" : "71717a");
        border = light ? rgba(15, 23, 42, 0.11) : white(0.10);
        accent = hex(light ? "b45309" : "fbbf24");
        accentHigh = hex(light ? "d97706" : "fcd34d");
        accentInk = hex(light ? "ffffff" : "1c1404");
        button = hex(light ? "ffffff" : "27272a");
        buttonBorder = light ? rgba(15, 23, 42, 0.16) : hex("3f3f46");
        well = !light ? hex("101217") : classic ? mix(theme.woodCap[0], 0.14, hex("e8e2d7")) : hex("e6ebf2");

        stageLight = hex(light ? classic ? "fdfbf7" : "ffffff" : classic ? "332216" : "1f242e");
        stageShade = hex(light ? classic ? "e4dbcc" : "dde4ee" : classic ? "140d09" : "0e1015");
        stageEdge = !light ? 0.74f : classic ? 0.76f : 0.75f;
        lampStrip = light ? rgba(15, 23, 42, 0.05) : black(0.22);
        guide = light ? rgba(180, 83, 9, 0.30) : rgba(251, 191, 36, 0.28);
        guideFlash = hex(light ? "d97706" : "fde047");
        rodRim = !light ? black(0.45) : rgba(15, 23, 42, classic ? 0.48 : 0.44);
        if (classic) {
            housing = theme.woodFront[2];
            housingOutline = light ? mix(theme.woodFront[0], 0.58, hex("1e140c")) : fade(theme.metal[1], 0.42);
            rod = theme.metal[light ? 1 : 0];
            weight = theme.metal[0];
            weightOutline = theme.metal[2];
        } else {
            housing = hex(light ? "cbd5e1" : "20242d");
            housingOutline = light ? rgba(15, 23, 42, 0.22) : white(0.15);
            rod = hex(light ? "64748b" : "dce2ec");
            weight = hex(light ? "f1f5f9" : "f8fafc");
            weightOutline = hex(light ? "64748b" : "94a3b8");
        }
        swingPath = light ? rgba(15, 23, 42, 0.24) : white(0.24);
        swingEnd = light ? rgba(15, 23, 42, 0.40) : white(0.38);
        swingLight = accentHigh;
    }

    private Box box(double radius, int fill, int border) {
        return new Box(density, radius).fill(fill).border(1, border);
    }

    /* --------------------------------------------------------------------------- surfaces */

    /** Background behind the small metronome and the test button. */
    int previewBackground() {
        return fade(well, 0.38);
    }

    /** Recess that holds beats and tempo. */
    Box well() {
        return box(10, well, border);
    }

    Box stage() {
        return box(11, 0, border).radial(0.50, 0.32, stageLight, stageShade).stops(0, stageEdge);
    }

    Box testButton(boolean running) {
        Box button = new Box(density, 8).shadow(0, 2, 8, black(0.20));
        return running ? button.gradient(180, hex("eb5e77"), hex("d94862")) : button.gradient(180, accentHigh, accent);
    }

    int testButtonInk(boolean running) {
        return running ? WHITE : accentInk;
    }

    /* ---------------------------------------------------------------------------- buttons */

    /** @param radius of the corners in dp */
    Box button(double radius) {
        return box(radius, button, buttonBorder);
    }

    Box bellButton(boolean chosen) {
        return chosen ? box(6, accent, 0) : button(6);
    }

    int bellInk(boolean chosen) {
        return chosen ? accentInk : soft;
    }

    Box offsetButton(boolean chosen) {
        if (!chosen) return button(7);
        return box(7, light ? accent : rgba(251, 191, 36, 0.17), accent);
    }

    int offsetInk(boolean chosen) {
        return !chosen ? soft : light ? accentInk : accent;
    }

    /* ---------------------------------------------------------------------------- sliders */

    Box smallThumb() {
        return new Box(density, 7.5).gradient(145, hex("ffffff"), hex("cbd5e1")).border(1, black(0.35))
            .shadow(0, 1, 4, black(0.42));
    }

    Box largeThumb() {
        return new Box(density, 11).radial(0.35, 0.30, hex("ffffff"), accentHigh, accent).stops(0.12f, 0.45f, 0.92f)
            .border(1.5, black(0.35)).shadow(0, 2, 7, black(0.46));
    }

    /** Glow behind the mark for zero while the slider stands on it. */
    Box markGlow() {
        return new Box(density, 1).fill(accent).shadow(0, 0, 5, accent);
    }

    /* ------------------------------------------------------------------------------ lamps */

    int lampBorder(boolean stressed) {
        return stressed ? fade(accent, 0.78) : fade(ink, 0.40);
    }

    int lampFill(boolean stressed) {
        return stressed ? fade(accent, 0.26) : fade(ink, 0.14);
    }

    int lampLight(boolean stressed) {
        return stressed ? accentHigh : ink;
    }

    /** Glow around a lit lamp. */
    int lampGlow(boolean stressed) {
        return stressed ? accent : fade(ink, 0.65);
    }

    static float lampGlowSize(boolean stressed) {
        return stressed ? 10 : 8;
    }
}
