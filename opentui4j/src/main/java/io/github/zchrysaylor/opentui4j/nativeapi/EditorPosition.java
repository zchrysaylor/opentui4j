package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * A cursor position in an editor view.
 *
 * @param visualRow row within the viewport's wrapped lines
 * @param visualCol display cells from the viewport's left edge
 * @param offset display cells from the document start, one per newline
 */
public record EditorPosition(int visualRow, int visualCol, int logicalRow, int logicalCol, int offset) {}
