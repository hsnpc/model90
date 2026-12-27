package com.model90.metronome;

/**
 * A version of the app and what was new in it. The first entry of {@link #PUBLIC} names the version in use and has to
 * match {@code versionName} in app/build.gradle.kts.
 */
public final class Release {

    /** The versions for everyone, the latest first. */
    public static final Release[] PUBLIC = {
        new Release("v1.1.0", "Rebuilt as a native Android app.",
            "Greatly improved performance on older devices."),
        new Release("v1.0.1", "Added Beat Sound option."),
        new Release("v1.0.0", "Official app release."),
    };

    /** The versions before, which only testers have seen, the latest first. */
    public static final Release[] TESTS = {
        new Release("v0.6.3", "Added Complex shadow mode."),
        new Release("v0.6.2", "Optimized overall performance and improved control responsiveness."),
        new Release("v0.6.1", "Improved beat and control sound balance.",
            "Fixed sticky button highlights on touch."),
        new Release("v0.6.0", "Added multilingual support and redesigned language selection screen."),
        new Release("v0.5.1", "Improved mechanical tick sound balance."),
        new Release("v0.5.0", "Added background playback notification with stop control."),
        new Release("v0.4.3", "Refined settings UI design.",
            "Optimized startup screen rendering."),
        new Release("v0.4.2", "Added per-model pendulum rod scale option.",
            "Fixed theme colors and beat indicator display in the audio sync test view.",
            "Improved font rendering and legibility."),
        new Release("v0.4.1", "Stabilized beat playback and improved audio sync.",
            "Optimized pendulum shadow projection.",
            "Improved reliability of saving settings when leaving the app."),
        new Release("v0.4.0", "Added Tilt to Start feature.",
            "Added wireless audio delay compensation.",
            "Redesigned control UI and added background, parts, and pendulum colors."),
        new Release("v0.3.0", "Added Classic wooden model (dedicated colors and sound), etc.",
            "Added Tempo Markings option and separated Advanced Settings view.",
            "Updated top clip shape and fixed pendulum shadow rendering issues."),
        new Release("v0.2.0", "Redesigned metronome proportions, scale markings, and bell lever.",
            "Implemented realistic pendulum shadows with a Shadow Mode toggle.",
            "Added top clip latch/release control and Auto-latch option."),
        new Release("v0.1.3", "Fixed image layer order issue and added Pre-swing option."),
        new Release("v0.1.2", "Further pendulum animation improvements and updated app info screen."),
        new Release("v0.1.1", "Smoother pendulum animation and improved performance on older devices."),
        new Release("v0.1.0", "Initial closed beta release."),
    };

    public final String version;
    /** Keys among the texts. */
    public final String[] news;

    private Release(String version, String... news) {
        this.version = version;
        this.news = news;
    }

    /** The version in use. */
    public static Release latest() {
        return PUBLIC[0];
    }
}
