package com.model90.metronome.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRouting;
import android.media.AudioTimestamp;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;

import com.model90.metronome.audio.SoundBank.Clip;

/**
 * Plays beats and control sounds through a dedicated audio thread.
 *
 * <p>The thread owns the timing: before each short block it asks the {@link BeatScheduler} what falls due
 * and mixes it at the exact frame, so a busy user interface cannot delay a beat. The output pauses itself
 * after half a minute of silence and wakes up with the next sound.
 *
 * <p>All public methods may be called from the main thread at any time.
 */
public final class AudioEngine {

    private static final String TAG = "AudioEngine";
    private static final double START_DELAY = 0.025;
    private static final double DIGITAL_START_DELAY = 0.022;
    private static final double RELEASE_DELAY = 0.015;
    private static final double SILENCE_BEFORE_PAUSE = 30;
    private static final double SILENCE_BEFORE_PAUSE_IN_BACKGROUND = 0.3;
    private static final int MIN_BLOCK = 96;
    private static final int MAX_BLOCK = 480;
    private static final int BACKGROUND_BLOCK = 960;
    private static final double BUFFER_SECONDS = 0.100;
    private static final int OPEN_ATTEMPTS = 5;
    private static final int RETRY_PAUSE_MS = 120;

    private final Object lock = new Object();
    private final AudioManager audioManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable onOutputLost;
    private final int sampleRate;
    private final int burst;
    private final Mixer mixer;
    private final SoundBank bank;
    private final BeatScheduler scheduler;
    private final AudioClock clock = new AudioClock();

    // Guarded by lock
    private boolean released;
    private boolean background;
    private boolean paused = true;
    private double displayOffset;
    /** The moment of the audio clock the beat lamps have shown last. */
    private double shownTime;
    private double nextClickTime;
    private double nextButtonTime;

    /** Written by the audio thread. */
    private volatile int bufferFrames;

    // Audio thread only
    private AudioTrack track;
    private long trackStart;
    private int shortBufferFrames;
    private int underruns;
    /** How often in a row the output has not taken a block. */
    private int failedWrites;
    private double nextTimestampPoll;
    private final AudioTimestamp timestamp = new AudioTimestamp();

    /** @param onOutputLost runs on the main thread when playback had to stop because the audio output is gone */
    public AudioEngine(Context context, Runnable onOutputLost) {
        this.onOutputLost = onOutputLost;
        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        sampleRate = property(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE, 48000);
        burst = Math.max(MIN_BLOCK, Math.min(MAX_BLOCK, property(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER, 192)));
        mixer = new Mixer(sampleRate);
        bank = new SoundBank(sampleRate);
        scheduler = new BeatScheduler(mixer, bank, sampleRate);
        new Thread(this::run, "Metronome audio").start();
    }

