package com.model90.metronome.stage;

import static com.model90.metronome.Numbers.between;
import static com.model90.metronome.graphics.Colors.rgba;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_X;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_Y;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.SparseArray;

import com.model90.metronome.Settings.Background;
import com.model90.metronome.Theme;
import com.model90.metronome.graphics.Blur;
import com.model90.metronome.graphics.SvgPath;

/**
 * Shadows of a single lamp at the upper left: on the desk those of the case, the levers and the pendulum, and
 * inside the case those of rod, weight and clip.
 *
 * <p>Every part is projected as a solid body. The higher a part, the softer its shadow. Blurred shapes are
 * drawn into small masks, which works alike on all versions of Android, and enlarged on the screen.
 */
final class ComplexShadow {

    // Direction of the light
    private static final double AZIMUTH = Math.toRadians(-28);
    private static final double ELEVATION = Math.toRadians(48);
    private static final double SOFTNESS = 0.70;
    private static final double CASE_ELEVATION = Math.max(0.08, ELEVATION - 0.40);
    private static final double CASE_LIGHT_X = -Math.tan(AZIMUTH) * 0.88;
    private static final double CASE_LIGHT_Y = Math.tan(CASE_ELEVATION) / Math.cos(AZIMUTH) * 0.74;
    private static final double DESK_X_PER_HEIGHT = -Math.sin(AZIMUTH) / Math.tan(ELEVATION);
    private static final double DESK_Z_PER_HEIGHT = Math.cos(AZIMUTH) / Math.tan(ELEVATION);

    /** Parts of the stage that can receive shadow. */
    private static final RectF DESK = new RectF(-160, 420, 760, 700);
    private static final RectF INTERIOR = new RectF(96, 32, 364, 458);

    private static final double CASE_DEPTH = 122;
    private static final CaseSurface[] CASE_SURFACES = CaseSurface.values();
    private static final float DESK_Y = 612;

    // Resolution of the masks, in pixels per dp
    private static final float DESK_DETAIL = 1.35f;
    private static final float INTERIOR_DETAIL = 1.75f;
    /** Number of pieces in which the shadow of the rod is drawn. */
    private static final int ROD_PIECES = 6;

    /** A mask for blurred black shapes that covers one of the parts. */
    private static final class Mask {
        /** Steps between the blurs that are told apart, per pixel of their radius. */
        private static final int BLUR_STEPS = 16;
        private static final PorterDuffXfermode ADD = new PorterDuffXfermode(PorterDuff.Mode.ADD);

        private final RectF area;
        private Bitmap bitmap;
        private Canvas canvas;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint copy = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final SparseArray<BlurMaskFilter> blurs = new SparseArray<>();
        private float pixelsPerUnit = 1;
        /** From stage units to pixels. A blur counts in pixels only while the canvas itself is not scaled. */
        private final Matrix toPixels = new Matrix();
        private final Path pixels = new Path();
        private final RectF rect = new RectF();

        Mask(RectF area) {
            this.area = area;
        }

        void resize(float detail) {
            int width = Math.max(1, Math.round(area.width() * detail));
            int height = Math.max(1, Math.round(area.height() * detail));
            pixelsPerUnit = width / area.width();
            if (bitmap != null && bitmap.getWidth() == width && bitmap.getHeight() == height) return;
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8);
            canvas = new Canvas(bitmap);
            toPixels.setTranslate(-area.left, -area.top);
            toPixels.postScale(pixelsPerUnit, height / area.height());
        }

        void clear() {
            bitmap.eraseColor(0);
        }

        /** @param sigma width of the blur in units; {@code leastPixels} keeps it from getting too sharp */
        void blur(double sigma, double leastPixels) {
            float radius = Blur.radius((float) Math.max(leastPixels, sigma * pixelsPerUnit));
            paint.setMaskFilter(blur(Math.round(radius * BLUR_STEPS)));
        }

