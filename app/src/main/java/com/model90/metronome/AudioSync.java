package com.model90.metronome;

import com.model90.metronome.Settings.Group;
import com.model90.metronome.audio.AudioEngine;

/**
 * The audio sync, which brings picture and sound together if wireless headphones separate them: the offset between the
 * two, and the beats that its dialog shows. As long as the dialog is open, the metronome behind it keeps still; beats
 * can then sound for a test. Belongs to the {@link Metronome}, which tells the views about changes.
 */
public final class AudioSync {

    private final Metronome metronome;
    private final Settings settings;
    private final AudioEngine audio;
    private boolean active;
    private boolean testing;

    AudioSync(Metronome metronome, AudioEngine audio) {
        this.metronome = metronome;
        settings = metronome.settings;
        this.audio = audio;
    }

    /** The dialog opens. */
    public void begin() {
        active = true;
        if (metronome.isPlaying() && !settings.digitalMode) metronome.pendulum.tiltTo(0);
        metronome.changed(Metronome.PLAYBACK);
    }

    /** The dialog closes, and a test ends. A metronome that was running before goes on. */
    public void end() {
        if (testing) metronome.stopAtOnce();
        active = false;
        metronome.changed(Metronome.PLAYBACK);
    }

    /** Whether the dialog is open, so that the picture of the metronome keeps still although it may be running. */
    public boolean isActive() {
        return active;
    }

    /* ------------------------------------------------------------------------------- test */

    /** Whether beats sound that only the dialog shows. */
    public boolean isTesting() {
        return testing;
    }

    /** Starts a test, or stops whatever is running. */
    public void toggleTest() {
        if (metronome.isSounding()) {
            metronome.stopAtOnce();
            return;
        }
        metronome.startBeats();
        testing = true;
        metronome.changed(Metronome.PLAYBACK);
    }

    void stopTest() {
        audio.stop();
        testing = false;
        metronome.changed(Metronome.PLAYBACK);
    }

    /* --------------------------------------------------------------- what the dialog shows */

    /** Position of the swing at the given instant, from -1 at its left end to 1 at the right one. */
    public float swingAt(long nanos) {
        if (!metronome.isSounding()) return 0;
        double phase = audio.phaseAt(audio.displayTime(nanos));
        if (settings.digitalMode) return metronome.digital.swingAt(phase);
        return (float) (metronome.pendulum.angleAt(phase) / settings.swingDegrees);
    }

    /** Number of the latest beat, counted from 0; negative before the first one. */
    public int beatAt(long nanos) {
        if (!metronome.isSounding()) return -1;
        double time = audio.displayTime(nanos);
        audio.beatShownAt(time); // Beats that have been seen must not change any more.
        return (int) Math.floor(audio.phaseAt(time));
    }

    public double secondsSinceBeat(int beat, long nanos) {
        return audio.displayTime(nanos) - audio.timeOfBeat(beat);
    }

    /* ----------------------------------------------------------------------------- offset */

    /** Chooses the coarse part of the offset and sets the fine one to zero. */
    public void setCoarse(int milliseconds) {
        if (milliseconds == settings.coarseSyncMs) return;
        metronome.click(3050, 0.14);
        setOffset(milliseconds, 0);
    }

    public void setFine(int milliseconds) {
        setOffset(settings.coarseSyncMs, milliseconds);
    }

    /** Moves the offset by one fine step. At the end of the fine range the coarse part changes along with it. */
    public void step(int direction) {
        int coarse = settings.coarseSyncMs;
        int fine = settings.fineSyncMs + direction * Settings.FINE_SYNC_STEP;
        if (Math.abs(fine) > Settings.MAX_FINE_SYNC) {
            int index = Settings.COARSE_SYNC.indexOf(coarse) + direction;
            if (index < 0 || index == Settings.COARSE_SYNC.size()) return;
            fine += coarse - Settings.COARSE_SYNC.get(index);
            coarse = Settings.COARSE_SYNC.get(index);
        }
        metronome.click(3100, 0.12);
        setOffset(coarse, fine);
    }

    public void reset() {
        metronome.click(2850, 0.15);
        setOffset(0, 0);
    }

    private void setOffset(int coarse, int fine) {
        settings.coarseSyncMs = coarse;
        settings.fineSyncMs = fine;
        applyOffset();
        metronome.changedAndSaved(Metronome.SYNC, Group.PLAYBACK);
    }

    /** Hands the offset to the sound, which knows when each beat can be heard. */
    void applyOffset() {
        audio.setDisplayOffset(settings.syncMs() / 1000.0);
    }
}
