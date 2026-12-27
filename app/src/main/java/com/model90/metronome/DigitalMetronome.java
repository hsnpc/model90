package com.model90.metronome;

import com.model90.metronome.Settings.Background;
import com.model90.metronome.Settings.Group;
import com.model90.metronome.audio.AudioEngine;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.audio.BeatPattern;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The digital Model 100: its tempo, beats, accents and rhythm, and the options of its settings panel.
 * Belongs to the {@link Metronome}, which tells the views about changes.
 */
public final class DigitalMetronome {

    /** How long a beat lamp of the housing is lit. */
    private static final double LAMP_SECONDS = 0.090;
    /** Accent, normal and mute, connected by arrows. */
    private static final Pattern LEVEL_LIST = Pattern.compile("<strong>([^<→←]+)[→←]([^<→←]+)[→←]([^<→←]+)</strong>");

    /** Korean screen readers say other words than the help. */
    private static final String[] KOREAN_LEVELS = {"묵음", "보통", "강박"};

    private final Metronome metronome;
    private final Settings settings;
    private final AudioEngine audio;
    /** Names of the accent levels, and the texts they have been taken from. */
    private String[] accentNames;
    private Texts accentTexts;

    DigitalMetronome(Metronome metronome, AudioEngine audio) {
        this.metronome = metronome;
        settings = metronome.settings;
        this.audio = audio;
    }

    private void changedAndSaved(int what) {
        metronome.changedAndSaved(what, Group.DIGITAL);
    }

    /* --------------------------------------------------------------------------- playback */

    private BeatPattern pattern() {
        double[] notes = DigitalRhythm.byId(settings.rhythm).notes;
        return BeatPattern.digital(settings.lcd, settings.accents, notes, settings.muteHeadOnly);
    }

    void start() {
        audio.startDigital(pattern(), settings.digitalBpm);
    }

    /** Lets a running metronome go on with changed beats or another sound. */
    private void updateSound() {
        if (metronome.isSounding()) audio.setPattern(pattern());
    }

    /** Position of the swing at the given instant, from -1 on the left to 1 on the right. */
    public float swingAt(long nanos) {
        return metronome.isPlaying() ? swingAt(audio.phaseAt(audio.displayTime(nanos))) : 0;
    }

    /** @param phase number of beats since the start */
    float swingAt(double phase) {
        return (float) (Math.sin(Math.PI * Math.max(0, phase)) * (settings.firstBeatRight ? 1 : -1));
    }

    /** Level of the beat whose lamp is lit at the given instant; {@link BeatPattern#MUTED} if the lamps are dark. */
    public int lampLevelAt(long nanos) {
        Beat beat = metronome.shownBeat();
        boolean lit = beat != null && settings.beatLamps && audio.displayTime(nanos) - beat.time < LAMP_SECONDS;
        return lit ? beat.level : BeatPattern.MUTED;
    }

    /* --------------------------------------------------------------------- control sounds */

    /** The click of a key; every control has its own pitch and level. */
    public void click(double pitch, double level) {
        click(pitch, level, false);
    }

    /** @param dragging whether the click is one of many while a finger moves on */
    private void click(double pitch, double level, boolean dragging) {
        if (metronome.controlsAudible()) audio.playButtonClick(settings.lcd, pitch, level, dragging);
    }

    /* ------------------------------------------------------------------------------- tempo */

    private boolean changeBpm(double target) {
        int bpm = (int) Math.round(Math.max(Settings.MIN_DIGITAL_BPM, Math.min(Settings.MAX_DIGITAL_BPM, target)));
        if (bpm == settings.digitalBpm) return false;
        settings.digitalBpm = bpm;
        audio.setTempo(bpm);
        return true;
    }

    /** Sets the tempo without a sound. */
    public void setBpm(double target) {
        if (changeBpm(target)) changedAndSaved(Metronome.TEMPO);
    }

