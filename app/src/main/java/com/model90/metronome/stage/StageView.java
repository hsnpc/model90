package com.model90.metronome.stage;

import static com.model90.metronome.Numbers.between;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.stage.MetronomeArt.HEIGHT;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_X;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_Y;
import static com.model90.metronome.stage.MetronomeArt.WIDTH;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

import com.model90.metronome.Metronome;
import com.model90.metronome.Pendulum;
import com.model90.metronome.Settings;
import com.model90.metronome.Settings.Shadows;
import com.model90.metronome.Texts;
import com.model90.metronome.Theme;
import com.model90.metronome.graphics.Colors;
import com.model90.metronome.graphics.FrameLoop;
import com.model90.metronome.graphics.Scene;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;
import com.model90.metronome.graphics.Textures;
import com.model90.metronome.graphics.Transition;
import com.model90.metronome.touch.TouchAid.Touchable;

/**
 * The mechanical metronome with all its moving parts. It fills the whole window, because levers, labels and
 * shadows reach beyond the box between the control cards that the metronome is fitted into.
 *
 * <p>The picture is split into layers. Those that rarely change are kept as textures; while the pendulum
 * swings only its rotation and its shadow are updated. {@link StageTouch} handles the touches.
 */
@SuppressLint("ViewConstructor")
public final class StageView extends ViewGroup implements Metronome.Listener, Touchable {

    private static final int KEY_TURN_MS = 380;
    private static final Interpolator KEY_SPRING = new PathInterpolator(0.34f, 1.56f, 0.64f, 1);
    /** Resolution of the simple shadow in pixels per dp. Enlarging it blends its outlines into a soft edge. */
    private static final float SOFT_DETAIL = 1.75f;
    /** Space between the labels and the edge of the stage box in dp. */
    private static final float LABEL_MARGIN = 6;

    /** A view that shows a part of the stage, given in stage units. */
    private abstract class Layer extends View {
        final RectF part;
        /** Share of the resolution of the screen at which the layer is drawn. */
        private float detail = 1;

        Layer(float left, float top, float right, float bottom, boolean keepAsTexture) {
            super(StageView.this.getContext());
            part = new RectF(left, top, right, bottom);
            if (keepAsTexture) Textures.keepPictureOf(this);
        }

        final void place() {
            int left = (int) Math.floor(toX(part.left));
            int top = (int) Math.floor(toY(part.top));
            int width = (int) Math.ceil((toX(part.right) - left) * detail);
            int height = (int) Math.ceil((toY(part.bottom) - top) * detail);
            layout(left, top, left + width, top + height);
            invalidate();
        }

        /** Draws the layer at a lower resolution and enlarges the picture. */
        final void setDetail(float detail) {
            this.detail = detail;
            setLayerType(detail < 1 ? LAYER_TYPE_HARDWARE : LAYER_TYPE_NONE, null);
            setPivotX(0);
            setPivotY(0);
            setScaleX(1 / detail);
            setScaleY(1 / detail);
            place();
        }

        @Override
        protected final void onDraw(Canvas canvas) {
            canvas.scale(detail, detail);
            canvas.translate(toX(0) - getLeft(), toY(0) - getTop());
            canvas.scale(scale, scale);
            paint(canvas);
        }

        abstract void paint(Canvas canvas);
    }

    /**
     * Tells services for people with disabilities about a small part of the drawing, and where touches nearby
     * are meant to go. The touches themselves are left to the stage.
     */
    private final class Handle extends View {

        Handle(Runnable action) {
            super(StageView.this.getContext());
            setOnClickListener(view -> action.run());
            setFocusable(false);
            setSoundEffectsEnabled(false);
        }

        void place(RectF part) {
            layout(Math.round(toX(part.left)), Math.round(toY(part.top)),
                Math.round(toX(part.right)), Math.round(toY(part.bottom)));
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return false;
        }

        @Override
        public CharSequence getAccessibilityClassName() {
            return "android.widget.Button";
        }
    }

    private final Metronome metronome;
    private final Settings settings;
    private final LeverLabels labels;
    private final StageTouch touch;
    private final float density;
    private final FrameLoop frames = new FrameLoop(this, this::onFrame);

    // Position of the drawing: stage unit (0,0) in pixels, and pixels per unit
    private final RectF box = new RectF();
    private float originX;
    private float originY;
    private float scale = 1;

    private MetronomeArt art;
    private ScaleArt scaleArt;
    private PendulumArt pendulumArt;
    private SimpleShadow simpleShadow;
    private ComplexShadow complexShadow;
    private ModelShape shape;
    private Theme theme;
    private String artKey = "";

