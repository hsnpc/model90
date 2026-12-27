package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.graphics.Colors;
import com.model90.metronome.graphics.Transition;
import com.model90.metronome.touch.OutsideTap;

import java.util.ArrayList;
import java.util.List;

/**
 * Information about the app on three pages: an overview, the version history and the privacy policy.
 *
 * <p>The digital models are hidden here. After a double tap on the overview each further tap counts the number of the
 * model up, until it has become Model 100. A double tap on the history shows the versions for testers.
 */
@SuppressLint("ViewConstructor")
final class AboutDialog extends DialogPanel {

    /** Puts a text on the clipboard. */
    interface Clipboard {
        void copy(String text);
    }

    private enum Page { OVERVIEW, HISTORY, PRIVACY }

    private static final String PAGE = "page";
    private static final String MODEL = "model";

    private static final int MECHANICAL_MODEL = 90;
    private static final int DIGITAL_MODEL = 100;
    private static final int DOUBLE_TAP_MS = 420;
    private static final int FADE_MS = 120;
    /** Up to this width of the window the links stand below each other. */
    private static final float NARROW_WINDOW = 340;

    private final AboutOverview overview;
    private final VersionHistory history;
    private final Stack privacy;
    private final ContactItem contact;
    private final Stack pages;
    private final OutsideTap tap;
    private final Transition titleFade = new Transition(this, FADE_MS);
    private int titleInk;
    private Page page = Page.OVERVIEW;
    /** Number of the model in the title, which the user can count up. */
    private int model = MECHANICAL_MODEL;
    private long lastTap;

    AboutDialog(Context context, Metronome metronome, DialogLook look, Clipboard clipboard, Runnable close) {
        super(context, metronome, look, "Close app information", close);
        boolean digital = metronome.settings.digitalMode;
        overview = new AboutOverview(this,
            digital ? "Hidden quartz digital metronome mode." : "A mechanical-style metronome.",
            () -> openByButton(Page.HISTORY), () -> openByButton(Page.PRIVACY));
        history = new VersionHistory(this);
        contact = new ContactItem(this, 3, 12.5f, privacyLineHeight(), privacyIndent(), () -> {
            clipboard.copy(ContactItem.ADDRESS);
            metronome.click(3300, 0.18);
        });
        privacy = privacyPolicy();
        pages = new Stack(context, 0);
        pages.setSpacing(0, PADDING, PADDING);
        for (Block each : new Block[]{overview, history, privacy}) pages.add(each);
        setContent(pages);
        tap = new OutsideTap(context, this::onTap);
        titleInk = look.title;
        if (digital) overview.showBanner("Digital Mode Active", "Switch to Mechanical", this::switchModels);
        else if (metronome.settings.digitalUnlocked) offerDigitalModels("Digital Metronome Model 100 Ready");
        show(Page.OVERVIEW);
    }

    /* ------------------------------------------------------------------------------ pages */

    private void openByButton(Page page) {
        metronome.click(3100, 0.16);
        show(page);
        KeyboardFocus.moveTo(header().backButton());
    }

    private void show(Page page) {
        this.page = page;
        pages.show(overview, page == Page.OVERVIEW);
        pages.show(history, page == Page.HISTORY);
        pages.show(privacy, page == Page.PRIVACY);
        header().showBack(page != Page.OVERVIEW);
        body().scrollToStart();
        history.scrollToStart();
        if (page != Page.PRIVACY) contact.forgetCopy();
        lastTap = 0;
        updateTitle();
        requestLayout();
    }

    private void updateTitle() {
        boolean discovered = page == Page.OVERVIEW && (metronome.settings.digitalMode || model == DIGITAL_MODEL);
        switch (page) {
            case HISTORY:
                setTitle(texts.get("Version History"), texts.rightToLeft);
                break;
            case PRIVACY:
                setTitle(texts.get("Privacy Policy"), texts.rightToLeft);
                break;
            default:
                String name = discovered ? "Digital Metronome Model 100" : "Mechanical Metronome Model " + model;
                setTitle(name, texts.rightToLeft);
                break;
        }
        int from = titleInk;
        int to = discovered ? look.unlockedTitle : look.title;
        if (isShown()) titleFade.start(progress -> showTitleInk(Colors.mix(to, progress, from)));
        else showTitleInk(to);
    }

    private void showTitleInk(int ink) {
        titleInk = ink;
        header().setTitleInk(ink);
    }

