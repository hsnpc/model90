package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Paragraph.Breaks;

/**
 * A dialog: a title with a button that closes it, and below it the content, which can be scrolled if the window is too
 * low for all of it. A toolbar can stand between them. A dialog is made for the look and the language in use when it
 * opens.
 */
@SuppressLint("ViewConstructor")
abstract class DialogPanel extends Panel implements Metronome.Listener {

    private static final String SCROLL_POSITION = "scrollPosition";

    // Sizes in dp
    /** Space between the edge of a dialog and what it shows. */
    static final float PADDING = 12;
    /** Width of a scroll bar, where there is one. */
    static final float SCROLL_BAR = 6;
    private static final float CORNER = 14;
    private static final float GREATEST_WIDTH = 440;
    private static final float GREATEST_HEIGHT = 520;
    /** Space that stays free on both sides together. */
    private static final float SIDES = 38;
    /** Space that stays free above and below together. */
    private static final float ABOVE_AND_BELOW = 24;

    final Metronome metronome;
    final Texts texts;
    final DialogLook look;
    private final PanelHeader header;
    private final Runnable close;
    private final Box box;
    private final Path inside = new Path();
    /** Stays in place while the content is scrolled; null if there is none. */
    private Block toolbar;
    private ScrollArea body;
    private boolean titleFitted;

    /**
     * @param closeName spoken name of the button that closes the dialog; key among the texts
     * @param close     removes the dialog from the screen
     */
    DialogPanel(Context context, Metronome metronome, DialogLook look, String closeName, Runnable close) {
        super(context);
        this.metronome = metronome;
        this.look = look;
        this.close = close;
        texts = metronome.texts();
        box = look.panel();
        header = new PanelHeader(context, this::onBackButton, close);
        header.setButtonSizes(30, 30, 20);
        header.setBackSymbol(17, 8);
        header.setLook(look);
        header.describeButtons(texts, "Back to app information", closeName);
        addView(header);
        if (isStill()) keepAsTexture();
    }

    /* ---------------------------------------------------------------------------- content */

    /** @param rightToLeft whether title and button are mirrored */
    final void setTitle(String title, boolean rightToLeft) {
        header.showTitle(title, rightToLeft);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Api28.announce(this, title);
    }

    final PanelHeader header() {
        return header;
    }

    /** Sets what stands between the title and the content, once. */
    final void setToolbar(Block toolbar) {
        this.toolbar = toolbar;
        addView(toolbar.view());
    }

    /** Sets what is shown below the title, once. */
    final void setContent(Block content) {
        setBody(new ScrollArea(getContext(), content).onlyUpAndDown());
    }

    /** The same for content that can be wider than the dialog. */
    final void setWideContent(Block content) {
        setBody(new ScrollArea(getContext(), content));
    }

    private void setBody(ScrollArea body) {
        this.body = body;
        addView(body);
    }

    final ScrollArea body() {
        return body;
    }

    /** The parts that lie below each other and cover the whole dialog together. */
    final View[] parts() {
        return toolbar != null ? new View[]{header, toolbar.view(), body} : new View[]{header, body};
    }

    /** A text of the content in the language of the user. Sizes as for {@link TextBlock}. */
    final TextBlock text(double size, double lineHeight) {
        return text(texts.rightToLeft, 400, size, lineHeight);
    }

    final TextBlock text(boolean rightToLeft, int weight, double size, double lineHeight) {
        return new TextBlock(getContext(), rightToLeft, breaks(), weight, size, lineHeight);
    }

    /** Where lines may end. Korean words stay together, although the script allows a break behind every syllable. */
    final Breaks breaks() {
        return texts.language.equals("ko") ? Breaks.BETWEEN_WORDS_OR_SPLIT : Breaks.ANYWHERE;
    }

    final void close() {
        close.run();
    }

    /** Returns to what has been shown before within the dialog, or closes it. */
    void goBack() {
        close();
    }

    /** The button in front of the title has been pressed. */
    void onBackButton() {
        goBack();
    }

    /** The user has opened the dialog. This is not called if it only takes the place of another one like it. */
    void onOpen() {
    }

    /** The dialog is about to disappear. What it notes about its state afterwards is shown when it opens again. */
    void onClose() {
    }

