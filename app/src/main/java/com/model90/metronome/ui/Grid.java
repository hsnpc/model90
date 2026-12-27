package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** Parts in columns of equal width, in two of them unless told otherwise. Wide ones have a row of their own. */
@SuppressLint("ViewConstructor")
final class Grid extends BlockGroup {

    private final float columnGap;
    private final float rowGap;
    private final List<Block> wide = new ArrayList<>();
    private int columns = 2;
    private boolean mirrored;

    /**
     * @param columnGap space between the columns in dp
     * @param rowGap    space between the rows in dp
     */
    Grid(Context context, float columnGap, float rowGap) {
        super(context);
        this.columnGap = columnGap;
        this.rowGap = rowGap;
    }

    Grid columns(int columns) {
        this.columns = columns;
        return this;
    }

    /** Fills the rows from the right. */
    Grid mirrored(boolean mirrored) {
        this.mirrored = mirrored;
        setLayoutDirection(mirrored ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        return this;
    }

    void setWide(Block block, boolean isWide) {
        wide.remove(block);
        if (isWide) wide.add(block);
    }

    /**
     * Distance of a column from the side where the rows start, without the gaps. The widths of the columns can differ
     * by a rounding error.
     */
    private float columnStart(int column, float width) {
        return columnStart(column, columns, width - (columns - 1) * px(columnGap));
    }

    @Override
    public float smallestWidth() {
        return (columns - 1) * px(columnGap);
    }

    /** @param position in the row, counted from the side where the rows start */
    private float widthOf(Block block, int position, float width) {
        if (wide.contains(block)) return width;
        return columnStart(position + 1, width) - columnStart(position, width);
    }

    private List<List<Block>> rows() {
        List<List<Block>> rows = new ArrayList<>();
        List<Block> open = null;
        for (Block block : shownBlocks()) {
            boolean isWide = wide.contains(block);
            if (open == null || isWide || open.size() == columns) {
                open = new ArrayList<>();
                rows.add(open);
            }
            open.add(block);
            if (isWide) open = null;
        }
        return rows;
    }

    @Override
    public void fit(float width) {
        for (List<Block> row : rows()) {
            for (int i = 0; i < row.size(); i++) row.get(i).fit(widthOf(row.get(i), i, width));
        }
    }

    private float rowHeight(List<Block> row, float width) {
        float height = 0;
        for (int i = 0; i < row.size(); i++) {
            height = Math.max(height, row.get(i).heightAt(widthOf(row.get(i), i, width)));
        }
        return height;
    }

    @Override
    public float heightAt(float width) {
        float height = 0;
        for (List<Block> row : rows()) height += rowHeight(row, width) + px(rowGap);
        return height - px(rowGap);
    }

    @Override
    void arrangeShown() {
        float y = 0;
        for (List<Block> row : rows()) {
            float height = rowHeight(row, width());
            for (int i = 0; i < row.size(); i++) placeInRow(row.get(i), i, y, height);
            y += height + px(rowGap);
        }
    }

    private void placeInRow(Block block, int position, float y, float rowHeight) {
        float width = widthOf(block, position, width());
        float start = columnStart(position, width()) + position * px(columnGap);
        float height = block.fillsHeight() ? rowHeight : block.heightAt(width);
        placeFromStart(block.view(), mirrored, start, y, width, height);
    }
}
