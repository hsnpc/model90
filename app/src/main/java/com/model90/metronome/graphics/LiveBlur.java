package com.model90.metronome.graphics;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;

/**
 * Blurs what lies behind a translucent surface, as frosted glass does. The graphics hardware does that anew for every
 * frame, so that the picture follows whatever moves there. Before Android 12 there is only a plain color.
 */
public final class LiveBlur {

    private final float corner;
    private final float blur;
    private final int substitute;
    private final Path outline = new Path();
    /** Only from Android 12 on, null before. */
    private final Object blurred;

    /**
     * @param corner     radius of the corners of the surface in pixels
     * @param blur       standard deviation in pixels
     * @param substitute color for versions of Android that cannot blur
     */
    public LiveBlur(float corner, float blur, int substitute) {
        this.corner = corner;
        this.blur = blur;
        this.substitute = substitute;
        blurred = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? Api31.createNode() : null;
    }

    /**
     * Fills the area of a surface with what shines through it.
     *
     * @param behind paints everything behind the surface, in the coordinates of the window
     */
    public void draw(Canvas canvas, RectF surface, Painter behind) {
        canvas.save();
        outline.rewind();
        outline.addRoundRect(surface, corner, corner, Path.Direction.CW);
        canvas.clipPath(outline);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && canvas.isHardwareAccelerated()) {
            Api31.draw(canvas, blurred, surface, blur, behind);
        } else {
            canvas.drawColor(substitute);
        }
        canvas.restore();
    }

    @TargetApi(Build.VERSION_CODES.S)
    private static final class Api31 {
        static Object createNode() {
            return new RenderNode("Blurred backdrop");
        }

        static void draw(Canvas canvas, Object blurred, RectF surface, float blur, Painter behind) {
            RenderNode node = (RenderNode) blurred;
            float radius = Blur.radius(blur);
            node.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.MIRROR));
            node.setPosition((int) surface.left, (int) surface.top, (int) surface.right, (int) surface.bottom);
            Canvas picture = node.beginRecording();
            picture.translate(-surface.left, -surface.top);
            behind.paint(picture);
            node.endRecording();
            canvas.drawRenderNode(node);
        }
    }
}
