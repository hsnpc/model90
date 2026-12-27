/**
 * The sound. The app calculates every beat and every click itself; there are no recordings.
 *
 * <p>The {@link AudioEngine} is told which {@link BeatPattern} to play and how fast. On a thread of its own it lets the
 * {@link BeatScheduler} hand the sounds that are due to the {@link Mixer}, which adds them up. They are kept in the
 * {@link SoundBank} and made by the {@link Synth}. The {@link AudioClock} finds out which moment of the sound belongs
 * on the screen, because it takes a while from the app to the ear.
 */
package com.model90.metronome.audio;
