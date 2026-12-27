package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.graphics.FrameLoop;
import com.model90.metronome.touch.OutsideTap;

import java.util.ArrayList;
import java.util.Arrays;

/** The window with the digital Model 100: the console in the studio, and the way back to the mechanical models. */
@SuppressLint("ViewConstructor")
final class DigitalScreen extends ModelScreen implements Metronome.Listener {

    /** How opaque the settings are over dark backgrounds. */
    private static final double SETTINGS_OPACITY = 0.97;
    private static final String BEATS_OPEN = "beatsOpen";
    private static final String RHYTHMS_OPEN = "rhythmsOpen";
    /** Changes of the console that can be noticed through the settings. */
    private static final int SHINING_THROUGH = Metronome.LOOK | Metronome.OPTIONS | Metronome.BEATS
        | Metronome.PLAYBACK;

    private final Settings settings;
    private final FrameLoop frames = new FrameLoop(this, this::onFrame);
    private final ConsoleOverlay overlay;
    private final ScaledPanel overlayView;
    private final ReturnBar returnBar;
    private final DigitalSettingsPanel settingsPanel;
    private final ConsolePicture consolePicture = new ConsolePicture();
    private Console console;
    private ScaledPanel consoleView;
    private ConsoleLook look;
    /** Place of the console in the window, and the conditions it has been found for. */
    private ConsoleFit fit;
    private float[] fittedFor;
    private final Runnable blurring = this::blurBehindButtons;
    private boolean blurRequested;

    private final Runnable closing = this::closePopover;
    private final OutsideTap besidePopover;
    private final OutsideTap besideSettings;
    private final Console.Actions actions = new Console.Actions() {
        @Override
        public void toggleBeats() {
            boolean isOpen = overlay.popover() instanceof ChoicePopover.Beats;
            open(isOpen ? null : newBeatsPopover());
            metronome.digital.click(3000, 0.12);
        }

        @Override
        public void closeBeats() {
            if (overlay.popover() instanceof ChoicePopover.Beats) closePopover();
        }

        @Override
        public void toggleRhythms() {
            boolean isOpen = overlay.popover() instanceof ChoicePopover.Rhythms;
            open(isOpen ? null : newRhythmsPopover());
            metronome.digital.click(3000, 0.12);
        }

        @Override
        public void toggleSettings() {
            metronome.digital.click(2950, 0.14);
            setSettingsOpen(!settingsPanel.isOpen());
        }
    };

    DigitalScreen(Context context, Metronome metronome, Dialogs dialogs, Runnable onChanged) {
        super(context, metronome, dialogs, onChanged);
        settings = metronome.settings;
        overlay = new ConsoleOverlay(context, metronome);
        overlayView = new ScaledPanel(overlay);
        returnBar = new ReturnBar(context, metronome);
        settingsPanel = new DigitalSettingsPanel(context, metronome, dialogs, () -> setSettingsOpen(false));
        besidePopover = new OutsideTap(context, closing);
        besideSettings = new OutsideTap(context, () -> setSettingsOpen(false));
        addView(overlayView);
        addView(returnBar);
        addView(settingsPanel);
        metronome.addListener(this);
        updateLook();
        overlay.showBeat(metronome.shownBeat());
    }

    /* ------------------------------------------------------------------------- appearance */

    private void updateLook() {
        double formerCorner = look != null ? look.cornerRadius() : 0;
        look = new ConsoleLook(settings, density);
        boolean replaced = console != null && console.lcd != settings.lcd;
        if (console == null || replaced) createConsole();
        console.setLook(look);
        console.setSettingsOpen(settingsPanel.isOpen());
        if (replaced) console.morphFrom(formerCorner);
        overlay.setConsole(console, look);
        returnBar.setLook(look);
        settingsPanel.setLook(new PanelLook(isLight(), density, SETTINGS_OPACITY));
        setStudio(settings.background());
        requestLayout();
        notifyChanged();
    }

