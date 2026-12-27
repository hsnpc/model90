package com.model90.metronome.audio;

/**
 * The few signal building blocks the synthesizer needs, with the exact behaviour of their Web Audio
 * counterparts (BiquadFilterNode, AudioParam automation, OscillatorNode) so that the sounds keep the
 * character they were tuned with.
 *
 * <p>Everything works on whole arrays in plain loops. The first beats are rendered right after the app is
 * launched, when its code still runs interpreted.
 */
final class Signal {

    private Signal() {
    }

    /** Rounds away the floating point noise of a time in seconds before turning it into a frame. */
    private static double exactFrame(double seconds, double sampleRate) {
        return Math.rint(seconds * sampleRate * 1024) / 1024;
    }

    static int frameAtOrAfter(double seconds, double sampleRate) {
        return (int) Math.ceil(exactFrame(seconds, sampleRate));
    }

    static int nearestFrame(double seconds, double sampleRate) {
        return (int) Math.floor(exactFrame(seconds, sampleRate) + 0.5);
    }

    /** Second-order filter (biquad). The Q of low- and high-pass is in decibels, the Q of band-pass is linear. */
    static final class Filter {
        private final double b0;
        private final double b1;
        private final double b2;
        private final double a1;
        private final double a2;

        private Filter(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = b0 / a0;
            this.b1 = b1 / a0;
            this.b2 = b2 / a0;
            this.a1 = a1 / a0;
            this.a2 = a2 / a0;
        }

        static Filter bandpass(double frequency, double q, double sampleRate) {
            double w = 2 * Math.PI * frequency / sampleRate;
            double alpha = Math.sin(w) / (2 * q);
            return new Filter(alpha, 0, -alpha, 1 + alpha, -2 * Math.cos(w), 1 - alpha);
        }

        static Filter lowpass(double frequency, double qDb, double sampleRate) {
            double w = 2 * Math.PI * frequency / sampleRate;
            double alpha = Math.sin(w) / (2 * Math.pow(10, qDb / 20));
            double cos = Math.cos(w);
            double b = (1 - cos) / 2;
            return new Filter(b, 2 * b, b, 1 + alpha, -2 * cos, 1 - alpha);
        }

        static Filter highpass(double frequency, double qDb, double sampleRate) {
            double w = 2 * Math.PI * frequency / sampleRate;
            double alpha = Math.sin(w) / (2 * Math.pow(10, qDb / 20));
            double cos = Math.cos(w);
            double b = (1 + cos) / 2;
            return new Filter(b, -2 * b, b, 1 + alpha, -2 * cos, 1 - alpha);
        }

        /** Filters a signal in place, starting from silence. */
        void process(double[] signal) {
            double b0 = this.b0;
            double b1 = this.b1;
            double b2 = this.b2;
            double a1 = this.a1;
            double a2 = this.a2;
            double x1 = 0;
            double x2 = 0;
            double y1 = 0;
            double y2 = 0;
            for (int i = 0; i < signal.length; i++) {
                double x = signal[i];
                double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
                x2 = x1;
                x1 = x;
                y2 = y1;
                y1 = y;
                signal[i] = y;
            }
        }
    }

    /** Parameter automation: a list of set, linear ramp and exponential ramp events. */
    static final class Envelope {
        private static final int SET = 0;
        private static final int LINEAR = 1;
        private static final int EXPONENTIAL = 2;

        private final double sampleRate;
        private final int[] kinds = new int[6];
        private final double[] values = new double[6];
        private final double[] times = new double[6];
        private int count;

        Envelope(double sampleRate) {
            this.sampleRate = sampleRate;
        }

        Envelope set(double value, double time) {
            return add(SET, value, time);
        }

        Envelope linearTo(double value, double time) {
            return add(LINEAR, value, time);
        }

        Envelope exponentialTo(double value, double time) {
            return add(EXPONENTIAL, value, time);
        }

        private Envelope add(int kind, double value, double time) {
            kinds[count] = kind;
            values[count] = value;
            times[count++] = time;
            return this;
        }

        /** Writes the value at each frame, beginning with {@code frame}, into {@code out[from..to)}. */
        void fill(double[] out, int from, int to, int frame) {
            int event = 0;
            int i = from;
            while (i < to) {
                double time = frame / sampleRate;
                while (event + 1 < count && times[event + 1] <= time) event++;
                boolean last = event + 1 == count;
                int end = last ? to : Math.min(to, i + framesBefore(times[event + 1], frame));
                frame += end - i;

                double value = values[event];
                int ramp = last ? SET : kinds[event + 1];
                if (ramp == SET) {
                    for (; i < end; i++) out[i] = value;
                    continue;
                }
                double target = values[event + 1];
                double span = times[event + 1] - times[event];
                double done = (time - times[event]) / span;
                if (ramp == LINEAR) {
                    double step = (target - value) / (span * sampleRate);
                    value += (target - value) * done;
                    for (; i < end; i++) {
                        out[i] = value;
                        value += step;
                    }
                } else {
                    double factor = Math.pow(target / value, 1 / (span * sampleRate));
                    value *= Math.pow(target / value, done);
                    for (; i < end; i++) {
                        out[i] = value;
                        value *= factor;
                    }
                }
            }
        }

