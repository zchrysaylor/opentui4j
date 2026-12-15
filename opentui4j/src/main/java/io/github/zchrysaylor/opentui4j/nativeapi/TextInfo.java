package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Text measurements. Widths count display columns, not bytes.
 *
 * @param widthTotal sum of unwrapped line widths, excluding line separators
 * @param virtualLineCount lines after wrapping
 * @param widthMax the widest unwrapped line
 */
public record TextInfo(int byteCount, int widthTotal, int lineCount, int virtualLineCount, int widthMax) {}
