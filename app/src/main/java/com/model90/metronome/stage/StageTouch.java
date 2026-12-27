package com.model90.metronome.stage;

import static com.model90.metronome.Numbers.clamp;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_X;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_Y;
import static com.model90.metronome.stage.MetronomeArt.WIDTH;

import android.graphics.RectF;
import android.util.SparseArray;
import android.view.MotionEvent;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.touch.Tap;

/**
 * What fingers and a mouse do on the stage: they move the weight, tilt the rod, pull the bell rod out and tap the small
 * parts. Each finger works on its own. All positions are in stage units, unless told otherwise.
 */
final class StageTouch {

    // Areas of the small parts that can be tapped
    private static final RectF MODERN_CLIP = new RectF(208, 36, 252, 78);
    private static final RectF CLASSIC_CLIP = new RectF(188, 49, 272, 93);
    private static final RectF MODERN_KEY = new RectF(372, 492, 452, 560);
    private static final RectF CLASSIC_KEY = new RectF(370, 532, 458, 596);
    private static final RectF MODERN_BELL = new RectF(0, 494, 88, 558);
    private static final RectF CLASSIC_BELL = new RectF(358, 446, 460, 500);
    /** The bell rod before it is pulled. The case, on which nothing can be tapped, hides a part of it. */
    private static final RectF MODERN_BELL_ROD = new RectF(71.5f, 525, 149.5f, 535);
    private static final RectF CLASSIC_BELL_ROD = new RectF(300, 473, 377, 483);

    /** What one finger is doing. */
    private interface Gesture {
        default void move(float x, float y) {
        }

        /** @param lifted false if the touch was taken away, e.g. by the system */
        default void end(float x, float y, boolean lifted) {
        }
    }

    /** A part of the stage. */
    private interface Zone {
        boolean contains(float x, float y);
    }

    private final StageView stage;
    private final LeverLabels labels;
    private final Metronome metronome;
    private final Settings settings;
    private final SparseArray<Gesture> gestures = new SparseArray<>();
    /** Follows the first finger, because no other one can tap. */
    private final Tap tap;

    StageTouch(StageView stage, LeverLabels labels, Metronome metronome) {
        this.stage = stage;
        this.labels = labels;
        this.metronome = metronome;
        settings = metronome.settings;
        tap = new Tap(stage.getContext());
    }

    /* ------------------------------------------------------------------------------ events */