        /** Number of frames from {@code frame} on that lie before {@code time}; at least one. */
        private int framesBefore(double time, int frame) {
            int end = (int) Math.ceil(time * sampleRate);
            while (end / sampleRate < time) end++;
            while (end - 1 > frame && (end - 1) / sampleRate >= time) end--;
            return Math.max(1, end - frame);
        }
    }

    enum Wave { SINE, TRIANGLE, SQUARE }

    /**
     * Band-limited oscillator. Like the wave tables of Web Audio, it keeps only partials below Nyquist, in steps of a
     * third of an octave, and fades the partials between two steps in and out with pitch.
     */
    static final class Oscillator {
        private static final double THIRDS_PER_OCTAVE = 3;

        private final Wave wave;
        private final double sampleRate;
        private final int maxPartials;
        private final double lowestFrequency;
        private final int lastRange;
        private final double scale;

        Oscillator(Wave wave, double sampleRate) {
            this.wave = wave;
            this.sampleRate = sampleRate;
            int tableSize = sampleRate <= 24000 ? 2048 : sampleRate <= 88200 ? 4096 : 16384;
            maxPartials = tableSize / 2;
            lowestFrequency = 0.5 * sampleRate / maxPartials;
            lastRange = (int) (0.5 + THIRDS_PER_OCTAVE * log2(tableSize)) - 1;
            scale = 1 / peak(wave);
        }

        /** Adds the wave to {@code out}, with an individual frequency for each frame. */
        void add(double[] out, double[] frequencies, int count) {
            double phase = 0;
            int i = 0;
            while (i < count) {
                double frequency = frequencies[i];
                int end = i + 1;
                while (end < count && frequencies[end] == frequency) end++;
                if (wave == Wave.SINE) {
                    addPartial(out, i, end, phase, frequency, 1);
                } else {
                    addPartials(out, i, end, phase, frequency);
                }
                phase += (end - i) * frequency / sampleRate;
                phase -= Math.floor(phase);
                i = end;
            }
        }

        private void addPartials(double[] out, int from, int to, double phase, double frequency) {
            double range = 1 + THIRDS_PER_OCTAVE * log2(frequency / lowestFrequency);
            range = Math.max(0, Math.min(lastRange, range));
            int lower = (int) range;
            int upper = Math.min(lower + 1, lastRange);
            int all = partialsInRange(lower);
            int full = partialsInRange(upper);
            double fade = upper - range;
            for (int n = 1; n <= all; n += 2) {
                double amplitude = scale * amplitude(wave, n);
                addPartial(out, from, to, n * phase, n * frequency, n <= full ? amplitude : amplitude * fade);
            }
        }

        private void addPartial(double[] out, int from, int to, double phase, double frequency, double amplitude) {
            double angle = 2 * Math.PI * (phase - Math.floor(phase));
            double current = amplitude * Math.sin(angle);
            out[from] += current;
            if (to == from + 1) return;
            double w = 2 * Math.PI * frequency / sampleRate;
            double twoCos = 2 * Math.cos(w);
            double previous = amplitude * Math.sin(angle - w);
            for (int i = from + 1; i < to; i++) {
                double next = twoCos * current - previous;
                previous = current;
                current = next;
                out[i] += current;
            }
        }

        private int partialsInRange(int range) {
            int partials = (int) (Math.pow(2, -range / THIRDS_PER_OCTAVE) * maxPartials + 1e-6);
            return Math.min(partials, maxPartials - 1);
        }

        private static double amplitude(Wave wave, int n) {
            double base = 2 / (Math.PI * n);
            if (wave == Wave.SQUARE) return 2 * base;
            return ((n & 2) == 0 ? 2 : -2) * base * base;
        }

        /**
         * Highest sample of the wave with all its partials; Web Audio scales its basic waves so that this becomes 1.
         * The square wave overshoots at its edges, the triangle falls short by its missing partials.
         */
        private double peak(Wave wave) {
            if (wave == Wave.SINE) return 1;
            if (wave == Wave.TRIANGLE) return 1 - 2 / (Math.PI * Math.PI) * 2 / maxPartials;
            double sum = 0;
            for (int n = 1; n < maxPartials; n += 2) sum += amplitude(wave, n) * Math.sin(Math.PI * n / maxPartials);
            return sum;
        }

        private static double log2(double x) {
            return Math.log(x) / Math.log(2);
        }
    }
}
