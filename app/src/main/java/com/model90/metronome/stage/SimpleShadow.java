package com.model90.metronome.stage;

import static com.model90.metronome.stage.MetronomeArt.PIVOT_X;
import static com.model90.metronome.stage.MetronomeArt.PIVOT_Y;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;

import com.model90.metronome.Theme;
import com.model90.metronome.graphics.SvgPath;

/**
 * Shadow of the moving pendulum on the recessed scale and on the frame around it.
 *
 * <p>Every corner of rod and weight is projected along the light onto the sloping surface behind it. A few
 * outlines of growing width make the edge softer the further the pendulum stands off.
 *
 * <p>This is painted anew in every frame. Convex pieces with convex clips are what the graphics hardware can
 * fill by itself; anything else would first be rasterized by the processor.
 */
final class SimpleShadow {

    private static final float LIGHT_X = 0.33f;
    private static final float LIGHT_Y = 0.19f;
    private static final float WEIGHT_STANDOFF = 10.5f;
    private static final int ROD_CORNERS = 4;

    /** One outline of the shadow: how far it is widened and how dark it is. */
    private static final class Band {
        final float rodMargin;
        final float weightMargin;
        final float opacity;
        final boolean core;

        Band(double rodMargin, double weightMargin, double opacity, boolean core) {
            this.rodMargin = (float) rodMargin;
            this.weightMargin = (float) weightMargin;
            this.opacity = (float) opacity;
            this.core = core;
        }
    }

    /** A surface behind the pendulum. */
    private static final class Surface {
        final float depth;
        final float slope;
        final Path area;
        /** Hole in the area, or null. */
        final Path opening;
        final Band[] bands;

        Surface(CaseSurface surface, Path area, Path opening, Band... bands) {
            depth = (float) surface.depth;
            slope = (float) surface.slope;
            this.area = area;
            this.opening = opening;
            this.bands = bands;
        }
    }

    private final ModelShape shape;
    private final Surface[] surfaces;
    private final float coreOpacity;
    private final float edgeOpacity;
    private final int color;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final ConvexPolygon weight = new ConvexPolygon();
    private ConvexPolygon rod = new ConvexPolygon();
    private ConvexPolygon rest = new ConvexPolygon();
    private final ConvexPolygon piece = new ConvexPolygon();

    // Projected corners of the rod followed by those of the weight
    private final int corners;
    private final float[] x;
    private final float[] y;
    private final float[] outwardX;
    private final float[] outwardY;
    private final float[] softness;
    private final float[] distance;

    SimpleShadow(Theme theme) {
        shape = ModelShape.of(theme.classic);
        color = theme.umbra;
        coreOpacity = theme.umbraOpacity;
        edgeOpacity = theme.penumbraOpacity;
        surfaces = new Surface[]{
            new Surface(CaseSurface.RECESS, recess(theme.classic), null,
                new Band(1.35, 1.45, 0.95 * 0.74, false),
                new Band(0.68, 0.72, 0.95 * 1.06, false),
                new Band(0.08, 0.10, 0.88 * 0.80, true)),
            new Surface(CaseSurface.FRAME, casing(theme.classic), recess(theme.classic),
                new Band(0.95, 1.05, 0.95 * 0.92, false),
                new Band(0.06, 0.08, 0.88 * 0.82, true)),
        };
        corners = ROD_CORNERS + shape.weightOutline.length;
        x = new float[corners];
        y = new float[corners];
        outwardX = new float[corners];
        outwardY = new float[corners];
        softness = new float[corners];
        distance = new float[corners];
    }

    /** The opening of the case with the scale. */
    static Path recess(boolean classic) {
        return SvgPath.polygon(classic ? "187,51 273,51 330,436 130,436" : "185,46 275,46 331,448 129,448");
    }

    /** The front of the case around and including the opening. */
    private static Path casing(boolean classic) {
        return SvgPath.polygon(classic ? "172.9,47 287.1,47 357.3,436 102.7,436" : "178,38 282,38 344.9,448 115.1,448");
    }

    static Path frame(boolean classic) {
        Path frame = casing(classic);
        frame.op(recess(classic), Path.Op.DIFFERENCE);
        return frame;
    }

