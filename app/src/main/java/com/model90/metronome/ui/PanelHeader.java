package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.view.View;

import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle.Anchor;

import java.util.ArrayList;
import java.util.List;

/**
 * Top of a panel or dialog: the title, if needed with a way back in front of it, and the button that closes the
 * panel. More buttons can follow the title or stand next to the close button.
 */
@SuppressLint("ViewConstructor")
final class PanelHeader extends Panel implements Block {

    // Sizes in dp
    private static final float GAP = 8;
    private static final float CLOSE_GAP = 6;

    private final HeaderTitle title;
    private final HeaderButton back;
    private final HeaderButton close;
    private final List<HeaderButton> afterTitle = new ArrayList<>();
    private final List<HeaderButton> beforeClose = new ArrayList<>();
    private final Paint line = new Paint();
    private String name = "";
    private int ink;
    private boolean mirrored;
    private float arrowSize = 16;
    private float titleGap = 7;
    private float paddingX = 12;
    private float paddingY = 8;

    PanelHeader(Context context, Runnable onBack, Runnable onClose) {
        super(context);
        title = new HeaderTitle(density);
        back = HeaderButton.square(context, onBack);
        close = HeaderButton.square(context, onClose);
        close.setLabel("×");
        addView(back);
        addView(close);
        showBack(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Api28.announceAsHeading(this);
    }

    /* ---------------------------------------------------------------------------- content */

    /** @param name key among the texts */
    void setTitle(String name) {
        this.name = name;
    }

    void addAfterTitle(HeaderButton button) {
        afterTitle.add(button);
        addView(button);
    }

    void addBeforeClose(HeaderButton button) {
        beforeClose.add(button);
        addView(button);
    }

    void show(HeaderButton button, boolean shown) {
        button.setVisibility(shown ? VISIBLE : INVISIBLE);
    }

    void showBack(boolean shown) {
        show(back, shown);
    }

    /** Adds an explanation to the title that is shown. */
    void setSubtitle(String text, int ink) {
        title.setSubtitle(text, ink);
        setContentDescription(getContentDescription() + ". " + text);
    }

    void setTitleInk(int ink) {
        this.ink = ink;
        invalidate();
    }

    /** Changes the size of the arrow on the back button and the space beside the title, both in dp. */
    void setBackSymbol(float size, float gap) {
        arrowSize = size;
        titleGap = gap;
    }

    /** Space around the content in dp. */
    void setPadding(float x, float y) {
        paddingX = x;
        paddingY = y;
    }

    /** Sizes of the square buttons and of the symbol that means "close", in dp. */
    void setButtonSizes(float backSize, float closeSize, float closeSymbol) {
        back.setSize(backSize, 0, 0);
        close.setSize(closeSize, closeSymbol, 0);
    }

    View closeButton() {
        return close;
    }

    View backButton() {
        return back;
    }

    /** What screen readers say for the back and the close button; keys among the texts. */
    void describeButtons(Texts texts, String backName, String closeName) {
        back.setContentDescription(texts.get(backName));
        close.setContentDescription(texts.get(closeName));
    }

    /* ------------------------------------------------------------------------------ block */

    @Override
    public void setLook(PanelLook look) {
        ink = look.title;
        line.setColor(look.divider);
        back.setSurface(look.plainButton(), look.plainInk(), look.plainInk());
        close.setSurface(look.plainButton(), look.plainInk(), look.plainInk());
        invalidate();
    }

    @Override
    public void setTexts(Texts texts) {
        showTitle(texts.get(name), texts.rightToLeft);
    }

    /** @param rightToLeft whether the title starts at the right */
    void showTitle(String text, boolean rightToLeft) {
        mirrored = rightToLeft;
        setLayoutDirection(mirrored ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        title.setText(text, rightToLeft);
        setContentDescription(text);
        back.icon(rightToLeft ? Icon.BACK_TO_RIGHT : Icon.BACK, arrowSize);
        invalidate();
    }

    @Override
    public void fit(float width) {
        title.fit(titleRoom(width));
        invalidate();
    }

    @Override
    public float heightAt(float width) {
        return contentHeight(width) + 2 * px(paddingY) + hairline();
    }

    /* ----------------------------------------------------------------------------- layout */

    private float contentHeight(float width) {
        float height = title.height(titleRoom(width));
        for (int i = 0; i < getChildCount(); i++) {
            if (isShown(getChildAt(i))) height = Math.max(height, ((HeaderButton) getChildAt(i)).fullHeight());
        }
        return height;
    }

    private static boolean isShown(View button) {
        return button.getVisibility() == VISIBLE;
    }

    private float titleRoom(float width) {
        float room = width - 2 * px(paddingX) - px(GAP) - close.fullWidth();
        if (isShown(back)) room -= back.fullWidth() + px(titleGap);
        for (HeaderButton button : afterTitle) {
            if (isShown(button)) room -= button.fullWidth() + px(titleGap);
        }
        for (HeaderButton button : beforeClose) room -= button.fullWidth() + px(CLOSE_GAP);
        return Math.max(0, room);
    }

    /** Distance of the title from the side where the header starts. */
    private float titleStart() {
        return px(paddingX) + (isShown(back) ? back.fullWidth() + px(titleGap) : 0);
    }

    private float titleWidth() {
        return Math.min(title.naturalWidth(), titleRoom(width()));
    }

    @Override
    void arrange() {
        if (isShown(back)) placeButton(back, px(paddingX));
        float x = titleStart() + titleWidth() + px(titleGap);
        for (HeaderButton button : afterTitle) {
            if (!isShown(button)) continue;
            placeButton(button, x);
            x += button.fullWidth() + px(titleGap);
        }
        x = width() - px(paddingX) - close.fullWidth();
        placeButton(close, x);
        for (HeaderButton button : beforeClose) {
            x -= button.fullWidth() + px(CLOSE_GAP);
            placeButton(button, x);
        }
    }

    /** @param start distance from the side where the header starts */
    private void placeButton(HeaderButton button, float start) {
        float y = px(paddingY) + (contentHeight(width()) - button.fullHeight()) / 2;
        placeFromStart(button, mirrored, start, y, button.fullWidth(), button.fullHeight());
    }

    @Override
    void paint(Canvas canvas) {
        canvas.drawRect(snapped(0, height() - hairline(), width(), hairline()), line);
        moveToExactCorner(canvas);
        float room = titleWidth();
        float left = leftEdge(mirrored, titleStart(), room);
        float top = px(paddingY) + (contentHeight(width()) - title.height(room)) / 2;
        title.draw(canvas, left, top, room, mirrored ? Anchor.END : Anchor.START, ink);
    }

    @TargetApi(Build.VERSION_CODES.P)
    private static final class Api28 {
        static void announceAsHeading(View view) {
            view.setAccessibilityHeading(true);
        }
    }
}
