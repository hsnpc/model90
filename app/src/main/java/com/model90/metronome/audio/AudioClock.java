package com.model90.metronome.audio;

/**
 * Tells which moment of the audio clock belongs on the screen at a given {@link System#nanoTime()}.
 *
 * <p>Through the speaker or a cable that is the moment being heard right now, taken from the output timestamps of the
 * device. Wireless headphones add a delay that not every device reports, and the Audio Sync setting exists to correct
 * exactly that. For them the clock stays a fixed step ahead of the audio that leaves the app. The versions that ran in
 * a web view did the same, so an offset that the user has set there keeps its meaning.
 *
 * <p>All positions are kept as the difference between audio time and system time, which is constant while audio runs
 * steadily.
 */
final class AudioClock {

    private static final double TYPICAL_DEVICE_LATENCY = 0.030;
    /** With wireless headphones those versions showed what they had just written, one short buffer early. */
    private static final double WIRELESS_LEAD = 0.020;
    private static final double MAX_LATENCY = 1.5;
    /** Speed of a correction per second of error, and its limits as a share of real time. */
    private static final double SLEW = 2.5;
    private static final double MIN_SLEW = 0.01;
    private static final double MAX_SLEW = 0.35;

    private double sent;
    private double audible;
    private boolean audibleKnown;
    private double latency = Double.NaN;
    private boolean wireless;

    private double shown;
    private long shownAt;
    private boolean jump = true;

    /** Playback (re)starts now, with the audio of {@code time}. */
    synchronized void restart(double time, long nanos) {
        sent = time - nanos * 1e-9;
        if (Double.isNaN(latency)) latency = TYPICAL_DEVICE_LATENCY;
        audibleKnown = false;
        jump = true;
    }

    /** The audio of {@code time} has just left the buffer of the app towards the device. */
    synchronized void onSent(double time, long nanos) {
        double error = time - nanos * 1e-9 - sent;
        sent += Math.abs(error) > 0.05 ? error : error * 0.03;
    }

    /** The device reports that {@code time} was audible at {@code nanos}. */
    synchronized void onAudible(double time, long nanos) {
        double offset = time - nanos * 1e-9;
        double lead = sent - offset;
        if (lead < 0 || lead > MAX_LATENCY) return;
        double error = offset - audible;
        audible = audibleKnown && Math.abs(error) < 0.03 ? audible + error * 0.2 : offset;
        audibleKnown = true;
        latency = sent - audible;
    }

    synchronized void setWireless(boolean wireless) {
        this.wireless = wireless;
    }

    /** The moment of the audio clock to show at {@code nanos}. Runs smoothly and never backwards. */
    synchronized double shownAt(long nanos) {
        double target = wireless ? sent + WIRELESS_LEAD : audibleKnown ? audible : sent - latency;
        if (jump) {
            shown = target;
            jump = false;
        } else {
            double error = target - shown;
            double speed = Math.max(MIN_SLEW, Math.min(MAX_SLEW, Math.abs(error) * SLEW));
            double step = Math.max(0, Math.min(0.1, (nanos - shownAt) * 1e-9)) * speed;
            shown += Math.max(-step, Math.min(step, error));
        }
        shownAt = nanos;
        return nanos * 1e-9 + shown;
    }
}
