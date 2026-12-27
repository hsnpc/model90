package com.model90.metronome;

import android.annotation.TargetApi;
import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** Window settings that differ between Android versions. */
final class SystemWindow {

    private SystemWindow() {
    }

    /** Lets the app draw behind transparent system bars and around the camera. */
    @SuppressWarnings("deprecation")
    static void prepare(Activity activity) {
        Window window = activity.getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Api29.removeBarContrast(window);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Api30.useWholeScreen(window);
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Api28.drawAroundCutout(window);
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) Api35.preferSmoothMotion(window);
    }

    /** Dark symbols in the system bars on a light background, and the other way round. */
    @SuppressWarnings("deprecation")
    static void setLightBackground(Activity activity, boolean light) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Api30.setDarkSymbols(activity.getWindow(), light);
            return;
        }
        View decor = activity.getWindow().getDecorView();
        int symbols = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int flags = decor.getSystemUiVisibility();
        decor.setSystemUiVisibility(light ? flags | symbols : flags & ~symbols);
    }

    /** Picks the fastest mode of the display that keeps its resolution. */
    @SuppressWarnings("deprecation")
    static void requestHighestRefreshRate(Activity activity) {
        Display display = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            ? Api30.display(activity) : activity.getWindowManager().getDefaultDisplay();
        if (display == null) return;
        Display.Mode best = display.getMode();
        for (Display.Mode mode : display.getSupportedModes()) {
            boolean sameSize = mode.getPhysicalWidth() == best.getPhysicalWidth()
                && mode.getPhysicalHeight() == best.getPhysicalHeight();
            if (sameSize && mode.getRefreshRate() > best.getRefreshRate()) best = mode;
        }
        Window window = activity.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        if (params.preferredDisplayModeId == best.getModeId()) return;
        params.preferredDisplayModeId = best.getModeId();
        params.preferredRefreshRate = best.getRefreshRate();
        window.setAttributes(params);
    }

    @TargetApi(Build.VERSION_CODES.P)
    private static final class Api28 {
        static void drawAroundCutout(Window window) {
            WindowManager.LayoutParams params = window.getAttributes();
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(params);
        }
    }

    @TargetApi(Build.VERSION_CODES.Q)
    private static final class Api29 {
        static void removeBarContrast(Window window) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
    }

    @TargetApi(Build.VERSION_CODES.R)
    private static final class Api30 {
        static Display display(Activity activity) {
            return activity.getDisplay();
        }

        static void useWholeScreen(Window window) {
            window.setDecorFitsSystemWindows(false);
            WindowManager.LayoutParams params = window.getAttributes();
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            window.setAttributes(params);
        }

        static void setDarkSymbols(Window window, boolean dark) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller == null) return;
            int both = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance(dark ? both : 0, both);
        }
    }

    @TargetApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private static final class Api35 {
        static void preferSmoothMotion(Window window) {
            window.setFrameRatePowerSavingsBalanced(false);
        }
    }
}
