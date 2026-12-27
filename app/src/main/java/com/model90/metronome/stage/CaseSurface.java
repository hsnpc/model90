package com.model90.metronome.stage;

/** A surface of the case behind the pendulum. It leans back, away from the plane in which the pendulum swings. */
enum CaseSurface {

    /** The bottom of the opening with the scale. */
    RECESS(-11.5, 0.1987),
    /** The front of the case around the opening. */
    FRAME(-3.5, 0.210);

    /** Position in front of the plane of the swing, where the surface starts at the shelf. */
    final double depth;
    /** By how much the surface moves back with each unit of height. */
    final double slope;

    CaseSurface(double depth, double slope) {
        this.depth = depth;
        this.slope = slope;
    }
}
