package com.model90.metronome.ui;

/**
 * Finds the largest size and the best place for the console in the window. It is centred on the whole screen if
 * possible, and keeps clear of the system bars and of the buttons in the upper right corner. These stand below
 * each other or side by side, whichever leaves more room.
 *
 * <p>All values are in dp, and as exact as possible: the smallest error could move the console by a pixel.
 */
final class ConsoleFit {

    /** Widths of the two buttons in both arrangements; 0 for a button that is not shown. */
    interface Buttons {
        float returnWidth(boolean sideBySide);

        float keepWidth(boolean sideBySide);
    }

    /** Position of the buttons from the corner of the usable area, and the space between them. */
    static final float BUTTONS_TOP = 8;
    static final float BUTTONS_RIGHT = 12;
    static final float BUTTON_HEIGHT = 36;
    static final float BUTTON_GAP = 7;
    static final float BUTTON_GAP_SIDEWAYS = 8;

    private static final float MARGIN = 6;
    private static final float LEAST_ROOM = 80;
    /** Space to be kept next to and below the buttons. */
    private static final float CLEARANCE_X = 10;
    private static final float CLEARANCE_Y = 8;
    /** An enlarged console may come this close to the edge of the window. */
    private static final float EDGE = 2;

    final boolean lying;
    /** Whether the buttons stand side by side. */
    boolean buttonsSideBySide;
    double scale;
    double centreX;
    double centreY;

    private final double width;
    private final double height;
    private final double consoleWidth;
    private final double consoleHeight;
    private final double corner;

    /** A corner of the area taken up by a button, measured from the left and the top of the window. */
    private static final class Obstacle {
        final double left;
        final double bottom;

        Obstacle(double left, double bottom) {
            this.left = left;
            this.bottom = bottom;
        }
    }

    /**
     * @param corner  radius of the console's corners, which may reach around those of the buttons
     * @param percent size chosen by the user; 100 is the largest size that fits
     */
    ConsoleFit(double width, double height, double safeLeft, double safeTop, double safeRight, double safeBottom,
               double corner, double percent, Buttons buttons) {
        this.width = width;
        this.height = height;
        this.corner = corner;
        lying = width / height >= 1.15;
        consoleWidth = lying ? Console.WIDTH_LYING : Console.WIDTH;
        consoleHeight = lying ? Console.HEIGHT_LYING : Console.HEIGHT;

        double bottom = height - safeBottom - MARGIN;
        double roomX = symmetricRoom(width, safeLeft + MARGIN, width - safeRight - MARGIN);
        double roomY = symmetricRoom(height, lying ? MARGIN : safeTop + MARGIN, bottom);
        double largest = Math.min(roomX / consoleWidth, roomY / consoleHeight);
        // The width of the buttons depends on their arrangement and the other way round.
        for (int i = 0; i < 3; i++) {
            boolean before = buttonsSideBySide;
            fitBelowButtons(largest, bottom, safeTop + BUTTONS_TOP, width - safeRight - BUTTONS_RIGHT, buttons);
            if (buttonsSideBySide == before) break;
        }
        enlarge(percent / 100);
    }

    /** Room around the middle of the window that is free on both sides. */
    private static double symmetricRoom(double size, double start, double end) {
        return Math.max(LEAST_ROOM, 2 * Math.min(size / 2 - start, end - size / 2));
    }

    private void fitBelowButtons(double largest, double bottom, double top, double right, Buttons buttons) {
        int first = Math.round(buttons.returnWidth(buttonsSideBySide));
        int second = Math.round(buttons.keepWidth(buttonsSideBySide));
        double below = top + BUTTON_HEIGHT + CLEARANCE_Y;
        Obstacle button = new Obstacle(right - first - CLEARANCE_X, below);
        Obstacle[] column = {button, new Obstacle(right - second - CLEARANCE_X, below + BUTTON_GAP + BUTTON_HEIGHT)};
        Obstacle[] row = {button, new Obstacle(right - first - BUTTON_GAP_SIDEWAYS - second - CLEARANCE_X, below)};
        if (second == 0) column = row = new Obstacle[]{button};

        centreX = width / 2;
        centreY = height / 2;
        double inColumn = largestBeside(column, largest);
        double inRow = largestBeside(row, largest);
        buttonsSideBySide = lying ? inRow > inColumn + 0.004 : inRow >= inColumn - 0.001;
        scale = buttonsSideBySide ? inRow : inColumn;
        if (scale >= largest - 0.0005) {
            scale = largest;
            return;
        }
        // Off the middle, below a row of buttons, only if that makes a real difference.
        double room = Math.max(LEAST_ROOM, bottom - below);
        double lower = Math.min(largest, room / consoleHeight);
        if (lower > scale * (lying ? 1.15 : 1.03)) {
            scale = lower;
            buttonsSideBySide = true;
            centreY = below + Math.max(consoleHeight * scale, room) / 2;
        }
    }

    /** The largest scale at which the console in the middle of the window touches none of the buttons. */
    private double largestBeside(Obstacle[] obstacles, double largest) {
        if (!touches(obstacles, largest)) return largest;
        double low = 0;
        double high = largest;
        for (int i = 0; i < 14; i++) {
            double middle = (low + high) / 2;
            if (touches(obstacles, middle)) high = middle;
            else low = middle;
        }
        return low;
    }

    private boolean touches(Obstacle[] obstacles, double scale) {
        double right = centreX + consoleWidth * scale / 2;
        double top = centreY - consoleHeight * scale / 2;
        double radius = corner * scale;
        for (Obstacle obstacle : obstacles) {
            if (right <= obstacle.left || top >= obstacle.bottom) continue;
            double dx = obstacle.left - (right - radius);
            double dy = obstacle.bottom - (top + radius);
            boolean inFrontOfCorner = dx > 0 && dy < 0 && dx * dx + dy * dy >= radius * radius;
            if (!inFrontOfCorner) return true;
        }
        return false;
    }

    /** Applies the size chosen by the user. Above 100 percent the console may cover everything but the edge. */
    private void enlarge(double factor) {
        scale *= factor;
        if (factor <= 1) return;
        scale = Math.min(scale, Math.min((width - 2 * EDGE) / consoleWidth, (height - 2 * EDGE) / consoleHeight));
        double half = consoleHeight * scale / 2;
        centreY = Math.max(EDGE + half, Math.min(height - EDGE - half, centreY));
    }
}
