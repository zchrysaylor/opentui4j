package io.github.zchrysaylor.opentui4j.theme;

import io.github.zchrysaylor.opentui4j.style.Color;

/** Whether the terminal has a dark or a light background. */
public enum ThemeMode {
    DARK,
    LIGHT;

    /**
     * Classifies a background color by its perceived brightness, {@code (299 R + 587 G + 114 B) / 1000} above 128
     * without rounding, as Core does.
     */
    public static ThemeMode fromBackground(Color color) {
        int brightness = color.r() * 299 + color.g() * 587 + color.b() * 114;
        return brightness > 128_000 ? LIGHT : DARK;
    }
}
