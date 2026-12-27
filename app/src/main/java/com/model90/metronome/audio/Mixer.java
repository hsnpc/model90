package com.model90.metronome.audio;

import com.model90.metronome.audio.SoundBank.Clip;

import java.util.ArrayList;

/**
 * Sums the scheduled sounds sample-accurately and applies volume and the soft clipper. Not thread-safe:
 * {@link AudioEngine} guards every call with its lock.
 */
final class Mixer {

    /** One scheduled playback of a clip. */
    static final class Voice {
        final Clip clip;
        final long startFrame;
        final boolean control;
        private boolean cancelled;

        Voice(Clip clip, long startFrame, boolean control) {
            this.clip = clip;
            this.startFrame = startFrame;
            this.control = control;
        }

        /** Silences the sound, or keeps it from starting. */
        void cancel() {
            cancelled = true;
        }
    }

    private static final double VOLUME_SMOOTHING_SECONDS = 0.012;
    private static final double[] BOOST_GAINS = {1, 1.6, 2.8, 8};
    private static final double CLIP_KNEE = Math.pow(10, -3 / 20.0);
    private static final double CLIP_HEADROOM = 1 - CLIP_KNEE;
    private static final double CLIP_INPUT_LIMIT = 16;

    private final ArrayList<Voice> voices = new ArrayList<>();
    private final double smoothing;
    private double beatGain;
    private double beatGainTarget;
    private double controlGain;
    private double controlGainTarget;
    private long frame;
    private double[] beatLeft = new double[0];
    private double[] beatRight = new double[0];
    private double[] control = new double[0];

    Mixer(int sampleRate) {
        smoothing = 1 - Math.exp(-1 / (VOLUME_SMOOTHING_SECONDS * sampleRate));
    }

    /** Volume 0..130 % to linear gain: 0.4 dB per percent up to 100 %, calibrated boost steps above. */
    static double beatGainForVolume(int percent) {
        if (percent <= 0) return 0;
        if (percent <= 100) return Math.pow(10, (percent - 100) / 50.0);
        double step = (percent - 100) / 10.0;
        int index = Math.min((int) step, BOOST_GAINS.length - 2);
        double lower = BOOST_GAINS[index];
        double upper = BOOST_GAINS[index + 1];
        return lower * Math.pow(upper / lower, step - index);
    }

    /** Control clicks fall off more slowly than the beat, so they stay audible at low volume. */
    static double controlGainForVolume(int percent) {
        if (percent <= 0) return 0;
        return percent <= 100 ? Math.pow(10, (percent - 100) / 65.0) : beatGainForVolume(percent);
    }

    void setVolume(int percent, boolean immediately) {
        beatGainTarget = beatGainForVolume(percent);
        controlGainTarget = controlGainForVolume(percent);
        if (immediately) {
            beatGain = beatGainTarget;
            controlGain = controlGainTarget;
        }
    }

    /** The first frame that has not been rendered yet. */
    long frame() {
        return frame;
    }

    boolean isIdle() {
        return voices.isEmpty();
    }

    /** @param control true for interface clicks, false for metronome beats; the two follow different volume curves */
    Voice play(Clip clip, long startFrame, boolean control) {
        Voice voice = new Voice(clip, Math.max(startFrame, frame), control);
        voices.add(voice);
        return voice;
    }

    /** Drops everything that is playing or scheduled. */
    void clear() {
        voices.clear();
    }

    /** Renders the next frames as interleaved stereo. */
    void render(float[] out, int frames) {
        if (control.length < frames) {
            beatLeft = new double[frames];
            beatRight = new double[frames];
            control = new double[frames];
        }
        for (int i = 0; i < frames; i++) {
            beatLeft[i] = 0;
            beatRight[i] = 0;
            control[i] = 0;
        }
        int kept = 0;
        for (int v = 0; v < voices.size(); v++) {
            Voice voice = voices.get(v);
            if (voice.cancelled) continue;
            add(voice, frames);
            if (voice.startFrame + voice.clip.left.length > frame + frames) voices.set(kept++, voice);
        }
        while (voices.size() > kept) voices.remove(voices.size() - 1);

        for (int i = 0; i < frames; i++) {
            double click = control[i] * controlGain;
            out[2 * i] = softClip(beatLeft[i] * beatGain + click);
            out[2 * i + 1] = softClip(beatRight[i] * beatGain + click);
            beatGain += (beatGainTarget - beatGain) * smoothing;
            controlGain += (controlGainTarget - controlGain) * smoothing;
        }
        frame += frames;
    }

    private void add(Voice voice, int frames) {
        int offset = (int) Math.max(0, Math.min(frames, voice.startFrame - frame));
        int read = (int) Math.max(0, frame - voice.startFrame);
        float[] left = voice.clip.left;
        float[] right = voice.clip.right;
        int count = Math.min(frames - offset, left.length - read);
        if (voice.control) {
            for (int i = 0; i < count; i++) control[offset + i] += left[read + i];
        } else {
            for (int i = 0; i < count; i++) {
                beatLeft[offset + i] += left[read + i];
                beatRight[offset + i] += right[read + i];
            }
        }
    }

    /** Transparent up to -3 dBFS, then bends smoothly towards full scale. */
    private static float softClip(double x) {
        double level = Math.abs(x);
        if (level <= CLIP_KNEE) return (float) x;
        double excess = Math.min(level, CLIP_INPUT_LIMIT) - CLIP_KNEE;
        double bent = CLIP_KNEE + CLIP_HEADROOM * excess / (CLIP_HEADROOM + excess);
        return (float) (x < 0 ? -bent : bent);
    }
}
