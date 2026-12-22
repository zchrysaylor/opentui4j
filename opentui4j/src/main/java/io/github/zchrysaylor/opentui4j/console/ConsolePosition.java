package io.github.zchrysaylor.opentui4j.console;

/** The screen edge a {@link TerminalConsole} covers. */
public enum ConsolePosition {
    TOP,
    BOTTOM,
    LEFT,
    RIGHT;

    /** The next edge clockwise: top, right, bottom, left. */
    public ConsolePosition next() {
        return switch (this) {
            case TOP -> RIGHT;
            case RIGHT -> BOTTOM;
            case BOTTOM -> LEFT;
            case LEFT -> TOP;
        };
    }

    /** The next edge counterclockwise. */
    public ConsolePosition previous() {
        return next().next().next();
    }

    /** Whether the console spans the screen's height, so its size is a share of the width. */
    public boolean isVertical() {
        return this == LEFT || this == RIGHT;
    }
}
