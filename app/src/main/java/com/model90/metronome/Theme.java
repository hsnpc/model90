package com.model90.metronome;

import static com.model90.metronome.graphics.Colors.BLACK;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.hexes;
import static com.model90.metronome.graphics.Colors.mix;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import com.model90.metronome.Settings.Background;

/**
 * All colors of the mechanical models and their controls, worked out from the chosen model, finishes and
 * background. Immutable; a changed setting produces a new theme.
 */
public final class Theme {

    public final boolean classic;
    /** Whether the studio background is one of the two light ones. */
    public final boolean light;
    public final Background background;

    // Labels in front of the studio
    public final int stageInk;
    public final int stageBell;
    public final int stageBasicBell;
    public final int stageStart;
    public final int stageStop;
    public final int stageHalo;
    public final int stageSnapOff;

    // Modern housing
    public final int shellHighlight;
    public final int shellUpper;
    public final int shellMid;
    public final int shellLower;
    public final int shellShadow;
    public final int shellEdge;
    public final int wellLight;
    public final int wellDark;
    public final int cheekLeft;
    public final int cheekRight;
    public final int grooveLight;
    public final int bodyInk;
    public final int footFill;
    public final int footStroke;
    public final int footHighlight;

    // Scale
    public final int scaleInk;
    public final int scaleAccent;
    public final int scaleAccentText;
    public final int scaleNear;
    public final int scaleNearText;

    // Shadow cast onto the housing
    public final int umbra;
    public final float umbraOpacity;
    public final float penumbraOpacity;

    // Classic wood, each from light to dark
    public final int[] woodCap;
    public final int[] woodRim;
    public final int[] woodFront;
    public final int[] woodBevelLeft;
    public final int[] woodBevelRight;
    public final int[] woodApron;
    public final int[] woodLedge;
    public final int[] woodFoot;
    public final int[] woodInnerLeft;
    public final int[] woodInnerRight;
    public final int woodGrainDark;
    public final int woodGrainLight;
    public final int woodEdge;

    // Classic metal parts
    public final int[] metal;
    public final int[] keyMetal;
    public final int[] plateMetal;
    public final int metalStroke;
    public final int plaqueInk;
    public final int plaqueEtch;

    // Tempo card and control card
    public final int accent;
    public final int accentHigh;
    public final int accentInk;
    /** Accent of small details; differs from {@link #accent} for the black body on light backgrounds. */
    public final int spark;
    public final int sparkInk;
    public final int ink;
    public final int inkSoft;
    public final int checkBorder;
    public final int button;
    public final int buttonBorder;
    public final int well;
    public final int wellBorder;
    public final int track;
    public final int cardTop;
    public final int cardBottom;
    public final int cardBorder;

