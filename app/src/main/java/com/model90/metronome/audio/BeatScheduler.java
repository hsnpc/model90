package com.model90.metronome.audio;

import com.model90.metronome.audio.Mixer.Voice;

import java.util.ArrayList;

/**
 * Turns tempo and beat pattern into sample-accurate playback.
 *
 * <p>Everything hangs on one continuous beat phase: beat <i>n</i> sounds when the phase reaches <i>n</i>,
 * and the pendulum crosses the centre at the same phase. A tempo change pivots the phase line instead of
 * restarting it, so neither the pendulum nor the beat jumps.
 *
 * <p>Times are in seconds on the audio clock, i.e. rendered frames divided by the sample rate. Not
 * thread-safe: {@link AudioEngine} guards every call with its lock.
 */
final class BeatScheduler {

    private static final double LOOKAHEAD = 0.150;
    private static final double MAX_LATENESS = 0.008;
    /** A beat lamp may light this much before its beat, less than one display frame. */
    private static final double LAMP_EARLY = 0.008;
    /** Longest supported delay of the display behind the audio clock (sync offset plus output latency). */
    private static final double MAX_DISPLAY_DELAY = 1.7;
    private static final double PHASE_EPSILON = 1e-9;

    private static final class Event {
        final double time;
        final int beat;
        boolean evenTick;
        Voice sound;
        Voice bell;

        Event(double time, int beat) {
            this.time = time;
            this.beat = beat;
        }

        void cancel() {
            if (sound != null) sound.cancel();
            if (bell != null) bell.cancel();
        }
    }

    /** A stretch of the past with its own tempo, still needed while a delayed display catches up. */
    private static final class Segment {
        final double startTime;
        final double endTime;
        final double startPhase;
        final double bpm;

        Segment(double startTime, double endTime, double startPhase, double bpm) {
            this.startTime = startTime;
            this.endTime = endTime;
            this.startPhase = startPhase;
            this.bpm = bpm;
        }
    }

    private final Mixer mixer;
    private final SoundBank bank;
    private final double sampleRate;

    private BeatPattern pattern = BeatPattern.mechanical(false, BeatPattern.TickSound.TICK_TOCK, 4);
    private boolean playing;
    private double bpm = 108;
    private double anchorTime;
    private double anchorPhase;
    private int nextBeat;
    private double lastPhase;
    private final ArrayList<Segment> history = new ArrayList<>();
    private final ArrayList<Event> events = new ArrayList<>();
    private final ArrayList<Beat> beats = new ArrayList<>();

    BeatScheduler(Mixer mixer, SoundBank bank, int sampleRate) {
        this.mixer = mixer;
        this.bank = bank;
        this.sampleRate = sampleRate;
    }

    boolean isPlaying() {
        return playing;
    }

    /* ------------------------------------------------------------------- phase <-> time */

    double phaseAt(double time) {
        if (time < anchorTime && !history.isEmpty()) {
            int i = history.size() - 1;
            while (i > 0 && time < history.get(i).startTime) i--;
            Segment segment = history.get(i);
            return segment.startPhase + (time - segment.startTime) * (segment.bpm / 60);
        }
        return anchorPhase + (time - anchorTime) * (bpm / 60);
    }

    double timeOf(double phase) {
        if (phase < anchorPhase && !history.isEmpty()) {
            int i = history.size() - 1;
            while (i > 0 && phase < history.get(i).startPhase) i--;
            Segment segment = history.get(i);
            return segment.startTime + (phase - segment.startPhase) * (60 / segment.bpm);
        }
        return anchorTime + (phase - anchorPhase) * (60 / bpm);
    }

    /* ----------------------------------------------------------------------- transport */

    /**
     * Starts with the given phase at the given time; {@link #run} then schedules the beats.
     *
     * @param firstBeat index of the first beat that sounds; -1 adds a pick-up tick before beat 0
     */
    void start(double time, double phase, int firstBeat) {
        anchorTime = time;
        anchorPhase = phase;
        nextBeat = firstBeat;
        lastPhase = -0.0001;
        history.clear();
        events.clear();
        beats.clear();
        playing = true;
    }

    /** Cancels everything that has not started to sound; what is ringing rings out. */
    void stop(double now) {
        playing = false;
        for (Event event : events) {
            if (event.time > now + 0.004) event.cancel();
        }
        events.clear();
        beats.clear();
    }

    void setTempo(double bpm, double now, double displayNow) {
        change(pattern, bpm, now, displayNow);
    }

    void setPattern(BeatPattern pattern, double now, double displayNow) {
        change(pattern, bpm, now, displayNow);
    }

