package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;
import static com.model90.metronome.graphics.Colors.fade;
import static com.model90.metronome.graphics.Colors.hex;
import static com.model90.metronome.graphics.Colors.hexes;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.graphics.Colors.white;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import com.model90.metronome.Settings.Background;

/** The studio backdrop: light falling onto a wall, with a soft glow behind the metronome and a darker foot. */
final class StudioBackground extends Drawable {

    private final int[] wallColors;
    /** Height at which the wall is lightest, as a share of the whole height. */
    private final float lightestY;
    /** Where the second color of the wall is, from 0 in the light to 1 in the farthest corner. */
    private final float middle;
    private final int glowColor;
    private final int footColor;
    private final Paint wall = paint();
    private final Paint foot = paint();
    private final Paint glow = paint();

    private StudioBackground(String wallColors, float lightestY, float middle, double glowOpacity, int footColor) {
        this.wallColors = hexes(wallColors);
        this.lightestY = lightestY;
        this.middle = middle;
        glowColor = white(glowOpacity);
        this.footColor = footColor;
    }

    static StudioBackground of(Background background) {
        switch (background) {
            case DARK: return new StudioBackground("252830 14161b 0b0c0f", 0.28f, 0.55f, 0.035, black(0.48));
            case MID_DARK: return new StudioBackground("525965 3b414b 292e36", 0.26f, 0.58f, 0.065, black(0.34));
            case MID_LIGHT:
                return new StudioBackground("b9c1cd 9da6b4 828c9b", 0.26f, 0.58f, 0.22, rgba(28, 36, 48, 0.18));
            default: return new StudioBackground("f0f2f5 d8dce2 bcc3cc", 0.28f, 0.58f, 0.24, rgba(54, 64, 81, 0.12));
        }
    }

    /** One color that stands for the whole studio. */
    static int plainColor(Background background) {
        switch (background) {
            case DARK: return hex("0b0c0f");
            case MID_DARK: return hex("3b414b");
            case MID_LIGHT: return hex("9da6b4");
            default: return hex("d8dce2");
        }
    }

    private static Paint paint() {
        return new Paint(Paint.DITHER_FLAG);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        float width = bounds.width();
        float height = bounds.height();
        if (width <= 0 || height <= 0) return;
        float centreY = height * lightestY;
        float farthest = (float) Math.hypot(width / 2, height - centreY);
        wall.setShader(new RadialGradient(width / 2, centreY, farthest, wallColors,
            new float[]{0, middle, 1}, Shader.TileMode.CLAMP));
        foot.setShader(new LinearGradient(0, height * 0.72f, 0, height,
            fade(footColor, 0), footColor, Shader.TileMode.CLAMP));
        RadialGradient light = new RadialGradient(0, 0, 0.70f, glowColor, fade(glowColor, 0), Shader.TileMode.CLAMP);
        Matrix ellipse = new Matrix();
        ellipse.setScale(width * 0.65f, height * 0.42f);
        ellipse.postTranslate(width / 2, height * 0.45f);
        light.setLocalMatrix(ellipse);
        glow.setShader(light);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        canvas.drawRect(bounds, wall);
        canvas.drawRect(bounds, foot);
        canvas.drawRect(bounds, glow);
    }

    @Override
    public void setAlpha(int alpha) {
        // Always opaque
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        // Not supported
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