    /**
     * A key of an attached keyboard.
     *
     * @param first false while the key is held and repeats
     * @return whether the key has a meaning here
     */
    boolean onKey(int keyCode, boolean first) {
        return body.onKey(keyCode);
    }

    @Override
    public void onMetronomeChanged(int what) {
        // Most dialogs show nothing that could change.
    }

    /** Notes what the user has scrolled to and opened, for a dialog that will take the place of this one. */
    void saveState(Bundle state) {
        state.putFloat(SCROLL_POSITION, body.position());
    }

    void restoreState(Bundle state) {
        body.setPosition(state.getFloat(SCROLL_POSITION));
    }

    final View closeButton() {
        return header.closeButton();
    }

    /* ----------------------------------------------------------------------------- layout */

    /** Whether nothing in the dialog moves by itself. */
    boolean isStill() {
        return true;
    }

    /** Whether a title that is too long gets smaller before it is cut off. */
    boolean shrinksTitle() {
        return true;
    }

    /**
     * Chooses the arrangement for a window.
     *
     * @param windowWidth in dp
     * @param freeHeight  height that is not covered by system bars, in dp
     */
    void adaptTo(float windowWidth, float freeHeight) {
    }

    /** Width of the dialog in a window of the given width, both in dp. */
    float widthIn(float window) {
        return Math.min(GREATEST_WIDTH, window - SIDES);
    }

    /** Greatest height of the dialog in a window that is partly covered by system bars, all in dp. */
    float greatestHeightIn(float window, float covered) {
        return Math.min(GREATEST_HEIGHT, window - covered - ABOVE_AND_BELOW);
    }

    private float toolbarHeight(float width) {
        return toolbar != null ? toolbar.heightAt(width) : 0;
    }

    /**
     * Places the dialog in the middle of the window. All sizes are in pixels.
     *
     * @param covered height that is covered by system bars
     */
    final void placeInMiddle(float windowWidth, float windowHeight, float covered) {
        adaptTo(Metrics.roundAsBrowsers(windowWidth / density), (windowHeight - covered) / density);
        float width = px(widthIn(windowWidth / density));
        float inner = width - 2 * hairline();
        if (!titleFitted && shrinksTitle()) header.fit(inner);
        titleFitted = true;
        float needed = header.heightAt(inner) + toolbarHeight(inner) + body.contentHeightAt(inner) + 2 * hairline();
        float height = Math.min(needed, px(greatestHeightIn(windowHeight / density, covered / density)));
        placeInWindow((windowWidth - width) / 2, (windowHeight - height) / 2, width, height);
    }

    @Override
    final boolean isReady() {
        return body != null;
    }

    @Override
    void arrange() {
        float edge = hairline();
        float inner = width() - 2 * edge;
        float headerHeight = header.heightAt(inner);
        float toolbarHeight = toolbarHeight(inner);
        float bodyTop = edge + headerHeight + toolbarHeight;
        place(header, edge, edge, inner, headerHeight);
        if (toolbar != null) place(toolbar.view(), edge, edge + headerHeight, inner, toolbarHeight);
        place(body, edge, bodyTop, inner, Math.max(0, height() - edge - bodyTop));
        float corner = px(CORNER) - edge;
        inside.rewind();
        inside.addRoundRect(edge, edge, getWidth() - edge, getHeight() - edge, corner, corner, Path.Direction.CW);
        invalidate();
    }

    /* --------------------------------------------------------------------------- painting */

    static float cornerRadius(float density) {
        return CORNER * density;
    }

    /** The shadow reaches beyond the dialog and is therefore drawn by the layer on which it lies. */
    final void drawShadow(Canvas canvas) {
        box.drawShadow(canvas, getLeft(), getTop(), getRight(), getBottom());
    }

    @Override
    final void paint(Canvas canvas) {
        box.drawWithoutShadow(canvas, 0, 0, getWidth(), getHeight());
    }

    /** Everything is cut off at the rounded corners. */
    @Override
    protected final void dispatchDraw(Canvas canvas) {
        canvas.save();
        canvas.clipPath(inside);
        super.dispatchDraw(canvas);
        canvas.restore();
    }

    @TargetApi(Build.VERSION_CODES.P)
    private static final class Api28 {
        static void announce(View dialog, String title) {
            dialog.setAccessibilityPaneTitle(title);
        }
    }
}