    public Theme(Settings settings) {
        classic = settings.classic;
        background = settings.background();
        light = background.isLight();

        boolean dark = background == Background.DARK;
        boolean midDark = background == Background.MID_DARK;
        boolean midLight = background == Background.MID_LIGHT;

        stageInk = hex(dark ? "c0c7d2" : midDark ? "e2e8f0" : midLight ? "1e2430" : "394250");
        stageBell = hex(!light ? "fbbf24" : midLight ? "6d4309" : "75480b");
        stageStart = hex(!light ? "34d399" : midLight ? "064e3b" : "047857");
        stageBasicBell = hex(!light ? "34d399" : midLight ? "066549" : "047857");
        stageStop = hex(!light ? "fda4af" : midLight ? "9f2040" : "a12545");
        stageHalo = hex(dark ? "202329" : midDark ? "353a43" : midLight ? "929ba8" : "d0d5dc");
        stageSnapOff = hex(dark ? "a1a1aa" : midDark ? "cbd5e1" : midLight ? "3f4654" : "52525b");

        int[] shell = shell(settings.body);
        shellHighlight = shell[0];
        shellMid = shell[1];
        shellShadow = shell[2];
        wellLight = shell[3];
        wellDark = shell[4];
        if (settings.body.equals("black")) {
            shellUpper = hex("343942");
            shellLower = hex("1d2027");
            shellEdge = hex("0b0d11");
            cheekLeft = hex("121419");
            cheekRight = hex("323741");
            grooveLight = hex("16191f");
        } else {
            shellUpper = mix(shellHighlight, 0.38, shellMid);
            shellLower = mix(shellMid, 0.42, shellShadow);
            shellEdge = mix(shellShadow, 0.87, BLACK);
            cheekLeft = mix(wellDark, 0.78, BLACK);
            cheekRight = mix(shellHighlight, 0.58, wellLight);
            grooveLight = mix(wellDark, 0.93, BLACK);
        }
        footFill = hex(light ? "14171c" : "949ca8");
        footStroke = hex(light ? "2a2e36" : "565e6b");
        footHighlight = white(!light ? 0.34 : midLight ? 0.12 : 0.10);

        boolean black = settings.body.equals("black");
        boolean darkWood = settings.body.equals("dark-wood");
        boolean paleBody = !black && !darkWood;
        bodyInk = hex(paleBody ? "231e1b" : darkWood ? "f2dfc7" : "e5e7eb");
        scaleInk = hex(paleBody ? "211d1b" : darkWood ? "f2dfc7" : "e2e8f0");
        scaleAccent = hex(classic ? "b45309" : paleBody ? "78410e" : "fbbf24");
        scaleAccentText = hex(classic ? "9a3412" : paleBody ? "673608" : "fde68a");
        scaleNear = hex(classic ? "92400e" : paleBody ? "82501f" : "fcd34d");
        scaleNearText = hex(classic ? "78350f" : paleBody ? "724618" : "fef08a");
        umbra = hex(classic ? "0a0704" : paleBody ? "161210" : darkWood ? "080403" : "020306");
        umbraOpacity = classic ? 0.44f : paleBody ? 0.30f : darkWood ? 0.62f : 0.68f;
        penumbraOpacity = classic ? 0.18f : paleBody ? 0.13f : darkWood ? 0.26f : 0.28f;

        int[][] woods = woods(settings.wood);
        woodCap = woods[0];
        woodRim = woods[1];
        woodFront = woods[2];
        woodBevelLeft = woods[3];
        woodBevelRight = woods[4];
        woodApron = woods[5];
        woodLedge = woods[6];
        woodFoot = woods[7];
        woodInnerLeft = woods[8];
        woodInnerRight = woods[9];
        woodGrainDark = woods[10][0];
        woodGrainLight = woods[10][1];
        woodEdge = woods[10][2];

        int[][] metals = metals(settings.parts);
        metal = metals[0];
        keyMetal = metals[1];
        plateMetal = metals[2];
        metalStroke = metals[3][0];
        plaqueInk = metals[3][1];
        plaqueEtch = plaqueEtch(settings.parts);

        int[] accents = classic ? partsAccent(settings.parts, light) : bodyAccent(settings.body, light);
        accent = accents[0];
        accentHigh = accents[1];
        accentInk = accents[2];
        boolean warmDetails = !classic && black && light;
        spark = warmDetails ? hex("9a6b26") : accent;
        sparkInk = warmDetails ? hex("ffffff") : accentInk;

        int modernInk = hex(light ? "1b2028" : "f2f4f8");
        int classicInk = hex(light ? "251c14" : "f5efe6");
        ink = classic ? classicInk : modernInk;
        inkSoft = classic ? fade(classicInk, light ? 0.64 : 0.66) : fade(modernInk, light ? 0.62 : 0.66);
        checkBorder = fade(modernInk, 0.32);
        track = light ? rgba(15, 23, 42, 0.22) : white(0.16);
        if (classic) {
            int recess = light ? mix(woodFront[0], 0.14, rgba(36, 24, 14, 0.08))
                : midDark ? mix(woodFront[3], 0.26, rgba(10, 8, 5, 0.62))
                : mix(woodFront[3], 0.26, rgba(8, 6, 4, 0.66));
            button = recess;
            buttonBorder = fade(metal[1], 0.38);
            well = recess;
            wellBorder = fade(metal[1], 0.24);
            cardTop = light ? mix(woodCap[0], 0.18, hex("f7f2e8"))
                : mix(woodFront[1], 0.28, hex(midDark ? "221a14" : "1c1510"));
            cardBottom = light ? mix(woodFront[0], 0.16, hex("eae0d0"))
                : mix(woodFront[3], 0.34, hex(midDark ? "15100c" : "100c09"));
            cardBorder = mix(metal[1], 0.52, rgba(0, 0, 0, 0.25));
        } else if (light) {
            button = mix(shellMid, 0.11, white(0.78));
            buttonBorder = mix(shellShadow, 0.26, rgba(15, 23, 42, 0.13));
            well = mix(shellMid, 0.09, rgba(15, 23, 42, 0.07));
            wellBorder = mix(shellMid, 0.18, rgba(15, 23, 42, 0.09));
            cardTop = mix(shellHighlight, 0.24, hex("f6f8fa"));
            cardBottom = mix(shellMid, 0.20, hex("e5eaf0"));
            cardBorder = mix(shellShadow, 0.28, rgba(15, 23, 42, 0.14));
        } else {
            button = hex(midDark ? "21252d" : "191c22");
            buttonBorder = white(0.08);
            well = hex("050608");
            wellBorder = white(0.05);
            cardTop = hex(midDark ? "171a20" : "111317");
            cardBottom = hex(midDark ? "0f1115" : "090a0d");
            cardBorder = mix(accent, 0.42, white(0.08));
        }
    }