    private int property(String name, int fallback) {
        String value = audioManager.getProperty(name);
        try {
            int parsed = value != null ? Integer.parseInt(value) : 0;
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Renders the beat sounds ahead of their first use, those of the visible model first. */
    public void prepareSounds(boolean wood, boolean digital, boolean lcd) {
        new Thread(() -> bank.prepare(wood, digital, lcd), "Metronome sounds").start();
    }

    public void release() {
        synchronized (lock) {
            released = true;
            lock.notifyAll();
        }
    }

    /** In the background larger blocks save power; without playback the output closes sooner. */
    public void setInBackground(boolean inBackground) {
        synchronized (lock) {
            background = inBackground;
        }
    }

    /* ----------------------------------------------------------------------- transport */

    /** Starts the mechanical movement, optionally with one silent pre-swing before the first beat. */
    public void startMechanical(BeatPattern pattern, double bpm, boolean preSwing) {
        synchronized (lock) {
            double now = wake();
            double delay = displayDelay(now);
            if (preSwing) {
                double start = delay >= 0
                    ? Math.max(now + START_DELAY - 60 / bpm, now - delay)
                    : now + START_DELAY - delay;
                start(pattern, bpm, now, start, -1, 0);
            } else {
                start(pattern, bpm, now, now + START_DELAY + Math.max(0, -delay), 0, 0);
            }
        }
    }

    /**
     * Starts from a tilted rod that has just been released.
     *
     * @param pickUp whether the rod first crosses to the other side, with an extra tick on the way
     * @return the phase at which the rod is let go
     */
    public double startFromTilt(BeatPattern pattern, double bpm, boolean pickUp) {
        synchronized (lock) {
            double now = wake();
            double delay = displayDelay(now);
            double untilFirstTick = 0.5 * (60 / bpm);
            double start = delay >= 0
                ? Math.max(now + RELEASE_DELAY - untilFirstTick, now - delay)
                : now + RELEASE_DELAY - delay;
            double phase = pickUp ? -1.5 : -0.5;
            start(pattern, bpm, now, start, phase, pickUp ? -1 : 0);
            return phase;
        }
    }

    public void startDigital(BeatPattern pattern, double bpm) {
        synchronized (lock) {
            double now = wake();
            start(pattern, bpm, now, now + DIGITAL_START_DELAY + Math.max(0, -displayDelay(now)), 0, 0);
        }
    }

    private void start(BeatPattern pattern, double bpm, double now, double time, double phase, int firstBeat) {
        if (scheduler.isPlaying()) scheduler.stop(now);
        scheduler.setPattern(pattern, now, now);
        scheduler.setTempo(bpm, now, now);
        scheduler.start(time, phase, firstBeat);
        lock.notifyAll();
    }

    public void stop() {
        synchronized (lock) {
            scheduler.stop(now());
        }
    }

    public void setTempo(double bpm) {
        synchronized (lock) {
            scheduler.setTempo(bpm, now(), shownTime);
        }
    }

    public void setPattern(BeatPattern pattern) {
        synchronized (lock) {
            scheduler.setPattern(pattern, now(), shownTime);
        }
    }

    public void setTickSound(BeatPattern pattern) {
        synchronized (lock) {
            scheduler.setTickSound(pattern, now());
        }
    }

    /** @param percent 0..130, 0 when muted */
    public void setVolume(int percent) {
        synchronized (lock) {
            mixer.setVolume(percent, paused);
        }
    }

    /* --------------------------------------------------------------- what the screen shows */

    /** How much later than the audio clock the screen shows a beat; negative shows it earlier. */
    public void setDisplayOffset(double seconds) {
        synchronized (lock) {
            displayOffset = seconds;
        }
    }

    /** The moment of the audio clock that belongs on a screen content visible at {@code nanos}. */
    public double displayTime(long nanos) {
        synchronized (lock) {
            return clock.shownAt(nanos) - displayOffset;
        }
    }

    private double displayDelay(double now) {
        return now - displayTime(System.nanoTime());
    }

    public double phaseAt(double time) {
        synchronized (lock) {
            return scheduler.phaseAt(time);
        }
    }

    public double timeOfBeat(double phase) {
        synchronized (lock) {
            return scheduler.timeOf(phase);
        }
    }

    /** The beat whose lamp the screen lights at the given moment, or null. */
    public Beat beatShownAt(double time) {
        synchronized (lock) {
            shownTime = time;
            return scheduler.beatShownAt(time);
        }
    }

    /* ----------------------------------------------------------------------- control sounds */

    public void playRatchetClick(double pitch, double strength) {
        synchronized (lock) {
            double now = now();
            if (now < nextClickTime && !paused) return;
            nextClickTime = now + 0.022;
        }
        playControl(bank.ratchetClick(pitch, strength), 0);
    }

    public void playLatch(boolean latching, boolean wood) {
        double wait;
        synchronized (lock) {
            double now = now();
            double start = paused ? now : Math.max(now, nextClickTime);
            nextClickTime = start + 0.032;
            wait = start - now;
        }
        playControl(bank.latch(latching, wood), wait);
    }

    public void playButtonClick(boolean lcd, double pitch, double level, boolean dragging) {
        synchronized (lock) {
            double now = now();
            if (now < nextButtonTime && !paused) return;
            nextButtonTime = now + (lcd && dragging ? 0.03 : 0.02);
        }
        playControl(bank.digitalClick(lcd, pitch, level, dragging), 0);
    }

    public void playChime(int modelNumber) {
        playControl(bank.chime(modelNumber), 0);
    }

    private void playControl(Clip clip, double delay) {
        synchronized (lock) {
            wake();
            mixer.play(clip, mixer.frame() + Math.round(delay * sampleRate), true);
            lock.notifyAll();
        }
    }

    /* ------------------------------------------------------------------------ audio thread */

    private double now() {
        return mixer.frame() / (double) sampleRate;
    }

    /** Resets the display clock when the output is about to resume. Returns the current audio time. */
    private double wake() {
        double now = now();
        if (paused) {
            paused = false;
            clock.restart(now, System.nanoTime());
        }
        return now;
    }

    private void run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        openTrack();
        float[] block = new float[2 * Math.max(burst, BACKGROUND_BLOCK)];
        long lastSound = 0;
        boolean resume = true;
        while (true) {
            int frames;
            synchronized (lock) {
                if (hasSound()) {
                    lastSound = mixer.frame();
                } else {
                    double silence = (mixer.frame() - lastSound) / (double) sampleRate;
                    if (paused || silence > (background ? SILENCE_BEFORE_PAUSE_IN_BACKGROUND : SILENCE_BEFORE_PAUSE)) {
                        paused = true;
                        pauseTrack();
                        while (!released && !hasSound()) waitForWork();
                        lastSound = mixer.frame();
                        resume = true;
                    }
                }
                if (released) break;
                frames = background ? BACKGROUND_BLOCK : burst;
                scheduler.run(now());
                mixer.render(block, frames);
            }
            if (resume && !resumeTrack(mixerFrame() - frames)) continue;
            resume = false;
            write(block, frames);
        }
        closeTrack();
    }

    private boolean hasSound() {
        return scheduler.isPlaying() || !mixer.isIdle();
    }

    private void waitForWork() {
        try {
            lock.wait();
        } catch (InterruptedException e) {
            // Nobody interrupts this thread; the caller checks its condition again.
        }
    }

    private void write(float[] block, int frames) {
        int written = track == null ? AudioTrack.ERROR_DEAD_OBJECT
            : track.write(block, 0, 2 * frames, AudioTrack.WRITE_BLOCKING);
        if (written < 2 * frames) {
            // An output that was refused its start says so only by taking nothing.
            Log.w(TAG, "The output took " + written + " of " + 2 * frames + " samples, reopening");
            closeTrack();
            if (failedWrites > 0) SystemClock.sleep(RETRY_PAUSE_MS);
            if (++failedWrites < OPEN_ATTEMPTS) resumeTrack(mixerFrame());
            else giveUp();
            return;
        }
        failedWrites = 0;
        long nanos = System.nanoTime();
        long end = mixerFrame();
        clock.onSent((end - bufferFrames) / (double) sampleRate, nanos);
        pollTimestamp(end / (double) sampleRate);
        adjustBuffer(frames == BACKGROUND_BLOCK);
    }

    private long mixerFrame() {
        synchronized (lock) {
            return mixer.frame();
        }
    }

    private void pollTimestamp(double now) {
        if (now < nextTimestampPoll) return;
        double sinceStart = now - trackStart / (double) sampleRate;
        nextTimestampPoll = now + (sinceStart < 2 ? 0.05 : 0.5);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // The listener learns only from Android 10 on which device a track starts on.
            AudioTrack current = track;
            mainHandler.post(() -> onRouted(current));
        }
        if (track.getTimestamp(timestamp) && timestamp.framePosition > 0) {
            clock.onAudible((trackStart + timestamp.framePosition) / (double) sampleRate, timestamp.nanoTime);
        }
    }

