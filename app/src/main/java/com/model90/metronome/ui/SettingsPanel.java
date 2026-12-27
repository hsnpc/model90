package com.model90.metronome.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Looper;
import android.os.MessageQueue.IdleHandler;
import android.view.MotionEvent;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;

import java.util.Arrays;

/**
 * A panel with settings on two pages: the usual ones, and advanced ones behind a button. It shows the most generous
 * stage of a page that fits into the space there is; only the most compact one is scrolled if necessary.
 *
 * <p>The panel has more parts than the rest of the screen. So that the screen does not have to wait for them, they are
 * made when there is time to spare, or when the panel opens before that.
 */
abstract class SettingsPanel extends Panel {

    private static final String OPEN = "settingsOpen";
    private static final String ADVANCED_PAGE_OPEN = "advancedSettingsOpen";
    private static final String MAIN_POSITION = "settingsPosition";
    private static final String ADVANCED_POSITION = "advancedSettingsPosition";

    /** A page in its scroll area, which keeps its position, and the heights of the panel that its stages need. */
    private static final class Section {
        final SettingsPage page;
        final ScrollArea area;
        /** In dp; 0 for stages that have not been needed yet. */
        final int[] heights = new int[SettingsPage.STAGES];
        /** Width in dp for which the heights have been measured, 0 if that has to be done anew. */
        int measuredWidth;
        /** What {@link Metrics#settingsControl} was at that time, which can differ in windows of another width. */
        float measuredControl;

        Section(SettingsPage page, ScrollArea area) {
            this.page = page;
            this.area = area;
        }
    }

    final Metronome metronome;
    final Dialogs dialogs;
    private final Runnable onClose;
    private final IdleHandler whenIdle = () -> {
        makeParts();
        return false;
    };

    // The parts, null until they are made
    private PanelHeader header;
    private HeaderButton advanced;
    private HeaderButton reset;
    private Section mainSection;
    private Section advancedSection;
    /** The one that is shown. */
    private Section section;

    private PanelLook look;
    private Box box;
    private float greatestHeight;

    // What the labels have been fitted for; the page is null if they have to be fitted anew
    private SettingsPage fittedPage;
    private int fittedStage;
    private int fittedWidth;
    private boolean shortLabels;

    SettingsPanel(Context context, Metronome metronome, Dialogs dialogs, Runnable onClose) {
        super(context);
        this.metronome = metronome;
        this.dialogs = dialogs;
        this.onClose = onClose;
        setVisibility(INVISIBLE);
        keepAsTexture();
    }

    abstract SettingsPage createMainPage();

    abstract SettingsPage createAdvancedPage();

    /** Puts a page into an area in which it can be scrolled. */
    ScrollArea createArea(SettingsPage page) {
        return new ScrollArea(getContext(), page);
    }

    /** The user goes on to the advanced page or back from it. */
    abstract void onOpenPage(boolean toAdvanced);

    /** The user wants to return all settings to their defaults. */
    abstract void onReset();

    /** Space beside the content of the header in dp. */
    float headerPaddingX(int stage) {
        return stage == SettingsPage.LAST_STAGE ? 10 : 12;
    }

    /** Space above and below the content of the header in dp. */
    float headerPaddingY(int stage) {
        return stage == SettingsPage.LAST_STAGE ? 5 : 8;
    }

    /* ------------------------------------------------------------------------------ parts */

