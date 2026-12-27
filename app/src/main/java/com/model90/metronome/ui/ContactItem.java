package com.model90.metronome.ui;

import android.annotation.SuppressLint;

import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;

/** The address for questions as an item of a list, and a button that copies it. */
@SuppressLint("ViewConstructor")
final class ContactItem extends Panel implements Block {

    static final String ADDRESS = "scrollsteel@gmail.com";

    // Sizes in dp
    private static final float ADDRESS_SIZE = 11.5f;
    private static final float BUTTON = 26;
    private static final float GAP = 6;
    private static final int FEEDBACK_MS = 1500;
    /** Height of small letters relative to the size of the text. */
    private static final float SMALL_LETTERS = 1082 / 2048f;

    private final DialogPanel dialog;
    private final boolean mirrored;
    private final float size;
    private final float indent;
    private final TextBlock label;
    private final TextBlock address;
    private final SelectableText selectable;
    private final DialogButton copy;
    private final Runnable endFeedback = () -> showCopied(false);

    /**
     * @param size       of the text in dp
     * @param lineHeight relative to the size
     * @param indent     space in front of the text in dp
     * @param onCopy     copies the address
     */
    ContactItem(DialogPanel dialog, int number, float size, double lineHeight, float indent, Runnable onCopy) {
        super(dialog.getContext());
        this.dialog = dialog;
        this.size = size;
        this.indent = indent;
        mirrored = dialog.texts.rightToLeft;
        DialogLook look = dialog.look;
        label = dialog.text(size, lineHeight).numbered(number, indent)
            .write("<strong>" + dialog.texts.get("Contact:") + "</strong>", look.label, look.strong);
        address = new TextBlock(getContext(), false, Breaks.EVERYWHERE, 400, ADDRESS_SIZE, lineHeight)
            .lineUpAtRight(mirrored).write(ADDRESS, look.lead);
        address.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // The copy on top of it is read.
        selectable = new SelectableText(getContext(), ADDRESS, px(ADDRESS_SIZE),
            (float) lineHeight * px(ADDRESS_SIZE), mirrored, look.light);
        copy = new DialogButton(getContext(), BUTTON, 0, () -> {
            onCopy.run();
            confirmCopy();
        });
        showCopied(false);
        addView(label);
        addView(address);
        addView(selectable);
        addView(copy);
    }

    /** Tells for a moment that the address has been copied. */
    private void confirmCopy() {
        showCopied(true);
        removeCallbacks(endFeedback);
        postDelayed(endFeedback, FEEDBACK_MS);
    }

    void forgetCopy() {
        removeCallbacks(endFeedback);
        showCopied(false);
    }

    private void showCopied(boolean copied) {
        DialogLook look = dialog.look;
        int ink = copied ? look.doneInk() : look.buttonInk();
        copy.icon(copied ? Icon.DONE : Icon.COPY, 14);
        copy.setSurface(copied ? look.doneButton(7) : look.button(7), ink, ink);
        copy.setContentDescription(dialog.texts.get(copied ? "Copied" : "Copy email address"));
    }

    DialogButton copyButton() {
        return copy;
    }

    /* ----------------------------------------------------------------------------- layout */

    private float addressWidth() {
        return address.naturalWidth();
    }

    /** Width from the beginning of the text to the end of the label and the space behind it. */
    private float labelWidth() {
        return label.naturalWidth() + TextStyle.sans(400, px(size)).width(" ");
    }

    /** Whether address and button fit into one line. */
    private boolean isOneRow(float room) {
        return addressWidth() + px(GAP + BUTTON) <= room;
    }

    /** Whether address and button follow the label on the same line. */
    private boolean isBehindLabel(float room) {
        return isOneRow(room - labelWidth());
    }

    /** Distance from the top to the baseline of the label if the button stands in the same line. */
    private float sharedBaseline() {
        return px(BUTTON) / 2 + px(size) * SMALL_LETTERS / 2;
    }

    private float rowHeight(float room) {
        return isOneRow(room) ? px(BUTTON) : address.heightAt(room) + px(GAP + BUTTON);
    }

    @Override
    public float heightAt(float width) {
        float room = width - px(indent);
        return isBehindLabel(room) ? px(BUTTON) : label.heightAt(width) + rowHeight(room);
    }

    @Override
    void arrange() {
        float room = width() - px(indent);
        boolean behind = isBehindLabel(room);
        float start = px(indent) + (behind ? labelWidth() : 0);
        float labelHeight = label.heightAt(width());
        float labelTop = behind ? sharedBaseline() - label.firstBaseline(width()) : 0;
        place(label, 0, labelTop, width(), labelHeight);

        float top = height() - rowHeight(room);
        float addressWidth = Math.min(addressWidth(), room);
        float addressHeight = address.heightAt(addressWidth);
        boolean oneRow = isOneRow(room);
        float addressTop = oneRow ? top + (px(BUTTON) - addressHeight) / 2 : top;
        placeFromStart(address, mirrored, start, addressTop, addressWidth, addressHeight);

        float roomy = addressWidth + 1; // Rounding must not push the last letter to the next line.
        selectable.measure(roomy, addressHeight);
        float baseline = addressTop + address.firstBaseline(addressWidth);
        placeFromStart(selectable, mirrored, start, baseline - selectable.getBaseline(), roomy, addressHeight);

        float copyStart = oneRow ? start + addressWidth + px(GAP) : start;
        placeFromStart(copy, mirrored, copyStart, height() - px(BUTTON), px(BUTTON), px(BUTTON));
    }
}
