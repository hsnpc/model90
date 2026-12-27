package com.model90.metronome.ui;

import android.content.Context;

import com.model90.metronome.Settings;

/** The way to the audio sync: a cell that opens its dialog and shows by how much the picture is shifted. */
final class AudioSyncEntry {

    final BadgeCell cell;
    final SettingRow row;

    AudioSyncEntry(Context context, Runnable open) {
        cell = BadgeCell.opening(context, "Audio Sync...", open);
        cell.setGap(8);
        row = new SettingRow(context, "Audio Delay Compensation", "Audio Delay", cell).keepWords();
    }

    /** Arranges the entry for one of the stages of a {@link SettingsPage}. */
    void setStage(int stage) {
        if (stage == 0) row.below(12, 5);
        else row.beside(11, true, 204, 0.68f);
        row.abbreviate(stage > 0);
    }

    void update(Settings settings, PanelLook look) {
        int sync = settings.syncMs();
        cell.showValue(SyncSum.textOf(sync), look.syncBadge(sync != 0), look.syncBadgeInk(sync != 0));
    }
}
