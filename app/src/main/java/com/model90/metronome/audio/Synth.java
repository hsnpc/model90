package com.model90.metronome.audio;

import com.model90.metronome.audio.Signal.Envelope;
import com.model90.metronome.audio.Signal.Filter;
import com.model90.metronome.audio.Signal.Oscillator;
import com.model90.metronome.audio.Signal.Wave;

import java.util.Arrays;

/**
 * Builds every sound of the app from noise, oscillators, filters and envelopes. No sample files.
 *
 * <p>All methods return raw samples at {@link #sampleRate}; volume, room air and soft clipping are
 * applied later by {@link SoundBank} and {@link Mixer}.
 */
final class Synth {

    /** Slightly different renderings of each tick, played in turn so that no two beats sound identical. */
    static final int TICK_VARIATIONS = 8;

    private static final double SILENCE = 0.0001;
    private static final double DEFAULT_Q_DB = 1;
    private static final double TICK_SECONDS = 0.075;
    private static final double BELL_SECONDS = 0.90;
    private static final double OLED_TONE_SECONDS = 0.068;
    private static final double LCD_TONE_SECONDS = 0.060;

    /**
     * The sounds were tuned with Web Audio. It renders blocks of 128 frames, and an oscillator that starts inside a
     * block reads its pitch from the start of that block: it hums at the default 440 Hz first and lags behind until the
     * block ends. Beats begin together with a block, but control sounds a little later. For sounds this short the first
     * millisecond is most of the timbre, so {@link #addTone} reproduces it from the delay of each sound.
     */
    private static final int BLOCK_FRAMES = 128;
    private static final double DEFAULT_PITCH = 440;
    private static final double LATCH_DELAY = 0.006;
    private static final double BUTTON_DELAY = 0.004;
    private static final double CHIME_DELAY = 0.005;

    private final double sampleRate;
    private final float[] noise;

    /** @param noise half a second of white noise in -1..1, the raw material of all struck sounds */
    Synth(double sampleRate, float[] noise) {
        this.sampleRate = sampleRate;
        this.noise = noise;
    }

    /* ---------------------------------------------------------------- mechanical escapement */

