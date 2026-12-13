package io.opentui.nativeapi;

/** Text buffer counts. Widths count display columns. */
public record TextBufferInfo(long contentEpoch, int byteCount, int widthTotal, int lineCount, int tabWidth) {}
