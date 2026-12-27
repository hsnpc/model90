package com.model90.metronome;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;

/**
 * Takes over the settings of the versions that ran in a web view and kept them in its local storage, which only a web
 * view can read. This happens once, at the first start after the update. If there is no working web view at that
 * moment, the next starts try again.
 */
final class LegacySettings {

    private static final String TAG = "LegacySettings";
    private static final String TAKEN_OVER = "legacySettingsTakenOver";
    private static final String ATTEMPTS = "legacySettingsAttempts";
    private static final int MAX_ATTEMPTS = 3;
    /** Local storage belongs to the address of the page, here to all pages among the files of the app. */
    private static final String PAGE = "file:///android_asset/index.html";
    private static final long TIMEOUT_MS = 6000;

    private final SharedPreferences store;
    private final Runnable whenDone;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WebView webView;
    private boolean finished;

    private LegacySettings(SharedPreferences store, Runnable whenDone) {
        this.store = store;
        this.whenDone = whenDone;
    }

    /** Whether an earlier version has left settings behind that have not been taken over yet. */
    static boolean mayExist(Context context, SharedPreferences store) {
        return !store.contains(TAKEN_OVER) && store.getInt(ATTEMPTS, 0) < MAX_ATTEMPTS
            && new File(context.getDataDir(), "app_webview").isDirectory();
    }

    /** @param whenDone called on the main thread, whether settings were found or not */
    static void takeOver(Context context, SharedPreferences store, Runnable whenDone) {
        new LegacySettings(store, whenDone).read(context);
    }

    @SuppressLint({"ApplySharedPref", "SetJavaScriptEnabled"})
    private void read(Context context) {
        // Written at once, because a broken web view can take the whole app down with it.
        store.edit().putInt(ATTEMPTS, store.getInt(ATTEMPTS, 0) + 1).commit();
        try {
            webView = new WebView(context);
        } catch (RuntimeException e) {
            Log.w(TAG, "There is no web view to read the settings with", e);
            handler.post(this::finish);
            return;
        }
        handler.postDelayed(this::finish, TIMEOUT_MS);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript("JSON.stringify(localStorage)", LegacySettings.this::take);
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                finish();
                return true;
            }
        });
        webView.loadDataWithBaseURL(PAGE, "<!doctype html>", "text/html", "utf-8", null);
    }

    /**
     * Stores the old settings, except for those that the user has changed in this version already.
     *
     * @param result a JSON text that contains the stored values as another JSON text
     */
    private void take(String result) {
        if (finished) return;
        try {
            JSONObject values = new JSONObject(new JSONArray("[" + result + "]").getString(0));
            SharedPreferences.Editor editor = store.edit().putBoolean(TAKEN_OVER, true).remove(ATTEMPTS);
            for (Settings.Group group : Settings.Group.values()) {
                boolean wanted = values.has(group.key) && !store.contains(group.key);
                if (wanted) editor.putString(group.key, values.getString(group.key));
            }
            editor.apply();
        } catch (JSONException e) {
            Log.w(TAG, "The settings of the earlier version cannot be read", e);
        }
        finish();
    }

    private void finish() {
        if (finished) return;
        finished = true;
        handler.removeCallbacksAndMessages(null);
        if (webView != null) webView.destroy();
        whenDone.run();
    }
}
