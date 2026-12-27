package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.mix;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Box;

/**
 * Colors and surfaces of dialogs. They continue the style of the settings panels; while a digital model is in use,
 * blue takes the place of amber.
 */
final class DialogLook extends PanelLook {

    /** In dp. */
    static final float CHECK_BOX_CORNER = 4;

    private final boolean digital;

    /** Darkens everything behind a dialog. */
    final int shade;
    /** What shines through a translucent dialog where it cannot be blurred. */
    final int behind;
    final int text;
    /** Text that introduces or explains something. */
    final int lead;
    final int strong;
    final int soft;
    /** Title once the digital models have been discovered. */
    final int unlockedTitle;

    DialogLook(Settings settings, float density) {
        super(settings.background().isLight(), density);
        digital = settings.digitalMode;
        shade = light ? shade(0.36) : black(0.55);
        behind = mix(shade | 0xFF000000, light ? 0.36 : 0.55, StudioBackground.plainColor(settings.background()));
        text = pick("181c24", "f4f4f5");
        lead = cellInk;
        strong = toggleInk(true);
        soft = toggleInk(false);
        unlockedTitle = pick("0284c7", "38bdf8");
    }

    /* -------------------------------------------------------------------------------- frame */

    @Override
    Box panel() {
        if (!light) return super.panel();
        return box(14, rgba(248, 250, 252, 0.96), shade(0.16))
            .shadow(0, 18, 42, shade(0.22)).innerShadow(0, 1, 0, white(0.85));
    }

    @Override
    Box plainButton() {
        return light ? box(12, shade(0.055), shade(0.14)) : button(12);
    }

    @Override
    int scrollBar() {
        return pick("94a3b8", "52525b");
    }

    /* ------------------------------------------------------------------------------ buttons */

    /** @param radius of the corners in dp */
    Box button(double radius) {
        return light ? box(radius, shade(0.045), shade(0.15)) : box(radius, hex("27272a"), white(0.10));
    }

    int buttonInk() {
        return pick("1e293b", "f4f4f5");
    }

    int buttonIcon() {
        return pick("475569", "a1a1aa");
    }

    /** Button that cannot be undone. */
    Box dangerButton() {
        return box(12, 0, rgba(244, 63, 94, 0.50)).gradient(180, hex("e11d48"), hex("be123c"));
    }

    static int dangerInk() {
        return hex("fff1f2");
    }

    /** Button that has just copied something. Over light backgrounds only its symbol tells. */
    Box doneButton(double radius) {
        return light ? button(radius) : box(radius, rgba(6, 95, 70, 0.35), rgba(52, 211, 153, 0.45));
    }

    int doneInk() {
        return light ? buttonInk() : hex("34d399");
    }

    /* ---------------------------------------------------------------------------- languages */

    int toolbarDivider() {
        return light ? shade(0.10) : hex("2e2e34");
    }

    Box checkBox(boolean on) {
        float corner = CHECK_BOX_CORNER;
        if (!on) return light ? box(corner, shade(0.04), shade(0.24)) : box(corner, hex("27272a"), hex("52525b"));
        if (!digital) {
            return light ? box(corner, rgba(217, 119, 6, 0.15), hex("b45309"))
                : box(corner, rgba(245, 158, 11, 0.22), hex("f59e0b"));
        }
        return light ? box(corner, rgba(2, 132, 199, 0.14), hex("0284c7"))
            : box(corner, rgba(56, 189, 248, 0.20), hex("38bdf8"));
    }

    int checkBoxOutline() {
        return digital ? hex("38bdf8") : KeyboardFocus.AMBER;
    }

    int tick() {
        return digital ? pick("0369a1", "7dd3fc") : pick("92400e", "fcd34d");
    }

    @Override
    Box frame(boolean chosen) {
        if (!chosen || !digital) return super.frame(chosen);
        return light
            ? box(8, rgba(2, 132, 199, 0.14), hex("0284c7")).innerShadow(0, 0, 0, 1, rgba(2, 132, 199, 0.24))
            : box(8, rgba(14, 165, 233, 0.20), hex("38bdf8"));
    }

    int choiceInk(boolean chosen) {
        if (!chosen) return buttonInk();
        return digital ? pick("0c4a6e", "e0f2fe") : pick("78350f", "f4f4f5");
    }

    /* --------------------------------------------------------------------- about the app */

    Box versionPill() {
        if (!light) return box(999, rgba(245, 158, 11, 0.14), rgba(251, 191, 36, 0.35));
        return digital ? box(999, rgba(2, 132, 199, 0.10), rgba(2, 132, 199, 0.34))
            : box(999, rgba(217, 119, 6, 0.11), rgba(180, 83, 9, 0.34));
    }

    int versionInk() {
        return light && digital ? hex("0369a1") : pick("92400e", "fcd34d");
    }

    /** Frame around the version history. */
    Box history() {
        return light ? box(10, shade(0.035), shade(0.11)) : box(10, rgba(9, 9, 11, 0.48), white(0.08));
    }

    /** @param latest whether it is the version in use */
    int releaseInk(boolean latest) {
        if (!latest) return pick("64748b", "a1a1aa");
        return light && digital ? hex("0284c7") : pick("b45309", "fcd34d");
    }

    /** Banner that leads from the mechanical to the digital models and back. */
    Box banner() {
        return light ? box(11, rgba(2, 132, 199, 0.09), rgba(2, 132, 199, 0.32))
            : box(11, rgba(56, 189, 248, 0.10), rgba(56, 189, 248, 0.35));
    }

    int bannerInk() {
        return pick("075985", "bae6fd");
    }

    Box bannerButton() {
        return box(8, 0, rgba(56, 189, 248, 0.55)).gradient(180, hex("38bdf8"), hex("0284c7"));
    }

    static int bannerButtonInk() {
        return hex("081018");
    }
}
