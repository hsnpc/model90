package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import com.model90.metronome.Metronome;
import com.model90.metronome.Settings;
import com.model90.metronome.Texts;
import com.model90.metronome.graphics.Icon;

/** Scale snap and volume side by side, for the settings of the mechanical models. */
@SuppressLint("ViewConstructor")
final class SnapAndVolume extends Panel implements Block {

    // Sizes in dp
    private static final float GAP = 6;
    private static final float SNAP_PADDING = 8;
    private static final float VOLUME_HEIGHT = 34;
    private static final float SMALLEST_VOLUME = 108;

    private final Settings settings;
    private final CheckButton snap;
    private final VolumeBar volume;
    private float snapHeight = 34;
    private PanelLook look;
    private Texts texts;

    SnapAndVolume(Context context, Metronome metronome) {
        super(context);
        settings = metronome.settings;
        snap = new CheckButton(context, GAP);
        snap.padding(SNAP_PADDING);
        snap.setOnClickListener(view -> metronome.toggleSnap());
        volume = new VolumeBar(context, metronome);
        addView(snap);
        addView(volume);
    }

    /** @param height of the snap button in dp */
    void setSnapHeight(float height) {
        snapHeight = height;
    }

    /** Shows the current values if they have changed. */
    void update() {
        if (isReady() && (settings.snap != snap.isChecked() || !volume.isUpToDate())) show();
    }

    private void show() {
        if (!isReady()) return;
        boolean on = settings.snap;
        snap.icon(on ? Icon.MAGNET_ON_SCALE : Icon.MAGNET_OFF, 18).font(on ? 700 : 600, 11, 0);
        snap.setMark(look.checkMark(on), on);
        snap.setSurface(look.snapButton(on), look.snapInk(on), look.snapIcon(on));
        snap.setLabel(texts.get("Scale Snap"), texts.rightToLeft);
        volume.update(look.volume(), texts, "Settings volume");
    }

    /* ------------------------------------------------------------------------------ block */

    @Override
    public void setLook(PanelLook look) {
        this.look = look;
        show();
    }

    @Override
    public void setTexts(Texts texts) {
        this.texts = texts;
        show();
    }

    @Override
    public float heightAt(float width) {
        return px(Math.max(snapHeight, VOLUME_HEIGHT));
    }

    /* ----------------------------------------------------------------------------- layout */

    @Override
    boolean isReady() {
        return look != null && texts != null;
    }

    /** The labels keep their size; the volume bar gets shorter if there is not enough room. */
    @Override
    void arrange() {
        float snapWidth = snap.naturalWidth() + snap.trailingWidth() + 2 * (px(SNAP_PADDING) + hairline());
        place(snap, 0, (height() - px(snapHeight)) / 2, snapWidth, px(snapHeight));
        float left = snapWidth + px(GAP);
        float width = Math.max(px(SMALLEST_VOLUME), width() - left);
        place(volume, left, (height() - px(VOLUME_HEIGHT)) / 2, width, px(VOLUME_HEIGHT));
    }
}
