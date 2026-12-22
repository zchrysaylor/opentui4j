package io.github.zchrysaylor.opentui4j.theme;

import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * The colors widgets use unless told otherwise, matching the Rust binding's {@code Theme}.
 *
 * @param background the app background, behind everything
 * @param surface panels and other raised areas
 * @param foreground body text
 * @param muted secondary text: hints, descriptions, placeholders
 * @param border borders of unfocused widgets
 * @param focus borders and highlights of the focused widget
 * @param accent accent color for emphasis and primary actions
 * @param accentForeground text drawn on {@code accent}
 * @param selection background of text selected with the mouse or keyboard
 * @param selectionForeground text of the selection
 * @param highlight background of the current item of a list or tab bar
 * @param highlightForeground text of the current item
 * @param input text input field background
 * @param inputFocused focused text input field background
 * @param cursor text cursor
 * @param track slider and scrollbar tracks
 * @param thumb slider and scrollbar thumbs
 * @param error errors
 * @param warning warnings
 * @param success success
 * @param mode whether this is a dark or light palette
 */
public record Theme(
        Color background,
        Color surface,
        Color foreground,
        Color muted,
        Color border,
        Color focus,
        Color accent,
        Color accentForeground,
        Color selection,
        Color selectionForeground,
        Color highlight,
        Color highlightForeground,
        Color input,
        Color inputFocused,
        Color cursor,
        Color track,
        Color thumb,
        Color error,
        Color warning,
        Color success,
        ThemeMode mode) {

    /** {@link #core()}. */
    public static final Theme CORE = new Theme(
            Color.TRANSPARENT, // background
            Color.TRANSPARENT, // surface
            Color.hex(0xffffff), // foreground
            Color.hex(0x888888), // muted
            Color.hex(0xffffff), // border
            Color.hex(0x00aaff), // focus
            Color.hex(0x00aaff), // accent
            Color.hex(0x000000), // accentForeground
            Color.hex(0x334455), // selection
            Color.hex(0xffffff), // selectionForeground
            Color.hex(0x334455), // highlight
            Color.hex(0xffff00), // highlightForeground
            Color.TRANSPARENT, // input
            Color.TRANSPARENT, // inputFocused
            Color.hex(0xffffff), // cursor
            Color.hex(0x252527), // track
            Color.hex(0x9a9ea3), // thumb
            Color.hex(0xff0000), // error
            Color.hex(0xffff00), // warning
            Color.hex(0x00ff00), // success
            ThemeMode.DARK);

    private static final Theme DARK = new Theme(
            Color.hex(0x12161c), // background
            Color.hex(0x1a2028), // surface
            Color.hex(0xdbe2ea), // foreground
            Color.hex(0x7d8a99), // muted
            Color.hex(0x435363), // border
            Color.hex(0x5fb3ff), // focus
            Color.hex(0x68d3a8), // accent
            Color.hex(0x12161c), // accentForeground
            Color.hex(0x2f4a63), // selection
            Color.hex(0xffffff), // selectionForeground
            Color.hex(0x26384a), // highlight
            Color.hex(0xffffff), // highlightForeground
            Color.hex(0x1e252e), // input
            Color.hex(0x243040), // inputFocused
            Color.hex(0xdbe2ea), // cursor
            Color.hex(0x252b33), // track
            Color.hex(0x6b7a8c), // thumb
            Color.hex(0xff6b6b), // error
            Color.hex(0xf0c674), // warning
            Color.hex(0x68d3a8), // success
            ThemeMode.DARK);

    private static final Theme LIGHT = new Theme(
            Color.hex(0xf7f8fa), // background
            Color.hex(0xeceff3), // surface
            Color.hex(0x1f2933), // foreground
            Color.hex(0x6b7785), // muted
            Color.hex(0xb8c2cc), // border
            Color.hex(0x1f6feb), // focus
            Color.hex(0x0f8a64), // accent
            Color.hex(0xffffff), // accentForeground
            Color.hex(0xc8ddf7), // selection
            Color.hex(0x1f2933), // selectionForeground
            Color.hex(0xdce7f3), // highlight
            Color.hex(0x0b1620), // highlightForeground
            Color.hex(0xeceff3), // input
            Color.hex(0xe1e8f0), // inputFocused
            Color.hex(0x1f2933), // cursor
            Color.hex(0xdde3e9), // track
            Color.hex(0x8a97a6), // thumb
            Color.hex(0xc53030), // error
            Color.hex(0xb7791f), // warning
            Color.hex(0x0f8a64), // success
            ThemeMode.LIGHT);

    private static final Theme TERMINAL = new Theme(
            Color.TRANSPARENT, // background
            Color.TRANSPARENT, // surface
            Color.DEFAULT_FG, // foreground
            Color.BRIGHT_BLACK, // muted
            Color.BRIGHT_BLACK, // border
            Color.BRIGHT_BLUE, // focus
            Color.CYAN, // accent
            Color.BLACK, // accentForeground
            Color.BLUE, // selection
            Color.BRIGHT_WHITE, // selectionForeground
            Color.BRIGHT_BLACK, // highlight
            Color.BRIGHT_WHITE, // highlightForeground
            Color.TRANSPARENT, // input
            Color.TRANSPARENT, // inputFocused
            Color.DEFAULT_FG, // cursor
            Color.BRIGHT_BLACK, // track
            Color.WHITE, // thumb
            Color.RED, // error
            Color.YELLOW, // warning
            Color.GREEN, // success
            ThemeMode.DARK);

    /** This theme with another background, such as {@link Color#TRANSPARENT} for offscreen painting. */
    public Theme withBackground(Color value) {
        return new Theme(value, surface, foreground, muted, border, focus, accent, accentForeground, selection,
                selectionForeground, highlight, highlightForeground, input, inputFocused, cursor, track, thumb, error,
                warning, success, mode);
    }

    /** The default colors of {@code @opentui/core}'s renderables, over the terminal's own background. The default. */
    public static Theme core() {
        return CORE;
    }

    /** A dark palette with explicit colors, so the app looks the same in every terminal. */
    public static Theme dark() {
        return DARK;
    }

    /** A light palette with explicit colors. */
    public static Theme light() {
        return LIGHT;
    }

    /** The terminal's own colors: its default foreground and background and its 16-color palette. */
    public static Theme terminal() {
        return TERMINAL;
    }

    /** {@link #dark()} or {@link #light()}. */
    public static Theme forMode(ThemeMode mode) {
        return mode == ThemeMode.LIGHT ? LIGHT : DARK;
    }

    /** The default theme, {@link #core()}. */
    public static Theme defaultTheme() {
        return CORE;
    }
}
