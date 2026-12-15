package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Edit buffer state. Columns and offsets count display cells, not bytes.
 *
 * @param contentEpoch changes whenever the content changes
 * @param cursorRow the primary cursor's zero-based row
 * @param cursorCol the primary cursor's display column
 * @param cursorOffset display cells from the document start, one per line break
 */
public record EditInfo(long contentEpoch, int byteCount, int lineCount, int cursorRow, int cursorCol,
        int cursorOffset, boolean canUndo, boolean canRedo, int tabWidth) {}