    /** @return whether the event is one that belongs to a touch */
    boolean onTouchEvent(MotionEvent event) {
        int index = event.getActionIndex();
        int finger = event.getPointerId(index);
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) tap.begin(event);
        else tap.follow(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                Gesture gesture = begin(unitX(event, index), unitY(event, index));
                if (gesture != null) gestures.put(finger, gesture);
                return true; // Otherwise no view would hear of further fingers.
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getPointerCount(); i++) {
                    Gesture gesture = gestures.get(event.getPointerId(i));
                    if (gesture != null) gesture.move(unitX(event, i), unitY(event, i));
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                Gesture gesture = gestures.get(finger);
                gestures.remove(finger);
                boolean lifted = (event.getFlags() & MotionEvent.FLAG_CANCELED) == 0;
                if (gesture != null) gesture.end(unitX(event, index), unitY(event, index), lifted);
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                while (gestures.size() > 0) {
                    Gesture gesture = gestures.valueAt(0);
                    gestures.removeAt(0);
                    gesture.end(0, 0, false);
                }
                return true;
            default:
                return false;
        }
    }

    private float unitX(MotionEvent event, int index) {
        return stage.unitX(event.getX(index));
    }

    private float unitY(MotionEvent event, int index) {
        return stage.unitY(event.getY(index));
    }

    /** What a finger is about to do that comes down at this point, or null. */
    private Gesture begin(float x, float y) {
        boolean swingBusy = isBusy(WeightDrag.class) || isBusy(RodTilt.class);
        if (!isRodInFront() && isOnClip(x, y)) return new PartTap(this::isOnClip, metronome::tapClip);
        if (isOnWeight(x, y)) return swingBusy ? null : new WeightDrag(alongRod(x, y), true);
        if (settings.tiltToStart && isOnRod(x, y)) return swingBusy ? null : new RodTilt(x, y);
        if (isRodInFront() && isOnClip(x, y)) return new PartTap(this::isOnClip, metronome::tapClip);
        if (!settings.tiltToStart && isOnScale(x, y)) return swingBusy ? null : new WeightDrag(alongRod(x, y), false);
        if (isOnKey(x, y)) return new PartTap(this::isOnKey, stage::turnKey);
        if (isOnBell(x, y) && !isBusy(BellDrag.class)) return new BellDrag(x, y);
        return null;
    }

    private boolean isBusy(Class<? extends Gesture> kind) {
        for (int i = 0; i < gestures.size(); i++) {
            if (kind.isInstance(gestures.valueAt(i))) return true;
        }
        return false;
    }

    /**
     * The wheel of a mouse over the scale or the pendulum changes the tempo.
     *
     * @return whether it has done so
     */
    boolean onWheel(MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_SCROLL) return false;
        float x = unitX(event, 0);
        float y = unitY(event, 0);
        boolean onClip = !isRodInFront() && isOnClip(x, y);
        boolean onTempo = !onClip && (isOnWeight(x, y) || isOnRod(x, y) || isOnScale(x, y));
        float turn = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
        if (turn == 0 || !onTempo) return false;
        metronome.stepBpm(turn < 0 ? 1 : -1);
        return true;
    }

    /* ------------------------------------------------------------------------------- areas */

    RectF clipArea() {
        return settings.classic ? CLASSIC_CLIP : MODERN_CLIP;
    }

    RectF keyArea() {
        return settings.classic ? CLASSIC_KEY : MODERN_KEY;
    }

    RectF bellArea() {
        return settings.classic ? CLASSIC_BELL : MODERN_BELL;
    }

    private boolean isOnClip(float x, float y) {
        return clipArea().contains(x, y);
    }

    private boolean isOnKey(float x, float y) {
        return keyArea().contains(x, y) || labels.isOnKey(x, y);
    }

    private boolean isOnBell(float x, float y) {
        RectF rod = settings.classic ? CLASSIC_BELL_ROD : MODERN_BELL_ROD;
        return bellArea().contains(x, y) || rod.contains(x - stage.bellShift(), y) || labels.isOnBell(x, y);
    }

    private static boolean isOnScale(float x, float y) {
        float widening = 28 * (y - 82) / 366;
        return y >= 82 && y <= 448 && x >= 144 - widening && x <= 316 + widening;
    }

    private boolean isOnWeight(float x, float y) {
        float along = alongRod(x, y);
        float across = acrossRod(x, y);
        return across >= 192 && across <= 268 && along >= stage.weightY() - 8 && along <= stage.weightY() + 74;
    }

    private boolean isOnRod(float x, float y) {
        float along = alongRod(x, y);
        float across = acrossRod(x, y);
        return across >= 206.2f && across <= 253.8f && along >= 74.9f && along <= 441;
    }

    /** Height of a point on the rod if the pendulum were upright. */
    private float alongRod(float x, float y) {
        double angle = Math.toRadians(-metronome.pendulum.angle());
        return (float) (PIVOT_Y + (x - PIVOT_X) * Math.sin(angle) + (y - PIVOT_Y) * Math.cos(angle));
    }

    private float acrossRod(float x, float y) {
        double angle = Math.toRadians(-metronome.pendulum.angle());
        return (float) (PIVOT_X + (x - PIVOT_X) * Math.cos(angle) - (y - PIVOT_Y) * Math.sin(angle));
    }

    /** As soon as the pendulum is free, rod and weight are in front of the clip. */
    private boolean isRodInFront() {
        return metronome.pendulum.isInFrontOfClip();
    }

    /**
     * Whether rod or weight hide the small parts in an area.
     *
     * @param area in pixels
     */
    boolean hidesParts(RectF area) {
        if (!isRodInFront()) return false;
        return covers(area, this::isOnWeight) || settings.tiltToStart && covers(area, this::isOnRod);
    }

    private boolean covers(RectF area, Zone zone) {
        float left = stage.unitX(area.left);
        float top = stage.unitY(area.top);
        float right = stage.unitX(area.right);
        float bottom = stage.unitY(area.bottom);
        return zone.contains(left, top) && zone.contains(right, top)
            && zone.contains(left, bottom) && zone.contains(right, bottom);
    }

    /* ---------------------------------------------------------------------------- gestures */

    /** A tap on one of the small parts. A mouse has to be released on the part as well. */
    private final class PartTap implements Gesture {
        private final Zone part;
        private final Runnable action;

        PartTap(Zone part, Runnable action) {
            this.part = part;
            this.action = action;
        }

        @Override
        public void end(float x, float y, boolean lifted) {
            boolean stayed = !tap.isMouse() || part.contains(x, y);
            if (lifted && stayed && tap.isPossible()) action.run();
        }
    }

    /** Moving the weight along the rod sets the tempo, at rest as well as while it swings. */
    private final class WeightDrag implements Gesture {
        private static final float NEAR = 48;
        /** Distance of the finger from the top edge of the weight. */
        private final float grip;

        WeightDrag(float along, boolean onWeight) {
            float distance = along - stage.weightY();
            boolean near = onWeight || Math.abs(distance - shape().weightHeight / 2) <= NEAR;
            grip = near ? distance : 14;
            stage.holdWeight(stage.weightY());
            if (!near) moveWeight(along);
        }

        private ModelShape shape() {
            return ModelShape.of(settings.classic);
        }

        @Override
        public void move(float x, float y) {
            moveWeight(alongRod(x, y));
        }

        private void moveWeight(float along) {
            float to = shape().clampToScale(along - grip);
            if (to == stage.weightY()) return;
            stage.holdWeight(to);
            metronome.setBpm(shape().bpmAt(to));
        }

        @Override
        public void end(float x, float y, boolean lifted) {
            if (lifted) move(x, y);
            stage.releaseWeight();
        }
    }

    /** Tilting the rod to the side and letting go starts the metronome. */
    private final class RodTilt implements Gesture {

        RodTilt(float x, float y) {
            metronome.beginTilt(angleTo(x, y));
        }

        private double angleTo(float x, float y) {
            return Math.toDegrees(Math.atan2(x - PIVOT_X, Math.max(40, PIVOT_Y - y)));
        }

        @Override
        public void move(float x, float y) {
            metronome.tilt(angleTo(x, y));
            stage.showTilt();
        }

        @Override
        public void end(float x, float y, boolean lifted) {
            if (lifted) move(x, y);
            metronome.endTilt(lifted);
        }
    }

    /** Pulling the bell rod out adds beats between two bells; a tap goes on to the next setting. */
    private final class BellDrag implements Gesture {
        private final float startX;
        private final float startY;
        private final boolean extended = settings.extendedBell;
        private final int startStep = settings.bellStep();
        /** How far the finger has to travel for one step. */
        private final float stepLength;
        private boolean moved;

        BellDrag(float x, float y) {
            startX = x;
            startY = y;
            // Distances in dp, so that the steps feel the same at any size of the metronome
            float dp = stage.unitsPerDp();
            float room = (stage.bellDirection() < 0 ? x : WIDTH - x) / dp - 6;
            int remaining = Math.max(1, settings.bellSteps().length - 1 - startStep);
            stepLength = dp * Math.max(2, Math.min(extended ? 7 : 12, Math.max(14, room) / remaining));
        }

        @Override
        public void move(float x, float y) {
            if (settings.extendedBell != extended) return;
            float pulled = (x - startX) * stage.bellDirection();
            if (!moved && Math.hypot(pulled, y - startY) < 5 * stage.unitsPerDp()) return;
            moved = true;
            int[] steps = settings.bellSteps();
            int step = startStep + Math.round(Math.abs(pulled) / stepLength) * (pulled < 0 ? -1 : 1);
            metronome.setBellBeats(steps[clamp(step, 0, steps.length - 1)]);
        }

        @Override
        public void end(float x, float y, boolean lifted) {
            if (!lifted || settings.extendedBell != extended) return;
            move(x, y);
            if (!moved) metronome.advanceBell();
        }
    }
}
