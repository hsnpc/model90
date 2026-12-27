package com.model90.metronome.digital;

import static com.model90.metronome.graphics.Colors.WHITE;
import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.hexes;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import com.model90.metronome.Settings;
import com.model90.metronome.Settings.Background;

/**
 * All colors of the digital Model 100, worked out from the chosen model, its finishes and the background.
 * Immutable; a changed setting produces a new theme.
 */
public final class DigitalTheme {

    public final boolean lcd;

    // Housing; gradients from light to dark
    public final int[] rim;
    public final int[] body;
    public final int[] key;
    public final int keyBorder;
    /** Side of a key that stands out from the housing; only the LCD model has such keys. */
    public final int keySide;
    public final int keyInk;
    public final int print;
    public final int finePrint;
    /** Lines engraved between the groups of controls. */
    public final int divider;
    public final int footerLine;
    /** Symbol on the tap key. */
    public final int tapSymbol;

    // OLED display
    public final int primary;
    public final int primarySoft;
    public final int primaryDim;
    public final int accent;
    public final int accentSoft;
    public final int accentDim;
    public final int digit;
    public final int grid;

    // LCD display
    public final int[] glass;
    public final int segment;
    public final int ghost;
    public final int glow;

    // Buttons that float above the housing
    public final int pill;
    public final int pillBorder;
    public final int pillInk;
    public final int keepPill;
    public final int keepPillBorder;
    public final int keepPillInk;

    public DigitalTheme(Settings settings) {
        lcd = settings.lcd;
        String[] housing = (lcd ? lcdHousing(settings.lcdBody) : oledHousing(settings.oledBody)).split("\\|");
        rim = hexes(housing[0]);
        body = hexes(housing[1]);
        key = hexes(housing[2]);
        int[] ink = hexes(housing[3]);
        keyInk = ink[0];
        print = ink[1];
        finePrint = ink[lcd ? 2 : 1];
        keySide = lcd ? ink[3] : 0;
        keyBorder = lcd ? black(0.36) : oledKeyBorder(settings.oledBody);
        boolean beige = lcd && settings.lcdBody.equals("beige");
        divider = beige ? black(0.10) : white(0.07);
        footerLine = beige ? black(0.10) : white(0.06);
        tapSymbol = hex(beige ? "b45309" : "fbbf24");

        boolean violet = settings.oledScreen.equals("violet");
        boolean ice = settings.oledScreen.equals("ice");
        boolean crimson = settings.oledScreen.equals("crimson");
        int[] light = oledScreen(settings.oledScreen);
        primary = light[0];
        primarySoft = light[1];
        primaryDim = fade(primary, violet || crimson ? 0.16 : 0.15);
        accent = light[2];
        accentSoft = light[3];
        accentDim = fade(accent, violet || crimson ? 0.19 : ice ? 0.20 : 0.18);
        digit = light[4];
        grid = light[5];

        int[] crystal = lcdBacklight(settings.lcdBacklight);
        glass = new int[]{crystal[0], crystal[1]};
        segment = crystal[2];
        boolean pale = settings.lcdBacklight.equals("sage") || settings.lcdBacklight.equals("white");
        ghost = fade(segment, pale ? 0.085 : 0.09);
        glow = lcdGlow(settings.lcdBacklight);

        Background background = settings.background();
        boolean midLight = background == Background.MID_LIGHT;
        boolean midDark = background == Background.MID_DARK;
        if (background.isLight()) {
            pill = midLight ? rgba(248, 250, 253, 0.88) : white(0.86);
            pillBorder = rgba(15, 23, 42, midLight ? 0.16 : 0.15);
            pillInk = hex(midLight ? "181d26" : "1e293b");
            keepPill = rgba(254, 243, 199, midLight ? 0.94 : 0.92);
            keepPillBorder = rgba(217, 119, 6, midLight ? 0.46 : 0.42);
            keepPillInk = hex("92400e");
        } else {
            pill = rgba(24, 27, 34, midDark ? 0.82 : 0.88);
            pillBorder = white(midDark ? 0.16 : 0.14);
            pillInk = hex(midDark ? "f1f5f9" : "e2e8f0");
            keepPill = rgba(245, 158, 11, 0.16);
            keepPillBorder = rgba(251, 191, 36, 0.45);
            keepPillInk = hex("fde68a");
        }
    }

