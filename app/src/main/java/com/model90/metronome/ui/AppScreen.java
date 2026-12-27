package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.view.DisplayCutout;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import com.model90.metronome.Metronome;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.touch.TouchAid;

/** Everything the app shows: the screen of the current model, and the dialog that is open on top of it. */
@SuppressLint("ViewConstructor")
public final class AppScreen extends ViewGroup implements Metronome.Listener, Dialogs {

    /** What the screen needs from the activity. */
    public interface Host {
        /** The background has become light or dark, or the back key has something to do or not any more. */
        void onScreenChanged();

        void copyToClipboard(String text);
    }

    private enum DialogKind { LANGUAGES, HELP, ABOUT, AUDIO_SYNC, RESET }

    private static final String DIALOG = "dialog";
    private static final String DIALOG_STATES = "dialogStates";

    private final Metronome metronome;
    private final Host host;
    private final TouchAid touchAid;
    private ModelScreen model;
    /** The open dialog with its shade, or null. */
    private DialogLayer dialogLayer;
    private DialogKind dialogKind;
    /** What the user has scrolled to and switched on in each dialog, under its name. It is kept until the app ends. */
    private final Bundle dialogStates = new Bundle();
    /** Where the keys went before the dialog opened, if they are in use. */
    private View formerFocus;
    private int safeLeft;
    private int safeTop;
    private int safeRight;
    private int safeBottom;

