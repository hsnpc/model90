package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.graphics.BlurredBackdrop;
import com.model90.metronome.graphics.Painter;

/** Settings of the digital models. The panel stands in front of the console, near the right edge of the window. */
@SuppressLint("ViewConstructor")
final class DigitalSettingsPanel extends SettingsPanel implements Metronome.Listener {

    private static final int SHOWN = Metronome.VOLUME | Metronome.LOOK | Metronome.SIZE | Metronome.OPTIONS
        | Metronome.SYNC | Metronome.BEATS;
    /** From this stage on, everything moves closer together. */
    private static final int FIRST_TIGHT_STAGE = 4;

    // Sizes in dp
    private static final float GREATEST_WIDTH = 338;
    /** Space that stays free on both sides together, and above and below together. */
    private static final float SPACE_AROUND = 24;
    /** Windows of this width have room for the panel beside the middle of the console if they are wider than high. */
    private static final float WIDE_WINDOW = 480;
    private static final float SPACE_RIGHT = 14;
    private static final float SPACE_RIGHT_IN_WIDE_WINDOW = 16;
    private static final float SPACE_BELOW = 12;
    private static final float SCROLL_BAR = 5;
    /** How much the panel blurs what lies behind it. */
    private static final float BLUR = 12;

    private final BlurredBackdrop backdrop = new BlurredBackdrop(px(BLUR));
    private final RectF area = new RectF();
    private boolean backdropOutdated = true;
    private boolean lcd;

    DigitalSettingsPanel(Context context, Metronome metronome, Dialogs dialogs, Runnable onClose) {
        super(context, metronome, dialogs, onClose);
        lcd = metronome.settings.lcd;
        metronome.addListener(this);
    }

    @Override
    SettingsPage createMainPage() {
        return new DigitalMainSettingsPage(getContext(), metronome, FIRST_TIGHT_STAGE);
    }

    @Override
    SettingsPage createAdvancedPage() {
        return new DigitalAdvancedSettingsPage(getContext(), metronome, FIRST_TIGHT_STAGE, dialogs::openAudioSync);
    }

    /** Labels that are too wide for a very narrow window stay cut off. The scroll bar gets its color with the look. */
    @Override
    ScrollArea createArea(SettingsPage page) {
        return super.createArea(page).onlyUpAndDown().withBar(SCROLL_BAR, 0, false);
    }

    @Override
    void onOpenPage(boolean toAdvanced) {
        metronome.digital.click(toAdvanced ? 3100 : 2800, 0.14);
    }

    @Override
    void onReset() {
        metronome.digital.click(2850, 0.16);
        dialogs.confirmReset();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LANGUAGE) != 0) updateTexts();
        if (lcd != metronome.settings.lcd) {
            lcd = metronome.settings.lcd;
            measureAgain();
        }
        if ((what & SHOWN) != 0) update();
    }

    /* --------------------------------------------------------------------------- backdrop */

    /** Has to be called when something has changed that can be seen through the panel. */
    void renewBackdrop() {
        backdropOutdated = true;
        ((View) getParent()).invalidate();
    }

    /** Draws the shadow around the panel, and what lies behind it blurred. */
    void drawBehind(Canvas canvas, Painter behind) {
        drawShadow(canvas);
        area.set(getLeft(), getTop(), getRight(), getBottom());
        if (backdropOutdated) backdrop.update(behind, area);
        backdropOutdated = false;
        backdrop.draw(canvas, area, px(PanelLook.PANEL_RADIUS));
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    float headerPaddingX(int stage) {
        return stage >= FIRST_TIGHT_STAGE ? 10 : 12;
    }

    @Override
    float headerPaddingY(int stage) {
        return stage >= FIRST_TIGHT_STAGE ? 6 : 8;
    }

    /** Takes its place on the screen: in the lower right corner or, in a wide window, halfway up the right edge. */
    void placeOn(ModelScreen screen) {
        float windowWidth = Metrics.roundAsBrowsers(screen.getWidth() / density);
        float windowHeight = Metrics.roundAsBrowsers(screen.getHeight() / density);
        boolean wide = windowWidth > windowHeight && windowWidth >= WIDE_WINDOW;

        float width = px(Math.min(GREATEST_WIDTH, windowWidth - SPACE_AROUND));
        float room = Math.round(windowHeight) - SPACE_AROUND - (screen.safeTop + screen.safeBottom) / density;
        float height = fit(new Metrics(windowWidth, windowHeight), width, Metrics.settingsHeight(room));

        float left = screen.getWidth() - screen.safeRight - px(wide ? SPACE_RIGHT_IN_WIDE_WINDOW : SPACE_RIGHT) - width;
        float middle = (screen.getHeight() + screen.safeTop - screen.safeBottom) / 2f;
        // In the middle, a half pixel would round boxes and letters differently.
        float top = wide ? Math.round(middle - height / 2)
            : screen.getHeight() - screen.safeBottom - px(SPACE_BELOW) - height;
        placeInWindow(left, top, width, height);
        renewBackdrop();
    }
}
