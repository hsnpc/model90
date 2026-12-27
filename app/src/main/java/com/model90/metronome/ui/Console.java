package com.model90.metronome.ui;

import static com.model90.metronome.graphics.Colors.black;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.digital.DisplayArt;
import com.model90.metronome.graphics.Box;
import com.model90.metronome.graphics.Icon;
import com.model90.metronome.graphics.Symbol;
import com.model90.metronome.graphics.TextStyle;
import com.model90.metronome.graphics.TextStyle.Anchor;
import com.model90.metronome.graphics.Transition;

import java.util.ArrayList;

/**
 * The digital Model 100: its housing with the display and all controls. It has a fixed size, upright or lying,
 * and is scaled to fit the window. What moves by itself is drawn by {@link ConsoleOverlay}.
 */
@SuppressLint("ViewConstructor")
final class Console extends Panel {

    /** What the controls of the console open. */
    interface Actions extends BeatChooser.Choice {
        void toggleRhythms();

        void toggleSettings();
    }

    // Sizes in dp
    static final float WIDTH = 384;
    static final float HEIGHT = 604;
    static final float WIDTH_LYING = 716;
    static final float HEIGHT_LYING = 386;
    private static final float DISPLAY_WIDTH_LYING = 356;
    private static final float GAP = 10;
    private static final float TITLE_GAP = 4;
    private static final float CHOICE_ROW = 40;
    private static final float TRANSPORT_ROW = 48;
    private static final float VOLUME_ROW = 38;
    private static final float FADER_ROW = 36;
    private static final float FOOTER_ROW = 28;
    private static final float FOOTER_GAP = 6;
    private static final float SPEAKER_WIDTH = 154;
    private static final float SPEAKER_OPACITY = 0.85f;

    private static final int CORNER_MS = 180;
    private static final int TAP_PULSE_MS = 100;
    private static final int TAP_SWELL_MS = 90;
    private static final float TAP_SWELL = 1.2f;

    final boolean lcd;
    private final Metronome metronome;
    private final Settings settings;
    private final ConsoleHeader header = new ConsoleHeader(density);
    private final Display display;
    private final BeatChooser beats;
    private final RhythmChooser rhythms;
    private final ConsoleKey play;
    private final ConsoleKey tap;
    private final ConsoleVolume volume;
    private final ConsoleKey options;
    private final ConsoleKey language;
    private final ConsoleKey help;
    private final ConsoleKey about;
    // Tempo controls below the display, only on the LCD model
    private final ConsoleKey slower;
    private final ConsoleKey faster;
    private final TempoFader fader;

    private final TextStyle title = TextStyle.sans(800, px(9)).spacing(0.14 * px(9));
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Transition cornerChange = new Transition(this, CORNER_MS);
    private final Transition tapSwelling = new Transition(this, TAP_SWELL_MS);
    private final Runnable endTapPulse = () -> swellTapSymbol(1);
    private float tapSymbolScale = 1;
    private ConsoleLook look;
    private Box rim;
    private Box front;
    private boolean settingsOpen;

    // Set by arrange()
    private final RectF lamps = new RectF();
    private float headerLeft;
    private float headerMiddle;
    private float dividerX;
    private float controlsTop;
    private float controlsLeft;
    private float controlsRight;
    private float faderTitleTop;
    private float footerTop;

    Console(Context context, Metronome metronome, Dialogs dialogs, Actions actions) {
        super(context);
        this.metronome = metronome;
        settings = metronome.settings;
        lcd = settings.lcd;
        display = lcd ? new LcdDisplay(context, metronome) : new OledDisplay(context, metronome);
        beats = new BeatChooser(context, metronome, actions);
        rhythms = new RhythmChooser(context, metronome, actions::toggleRhythms);
        play = new ConsoleKey(context);
        play.setOnClickListener(view -> metronome.togglePlay());
        tap = key(Icon.TAP, 17, metronome::tapTempo);
        volume = new ConsoleVolume(context, metronome);
        options = key(Icon.SETTINGS.withLines(1.8), 17, actions::toggleSettings);
        language = key(Icon.LANGUAGE.withLines(1.8), 14.5f, dialogs::openLanguages);
        help = key(Icon.HELP.withLines(1.9), 14.5f, dialogs::openHelp);
        about = key(Icon.INFO.withLines(1.9), 14.5f, dialogs::openAbout);
        slower = ConsoleKey.repeating(new ConsoleKey(context), amount -> metronome.digital.stepBpm(-amount));
        faster = ConsoleKey.repeating(new ConsoleKey(context), amount -> metronome.digital.stepBpm(amount));
        slower.font(800, 18, 0).lineHeight(18).setLabel("−");
        faster.font(800, 18, 0).lineHeight(18).setLabel("+");
        fader = new TempoFader(context, bpm -> metronome.digital.turnTo(bpm, true));
        addView(display);
        if (lcd) {
            for (View part : new View[]{slower, fader, faster}) addView(part);
        }
        for (View part : new View[]{beats, rhythms, play, tap, volume, options, language, help, about}) addView(part);
    }

