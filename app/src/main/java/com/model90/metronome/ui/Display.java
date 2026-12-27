package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.MotionEvent;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.digital.DisplayArt;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Transition;
import com.model90.metronome.touch.Tap;

/**
 * The OLED or LCD of the console in its bezel: everything on it that stands still, and the areas for setting the tempo,
 * the rhythm and the volume. The beats and the moving light are part of {@link ConsoleOverlay}.
 */
abstract class Display extends Panel {

    /** Travel on the screen that changes the volume by one percent, in dp. */
    private static final float VOLUME_STEP = 1.8f;
    private static final int PRESS_MS = 80;
    private static final float PRESSED_ALPHA = 0.68f;

    final Metronome metronome;
    final Settings settings;
    private final DisplayPart rhythm;
    private final DisplayPart volume;
    private ConsoleLook look;
    private Box bezel;
    private Box glass;
    private final RectF glassArea = new RectF();
    private DisplayArt art;
    private boolean artOutdated;
    private DrawingFrame frame;

    Display(Context context, Metronome metronome) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        rhythm = new RhythmArea(context);
        volume = new VolumeArea(context);
        addView(rhythm);
        addView(volume);
    }

    final void setLook(ConsoleLook look) {
        this.look = look;
        bezel = look.bezel();
        glass = look.glass();
        artOutdated = true;
    }

    /** Shows a new tempo or volume. */
    final void update() {
        setContentDescription(settings.digitalBpm + " BPM");
        invalidate();
    }

    final void showRhythm() {
        rhythm.invalidate();
    }

    final DisplayArt art() {
        return art;
    }

    /** Where the drawing lies on the panel that contains this one. */
    final DrawingFrame frameOutside() {
        return frame.movedBy(getLeft(), getTop());
    }

    /* ----------------------------------------------------------------------------- layout */

    /** Width of the bezel around the glass in pixels. */
    abstract float bezelWidth();

    /** @param dpPerUnit size of a unit of the drawing */
    abstract DisplayArt createArt(ConsoleLook look, float dpPerUnit);

    abstract void arrangeAreas(DrawingFrame frame);

    @Override
    final boolean isReady() {
        return look != null;
    }

    @Override
    final void arrange() {
        glassArea.set(snapped(bezelWidth(), bezelWidth(), width() - 2 * bezelWidth(), height() - 2 * bezelWidth()));
        float formerUnit = frame != null ? frame.unit : 0;
        frame = new DrawingFrame(glassArea, DisplayArt.WIDTH, artHeight());
        if (artOutdated || frame.unit != formerUnit) art = createArt(look, frame.unit / density);
        artOutdated = false;
        rhythm.place(frame, art.rhythmArea);
        rhythm.setContentDescription(metronome.texts().get("Next rhythm"));
        volume.place(frame, art.volumeArea);
        arrangeAreas(frame);
        invalidate();
    }

    abstract float artHeight();

    @Override
    final void paint(Canvas canvas) {
        bezel.draw(canvas, 0, 0, getWidth(), getHeight());
        glass.draw(canvas, glassArea.left, glassArea.top, glassArea.right, glassArea.bottom);
        frame.applyTo(canvas);
        art.draw(canvas, metronome.isPlaying());
    }

    /* ------------------------------------------------------------------------ touch areas */

    /** The symbol of the rhythm; a tap goes on to the next one. */
    private final class RhythmArea extends DisplayPart {
        private final PressEffect pressEffect = new PressEffect(this, this::showPressed);
        private final Transition press = new Transition(this, PRESS_MS);

        RhythmArea(Context context) {
            super(context);
            setOnClickListener(view -> metronome.digital.stepRhythm(1));
        }

        @Override
        void paint(Canvas canvas) {
            art.drawRhythm(canvas);
        }

        @Override
        protected void dispatchSetPressed(boolean pressed) {
            pressEffect.setPressed(pressed);
        }

        private void showPressed(boolean pressed) {
            float from = getAlpha();
            float to = pressed ? PRESSED_ALPHA : 1;
            press.start(progress -> setAlpha(from + (to - from) * progress));
        }
    }

    private final class VolumeArea extends DragArea {
        private final SidewaysDrag drag = new SidewaysDrag();

        VolumeArea(Context context) {
            super(context);
        }

        @Override
        void begin(float x, float y) {
            drag.begin(x, unitsFor(VOLUME_STEP));
        }

        @Override
        void follow(float x, float y) {
            int volume = Math.max(0, Math.min(Settings.MAX_VOLUME, settings.volume + drag.moveTo(x)));
            if (volume != settings.volume) metronome.setVolume(volume);
        }
    }

    /** A button that is part of the drawing. */
    @SuppressLint("ViewConstructor")
    static final class RoundButton extends PushButton {
        RoundButton(Context context) {
            super(context);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            float radius = getWidth() / 2f;
            boolean outside = Math.hypot(event.getX() - radius, event.getY() - radius) > radius;
            if (outside && event.getActionMasked() == MotionEvent.ACTION_DOWN) return false;
            return super.onTouchEvent(event);
        }

        /** The display keeps hold of a finger, wherever it goes. */
        @Override
        boolean hasLeft(MotionEvent event) {
            return Tap.isMouse(event) && super.hasLeft(event);
        }

        @Override
        void showPressed(boolean pressed) {
            // The drawing does not change
        }
    }
}
