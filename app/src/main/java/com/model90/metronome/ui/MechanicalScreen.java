package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.stage.StageView;
import com.model90.metronome.touch.OutsideTap;

/**
 * The whole window with a mechanical metronome: the studio with the metronome, and the cards with the
 * controls above and below it or, on wide windows, beside it. The cards can be hidden.
 */
@SuppressLint("ViewConstructor")
final class MechanicalScreen extends ModelScreen implements Metronome.Listener {

    private static final String CONTROLS_HIDDEN = "controlsHidden";

    private static final float MAX_WIDTH = 1152;
    private static final float MIN_HEIGHT = 232;
    /** Height that is left between the cards in a window that is too low for them. */
    private static final float SMALLEST_STAGE = 4;
    /** Space between the settings and the control card below them. */
    private static final float SETTINGS_GAP = 8;

    private final StageView stage;
    private final TempoCard tempoCard;
    private final ControlCard controlCard;
    private final TempoHeader tempoHeader;
    private final MechanicalSettingsPanel settingsPanel;
    private final OutsideTap outsideTap;
    private boolean light;
    private boolean controlsHidden;

    // Widths of the tempo card and of the term on it in dp, for which the labels on the cards have been fitted
    private int cardWidth;
    private int termWidth;

    MechanicalScreen(Context context, Metronome metronome, Dialogs dialogs, Runnable onChanged) {
        super(context, metronome, dialogs, onChanged);
        stage = new StageView(context, metronome);
        tempoCard = new TempoCard(context, metronome, dialogs::openLanguages, dialogs::openHelp);
        controlCard = new ControlCard(context, metronome, new ControlCard.Actions() {
            @Override
            public void toggleSettings() {
                setSettingsOpen(!settingsPanel.isOpen());
            }

            @Override
            public void hideControls() {
                setControlsHidden(true);
            }

            @Override
            public void openAbout() {
                dialogs.openAbout();
            }
        });
        tempoHeader = new TempoHeader(context, metronome, () -> setControlsHidden(false));
        tempoHeader.setVisibility(GONE);
        settingsPanel = new MechanicalSettingsPanel(context, metronome, dialogs, () -> setSettingsOpen(false));
        outsideTap = new OutsideTap(context, () -> setSettingsOpen(false));
        addView(stage);
        addView(tempoCard);
        addView(tempoCard.status());
        addView(controlCard);
        addView(tempoHeader);
        addView(settingsPanel);
        metronome.addListener(this);
        updateLook();
    }

