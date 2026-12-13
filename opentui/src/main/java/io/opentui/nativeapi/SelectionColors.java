package io.opentui.nativeapi;

import io.opentui.style.Color;

/**
 * Selection colors. {@code null} takes the color from {@link Context#setSelectionColors}; with no background from
 * either, the selection inverts its cells.
 */
public record SelectionColors(Color fg, Color bg) {
    public static final SelectionColors INHERIT = new SelectionColors(null, null);
}
