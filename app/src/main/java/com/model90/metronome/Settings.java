package com.model90.metronome;

import static com.model90.metronome.Numbers.clamp;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.audio.BeatPattern.TickSound;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Everything the user can set, with its defaults.
 *
 * <p>The values are stored as the same JSON texts, under the same names, that the web version kept in its
 * local storage. That way the settings of earlier versions can be taken over as they are.
 */
public final class Settings {

    public enum Background {
        LIGHT("light"), MID_LIGHT("mid-light"), MID_DARK("mid-dark"), DARK("dark");

        final String id;

        Background(String id) {
            this.id = id;
        }

        public boolean isLight() {
            return this == LIGHT || this == MID_LIGHT;
        }
    }

    public enum Shadows {
        OFF("off"), SIMPLE("simple"), COMPLEX("complex");

        final String id;

        Shadows(String id) {
            this.id = id;
        }
    }

    /** Settings that are stored together, under the name of the group. */
    public enum Group {
        PLAYBACK("model90.playback"), APPEARANCE("model90.appearance"), DIGITAL("model90.digital"),
        LANGUAGE("model90.language");

        final String key;

        Group(String key) {
            this.key = key;
        }
    }

    public static final int MIN_BPM = 40;
    public static final int MAX_BPM = 208;
    public static final int MIN_DIGITAL_BPM = 30;
    public static final int MAX_DIGITAL_BPM = 300;
    public static final int MAX_VOLUME = 130;
    public static final int MIN_SWING = 15;
    public static final int MAX_SWING = 55;
    public static final int MIN_SIZE = 50;
    public static final int MAX_SIZE = 110;

    /** Beats between two bells, in the order in which the bell lever steps through them. */
    public static final int[] BASIC_BELLS = {0, 2, 3, 4, 6};
    private static final int[] EXTENDED_BELLS = {0, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12};

    // Names of the colors to choose from
    private static final List<String> BODIES =
        Arrays.asList("black", "ivory", "pink", "blue", "light-wood", "dark-wood");
    private static final List<String> WOODS = Arrays.asList("walnut", "oak", "maple", "cherry", "mahogany", "ebony");
    private static final List<String> PENDULUMS = Arrays.asList("silver", "gray", "black", "red", "blue", "rainbow");
    private static final List<String> PARTS = Arrays.asList("brass", "copper", "bronze", "silver", "iron");
    private static final List<String> OLED_BODIES = Arrays.asList("silver", "black", "white", "navy", "sage", "rose");
    private static final List<String> OLED_SCREENS = Arrays.asList("cyan", "emerald", "violet", "ice", "crimson");
    private static final List<String> LCD_BODIES =
        Arrays.asList("charcoal", "beige", "black", "olive", "navy", "burgundy");
    private static final List<String> LCD_BACKLIGHTS = Arrays.asList("sage", "green", "amber", "ice", "white");
    /** Choices for the coarse part of the audio sync in milliseconds. */
    public static final List<Integer> COARSE_SYNC = Arrays.asList(0, 200, 400, 600, 800, 1000);
    /** The fine part goes up to this value in both directions. */
    public static final int MAX_FINE_SYNC = 100;
    public static final int FINE_SYNC_STEP = 5;

    private static final long SAVE_DELAY_MS = 180;

    // Playback
    public int bpm;
    public boolean extendedBell;
    public int bellBeats;
    public boolean snap;
    public boolean controlSounds;
    public boolean backgroundPlay;
    public boolean tiltToStart;
    public boolean preSwing;
    public boolean autoLatch;
    public Shadows shadows;
    public TickSound tickSound;
    public int volume;
    public boolean muted;
    public int coarseSyncMs;
    public int fineSyncMs;

    // Appearance of the mechanical models, partly shared with the digital ones
    public boolean classic;
    public boolean tempoMarkings;
    public boolean rodScaleModern;
    public boolean rodScaleClassic;
    public String body;
    public String wood;
    public String pendulum;
    public String parts;
    /** Null while the background follows the system theme. */
    public Background chosenBackground;
    public int swingDegrees;
    public int sizePercent;
    public boolean firstBeatRight;

    // Digital Model 100
    public boolean digitalMode;
    public boolean digitalUnlocked;
    public boolean lcd;
    public int digitalBpm;
    public int maxBeats;
    public int[] accents;
    public int rhythmTier;
    public String rhythm;
    public int digitalSizePercent;
    public String oledBody;
    public String oledScreen;
    public String lcdBody;
    public String lcdBacklight;
    public boolean muteBeats;
    public boolean muteHeadOnly;
    public boolean accentSingleBeat;
    public boolean resetAccentsOnRhythm;
    public boolean beatLamps;
    public boolean oledTempoBar;
    public boolean swingWhenStopped;

