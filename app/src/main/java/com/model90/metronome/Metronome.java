package com.model90.metronome;

import com.model90.metronome.Settings.Background;
import com.model90.metronome.Settings.Group;
import com.model90.metronome.Settings.Shadows;
import com.model90.metronome.audio.AudioEngine;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.audio.BeatPattern.TickSound;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The metronome itself: carries out what the user does, keeps sound, pendulum and settings in step and tells the views
 * what has changed. Playback, tap tempo, volume and the options that all models share are found here together with
 * everything about the mechanical models; {@link #digital} is the part for the digital ones, and {@link #sync} the one
 * for the audio sync. Used from the main thread only.
 */
public final class Metronome {

    /** What has changed; several flags can be combined. */
    public static final int TEMPO = 1;
    public static final int BELL = 1 << 1;
    public static final int PLAYBACK = 1 << 2;
    public static final int SNAP = 1 << 3;
    public static final int VOLUME = 1 << 4;
    /** Model, colors, background, markings or shadows. */
    public static final int LOOK = 1 << 5;
    public static final int SIZE = 1 << 6;
    /** Any other option of the settings panels. */
    public static final int OPTIONS = 1 << 7;
    public static final int SYNC = 1 << 8;
    public static final int LANGUAGE = 1 << 9;
    /** The app has gone over from the mechanical models to the digital ones or back. */
    public static final int MODE = 1 << 10;
    /** Beats, accents or rhythm of the digital models. */
    public static final int BEATS = 1 << 11;
    /** A tap for the tempo has been counted. */
    public static final int TAP = 1 << 12;
    /** Everything but a tap, which leaves nothing behind. */
    private static final int ALL = TAP - 1;

    public interface Listener {
        void onMetronomeChanged(int what);

        /** Another beat lamp is due, or none (null). */
        default void onBeat(Beat beat) {
        }
    }

    /** Tilt from which a released rod starts the metronome. */
    private static final double START_TILT = 15;
    private static final double MAX_TILT = 55;
    private static final long TAP_PAUSE_MS = 2200;
    private static final int MAX_TAPS = 5;

    public final Settings settings;
    public final Pendulum pendulum = new Pendulum();
    public final DigitalMetronome digital;
    public final AudioSync sync;
    private final AudioEngine audio;
    /** Views come and go while they are told about a change of the model. */
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final ArrayList<Long> taps = new ArrayList<>();

    private Texts texts;
    private boolean playing;
    private boolean tilting;
    private Beat shownBeat;

    public Metronome(Settings settings, AudioEngine audio, Texts texts) {
        this.settings = settings;
        this.audio = audio;
        this.texts = texts;
        digital = new DigitalMetronome(this, audio);
        sync = new AudioSync(this, audio);
        applySettings();
    }

    /** Puts settings into effect that have been replaced as a whole. */
    public void reloadSettings() {
        applySettings();
        changed(ALL);
    }

    /** Makes everything as it was after installing the app, except for the language. */
    public void reset() {
        stopAtOnce();
        settings.reset();
        taps.clear();
        pendulum.setLatched(true, false);
        pendulum.settle();
        reloadSettings();
        click(2600, 0.20);
    }

    /** Hands all settings to the sound and the pendulum. */
    private void applySettings() {
        audio.setVolume(settings.audibleVolume());
        sync.applyOffset();
        pendulum.setSwing(settings.swingDegrees);
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public void removeListeners() {
        listeners.clear();
    }

    void changed(int what) {
        for (Listener listener : listeners) listener.onMetronomeChanged(what);
    }

    void changedAndSaved(int what, Group group) {
        settings.saveLater(group);
        changed(what);
    }

    public Texts texts() {
        return texts;
    }

    /** Switches all views to other texts. */
    public void setTexts(Texts texts) {
        this.texts = texts;
        changed(LANGUAGE);
    }

    /** Switches to the texts of a language that the user has chosen. */
    public void chooseLanguage(Texts texts) {
        settings.language = texts.language;
        settings.saveLater(Group.LANGUAGE);
        if (texts != this.texts) setTexts(texts);
    }

    /* --------------------------------------------------------------------- control sounds */

    boolean controlsAudible() {
        return settings.controlSounds && settings.audibleVolume() > 0;
    }

    /** The click of a detent; every control has its own pitch and strength. */
    public void click(double pitch, double strength) {
        if (controlsAudible()) audio.playRatchetClick(pitch, strength);
    }

    private void latchSound(boolean latching) {
        if (controlsAudible()) audio.playLatch(latching, settings.classic);
    }

    /* --------------------------------------------------------------------------- playback */

    /** Whether the metronome runs. During a test of the audio sync it does not. */
    public boolean isPlaying() {
        return playing;
    }

    /** Whether beats can be heard, be it from the metronome or from a test. */
    public boolean isSounding() {
        return playing || sync.isTesting();
    }

    /** Tempo of the model in use. */
    public int bpm() {
        return settings.digitalMode ? settings.digitalBpm : settings.bpm;
    }

    /** 90 for the mechanical models, 100 for the digital ones. */
    public int modelNumber() {
        return settings.digitalMode ? 100 : 90;
    }

    private BeatPattern pattern() {
        return BeatPattern.mechanical(settings.classic, settings.tickSound, settings.bellBeats);
    }

    public void togglePlay() {
        if (playing) stop(false);
        else start();
    }

    private void start() {
        if (!settings.digitalMode) {
            boolean wasLatched = pendulum.isLatched();
            pendulum.setLatched(false, false);
            if (wasLatched) latchSound(false);
        }
        startBeats();
        playing = true;
        changed(PLAYBACK);
    }

    /** Lets the beats of the model in use sound, be it for the metronome or for a test. */
    void startBeats() {
        if (settings.digitalMode) {
            digital.start();
        } else {
            pendulum.startSwinging(settings.firstBeatRight, settings.preSwing);
            audio.startMechanical(pattern(), settings.bpm, settings.preSwing);
        }
    }

    /** @param latch whether the pendulum goes into the clip even without the auto-latch option */
    private void stop(boolean latch) {
        audio.stop();
        playing = false;
        if (!settings.digitalMode) {
            pendulum.setLatched(latch || settings.autoLatch, true);
            pendulum.letGo();
        }
        changed(PLAYBACK);
    }

    /** Ends playback or a test without the pendulum swinging out, for a stop that comes from outside the app. */
    public void stopAtOnce() {
        if (sync.isTesting()) sync.stopTest();
        if (!playing) return;
        stop(false);
        pendulum.settle();
        changed(PLAYBACK);
    }

    /** The clip on top holds the rod, lets it go, or stops the running metronome. */
    public void tapClip() {
        if (playing) {
            click(2950, 0.16);
            stop(true);
            return;
        }
        if (pendulum.isLatched()) {
            pendulum.setLatched(false, false);
            latchSound(false);
        } else if (pendulum.isCentred() && pendulum.release() <= 0.02) {
            pendulum.setLatched(true, false);
            latchSound(true);
        } else {
            pendulum.setLatched(true, true);
        }
        changed(PLAYBACK);
    }

    /** Lets the pendulum move on to the given instant. */
    public Pendulum.Step advancePendulum(long nanos) {
        if (sync.isActive()) return Pendulum.Step.NONE;
        double phase = playing ? audio.phaseAt(audio.displayTime(nanos)) : 0;
        Pendulum.Step step = pendulum.advance(nanos, playing, phase, tilting);
        if (step.clicked) latchSound(true);
        return step;
    }

    /** Lights the beat lamps for the given instant. */
    public void advanceLamps(long nanos) {
        if (sync.isActive() && playing) return;
        Beat beat = playing && !tilting ? audio.beatShownAt(audio.displayTime(nanos)) : null;
        if (beat == shownBeat) return;
        shownBeat = beat;
        for (Listener listener : listeners) listener.onBeat(beat);
    }

    /** The beat whose lamp is lit, or null. */
    public Beat shownBeat() {
        return shownBeat;
    }

    /* --------------------------------------------------------------------- change of the model */

    /** Goes over to the digital models, or back to the mechanical ones, and takes tempo and beats along. */
    public void setDigitalMode(boolean digitalMode) {
        if (digitalMode == settings.digitalMode) return;
        stopAtOnce();
        pendulum.settle();
        if (digitalMode) {
            digital.takeOver(settings.bpm, settings.bellBeats);
        } else {
            takeOver(settings.digitalBpm, settings.accents.length);
            digital.useDefaultPattern();
        }
        settings.digitalMode = digitalMode;
        if (digitalMode) chime(100);
        else click(2400, 0.18);
        if (!digitalMode) settings.saveLater(Group.PLAYBACK);
        changedAndSaved(MODE, Group.DIGITAL);
    }

    private void takeOver(int digitalBpm, int beats) {
        int bpm = Math.max(Settings.MIN_BPM, Math.min(Settings.MAX_BPM, digitalBpm));
        settings.bpm = settings.snap ? MaelzelScale.nearestMark(bpm) : bpm;
        int nearest = 4;
        for (int step : settings.bellSteps()) {
            if (step > 0 && Math.abs(step - beats) < Math.abs(nearest - beats)) nearest = step;
        }
        settings.bellBeats = beats > 1 ? nearest : 0;
    }

    /** Keeps the way to the digital models open for good. */
    public void unlockDigital() {
        settings.digitalUnlocked = true;
        chime(100);
        changedAndSaved(OPTIONS, Group.DIGITAL);
    }

    /**
     * The sound of a model on the way to the digital ones.
     *
     * @param model its number, 91 to 100
     */
    public void chime(int model) {
        if (settings.audibleVolume() > 0) audio.playChime(model);
    }

    /* ---------------------------------------------------------------------- tilting the rod */

    /** The user takes hold of the rod; a running metronome stops. */
    public void beginTilt(double degrees) {
        if (playing) {
            audio.stop();
            playing = false;
        } else if (pendulum.isLatched()) {
            latchSound(false);
        }
        pendulum.setLatched(false, false);
        tilting = true;
        tilt(degrees);
        changed(PLAYBACK);
    }

    public void tilt(double degrees) {
        pendulum.tiltTo(Math.max(-MAX_TILT, Math.min(MAX_TILT, degrees)));
    }

    /** @param released false if the touch was interrupted rather than lifted */
    public void endTilt(boolean released) {
        tilting = false;
        double angle = pendulum.angle();
        if (released && Math.abs(angle) >= START_TILT) {
            // Released on the side of the first beat, the rod first crosses over with a pick-up tick.
            boolean pickUp = angle > 0 == settings.firstBeatRight;
            double phase = audio.startFromTilt(pattern(), settings.bpm, pickUp);
            pendulum.startFromTilt(settings.firstBeatRight, phase);
            playing = true;
        } else {
            pendulum.setLatched(settings.autoLatch, true);
            pendulum.letGo();
        }
        changed(PLAYBACK);
    }

    /* ------------------------------------------------------------------------------- tempo */

    public void setBpm(double target) {
        setBpm(target, true);
    }

    /** @param click whether the change can be heard */
    public void setBpm(double target, boolean click) {
        double clamped = Math.max(Settings.MIN_BPM, Math.min(Settings.MAX_BPM, target));
        int bpm = settings.snap ? MaelzelScale.nearestMark(clamped) : (int) Math.round(clamped);
        if (bpm == settings.bpm) return;
        settings.bpm = bpm;
        audio.setTempo(bpm);
        if (click) click(3250, 0.16);
        changedAndSaved(TEMPO, Group.PLAYBACK);
    }

    /** One mark up or down, or one beat per minute when the scale snap is off. */
    public void stepBpm(int direction) {
        setBpm(settings.snap ? MaelzelScale.step(settings.bpm, direction) : settings.bpm + direction);
    }

    /** Sets the tempo from the average of up to four intervals between taps. */
    public void tapTempo() {
        if (settings.digitalMode) digital.click(2050, settings.lcd ? 0.15 : 0.22);
        else click(1950, 0.28);
        changed(TAP);
        long now = System.nanoTime() / 1000;
        if (!taps.isEmpty() && now - taps.get(taps.size() - 1) > TAP_PAUSE_MS * 1000) taps.clear();
        taps.add(now);
        if (taps.size() > MAX_TAPS) taps.remove(0);
        if (taps.size() < 2) return;
        double interval = (now - taps.get(0)) / (double) (taps.size() - 1);
        if (settings.digitalMode) digital.setBpm(60e6 / interval);
        else setBpm(60e6 / interval, false);
    }

    public void toggleSnap() {
        settings.snap = !settings.snap;
        if (settings.snap) setBpm(settings.bpm);
        else click(2900, 0.18);
        changedAndSaved(SNAP | TEMPO, Group.PLAYBACK);
    }

    /* -------------------------------------------------------------------------------- bell */

    /** The setting of the bell in words. */
    public String bellDescription() {
        int beats = settings.bellBeats;
        return beats == 0 ? texts.get("Bell off") : texts.get("Bell every {beats} beats", "beats", beats);
    }

    public void setBellBeats(int beats) {
        if (beats == settings.bellBeats) return;
        settings.bellBeats = beats;
        if (isSounding()) audio.setPattern(pattern());
        click(2600, 0.25);
        changedAndSaved(BELL, Group.PLAYBACK);
    }

    public void advanceBell() {
        int[] steps = settings.bellSteps();
        setBellBeats(steps[(settings.bellStep() + 1) % steps.length]);
    }

    /** Switches between the traditional bell steps and all steps up to 12. */
    public void setExtendedBell(boolean extended) {
        if (extended == settings.extendedBell) return;
        int before = settings.bellBeats;
        settings.extendedBell = extended;
        for (int step : settings.bellSteps()) {
            if (step <= before) settings.bellBeats = step;
        }
        if (isSounding() && settings.bellBeats != before) audio.setPattern(pattern());
        changedAndSaved(BELL, Group.PLAYBACK);
    }

    /* ------------------------------------------------------------------------------ volume */

    public void setVolume(int percent) {
        settings.volume = percent;
        if (percent > 0) settings.muted = false;
        audio.setVolume(settings.audibleVolume());
        changedAndSaved(VOLUME, Group.PLAYBACK);
    }

    public void toggleMute() {
        settings.muted = !settings.muted;
        audio.setVolume(settings.audibleVolume());
        changedAndSaved(VOLUME, Group.PLAYBACK);
    }

    /* -------------------------------------------------------------------------- appearance */

    public void setClassic(boolean classic) {
        if (classic == settings.classic) return;
        settings.classic = classic;
        if (isSounding()) audio.setPattern(pattern());
        changedAndSaved(LOOK, Group.APPEARANCE);
        click(classic ? 1850 : 3150, 0.20);
    }

    /** Makes no sound itself, because the mechanical and the digital models click differently. */
    public void setBackground(Background background) {
        settings.chosenBackground = background;
        changedAndSaved(LOOK, Group.APPEARANCE);
    }

    /** Follows the system theme unless the user has chosen a background. */
    public void setSystemDark(boolean dark) {
        if (settings.setSystemDark(dark)) changed(LOOK);
    }

    public void setBody(String body) {
        settings.body = body;
        colorChanged();
    }

    public void setWood(String wood) {
        settings.wood = wood;
        colorChanged();
    }

    public void setPendulumColor(String color) {
        settings.pendulum = color;
        colorChanged();
    }

    public void setParts(String parts) {
        settings.parts = parts;
        colorChanged();
    }

    private void colorChanged() {
        changedAndSaved(LOOK, Group.APPEARANCE);
        click(3050, 0.16);
    }

    public void toggleTempoMarkings() {
        settings.tempoMarkings = !settings.tempoMarkings;
        changedAndSaved(LOOK, Group.APPEARANCE);
        click(2950, 0.18);
    }

    public void toggleRodScale(boolean classic) {
        if (classic) settings.rodScaleClassic = !settings.rodScaleClassic;
        else settings.rodScaleModern = !settings.rodScaleModern;
        changedAndSaved(LOOK, Group.APPEARANCE);
        click(2950, 0.18);
    }

    public void setShadows(Shadows shadows) {
        if (shadows == settings.shadows) return;
        settings.shadows = shadows;
        changedAndSaved(LOOK, Group.PLAYBACK);
        click(3100, 0.18);
    }

    public void setSwing(int degrees) {
        settings.swingDegrees = degrees;
        pendulum.setSwing(degrees);
        changedAndSaved(OPTIONS, Group.APPEARANCE);
    }

    public void setSize(int percent) {
        settings.sizePercent = percent;
        changedAndSaved(SIZE, Group.APPEARANCE);
    }

    /* ---------------------------------------------------------------------- other options */

    public void setTickSound(TickSound sound) {
        if (sound == settings.tickSound) return;
        settings.tickSound = sound;
        if (isSounding()) audio.setTickSound(pattern());
        changedAndSaved(OPTIONS, Group.PLAYBACK);
        click(3100, 0.18);
    }

    /** Makes no sound itself, because the mechanical and the digital models click differently. */
    public void setFirstBeatRight(boolean right) {
        settings.firstBeatRight = right;
        changedAndSaved(OPTIONS, Group.APPEARANCE);
    }

    public void toggleTiltToStart() {
        settings.tiltToStart = !settings.tiltToStart;
        optionSwitched();
    }

    public void togglePreSwing() {
        settings.preSwing = !settings.preSwing;
        optionSwitched();
    }

    public void toggleAutoLatch() {
        settings.autoLatch = !settings.autoLatch;
        optionSwitched();
    }

    private void optionSwitched() {
        changedAndSaved(OPTIONS, Group.PLAYBACK);
        click(3100, 0.18);
    }

    public void toggleControlSounds() {
        settings.controlSounds = !settings.controlSounds;
        changedAndSaved(OPTIONS, Group.PLAYBACK);
        click(3400, 0.22); // Can only be heard after switching the sounds on.
    }

    public void toggleBackgroundPlay() {
        settings.backgroundPlay = !settings.backgroundPlay;
        changedAndSaved(OPTIONS | PLAYBACK, Group.PLAYBACK);
        click(3100, 0.20);
    }
}
