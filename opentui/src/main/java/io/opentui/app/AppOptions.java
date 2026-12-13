package io.opentui.app;

import io.opentui.host.HostOptions;
import io.opentui.theme.Theme;
import java.util.Objects;

/**
 * How an {@link App} sets up its terminal and behaves. Immutable; change it with the {@code with*} methods.
 *
 * @param host how the host creates its Context and Session and sets up the terminal
 * @param theme the colors widgets use by default
 * @param lightTheme the theme for a light terminal background, or {@code null} to always use {@code theme}
 * @param maxFps the most frames per second the event loop paints
 * @param exitOnCtrlC quit on an unhandled Ctrl+C
 * @param tabFocus move focus with an unhandled Tab and Shift+Tab
 * @param focusOnClick focus the nearest focusable widget under a left click
 * @param copyOnSelect copy finished mouse selections to the clipboard
 * @param title the window title, or {@code null} to leave it
 */
public record AppOptions(HostOptions host, Theme theme, Theme lightTheme, int maxFps, boolean exitOnCtrlC,
        boolean tabFocus, boolean focusOnClick, boolean copyOnSelect, String title) {

    public static final AppOptions DEFAULT =
            new AppOptions(HostOptions.DEFAULT, Theme.dark(), null, 60, true, true, true, true, null);

    public AppOptions {
        host = Objects.requireNonNullElse(host, HostOptions.DEFAULT);
        theme = Objects.requireNonNullElse(theme, Theme.dark());
        if (maxFps <= 0) {
            throw new IllegalArgumentException("maxFps must be positive: " + maxFps);
        }
    }

    public static AppOptions defaults() {
        return DEFAULT;
    }

    public AppOptions withHost(HostOptions v) {
        return new AppOptions(v, theme, lightTheme, maxFps, exitOnCtrlC, tabFocus, focusOnClick, copyOnSelect, title);
    }

    public AppOptions withTheme(Theme v) {
        return new AppOptions(host, v, lightTheme, maxFps, exitOnCtrlC, tabFocus, focusOnClick, copyOnSelect, title);
    }

    public AppOptions withLightTheme(Theme v) {
        return new AppOptions(host, theme, v, maxFps, exitOnCtrlC, tabFocus, focusOnClick, copyOnSelect, title);
    }

    public AppOptions withMaxFps(int v) {
        return new AppOptions(host, theme, lightTheme, v, exitOnCtrlC, tabFocus, focusOnClick, copyOnSelect, title);
    }

    public AppOptions withExitOnCtrlC(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, v, tabFocus, focusOnClick, copyOnSelect, title);
    }

    public AppOptions withTabFocus(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, v, focusOnClick, copyOnSelect, title);
    }

    public AppOptions withFocusOnClick(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, tabFocus, v, copyOnSelect, title);
    }

    public AppOptions withCopyOnSelect(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, tabFocus, focusOnClick, v, title);
    }

    public AppOptions withTitle(String v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, tabFocus, focusOnClick, copyOnSelect, v);
    }
}
