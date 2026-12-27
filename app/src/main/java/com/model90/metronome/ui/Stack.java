package com.model90.metronome.ui;

import android.annotation.SuppressLint;
import android.content.Context;

/** Parts below each other, all of the same width. */
@SuppressLint("ViewConstructor")
class Stack extends BlockGroup {

    private float gap;
    private float paddingX;
    private float paddingY;

    /** @param gap space between the parts in dp */
    Stack(Context context, float gap) {
        super(context);
        this.gap = gap;
    }

    /** Sizes in dp. */
    final void setSpacing(float gap, float paddingX, float paddingY) {
        this.gap = gap;
        this.paddingX = paddingX;
        this.paddingY = paddingY;
    }

    /** Width between the paddings. */
    final float innerWidth(float width) {
        return width - 2 * px(paddingX);
    }

    /** Width of the parts. */
    float columnWidth(float width) {
        return innerWidth(width);
    }

    @Override
    public final float widthAt(float width) {
        return columnWidth(width) + 2 * px(paddingX);
    }

    @Override
    public void fit(float width) {
        resetLabels();
        float column = columnWidth(width);
        for (Block block : shownBlocks()) block.fit(column);
    }

    @Override
    public float heightAt(float width) {
        float column = columnWidth(width);
        float height = 2 * px(paddingY) + (shownBlocks().size() - 1) * px(gap);
        for (Block block : shownBlocks()) height += block.heightAt(column);
        return height;
    }

    @Override
    void arrangeShown() {
        float column = columnWidth(width());
        float y = px(paddingY);
        for (Block block : shownBlocks()) {
            float height = block.heightAt(column);
            place(block.view(), px(paddingX), y, column, height);
            y += height + px(gap);
        }
    }
}
