package com.model90.metronome;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * Lets the metronome go on in the background and shows its tempo with a stop button in the notifications and on the
 * lock screen. It does not ask for the audio focus, so that other music can play along.
 */
public final class MetronomePlaybackService extends Service {

    /** Must not change: Android keeps under it what the user has set for these notifications. */
    private static final String CHANNEL_ID = "model90_bg_playback";
    private static final int NOTIFICATION_ID = 9001;
    private static final String ACTION_STOP = "com.model90.metronome.action.STOP";
    private static final String EXTRA_BPM = "bpm";
    private static final String EXTRA_MODEL = "model";
    private static final String EXTRA_KOREAN = "korean";
    /** Android drops notifications that follow each other too quickly, so a tempo is shown once it has come to rest. */
    private static final long UPDATE_DELAY_MS = 120;

    /** The service while it is in the foreground, otherwise null. */
    private static MetronomePlaybackService shown;
    /** Whether the metronome still needs the service. It can change its mind before the service has started. */
    private static boolean wanted;
    private static Runnable stopRequestListener;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable update = this::updateNow;
    private NotificationManager notifications;
    private MediaSession session;
    private int bpm;
    /** The number in the name of the model, 90 or 100. */
    private int model;
    /** Whether the texts are Korean. For all other languages of the app they are English. */
    private boolean korean;

    /* --------------------------------------------------------------- used by the activity */

    /** @param listener called when the user stops the metronome outside the app */
    static void setStopRequestListener(Runnable listener) {
        stopRequestListener = listener;
    }

    /** Does nothing if a new activity has set its own listener in the meantime. */
    static void clearStopRequestListener(Runnable listener) {
        if (stopRequestListener == listener) stopRequestListener = null;
    }

    /**
     * Shows the running metronome, or what has changed about it.
     *
     * @param model    the number in the name of the model
     * @param language code of the language of the app
     */
    static void startOrUpdate(Context context, int bpm, int model, String language) {
        wanted = true;
        boolean korean = language.equals("ko");
        if (shown != null) {
            shown.updateLater(bpm, model, korean);
            return;
        }
        Intent start = new Intent(context, MetronomePlaybackService.class)
            .putExtra(EXTRA_BPM, bpm)
            .putExtra(EXTRA_MODEL, model)
            .putExtra(EXTRA_KOREAN, korean);
        try {
            context.startForegroundService(start);
        } catch (RuntimeException e) {
            // Not allowed while the app is in the background. The metronome then plays without a notification.
        }
    }

    /**
     * Ends the service. If it is still starting, it ends itself afterwards: Android closes apps that ask for a
     * foreground service and then do not let it come to the foreground.
     */
    static void stopIfRunning() {
        wanted = false;
        if (shown != null) shown.end();
    }

    /* -------------------------------------------------------------------------- lifecycle */

    @Override
    public void onCreate() {
        super.onCreate();
        notifications = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    }

    /**
     * The metronome ends with its process, so Android need not start the service again on its own. That also means that
     * there is always an intent.
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (ACTION_STOP.equals(intent.getAction())) {
            hide();
            // Not if the app has already asked for the service again: it must come to the foreground first.
            stopSelf(startId);
            stopMetronome();
        } else {
            show(intent);
        }
        return START_NOT_STICKY;
    }

    /** Comes to the foreground in any case, see {@link #stopIfRunning}, and ends again if nobody needs it any more. */
    private void show(Intent intent) {
        bpm = intent.getIntExtra(EXTRA_BPM, 0);
        model = intent.getIntExtra(EXTRA_MODEL, 0);
        korean = intent.getBooleanExtra(EXTRA_KOREAN, false);
        createChannel();
        if (session == null) startSession(); // There can be several starts, even after the service has ended itself.
        updateSession();
        if (comeToForeground() && wanted) shown = this;
        else end();
    }

