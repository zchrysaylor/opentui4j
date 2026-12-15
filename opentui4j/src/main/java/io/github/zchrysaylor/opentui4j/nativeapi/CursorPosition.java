package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Where the terminal cursor sits and whether it shows.
 *
 * @param x one-based column
 * @param y one-based row
 * @param visible whether the cursor shows
 */
public record CursorPosition(int x, int y, boolean visible) {}
