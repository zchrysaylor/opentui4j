package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * The emulated cursor as of the latest {@link EmbeddedTerminal#compose}.
 *
 * @param hasPosition false before the first compose and while the cursor is scrolled out of view
 * @param wideTail the cursor sits on the right half of a wide character
 * @param shape an {@code OT_EMBEDDED_TERMINAL_CURSOR_*} shape
 * @param color the program's cursor color, or {@code null}
 */
public record TerminalCursor(boolean hasPosition, int x, int y, boolean visible, boolean blinking, boolean wideTail,
        int shape, Color color) {}