    /** Null while the language follows the system. */
    public String language;

    private final SharedPreferences store;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable save = this::saveNow;
    private final Set<Group> unsaved = EnumSet.noneOf(Group.class);
    private boolean systemDark;

    public Settings(SharedPreferences store, boolean systemDark) {
        this.store = store;
        this.systemDark = systemDark;
        load();
    }

    /** Reads what is stored; anything missing or invalid gets its default. */
    public void load() {
        setDefaults();
        language = store.getString(Group.LANGUAGE.key, null);
        readPlayback(stored(Group.PLAYBACK));
        readAppearance(stored(Group.APPEARANCE));
        readDigital(stored(Group.DIGITAL));
    }

    /**
     * Forgets everything but the language. The defaults are not stored: the color of the body depends on the
     * system theme until the user chooses something. The groups stay behind empty, because settings of an earlier
     * version may still be waiting to take a place that is free.
     */
    public void reset() {
        SharedPreferences.Editor editor = store.edit();
        for (Group group : EnumSet.complementOf(EnumSet.of(Group.LANGUAGE))) {
            editor.putString(group.key, "{}");
            unsaved.remove(group);
        }
        editor.apply();
        setDefaults();
    }

    private void setDefaults() {
        bpm = 108;
        extendedBell = false;
        bellBeats = 4;
        snap = true;
        controlSounds = true;
        backgroundPlay = false;
        tiltToStart = true;
        preSwing = false;
        autoLatch = false;
        shadows = Shadows.SIMPLE;
        tickSound = TickSound.TICK_TOCK;
        volume = 97;
        muted = false;
        coarseSyncMs = 0;
        fineSyncMs = 0;

        classic = false;
        tempoMarkings = true;
        rodScaleModern = false;
        rodScaleClassic = true;
        body = systemDark ? "ivory" : "black";
        wood = "walnut";
        pendulum = "silver";
        parts = "brass";
        chosenBackground = null;
        swingDegrees = 35;
        sizePercent = 95;
        firstBeatRight = false;

        digitalMode = false;
        digitalUnlocked = false;
        lcd = false;
        digitalBpm = 108;
        maxBeats = 6;
        accents = new int[]{BeatPattern.ACCENT, BeatPattern.NORMAL, BeatPattern.NORMAL, BeatPattern.NORMAL};
        rhythmTier = 4;
        rhythm = DigitalRhythm.PLAIN;
        digitalSizePercent = 95;
        oledBody = "silver";
        oledScreen = "cyan";
        lcdBody = "charcoal";
        lcdBacklight = "sage";
        muteBeats = true;
        muteHeadOnly = false;
        accentSingleBeat = false;
        resetAccentsOnRhythm = false;
        beatLamps = true;
        oledTempoBar = true;
        swingWhenStopped = false;
    }

    /* ----------------------------------------------------------------------- derived values */

    public Background background() {
        if (chosenBackground != null) return chosenBackground;
        return systemDark ? Background.DARK : Background.LIGHT;
    }

    /** @return whether the background changes with it */
    public boolean setSystemDark(boolean dark) {
        boolean changes = chosenBackground == null && dark != systemDark;
        systemDark = dark;
        return changes;
    }

    public int[] bellSteps() {
        return extendedBell ? EXTENDED_BELLS : BASIC_BELLS;
    }

    /** Position of the current bell setting among {@link #bellSteps()}. */
    public int bellStep() {
        int[] steps = bellSteps();
        for (int i = 0; i < steps.length; i++) {
            if (steps[i] == bellBeats) return i;
        }
        return 0;
    }

    public int syncMs() {
        return coarseSyncMs + fineSyncMs;
    }

    /** Volume that is actually heard. */
    public int audibleVolume() {
        return muted ? 0 : volume;
    }

    public static int[] defaultAccents(int beats, boolean accentSingleBeat) {
        int[] accents = new int[beats];
        Arrays.fill(accents, BeatPattern.NORMAL);
        if (beats > 1 || accentSingleBeat) accents[0] = BeatPattern.ACCENT;
        return accents;
    }

    /* ----------------------------------------------------------------------------- reading */