    /** Waits for a moment without anything else to do, which does not come before the first picture. */
    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Looper.myQueue().addIdleHandler(whenIdle);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        Looper.myQueue().removeIdleHandler(whenIdle);
    }

    @Override
    boolean isReady() {
        return section != null;
    }

    /** Makes all parts of the panel unless they are there already, and lets them show how everything is set now. */
    private void makeParts() {
        if (isReady()) return;
        mainSection = createSection(createMainPage());
        advancedSection = createSection(createAdvancedPage());
        header = new PanelHeader(getContext(), () -> {
            onOpenPage(false);
            leaveAdvancedPage();
        }, onClose);
        advanced = HeaderButton.wide(getContext(), () -> {
            onOpenPage(true);
            openAdvancedPage();
        });
        reset = HeaderButton.wide(getContext(), this::onReset);
        advanced.icon(Icon.ADVANCED, 13.5f).gap(5);
        reset.icon(Icon.RESET, 12.5f).gap(4);
        header.addAfterTitle(advanced);
        header.addBeforeClose(reset);
        switchTo(mainSection);
        showTexts();
        showLook();
        // Finished parts that are added in this way do not cause a new layout of the whole screen.
        for (View part : new View[]{header, mainSection.area, advancedSection.area}) {
            addViewInLayout(part, -1, generateDefaultLayoutParams(), true);
        }
    }

    private Section createSection(SettingsPage page) {
        return new Section(page, createArea(page));
    }

    /* ------------------------------------------------------------------ opening and closing */

    final boolean isOpen() {
        return getVisibility() == VISIBLE;
    }

    final void setOpen(boolean open) {
        makeParts();
        setVisibility(open ? VISIBLE : INVISIBLE);
        showSection(mainSection);
        if (open) KeyboardFocus.moveTo(header.closeButton());
    }

    private boolean isAdvancedPageOpen() {
        return isOpen() && section == advancedSection;
    }

    /** Goes to the advanced page without a sound. */
    final void openAdvancedPage() {
        showSection(advancedSection);
        KeyboardFocus.moveTo(header.backButton());
    }

    /** Returns from the advanced page to the main one if it is open. */
    final boolean leaveAdvancedPage() {
        if (section == mainSection) return false;
        showSection(mainSection);
        KeyboardFocus.moveTo(advanced);
        return true;
    }

    /** Notes which page is open and how far both are scrolled, for a panel that will take the place of this one. */
    final void saveState(Bundle state) {
        state.putBoolean(OPEN, isOpen());
        state.putBoolean(ADVANCED_PAGE_OPEN, isAdvancedPageOpen());
        if (!isReady()) return; // Nobody can have scrolled the pages.
        state.putFloat(MAIN_POSITION, mainSection.area.position());
        state.putFloat(ADVANCED_POSITION, advancedSection.area.position());
    }

    /** Whether the panel was open that has noted its state. */
    static boolean wasOpen(Bundle state) {
        return state.getBoolean(OPEN);
    }

    /** Shows the same as the panel that has noted its state. If it was open, this one has to be open as well. */
    final void restoreState(Bundle state) {
        if (!state.containsKey(MAIN_POSITION)) return; // The other panel had no parts yet.
        makeParts();
        mainSection.area.setPosition(state.getFloat(MAIN_POSITION));
        advancedSection.area.setPosition(state.getFloat(ADVANCED_POSITION));
        if (state.getBoolean(ADVANCED_PAGE_OPEN)) openAdvancedPage();
    }

    /** @return whether the key has a meaning for the page */
    final boolean onKey(int keyCode) {
        return section.area.onKey(keyCode);
    }

    private void showSection(Section section) {
        switchTo(section);
        requestLayout();
    }

    private void switchTo(Section section) {
        this.section = section;
        boolean main = section == mainSection;
        mainSection.area.setVisibility(main ? VISIBLE : INVISIBLE);
        advancedSection.area.setVisibility(main ? INVISIBLE : VISIBLE);
        header.showBack(!main);
        header.show(advanced, main);
        header.setTitle(main ? "Settings" : "Advanced Settings");
        header.setTexts(metronome.texts());
    }

    /* ------------------------------------------------------------------------- appearance */

    /** The shadow reaches beyond the panel and is therefore drawn by the screen. */
    final void drawShadow(Canvas canvas) {
        box.drawShadow(canvas, getLeft(), getTop(), getRight(), getBottom());
    }

    /** Changes nothing if the panel already has a look for a background of this kind. */
    final void setLook(PanelLook look) {
        if (this.look != null && this.look.light == look.light) return;
        this.look = look;
        box = look.panel();
        if (isReady()) showLook();
    }

    private void showLook() {
        header.setLook(look);
        advanced.setSurface(look.advancedButton(), look.advancedInk(), look.advancedIcon());
        reset.setSurface(look.resetButton(), look.resetInk(), look.resetIcon());
        mainSection.page.setLook(look);
        mainSection.area.setBarStyle(look.scrollBar(), false);
        advancedSection.page.setLook(look);
        advancedSection.area.setBarStyle(look.scrollBar(), false);
        update();
        invalidate();
    }

    /** Goes over to another language. */
    final void updateTexts() {
        if (!isReady()) return;
        showTexts();
        update();
        measureAgain();
    }

    private void showTexts() {
        Texts texts = metronome.texts();
        header.setTexts(texts);
        header.describeButtons(texts, "Back to settings", "Close settings");
        mainSection.page.setTexts(texts);
        advancedSection.page.setTexts(texts);
    }

    /** Shows the current values of all settings. */
    final void update() {
        if (!isReady()) return;
        mainSection.page.update();
        advancedSection.page.update();
        if (!isOpen() || fittedPage == null) return;
        if (heightAt(width()) == height()) arrange();
        else requestLayout();
    }

    /** Chooses the stage anew, because labels or settings have been exchanged. */
    final void measureAgain() {
        if (!isReady()) return;
        mainSection.measuredWidth = 0;
        advancedSection.measuredWidth = 0;
        fitAgain();
    }

    /** Finds new sizes for the labels, without changing the stage. */
    final void fitAgain() {
        fittedPage = null;
        requestLayout();
    }

    /** The labels on the cards around the panel are being fitted. Those of an open panel are fitted with them. */
    final void followCards() {
        if (!isOpen()) return;
        fittedPage = null;
        if (!isInLayout()) requestLayout();
    }

    /* ----------------------------------------------------------------------------- layout */

    /**
     * Adapts to the window and returns the height of the panel in pixels.
     *
     * @param room greatest height in dp
     */
    final float fit(Metrics metrics, float width, int room) {
        section.page.adaptTo(metrics);
        boolean renamed = metrics.shortSettingsLabels != shortLabels;
        shortLabels = metrics.shortSettingsLabels;
        greatestHeight = px(room);
        int wholeWidth = Math.round((width - 2 * hairline()) / density);
        if (section.measuredWidth != wholeWidth || section.measuredControl != metrics.settingsControl) {
            Arrays.fill(section.heights, 0);
            section.measuredWidth = wholeWidth;
            section.measuredControl = metrics.settingsControl;
        }
        int stage = 0;
        while (stage < SettingsPage.LAST_STAGE && heightOf(stage, width) + 1 > room) stage++;
        if (section.page != fittedPage || stage != fittedStage || wholeWidth != fittedWidth) {
            setStage(stage);
            fitLabelsInView(width);
            fittedPage = section.page;
            fittedStage = stage;
            fittedWidth = wholeWidth;
        } else if (renamed) {
            nameButtons(stage);
        }
        return heightAt(width);
    }

    /**
     * Height in dp that the panel needs to show the whole page in a stage. The first time it has to arrange the page for
     * that stage, and all labels have to be fitted again afterwards.
     */
    private int heightOf(int stage, float width) {
        if (section.heights[stage] == 0) {
            setStage(stage);
            fitLabels(width);
            section.heights[stage] = (int) Math.ceil(contentHeight(width) / density - 1e-3);
            fittedPage = null;
        }
        return section.heights[stage];
    }

    private float heightAt(float width) {
        return Math.min(greatestHeight, contentHeight(width));
    }

    private float contentHeight(float width) {
        float inner = width - 2 * hairline();
        return header.heightAt(inner) + section.page.heightAt(inner) + 2 * hairline();
    }

    private void setStage(int stage) {
        section.page.setStage(stage);
        boolean compact = stage == SettingsPage.LAST_STAGE;
        header.setPadding(headerPaddingX(stage), headerPaddingY(stage));
        header.setButtonSizes(compact ? 26 : 28, compact ? 26 : 30, compact ? 18 : 20);
        nameButtons(stage);
    }

    private void nameButtons(int stage) {
        boolean compact = stage == SettingsPage.LAST_STAGE;
        boolean abbreviated = shortLabels || stage >= SettingsPage.LAST_STAGE - 1;
        labelButton(advanced, abbreviated ? "AdvShort" : "Advanced", "Open advanced settings", compact, 9);
        labelButton(reset, abbreviated ? "ResetShort" : "Reset", "Reset all settings", compact, 8);
    }

    /** Fits the labels for a panel that is as high as it has to be. */
    private void fitLabels(float width) {
        float inner = width - 2 * hairline();
        header.fit(inner);
        section.page.fit(inner);
    }

    /** Fits the labels for a panel of limited height, where they can get less room beside a scroll bar. */
    private void fitLabelsInView(float width) {
        float inner = width - 2 * hairline();
        header.fit(inner);
        section.page.resetLabels();
        float height = greatestHeight - 2 * hairline() - header.heightAt(inner);
        section.page.fit(section.area.contentWidthIn(inner, height));
    }

    /** @param spokenName what screen readers say; both names are keys among the texts */
    private void labelButton(HeaderButton button, String name, String spokenName, boolean compact, float padding) {
        Texts texts = metronome.texts();
        button.setSize(compact ? 25 : 28, compact ? 10.5f : 11, compact ? 7 : padding);
        button.iconAtEnd(texts.rightToLeft).setLabel(texts.get(name), texts.rightToLeft);
        button.setContentDescription(texts.get(spokenName));
    }

    /** Places the panel around the given height in the window. Half its own height counts in whole pixels. */
    final void placeAround(float x, float middle, float width, float height) {
        placeInWindow(x, middle - (float) Math.ceil(height / 2 - 0.5), width, height);
    }

    @Override
    void arrange() {
        boolean hadFocus = hasFocus();
        float inner = width() - 2 * hairline();
        float headerHeight = header.heightAt(inner);
        place(header, hairline(), hairline(), inner, headerHeight);
        place(section.area, hairline(), hairline() + headerHeight, inner, height() - 2 * hairline() - headerHeight);
        // The next stage can leave out the setting that the keyboard has reached.
        if (hadFocus && !hasFocus()) KeyboardFocus.moveTo(header.closeButton());
    }

    @Override
    void paint(Canvas canvas) {
        box.drawWithoutShadow(canvas, 0, 0, getWidth(), getHeight());
    }

    /** Whatever does not fit into the panel is cut off at its rounded corners. */
    @Override
    protected final void dispatchDraw(Canvas canvas) {
        canvas.save();
        box.clipToInside(canvas, 0, 0, getWidth(), getHeight());
        super.dispatchDraw(canvas);
        canvas.restore();
    }

    /** The wheel of a mouse does not reach the metronome behind the panel. */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        return event.getActionMasked() == MotionEvent.ACTION_SCROLL || super.onGenericMotionEvent(event);
    }
}
