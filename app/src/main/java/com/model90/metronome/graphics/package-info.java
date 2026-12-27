/**
 * Tools for drawing, which know nothing about the metronome.
 * <ul>
 * <li>Text: {@link TextStyle} for a single line, {@link Paragraph} for several, {@link StyledText} for mixed styles.
 * <li>Surfaces: {@link Box} with border, gradient and shadows; {@link LiveBlur} and {@link BlurredBackdrop} for frosted
 *     glass.
 * <li>Vector drawings: {@link Scene}, whose shapes are read by {@link SvgPath}, and the {@link Icon}s for buttons.
 * <li>Motion: {@link Transition} for a short change, {@link FrameLoop} for as long as something moves.
 * <li>Finished pictures: {@link Textures} and {@link KeptPicture}, so that only what has changed is painted again.
 * </ul>
 *
 * <p>The look of the app was designed in a browser. Comments that mention browsers explain a rule of theirs that
 * Android does not follow by itself.
 */
package com.model90.metronome.graphics;