        private BlurMaskFilter blur(int steps) {
            if (steps <= 0) return null;
            BlurMaskFilter filter = blurs.get(steps);
            if (filter == null) {
                filter = new BlurMaskFilter(steps / (float) BLUR_STEPS, BlurMaskFilter.Blur.NORMAL);
                blurs.put(steps, filter);
            }
            return filter;
        }

        void opacity(double opacity) {
            paint.setAlpha((int) Math.round(opacity * 255));
        }

        /** Limits everything up to {@link #endClip} to an area. */
        void clip(Path path) {
            canvas.save();
            path.transform(toPixels, pixels);
            canvas.clipPath(pixels);
        }

        void endClip() {
            canvas.restore();
        }

        void fill(Path path) {
            path.transform(toPixels, pixels);
            canvas.drawPath(pixels, paint);
        }

        void fill(float x, float y, float width, float height) {
            rect.set(x, y, x + width, y + height);
            toPixels.mapRect(rect);
            canvas.drawRect(rect, paint);
        }

        /**
         * Fills a long quadrangle piece by piece. A blur takes time for the whole rectangle around a shape, which
         * is large around a slanted one. Blurred pieces add up to the blurred whole.
         */
        void fillInPieces(Outline outline, int count) {
            paint.setXfermode(ADD);
            for (int i = 0; i < count; i++) fill(outline.slice(i / (float) count, (i + 1) / (float) count));
            paint.setXfermode(null);
        }