    public AppScreen(Context context, Metronome metronome, Host host) {
        super(context);
        this.metronome = metronome;
        this.host = host;
        touchAid = new TouchAid(context);

        // Holding the focus itself, the screen lets keys act on the metronome rather than on the first button.
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
        requestFocus();
        // Screen readers would take a view with the focus for a single item and read everything on it at once.
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        // The language of the app decides on the direction, not that of the system. Mirrored rows set it themselves.
        setLayoutDirection(LAYOUT_DIRECTION_LTR);

        TextStyle.setLanguage(metronome.texts().language);
        metronome.addListener(this); // Before the models, which measure their texts when the language changes.
        showModel();
    }

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LANGUAGE) != 0) TextStyle.setLanguage(metronome.texts().language);
        if ((what & Metronome.MODE) != 0) showModel();
        if ((what & Metronome.LOOK) != 0 && dialogLayer != null) renewDialog();
    }

    private void showModel() {
        if (model != null) {
            stopListening(model);
            removeView(model);
        }
        model = metronome.settings.digitalMode
            ? new DigitalScreen(getContext(), metronome, this, host::onScreenChanged)
            : new MechanicalScreen(getContext(), metronome, this, host::onScreenChanged);
        model.setSafeArea(safeLeft, safeTop, safeRight, safeBottom);
        addView(model, 0);
        host.onScreenChanged();
    }

    /** Lets go of a view and everything on it that listens to the metronome. */
    private void stopListening(View view) {
        if (view instanceof Metronome.Listener) metronome.removeListener((Metronome.Listener) view);
        if (!(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) stopListening(group.getChildAt(i));
    }

    /** Whether the background is light, so that the system bars need dark symbols. */
    public boolean isLight() {
        return model != null && model.isLight();
    }

    /** Whether the back key would change something on the screen instead of leaving the app. */
    public boolean canGoBack() {
        return dialogLayer != null || model != null && model.canGoBack();
    }

    public void goBack() {
        if (dialogLayer != null) dialogLayer.dialog().goBack();
        else model.goBack();
    }

    /** Notes what is open or hidden, for a screen that will take the place of this one. */
    public Bundle state() {
        Bundle state = new Bundle();
        model.saveState(state);
        if (dialogLayer != null) {
            noteDialogState();
            state.putString(DIALOG, dialogKind.name());
        }
        state.putBundle(DIALOG_STATES, dialogStates);
        return state;
    }

    public void restore(Bundle state) {
        model.restoreState(state);
        dialogStates.putAll(state.getBundle(DIALOG_STATES));
        if (state.containsKey(DIALOG)) show(DialogKind.valueOf(state.getString(DIALOG)));
    }

    /** A key of an attached keyboard. */
    public boolean onKey(int keyCode, boolean first) {
        if (dialogLayer == null) return model.onKey(keyCode, first);
        if (keyCode != KeyEvent.KEYCODE_ESCAPE) return dialogLayer.dialog().onKey(keyCode, first);
        if (first) goBack();
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        KeyboardFocus.onKey(event.getKeyCode());
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) takeFocus(event);
        return touchAid.dispatch(this, event, super::dispatchTouchEvent);
    }

    /**
     * Takes the focus from the control that the keyboard has reached and from text that is selected, unless that
     * text is touched itself. The handles and the menu of the selection have their own windows.
     */
    private void takeFocus(MotionEvent down) {
        KeyboardFocus.onPress();
        View focus = findFocus();
        Rect area = new Rect();
        boolean onSelection = focus instanceof SelectableText && focus.getGlobalVisibleRect(area)
            && area.contains((int) down.getX(), (int) down.getY());
        if (!onSelection) requestFocus();
    }

    /* ---------------------------------------------------------------------------- dialogs */

    @Override
    public void openLanguages() {
        open(DialogKind.LANGUAGES);
    }

    @Override
    public void openHelp() {
        open(DialogKind.HELP);
    }

    @Override
    public void openAbout() {
        open(DialogKind.ABOUT);
    }

    @Override
    public void openAudioSync() {
        metronome.click(3050, 0.15);
        open(DialogKind.AUDIO_SYNC);
    }

    @Override
    public void confirmReset() {
        open(DialogKind.RESET);
    }

    private DialogPanel create(DialogKind kind) {
        DialogLook look = new DialogLook(metronome.settings, getResources().getDisplayMetrics().density);
        switch (kind) {
            case LANGUAGES: return new LanguageDialog(getContext(), metronome, look, this::closeDialog);
            case ABOUT: return new AboutDialog(getContext(), metronome, look, host::copyToClipboard, this::closeDialog);
            case AUDIO_SYNC: return new SyncDialog(getContext(), metronome, look, this::closeDialog);
            case RESET: return new ResetDialog(getContext(), metronome, look, this::closeDialog);
            default: return new HelpDialog(getContext(), metronome, look, this::closeDialog);
        }
    }

    private void open(DialogKind kind) {
        if (dialogLayer != null) return;
        formerFocus = isInTouchMode() ? null : findFocus();
        show(kind);
        dialogLayer.dialog().onOpen();
    }

    private void show(DialogKind kind) {
        dialogKind = kind;
        DialogPanel dialog = create(kind);
        Bundle state = dialogStates.getBundle(kind.name());
        if (state != null) dialog.restoreState(state);
        metronome.addListener(dialog);
        dialogLayer = new DialogLayer(getContext(), dialog, canvas -> drawChild(canvas, model, getDrawingTime()));
        dialogLayer.setCoveredHeight(safeTop + safeBottom);
        addView(dialogLayer);
        setReachable(model, false);
        requestFocus();
        KeyboardFocus.moveTo(dialog.closeButton());
        host.onScreenChanged();
    }

    private void closeDialog() {
        if (dialogLayer == null) return;
        dialogLayer.dialog().onClose();
        noteDialogState();
        removeDialog();
        setReachable(model, true);
        if (formerFocus != null) formerFocus.requestFocus();
        formerFocus = null;
        host.onScreenChanged();
    }

    private void removeDialog() {
        stopListening(dialogLayer);
        removeView(dialogLayer);
        dialogLayer = null;
    }

    private void noteDialogState() {
        Bundle state = new Bundle();
        dialogLayer.dialog().saveState(state);
        dialogStates.putBundle(dialogKind.name(), state);
    }

    /** Replaces the open dialog by the same one in another look. */
    private void renewDialog() {
        noteDialogState();
        removeDialog();
        show(dialogKind);
    }

    /** Lets keys and screen readers reach a view or keeps them away from it. */
    private static void setReachable(ViewGroup view, boolean reachable) {
        view.setDescendantFocusability(reachable ? FOCUS_BEFORE_DESCENDANTS : FOCUS_BLOCK_DESCENDANTS);
        view.setImportantForAccessibility(reachable
            ? IMPORTANT_FOR_ACCESSIBILITY_AUTO : IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.measure(MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.EXACTLY));
            child.layout(0, 0, getWidth(), getHeight());
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        Rect covered;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            covered = Api30.covered(insets);
        } else {
            covered = new Rect(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Api28.addCutout(covered, insets);
        }
        setSafeArea(covered.left, covered.top, covered.right, covered.bottom);
        return insets;
    }

    /** Sets which parts of the window are covered by system bars or the camera, in pixels. */
    public void setSafeArea(int left, int top, int right, int bottom) {
        safeLeft = left;
        safeTop = top;
        safeRight = right;
        safeBottom = bottom;
        model.setSafeArea(left, top, right, bottom);
        if (dialogLayer != null) dialogLayer.setCoveredHeight(top + bottom);
    }

    @TargetApi(Build.VERSION_CODES.P)
    private static final class Api28 {
        static void addCutout(Rect covered, WindowInsets insets) {
            DisplayCutout cutout = insets.getDisplayCutout();
            if (cutout == null) return;
            covered.left = Math.max(covered.left, cutout.getSafeInsetLeft());
            covered.top = Math.max(covered.top, cutout.getSafeInsetTop());
            covered.right = Math.max(covered.right, cutout.getSafeInsetRight());
            covered.bottom = Math.max(covered.bottom, cutout.getSafeInsetBottom());
        }
    }

    @TargetApi(Build.VERSION_CODES.R)
    private static final class Api30 {
        static Rect covered(WindowInsets insets) {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            return new Rect(bars.left, bars.top, bars.right, bars.bottom);
        }
    }
}
