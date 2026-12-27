package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.RectF;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.digital.DisplayArt;
import com.model90.metronome.digital.OledArt;
import com.model90.metronome.touch.TouchAid.Touchable;

/** The OLED. The tempo is set with the ring around it, as with a dial, or with the bar at the bottom. */
@SuppressLint("ViewConstructor")
final class OledDisplay extends Display {

    private static final int RANGE = Settings.MAX_DIGITAL_BPM - Settings.MIN_DIGITAL_BPM;

    private final PushButton slower;
    private final PushButton faster;
    private final DisplayPart dial;
    private final DisplayPart bar;
    private OledArt art;

    OledDisplay(Context context, Metronome metronome) {
        super(context, metronome);
        dial = new Dial(context);
        bar = new Bar(context);
        slower = ConsoleKey.repeating(new RoundButton(context), amount -> metronome.digital.stepBpm(-amount));
        faster = ConsoleKey.repeating(new RoundButton(context), amount -> metronome.digital.stepBpm(amount));
        addView(dial);
        addView(bar);
        addView(slower);
        addView(faster);
    }

    @Override
    float bezelWidth() {
        return hairline() + px(4);
    }

    @Override
    float artHeight() {
        return OledArt.HEIGHT;
    }

    @Override
    DisplayArt createArt(ConsoleLook look, float dpPerUnit) {
        art = new OledArt(settings, look.theme, dpPerUnit);
        return art;
    }

    @Override
    void arrangeAreas(DrawingFrame frame) {
        dial.place(frame, OledArt.DIAL_X, art.dialY(), art.ringRadius());
        bar.place(frame, art.barArea);
        bar.setVisibility(settings.oledTempoBar ? VISIBLE : GONE);
        place(slower, art.slower, frame);
        place(faster, art.faster, frame);
        slower.setContentDescription(metronome.texts().get("Decrease tempo (↓)"));
        faster.setContentDescription(metronome.texts().get("Increase tempo (↑)"));
    }

    private void place(PushButton button, RectF area, DrawingFrame frame) {
        place(button, frame.x(area.left), frame.y(area.top), area.width() * frame.unit, area.height() * frame.unit);
    }

    /** The ring jumps to the tempo that is touched and follows the finger, even if it leaves the ring. */
    private final class Dial extends DragArea implements Touchable {
        /** Below the scale, this far from the top to either side, there is no tempo. */
        private static final float DEAD_END = 148;
        private static final int MIDDLE_BPM = 165;

        Dial(Context context) {
            super(context);
        }

        @Override
        public boolean takesTouches() {
            return true;
        }

        @Override
        boolean contains(float x, float y) {
            return art.isOnRing(x, y);
        }

        @Override
        void begin(float x, float y) {
            if (hasTempo(x, y)) follow(x, y);
        }

        @Override
        void follow(float x, float y) {
            if (hasTempo(x, y)) {
                double end = OledArt.DIAL_END;
                double turned = Math.max(-end, Math.min(end, degrees(x, y))) + end;
                metronome.digital.turnTo(Settings.MIN_DIGITAL_BPM + turned / (2 * end) * RANGE, false);
            } else {
                boolean fast = settings.digitalBpm > MIDDLE_BPM;
                metronome.digital.turnTo(fast ? Settings.MAX_DIGITAL_BPM : Settings.MIN_DIGITAL_BPM, false);
            }
        }

        private boolean hasTempo(float x, float y) {
            return Math.abs(degrees(x, y)) <= DEAD_END;
        }

        /** Direction as seen from the middle of the dial: 0 at the top, negative to the left. */
        private double degrees(float x, float y) {
            return Math.toDegrees(Math.atan2(x, -y));
        }
    }

    private final class Bar extends DragArea {
        Bar(Context context) {
            super(context);
        }

        @Override
        void begin(float x, float y) {
            follow(x, y);
        }

        @Override
        void follow(float x, float y) {
            float position = (x + art.barArea.centerX() - OledArt.BAR_LEFT) / OledArt.BAR_WIDTH;
            float ratio = Math.max(0, Math.min(1, position));
            metronome.digital.turnTo(Settings.MIN_DIGITAL_BPM + ratio * RANGE, false);
        }
    }
}