        void drawTo(Canvas target) {
            target.drawBitmap(bitmap, null, area, copy);
        }
    }

    /** Corner points of a projected body and the outline around them. */
    private static final class Outline {
        private final float[] x = new float[40];
        private final float[] y = new float[40];
        private final int[] hull = new int[41];
        private int count;
        final Path path = new Path();

        Outline begin() {
            count = 0;
            return this;
        }

        void add(double px, double py) {
            x[count] = (float) px;
            y[count++] = (float) py;
        }

        /** A corner given by its place on the desk grid: sideways, height above the desk, towards the viewer. */
        Outline onDesk(double side, double height, double front) {
            double behind = CASE_DEPTH - (front - height * DESK_Z_PER_HEIGHT);
            double perspective = 1420 / Math.max(400, 1420 + behind * 0.62);
            add(PIVOT_X + (side + height * DESK_X_PER_HEIGHT) * perspective, DESK_Y - behind * 0.1564 * perspective);
            return this;
        }

        /** Connects the points in the order they were added. */
        Path polygon() {
            path.rewind();
            for (int i = 0; i < count; i++) line(i, i == 0);
            path.close();
            return path;
        }

        /** The part between two shares of the length of a quadrangle, from its first two points to the others. */
        Path slice(float from, float to) {
            path.rewind();
            path.moveTo(between(x[0], x[3], from), between(y[0], y[3], from));
            path.lineTo(between(x[1], x[2], from), between(y[1], y[2], from));
            path.lineTo(between(x[1], x[2], to), between(y[1], y[2], to));
            path.lineTo(between(x[0], x[3], to), between(y[0], y[3], to));
            path.close();
            return path;
        }

        /** The convex outline around all points. */
        Path around() {
            for (int i = 1; i < count; i++) {
                float px = x[i];
                float py = y[i];
                int j = i - 1;
                while (j >= 0 && (x[j] > px || (x[j] == px && y[j] > py))) {
                    x[j + 1] = x[j];
                    y[j + 1] = y[j];
                    j--;
                }
                x[j + 1] = px;
                y[j + 1] = py;
            }
            int size = 0;
            for (int i = 0; i < count; i++) {
                while (size >= 2 && turn(hull[size - 2], hull[size - 1], i) <= 0) size--;
                hull[size++] = i;
            }
            int lower = size + 1;
            for (int i = count - 2; i >= 0; i--) {
                while (size >= lower && turn(hull[size - 2], hull[size - 1], i) <= 0) size--;
                hull[size++] = i;
            }
            path.rewind();
            for (int i = 0; i < size - 1; i++) line(hull[i], i == 0);
            path.close();
            return path;
        }

        private void line(int i, boolean first) {
            if (first) path.moveTo(x[i], y[i]);
            else path.lineTo(x[i], y[i]);
        }

        private float turn(int o, int a, int b) {
            return (x[a] - x[o]) * (y[b] - y[o]) - (y[a] - y[o]) * (x[b] - x[o]);
        }
    }

    private final boolean classic;
    private final boolean wideBracket;
    private final ModelShape shape;
    private final float deskOpacity;
    private final Paint pool;

    private final Mask caseOnDesk = new Mask(DESK);
    private final Mask contact = new Mask(DESK);
    private final Mask leversOnDesk = new Mask(DESK);
    private final Mask pendulumOnDesk = new Mask(DESK);
    private final Mask pendulumInside = new Mask(INTERIOR);
    private final Mask clipInside = new Mask(INTERIOR);
    private final Path recess;
    private final Path frame;
    private final Outline outline = new Outline();

    private boolean ready;
    private float bellPull;
    private float keyFlip = 1;
    private float angle;
    private float release;
    private float weightY;

    ComplexShadow(Theme theme, boolean wideBracket) {
        classic = theme.classic;
        this.wideBracket = wideBracket;
        shape = ModelShape.of(classic);
        recess = SimpleShadow.recess(classic);
        frame = SimpleShadow.frame(classic);
        weightY = shape.scaleTop;
        switch (theme.background) {
            case DARK: deskOpacity = 0.86f; break;
            case MID_DARK: deskOpacity = 0.74f; break;
            case MID_LIGHT: deskOpacity = 0.61f; break;
            default: deskOpacity = 0.57f;
        }
        pool = theme.light ? null : poolOfLight(theme.background == Background.DARK ? 0.13 : 0.039);
    }

    /** On a dark background the lamp leaves a faint pool of light on the desk. */
    private static Paint poolOfLight(double brightness) {
        float inner = 8;
        float outer = 378;
        float[] stops = {0, 0.36f, 0.68f, 1};
        for (int i = 0; i < stops.length; i++) stops[i] = (inner + stops[i] * (outer - inner)) / outer;
        int[] colors = {rgba(202, 214, 232, brightness), rgba(182, 196, 218, brightness * 0.68),
            rgba(154, 169, 194, brightness * 0.25), rgba(154, 169, 194, 0)};
        RadialGradient light = new RadialGradient(0, 0, outer, colors, stops, Shader.TileMode.CLAMP);
        Matrix flat = new Matrix();
        flat.setScale(1, 0.295f);
        flat.postTranslate((float) (232 - Math.sin(AZIMUTH) * 22), 595);
        light.setLocalMatrix(flat);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        paint.setShader(light);
        return paint;
    }

    /* ------------------------------------------------------------------------------ state */

    /** @param scale pixels per stage unit */
    void setScale(float scale, float density) {
        float desk = Math.max(0.45f, scale / density * Math.min(density, DESK_DETAIL));
        float interior = Math.max(0.5f, scale / density * Math.min(density, INTERIOR_DETAIL));
        for (Mask mask : new Mask[]{caseOnDesk, contact, leversOnDesk, pendulumOnDesk}) mask.resize(desk);
        pendulumInside.resize(interior);
        clipInside.resize(interior);
        ready = true;
        drawCase();
        drawContact();
        drawLevers();
        drawClip();
        drawPendulum();
    }

    void setBellPull(float pull) {
        bellPull = pull;
        if (ready) drawLevers();
    }

    void setKeyFlip(float flip) {
        keyFlip = flip;
        if (ready) drawLevers();
    }

    void update(float angle, float release, float weightY) {
        if (angle == this.angle && release == this.release && weightY == this.weightY) return;
        this.angle = angle;
        this.release = release;
        this.weightY = weightY;
        if (ready) drawPendulum();
    }

    /* ---------------------------------------------------------------------------- painting */

    void drawFloor(Canvas canvas) {
        if (!ready) return;
        if (pool != null) canvas.drawRect(DESK, pool);
        // Overlapping shadows of one lamp do not add up: join them first, then lighten them together.
        canvas.saveLayerAlpha(DESK, Math.round(deskOpacity * 255));
        caseOnDesk.drawTo(canvas);
        pendulumOnDesk.drawTo(canvas);
        leversOnDesk.drawTo(canvas);
        canvas.restore();
        contact.drawTo(canvas);
    }

    void drawInterior(Canvas canvas) {
        if (!ready) return;
        canvas.saveLayerAlpha(INTERIOR, Math.round(0.57f * 255));
        pendulumInside.drawTo(canvas);
        clipInside.drawTo(canvas);
        canvas.restore();
    }

    /* -------------------------------------------------------------------------------- desk */

    private static double softnessAt(double height) {
        return (1.15 + 0.025 * height / Math.sin(ELEVATION)) * SOFTNESS;
    }

    private void drawCase() {
        caseOnDesk.clear();
        double[][] slabs = {{2, 75}, {48, 165}, {125, 275}, {220, 390}, {330, 495}, {435, 576}};
        for (int i = 0; i < slabs.length; i++) {
            outline.begin();
            for (double height : slabs[i]) {
                double base = classic ? 154 : 158;
                double share = Math.min(1, height / 576);
                double width = base + (57 - base) * share;
                double depth = CASE_DEPTH + (45 - CASE_DEPTH) * share;
                double bevel = depth * 0.32;
                outline.onDesk(-width * 0.886, height, depth).onDesk(width * 0.886, height, depth)
                    .onDesk(width, height, depth - bevel).onDesk(width, height, -depth)
                    .onDesk(-width, height, -depth).onDesk(-width, height, depth - bevel);
            }
            if (classic && i == slabs.length - 1) outline.onDesk(0, 593, 0);
            caseOnDesk.blur(softnessAt((slabs[i][0] + slabs[i][1]) * 0.52), 0.6);
            caseOnDesk.fill(outline.around());
        }
        double shaft = classic ? 58 : 82;
        caseOnDesk.blur(softnessAt(shaft), 0.6);
        caseOnDesk.fill(classic ? cylinder(372, 394, shaft, 4.5) : cylinder(376, 407, shaft, 6));
    }

    /** Dark gap under the case and its feet. */
    private void drawContact() {
        double width = classic ? 154 : 158;
        contact.clear();
        outline.begin().onDesk(-138, 1.5, CASE_DEPTH * 0.96).onDesk(138, 1.5, CASE_DEPTH * 0.96)
            .onDesk(width * 0.96, 1.5, CASE_DEPTH - 39).onDesk(width * 0.95, 1.5, -CASE_DEPTH * 0.86)
            .onDesk(-width * 0.95, 1.5, -CASE_DEPTH * 0.86).onDesk(-width * 0.96, 1.5, CASE_DEPTH - 39);
        contact.blur(3.2 * SOFTNESS, 0.6);
        contact.opacity(0.48);
        contact.fill(outline.around());
        contact.blur(1.5 * SOFTNESS, 0.4);
        contact.opacity(0.82);
        float footWidth = classic ? 38 : 36;
        float footY = classic ? 618 : 617;
        contact.fill(classic ? 95 : 100, footY, footWidth, 4.6f);
        contact.fill(classic ? 327 : 324, footY, footWidth, 4.6f);
        contact.opacity(0.66);
        contact.fill(91, 611.2f, 278, 3.8f);
    }

    /** Outline of a horizontal rod between two positions along the front. */
    private Path cylinder(double from, double to, double height, double radius) {
        outline.begin();
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            outline.onDesk(from - PIVOT_X, height + radius * Math.cos(a), radius * Math.sin(a));
            outline.onDesk(to - PIVOT_X, height + radius * Math.cos(a), radius * Math.sin(a));
        }
        return outline.around();
    }

    private void drawLevers() {
        leversOnDesk.clear();
        double height = classic ? 134 : 82;
        leversOnDesk.blur(softnessAt(height), 0.6);
        if (classic) {
            leversOnDesk.fill(cylinder(300 + bellPull, 377 + bellPull, height, 5));
            leversOnDesk.fill(cylinder(374 + bellPull, 378.5 + bellPull, height, 8.5));
            leversOnDesk.fill(cylinder(378 + bellPull, 390.5 + bellPull, height, 12));
        } else {
            leversOnDesk.fill(cylinder(71.5 - bellPull, 149.5 - bellPull, height, 5));
            leversOnDesk.fill(cylinder(57.5 - bellPull, 71.5 - bellPull, height, 12));
        }

        // The wing of the key is flat; around its axle the projection is close enough to a linear one.
        float axleX = classic ? 408 : 418;
        float axleY = classic ? 554 : 530;
        outline.begin().onDesk(axleX - PIVOT_X, DESK_Y - axleY, 0).onDesk(axleX + 1 - PIVOT_X, DESK_Y - axleY, 0)
            .onDesk(axleX - PIVOT_X, DESK_Y - axleY - 1, 0);
        float a = outline.x[1] - outline.x[0];
        float b = outline.y[1] - outline.y[0];
        float c = outline.x[2] - outline.x[0];
        float d = outline.y[2] - outline.y[0];
        Matrix toDesk = new Matrix();
        toDesk.setValues(new float[]{
            a, c, outline.x[0] - a * axleX - c * axleY,
            b, d, outline.y[0] - b * axleX - d * axleY,
            0, 0, 1});
        Path wing = new Path();
        if (classic) {
            wing.addCircle(408, 554, 18.6f, Path.Direction.CW);
            wing.addCircle(408, 554, 12.4f, Path.Direction.CCW);
            wing.addCircle(392.5f, 554, 4.6f, Path.Direction.CW);
        } else {
            wing.addPath(SvgPath.parse(MetronomeArt.MODERN_KEY));
            wing.addPath(SvgPath.parse(MetronomeArt.MODERN_KEY_INSET));
            wing.setFillType(Path.FillType.EVEN_ODD);
        }
        Matrix flip = new Matrix();
        flip.setScale(1, keyFlip, 0, axleY);
        flip.postConcat(toDesk);
        wing.transform(flip);
        leversOnDesk.blur(softnessAt(DESK_Y - axleY), 0.6);
        leversOnDesk.fill(wing);
    }

    /* --------------------------------------------------------------------------- pendulum */

    private void drawPendulum() {
        double radians = Math.toRadians(angle);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        drawPendulumOnDesk(sin, cos);
        drawPendulumInside(sin, cos);
    }

    private void drawPendulumOnDesk(double sin, double cos) {
        pendulumOnDesk.clear();
        float top = shape.rodTop;
        float bottom = 488;
        double middle = PIVOT_Y + (top - PIVOT_Y) * 0.55;
        shadeRodOnDesk(bottom, middle, sin, cos);
        shadeRodOnDesk(middle, top, sin, cos);

        outline.begin();
        for (float[] corner : shape.weightOutline) {
            addToDesk(corner[0], weightY + corner[1], 1, sin, cos);
            addToDesk(corner[0], weightY + corner[1], 7.4 + 2.2 * release, sin, cos);
        }
        pendulumOnDesk.blur(softnessAt(heightOf(weightY + (classic ? 29.5 : 33), cos)), 0.6);
        pendulumOnDesk.fill(outline.around());
    }

    private void shadeRodOnDesk(double from, double to, double sin, double cos) {
        outline.begin();
        addToDesk(-6.7, from, 0, sin, cos);
        addToDesk(6.7, from, 0, sin, cos);
        addToDesk(6.7, to, 0, sin, cos);
        addToDesk(-6.7, to, 0, sin, cos);
        pendulumOnDesk.blur(softnessAt(heightOf((from + to) / 2, cos)), 0.6);
        pendulumOnDesk.fill(outline.polygon());
    }

    private static double heightOf(double v, double cos) {
        return DESK_Y - PIVOT_Y - (v - PIVOT_Y) * cos;
    }

    private void addToDesk(double u, double v, double standoff, double sin, double cos) {
        double side = u * cos - (v - PIVOT_Y) * sin;
        double y = PIVOT_Y + u * sin + (v - PIVOT_Y) * cos;
        double leaning = -4.8 - CaseSurface.RECESS.slope * Math.max(0, shape.shelfY - y);
        outline.onDesk(side, DESK_Y - y, CASE_DEPTH - 16 + (1 - release) * leaning + standoff);
    }

    private void drawPendulumInside(double sin, double cos) {
        pendulumInside.clear();
        double blurScale = (0.62 + 0.38 * release) * SOFTNESS;
        for (CaseSurface surface : CASE_SURFACES) {
            boolean inRecess = surface == CaseSurface.RECESS;
            pendulumInside.clip(inRecess ? recess : frame);

            outline.begin();
            addInside(-6.7, shape.rodTop, 0, surface, sin, cos);
            addInside(6.7, shape.rodTop, 0, surface, sin, cos);
            addInside(6.7, shape.rodBottom, 0, surface, sin, cos);
            addInside(-6.7, shape.rodBottom, 0, surface, sin, cos);
            pendulumInside.blur(1.45 * blurScale * (inRecess ? 1 : 0.65), 0.35);
            pendulumInside.fillInPieces(outline, ROD_PIECES);

            outline.begin();
            for (float[] corner : shape.weightOutline) {
                addInside(corner[0], weightY + corner[1], 1, surface, sin, cos);
                addInside(corner[0], weightY + corner[1], 7.4 + 2.2 * release, surface, sin, cos);
            }
            pendulumInside.blur(3.25 * blurScale * (inRecess ? 1 : 0.72), 0.45);
            pendulumInside.fill(outline.around());
            pendulumInside.endClip();
        }
    }

    private void addInside(double u, double v, double standoff, CaseSurface surface, double sin, double cos) {
        double dy = v - PIVOT_Y;
        double x = PIVOT_X + u * cos - dy * sin;
        double y = PIVOT_Y + u * sin + dy * cos;
        double height = Math.max(0, shape.shelfY - y);
        double depth = (1 - release) * (-4.8 - CaseSurface.RECESS.slope * height) + standoff;
        double travel = Math.max(0,
            (depth - surface.depth + surface.slope * height) / (1 + surface.slope * CASE_LIGHT_Y));
        outline.add(x + CASE_LIGHT_X * travel, y + CASE_LIGHT_Y * travel);
    }

    /** The clip never moves, so its shadow in the recess is drawn only once. */
    private void drawClip() {
        clipInside.clear();
        double travel = (classic ? 4.6 : 7.8) / (1 + CaseSurface.RECESS.slope * CASE_LIGHT_Y);
        double dx = CASE_LIGHT_X * travel;
        double dy = CASE_LIGHT_Y * travel;
        outline.begin();
        if (classic) {
            double top = ModelShape.bracketTop(wideBracket);
            double bottom = ModelShape.bracketBottom(wideBracket);
            outline.add(PIVOT_X - top + dx, 51.2 + dy * 0.3);
            outline.add(PIVOT_X + top + dx, 51.2 + dy * 0.3);
            outline.add(PIVOT_X + bottom + dx, 88 + dy);
            outline.add(237.6 + dx, 88 + dy);
            outline.add(237.6 + dx, 68.5 + dy * 0.75);
            outline.add(222.4 + dx, 68.5 + dy * 0.75);
            outline.add(222.4 + dx, 88 + dy);
            outline.add(PIVOT_X - bottom + dx, 88 + dy);
        } else {
            outline.add(213.5 + dx, 44.5 + dy * 0.35);
            outline.add(246.5 + dx, 44.5 + dy * 0.35);
            outline.add(243.2 + dx, 75 + dy);
            outline.add(216.8 + dx, 75 + dy);
        }
        clipInside.blur(3.40 * SOFTNESS, 0.5);
        clipInside.clip(recess);
        clipInside.fill(outline.polygon());
        clipInside.endClip();
    }
}