    /** Keys lead through the parts in the order in which they have been added, and not as they lie. */
    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).addFocusables(views, direction, focusableMode);
    }

    private ConsoleKey key(Symbol symbol, float size, Runnable action) {
        ConsoleKey key = new ConsoleKey(getContext());
        key.icon(symbol, size);
        key.setOnClickListener(view -> action.run());
        return key;
    }

    /* ------------------------------------------------------------------------- appearance */

    void setLook(ConsoleLook look) {
        this.look = look;
        setCornerRadius(look.cornerRadius());
        header.setColors(look.theme);
        title.color(look.theme.finePrint);
        display.setLook(look);
        beats.setLook(look);
        rhythms.setLook(look);
        volume.setLook(look);
        int ink = look.theme.keyInk;
        for (ConsoleKey key : new ConsoleKey[]{language, help, about}) {
            key.setSurface(look.key(8, false), look.key(8, true), ink, ink);
        }
        for (ConsoleKey key : new ConsoleKey[]{slower, faster}) {
            key.setSurface(look.key(11, false), look.key(11, true), ink, ink);
        }
        tap.setSurface(look.key(13, false), look.key(13, true), ink, look.theme.tapSymbol);
        updatePlayKey();
        updateSettingsKey();
        updateTexts();
        showTempo();
    }

    private void showTempo() {
        fader.setValue(settings.digitalBpm);
        fader.setValueText(settings.digitalBpm + " BPM");
        display.update();
    }

    private void setCornerRadius(double radius) {
        rim = look.rim(radius);
        front = look.front(radius);
        invalidate();
    }

    /** Lets the corners change from those of the model that was shown before. */
    void morphFrom(double radius) {
        double target = look.cornerRadius();
        cornerChange.start(progress -> setCornerRadius(radius + (target - radius) * progress));
    }

    /** Marks the settings key while the panel is open. */
    void setSettingsOpen(boolean open) {
        settingsOpen = open;
        updateSettingsKey();
    }

    private void updateSettingsKey() {
        options.setExpanded(settingsOpen);
        int ink = settingsOpen ? look.openKeyInk() : look.theme.keyInk;
        options.setSurface(settingsOpen ? look.openKey(false) : look.key(10, false),
            settingsOpen ? look.openKey(true) : look.key(10, true), ink, ink);
    }

    private void updatePlayKey() {
        boolean playing = metronome.isPlaying();
        int ink = look.playKeyInk(playing);
        play.icon(playing ? Icon.STOP : Icon.PLAY, 17);
        play.setSurface(look.playKey(playing, false), look.playKey(playing, true), ink, ink);
        play.setLabel(text(playing ? "STOP" : "START"), metronome.texts().rightToLeft);
    }

    private void updateTexts() {
        tap.setLabel(text("Tap Tempo"), metronome.texts().rightToLeft);
        options.setContentDescription(text("Settings"));
        language.setContentDescription("Language");
        help.setContentDescription(text("Help"));
        about.setContentDescription(text("App information"));
        slower.setContentDescription(text("Decrease tempo (↓)"));
        faster.setContentDescription(text("Increase tempo (↑)"));
        fader.setContentDescription(text("Tempo"));
    }

    private String text(String key) {
        return metronome.texts().get(key);
    }

    /** Shows what has changed, see {@link Metronome.Listener}. A new look or language also needs a new layout. */
    void update(int what) {
        if ((what & Metronome.TEMPO) != 0) showTempo();
        if ((what & (Metronome.VOLUME | Metronome.PLAYBACK)) != 0) display.update();
        if ((what & (Metronome.PLAYBACK | Metronome.LANGUAGE)) != 0) updatePlayKey();
        if ((what & (Metronome.VOLUME | Metronome.LANGUAGE)) != 0) volume.update();
        if ((what & (Metronome.BEATS | Metronome.LANGUAGE)) != 0) {
            beats.update();
            rhythms.update();
            display.showRhythm();
        }
        if ((what & Metronome.LANGUAGE) != 0) updateTexts();
        if ((what & Metronome.TAP) != 0) {
            removeCallbacks(endTapPulse);
            swellTapSymbol(TAP_SWELL);
            postDelayed(endTapPulse, TAP_PULSE_MS);
        }
    }

    private void swellTapSymbol(float scale) {
        float from = tapSymbolScale;
        tapSwelling.start(progress -> {
            tapSymbolScale = from + (scale - from) * progress;
            tap.setIconScale(tapSymbolScale);
        });
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return look != null;
    }

    private boolean isLying() {
        return width() > height();
    }

    @Override
    void arrange() {
        boolean lying = isLying();
        float left = look.rimWidth() + px(lying ? 22 : 20);
        float top = look.rimWidth() + px(lying ? 16 : 18);
        float bottom = height() - look.rimWidth() - px(lying ? 15 : 16);
        controlsRight = width() - left;

        float headerPadding = px(lying ? 6 : 4);
        headerLeft = left + headerPadding;
        float headerRight = controlsRight - headerPadding;
        String name = text("DIGITAL METRONOME");
        float headerHeight = header.fit(headerRight - headerLeft, name, metronome.texts().rightToLeft);
        headerMiddle = top + headerHeight / 2;
        lamps.set(headerRight - px(ConsoleHeader.LAMPS), headerMiddle - px(3), headerRight, headerMiddle + px(3));

        float below = top + headerHeight + px(lying ? 8 : GAP);
        if (lying) {
            dividerX = left + px(DISPLAY_WIDTH_LYING + 20);
            controlsLeft = dividerX + hairline() + px(14);
            controlsTop = below;
            arrangeDisplay(left, below, px(DISPLAY_WIDTH_LYING), bottom);
            arrangeControls((bottom - below - controlsHeight(0)) / 3);
        } else {
            controlsLeft = left;
            controlsTop = bottom - controlsHeight(px(GAP));
            arrangeDisplay(left, below, controlsRight - left, controlsTop - px(GAP));
            arrangeControls(px(GAP));
        }
        invalidate();
    }

    private float titleHeight() {
        return title.lineHeight() + px(TITLE_GAP);
    }

    private float controlsHeight(float gap) {
        float rows = px(CHOICE_ROW + TRANSPORT_ROW + VOLUME_ROW + FOOTER_GAP + FOOTER_ROW);
        return titleHeight() + rows + hairline() + 3 * gap;
    }

    private void arrangeDisplay(float left, float top, float width, float bottom) {
        float displayBottom = bottom;
        if (lcd) {
            float row = bottom - px(FADER_ROW);
            place(slower, left, row, px(44), px(FADER_ROW));
            place(faster, left + width - px(44), row, px(44), px(FADER_ROW));
            place(fader, left + px(44 + GAP), row + px(2), width - 2 * px(44 + GAP), px(FADER_ROW - 4));
            faderTitleTop = row - titleHeight();
            displayBottom = faderTitleTop - px(GAP);
        }
        place(display, left, top, width, displayBottom - top);
    }

    private void arrangeControls(float gap) {
        float left = controlsLeft;
        float right = controlsRight;
        float y = controlsTop + titleHeight();
        place(beats, left, y, px(BeatChooser.WIDTH), px(CHOICE_ROW));
        float rhythmsLeft = left + px(BeatChooser.WIDTH + GAP);
        place(rhythms, rhythmsLeft, y, right - rhythmsLeft, px(CHOICE_ROW));

        y += px(CHOICE_ROW) + gap;
        float half = (right - left - px(GAP)) / 2;
        place(play, left, y, half, px(TRANSPORT_ROW));
        place(tap, right - half, y, half, px(TRANSPORT_ROW));

        y += px(TRANSPORT_ROW) + gap;
        place(volume, left, y, right - left - px(8 + VOLUME_ROW), px(VOLUME_ROW));
        place(options, right - px(VOLUME_ROW), y, px(VOLUME_ROW), px(VOLUME_ROW));

        y += px(VOLUME_ROW) + gap;
        footerTop = y;
        y += hairline() + px(FOOTER_GAP);
        place(language, right - px(107), y, px(31), px(FOOTER_ROW));
        place(help, right - px(69), y, px(31), px(FOOTER_ROW));
        place(about, right - px(31), y, px(31), px(FOOTER_ROW));
    }

    DisplayArt art() {
        return display.art();
    }

    /** Where the drawing of the display lies on the console. */
    DrawingFrame displayFrame() {
        return display.frameOutside();
    }

    /** Area of the two beat lamps in the header. */
    RectF lamps() {
        return lamps;
    }

    /** Places a popover next to the controls it belongs to: above them, or below if the console is lying. */
    void placePopover(ConsoleOverlay overlay, ChoicePopover popover) {
        float width = px(popover.widthDp());
        float height = px(popover.heightDp());
        float left = popover instanceof ChoicePopover.Beats ? controlsLeft : controlsRight - width;
        float top = isLying() ? controlsTop + titleHeight() + px(CHOICE_ROW + 8) : controlsTop - px(8) - height;
        overlay.place(popover, left, top, width, height);
    }

    BeatChooser beats() {
        return beats;
    }

    RhythmChooser rhythms() {
        return rhythms;
    }

    View settingsKey() {
        return options;
    }

    /* --------------------------------------------------------------------------- painting */

    /** The shadow reaches beyond the housing and is therefore drawn by the screen. */
    void drawShadow(Canvas canvas) {
        rim.drawShadow(canvas, 0, 0, getWidth(), getHeight());
    }

    @Override
    void paint(Canvas canvas) {
        float edge = look.rimWidth();
        drawRim(canvas);
        front.draw(canvas, edge, edge, getWidth() - edge, getHeight() - edge);
        if (lcd) drawScrews(canvas, edge + px(10));

        header.draw(canvas, headerLeft, headerMiddle);
        float bottom = footerTop + hairline() + px(FOOTER_GAP + FOOTER_ROW);
        if (isLying()) {
            paint.setColor(look.theme.divider);
            canvas.drawRect(snapped(dividerX, controlsTop, hairline(), bottom - controlsTop), paint);
        }
        title.anchor(Anchor.START);
        drawTitle(canvas, "BEAT", controlsLeft, controlsTop);
        drawTitle(canvas, "DIVISION", controlsLeft + px(BeatChooser.WIDTH + GAP), controlsTop);
        if (lcd) {
            title.anchor(Anchor.MIDDLE);
            drawTitle(canvas, "TEMPO", (fader.getLeft() + fader.getRight()) / 2f, faderTitleTop);
        }
        paint.setColor(look.theme.footerLine);
        canvas.drawRect(snapped(controlsLeft, footerTop, controlsRight - controlsLeft, hairline()), paint);
        drawSpeaker(canvas, controlsLeft, bottom - px(FOOTER_ROW) / 2);
    }

    /** Leaves out what the front will cover anyway. */
    private void drawRim(Canvas canvas) {
        float corner = px(look.cornerRadius());
        canvas.save();
        canvas.clipOutRect(corner, corner, getWidth() - corner, getHeight() - corner);
        rim.drawWithoutShadow(canvas, 0, 0, getWidth(), getHeight());
        canvas.restore();
    }

    private void drawTitle(Canvas canvas, String text, float x, float top) {
        title.draw(canvas, text, x, top + title.ascent(text));
    }

    private void drawScrews(Canvas canvas, float inset) {
        Box screw = look.screw();
        float size = px(9);
        for (int i = 0; i < 4; i++) {
            float left = i % 2 == 0 ? inset : getWidth() - inset - size;
            float top = i < 2 ? inset : getHeight() - inset - size;
            drawBox(canvas, screw, left, top, size, size);
            paint.setColor(black(0.65));
            canvas.save();
            canvas.translate(left + size / 2, top + px(4.8));
            canvas.rotate(-32);
            canvas.drawRect(-px(2.5), -px(0.6), px(2.5), px(0.6), paint);
            canvas.restore();
        }
    }

    /** Three slots or a field of small holes. */
    private void drawSpeaker(Canvas canvas, float left, float middle) {
        float width = px(SPEAKER_WIDTH);
        float half = px(lcd ? 10 : 4);
        canvas.saveLayerAlpha(left, middle - half, left + width, middle + half, Math.round(SPEAKER_OPACITY * 255));
        if (lcd) {
            paint.setColor(black(0.72));
            canvas.clipRect(snapped(left, middle - half, width, 2 * half));
            for (float x = px(3.25); x < width + px(1.65); x += px(6.5)) {
                for (float y = px(2.5); y < 2 * half; y += px(5)) {
                    canvas.drawCircle(left + x, middle - half + y, px(1.65), paint);
                }
            }
        } else {
            Box slot = look.speakerSlot();
            for (int i = 0; i < 3; i++) drawBox(canvas, slot, left + i * px(29), middle - half, px(24), px(5));
        }
        canvas.restore();
    }
}