    /** @return whether Android has allowed it */
    private boolean comeToForeground() {
        Notification notification = createNotification();
        try {
            startForeground(NOTIFICATION_ID, notification);
            return true;
        } catch (RuntimeException e) {
            return false; // The app has gone to the background in the meantime, or the user has forbidden it.
        }
    }

    private void updateLater(int bpm, int model, boolean korean) {
        if (bpm == this.bpm && model == this.model && korean == this.korean) return;
        this.bpm = bpm;
        this.model = model;
        if (korean != this.korean) {
            this.korean = korean;
            createChannel(); // Its name changes, too.
        }
        handler.removeCallbacks(update);
        handler.postDelayed(update, UPDATE_DELAY_MS);
    }

    @SuppressLint("NotificationPermission") // Notifications of a media session need no permission.
    private void updateNow() {
        updateSession();
        notifications.notify(NOTIFICATION_ID, createNotification());
    }

    private void end() {
        hide();
        stopSelf();
    }

    /** Takes the metronome off the notifications and the lock screen. */
    private void hide() {
        release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        // If the user has restricted the app, Android ignores startForeground(). An update is then an ordinary
        // notification, which stays until the app removes it.
        notifications.cancel(NOTIFICATION_ID);
    }

    private void release() {
        shown = null;
        handler.removeCallbacks(update);
        if (session != null) endSession();
    }

    /** Passes on that the user has stopped the metronome outside the app. */
    private static void stopMetronome() {
        if (stopRequestListener != null) stopRequestListener.run();
    }

    /** The user has removed the app from the list of recent ones. */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        end();
        stopMetronome();
        super.onTaskRemoved(rootIntent);
    }

    /** Android can end the service on its own, too. */
    @Override
    public void onDestroy() {
        release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /* ---------------------------------------------------------------------- media session */

    private void startSession() {
        session = new MediaSession(this, "Model90MetronomeSession");
        session.setCallback(new MediaSession.Callback() {
            /** Headphones and newer lock screens offer a pause instead, which means the same here. */
            @Override
            public void onPause() {
                onStop();
            }

            @Override
            public void onStop() {
                end();
                stopMetronome();
            }
        });
        session.setSessionActivity(openApp());
        session.setActive(true);
    }

    private void updateSession() {
        session.setMetadata(new MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title())
            .putString(MediaMetadata.METADATA_KEY_ARTIST, status())
            .putLong(MediaMetadata.METADATA_KEY_DURATION, -1) // Unknown, so that no progress is shown.
            .build());
        session.setPlaybackState(new PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_STOP)
            .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1)
            .build());
    }

    private void endSession() {
        session.setPlaybackState(new PlaybackState.Builder()
            .setState(PlaybackState.STATE_NONE, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 0)
            .build());
        session.setActive(false);
        session.release();
        session = null;
    }

    /* ----------------------------------------------------------------------- notification */

    private void createChannel() {
        String name = korean ? "백그라운드 박자 재생" : "Background Playback";
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        channel.setSound(null, null);
        notifications.createNotificationChannel(channel);
    }

    private Notification createNotification() {
        Intent stopIntent = new Intent(this, MetronomePlaybackService.class).setAction(ACTION_STOP);
        PendingIntent stop = PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE);
        Notification.Action stopButton = new Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_stat_stop), korean ? "정지" : "Stop", stop).build();
        return new Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_metronome)
            .setContentTitle(title())
            .setContentText(status())
            .setContentIntent(openApp())
            .setDeleteIntent(stop)
            .addAction(stopButton)
            .setStyle(new Notification.MediaStyle()
                .setMediaSession(session.getSessionToken())
                .setShowActionsInCompactView(0))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build();
    }

    private PendingIntent openApp() {
        Intent open = new Intent(this, MainActivity.class)
            .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
    }

    private String title() {
        return (korean ? "메트로놈 " : "Metronome ") + model;
    }

    private String status() {
        return bpm + (korean ? " BPM · 재생 중" : " BPM · Playing");
    }
}