    /** Highlight, middle and shadow of the housing, then the lit and the shaded end of the scale recess. */
    private static int[] shell(String body) {
        switch (body) {
            case "ivory": return hexes("f9f3e3 e9dec7 b8ab93 eee7d7 dcd1bb");
            case "pink": return hexes("f6c8d8 e0a6ba b47e94 f1cbd8 dfafbf");
            case "blue": return hexes("bfd9ed 99bad5 6689a9 c9deef a7c3db");
            case "light-wood": return hexes("e5bb87 cc9d69 99714e e5c399 d2ab7f");
            case "dark-wood": return hexes("82563e 643e2c 3c251b 614330 422a1f");
            default: return hexes("474c56 282c34 14171c 272b33 1d2027");
        }
    }

    /** Cap, rim, front, left bevel, right bevel, apron, ledge, foot, inner left, inner right, grain and edge. */
    private static int[][] woods(String wood) {
        String colors;
        switch (wood) {
            case "oak":
                colors = "e6bc82 c9985a a8773c 855a28|dcaf74 c49255 9f6f36 7a5122|ca995c b28044 92632d 70491d"
                    + "|e2b77d be8d50 8e602b|9c6d35 764e20 4d3011|cfa063 b8864a 986932 784f21 5e3c17"
                    + "|ecc48c b8874b 7c5324|966832 704b20 462c10|523516 2e1c0a|ad7c43 785124|4a2c0f ffe2b3 fff0d4";
                break;
            case "maple":
                colors = "f7e2bf e5c699 cca675 ab8353|f0d7b0 dec093 c29c6c 9c7648|e6c89c d4b182 b99262 967043"
                    + "|f5dfc0 dbb98b b38c5e|be9868 987347 6e4f2c|ebd0a6 d9b789 be9868 9f794c 825f36"
                    + "|faebd2 d9b78a a17b4e|b89162 916d42 634626|6e502f 422e19|cfa97a 9c774b|63401c fff7e8 ffffff";
                break;
            case "cherry":
                colors = "d4835a b35f39 8f4424 6b2e15|c7754d ac5a35 884021 612912|b3603a 994b29 78351a 57220d"
                    + "|cf7d55 a3522f 733218|823a1d 5c240f 381306|b8653f 9e4f2c 7d391d 5e2610 471a09"
                    + "|da8b63 a1512e 632a13|80391c 59230e 331105|451b0b 260d04|964928 612912|361105 f09d75 ffd4be";
                break;
            case "mahogany":
                colors = "9c4936 7a3020 591e12 3d1109|8f3f2d 742c1d 541b10 380e07|7c3222 632315 49160c 300c06"
                    + "|964432 6e291b 47150b|541b10 380f08 1f0703|823625 692618 4e180e 360e07 260804"
                    + "|a6523e 6e291b 401209|521a0f 360e07 1c0603|2b0b05 170502|632315 3b1108|190401 c46852 f5b5a6";
                break;
            case "ebony":
                colors = "524f4c 3a3836 262523 171615|474442 353331 232220 141312|3d3b38 2e2c2a 201f1d 141312"
                    + "|4f4c49 363432 21201e|292725 1b1a18 0e0d0c|403e3b 302e2c 22211f 171615 100f0e"
                    + "|595652 383633 1f1e1c|2b2927 1c1b19 0d0c0b|1a1917 0c0b0a|363431 1f1e1c|060605 78736d bdb7af";
                break;
            default:
                colors = "be8b59 976538 754b26 593619|ae7b4b 986639 764b25 523216|986639 7f512a 613b1c 452811"
                    + "|b68352 8a5a31 5e3a1c|6b4220 492b13 2b1708|9c693c 83542c 653e1e 492b13 38200c"
                    + "|c2905f 885830 4f3016|6e4320 4d2d14 2a1608|362111 1c1008|7d512c 4e3018|261205 d9a16c ffdcb5";
        }
        return groups(colors);
    }

