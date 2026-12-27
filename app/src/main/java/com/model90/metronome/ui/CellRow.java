package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

/**
 * A cell of a fixed width and beside it a part that takes the rest of the row. The cell can be left out. If their
 * heights differ, both stand on the bottom.
 */
@SuppressLint("ViewConstructor")
final class CellRow extends BlockGroup {

    private final Block cell;
    private final float cellWidth;
    private final float gap;

    /**
     * @param cellWidth in dp
     * @param gap       space between the cell and the part in dp
     */
    CellRow(Context context, Block cell, float cellWidth, float gap, Block part) {
        super(context);
        this.cell = cell;
        this.cellWidth = cellWidth;
        this.gap = gap;
        add(cell);
        add(part);
    }

    /** Where the part begins, in pixels. */
    private float start() {
        return shownBlocks().contains(cell) ? px(cellWidth + gap) : 0;
    }

    private float widthOf(Block block, float width) {
        return block == cell ? px(cellWidth) : width - start();
    }

    @Override
    public float smallestWidth() {
        return start();
    }

    @Override
    public void fit(float width) {
        for (Block block : shownBlocks()) block.fit(widthOf(block, width));
    }

    @Override
    public float heightAt(float width) {
        float height = 0;
        for (Block block : shownBlocks()) height = Math.max(height, block.heightAt(widthOf(block, width)));
        return height;
    }

    @Override
    void arrangeShown() {
        for (Block block : shownBlocks()) {
            float width = widthOf(block, width());
            float height = block.heightAt(width);
            place(block.view(), block == cell ? 0 : start(), height() - height, width, height);
        }
    }
}