    /** Rim, body, keys, then lettering of the keys and of the housing. */
    private static String oledHousing(String body) {
        switch (body) {
            case "black": return "4a505c 292d36 121419|1d2027 13151b 0b0d11|262a34 161920|e2e8f0 8b95a5";
            case "white": return "f8fafc cfd7e3 8e98a8|bcc4d0 a2abb9 8892a2|d5dce6 b3bcc9|1a2230 242d3d";
            case "navy": return "7da0c4 3b5978 1c2d42|1e2d42 152030 0d1520|273952 172334|e2e8f0 93adc8";
            case "sage": return "fcf8ee e0d2b4 9e8d6b|dbd0b7 c4b596 aa9978|e8dfd0 cbbeaa|261e12 332818";
            case "rose": return "f8eee4 d6bba4 91765f|cdb6a0 b59d87 98806a|3d3530 27221e|f9f3ed 2b221c";
            default: return "f2efe8 c2bdb1 807c72|9f9c94 88857d 706d65|41403b 2b2a27|f5f2eb 23221f";
        }
    }

    private static int oledKeyBorder(String body) {
        switch (body) {
            case "white": return rgba(15, 23, 42, 0.18);
            case "sage": return rgba(38, 28, 14, 0.20);
            case "rose": return rgba(24, 18, 14, 0.45);
            case "silver": return rgba(20, 18, 14, 0.45);
            default: return white(0.12);
        }
    }

    /** Rim, body, keys, then lettering of the keys, large and small lettering of the housing, side of the keys. */
    private static String lcdHousing(String body) {
        switch (body) {
            case "beige": return "ede6d6 cfc5b1 998f7c|e5decb d6ceb9 c2b9a3|efe9da d4ccb8|292524 292524 57534e 8c8370";
            case "black": return "2d3038 181a1f 090a0d|1b1d23 14161b 0d0e12|262932 17191f|f1f5f9 e2e8f0 8b95a5 07080a";
            case "olive": return "5a6351 3b4235 1f241c|444c3d 353c30 272d23|505948 373e32|f1f5f0 e3ebe0 aebaa9 181c16";
            case "navy": return "3d4e66 253142 121924|2a374b 202b3b 161e2b|35455d 232e40|f1f5f9 dbeafe 93adc8 0e141d";
            case "burgundy":
                return "6e3842 482129 260f14|542730 401d24 2d1318|63303a 431e26|fff1f2 ffe4e6 fda4af 1f0b10";
            default: return "3d424d 232730 111318|2b303a 21252d 181b22|333946 21252e|f1f5f9 cbd5e1 94a3b8 0e1015";
        }
    }

    /** Main color with its lighter shade, accent with its lighter shade, digits, and lines that are not lit. */
    private static int[] oledScreen(String screen) {
        switch (screen) {
            case "emerald": return hexes("34d399 a7f3d0 facc15 fef08a ecfdf5 132a24");
            case "violet": return hexes("a78bfa ddd6fe f472b6 fbcfe8 f5f3ff 221a36");
            case "ice": return hexes("e2e8f0 ffffff 38bdf8 bae6fd ffffff 1e2631");
            case "crimson": return hexes("fb7185 fecdd3 fbbf24 fde68a fff1f2 2f161d");
            default: return hexes("38bdf8 bae6fd fbbf24 fef08a ecfeff 152233");
        }
    }

    /** Upper and lower end of the glass, and the dark segments. */
    private static int[] lcdBacklight(String backlight) {
        switch (backlight) {
            case "green": return hexes("9ef09e 74d678 0f2914");
            case "amber": return hexes("fcd37d eba844 291805");
            case "ice": return hexes("bae6fd 7dd3fc 0c2336");
            case "white": return hexes("f1f5f9 d8e1ec 161c26");
            default: return hexes("cfd7bf bfc9ad 232c22");
        }
    }

    /** Light that the glass throws onto its frame. */
    private static int lcdGlow(String backlight) {
        switch (backlight) {
            case "green": return rgba(116, 214, 120, 0.24);
            case "amber": return rgba(245, 158, 11, 0.25);
            case "ice": return rgba(56, 189, 248, 0.25);
            case "white": return fade(WHITE, 0.22);
            default: return 0;
        }
    }
}