    /** Tick (even) or tock (odd) of the chrome Modern or the wooden Classic movement. */
    float[] tick(boolean wood, boolean even, int variation) {
        double tone = wood ? 0.10 : 0.15;
        double decayScale = (wood ? 1.10 : 1.00) * 1.15;
        double pitch = 1.0 - tone * 0.24;
        double body = 1.0 + tone * 0.55;
        double snapTilt = 1.0 - tone * 0.15;
        double midPunch = 1.25;
        double hold = 0.0028;
        double gain = (wood ? 1.15 * 1.04 : 1.38) * 1.12;

        double noiseRoom = Math.max(0, noise.length / sampleRate - 0.07);
        double spread = variation / (double) (TICK_VARIATIONS - 1) * 2 - 1;
        double jitter = 1 + spread * 0.011;
        double snapNoise = (variation + 0.35) / TICK_VARIATIONS * noiseRoom;
        double cavityNoise = (TICK_VARIATIONS - 1 - variation + 0.65) / TICK_VARIATIONS * noiseRoom;

        float[] out = silence(TICK_SECONDS);

        // 1) Escapement pallet snap with a 2.8 ms shoulder.
        double snapEnd = (wood ? 0.018 : 0.015) * (0.85 + 0.15 * decayScale) + hold * 1.4;
        double snapPeak = 1.06 * (wood ? 0.86 : 1.02) * snapTilt;
        double snapFrequency = (wood ? (even ? 1680 : 1490) : (even ? 2450 : 2180)) * pitch * jitter;
        addNoise(out, 0, snapNoise, snapEnd + 0.008, gain,
            envelope().set(SILENCE, 0)
                .linearTo(snapPeak, 0.0007)
                .set(snapPeak * 0.84, 0.0007 + hold)
                .exponentialTo(SILENCE, snapEnd),
            Filter.bandpass(snapFrequency, wood ? 1.75 : 2.15, sampleRate),
            Filter.highpass((wood ? 420 : 680) * pitch, DEFAULT_Q_DB, sampleRate));

        // 2) Housing resonance: a damped triangle that settles from a slightly higher pitch.
        double bodyFrequency = (wood ? (even ? 590 : 544) : (even ? 875 : 792)) * pitch * 1.12;
        double bodyEnd = (wood ? 0.030 : 0.021) * decayScale + hold * 1.6;
        double bodyPeak = (wood ? 0.34 : 0.26) * body * midPunch;
        addTone(out, Wave.TRIANGLE, 0, 0, bodyEnd + 0.008, gain,
            envelope().set(bodyFrequency * 1.018, 0).exponentialTo(bodyFrequency, 0.0025),
            envelope().set(SILENCE, 0)
                .linearTo(bodyPeak, 0.0008)
                .set(bodyPeak * 0.86, 0.0008 + hold * 1.2)
                .exponentialTo(SILENCE, bodyEnd),
            Filter.lowpass(wood ? 2100 : 2800, DEFAULT_Q_DB, sampleRate));

        // 3) Two inharmonic cavity knocks fed by the same stretch of noise.
        double cavityEnd = (wood ? 0.034 : 0.023) * decayScale + hold * 1.6;
        double lowPeak = (wood ? 1.32 : 0.88) * body * 0.78;
        addNoise(out, 0, cavityNoise, cavityEnd + 0.008, gain,
            envelope().set(SILENCE, 0).linearTo(lowPeak, 0.0009).exponentialTo(SILENCE, cavityEnd),
            Filter.bandpass((wood ? (even ? 308 : 288) : (even ? 392 : 366)) * pitch, wood ? 2.8 : 3.0, sampleRate));
        double highPeak = (wood ? 0.65 : 0.48) * body * midPunch * 1.35;
        addNoise(out, 0, cavityNoise, cavityEnd + 0.008, gain,
            envelope().set(SILENCE, 0)
                .linearTo(highPeak, 0.0008)
                .set(highPeak * 0.85, 0.0008 + hold * 1.2)
                .exponentialTo(SILENCE, cavityEnd * 0.88),
            Filter.bandpass((wood ? (even ? 1180 : 1105) : (even ? 1480 : 1380)) * pitch, 2.1, sampleRate));
        return out;
    }

    /** Spun-brass bell of the Classic model or the brighter chrome bell of the Modern one. */
    float[] bell(boolean wood) {
        double gain = (wood ? 0.62 : 0.64) * 0.84;
        double base = wood ? 2180 : 2580;
        double decayScale = 0.90;
        double[][] partials = {
            {1.000, 0.50, (wood ? 0.94 : 0.88) * decayScale},
            {2.015, 0.27, 0.42 * decayScale},
            {2.756, 0.20, 0.24 * decayScale},
            {3.860, wood ? 0.10 : 0.14, 0.14 * decayScale},
        };
        float[] out = silence(BELL_SECONDS);
        for (double[] partial : partials) {
            double decay = partial[2];
            addTone(out, Wave.SINE, 0, 0, decay + 0.02, gain,
                envelope().set(base * partial[0], 0),
                envelope().set(SILENCE, 0).linearTo(partial[1], 0.0015).exponentialTo(SILENCE, decay));
        }
        // Metallic strike of the clapper.
        addNoise(out, 0, 0, 0.016, gain,
            envelope().set(0.35, 0).exponentialTo(SILENCE, 0.012),
            Filter.bandpass(wood ? 4900 : 6200, 4.5, sampleRate));
        return out;
    }

    /* -------------------------------------------------------------------- digital model 100 */

    float[] digitalTone(boolean lcd, boolean accent, boolean subdivision) {
        return lcd ? lcdTone(accent, subdivision) : oledTone(accent, subdivision);
    }