    /**
     * Sets the tempo with a click.
     *
     * @param dragging whether a finger moves on through many tempos
     * @return whether the tempo has changed
     */
    public boolean turnTo(double target, boolean dragging) {
        if (!changeBpm(target)) return false;
        click(3050, 0.12, dragging);
        changedAndSaved(Metronome.TEMPO);
        return true;
    }

    /** @return whether the tempo has changed */
    public boolean stepBpm(int difference) {
        return turnTo(settings.digitalBpm + difference, false);
    }

    /* ----------------------------------------------------------------------------- beats */

    private void useDefaultAccents(int beats) {
        settings.accents = Settings.defaultAccents(beats, settings.accentSingleBeat);
    }

    /**
     * @param dragging whether a finger moves on through many numbers
     * @return whether the number of beats has changed
     */
    public boolean setBeats(int target, boolean dragging) {
        int beats = Math.max(1, Math.min(settings.maxBeats, target));
        if (beats == settings.accents.length) return false;
        useDefaultAccents(beats);
        updateSound();
        click(2750, 0.16, dragging);
        changedAndSaved(Metronome.BEATS);
        return true;
    }

    /** One beat more, or back to a single one after the last. */
    public void advanceBeats() {
        int beats = settings.accents.length;
        setBeats(beats < settings.maxBeats ? beats + 1 : 1, false);
    }

    /** Goes on from accent to normal, muted if that is allowed, and back to accent. */
    public void advanceAccent(int beat) {
        int level = settings.accents[beat];
        if (level == BeatPattern.ACCENT) level = BeatPattern.NORMAL;
        else if (level == BeatPattern.NORMAL && settings.muteBeats) level = BeatPattern.MUTED;
        else level = BeatPattern.ACCENT;
        settings.accents[beat] = level;
        click(level == BeatPattern.ACCENT ? 3200 : 2650, 0.14);
        updateSound();
        changedAndSaved(Metronome.BEATS);
    }

    /** Name of an accent level in the current language. */
    public String accentName(int level) {
        Texts texts = metronome.texts();
        if (texts != accentTexts) {
            accentTexts = texts;
            accentNames = texts.language.equals("ko") ? KOREAN_LEVELS : accentNamesFromHelp(texts);
        }
        return accentNames[level];
    }

    /** The help lists the levels in one of its sentences. */
    private static String[] accentNamesFromHelp(Texts texts) {
        String[] names = {texts.get("Mute"), "Normal", "Accent"};
        Matcher list = LEVEL_LIST.matcher(texts.help("digBeats"));
        while (list.find()) names = new String[]{list.group(3).trim(), list.group(2).trim(), list.group(1).trim()};
        return names;
    }

    /* ---------------------------------------------------------------------------- rhythm */

    public void setRhythm(String id) {
        if (id.equals(settings.rhythm)) return;
        settings.rhythm = id;
        if (settings.resetAccentsOnRhythm) useDefaultAccents(settings.accents.length);
        updateSound();
        click(3250, 0.16);
        changedAndSaved(Metronome.BEATS);
    }

    /** The next or previous pattern of the chosen set; the ends of the set are joined. */
    public void stepRhythm(int direction) {
        List<DigitalRhythm> rhythms = DigitalRhythm.inTier(settings.rhythmTier);
        int index = rhythms.indexOf(DigitalRhythm.byId(settings.rhythm));
        setRhythm(rhythms.get(Math.floorMod(index + direction, rhythms.size())).id);
    }

    /* --------------------------------------------------------------- change of the model */

    /** Takes over tempo and beats of the mechanical models. */
    void takeOver(int bpm, int bellBeats) {
        settings.digitalBpm = bpm;
        if (bellBeats > settings.maxBeats) settings.maxBeats = 12;
        settings.accents = new int[Math.max(1, bellBeats)];
        useDefaultPattern();
    }

    void useDefaultPattern() {
        useDefaultAccents(settings.accents.length);
        settings.rhythm = DigitalRhythm.PLAIN;
    }

    /* ----------------------------------------------------------------- settings: the model */

