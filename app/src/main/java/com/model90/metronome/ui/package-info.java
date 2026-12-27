/**
 * All views except for the mechanical metronome. They paint themselves; there are no layouts or styles in XML.
 *
 * <p>{@link AppScreen} shows a {@link MechanicalScreen} or a {@link DigitalScreen} and, while a dialog is open, a
 * {@link DialogLayer} above it. The other classes form these groups:
 * <ul>
 * <li>Foundation: {@link Panel} places parts on a surface; {@link PushButton}, {@link Slider}, {@link Label} and
 *     {@link ScrollArea} are the most common ones.
 * <li>Cards around the mechanical metronome: {@link TempoCard}, {@link ControlCard} and, while these are hidden,
 *     {@link TempoHeader}. Their sizes come from {@link Metrics}.
 * <li>Settings: a {@link SettingsPanel} has two {@link SettingsPage}s. {@link Stack} and {@link Grid} arrange what is
 *     on them, such as {@link SettingRow}, {@link ChoiceRow} and {@link ToggleCell}. All of these are {@link Block}s.
 * <li>Digital models: {@link Console} with its {@link Display}, and in front of it the {@link ConsoleOverlay} with
 *     whatever moves or opens there. {@link ConsoleFit} finds the place for both.
 * <li>Dialogs: the subclasses of {@link DialogPanel}. The parts of the one for the audio sync begin with "Sync".
 * <li>Colors and surfaces: {@link CardLook}, {@link PanelLook}, {@link ConsoleLook}, {@link DialogLook} and
 *     {@link SyncLook}.
 * </ul>
 *
 * <p>Three rules apply to all of them:
 * <ul>
 * <li>Positions are exact, down to fractions of a pixel. Each panel places its parts itself, see {@link Panel#arrange},
 *     because Android's own layout only knows whole pixels.
 * <li>Numbers in the code are in dp, while everything that is measured and placed is in pixels. Comments name the
 *     exceptions.
 * <li>Views never change the settings. They call the {@link com.model90.metronome.Metronome}, which tells its listeners
 *     with flags what has changed.
 * </ul>
 */
package com.model90.metronome.ui;