    /* ------------------------------------------------------------------------- appearance */

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LOOK) != 0) updateLook();
        if ((what & (Metronome.TEMPO | Metronome.BELL)) != 0) followTempoCard();
    }

    /** All labels are fitted anew when the tempo card or the term on it changes its width. */
    private void followTempoCard() {
        int card = Math.round(tempoCard.getWidth() / density);
        int term = Math.round(tempoCard.status().getWidth() / density);
        if (card == cardWidth && term == termWidth) return;
        cardWidth = card;
        termWidth = term;
        settingsPanel.followCards();
    }

    private void updateLook() {
        CardLook look = new CardLook(metronome.settings, density);
        setStudio(look.theme.background);
        tempoCard.setLook(look);
        controlCard.setLook(look);
        tempoHeader.setLook(look);
        light = look.theme.light;
        settingsPanel.setLook(new PanelLook(light, density));
        requestLayout();
        notifyChanged();
    }

    @Override
    boolean isLight() {
        return light;
    }

    private void setSettingsOpen(boolean open) {
        boolean hadFocus = settingsPanel.hasFocus();
        settingsPanel.setOpen(open);
        controlCard.setSettingsOpen(open);
        if (!open && hadFocus) controlCard.settingsButton().requestFocus();
        notifyChanged();
    }

    private void setControlsHidden(boolean hidden) {
        if (settingsPanel.isOpen()) setSettingsOpen(false);
        controlsHidden = hidden;
        tempoCard.setVisibility(hidden ? GONE : VISIBLE);
        tempoCard.status().setVisibility(hidden ? GONE : VISIBLE);
        controlCard.setVisibility(hidden ? GONE : VISIBLE);
        tempoHeader.setVisibility(hidden ? VISIBLE : GONE);
        KeyboardFocus.moveTo(hidden ? tempoHeader.showButton() : controlCard.hideButton());
        requestLayout();
        notifyChanged();
    }

    @Override
    boolean canGoBack() {
        return settingsPanel.isOpen() || controlsHidden;
    }

    @Override
    void goBack() {
        if (settingsPanel.isOpen()) {
            if (!settingsPanel.leaveAdvancedPage()) setSettingsOpen(false);
        } else if (controlsHidden) {
            setControlsHidden(false);
        }
    }

    @Override
    void saveState(Bundle state) {
        state.putBoolean(CONTROLS_HIDDEN, controlsHidden);
        settingsPanel.saveState(state);
    }

    @Override
    void restoreState(Bundle state) {
        if (state.getBoolean(CONTROLS_HIDDEN)) setControlsHidden(true);
        if (SettingsPanel.wasOpen(state)) setSettingsOpen(true);
        settingsPanel.restoreState(state);
    }

    /** A tap beside the settings closes them, whatever else it does. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (settingsPanel.isOpen() && event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            outsideTap.begin(this, event, settingsPanel, controlCard.settingsButton());
        }
        boolean handled = super.dispatchTouchEvent(event);
        outsideTap.follow(event);
        return handled || outsideTap.isPossible();
    }

    @Override
    void onKeyPress(View button) {
        boolean beside = button != controlCard.settingsButton() && !isPartOf(settingsPanel, button);
        if (settingsPanel.isOpen() && beside) setSettingsOpen(false);
    }

    /** Sliders claim the whole touch for themselves; even tapping them leaves the settings open. */
    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallow) {
        if (disallow) outsideTap.giveUp();
        super.requestDisallowInterceptTouchEvent(disallow);
    }

    @Override
    boolean onKey(int keyCode, boolean first) {
        if (settingsPanel.isOpen() && keyCode != KeyEvent.KEYCODE_SPACE) {
            // All other keys are for moving through the settings.
            if (keyCode != KeyEvent.KEYCODE_ESCAPE) return settingsPanel.onKey(keyCode);
            if (first) goBack();
            return true;
        }
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                metronome.stepBpm(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
                metronome.stepBpm(-1);
                return true;
            case KeyEvent.KEYCODE_SPACE:
                if (first) stage.turnKey();
                return true;
            case KeyEvent.KEYCODE_T:
                if (first) metronome.tapTempo();
                return true;
            case KeyEvent.KEYCODE_B:
                if (first) metronome.advanceBell();
                return true;
            case KeyEvent.KEYCODE_S:
                if (first) metronome.toggleSnap();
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
        float height = controlsHidden ? getHeight() : Math.max(getHeight(), px(MIN_HEIGHT));
        if (width <= 0) return;
        Metrics metrics = new Metrics(width / density, getHeight() / density);

        float studio = Math.min(width, px(MAX_WIDTH) + safeLeft + safeRight);
        float start = (width - studio) / 2 + safeLeft;
        float end = (width + studio) / 2 - safeRight;
        float left = start + px(metrics.paddingX);
        float right = end - px(metrics.paddingX);
        float top = safeTop + px(metrics.paddingY);
        float bottom = height - safeBottom - px(metrics.paddingY);

        if (controlsHidden) {
            float headerWidth = end - start - 2 * px(12);
            tempoHeader.placeInWindow(start + px(12), safeTop + px(8), headerWidth, tempoHeader.fit(metrics));
            stage.setBox(left, top + px(metrics.hiddenTopExtra), right, bottom);
        } else if (metrics.sideBySide) {
            float column = px(metrics.controlColumn((right - left) / density));
            float gap = px(metrics.gapY);
            float tempoHeight = tempoCard.fit(metrics, column);
            float controlHeight = controlCard.fit(metrics, column);
            float cards = tempoHeight + controlHeight + 3 * gap;
            bottom = Math.max(bottom, top + cards); // The metronome gets at least as high as the cards beside it.
            float cardTop = top + (bottom - top - cards) / 2 + gap;
            tempoCard.placeInWindow(right - column, cardTop, column, tempoHeight);
            controlCard.placeInWindow(right - column, cardTop + tempoHeight + gap, column, controlHeight);
            stage.setBox(left, top, right - column - px(metrics.gapX), bottom);
        } else {
            float gap = px(metrics.gapY);
            float tempoHeight = tempoCard.fit(metrics, right - left);
            float controlHeight = controlCard.fit(metrics, right - left);
            float stageTop = top + tempoHeight + gap;
            float stageBottom = Math.max(stageTop + px(SMALLEST_STAGE), bottom - controlHeight - gap);
            tempoCard.placeInWindow(left, top, right - left, tempoHeight);
            controlCard.placeInWindow(left, stageBottom + gap, right - left, controlHeight);
            stage.setBox(left, stageTop, right, stageBottom);
        }
        stage.layout(0, 0, getWidth(), getHeight());
        if (!controlsHidden) followTempoCard();
        if (settingsPanel.isOpen()) placeSettings(metrics, height, end);
    }

    /** The settings stand above the control card or, on wide windows, in the middle of the right edge. */
    private void placeSettings(Metrics metrics, float height, float end) {
        if (metrics.sideBySide) {
            float width = px(metrics.settingsWidth(getWidth() / density));
            int room = metrics.settingsRoom(height / density, safeTop / density, safeBottom / density);
            float panelHeight = settingsPanel.fit(metrics, width, room);
            float middle = (height + safeTop - safeBottom) / 2;
            settingsPanel.placeAround(end - px(metrics.settingsRight) - width, middle, width, panelHeight);
        } else {
            float right = controlCard.windowRight() - controlCard.hairline();
            float cardTop = controlCard.windowTop();
            float width = px(metrics.settingsWidth((controlCard.width() - 2 * controlCard.hairline()) / density));
            int room = metrics.settingsRoomAbove(cardTop / density, safeTop / density);
            float panelHeight = settingsPanel.fit(metrics, width, room);
            float bottom = cardTop + controlCard.hairline() - px(SETTINGS_GAP);
            settingsPanel.placeInWindow(right - width, bottom - panelHeight, width, panelHeight);
        }
    }

    /** The cards cast their shadows onto the metronome. */
    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (child == tempoCard) tempoCard.drawShadow(canvas);
        if (child == controlCard) controlCard.drawShadow(canvas);
        if (child == settingsPanel && settingsPanel.isOpen()) settingsPanel.drawShadow(canvas);
        return super.drawChild(canvas, child, drawingTime);
    }
}
