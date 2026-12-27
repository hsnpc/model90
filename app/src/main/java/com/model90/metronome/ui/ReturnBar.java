package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.graphics.BlurredBackdrop;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.Painter;

/**
 * The buttons in the upper right corner of the digital screen: back to the mechanical models, and one that
 * keeps the digital models within reach for good.
 */
@SuppressLint("ViewConstructor")
final class ReturnBar extends Panel implements ConsoleFit.Buttons {

    private static final float PADDING = 13;
    /** How much the buttons blur what lies behind them. */
    private static final float BLUR = 8;

    private final Metronome metronome;
    private final GlassButton back;
    private final GlassButton keep;
    private ConsoleLook look;
    private boolean sideBySide;
    /** Room between the left edge of the window and the right edge of the bar in pixels. */
    private float room;

    ReturnBar(Context context, Metronome metronome) {
        super(context);
        this.metronome = metronome;
        back = button(context, Icon.MECHANICAL, 18);
        keep = button(context, Icon.UNLOCKED, 15);
        back.setOnClickListener(view -> metronome.setDigitalMode(false));
        keep.setOnClickListener(view -> metronome.unlockDigital());
        addView(back);
        addView(keep);
    }

    private static GlassButton button(Context context, Icon icon, float size) {
        GlassButton button = new GlassButton(context);
        button.icon(icon, size).font(800, 11.5f, 0.05f * 11.5f).padding(PADDING).wrapsFirst().pressedScale(0.96f)
            .changesAtOnce();
        return button;
    }

    void setLook(ConsoleLook look) {
        this.look = look;
        back.setSurface(look.returnPill(), look.theme.pillInk, look.theme.pillInk);
        keep.setSurface(look.keepPill(), look.theme.keepPillInk, look.theme.keepPillInk);
        update();
    }

    /** Shows other texts, or that the digital models are unlocked. */
    void update() {
        boolean rightToLeft = metronome.texts().rightToLeft;
        back.setLabel(metronome.texts().get("MECHANICAL"), rightToLeft);
        back.setContentDescription(metronome.texts().get("Return to Mechanical Metronome"));
        keep.setLabel(metronome.texts().get("Keep Unlocked"), rightToLeft);
        keep.setContentDescription(metronome.texts().get("Keep Digital Mode unlocked"));
        keep.setVisibility(isKeepShown() ? VISIBLE : GONE);
    }

    private boolean isKeepShown() {
        return !metronome.settings.digitalUnlocked;
    }

    /** Whether a view, or a part of it, can be seen blurred through one of the buttons. */
    boolean blurs(View view) {
        return back.blurs(view) || keep.blurs(view);
    }

    /**
     * Lets the buttons blur the console where it reaches below them, as it looks now.
     *
     * @param behind paints everything behind the bar
     */
    void renewBackdrop(RectF console, Painter behind) {
        back.renewBackdrop(this, console, behind);
        keep.renewBackdrop(this, console, behind);
    }

    /* ----------------------------------------------------------------------------- layout */

    void setRoom(float room) {
        this.room = room;
    }

    void setSideBySide(boolean sideBySide) {
        this.sideBySide = sideBySide;
    }

    @Override
    public float returnWidth(boolean sideBySide) {
        return widths(sideBySide)[0] / density;
    }

    @Override
    public float keepWidth(boolean sideBySide) {
        return isKeepShown() ? widths(sideBySide)[1] / density : 0;
    }

    private float[] widths(boolean sideBySide) {
        float ends = 2 * (px(PADDING) + hairline());
        float[] natural = {back.naturalWidth(), keep.naturalWidth()};
        if (!sideBySide || !isKeepShown()) {
            return new float[]{Math.min(room, natural[0] + ends), Math.min(room, natural[1] + ends)};
        }
        // Only the contents give way, not the room at the ends of the buttons.
        float roomForBoth = room - px(ConsoleFit.BUTTON_GAP_SIDEWAYS) - 2 * ends;
        float[] shared = RowWidths.shrink(roomForBoth, natural, new float[]{back.leastWidth(), keep.leastWidth()});
        return new float[]{shared[0] + ends, shared[1] + ends};
    }

    @Override
    boolean isReady() {
        return look != null;
    }

    @Override
    void arrange() {
        float[] widths = widths(sideBySide);
        float right = width();
        float height = px(ConsoleFit.BUTTON_HEIGHT);
        place(back, right - widths[0], 0, widths[0], height);
        float keepRight = sideBySide ? right - widths[0] - px(ConsoleFit.BUTTON_GAP_SIDEWAYS) : right;
        place(keep, keepRight - widths[1], sideBySide ? 0 : height + px(ConsoleFit.BUTTON_GAP), widths[1], height);
    }

    @Override
    boolean letsTouchesThrough() {
        return true;
    }

    /** A translucent button. Where the console reaches below it, it looks like frosted glass. */
    private static final class GlassButton extends PushButton {
        private final BlurredBackdrop backdrop = new BlurredBackdrop(px(BLUR));
        /** Place of the button on the screen. */
        private final RectF area = new RectF();
        private boolean inFrontOfConsole;
        private final Rect bounds = new Rect();
        private final Rect viewBounds = new Rect();

        GlassButton(Context context) {
            super(context);
        }

        void renewBackdrop(View bar, RectF console, Painter behind) {
            area.set(getLeft(), getTop(), getRight(), getBottom());
            area.offset(bar.getLeft(), bar.getTop());
            inFrontOfConsole = getVisibility() == VISIBLE && RectF.intersects(area, console);
            if (inFrontOfConsole) backdrop.update(behind, area);
            invalidate();
        }

        boolean blurs(View view) {
            if (!inFrontOfConsole) return false;
            if (!getGlobalVisibleRect(bounds) || !view.getGlobalVisibleRect(viewBounds)) return false;
            int reach = Math.round(px(SHADOW_REACH));
            viewBounds.inset(-reach, -reach);
            return Rect.intersects(bounds, viewBounds);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (inFrontOfConsole) {
                canvas.save();
                canvas.translate(-area.left, -area.top);
                backdrop.draw(canvas, area, area.height() / 2);
                canvas.restore();
            }
            super.onDraw(canvas);
        }
    }
}
