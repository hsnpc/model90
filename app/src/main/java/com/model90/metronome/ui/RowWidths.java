package com.model90.metronome.ui;

/** Shares out the width of a row whose parts may be too wide for it. */
final class RowWidths {

    private RowWidths() {
    }

    /**
     * Lets all parts give way in proportion to their size, but none of them beyond its least size.
     *
     * @return the widths of the parts
     */
    static float[] shrink(float room, float[] natural, float[] least) {
        float[] widths = natural.clone();
        boolean[] fixed = new boolean[natural.length];
        while (true) {
            float missing = -room;
            float flexible = 0;
            for (int i = 0; i < widths.length; i++) {
                missing += fixed[i] ? widths[i] : natural[i];
                if (!fixed[i]) flexible += natural[i];
            }
            if (missing <= 0 || flexible == 0) return widths;
            boolean done = true;
            for (int i = 0; i < widths.length; i++) {
                if (fixed[i]) continue;
                widths[i] = natural[i] - missing * natural[i] / flexible;
                if (widths[i] >= least[i]) continue;
                widths[i] = least[i];
                fixed[i] = true;
                done = false;
            }
            if (done) return widths;
        }
    }
}