    private final Transition keyTurn = new Transition(this, KEY_TURN_MS, new LinearInterpolator());
    private float keyFlip = 1;

    /** Where the finger holds the weight; NaN while the weight rests on its tempo. */
    private float heldWeightY = Float.NaN;
    private boolean inFront;

    private final Layer floorLayer = new Layer(-160, 420, 760, 700, false) {
        @Override
        void paint(Canvas canvas) {
            if (complexShadow != null) complexShadow.drawFloor(canvas);
        }
    };

    private final Layer leverLayer = new Layer(-64, 432, 532, 646, true) {
        @Override
        void paint(Canvas canvas) {
            paintLevers(canvas);
        }
    };

    private final Layer caseLayer = new Layer(94, 14, 366, 460, true) {
        @Override
        void paint(Canvas canvas) {
            art.housing.draw(canvas);
            scaleArt.draw(canvas, settings.bpm, settings.snap);
        }
    };

    private final Layer shadowLayer = new Layer(96, 32, 364, 458, false) {
        @Override
        void paint(Canvas canvas) {
            if (complexShadow != null) complexShadow.drawInterior(canvas);
            else if (simpleShadow != null) {
                simpleShadow.draw(canvas, metronome.pendulum.angle(), metronome.pendulum.release(), weightY());
            }
        }
    };

    private final Layer clipLayer = new Layer(186, 32, 274, 98, true) {
        @Override
        void paint(Canvas canvas) {
            if (!inFront && settings.shadows != Shadows.OFF) art.clipContact.draw(canvas);
            art.clip.draw(canvas);
        }
    };

    private final Layer rodLayer = new Layer(186, 48, 274, 492, true) {
        @Override
        void paint(Canvas canvas) {
            pendulumArt.draw(canvas, weightY());
        }
    };

    private final Layer frontLayer = new Layer(68, 432, 392, 618, true) {
        @Override
        void paint(Canvas canvas) {
            art.front.draw(canvas);
        }
    };

    private final Layer tagLayer = new Layer(180, 70, 280, 400, false) {
        private final Scene frame = new Scene();
        private final TextStyle text = TextStyle.sans(700, 11.5).color(Colors.hex("fde68a")).anchor(Anchor.MIDDLE);

        {
            frame.rect(-46, -34, 92, 24, 7).fill(rgba(17, 19, 24, 0.94)).stroke(rgba(251, 191, 36, 0.65), 1.1);
        }

        @Override
        void paint(Canvas canvas) {
            if (!isWeightHeld()) return;
            canvas.translate(PIVOT_X, Math.max(shape.highestLabelY, weightY() - 10));
            frame.draw(canvas);
            text.draw(canvas, settings.bpm + " BPM", 0, -18);
        }
    };

    /** Drawing order with the rod held by the clip, and with the rod standing free in front of it. */
    private final Layer[] latchedOrder =
        {floorLayer, leverLayer, caseLayer, shadowLayer, rodLayer, clipLayer, frontLayer, tagLayer};
    private final Layer[] freeOrder =
        {floorLayer, leverLayer, caseLayer, shadowLayer, clipLayer, rodLayer, frontLayer, tagLayer};

    private final Handle clipHandle;
    private final Handle keyHandle;
    private final Handle bellHandle;

