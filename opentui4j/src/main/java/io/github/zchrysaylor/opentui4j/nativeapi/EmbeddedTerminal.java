package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEmbeddedTerminalCursor;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEmbeddedTerminalOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEmbeddedTerminalScrollbar;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.io.ByteArrayOutputStream;
import java.lang.foreign.MemorySegment;

/**
 * A terminal emulator owned by a Context: it parses a program's output, keeps its screen and scrollback, and encodes
 * input the way that program asked for it. The host moves the bytes.
 */
public final class EmbeddedTerminal extends NativeResource {
    /** The most bytes one native write or paste accepts; {@link #write(byte[])} splits longer input. */
    public static final int INPUT_BYTES_MAX = OpenTuiConstants.OT_EMBEDDED_TERMINAL_INPUT_BYTES_MAX;

    private EmbeddedTerminal(Context context, MemorySegment handle) {
        super(context, handle);
    }

    /** 80 by 24 with 10 MB of scrollback. */
    public static EmbeddedTerminal create(Context context) {
        return create(context, 80, 24, 10_000_000);
    }

    public static EmbeddedTerminal create(Context context, int cols, int rows, int maxScrollback) {
        MemorySegment ctx = context.raw();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        MemorySegment handle;
        try {
            MemorySegment raw = OtEmbeddedTerminalOptions.allocate(scratch);
            raw.set(Native.U32, OtEmbeddedTerminalOptions.COLS_OFFSET, cols);
            raw.set(Native.U32, OtEmbeddedTerminalOptions.ROWS_OFFSET, rows);
            raw.set(Native.U32, OtEmbeddedTerminalOptions.MAX_SCROLLBACK_OFFSET, maxScrollback);
            handle = Native.createHandle(context, "ot_embedded_terminal_create",
                    out -> OpenTuiSymbols.ot_embedded_terminal_create(ctx, raw, out));
        } finally {
            scratch.reset(mark);
        }
        return new EmbeddedTerminal(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_embedded_terminal_destroy", OpenTuiSymbols.ot_embedded_terminal_destroy(ctx, handle));
    }

    /** Feeds program output. */
    public void write(byte[] bytes) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        for (int offset = 0; offset < bytes.length; offset += INPUT_BYTES_MAX) {
            int length = Math.min(INPUT_BYTES_MAX, bytes.length - offset);
            long mark = scratch.mark();
            try {
                OpenTuiException.check("ot_embedded_terminal_write", OpenTuiSymbols.ot_embedded_terminal_write(ctx, h,
                        Native.bytes(scratch, bytes, offset, length), length));
            } finally {
                scratch.reset(mark);
            }
        }
    }

    public void write(String text) {
        write(Native.utf8(text));
    }

    public void resize(int cols, int rows) {
        OpenTuiException.check("ot_embedded_terminal_resize", OpenTuiSymbols.ot_embedded_terminal_resize(ctx(), h(), cols, rows));
    }

    private void command(int command, int argument) {
        OpenTuiException.check("ot_embedded_terminal_command",
                OpenTuiSymbols.ot_embedded_terminal_command(ctx(), h(), command, argument));
    }

    public void invalidate() {
        command(OpenTuiConstants.OT_EMBEDDED_TERMINAL_INVALIDATE, 0);
    }

    /** Scrolls the view by {@code rows}; positive moves toward the live screen. */
    public void scroll(int rows) {
        command(OpenTuiConstants.OT_EMBEDDED_TERMINAL_SCROLL, rows);
    }

    public void scrollToBottom() {
        scroll(Integer.MAX_VALUE);
    }

    public void clearSelection() {
        command(OpenTuiConstants.OT_EMBEDDED_TERMINAL_CLEAR_SELECTION, 0);
    }

    public void setTransparentBackground(boolean transparent) {
        command(OpenTuiConstants.OT_EMBEDDED_TERMINAL_SET_TRANSPARENT_BACKGROUND, Native.bool(transparent));
    }

    public void setSelection(int startCol, int startRow, int endCol, int endRow) {
        OpenTuiException.check("ot_embedded_terminal_set_selection",
                OpenTuiSymbols.ot_embedded_terminal_set_selection(ctx(), h(), startCol, startRow, endCol, endRow));
    }