    private JSONObject stored(Group group) {
        String text = store.getString(group.key, null);
        if (text == null) return new JSONObject();
        try {
            return new JSONObject(text);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private void readPlayback(JSONObject saved) {
        snap = saved.optBoolean("snapToMaelzel", snap);
        controlSounds = saved.optBoolean("ratchetSound", controlSounds);
        backgroundPlay = saved.optBoolean("backgroundPlay", backgroundPlay);
        tiltToStart = saved.optBoolean("tiltToStart", tiltToStart);
        preSwing = saved.optBoolean("preSwing", preSwing);
        autoLatch = saved.optBoolean("autoLatch", autoLatch);
        Object mode = saved.opt("shadowMode");
        if (mode instanceof Boolean) shadows = (Boolean) mode ? Shadows.SIMPLE : Shadows.OFF;
        for (Shadows value : Shadows.values()) {
            if (value.id.equals(mode)) shadows = value;
        }
        for (TickSound value : TickSound.values()) {
            if (id(value).equals(saved.optString("tickSoundMode"))) tickSound = value;
        }
        extendedBell = "slider".equals(saved.optString("bellMode"));
        int beats = saved.optInt("bellBeats", bellBeats);
        for (int step : bellSteps()) {
            if (step == beats) bellBeats = beats;
        }
        bpm = clamp((int) Math.round(saved.optDouble("bpm", bpm)), MIN_BPM, MAX_BPM);
        if (snap) bpm = MaelzelScale.nearestMark(bpm);
        volume = clamp(saved.optInt("volumePercent", volume), 0, MAX_VOLUME);
        muted = saved.optBoolean("isMuted", muted);
        int coarse = saved.optInt("coarseSyncMs", 0);
        if (COARSE_SYNC.contains(coarse)) coarseSyncMs = coarse;
        int fine = saved.optInt("fineSyncMs", 0);
        if (Math.abs(fine) <= MAX_FINE_SYNC && fine % FINE_SYNC_STEP == 0) fineSyncMs = fine;
    }

    private void readAppearance(JSONObject saved) {
        classic = "classic".equals(saved.optString("modelStyle"));
        tempoMarkings = saved.optBoolean("tempoMarkings", tempoMarkings);
        rodScaleModern = saved.optBoolean("rodScaleModern", rodScaleModern);
        rodScaleClassic = saved.optBoolean("rodScaleClassic", rodScaleClassic);
        body = choice(saved, "body", BODIES, body);
        wood = choice(saved, "wood", WOODS, wood);
        pendulum = choice(saved, "pendulum", PENDULUMS, pendulum);
        parts = choice(saved, "parts", PARTS, parts);
        if (saved.optBoolean("backgroundUserSet")) {
            for (Background value : Background.values()) {
                if (value.id.equals(saved.optString("background"))) chosenBackground = value;
            }
        }
        swingDegrees = clamp(saved.optInt("swingDegrees", swingDegrees), MIN_SWING, MAX_SWING);
        sizePercent = clamp(saved.optInt("sizePercent", sizePercent), MIN_SIZE, MAX_SIZE);
        firstBeatRight = "right".equals(saved.optString("firstBeatDirection"));
    }

    private void readDigital(JSONObject saved) {
        digitalMode = saved.optBoolean("isDigitalMode", digitalMode);
        digitalUnlocked = saved.optBoolean("digitalUnlocked", digitalUnlocked);
        lcd = "lcd".equals(saved.optString("digitalModel"));
        digitalBpm = clamp(saved.optInt("digitalBpm", digitalBpm), MIN_DIGITAL_BPM, MAX_DIGITAL_BPM);
        maxBeats = saved.optInt("digitalMaxBeats") == 12 ? 12 : 6;
        int beats = clamp(saved.optInt("digitalBeats", accents.length), 1, maxBeats);
        int tier = saved.optInt("rhythmTier");
        if (tier == 6 || tier == 9) rhythmTier = tier;
        DigitalRhythm savedRhythm = DigitalRhythm.byId(saved.optString("rhythmId"));
        if (savedRhythm != null && savedRhythm.tier <= rhythmTier) rhythm = savedRhythm.id;
        accentSingleBeat = saved.optBoolean("beat1DefaultAccent", accentSingleBeat);
        muteBeats = saved.optBoolean("muteBeatsEnabled", muteBeats);
        accents = defaultAccents(beats, accentSingleBeat);
        JSONArray levels = saved.optJSONArray("digitalAccents");
        if (levels != null && levels.length() == beats) {
            for (int i = 0; i < beats; i++) {
                int level = levels.optInt(i, BeatPattern.NORMAL);
                boolean valid = level == BeatPattern.NORMAL || level == BeatPattern.ACCENT
                    || level == BeatPattern.MUTED && muteBeats;
                accents[i] = valid ? level : BeatPattern.NORMAL;
            }
        }
        digitalSizePercent = clamp(saved.optInt("digitalSizePercent", digitalSizePercent), MIN_SIZE, MAX_SIZE);
        oledBody = choice(saved, "oledBody", OLED_BODIES, oledBody);
        oledScreen = choice(saved, "oledScreen", OLED_SCREENS, oledScreen);
        lcdBody = choice(saved, "lcdBody", LCD_BODIES, lcdBody);
        lcdBacklight = choice(saved, "lcdBacklight", LCD_BACKLIGHTS, lcdBacklight);
        muteHeadOnly = "head".equals(saved.optString("muteBeatMode"));
        resetAccentsOnRhythm = saved.optBoolean("resetAccentsOnRhythm", resetAccentsOnRhythm);
        beatLamps = saved.optBoolean("beatLeds", beatLamps);
        oledTempoBar = saved.optBoolean("oledTempoBar", oledTempoBar);
        swingWhenStopped = saved.optBoolean("showSwingWhenStopped", swingWhenStopped);
    }

    private static String choice(JSONObject saved, String key, List<String> allowed, String fallback) {
        String value = saved.optString(key);
        return allowed.contains(value) ? value : fallback;
    }

    private static String id(TickSound sound) {
        switch (sound) {
            case TOCK_TICK: return "tock-tick";
            case TICK_ONLY: return "tick-only";
            case TOCK_ONLY: return "tock-only";
            default: return "tick-tock";
        }
    }

    /* ----------------------------------------------------------------------------- writing */

    /**
     * Saves the group of a changed setting soon; several changes in quick succession are written once. The other
     * groups stay as they are, so that defaults that nobody has touched are not mistaken for a choice.
     */
    public void saveLater(Group group) {
        unsaved.add(group);
        handler.removeCallbacks(save);
        handler.postDelayed(save, SAVE_DELAY_MS);
    }

    /** Saves changes that are still waiting, e.g. because the app is left. */
    public void flush() {
        if (!unsaved.isEmpty()) saveNow();
    }

    private void saveNow() {
        handler.removeCallbacks(save);
        SharedPreferences.Editor editor = store.edit();
        for (Group group : unsaved) editor.putString(group.key, textOf(group));
        editor.apply();
        unsaved.clear();
    }

    private String textOf(Group group) {
        try {
            switch (group) {
                case PLAYBACK: return playback().toString();
                case APPEARANCE: return appearance().toString();
                case DIGITAL: return digital().toString();
                default: return language;
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e); // Only non-finite numbers can cause this; there are none.
        }
    }

    private JSONObject playback() throws JSONException {
        return new JSONObject()
            .put("bpm", bpm)
            .put("bellMode", extendedBell ? "slider" : "classic")
            .put("bellBeats", bellBeats)
            .put("snapToMaelzel", snap)
            .put("ratchetSound", controlSounds)
            .put("backgroundPlay", backgroundPlay)
            .put("tiltToStart", tiltToStart)
            .put("preSwing", preSwing)
            .put("autoLatch", autoLatch)
            .put("shadowMode", shadows.id)
            .put("tickSoundMode", id(tickSound))
            .put("volumePercent", volume)
            .put("isMuted", muted)
            .put("coarseSyncMs", coarseSyncMs)
            .put("fineSyncMs", fineSyncMs);
    }

    private JSONObject appearance() throws JSONException {
        return new JSONObject()
            .put("modelStyle", classic ? "classic" : "modern")
            .put("tempoMarkings", tempoMarkings)
            .put("rodScaleModern", rodScaleModern)
            .put("rodScaleClassic", rodScaleClassic)
            .put("body", body)
            .put("wood", wood)
            .put("background", chosenBackground != null ? chosenBackground.id : JSONObject.NULL)
            .put("backgroundUserSet", chosenBackground != null)
            .put("pendulum", pendulum)
            .put("parts", parts)
            .put("swingDegrees", swingDegrees)
            .put("sizePercent", sizePercent)
            .put("firstBeatDirection", firstBeatRight ? "right" : "left");
    }

    private JSONObject digital() throws JSONException {
        return new JSONObject()
            .put("isDigitalMode", digitalMode)
            .put("digitalUnlocked", digitalUnlocked)
            .put("digitalModel", lcd ? "lcd" : "oled")
            .put("digitalBpm", digitalBpm)
            .put("digitalMaxBeats", maxBeats)
            .put("digitalBeats", accents.length)
            .put("digitalAccents", new JSONArray(accents))
            .put("rhythmTier", rhythmTier)
            .put("rhythmId", rhythm)
            .put("digitalSizePercent", digitalSizePercent)
            .put("oledBody", oledBody)
            .put("oledScreen", oledScreen)
            .put("lcdBody", lcdBody)
            .put("lcdBacklight", lcdBacklight)
            .put("muteBeatsEnabled", muteBeats)
            .put("muteBeatMode", muteHeadOnly ? "head" : "whole")
            .put("beat1DefaultAccent", accentSingleBeat)
            .put("resetAccentsOnRhythm", resetAccentsOnRhythm)
            .put("beatLeds", beatLamps)
            .put("oledTempoBar", oledTempoBar)
            .put("showSwingWhenStopped", swingWhenStopped);
    }
}
