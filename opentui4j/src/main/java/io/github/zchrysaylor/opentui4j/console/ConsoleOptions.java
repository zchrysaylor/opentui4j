package io.github.zchrysaylor.opentui4j.console;

import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;

/**
 * How a {@link TerminalConsole} looks and what it keeps.
 *
 * @param position the screen edge it covers
 * @param sizePercent its share of the screen's height, or of its width at the left or right, from 1 to 100
 * @param colorInfo color of {@link TerminalConsole.LogLevel#INFO} entries
 * @param colorWarn color of {@link TerminalConsole.LogLevel#WARN} entries
 * @param colorError color of {@link TerminalConsole.LogLevel#ERROR} entries
 * @param colorDebug color of {@link TerminalConsole.LogLevel#DEBUG} entries
 * @param colorDefault color of {@link TerminalConsole.LogLevel#LOG} entries
 * @param backgroundColor background behind the entries
 * @param title text in the middle of the title bar
 * @param titleBarColor background of the title bar
 * @param titleBarTextColor color of the title
 * @param maxStoredLogs how many entries to keep; older ones are dropped
 * @param startInDebugMode whether to begin with {@link TerminalConsole#debugMode(boolean)} on
 */
public record ConsoleOptions(ConsolePosition position, int sizePercent, Color colorInfo, Color colorWarn,
        Color colorError, Color colorDebug, Color colorDefault, Color backgroundColor, String title,
        Color titleBarColor, Color titleBarTextColor, int maxStoredLogs, boolean startInDebugMode) {
    /**
     * {@code @opentui/core}'s colors, at the bottom 30% of the screen, keeping 1000 entries. Core's backgrounds are 70%
     * opaque, which lets the text below show through the spaces between words; these are opaque. Give a background with
     * alpha to see what is below.
     */
    public static final ConsoleOptions DEFAULT = new ConsoleOptions(ConsolePosition.BOTTOM, 30,
            Color.rgb(0, 255, 255), Color.rgb(255, 255, 0), Color.rgb(255, 0, 0), Color.rgb(128, 128, 128),
            Color.rgb(255, 255, 255), Color.rgb(26, 26, 26), "Console", Color.rgb(13, 13, 13),
            Color.rgb(255, 255, 255), 1000, false);

    public ConsoleOptions {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(colorInfo, "colorInfo");
        Objects.requireNonNull(colorWarn, "colorWarn");
        Objects.requireNonNull(colorError, "colorError");
        Objects.requireNonNull(colorDebug, "colorDebug");
        Objects.requireNonNull(colorDefault, "colorDefault");
        Objects.requireNonNull(backgroundColor, "backgroundColor");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(titleBarColor, "titleBarColor");
        Objects.requireNonNull(titleBarTextColor, "titleBarTextColor");
        if (sizePercent < 1 || sizePercent > 100) {
            throw new IllegalArgumentException("sizePercent must be from 1 to 100: " + sizePercent);
        }
        if (maxStoredLogs <= 0) {
            throw new IllegalArgumentException("maxStoredLogs must be positive: " + maxStoredLogs);
        }
    }

    public ConsoleOptions withPosition(ConsolePosition v) {
        return new ConsoleOptions(v, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withSizePercent(int v) {
        return new ConsoleOptions(position, v, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withColorInfo(Color v) {
        return new ConsoleOptions(position, sizePercent, v, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withColorWarn(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, v, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withColorError(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, v, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withColorDebug(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, v, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withColorDefault(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, v,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withBackgroundColor(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault, v,
                title, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withTitle(String v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, v, titleBarColor, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withTitleBarColor(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, v, titleBarTextColor, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withTitleBarTextColor(Color v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, v, maxStoredLogs, startInDebugMode);
    }

    public ConsoleOptions withMaxStoredLogs(int v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, v, startInDebugMode);
    }

    public ConsoleOptions withStartInDebugMode(boolean v) {
        return new ConsoleOptions(position, sizePercent, colorInfo, colorWarn, colorError, colorDebug, colorDefault,
                backgroundColor, title, titleBarColor, titleBarTextColor, maxStoredLogs, v);
    }
}