    /** Uses the whole buffer in the background; in front keeps it short and grows it only after a dropout. */
    private void adjustBuffer(boolean inBackground) {
        int capacity = track.getBufferCapacityInFrames();
        int count = track.getUnderrunCount();
        if (count > underruns && !inBackground) shortBufferFrames = Math.min(shortBufferFrames + burst, capacity);
        underruns = count;
        // A change of the output device brings a new buffer, which is used as a whole until its size is set.
        int wanted = inBackground ? capacity : Math.min(shortBufferFrames, capacity);
        if (track.getBufferSizeInFrames() != wanted) setBufferFrames(wanted);
    }

    private void setBufferFrames(int frames) {
        int size = track.setBufferSizeInFrames(frames);
        if (size > 0) bufferFrames = size;
    }

    private void openTrack() {
        AudioFormat format = new AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build();
        AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();
        int bytesPerFrame = 2 * Float.BYTES;
        int minimum = AudioTrack.getMinBufferSize(sampleRate, format.getChannelMask(), format.getEncoding());
        int wanted = (int) (BUFFER_SECONDS * sampleRate) * bytesPerFrame;
        try {
            track = new AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(Math.max(minimum, wanted))
                .build();
        } catch (RuntimeException e) {
            Log.w(TAG, "Cannot open the audio output", e);
            track = null;
            return;
        }
        bufferFrames = track.getBufferSizeInFrames();
        shortBufferFrames = Math.max(3 * burst, sampleRate / 50);
        setBufferFrames(shortBufferFrames);
        underruns = 0;
        track.addOnRoutingChangedListener((AudioRouting.OnRoutingChangedListener) this::onRouted, mainHandler);
    }

    private void onRouted(AudioRouting router) {
        AudioDeviceInfo device = router.getRoutedDevice();
        if (device != null) clock.setWireless(isWireless(device.getType()));
    }

    private static boolean isWireless(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
            case AudioDeviceInfo.TYPE_HEARING_AID:
            case AudioDeviceInfo.TYPE_BLE_HEADSET:
            case AudioDeviceInfo.TYPE_BLE_SPEAKER:
            case AudioDeviceInfo.TYPE_BLE_BROADCAST:
                return true;
            default:
                return false;
        }
    }

    /** Empties the output, so that the next sound does not have to wait behind old silence. */
    private void pauseTrack() {
        if (track == null) return;
        track.pause();
        track.flush();
    }

    /** @param firstFrame the frame of the audio clock that is written first */
    private boolean resumeTrack(long firstFrame) {
        for (int attempt = 0; attempt < OPEN_ATTEMPTS; attempt++) {
            if (track == null) openTrack();
            if (track != null) {
                try {
                    trackStart = firstFrame;
                    nextTimestampPoll = 0;
                    track.play();
                    return true;
                } catch (IllegalStateException e) {
                    Log.w(TAG, "Cannot start the audio output", e);
                    closeTrack();
                }
            }
            SystemClock.sleep(RETRY_PAUSE_MS);
        }
        giveUp();
        return false;
    }

    private void giveUp() {
        failedWrites = 0;
        synchronized (lock) {
            scheduler.stop(now());
            mixer.clear();
            paused = true;
        }
        mainHandler.post(onOutputLost);
    }

    private void closeTrack() {
        if (track == null) return;
        track.release();
        track = null;
    }
}
