/**
 * The mechanical metronome, which swings and can be touched.
 *
 * <p>{@link StageView} puts it together from layers: the case and the levers of {@link MetronomeArt}, the
 * {@link ScaleArt}, the rod and the weight of {@link PendulumArt}, and a {@link SimpleShadow} or {@link ComplexShadow}.
 * {@link StageTouch} is responsible for fingers and mouse. All of them measure in the units of a stage that is 460 wide
 * and 648 high; {@link ModelShape} has the measures in which the Modern and the Classic model differ.
 */
package com.model90.metronome.stage;