    public StageView(Context context, Metronome metronome) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        density = getResources().getDisplayMetrics().density;
        labels = new LeverLabels(metronome);
        touch = new StageTouch(this, labels, metronome);
        setChildrenDrawingOrderEnabled(true);
        for (Layer layer : latchedOrder) addView(layer);
        clipHandle = new Handle(metronome::tapClip);
        keyHandle = new Handle(this::turnKey);
        bellHandle = new Handle(metronome::advanceBell);
        for (Handle handle : new Handle[]{clipHandle, keyHandle, bellHandle}) addView(handle);
        metronome.addListener(this);
        updateArt();
    }

    /* ------------------------------------------------------------------------------ layout */

    /** The box between the control cards, in pixels of this view. */
    public void setBox(float left, float top, float right, float bottom) {
        if (box.left == left && box.top == top && box.right == right && box.bottom == bottom) return;
        box.set(left, top, right, bottom);
        arrange();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        // The layers follow the box, not the size of the view.
    }

    private void arrange() {
        float fit = Math.min(box.width() / WIDTH, Math.max(1, box.height() - 4 * density) / HEIGHT);
        scale = fit * settings.sizePercent / 100;
        originX = box.centerX() - WIDTH / 2 * scale;
        originY = box.centerY() - HEIGHT / 2 * scale;
        for (Layer layer : latchedOrder) layer.place();
        placeHandles();
        rodLayer.setPivotX(toX(PIVOT_X) - rodLayer.getLeft());
        rodLayer.setPivotY(toY(PIVOT_Y) - rodLayer.getTop());
        if (complexShadow != null) complexShadow.setScale(scale, density);
        updateLabels();
        showPose();
    }

    private void placeHandles() {
        clipHandle.place(touch.clipArea());
        keyHandle.place(touch.keyArea());
        bellHandle.place(touch.bellArea());
    }

    private float toX(float unit) {
        return originX + unit * scale;
    }

    private float toY(float unit) {
        return originY + unit * scale;
    }

    /** Turns a position in pixels of this view into stage units. */
    float unitX(float x) {
        return (x - originX) / scale;
    }

    float unitY(float y) {
        return (y - originY) / scale;
    }

    float unitsPerDp() {
        return density / scale;
    }

    @Override
    protected int getChildDrawingOrder(int childCount, int position) {
        if (position >= latchedOrder.length) return position;
        Layer layer = (inFront ? freeOrder : latchedOrder)[position];
        for (int i = 0; i < latchedOrder.length; i++) {
            if (latchedOrder[i] == layer) return i;
        }
        return position;
    }

    /* ------------------------------------------------------------------------- appearance */

    @Override
    public void onMetronomeChanged(int what) {
        if ((what & Metronome.LOOK) != 0) updateArt();
        if ((what & Metronome.SIZE) != 0) arrange();
        if ((what & (Metronome.BELL | Metronome.PLAYBACK | Metronome.LANGUAGE)) != 0) updateLabels();
        if ((what & Metronome.BELL) != 0 && complexShadow != null) {
            complexShadow.setBellPull(bellPull());
            floorLayer.invalidate();
        }
        if ((what & (Metronome.TEMPO | Metronome.SNAP)) != 0) {
            caseLayer.invalidate();
            showWeight();
        }
        if ((what & Metronome.PLAYBACK) != 0) {
            showPose();
            frames.start();
        }
    }

    private void updateArt() {
        theme = new Theme(settings);
        shape = ModelShape.of(settings.classic);
        String key = settings.classic + "|" + settings.background() + "|" + settings.body + "|" + settings.wood + "|"
            + settings.parts + "|" + settings.shadows + "|" + settings.tempoMarkings;
        if (!key.equals(artKey)) {
            artKey = key;
            boolean simple = settings.shadows == Shadows.SIMPLE;
            boolean complex = settings.shadows == Shadows.COMPLEX;
            art = new MetronomeArt(theme, simple, complex, settings.tempoMarkings);
            scaleArt = new ScaleArt(theme, settings.tempoMarkings);
            simpleShadow = simple ? new SimpleShadow(theme) : null;
            complexShadow = complex ? new ComplexShadow(theme, settings.tempoMarkings) : null;
            if (complex) {
                complexShadow.setBellPull(bellPull());
                if (!box.isEmpty()) complexShadow.setScale(scale, density); // Otherwise the first layout sets it.
            }
            shadowLayer.setDetail(simple ? Math.min(1, SOFT_DETAIL / density) : 1);
            placeHandles();
        }
        pendulumArt = new PendulumArt(settings, isWeightHeld());
        updateLabels();
        for (Layer layer : latchedOrder) layer.invalidate();
        showPose();
    }

    /** Distance by which the bell rod is pulled out. */
    private float bellPull() {
        float longest = settings.extendedBell ? 53.5f : 27.5f;
        return longest * settings.bellStep() / (settings.bellSteps().length - 1);
    }

    /** Direction in which the bell rod is pulled: -1 to the left, 1 to the right. */
    int bellDirection() {
        return art.bellDirection;
    }

    /** Distance of the bell rod from its place at rest, negative to the left. */
    float bellShift() {
        return art.bellDirection * bellPull();
    }

    private void updateLabels() {
        if (scale <= 0) return;
        labels.update(art, theme, labelRoom(art.bellLabelX, art.bellDirection), labelRoom(art.keyLabelX, 1));
        leverLayer.invalidate();
        describe();
    }

    /**
     * Width up to the edge of the stage box for a label that starts at the given place.
     *
     * @param direction in which it runs, -1 to the left or 1 to the right
     */
    private float labelRoom(float start, int direction) {
        float margin = LABEL_MARGIN * density;
        float room = direction < 0 ? toX(start) - box.left - margin : box.right - margin - toX(start);
        return room / scale;
    }

    private void describe() {
        Texts texts = metronome.texts();
        setContentDescription(texts.get("Model 90 pendulum metronome"));
        clipHandle.setContentDescription(texts.get("Pendulum clip: latch or release"));
        keyHandle.setContentDescription(texts.get("Winding key: start or stop"));
        bellHandle.setContentDescription(texts.get("{description}. Tap to cycle or drag to adjust.",
            "description", metronome.bellDescription()));
    }

    private void paintLevers(Canvas canvas) {
        art.ground.draw(canvas);

        canvas.save();
        canvas.translate(bellShift(), 0);
        art.bellRod.draw(canvas);
        canvas.restore();
        art.bellMount.draw(canvas);
        labels.drawBell(canvas);

        art.keyShaft.draw(canvas);
        canvas.save();
        canvas.scale(1, keyFlip, 0, art.keyCenterY);
        art.keyWing.draw(canvas);
        canvas.restore();
        art.keyMount.draw(canvas);
        labels.drawKey(canvas);
    }

    /* ----------------------------------------------------------------------------- weight */

    /** Height of the top edge of the weight, where a finger holds it or where it marks the tempo. */
    float weightY() {
        return isWeightHeld() ? heldWeightY : shape.yOf(settings.bpm);
    }

    private boolean isWeightHeld() {
        return !Float.isNaN(heldWeightY);
    }

    /** Shows the weight in the grip of a finger, wherever that takes it. */
    void holdWeight(float y) {
        if (!isWeightHeld()) pendulumArt = new PendulumArt(settings, true);
        heldWeightY = y;
        showWeight();
    }

    /** Lets the weight snap to the place that marks the tempo. */
    void releaseWeight() {
        heldWeightY = Float.NaN;
        pendulumArt = new PendulumArt(settings, false);
        showWeight();
    }

    private void showWeight() {
        rodLayer.invalidate();
        tagLayer.invalidate();
        castShadow();
    }

    /* ----------------------------------------------------------------------------- motion */

    /** Shows the rod where a finger has moved it to, and lets it come out of the clip. */
    void showTilt() {
        showPose();
        frames.start();
    }

    private void showPose() {
        rodLayer.setRotation(metronome.pendulum.angle());
        if (metronome.pendulum.isInFrontOfClip() != inFront) {
            inFront = !inFront;
            clipLayer.invalidate();
            invalidate();
        }
        castShadow();
    }

    private void castShadow() {
        if (complexShadow != null) {
            complexShadow.update(metronome.pendulum.angle(), metronome.pendulum.release(), weightY());
            floorLayer.invalidate();
        }
        shadowLayer.invalidate();
    }

    private boolean onFrame(long shownAt) {
        Pendulum.Step step = metronome.advancePendulum(shownAt);
        metronome.advanceLamps(shownAt);
        if (step.moved || !step.running) showPose();
        return step.running;
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        frames.start();
    }

    /** Starts or stops the metronome with a turn of the winding key. */
    public void turnKey() {
        metronome.togglePlay();
        keyTurn.start(this::showKeyTurn);
    }

    /** The wing of the key folds, shows its other side and springs back. */
    private void showKeyTurn(float progress) {
        if (progress < 0.40f) keyFlip = spring(1, 0.22f, progress / 0.40f);
        else if (progress < 0.75f) keyFlip = spring(0.22f, -0.92f, (progress - 0.40f) / 0.35f);
        else keyFlip = spring(-0.92f, 1, (progress - 0.75f) / 0.25f);
        leverLayer.invalidate();
        if (complexShadow != null) {
            complexShadow.setKeyFlip(keyFlip);
            floorLayer.invalidate();
        }
    }

    private static float spring(float from, float to, float progress) {
        return between(from, to, KEY_SPRING.getInterpolation(progress));
    }

    /** The motion of the drawing is no new content that services for people with disabilities have to look at. */
    @Override
    public void notifySubtreeAccessibilityStateChanged(View child, View source, int changeType) {
        if (!(source instanceof Layer)) super.notifySubtreeAccessibilityStateChanged(child, source, changeType);
    }

    /* ------------------------------------------------------------------------------- touch */

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return touch.onTouchEvent(event) || super.onTouchEvent(event);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        return touch.onWheel(event) || super.onGenericMotionEvent(event);
    }

    @Override
    public boolean hidesParts(RectF area) {
        return touch.hidesParts(area);
    }
}
