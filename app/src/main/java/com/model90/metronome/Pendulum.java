package com.model90.metronome;

/**
 * Motion of the pendulum: its swing with the beat, the way it comes to rest, and its leaning into or out of
 * the top clip.
 *
 * <p>While the metronome runs the angle is a pure function of the beat phase and cannot drift from the sound.
 */
public final class Pendulum {

    private static final double AT_REST = 0.04;
    private static final double RELEASE_SECONDS = 0.14;
    private static final double LATCH_SECONDS = 0.15;

    private double angle;
    private double release;
    private boolean latched = true;
    private boolean clickWhenLatched;

    private int direction = -1;
    private double swing;
    private boolean preSwing;

    // Swing that started from a tilted rod
    private boolean launched;
    private double launchPhase;
    private double launchAngle;

    // Damped return to the centre
    private double stopAngle;
    private long stopTime;
    private long lastFrame;

    /** Deflection in degrees, negative to the left. */
    public float angle() {
        return (float) angle;
    }

    /** 0 while leaning in the clip, 1 when standing free in the plane of the swing. */
    public float release() {
        return (float) release;
    }

    public boolean isLatched() {
        return latched;
    }

    /** Whether the rod is in front of the clip rather than held by it. */
    public boolean isInFrontOfClip() {
        return !latched || Math.abs(angle) > AT_REST || release > 0.02;
    }

    boolean isCentred() {
        return Math.abs(angle) <= AT_REST;
    }

    /* --------------------------------------------------------------------------- commands */

    void setSwing(double degrees) {
        swing = degrees;
    }

    /** @param firstToRight whether the swing after beat 1 goes to the right */
    void startSwinging(boolean firstToRight, boolean preSwing) {
        direction = firstToRight ? 1 : -1;
        this.preSwing = preSwing;
        launched = false;
    }

    /** Starts from the current tilt; the swing grows or shrinks to the set width until the first beat. */
    void startFromTilt(boolean firstToRight, double phase) {
        direction = firstToRight ? 1 : -1;
        preSwing = false;
        launched = true;
        launchPhase = phase;
        launchAngle = Math.abs(angle);
    }

    /** Lets the rod swing out from where it is, beginning with the next frame. */
    void letGo() {
        launched = false;
        stopAngle = angle;
        stopTime = 0;
    }

    void tiltTo(double degrees) {
        angle = degrees;
    }

    /** Puts the rod back upright without any motion. */
    void settle() {
        angle = 0;
        stopAngle = 0;
        launched = false;
        clickWhenLatched = false;
        lastFrame = 0;
        release = latched ? 0 : 1;
    }

    void setLatched(boolean latched, boolean click) {
        this.latched = latched;
        clickWhenLatched = latched && click;
    }

    /* ---------------------------------------------------------------------------- motion */

    /** Angle at the given beat phase; the rod crosses the centre at every beat. */
    double angleAt(double phase) {
        if (launched && phase < 0) {
            double at = Math.max(launchPhase, phase);
            double progress = 1 - at / launchPhase;
            double eased = progress * progress * (3 - 2 * progress);
            double width = launchAngle + (swing - launchAngle) * eased;
            return direction * width * Math.sin(Math.PI * at);
        }
        launched = false;
        if (phase < 0 && (!preSwing || phase < -1)) return 0;
        if (phase < -0.5) {
            double pull = 0.5 * (1 - Math.cos(Math.PI * (phase + 1) * 2));
            return -direction * swing * pull;
        }
        return direction * swing * Math.sin(Math.PI * phase);
    }

    /**
     * Moves on to the given instant.
     *
     * @param playing whether the metronome runs, with {@code phase} as its current beat phase
     * @param held    whether a finger holds the rod
     * @return what happened, see {@link Step}
     */
    Step advance(long nanos, boolean playing, double phase, boolean held) {
        double oldAngle = angle;
        double oldRelease = release;
        if (held) {
            // The rod follows the finger, see tiltTo.
        } else if (playing) {
            angle = angleAt(phase);
        } else if (!isCentred()) {
            if (stopTime == 0) stopTime = nanos;
            double elapsed = (nanos - stopTime) * 1e-9;
            angle = stopAngle * Math.exp(-8.5 * elapsed) * Math.cos(14 * elapsed);
            if (isCentred()) angle = 0;
        }

        double elapsed = lastFrame > 0 ? Math.max(0.001, Math.min(0.05, (nanos - lastFrame) * 1e-9)) : 0.016;
        lastFrame = nanos;
        boolean free = playing || !latched || !isCentred();
        boolean clicked = false;
        if (free && release < 1) {
            release = Math.min(1, release + elapsed / RELEASE_SECONDS);
        } else if (!free && release > 0) {
            release = Math.max(0, release - elapsed / LATCH_SECONDS);
            if (release <= 0.02) {
                release = 0;
                clicked = clickWhenLatched;
                clickWhenLatched = false;
            }
        }

        boolean settling = !held && !isCentred();
        boolean running = playing || settling || release != (free ? 1 : 0);
        if (!running) lastFrame = 0;
        return new Step(angle != oldAngle || release != oldRelease, clicked, running);
    }

    /** Outcome of one animation step. */
    public static final class Step {
        /** Nothing has moved, and nothing is going to. */
        static final Step NONE = new Step(false, false, false);

        public final boolean moved;
        /** The rod has just snapped into the clip. */
        public final boolean clicked;
        /** Whether another step is needed. */
        public final boolean running;

        Step(boolean moved, boolean clicked, boolean running) {
            this.moved = moved;
            this.clicked = clicked;
            this.running = running;
        }
    }
}
