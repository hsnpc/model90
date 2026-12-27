package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.model90.metronome.Release;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.TextStyle;

/** The app in brief: what it is, its version, a banner that leads to the other models, and further information. */
@SuppressLint("ViewConstructor")
final class AboutOverview extends Panel implements Block {

    // Sizes in dp
    private static final float GAP = 10;
    private static final float LINE_GAP = 4;
    private static final float PILL_PADDING_X = 8;
    private static final float PILL_PADDING_Y = 3;
    private static final float BANNER_TOP = 12;
    private static final float BANNER_PADDING_X = 11;
    private static final float BANNER_PADDING_Y = 9;
    private static final float LINKS_TOP = 14;
    private static final float LINKS_PADDING = 12;
    private static final float LINK_GAP = 8;

    private final DialogPanel dialog;
    private final boolean mirrored;
    private final TextBlock purpose;
    private final TextBlock note;
    private final TextStyle versionStyle;
    private final Box pill;
    private final Grid links;
    private final DialogButton history;
    private final DialogButton privacy;
    private final Paint line = new Paint();
    private boolean narrow;

    /** The banner, null as long as there is nothing it could lead to. */
    private Box banner;
    private TextBlock message;
    private DialogButton action;

    AboutOverview(DialogPanel dialog, String description, Runnable openHistory, Runnable openPrivacy) {
        super(dialog.getContext());
        this.dialog = dialog;
        DialogLook look = dialog.look;
        mirrored = dialog.texts.rightToLeft;
        purpose = dialog.text(13, 1.5).write(dialog.texts.get(description), look.text);
        purpose.setContentDescription(purpose.getContentDescription() + " " + Release.latest().version);
        note = dialog.text(12, 1.5)
            .write(dialog.texts.get("Authentic metronome feel with intuitive controls."), look.soft);
        pill = look.versionPill();
        versionStyle = TextStyle.sans(700, px(12)).color(look.versionInk());
        line.setColor(look.divider);
        history = link(getContext(), Icon.HISTORY, "Version History", openHistory);
        privacy = link(getContext(), Icon.SHIELD, "Privacy Policy", openPrivacy);
        links = new Grid(getContext(), LINK_GAP, LINK_GAP).mirrored(mirrored);
        links.add(history);
        links.add(privacy);
        addView(purpose);
        addView(note);
        addView(links);
    }

    private DialogButton link(Context context, Icon icon, String name, Runnable onClick) {
        DialogButton link = new DialogButton(context, 38, 10, onClick);
        link.icon(icon, 15).font(600, 12, 0).gap(6).iconAtEnd(mirrored);
        link.setSurface(dialog.look.button(12), dialog.look.buttonInk(), dialog.look.buttonIcon());
        link.setLabel(dialog.texts.get(name), mirrored);
        return link;
    }

    /** @param text and {@code name} of the button are keys among the texts */
    void showBanner(String text, String name, Runnable onClick) {
        if (banner != null) return;
        banner = dialog.look.banner();
        message = dialog.text(mirrored, 600, 12, 1.35).write(dialog.texts.get(text), dialog.look.bannerInk());
        action = new DialogButton(getContext(), 32, 11, onClick);
        action.font(800, 11.5f, 0).pressedScale(1);
        action.setSurface(dialog.look.bannerButton(), DialogLook.bannerButtonInk(), 0);
        action.setLabel(dialog.texts.get(name), mirrored);
        addView(message);
        addView(action);
        requestLayout();
    }

    /** All buttons that can be seen. */
    PushButton[] buttons() {
        return action != null ? new PushButton[]{history, privacy, action} : new PushButton[]{history, privacy};
    }

    /** Puts the links below each other in a narrow window. */
    void setNarrow(boolean narrow) {
        this.narrow = narrow;
        links.columns(narrow ? 1 : 2);
    }

    /* ----------------------------------------------------------------------------- layout */

    private float pillWidth() {
        return versionStyle.width(Release.latest().version) + 2 * (px(PILL_PADDING_X) + hairline());
    }

    private float pillHeight() {
        return versionStyle.lineHeight() + 2 * (px(PILL_PADDING_Y) + hairline());
    }

    /** Width of the text beside the version. */
    private float textWidth(float width) {
        return width - px(GAP) - pillWidth();
    }

    private float summaryHeight(float width) {
        float text = purpose.heightAt(textWidth(width)) + px(LINE_GAP) + note.heightAt(textWidth(width));
        return Math.max(text, pillHeight());
    }

    private float bannerEdge() {
        return hairline() + px(BANNER_PADDING_X);
    }

    /** If there is not enough room even for the widest word of the message, the button sticks out. */
    private float messageWidth(float width) {
        return Math.max(message.widestWord(), width - 2 * bannerEdge() - px(GAP) - action.fullWidth());
    }

    private float bannerHeight(float width) {
        float content = Math.max(message.heightAt(messageWidth(width)), action.heightAt(0));
        return content + 2 * (hairline() + px(BANNER_PADDING_Y));
    }

    /** Position of the line above the links. */
    private float lineTop(float width) {
        float above = summaryHeight(width);
        if (banner != null) above += px(BANNER_TOP) + bannerHeight(width);
        return above + px(LINKS_TOP);
    }

    /** Links below each other are at least as wide as the longer one, even if they stick out then. */
    private float linksWidth() {
        return narrow ? Math.max(width(), Math.max(history.fullWidth(), privacy.fullWidth())) : width();
    }

    @Override
    public float heightAt(float width) {
        return lineTop(width) + hairline() + px(LINKS_PADDING) + links.heightAt(width);
    }

    @Override
    void arrange() {
        float textWidth = textWidth(width());
        float purposeHeight = purpose.heightAt(textWidth);
        placeFromStart(purpose, mirrored, 0, 0, textWidth, purposeHeight);
        placeFromStart(note, mirrored, 0, purposeHeight + px(LINE_GAP), textWidth, note.heightAt(textWidth));
        if (banner != null) {
            float messageWidth = messageWidth(width());
            placeOnBanner(message, bannerEdge(), messageWidth);
            placeOnBanner(action, bannerEdge() + messageWidth + px(GAP), action.fullWidth());
        }
        float linksHeight = links.heightAt(linksWidth());
        placeFromStart(links, mirrored, 0, height() - linksHeight, linksWidth(), linksHeight);
        invalidate();
    }

    private void placeOnBanner(Block part, float start, float width) {
        float middle = summaryHeight(width()) + px(BANNER_TOP) + bannerHeight(width()) / 2;
        float height = part.heightAt(width);
        placeFromStart(part.view(), mirrored, start, middle - height / 2, width, height);
    }

    @Override
    void paint(Canvas canvas) {
        float pillLeft = mirrored ? 0 : width() - pillWidth();
        drawBox(canvas, pill, pillLeft, 0, pillWidth(), pillHeight());
        if (banner != null) {
            drawBox(canvas, banner, 0, summaryHeight(width()) + px(BANNER_TOP), width(), bannerHeight(width()));
        }
        canvas.drawRect(snapped(0, lineTop(width()), width(), hairline()), line);
        moveToExactCorner(canvas);
        float versionLeft = pillLeft + hairline() + px(PILL_PADDING_X);
        versionStyle.drawCentred(canvas, Release.latest().version, versionLeft, pillHeight() / 2);
    }
}