    private float[] lcdTone(boolean accent, boolean subdivision) {
        double frequency = subdivision ? 1046.5 : accent ? 2093.0 : 1396.9;
        double peak = subdivision ? 0.36 : accent ? 0.85 : 0.62;
        double duration = subdivision ? 0.025 : accent ? 0.046 : 0.038;
        float[] out = silence(LCD_TONE_SECONDS);
        addTone(out, Wave.SQUARE, 0, 0, duration + 0.005, 1.15,
            envelope().set(frequency, 0),
            envelope().set(SILENCE, 0)
                .linearTo(peak, 0.0012)
                .set(peak * 0.9, duration * 0.55)
                .exponentialTo(SILENCE, duration),
            Filter.bandpass(frequency * 1.15, 1.8, sampleRate),
            Filter.lowpass(4600, DEFAULT_Q_DB, sampleRate));
        return out;
    }

    private float[] oledTone(boolean accent, boolean subdivision) {
        double frequency = subdivision ? 784.0 : accent ? 1760.0 : 1046.5;
        double peak = subdivision ? 0.44 : accent ? 0.86 : 0.65;
        double duration = subdivision ? 0.034 : accent ? 0.052 : 0.044;
        double hold = (subdivision ? 10.5 * 0.68 : 10.5) * 0.001;
        double overtone = 0.24;
        double gain = 1.05;
        float[] out = silence(OLED_TONE_SECONDS);
        for (int octave = 1; octave <= 2; octave++) {
            double level = octave == 1 ? 1 : subdivision ? overtone * 1.15 : overtone;
            addTone(out, octave == 1 ? Wave.SINE : Wave.TRIANGLE, 0, 0, duration + 0.006, gain * level,
                envelope().set(frequency * octave, 0),
                envelope().set(SILENCE, 0)
                    .linearTo(peak, 0.0014)
                    .set(peak * 0.88, 0.0014 + hold)
                    .exponentialTo(SILENCE, duration));
        }
        addTone(out, Wave.TRIANGLE, 0, 0, 0.014, gain,
            envelope().set(frequency * 3, 0),
            envelope().set(SILENCE, 0).linearTo(peak * overtone * 0.85, 0.0008).exponentialTo(SILENCE, 0.011));
        return out;
    }

    /* -------------------------------------------------------------------- control feedback */

    /** Spring-detent click of the weight, the levers and the buttons. */
    float[] ratchetClick(double pitch, double strength) {
        double peak = strength * 1.5;
        float[] out = silence(0.024);
        addNoise(out, 0, 0, 0.021, 1,
            envelope().set(peak, 0).set(peak, 0.003).exponentialTo(SILENCE, 0.019),
            Filter.bandpass(pitch, 5.5, sampleRate));
        return out;
    }

    /** Two-part snap of the pendulum rod going into (latching) or coming out of the top clip. */
    float[] latch(boolean latching, boolean wood) {
        float[] out = silence(0.068);
        addNoise(out, 0, 0, 0.016, 1,
            envelope().set(latching ? 0.20 : 0.34, 0).exponentialTo(SILENCE, 0.014),
            Filter.bandpass(latching ? 2900 : 3650, latching ? 3.4 : 4.5, sampleRate));

        double second = latching ? 0.022 : 0.016;
        addNoise(out, second, 0, second + 0.020, 1,
            envelope().set(latching ? 0.38 : 0.18, second).exponentialTo(SILENCE, second + 0.018),
            Filter.bandpass(latching ? 2050 : 2650, 3.8, sampleRate));

        double from = wood ? (latching ? 540 : 2160) : (latching ? 310 : 1820);
        double to = wood ? (latching ? 245 : 1860) : (latching ? 135 : 1580);
        addTone(out, latching && !wood ? Wave.SINE : Wave.TRIANGLE, LATCH_DELAY, second, second + 0.042, 1,
            envelope().set(from, second).exponentialTo(to, second + (latching ? 0.024 : 0.036)),
            envelope().set(latching ? 0.08 : 0.045, second)
                .exponentialTo(SILENCE, second + (latching ? 0.024 : 0.038)));
        return out;
    }

