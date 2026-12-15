package io.github.zchrysaylor.opentui4j.parts.theme;

import io.github.zchrysaylor.opentui4j.theme.ThemeMode;

/** The mode a {@link ThemeStore} resolves: dark, light, or whatever the terminal reports. */
public enum ThemeModeSetting {
    DARK,
    LIGHT,
    SYSTEM;

    /** The setting for a detected terminal mode. */
    public static ThemeModeSetting of(ThemeMode mode) {
        return mode == ThemeMode.LIGHT ? LIGHT : DARK;
    }
}
