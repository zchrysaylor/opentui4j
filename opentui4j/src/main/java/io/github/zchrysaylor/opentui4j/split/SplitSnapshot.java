package io.github.zchrysaylor.opentui4j.split;

import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import java.util.Objects;

/**
 * One block of rows to append to the scrollback above a {@link SplitFooter}, as the C ABI's
 * {@code ot_split_snapshot}: a Context-owned {@link Buffer} whose rows are written top to bottom.
 *
 * <p>The snapshot owns its buffer: {@link #close()} closes it. {@link SplitFooter#write(SplitSnapshot)} takes
 * ownership and closes the snapshot once its rows are written or dropped.
 */
public final class SplitSnapshot implements AutoCloseable {
    private final Buffer buffer;
    private final int rowColumns;
    private final boolean startOnNewLine;
    private final boolean trailingNewline;

    /**
     * @param buffer the rows; it must belong to the footer Session's Context
     * @param rowColumns columns of each row to write, from the left: at most the buffer's width
     * @param startOnNewLine start on a new row when the previous snapshot ended inside one
     * @param trailingNewline end the last row with a newline
     */
    public SplitSnapshot(Buffer buffer, int rowColumns, boolean startOnNewLine, boolean trailingNewline) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        if (rowColumns < 0 || rowColumns > buffer.width()) {
            throw new IllegalArgumentException("rowColumns must be between 0 and the buffer width " + buffer.width());
        }
        this.rowColumns = rowColumns;
        this.startOnNewLine = startOnNewLine;
        this.trailingNewline = trailingNewline;
    }

    /** Every column of every row, on a new line, ending with a newline: Core's defaults. */
    public static SplitSnapshot of(Buffer buffer) {
        return new SplitSnapshot(buffer, buffer.width(), true, true);
    }

    public Buffer buffer() {
        return buffer;
    }

    public int width() {
        return buffer.width();
    }

    /** The rows this snapshot appends. */
    public int height() {
        return buffer.height();
    }

    public int rowColumns() {
        return rowColumns;
    }

    public boolean startOnNewLine() {
        return startOnNewLine;
    }

    public boolean trailingNewline() {
        return trailingNewline;
    }

    public boolean isClosed() {
        return buffer.isClosed();
    }

    /** Closes the buffer. Idempotent. */
    @Override
    public void close() {
        buffer.close();
    }

    @Override
    public String toString() {
        return "SplitSnapshot[" + buffer.width() + "x" + buffer.height() + ", rowColumns=" + rowColumns
                + ", startOnNewLine=" + startOnNewLine + ", trailingNewline=" + trailingNewline + "]";
    }
}
