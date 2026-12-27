package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.audio.Beat;
import com.model90.metronome.audio.BeatPattern;
import com.model90.metronome.digital.BeatRow;
import com.model90.metronome.digital.DisplayArt;
import com.model90.metronome.digital.OledArt;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Colors;
import com.model90.metronome.graphics.Transition;

import java.util.ArrayList;
import java.util.List;

/**
 * What lights up, moves or opens in front of the {@link Console}: the beats, the swinging light, the beat lamps
 * and the popovers. Kept apart from it, so that the console can stay a still picture while the metronome runs.
 */
@SuppressLint("ViewConstructor")
final class ConsoleOverlay extends Panel {

    private static final float DIMMED = 0.22f;

    private final Metronome metronome;
    private final Settings settings;
    private final List<Marker> markers = new ArrayList<>();
    private final Lamp accentLamp;
    private final Lamp beatLamp;
    private final DisplayPart swingLight;
    private final DisplayPart reflection;
    private Console console;
    private DisplayArt art;
    private DrawingFrame frame;
    private int litBeat = -1;
    private float swing;
    private ChoicePopover popover;

    ConsoleOverlay(Context context, Metronome metronome) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        accentLamp = new Lamp(context, true);
        beatLamp = new Lamp(context, false);
        swingLight = new Decoration(context) {
            @Override
            void paint(Canvas canvas) {
                ((OledArt) art).drawSwingLight(canvas);
            }
        };
        reflection = new Decoration(context) {
            @Override
            void paint(Canvas canvas) {
                canvas.translate(-DisplayArt.WIDTH / 2, -art.height() / 2);
                art.drawReflection(canvas);
            }
        };
        for (View part : new View[]{accentLamp, beatLamp, swingLight, reflection}) addView(part);
        swingLight.setVisibility(GONE); // It has no place yet, and Android calls for the first frame before the layout.
    }

    void setConsole(Console console, ConsoleLook look) {
        this.console = console;
        accentLamp.setLook(look);
        beatLamp.setLook(look);
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return console != null;
    }

    @Override
    void arrange() {
        art = console.art();
        frame = console.displayFrame();
        RectF lamps = console.lamps();
        place(accentLamp, lamps.left, lamps.top, px(34), lamps.height());
        place(beatLamp, lamps.right - px(34), lamps.top, px(34), lamps.height());
        accentLamp.setAlpha(settings.beatLamps ? 1 : DIMMED);
        beatLamp.setAlpha(settings.beatLamps ? 1 : DIMMED);
        reflection.place(frame, new RectF(0, 0, DisplayArt.WIDTH, art.height()));
        arrangeMarkers();
        showPlayback();
        if (popover != null) console.placePopover(this, popover);
    }

    private void arrangeMarkers() {
        int count = settings.accents.length;
        while (markers.size() > count) removeView(markers.remove(markers.size() - 1));
        while (markers.size() < count) {
            Marker marker = new Marker(getContext(), markers.size());
            markers.add(marker);
            addView(marker, indexOfChild(swingLight));
        }
        BeatRow row = art.beatRow();
        for (Marker marker : markers) marker.place(row);
    }

    @Override
    boolean letsTouchesThrough() {
        return true;
    }

    /** The moving light is no new content that services for people with disabilities have to look at. */
    @Override
    public void notifySubtreeAccessibilityStateChanged(View child, View source, int changeType) {
        if (source != swingLight) super.notifySubtreeAccessibilityStateChanged(child, source, changeType);
    }

    /* ---------------------------------------------------------------------------- contents */

    /** Shows other beats, accents or texts. */
    void update() {
        if (art == null) return;
        arrangeMarkers();
        if (popover != null) {
            popover.update();
            console.placePopover(this, popover);
        }
    }

    /** The swinging light is hidden while nothing moves, unless the user wants to see it. */
    void showPlayback() {
        boolean visible = art instanceof OledArt && ((OledArt) art).isSwingShown(metronome.isPlaying());
        swingLight.setVisibility(visible ? VISIBLE : GONE);
        if (visible) {
            OledArt oled = (OledArt) art;
            swingLight.place(frame, oled.swingLightX(0), oled.swingLightY(0), OledArt.SWING_LIGHT_RADIUS);
            showSwing(swing);
        }
    }

    void showBeat(Beat beat) {
        litBeat = beat != null ? beat.inBar % settings.accents.length : -1;
        for (Marker marker : markers) marker.setLit(marker.beat == litBeat);
    }

    /** @param swing position of the light from -1 to 1 */
    void showSwing(float swing) {
        this.swing = swing;
        if (swingLight.getVisibility() != VISIBLE) return;
        OledArt oled = (OledArt) art;
        swingLight.setTranslationX((oled.swingLightX(swing) - oled.swingLightX(0)) * frame.unit);
        swingLight.setTranslationY((oled.swingLightY(swing) - oled.swingLightY(0)) * frame.unit);
    }

    /** @param level level of the beat that lights a lamp, {@link BeatPattern#MUTED} for none */
    void showLamps(int level) {
        accentLamp.setLit(level == BeatPattern.ACCENT);
        beatLamp.setLit(level == BeatPattern.NORMAL);
    }

    /** Adds the beats to the parts that keys can reach. */
    void addBeats(ArrayList<View> views, int direction, int focusableMode) {
        for (Marker marker : markers) marker.addFocusables(views, direction, focusableMode);
    }

    /** Opens a popover instead of the one that may be open. */
    void show(ChoicePopover next) {
        if (popover != null) removeView(popover);
        popover = next;
        if (popover == null) return;
        popover.update();
        addView(popover);
        console.placePopover(this, popover);
    }

    ChoicePopover popover() {
        return popover;
    }

    /** Something that cannot be touched. */
    private abstract static class Decoration extends DisplayPart {
        Decoration(Context context) {
            super(context);
        }

        @Override
        final boolean contains(float x, float y) {
            return false;
        }
    }

    /** A beat of the measure. A tap changes its accent. */
    private final class Marker extends DisplayPart {
        /** The finger may miss the circle by this much. */
        private static final float TOLERANCE = 5;

        private final int beat;
        private float radius;
        private boolean lit;

        Marker(Context context, int beat) {
            super(context);
            this.beat = beat;
            lit = beat == litBeat;
            setOnClickListener(view -> metronome.digital.advanceAccent(beat));
        }

        void place(BeatRow row) {
            radius = row.radius;
            place(frame, row.x(beat), row.y, radius + TOLERANCE);
            setContentDescription(metronome.texts().get("BeatsLabel") + " " + (beat + 1) + ": "
                + metronome.digital.accentName(settings.accents[beat]));
        }

        void setLit(boolean lit) {
            if (lit == this.lit) return;
            this.lit = lit;
            invalidate();
        }

        @Override
        boolean contains(float x, float y) {
            return Math.hypot(x, y) <= radius + TOLERANCE;
        }

        @Override
        void paint(Canvas canvas) {
            art.drawBeat(canvas, radius, settings.accents[beat], lit);
        }
    }

    /** One of the two lamps next to the lettering. Its color fades, its glow comes and goes at once. */
    private static final class Lamp extends View {
        private static final float FADE_NANOS = 45e6f;

        private final boolean accent;
        private Box dark;
        private Box bright;
        private int brightColor;
        private boolean lit;
        private int color = ConsoleLook.darkLampColor();
        private int formerColor = color;
        private long changedAt;

        Lamp(Context context, boolean accent) {
            super(context);
            this.accent = accent;
        }

        void setLook(ConsoleLook look) {
            dark = look.darkLamp();
            bright = look.litLamp(accent);
            brightColor = look.lampColor(accent);
            invalidate();
        }

        void setLit(boolean lit) {
            if (lit == this.lit) return;
            this.lit = lit;
            formerColor = color;
            changedAt = System.nanoTime();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float progress = Math.min(1, (System.nanoTime() - changedAt) / FADE_NANOS);
            int target = lit ? brightColor : ConsoleLook.darkLampColor();
            color = Colors.mix(target, Transition.EASE.getInterpolation(progress), formerColor);
            (lit ? bright : dark).fill(color).draw(canvas, 0, 0, getWidth(), getHeight());
            if (progress < 1) postInvalidateOnAnimation();
        }
    }
}
