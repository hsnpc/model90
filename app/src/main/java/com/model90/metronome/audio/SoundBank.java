package com.model90.metronome.audio;

import com.model90.metronome.audio.Signal.Filter;

/**
 * Renders each beat sound once and keeps it ready for {@link Mixer}. A sound that is needed before
 * {@link #prepare} got to it is rendered on the spot, without waiting for the other thread: a {@link Clip}
 * never changes, so it does no harm if both render the same one.
 */
final class SoundBank {

    /** Samples of one sound. Mono sounds share a single array for both channels. */
    static final class Clip {
        final float[] left;
        final float[] right;

        Clip(float[] left, float[] right) {
            this.left = left;
            this.right = right;
        }

        static Clip mono(float[] samples) {
            return new Clip(samples, samples);
        }
    }

    private static final double NOISE_SECONDS = 0.50;
    private static final double AIR_TAIL_SECONDS = 0.022;

    /** Early reflections of a small room: delay in seconds and gain, left ear then right ear. */
    private static final double[][] AIR_LEFT = {{0.0047, 0.42}, {0.0097, -0.28}, {0.0151, 0.19}};
    private static final double[][] AIR_RIGHT = {{0.0063, 0.39}, {0.0119, -0.26}, {0.0173, 0.17}};

    private final int sampleRate;
    private Synth synth;

    // [wood][odd][variation], [wood], [lcd][tone]
    private final Clip[][][] ticks = new Clip[2][2][Synth.TICK_VARIATIONS];
    private final int[][] nextVariation = new int[2][2];
    private final Clip[] bells = new Clip[2];
    private final Clip[][] digital = new Clip[2][3];

    SoundBank(int sampleRate) {
        this.sampleRate = sampleRate;
    }

    private synchronized Synth synth() {
        if (synth == null) synth = new Synth(sampleRate, whiteNoise(sampleRate));
        return synth;
    }

    private static float[] whiteNoise(int sampleRate) {
        long state = System.nanoTime();
        float[] noise = new float[(int) (sampleRate * NOISE_SECONDS)];
        for (int i = 0; i < noise.length; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            noise[i] = (int) (state >> 32) / 2147483648f;
        }
        return noise;
    }

    /** Renders all beat sounds, those of the active model first. Meant for a background thread. */
    void prepare(boolean woodFirst, boolean digitalFirst, boolean lcdFirst) {
        if (digitalFirst) prepareDigital(lcdFirst);
        prepareMechanical(woodFirst);
        if (!digitalFirst) prepareDigital(lcdFirst);
        prepareMechanical(!woodFirst);
        prepareDigital(!lcdFirst);
    }

    /** The first two ticks and the bell come first; with them the metronome can start. */
    private void prepareMechanical(boolean wood) {
        tick(wood, true, 0);
        tick(wood, false, 0);
        bell(wood);
        for (int variation = 0; variation < Synth.TICK_VARIATIONS; variation++) {
            tick(wood, true, variation);
            tick(wood, false, variation);
        }
    }

    private void prepareDigital(boolean lcd) {
        digitalTone(lcd, true, false);
        digitalTone(lcd, false, false);
        digitalTone(lcd, false, true);
    }

    /** The next rendering in turn of a tick (even) or tock (odd), including its room reflections. */
    Clip nextTick(boolean wood, boolean even) {
        int[] turn = nextVariation[wood ? 1 : 0];
        int slot = even ? 0 : 1;
        int variation = turn[slot];
        turn[slot] = (variation + 1) % Synth.TICK_VARIATIONS;
        return tick(wood, even, variation);
    }

    private Clip tick(boolean wood, boolean even, int variation) {
        Clip[] pool = ticks[wood ? 1 : 0][even ? 0 : 1];
        Clip clip = pool[variation];
        if (clip == null) {
            clip = withRoomAir(synth().tick(wood, even, variation), (wood ? 0.35 : 0.30) * 0.48);
            pool[variation] = clip;
        }
        return clip;
    }

    Clip bell(boolean wood) {
        int slot = wood ? 1 : 0;
        Clip clip = bells[slot];
        if (clip == null) {
            clip = Clip.mono(synth().bell(wood));
            bells[slot] = clip;
        }
        return clip;
    }

    Clip digitalTone(boolean lcd, boolean accent, boolean subdivision) {
        Clip[] tones = digital[lcd ? 1 : 0];
        int slot = subdivision ? 2 : accent ? 0 : 1;
        Clip clip = tones[slot];
        if (clip == null) {
            clip = Clip.mono(synth().digitalTone(lcd, accent, subdivision));
            tones[slot] = clip;
        }
        return clip;
    }

    Clip ratchetClick(double pitch, double strength) {
        return Clip.mono(synth().ratchetClick(pitch, strength));
    }

    Clip latch(boolean latching, boolean wood) {
        return Clip.mono(synth().latch(latching, wood));
    }

    Clip digitalClick(boolean lcd, double pitch, double level, boolean dragging) {
        return Clip.mono(synth().digitalClick(lcd, pitch, level, dragging));
    }

    Clip chime(int modelNumber) {
        return Clip.mono(synth().chime(modelNumber));
    }

    /** Adds band-limited early reflections, different for each ear, to a dry mono sound. */
    private Clip withRoomAir(float[] dry, double send) {
        int length = dry.length + (int) Math.ceil(AIR_TAIL_SECONDS * sampleRate);
        Filter highpass = Filter.highpass(280, 1, sampleRate);
        Filter lowpass = Filter.lowpass(2900, 1, sampleRate);
        double[] air = new double[length];
        for (int i = 0; i < dry.length; i++) air[i] = dry[i] * send;
        highpass.process(air);
        lowpass.process(air);
        return new Clip(reflect(dry, air, AIR_LEFT), reflect(dry, air, AIR_RIGHT));
    }

    private float[] reflect(float[] dry, double[] air, double[][] taps) {
        double[] sum = new double[air.length];
        for (int i = 0; i < dry.length; i++) sum[i] = dry[i];
        for (double[] tap : taps) {
            double delay = tap[0] * sampleRate;
            int whole = (int) Math.floor(delay);
            double later = tap[1] * (delay - whole);
            double sooner = tap[1] - later;
            double previous = 0;
            for (int i = whole; i < sum.length; i++) {
                double current = air[i - whole];
                sum[i] += sooner * current + later * previous;
                previous = current;
            }
        }
        float[] out = new float[sum.length];
        for (int i = 0; i < out.length; i++) out[i] = (float) sum[i];
        return out;
    }
}
