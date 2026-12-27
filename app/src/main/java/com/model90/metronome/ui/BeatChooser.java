package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;

/**
 * The number of beats between a key for fewer and one for more. A tap on the number offers all of them, dragging it
 * steps through them.
 */
@SuppressLint("ViewConstructor")
final class BeatChooser extends Panel {

    static final float WIDTH = 108;

    /** Opens and closes the popover with all numbers of beats. */
    interface Choice {
        void toggleBeats();

        void closeBeats();
    }

    private final Metronome metronome;
    private final Settings settings;
    private final ConsoleKey fewer;
    private final ConsoleKey more;
    private final Readout number;
    private Box recess;

    BeatChooser(Context context, Metronome metronome, Choice choice) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        fewer = ConsoleKey.repeating(new ConsoleKey(context), amount -> addBeats(-1, false));
        more = ConsoleKey.repeating(new ConsoleKey(context), amount -> addBeats(1, false));
        fewer.font(800, 16, 0).setLabel("−");
        more.font(800, 16, 0).setLabel("+");
        number = new Readout(context, choice);
        for (View part : new View[]{fewer, more, number}) addView(part);
    }

    private boolean addBeats(int difference, boolean dragging) {
        return metronome.digital.setBeats(settings.accents.length + difference, dragging);
    }

    void setLook(ConsoleLook look) {
        recess = look.keyRecess();
        for (ConsoleKey key : new ConsoleKey[]{fewer, more}) {
            key.setSurface(look.key(9, false), look.key(9, true), look.theme.keyInk, look.theme.keyInk);
        }
        update();
    }

    /** Shows a new number of beats or other texts. */
    void update() {
        fewer.setContentDescription(metronome.texts().get("Decrease beats"));
        more.setContentDescription(metronome.texts().get("Increase beats"));
        number.setContentDescription(metronome.texts().get("BeatsLabel") + " " + settings.accents.length);
        number.invalidate();
    }

    /** The button that opens the choice. */
    BoxButton number() {
        return number;
    }

    @Override
    boolean isReady() {
        return recess != null;
    }

    @Override
    void arrange() {
        float edge = hairline() + px(3);
        float top = (height() - px(32)) / 2;
        place(fewer, edge, top, px(32), px(32));
        place(more, width() - edge - px(32), top, px(32), px(32));
        place(number, edge + px(34), top, width() - 2 * (edge + px(34)), px(32));
    }

    @Override
    void paint(Canvas canvas) {
        recess.draw(canvas, 0, 0, getWidth(), getHeight());
    }

    private final class Readout extends BoxButton {
        /** Travel on the screen from which on a touch counts as dragging, and the travel for one beat, in dp. */
        private static final float FIRST_TRAVEL = 6;
        private static final float BEAT_TRAVEL = 11;

        private final Choice choice;
        private final SidewaysDrag drag = new SidewaysDrag();
        private final TextStyle style = TextStyle.sans(800, px(16)).color(ConsoleLook.RECESS_INK).anchor(Anchor.MIDDLE);
        private float downX;
        private float downY;
        private boolean held;
        private boolean dragged;

        Readout(Context context, Choice choice) {
            super(context);
            this.choice = choice;
            pressedScale(1);
            setOnClickListener(view -> choice.toggleBeats());
        }

        @Override
        protected void onDraw(Canvas canvas) {
            style.drawCentred(canvas, String.valueOf(settings.accents.length),
                exactLeft() + exactWidth() / 2, exactTop() + exactHeight() / 2);
        }

        /** The drag ends as soon as the finger has clearly left its place, so a swipe changes a beat or two. */
        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX();
                    downY = event.getY();
                    held = true;
                    dragged = false;
                    drag.begin(downX, px(BEAT_TRAVEL) / ScaledPanel.scaleOf(this));
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (held) follow(event);
                    break;
                case MotionEvent.ACTION_UP:
                    // Like that of any other view, the click comes after everything else this touch causes.
                    if (held && !dragged) post(this::performClick);
                    held = false;
                    break;
                case MotionEvent.ACTION_CANCEL:
                    held = false;
                    break;
                default:
                    break;
            }
            return true;
        }

        private void follow(MotionEvent event) {
            float scale = ScaledPanel.scaleOf(this);
            if (!dragged && Math.abs(event.getX() - downX) * scale >= px(FIRST_TRAVEL)) {
                dragged = true;
                choice.closeBeats();
            }
            if (dragged) {
                int steps = drag.moveTo(event.getX());
                if (steps != 0) addBeats(steps, true);
            }
            double travel = Math.hypot(event.getX() - downX, event.getY() - downY) * scale;
            if (travel > ViewConfiguration.get(getContext()).getScaledTouchSlop()) held = false;
        }
    }
}