    @Override
    void goBack() {
        if (page == Page.OVERVIEW) {
            close();
            return;
        }
        View opener = overview.buttons()[page == Page.HISTORY ? 0 : 1];
        show(Page.OVERVIEW);
        KeyboardFocus.moveTo(opener);
    }

    @Override
    void onBackButton() {
        metronome.click(2900, 0.15);
        goBack();
    }

    /** The version history scrolls within its own frame. */
    @Override
    boolean onKey(int keyCode, boolean first) {
        return page == Page.HISTORY && history.onKey(keyCode) || super.onKey(keyCode, first);
    }

    /** Next time the dialog begins with the overview again, at the height to which it is scrolled now. */
    @Override
    void onClose() {
        float position = body().position();
        model = MECHANICAL_MODEL;
        history.showTests(false);
        show(Page.OVERVIEW);
        body().setPosition(position);
    }

    /* --------------------------------------------------------------------- privacy policy */

    private double privacyLineHeight() {
        return texts.rightToLeft ? 1.62 : 1.5;
    }

    private float privacyIndent() {
        return texts.rightToLeft ? 20 : 18;
    }

    private Stack privacyPolicy() {
        Stack list = new Stack(getContext(), 8);
        list.add(privacyItem(1, "collection"));
        list.add(privacyItem(2, "preferences"));
        list.add(contact);
        list.add(privacyItem(4, "effective"));
        Stack policy = new Stack(getContext(), 10);
        policy.add(text(13, 1.5).write(texts.get("Mechanical Metronome 90 (“the App”) does not collect, store,"
            + " transmit, or share any personal or device data."), look.lead));
        policy.add(list);
        return policy;
    }

    private TextBlock privacyItem(int number, String name) {
        return text(12.5, privacyLineHeight()).write(texts.privacy(name), look.label, look.strong)
            .numbered(number, privacyIndent());
    }

    /* -------------------------------------------------------------------- hidden surprises */

    /** A tap on anything but a button. */
    private void onTap() {
        long now = SystemClock.uptimeMillis();
        boolean isSecond = lastTap != 0 && now - lastTap <= DOUBLE_TAP_MS;
        lastTap = isSecond ? 0 : now;
        if (page == Page.HISTORY && isSecond) {
            boolean shown = !history.areTestsShown();
            history.showTests(shown);
            metronome.click(shown ? 3250 : 2750, 0.16);
        } else if (page == Page.OVERVIEW && isModelHidden() && (isSecond || model > MECHANICAL_MODEL)) {
            countUp();
        }
    }

    private boolean isModelHidden() {
        return !metronome.settings.digitalMode && !metronome.settings.digitalUnlocked && model < DIGITAL_MODEL;
    }

    private void countUp() {
        model++;
        metronome.chime(model);
        if (model == DIGITAL_MODEL) offerDigitalModels("Model 100 Unlocked!");
        updateTitle();
    }

    private void offerDigitalModels(String message) {
        overview.showBanner(message, "Activate Digital Mode", this::switchModels);
    }

    private void switchModels() {
        close();
        metronome.setDigitalMode(!metronome.settings.digitalMode);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) tap.begin(this, event, buttons());
        boolean used = super.dispatchTouchEvent(event);
        tap.follow(event);
        return used;
    }

    private View[] buttons() {
        List<View> buttons = new ArrayList<>();
        buttons.add(header().closeButton());
        buttons.add(header().backButton());
        buttons.add(contact.copyButton());
        for (View button : overview.buttons()) buttons.add(button);
        return buttons.toArray(new View[0]);
    }

    /* ------------------------------------------------------------------------------ state */

    /** The size of the title is chosen for the overview and stays the same on the other pages. */
    @Override
    boolean shrinksTitle() {
        return page == Page.OVERVIEW;
    }

    @Override
    void adaptTo(float windowWidth, float freeHeight) {
        overview.setNarrow(windowWidth <= NARROW_WINDOW);
        history.adaptTo(freeHeight);
    }

    @Override
    void saveState(Bundle state) {
        super.saveState(state);
        state.putString(PAGE, page.name());
        state.putInt(MODEL, model);
        history.saveState(state);
    }

    @Override
    void restoreState(Bundle state) {
        model = state.getInt(MODEL);
        if (model == DIGITAL_MODEL) offerDigitalModels("Model 100 Unlocked!");
        show(Page.valueOf(state.getString(PAGE)));
        history.restoreState(state);
        super.restoreState(state);
    }
}
