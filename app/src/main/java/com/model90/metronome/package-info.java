/**
 * The metronome itself, apart from its sound and its look.
 *
 * <p>The app starts with {@link MainActivity}, which creates the {@link Settings}, the {@link Metronome} and the
 * screen. Whatever the user does ends in a method of the metronome: it changes the settings, drives the sound and the
 * {@link Pendulum}, and tells its listeners what has changed. {@link DigitalMetronome} and {@link AudioSync} are parts
 * of it.
 *
 * <p>There are two mechanical models, Modern and Classic, and two digital ones, with an OLED and with an LCD. If both
 * kinds have a class for the same thing, that of the digital ones begins with "Digital".
 *
 * <p>The sound comes from {@code audio}. The views are in {@code ui}, except for the mechanical metronome, which has a
 * package of its own, {@code stage}. What the displays of the digital models show is drawn by {@code digital}. The
 * tools in {@code graphics} and {@code touch} serve all views and know nothing about the metronome.
 */
package com.model90.metronome;