    /**
     * Applies a change to all beats that are still ahead. Beats already due keep sounding, and so do beats
     * the display has already shown when it runs ahead of the sound (negative sync offset). The next
     * {@link #run} schedules the new ones.
     */
    private void change(BeatPattern newPattern, double newBpm, double now, double displayNow) {
        pattern = newPattern;
        if (!playing) {
            bpm = newBpm;
            return;
        }
        double cutoff = Math.max(now + 0.012, displayNow + LAMP_EARLY);
        double cutoffPhase = phaseAt(cutoff);
        if (newBpm != bpm) {
            double pivot = Math.max(cutoff, anchorTime);
            double pivotPhase = phaseAt(pivot);
            if (pivot > anchorTime) {
                history.add(new Segment(anchorTime, pivot, anchorPhase, bpm));
                while (history.get(0).endTime < now - MAX_DISPLAY_DELAY - 0.4) history.remove(0);
            }
            anchorTime = pivot;
            anchorPhase = pivotPhase;
            bpm = newBpm;
        }
        for (int i = events.size() - 1; i >= 0; i--) {
            Event event = events.get(i);
            if (event.time > cutoff) {
                event.cancel();
                nextBeat = Math.min(nextBeat, event.beat);
                events.remove(i);
            }
        }
        for (int i = beats.size() - 1; i >= 0; i--) {
            if (beats.get(i).time > cutoff) beats.remove(i);
        }
        lastPhase = Math.min(lastPhase, cutoffPhase);
    }

    /** Swaps tick and tock of the beats ahead without touching their timing. */
    void setTickSound(BeatPattern newPattern, double now) {
        pattern = newPattern;
        if (!playing || pattern.digital) return;
        for (Event event : events) {
            boolean even = pattern.isEvenTick(event.beat);
            if (event.time <= now + 0.006 || event.evenTick == even) continue;
            event.sound.cancel();
            event.evenTick = even;
            event.sound = mixer.play(bank.nextTick(pattern.wood, even), frameOf(event.time), false);
        }
    }

    /* ---------------------------------------------------------------------- scheduling */

    /** Queues the sounds of the next {@link #LOOKAHEAD} seconds. Called once per rendered block. */
    void run(double now) {
        if (!playing) return;
        double earliestPhase = phaseAt(now - MAX_LATENESS);
        double horizon = now + LOOKAHEAD;
        if (pattern.digital) {
            scheduleDigital(now, earliestPhase, phaseAt(horizon));
        } else {
            scheduleMechanical(now, earliestPhase, horizon);
        }
        while (!events.isEmpty() && events.get(0).time < now - 0.1) events.remove(0);
        // Keep the beat before the oldest instant the display may still be at.
        while (beats.size() > 1 && beats.get(1).time <= now - MAX_DISPLAY_DELAY) beats.remove(0);
    }

    private void scheduleMechanical(double now, double earliestPhase, double horizon) {
        nextBeat = Math.max(nextBeat, (int) Math.ceil(earliestPhase - PHASE_EPSILON));
        while (true) {
            double time = timeOf(nextBeat);
            if (time > horizon) return;
            time = Math.max(now, time);
            int beat = nextBeat++;
            boolean bell = beat >= 0 && pattern.bellBeats > 0 && beat % pattern.bellBeats == 0;

            Event event = new Event(time, beat);
            event.evenTick = pattern.isEvenTick(beat);
            event.sound = mixer.play(bank.nextTick(pattern.wood, event.evenTick), frameOf(time), false);
            if (bell) event.bell = mixer.play(bank.bell(pattern.wood), frameOf(time), false);
            events.add(event);

            if (beat >= 0) {
                beats.add(new Beat(time, beat % (pattern.bellBeats > 0 ? pattern.bellBeats : 2), bell,
                    BeatPattern.NORMAL));
            }
        }
    }

    private void scheduleDigital(double now, double earliestPhase, double horizonPhase) {
        int beatsInBar = pattern.accents.length;
        int first = (int) Math.max(0, Math.floor(Math.max(lastPhase, earliestPhase)));
        int last = (int) Math.floor(horizonPhase + PHASE_EPSILON);
        for (int beat = first; beat <= last; beat++) {
            int inBar = beat % beatsInBar;
            int level = pattern.accents[inBar];
            for (int s = 0; s < pattern.subdivisions.length; s++) {
                double phase = beat + pattern.subdivisions[s];
                if (phase < earliestPhase - PHASE_EPSILON || phase <= lastPhase + PHASE_EPSILON) continue;
                if (phase > horizonPhase + PHASE_EPSILON) break;

                double time = Math.max(now, timeOf(phase));
                boolean subdivision = s > 0;
                Event event = new Event(time, beat);
                if (level != BeatPattern.MUTED || (pattern.muteHeadOnly && subdivision)) {
                    boolean accent = level == BeatPattern.ACCENT;
                    event.sound = mixer.play(bank.digitalTone(pattern.lcd, accent, subdivision), frameOf(time), false);
                }
                events.add(event);
                if (!subdivision) beats.add(new Beat(time, inBar, false, level));
            }
        }
        lastPhase = Math.max(lastPhase, horizonPhase);
    }

    private long frameOf(double time) {
        return Math.round(time * sampleRate);
    }

    /** The beat whose lamp is lit at the given instant, or null before the first one. */
    Beat beatShownAt(double time) {
        for (int i = beats.size() - 1; i >= 0; i--) {
            if (beats.get(i).time <= time + LAMP_EARLY) return beats.get(i);
        }
        return null;
    }
}