    /** The two models have different controls, so each gets a console of its own. */
    private void createConsole() {
        if (consoleView != null) removeView(consoleView);
        console = new Console(getContext(), metronome, dialogs, actions);
        consoleView = new ScaledPanel(console).keepAsTexture();
        addView(consoleView, indexOfChild(overlayView));
        describePopover();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LOOK) != 0) updateLook();
        if ((what & (Metronome.SIZE | Metronome.OPTIONS | Metronome.LANGUAGE)) != 0) {
            returnBar.update();
            requestLayout();
        }
        console.update(what);
        if ((what & (Metronome.BEATS | Metronome.LANGUAGE)) != 0) overlay.update();
        if ((what & Metronome.PLAYBACK) != 0) {
            overlay.showPlayback();
            frames.start();
        }
        if (settingsPanel.isOpen() && (what & SHINING_THROUGH) != 0) renewBackdrop();
    }

    /** Lets the settings show the console behind them as it is now. */
    private void renewBackdrop() {
        consolePicture.forget();
        settingsPanel.renewBackdrop();
    }

    @Override
    boolean isLight() {
        return settings.background().isLight();
    }

    /* ----------------------------------------------------------------------------- motion */

    @Override
    public void onBeat(Beat beat) {
        overlay.showBeat(beat);
    }

    private boolean onFrame(long shownAt) {
        metronome.advanceLamps(shownAt);
        int level = metronome.digital.lampLevelAt(shownAt);
        overlay.showLamps(level);
        if (metronome.sync.isActive() && metronome.isPlaying()) return level != BeatPattern.MUTED;
        overlay.showSwing(metronome.digital.swingAt(shownAt));
        return metronome.isPlaying();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        frames.start();
    }

    /* ------------------------------------------------------------- popovers and settings */

    private ChoicePopover newBeatsPopover() {
        return new ChoicePopover.Beats(getContext(), metronome, look, closing);
    }

    private ChoicePopover newRhythmsPopover() {
        return new ChoicePopover.Rhythms(getContext(), metronome, look, closing);
    }

    private void open(ChoicePopover popover) {
        if (popover != null && settingsPanel.isOpen()) setSettingsOpen(false);
        showPopover(popover);
        notifyChanged();
    }

    private void showPopover(ChoicePopover popover) {
        overlay.show(popover);
        describePopover();
    }

    /** Tells screen readers which popover is open. */
    private void describePopover() {
        console.beats().number().setExpanded(overlay.popover() instanceof ChoicePopover.Beats);
        console.rhythms().window().setExpanded(overlay.popover() instanceof ChoicePopover.Rhythms);
    }

    private void closePopover() {
        open(null);
    }

    /** The button that opens and closes a popover. */
    private View openerOf(ChoicePopover popover) {
        return popover instanceof ChoicePopover.Beats ? console.beats().number() : console.rhythms().window();
    }

    /** Opens or closes the settings panel. */
    private void setSettingsOpen(boolean open) {
        if (open) showPopover(null);
        boolean hadFocus = settingsPanel.hasFocus();
        settingsPanel.setOpen(open);
        if (open) renewBackdrop();
        console.setSettingsOpen(open);
        if (!open && hadFocus) console.settingsKey().requestFocus();
        notifyChanged();
    }

    @Override
    boolean canGoBack() {
        return overlay.popover() != null || settingsPanel.isOpen();
    }

    @Override
    void goBack() {
        if (overlay.popover() != null) closePopover();
        else if (settingsPanel.isOpen() && !settingsPanel.leaveAdvancedPage()) setSettingsOpen(false);
    }

    @Override
    void saveState(Bundle state) {
        settingsPanel.saveState(state);
        state.putBoolean(BEATS_OPEN, overlay.popover() instanceof ChoicePopover.Beats);
        state.putBoolean(RHYTHMS_OPEN, overlay.popover() instanceof ChoicePopover.Rhythms);
    }

    @Override
    void restoreState(Bundle state) {
        if (SettingsPanel.wasOpen(state)) setSettingsOpen(true);
        settingsPanel.restoreState(state);
        if (state.getBoolean(BEATS_OPEN)) open(newBeatsPopover());
        if (state.getBoolean(RHYTHMS_OPEN)) open(newRhythmsPopover());
    }

    /** A tap next to an open popover or panel closes it, whatever else it does. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            ChoicePopover popover = overlay.popover();
            if (popover != null) besidePopover.begin(this, event, popover, openerOf(popover));
            if (settingsPanel.isOpen()) besideSettings.begin(this, event, settingsPanel, console.settingsKey());
        }
        boolean used = super.dispatchTouchEvent(event);
        besidePopover.follow(event);
        besideSettings.follow(event);
        return used;
    }

    @Override
    void onKeyPress(View button) {
        ChoicePopover popover = overlay.popover();
        if (popover != null && button != openerOf(popover) && !isPartOf(popover, button)) closePopover();
        boolean besidePanel = button != console.settingsKey() && !isPartOf(settingsPanel, button);
        if (settingsPanel.isOpen() && besidePanel) setSettingsOpen(false);
    }

    /** Keys go from the beats down the console. An open popover follows the button that has opened it. */
    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if (getDescendantFocusability() == FOCUS_BLOCK_DESCENDANTS) return;
        returnBar.addFocusables(views, direction, focusableMode);
        overlay.addBeats(views, direction, focusableMode);
        console.addFocusables(views, direction, focusableMode);
        ChoicePopover popover = overlay.popover();
        if (popover != null) {
            ArrayList<View> choices = popover.getFocusables(direction);
            views.addAll(views.indexOf(openerOf(popover)) + 1, choices);
        }
        if (settingsPanel.isOpen()) settingsPanel.addFocusables(views, direction, focusableMode);
    }

    /** Screen readers, too, find the choices of an open popover behind the button that has opened it. */
    @Override
    public void addChildrenForAccessibility(ArrayList<View> children) {
        super.addChildrenForAccessibility(children);
        ChoicePopover popover = overlay.popover();
        if (popover == null) return;
        ArrayList<View> choices = new ArrayList<>();
        popover.addChildrenForAccessibility(choices);
        if (children.removeAll(choices)) children.addAll(children.indexOf(openerOf(popover)) + 1, choices);
    }

    /** Sliders claim the whole touch for themselves; even tapping them leaves everything open. */
    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallow) {
        if (disallow) {
            besidePopover.giveUp();
            besideSettings.giveUp();
        }
        super.requestDisallowInterceptTouchEvent(disallow);
    }

    /** Taps next to the console count, too. */
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return true;
    }

    @Override
    boolean onKey(int keyCode, boolean first) {
        boolean always = keyCode == KeyEvent.KEYCODE_ESCAPE || keyCode == KeyEvent.KEYCODE_SPACE;
        // While the settings are open, all other keys are for moving through them.
        if (settingsPanel.isOpen() && !always) return settingsPanel.onKey(keyCode);
        switch (keyCode) {
            case KeyEvent.KEYCODE_ESCAPE:
                boolean closes = canGoBack();
                goBack();
                return closes;
            case KeyEvent.KEYCODE_SPACE:
                if (first) metronome.togglePlay();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                metronome.digital.stepBpm(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
                metronome.digital.stepBpm(-1);
                return true;
            case KeyEvent.KEYCODE_T:
                if (first) metronome.tapTempo();
                return true;
            case KeyEvent.KEYCODE_B:
                if (first) metronome.digital.advanceBeats();
                return true;
            case KeyEvent.KEYCODE_R:
                if (first) metronome.digital.stepRhythm(1);
                return true;
            case KeyEvent.KEYCODE_M:
                if (first) metronome.toggleMute();
                return true;
            default:
                return false;
        }
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) return;
        float barTop = safeTop + px(ConsoleFit.BUTTONS_TOP);
        float barRight = width - safeRight - px(ConsoleFit.BUTTONS_RIGHT);
        returnBar.setRoom(barRight);
        fitConsole(width, height);
        returnBar.setSideBySide(fit.buttonsSideBySide);
        returnBar.placeInWindow(0, barTop, barRight, px(2 * ConsoleFit.BUTTON_HEIGHT + ConsoleFit.BUTTON_GAP));

        float consoleWidth = fit.lying ? Console.WIDTH_LYING : Console.WIDTH;
        float consoleHeight = fit.lying ? Console.HEIGHT_LYING : Console.HEIGHT;
        float scale = Math.round(fit.scale * 10000) / 10000f;
        int left = (int) Math.round((fit.centreX - consoleWidth * fit.scale / 2) * density);
        int top = (int) Math.round((fit.centreY - consoleHeight * fit.scale / 2) * density);
        for (ScaledPanel panel : new ScaledPanel[]{consoleView, overlayView}) {
            panel.place(left, top, px(consoleWidth), px(consoleHeight), scale);
        }
        blurBehindButtons();
        if (settingsPanel.isOpen()) settingsPanel.placeOn(this);
    }

    /**
     * Finds the place for the console anew if the window, the chosen size or the buttons in the corner have changed.
     * Another model alone does not count: it takes the place of the former one as it is, although its corners differ.
     */
    private void fitConsole(float width, float height) {
        float[] conditions = {width, height, safeLeft, safeTop, safeRight, safeBottom, settings.digitalSizePercent,
            returnBar.returnWidth(false), returnBar.keepWidth(false)};
        if (Arrays.equals(conditions, fittedFor)) return;
        fittedFor = conditions;
        fit = new ConsoleFit(dp(width), dp(height), dp(safeLeft), dp(safeTop), dp(safeRight), dp(safeBottom),
            look.assumedCornerRadius(), settings.digitalSizePercent, returnBar);
    }

    private double dp(float pixels) {
        return pixels / (double) density;
    }

    /* --------------------------------------------------------------------------- painting */

    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (child == consoleView) drawConsoleShadow(canvas);
        if (child == settingsPanel && settingsPanel.isOpen()) {
            settingsPanel.drawBehind(canvas, this::drawBehindSettings);
        }
        return super.drawChild(canvas, child, drawingTime);
    }

    /** The console casts its shadow onto the background. */
    private void drawConsoleShadow(Canvas canvas) {
        canvas.save();
        consoleView.applyTo(canvas);
        console.drawShadow(canvas);
        canvas.restore();
    }

    /** Whatever changes below one of the buttons is blurred again. */
    @Override
    public void onDescendantInvalidated(View child, View target) {
        super.onDescendantInvalidated(child, target);
        boolean isBehind = child != returnBar && child != settingsPanel;
        if (!isBehind || blurRequested || !returnBar.blurs(target)) return;
        blurRequested = true;
        postOnAnimation(blurring);
    }

    /** An enlarged console can reach below the buttons in the corner. */
    private void blurBehindButtons() {
        blurRequested = false;
        RectF area = new RectF(consoleView.getLeft(), consoleView.getTop(), consoleView.getRight(),
            consoleView.getBottom());
        returnBar.renewBackdrop(area, canvas -> {
            drawStudio(canvas);
            drawConsoleShadow(canvas);
            canvas.translate(consoleView.getLeft(), consoleView.getTop());
            consoleView.draw(canvas);
            overlayView.draw(canvas);
        });
    }

    /** Everything that shines through the settings. */
    private void drawBehindSettings(Canvas canvas) {
        drawStudio(canvas);
        canvas.save();
        consoleView.applyTo(canvas);
        consolePicture.draw(canvas, console, overlay);
        canvas.restore();
        canvas.translate(returnBar.getLeft(), returnBar.getTop());
        returnBar.draw(canvas);
    }
}
