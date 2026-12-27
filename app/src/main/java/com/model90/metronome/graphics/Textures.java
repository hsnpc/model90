package com.model90.metronome.graphics;

import android.os.Build;
import android.view.View;

/** Views that keep their finished picture, so that motion elsewhere does not cause repainting. */
public final class Textures {

    private Textures() {
    }

    /**
     * Whether the graphics hardware draws well. Up to Android 8.1 paths and letters get blurred if they are enlarged or
     * made smaller. The processor draws them well, and only when the picture changes.
     */
    public static boolean areSharp() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P;
    }

    /** Keeps the picture of a view as a texture. No such view may have more pixels than the display. */
    public static void keepPictureOf(View view) {
        view.setLayerType(areSharp() ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_SOFTWARE, null);
    }
}