    /** @param lcd the retro LCD model rather than the OLED one */
    public void setLcd(boolean lcd) {
        if (lcd == settings.lcd) return;
        settings.lcd = lcd;
        updateSound();
        click(lcd ? 2100 : 3200, 0.18);
        changedAndSaved(Metronome.LOOK);
    }

    private void lookChanged() {
        click(3100, 0.14);
        changedAndSaved(Metronome.LOOK);
    }

    public void setOledBody(String body) {
        settings.oledBody = body;
        lookChanged();
    }

    public void setOledScreen(String screen) {
        settings.oledScreen = screen;
        lookChanged();
    }

    public void setLcdBody(String body) {
        settings.lcdBody = body;
        lookChanged();
    }

    public void setLcdBacklight(String backlight) {
        settings.lcdBacklight = backlight;
        lookChanged();
    }

    /** The background is shared with the mechanical models. */
    public void setBackground(Background background) {
        metronome.setBackground(background);
        click(2900, 0.15);
    }

    public void setSize(int percent) {
        settings.digitalSizePercent = percent;
        changedAndSaved(Metronome.SIZE);
    }

    /* ------------------------------------------------------------ settings: beats and rhythm */

    /** @param maximum 6 or 12 */
    public void setMaxBeats(int maximum) {
        if (maximum == settings.maxBeats) return;
        settings.maxBeats = maximum;
        if (settings.accents.length > maximum) {
            useDefaultAccents(maximum);
            updateSound();
        }
        click(3050, 0.15);
        changedAndSaved(Metronome.BEATS);
    }

    /** @param tier number of patterns to choose from: 4, 6 or 9 */
    public void setRhythmTier(int tier) {
        if (tier == settings.rhythmTier) return;
        settings.rhythmTier = tier;
        if (DigitalRhythm.byId(settings.rhythm).tier > tier) settings.rhythm = DigitalRhythm.PLAIN;
        click(3050, 0.15);
        updateSound();
        changedAndSaved(Metronome.BEATS);
    }

    /** Takes muting out of the levels a beat can have. */
    public void disableMuting() {
        settings.muteBeats = false;
        for (int i = 0; i < settings.accents.length; i++) {
            if (settings.accents[i] == BeatPattern.MUTED) settings.accents[i] = BeatPattern.NORMAL;
        }
        mutingChanged();
    }

    /** @param headOnly whether the subdivisions of a muted beat are still heard */
    public void enableMuting(boolean headOnly) {
        settings.muteBeats = true;
        settings.muteHeadOnly = headOnly;
        mutingChanged();
    }

    private void mutingChanged() {
        updateSound();
        click(3000, 0.15);
        changedAndSaved(Metronome.BEATS | Metronome.OPTIONS);
    }

    /* -------------------------------------------------------------- settings: other options */

    private void optionChanged(int what) {
        click(3000, 0.15);
        changedAndSaved(what | Metronome.OPTIONS);
    }

    /** Whether the only beat of a measure is accented by default. */
    public void toggleAccentSingleBeat() {
        settings.accentSingleBeat = !settings.accentSingleBeat;
        if (settings.accents.length == 1) {
            useDefaultAccents(1);
            updateSound();
        }
        optionChanged(Metronome.BEATS);
    }

    public void toggleResetAccentsOnRhythm() {
        settings.resetAccentsOnRhythm = !settings.resetAccentsOnRhythm;
        optionChanged(0);
    }

    public void toggleBeatLamps() {
        settings.beatLamps = !settings.beatLamps;
        optionChanged(Metronome.LOOK);
    }

    public void toggleOledTempoBar() {
        settings.oledTempoBar = !settings.oledTempoBar;
        optionChanged(Metronome.LOOK);
    }

    public void toggleSwingWhenStopped() {
        settings.swingWhenStopped = !settings.swingWhenStopped;
        optionChanged(Metronome.LOOK);
    }

    /** Direction of the first swing, shared with the mechanical models. */
    public void setFirstBeatRight(boolean right) {
        metronome.setFirstBeatRight(right);
        click(3050, 0.15);
    }
}