    public String selectedText() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_embedded_terminal_get_selected_text", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_embedded_terminal_get_selected_text(ctx, h, bytes, capacity, length));
    }

    /** Draws the visible screen into {@code target} with its top-left cell at a position. */
    public void compose(Buffer target, int x, int y) {
        OpenTuiException.check("ot_embedded_terminal_compose",
                OpenTuiSymbols.ot_embedded_terminal_compose(ctx(), h(), target.h(), MemorySegment.NULL, x, y));
    }

    public TerminalCursor cursor() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEmbeddedTerminalCursor.allocate(scratch);
            OpenTuiException.check("ot_embedded_terminal_cursor_get",
                    OpenTuiSymbols.ot_embedded_terminal_cursor_get(ctx, h, raw));
            Color color = raw.get(Native.U32, OtEmbeddedTerminalCursor.COLOR_HAS_VALUE_OFFSET) != 0
                    ? Color.rgb(raw.get(Native.U32, OtEmbeddedTerminalCursor.COLOR_R_OFFSET) & 0xff,
                            raw.get(Native.U32, OtEmbeddedTerminalCursor.COLOR_G_OFFSET) & 0xff,
                            raw.get(Native.U32, OtEmbeddedTerminalCursor.COLOR_B_OFFSET) & 0xff)
                    : null;
            return new TerminalCursor(raw.get(Native.U32, OtEmbeddedTerminalCursor.HAS_VALUE_OFFSET) != 0,
                    raw.get(Native.U32, OtEmbeddedTerminalCursor.X_OFFSET),
                    raw.get(Native.U32, OtEmbeddedTerminalCursor.Y_OFFSET),
                    raw.get(Native.U32, OtEmbeddedTerminalCursor.VISIBLE_OFFSET) != 0,
                    raw.get(Native.U32, OtEmbeddedTerminalCursor.BLINKING_OFFSET) != 0,
                    raw.get(Native.U32, OtEmbeddedTerminalCursor.WIDE_TAIL_OFFSET) != 0,
                    raw.get(Native.U32, OtEmbeddedTerminalCursor.STYLE_OFFSET), color);
        } finally {
            scratch.reset(mark);
        }
    }

    public TerminalViewport viewport() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEmbeddedTerminalScrollbar.allocate(scratch);
            OpenTuiException.check("ot_embedded_terminal_scrollbar_get",
                    OpenTuiSymbols.ot_embedded_terminal_scrollbar_get(ctx, h, raw));
            return new TerminalViewport(raw.get(Native.U32, OtEmbeddedTerminalScrollbar.OFFSET_OFFSET),
                    raw.get(Native.U32, OtEmbeddedTerminalScrollbar.TOTAL_OFFSET),
                    raw.get(Native.U32, OtEmbeddedTerminalScrollbar.VISIBLE_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Encodes a paste the way the program asked, such as bracketed paste. */
    public byte[] encodePaste(byte[] text) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment source = Native.bytes(scratch, text);
            return Native.readBytes(context, "ot_embedded_terminal_encode_paste", (bytes, capacity, length) ->
                    OpenTuiSymbols.ot_embedded_terminal_encode_paste(ctx, h, source, text.length, bytes, capacity,
                            length));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Encodes a focus change; empty when the program did not ask for focus reports. */
    public byte[] encodeFocus(boolean focused) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readBytes(context, "ot_embedded_terminal_encode_focus", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_embedded_terminal_encode_focus(ctx, h, Native.bool(focused), bytes, capacity,
                        length));
    }

    /** The replies the program's queries produced, to send back to the program. */
    public byte[] drainResponses() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        ByteArrayOutputStream responses = new ByteArrayOutputStream();
        boolean overflowed = false;
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment chunk = scratch.allocate(4096, 8);
            MemorySegment count = Native.u32Out(scratch);
            while (true) {
                int status = OpenTuiSymbols.ot_embedded_terminal_drain_responses(ctx, h, chunk, 4096, count);
                // An overflow is reported once; the retained prefix is still there to drain.
                if (status == OpenTuiConstants.OT_OUTPUT_BACKPRESSURE && !overflowed) {
                    overflowed = true;
                    continue;
                }
                OpenTuiException.check("ot_embedded_terminal_drain_responses", status);
                int n = Native.u32(count);
                responses.writeBytes(Native.toArray(chunk, n));
                if (n < 4096) {
                    return responses.toByteArray();
                }
            }
        } finally {
            scratch.reset(mark);
        }
    }
}
