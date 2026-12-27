package com.model90.metronome;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.LocaleList;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import com.model90.metronome.audio.AudioEngine;
import com.model90.metronome.ui.AppScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The only activity: owns the metronome and connects it with the window, the system and the notification. */
public final class MainActivity extends Activity implements AppScreen.Host, Metronome.Listener {

    private static final String PREFERENCES = "settings";
    /** Changes that the notification shows, or that let it come and go. */
    private static final int SHOWN_IN_NOTIFICATION = Metronome.PLAYBACK | Metronome.TEMPO | Metronome.LANGUAGE
        | Metronome.MODE;

    private Settings settings;
    private AudioEngine audio;
    private Metronome metronome;
    private AppScreen screen;
    private int densityDpi;
    private boolean watchingHeadphones;
    /** Whether a test of the audio sync waits for the app to come back. */
    private boolean testInterrupted;
    private Object backCallback;

    private final Runnable stopFromOutside = () -> metronome.stopAtOnce();

    /** Headphones have been unplugged or disconnected. */
    private final BroadcastReceiver unplugReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            metronome.stopAtOnce();
        }
    };

    /* -------------------------------------------------------------------------- lifecycle */

    @Override
    protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        SharedPreferences store = getSharedPreferences(PREFERENCES, MODE_PRIVATE);
        settings = new Settings(store, isDark(getResources().getConfiguration()));
        audio = new AudioEngine(this, stopFromOutside);
        metronome = new Metronome(settings, audio, texts());
        MetronomePlaybackService.setStopRequestListener(stopFromOutside);
        SystemWindow.prepare(this);
        if (LegacySettings.mayExist(this, store)) {
            LegacySettings.takeOver(this, store, this::showLegacySettings);
        } else {
            showScreen();
        }
    }

    private Texts texts() {
        return new Texts(this, Texts.resolve(settings.language, systemLocales()));
    }

    private void showLegacySettings() {
        if (isDestroyed()) return;
        settings.load();
        metronome.setTexts(texts());
        metronome.reloadSettings();
        showScreen();
    }

    private void showScreen() {
        audio.prepareSounds(settings.classic, settings.digitalMode, settings.lcd);
        densityDpi = getResources().getConfiguration().densityDpi;
        metronome.removeListeners();
        metronome.addListener(this);
        AppScreen former = screen;
        screen = new AppScreen(this, metronome, this);
        if (former != null) screen.restore(former.state());
        setContentView(screen);
        onScreenChanged();
        SystemWindow.requestHighestRefreshRate(this);
    }

    private static boolean isDark(Configuration configuration) {
        return (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    /** The languages in the order of the user. The configuration puts one first that the app has resources for. */
    private static List<Locale> systemLocales() {
        LocaleList system = LocaleList.getDefault();
        List<Locale> locales = new ArrayList<>();
        for (int i = 0; i < system.size(); i++) locales.add(system.get(i));
        return locales;
    }

    @Override
    protected void onStart() {
        super.onStart();
        audio.setInBackground(false);
        if (testInterrupted) metronome.sync.toggleTest();
        testInterrupted = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        SystemWindow.requestHighestRefreshRate(this);
    }

    /** With background play the metronome goes on, and a test is resumed later. Without it both of them end. */
    @Override
    protected void onStop() {
        testInterrupted = settings.backgroundPlay && metronome.sync.isTesting();
        if (!settings.backgroundPlay || testInterrupted) metronome.stopAtOnce();
        audio.setInBackground(true);
        settings.flush();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        metronome.stopAtOnce();
        MetronomePlaybackService.clearStopRequestListener(stopFromOutside);
        audio.release();
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        metronome.setSystemDark(isDark(configuration));
        // All sizes depend on the density. It changes e.g. between the two displays of a foldable.
        if (screen != null && configuration.densityDpi != densityDpi) showScreen();
    }

    /* --------------------------------------------------------------------------- playback */

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.PLAYBACK) != 0) {
            keepScreenOn(metronome.isSounding());
            watchHeadphones(metronome.isPlaying());
        }
        if ((what & SHOWN_IN_NOTIFICATION) != 0) updateNotification();
    }

    private void updateNotification() {
        if (metronome.isPlaying() && settings.backgroundPlay) {
            MetronomePlaybackService.startOrUpdate(this, metronome.bpm(), metronome.modelNumber(),
                metronome.texts().language);
        } else {
            MetronomePlaybackService.stopIfRunning();
        }
    }

    private void keepScreenOn(boolean on) {
        int flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        boolean isOn = (getWindow().getAttributes().flags & flag) != 0;
        if (on != isOn) getWindow().setFlags(on ? flag : 0, flag);
    }

    /** Unplugging the headphones stops the metronome, but not a test. */
    private void watchHeadphones(boolean watch) {
        if (watch == watchingHeadphones) return;
        watchingHeadphones = watch;
        if (watch) registerReceiver(unplugReceiver, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        else unregisterReceiver(unplugReceiver);
    }

    /* ----------------------------------------------------------------------------- screen */

    @Override
    public void copyToClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Email address", text));
    }

    @Override
    public void onScreenChanged() {
        if (screen == null) return;
        SystemWindow.setLightBackground(this, screen.isLight());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Registered only while needed, so that the system can preview leaving the app.
            if (screen.canGoBack() && backCallback == null) {
                backCallback = Api33.interceptBack(this, () -> screen.goBack());
            } else if (!screen.canGoBack() && backCallback != null) {
                Api33.releaseBack(this, backCallback);
                backCallback = null;
            }
        }
    }

    /** Used up to Android 12. Later versions call back instead. */
    @SuppressLint("GestureBackNavigation")
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (screen != null && screen.canGoBack()) screen.goBack();
        else super.onBackPressed();
    }

    /** Keys of an attached keyboard. */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        boolean combined = event.isCtrlPressed() || event.isAltPressed() || event.isMetaPressed();
        boolean used = screen != null && !combined && screen.onKey(keyCode, event.getRepeatCount() == 0);
        return used || super.onKeyDown(keyCode, event);
    }

    @TargetApi(Build.VERSION_CODES.TIRAMISU)
    private static final class Api33 {
        static Object interceptBack(Activity activity, Runnable action) {
            OnBackInvokedCallback callback = action::run;
            activity.getOnBackInvokedDispatcher()
                .registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            return callback;
        }

        static void releaseBack(Activity activity, Object callback) {
            activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((OnBackInvokedCallback) callback);
        }
    }
}
