package io.opentui.nativeapi;

/**
 * One wrapped line of text.
 *
 * @param sourceLine the zero-based logical line this row belongs to
 * @param wrapIndex zero for a line's first row, then one more for each wrapped row
 */
public record VisualLine(int startColumn, int width, int sourceLine, int wrapIndex) {}