    /** Button click of the digital consoles; softer while a control is being dragged on the LCD model. */
    float[] digitalClick(boolean lcd, double pitch, double level, boolean dragging) {
        float[] out = silence(0.023);
        Envelope sweep = envelope().set(lcd ? pitch * 0.78 : pitch, 0).exponentialTo(pitch * 0.45, 0.016);
        if (lcd) {
            double peak = level * 0.56 * (dragging ? 0.65 : 1.0);
            addTone(out, Wave.SQUARE, BUTTON_DELAY, 0, 0.020, 1, sweep,
                envelope().set(SILENCE, 0).linearTo(peak, 0.0008).exponentialTo(SILENCE, 0.017),
                Filter.lowpass(3200, 0.707, sampleRate));
        } else {
            addTone(out, Wave.TRIANGLE, BUTTON_DELAY, 0, 0.020, 1, sweep,
                envelope().set(level, 0).exponentialTo(SILENCE, 0.017));
        }
        return out;
    }

    /** Rising semitones while the model number climbs from 91 to 99, two notes when it reaches 100. */
    float[] chime(int modelNumber) {
        if (modelNumber < 100) {
            float[] out = silence(0.05);
            addTone(out, Wave.SINE, CHIME_DELAY, 0, 0.05, 1,
                envelope().set(587.33 * Math.pow(2, (modelNumber - 91) / 12.0), 0),
                envelope().set(0.22, 0).exponentialTo(SILENCE, 0.045));
            return out;
        }
        float[] out = silence(0.205);
        double[] notes = {1174.66, 1760.0};
        for (int i = 0; i < notes.length; i++) {
            double start = i * 0.065;
            addTone(out, Wave.TRIANGLE, CHIME_DELAY, start, start + 0.14, 1,
                envelope().set(notes[i], start),
                envelope().set(0.30, start).exponentialTo(SILENCE, start + 0.13));
        }
        return out;
    }

    /* ------------------------------------------------------------------------------ helpers */

    private float[] silence(double seconds) {
        return new float[(int) Math.ceil(sampleRate * seconds - 1e-6)];
    }

    private Envelope envelope() {
        return new Envelope(sampleRate);
    }

    private void addNoise(float[] out, double start, double noiseOffset, double stop, double gain,
                          Envelope level, Filter... filters) {
        int first = Signal.frameAtOrAfter(start, sampleRate);
        int last = Math.min(out.length, Signal.frameAtOrAfter(stop, sampleRate));
        double between = Math.max(0, first - start * sampleRate);
        int read = Signal.nearestFrame(noiseOffset, sampleRate);
        double[] signal = new double[out.length - first];
        for (int i = 0; i < last - first; i++) signal[i] = noise[read + i];
        if (between > 1e-3) {
            for (int i = 0; i < last - first; i++) signal[i] += (noise[read + i + 1] - signal[i]) * between;
        }
        addShaped(out, first, signal, gain, level, filters);
    }

    /** @param delay time from a block boundary to the start of the clip, see {@link #BLOCK_FRAMES} */
    private void addTone(float[] out, Wave wave, double delay, double start, double stop, double gain,
                         Envelope pitch, Envelope level, Filter... filters) {
        int first = Signal.frameAtOrAfter(start, sampleRate);
        int count = Math.min(out.length, Signal.frameAtOrAfter(stop, sampleRate)) - first;
        int inBlock = (Signal.frameAtOrAfter(delay, sampleRate) + first) % BLOCK_FRAMES;
        double[] frequencies = new double[count];
        int blockEnd = 0;
        if (inBlock > 0) {
            blockEnd = BLOCK_FRAMES - inBlock;
            int hum = Math.min(inBlock, blockEnd);
            Arrays.fill(frequencies, 0, hum, DEFAULT_PITCH);
            pitch.fill(frequencies, hum, blockEnd, first);
        }
        pitch.fill(frequencies, blockEnd, count, first + blockEnd);

        double[] signal = new double[filters.length > 0 ? out.length - first : count];
        new Oscillator(wave, sampleRate).add(signal, frequencies, count);
        addShaped(out, first, signal, gain, level, filters);
    }

    private void addShaped(float[] out, int first, double[] signal, double gain, Envelope level, Filter[] filters) {
        for (Filter filter : filters) filter.process(signal);
        double[] levels = new double[signal.length];
        level.fill(levels, 0, levels.length, first);
        for (int i = 0; i < signal.length; i++) out[first + i] += (float) (signal[i] * levels[i] * gain);
    }
}