    void draw(Canvas canvas, float angle, float release, float weightY) {
        double radians = Math.toRadians(angle);
        float sin = (float) Math.sin(radians);
        float cos = (float) Math.cos(radians);
        for (Surface surface : surfaces) {
            project(surface, 0, -6.7f, shape.rodTop, -1, -0.3f, 0, sin, cos, release);
            project(surface, 1, 6.7f, shape.rodTop, 1, -0.3f, 0, sin, cos, release);
            project(surface, 2, 6.7f, shape.rodBottom, 1, 0, 0, sin, cos, release);
            project(surface, 3, -6.7f, shape.rodBottom, -1, 0, 0, sin, cos, release);
            float weightDistance = 0;
            for (int i = ROD_CORNERS; i < corners; i++) {
                float[] corner = shape.weightOutline[i - ROD_CORNERS];
                project(surface, i, corner[0], weightY + corner[1], corner[2], corner[3], WEIGHT_STANDOFF,
                    sin, cos, release);
                weightDistance += distance[i];
            }
            float rodDistance = (distance[0] + distance[3]) / 2;
            float average = (rodDistance + weightDistance / (corners - ROD_CORNERS)) / 2;
            float fading = 1 / (1 + 0.0052f * average);

            canvas.save();
            canvas.clipPath(surface.area);
            if (surface.opening != null) canvas.clipOutPath(surface.opening);
            for (Band band : surface.bands) {
                float opacity = (band.core ? coreOpacity : edgeOpacity) * band.opacity * fading;
                paint.setColor(color);
                paint.setAlpha(Math.round(Math.min(1, opacity) * 255));
                outline(rod, 0, ROD_CORNERS, band.rodMargin);
                outline(weight, ROD_CORNERS, corners, band.weightMargin);
                fillUnion(canvas);
            }
            canvas.restore();
        }
    }

    private void project(Surface surface, int i, float u, float v, float normalX, float normalY, float standoff,
                         float sin, float cos, float release) {
        float dy = v - PIVOT_Y;
        float px = PIVOT_X + u * cos - dy * sin;
        float py = PIVOT_Y + u * sin + dy * cos;
        float height = Math.max(0, shape.shelfY - py);
        // A rod in the clip leans back with the case.
        float depth = (1 - release) * (-1 - (float) CaseSurface.RECESS.slope * height) + standoff;
        float travel = Math.max(0, (depth - surface.depth + surface.slope * height) / (1 + surface.slope * LIGHT_Y));
        x[i] = px + LIGHT_X * travel;
        y[i] = py + LIGHT_Y * travel;
        outwardX[i] = normalX * cos - normalY * sin;
        outwardY[i] = normalX * sin + normalY * cos;
        softness[i] = 0.65f + 0.082f * travel;
        distance[i] = travel;
    }

    private void outline(ConvexPolygon polygon, int from, int to, float margin) {
        polygon.clear();
        for (int i = from; i < to; i++) {
            polygon.add(x[i] + outwardX[i] * margin * softness[i], y[i] + outwardY[i] * margin * softness[i]);
        }
    }

    /** Fills the weight, and then those parts of the rod that stick out of it, so that nothing is darkened twice. */
    private void fillUnion(Canvas canvas) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            fillAtOnce(canvas);
            return;
        }
        fill(canvas, weight);
        for (int i = 0; i < weight.count() && !rod.isNegligible(); i++) {
            rod.cut(weight.x(i), weight.y(i), weight.x(i + 1), weight.y(i + 1), piece, rest);
            fill(canvas, piece);
            ConvexPolygon spare = rod;
            rod = rest;
            rest = spare;
        }
    }

    private void fill(Canvas canvas, ConvexPolygon polygon) {
        if (polygon.isNegligible()) return;
        path.rewind();
        polygon.addTo(path);
        canvas.drawPath(path, paint);
    }

    /** Up to Android 8.1 every new path is rasterized by the processor, so that fewer pieces are better. */
    private void fillAtOnce(Canvas canvas) {
        path.rewind();
        weight.addTo(path);
        rod.addTo(path);
        canvas.drawPath(path, paint);
    }
}
