package io.github.zchrysaylor.opentui4j.app;

import io.github.zchrysaylor.opentui4j.host.HostOptions;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Objects;

/**
 * How an {@link App} sets up its terminal and behaves. Immutable; change it with the {@code with*} methods.
 *
 * @param host how the host creates its Context and Session and sets up the terminal
 * @param theme the colors widgets use by default
 * @param lightTheme the theme for a light terminal background, or {@code null} to always use {@code theme}
 * @param maxFps the most frames per second the event loop paints
 * @param exitOnCtrlC quit on an unhandled Ctrl+C
 * @param suspendOnCtrlZ suspend the process to the shell on an unhandled Ctrl+Z
 * @param tabFocus move focus with an unhandled Tab and Shift+Tab
 * @param focusOnClick focus the nearest focusable widget under a left click
 * @param copyOnSelect copy finished mouse selections to the clipboard
 * @param captureStderr redirect process stderr into a pipe while running, emit lines via {@link App#onStderr}, and
 *     replay captured bytes to real stderr after the terminal is restored
 * @param title the window title, or {@code null} to leave it
 * @param backgroundColor the screen's background, or {@code null} for the theme's
 * @param selectionBg background of selected text, or {@code null} for the theme's
 * @param selectionFg color of selected text, or {@code null} for the theme's
 * @param gatherStats keep the time each frame took for {@link App#getStats()}
 * @param maxStatSamples how many frame times to keep
 */
public record AppOptions(HostOptions host, Theme theme, Theme lightTheme, int maxFps, boolean exitOnCtrlC,
        boolean suspendOnCtrlZ, boolean tabFocus, boolean focusOnClick, boolean copyOnSelect, boolean captureStderr,
        String title, Color backgroundColor, Color selectionBg, Color selectionFg, boolean gatherStats,
        int maxStatSamples) {
    private static final int STAT_SAMPLES = 300;

    /** The behavior and colors of {@code @opentui/core}: {@link Theme#core()}, and Tab does not move focus. */
    public static final AppOptions DEFAULT =
            new AppOptions(HostOptions.DEFAULT, Theme.core(), null, 60, true, true, false, true, true, false, null);

    public AppOptions {
        host = Objects.requireNonNullElse(host, HostOptions.DEFAULT);
        theme = Objects.requireNonNullElse(theme, Theme.core());
        if (maxFps <= 0) {
            throw new IllegalArgumentException("maxFps must be positive: " + maxFps);
        }
        if (maxStatSamples <= 0) {
            throw new IllegalArgumentException("maxStatSamples must be positive: " + maxStatSamples);
        }
    }

    /** Options with the theme's background and selection colors, not gathering stats. */
    public AppOptions(HostOptions host, Theme theme, Theme lightTheme, int maxFps, boolean exitOnCtrlC,
            boolean suspendOnCtrlZ, boolean tabFocus, boolean focusOnClick, boolean copyOnSelect,
            boolean captureStderr, String title) {
        this(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick, copyOnSelect,
                captureStderr, title, null, null, null, false, STAT_SAMPLES);
    }

    /** Backwards-compatible constructor using default {@code suspendOnCtrlZ = true} and {@code captureStderr = false}. */
    public AppOptions(HostOptions host, Theme theme, Theme lightTheme, int maxFps, boolean exitOnCtrlC,
            boolean tabFocus, boolean focusOnClick, boolean copyOnSelect, String title) {
        this(host, theme, lightTheme, maxFps, exitOnCtrlC, true, tabFocus, focusOnClick, copyOnSelect, false, title);
    }

    public static AppOptions defaults() {
        return DEFAULT;
    }

    /** {@link #DEFAULT} with the {@link Theme#dark()} palette, and Tab and Shift+Tab moving focus. */
    public static AppOptions themed() {
        return DEFAULT.withTheme(Theme.dark()).withTabFocus(true);
    }

    public AppOptions withHost(HostOptions v) {
        return new AppOptions(v, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withTheme(Theme v) {
        return new AppOptions(host, v, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withLightTheme(Theme v) {
        return new AppOptions(host, theme, v, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withMaxFps(int v) {
        return new AppOptions(host, theme, lightTheme, v, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withExitOnCtrlC(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, v, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withSuspendOnCtrlZ(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, v, tabFocus, focusOnClick, copyOnSelect,
                captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats, maxStatSamples);
    }

    public AppOptions withTabFocus(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, v, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withFocusOnClick(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, v, copyOnSelect,
                captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats, maxStatSamples);
    }

    public AppOptions withCopyOnSelect(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick, v,
                captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats, maxStatSamples);
    }

    public AppOptions withCaptureStderr(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, v, title, backgroundColor, selectionBg, selectionFg, gatherStats, maxStatSamples);
    }

    public AppOptions withTitle(String v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, v, backgroundColor, selectionBg, selectionFg, gatherStats,
                maxStatSamples);
    }

    public AppOptions withBackgroundColor(Color v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, v, selectionBg, selectionFg, gatherStats, maxStatSamples);
    }

    public AppOptions withSelectionBg(Color v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, v, selectionFg, gatherStats, maxStatSamples);
    }

    public AppOptions withSelectionFg(Color v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, v, gatherStats, maxStatSamples);
    }

    public AppOptions withGatherStats(boolean v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, v, maxStatSamples);
    }

    public AppOptions withMaxStatSamples(int v) {
        return new AppOptions(host, theme, lightTheme, maxFps, exitOnCtrlC, suspendOnCtrlZ, tabFocus, focusOnClick,
                copyOnSelect, captureStderr, title, backgroundColor, selectionBg, selectionFg, gatherStats, v);
    }
}
