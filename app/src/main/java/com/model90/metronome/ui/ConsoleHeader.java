package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.fade;

import android.graphics.Canvas;

import com.model90.metronome.digital.DigitalTheme;
import com.model90.metronome.graphics.Paragraph;
import com.model90.metronome.graphics.Paragraph.Breaks;
import com.model90.metronome.graphics.TextStyle;

/** The lettering at the top of the console, with room for the beat lamps next to it. Positions are in pixels. */
final class ConsoleHeader {

    private static final String MODEL = "MODEL 100";
    // Sizes in dp; the lamps are two with a space between them
    static final float LAMPS = 78;
    private static final float GAP = 9;
    private static final float LEAST_HEIGHT = 22;

    private final float density;
    private final TextStyle modelStyle;
    private final TextStyle nameStyle;
    private Paragraph model;
    private Paragraph name;
    private float nameLeft;
    private float ascent;
    private float textHeight;

    ConsoleHeader(float density) {
        this.density = density;
        modelStyle = TextStyle.sans(800, 14 * density).spacing(0.14 * 14 * density);
        nameStyle = TextStyle.sans(700, 9 * density);
    }

    void setColors(DigitalTheme theme) {
        modelStyle.color(theme.print);
        nameStyle.color(fade(theme.finePrint, 0.78));
    }

    /** Fits the lettering into the given width and returns the height of the header. */
    float fit(float width, String localName, boolean rightToLeft) {
        nameStyle.spacing(rightToLeft ? 0 : 0.15 * nameStyle.size());
        float[] widths = RowWidths.shrink(width - (LAMPS + GAP) * density,
            new float[]{modelStyle.width(MODEL), nameStyle.width(localName)},
            new float[]{Paragraph.widestWord(modelStyle, MODEL, Breaks.ANYWHERE),
                Paragraph.widestWord(nameStyle, localName, Breaks.ANYWHERE)});
        model = new Paragraph(modelStyle, MODEL, widths[0], Breaks.ANYWHERE);
        name = new Paragraph(nameStyle, localName, widths[1], Breaks.ANYWHERE);
        nameLeft = widths[0] + GAP * density;
        ascent = Math.max(model.firstBaseline(), name.firstBaseline());
        textHeight = ascent + Math.max(model.height() - model.firstBaseline(), name.height() - name.firstBaseline());
        return Math.max(LEAST_HEIGHT * density, textHeight);
    }

    void draw(Canvas canvas, float left, float middle) {
        float baseline = middle - textHeight / 2 + ascent;
        model.draw(canvas, left, baseline - model.firstBaseline());
        name.draw(canvas, left + nameLeft, baseline - name.firstBaseline());
    }
}