    /** Levers and plaque, winding key, scale plate, then outline and plaque lettering. */
    private static int[][] metals(String parts) {
        switch (parts) {
            case "copper":
                return groups("ffe7da e5926b bc5d38 783118|ffe4d6 df8860 8f3e1e f2ad8d 59220e"
                    + "|dec5b8 f3e3da fbf2ec ebd7cc c9ab9c|4d1d0c 331106");
            case "bronze":
                return groups("eed7b5 a88254 73532d 3d2a14|ebd2ad 9e784b 593e1f bfa074 33220f"
                    + "|cfc3ae e8dfd0 f4eee2 dfd5c3 b8aa92|261809 f7ead6");
            case "silver":
                return groups("f8fafc e2e7ee bcc4cf 848d99|f3f4f6 d1d5db 6b7280 e5e7eb 4b5563"
                    + "|c9cdd2 eceff2 f9fafb e2e6ea b8bec6|374151 1f242d");
            case "iron":
                return groups("767f8d 505763 323740 1c1f25|808998 4e5561 262a32 606876 171a20"
                    + "|cec9bd ebe7dd f6f3eb dfdad0 bab4a8|15181e e5e7eb");
            default:
                return groups("fbf0d1 e3c483 b89249 785a22|faecc8 dab974 8d6d32 ead298 59421a"
                    + "|d8cca8 f3ead1 faf5e6 e8dec0 c5b690|4a3614 2c1c08");
        }
    }

    private static int plaqueEtch(String parts) {
        switch (parts) {
            case "copper": return rgba(255, 238, 228, 0.40);
            case "bronze": return rgba(0, 0, 0, 0.52);
            case "silver": return white(0.45);
            case "iron": return rgba(0, 0, 0, 0.55);
            default: return white(0.36);
        }
    }

    /** Accent, brighter accent and text on it, following the body color of the Modern model. */
    private static int[] bodyAccent(String body, boolean light) {
        switch (body) {
            case "ivory": return hexes(light ? "8a7052 a18666 fffdf8" : "d5c19e e6d6b8 221c14");
            case "pink": return hexes(light ? "a65c78 bd708d fff8fa" : "d896ad e8b0c3 26121a");
            case "blue": return hexes(light ? "4c7499 6089b0 f7fbff" : "8cb4d6 a8c9e6 101d29");
            case "light-wood": return hexes(light ? "8c6036 a37346 fffaf3" : "d2a16b e3b784 24170c");
            case "dark-wood": return hexes(light ? "6c4330 82543e fff9f5" : "c48a66 d9a380 21120b");
            default: return hexes(light ? "313742 464e5d f8fafc" : "d4b37a e8cc98 171410");
        }
    }

    /** The same, following the metal of the Classic model. */
    private static int[] partsAccent(String parts, boolean light) {
        switch (parts) {
            case "copper": return hexes(light ? "a64d29 bd5f38 fff8f5" : "e08a63 f2a988 240d05");
            case "bronze": return hexes(light ? "73522b 8a6538 fcf7ef" : "b89060 d1ad7e 1c1207");
            case "silver": return hexes(light ? "556273 69778a f8fafc" : "c5ceda dde4ed 161b22");
            case "iron": return hexes(light ? "353b45 48505d f4f6f9" : "828c9b 99a3b2 111419");
            default: return hexes(light ? "9a7432 b08840 fffdf7" : "d9b874 ebd094 211707");
        }
    }

    private static int[][] groups(String text) {
        String[] parts = text.split("\\|");
        int[][] groups = new int[parts.length][];
        for (int i = 0; i < parts.length; i++) groups[i] = hexes(parts[i]);
        return groups;
    }
}
