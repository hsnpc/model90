package com.model90.metronome.ui;

import android.content.Context;

import com.model90.metronome.Texts;

import java.util.ArrayList;
import java.util.List;

/** Several parts that are laid out together. Each of them can be left out. */
abstract class BlockGroup extends Panel implements Block {

    private final List<Block> blocks = new ArrayList<>();
    private final List<Block> shown = new ArrayList<>();

    BlockGroup(Context context) {
        super(context);
    }

    final void add(Block block) {
        blocks.add(block);
        shown.add(block);
        addView(block.view());
    }

    /** Includes a part or leaves it out. This shows with the next layout. */
    final void show(Block block, boolean show) {
        if (show == shown.contains(block)) return;
        if (!show) {
            shown.remove(block);
            return;
        }
        int position = 0;
        for (Block before : blocks.subList(0, blocks.indexOf(block))) {
            if (shown.contains(before)) position++;
        }
        shown.add(position, block);
    }

    final List<Block> shownBlocks() {
        return shown;
    }

    @Override
    public void setLook(PanelLook look) {
        for (Block block : blocks) block.setLook(look);
    }

    @Override
    public void setTexts(Texts texts) {
        for (Block block : blocks) block.setTexts(texts);
    }

    @Override
    public void resetLabels() {
        for (Block block : shown) block.resetLabels();
    }

    @Override
    void arrange() {
        for (Block block : blocks) block.view().setVisibility(shown.contains(block) ? VISIBLE : INVISIBLE);
        arrangeShown();
    }

    /** Places the parts that are not left out. */
    abstract void arrangeShown();
}
