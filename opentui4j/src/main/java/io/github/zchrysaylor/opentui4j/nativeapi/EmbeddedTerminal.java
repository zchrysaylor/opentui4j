package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEmbeddedTerminalCursor;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEmbeddedTerminalKey;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEmbeddedTerminalMouse;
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

    /** More bytes than any mouse report takes. */
    private static final int MOUSE_BYTES_MAX = 128;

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
        for (int offset = 0; offset < bytes.length;) {
            int length = Math.min(INPUT_BYTES_MAX, bytes.length - offset);
            long mark = scratch.mark();
            try {
                OpenTuiException.check("ot_embedded_terminal_write", OpenTuiSymbols.ot_embedded_terminal_write(ctx, h,
                        Native.bytes(scratch, bytes, offset, length), length));
            } finally {
                scratch.reset(mark);
            }
            offset += length;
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

    /**
     * Replaces the colors a program sees as the terminal's defaults, keeping those it set itself. Colors are used as
     * their RGB snapshots. {@code null} entries, missing entries, and {@link Color.Intent#DEFAULT} colors take the
     * emulator's built-in defaults.
     *
     * @param palette at most 256 colors by palette slot, or {@code null} for none
     */
    public void setDefaultColors(Color[] palette, Color foreground, Color background) {
        int count = palette == null ? 0 : palette.length;
        if (count > 256) {
            throw new IllegalArgumentException("a terminal palette has at most 256 colors, got " + count);
        }
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment colors = count == 0 ? MemorySegment.NULL : scratch.allocate(4L * count, 4);
            for (int i = 0; i < count; i++) {
                colors.set(Native.U32, 4L * i, defaultColor(palette[i]));
            }
            OpenTuiException.check("ot_embedded_terminal_set_default_colors",
                    OpenTuiSymbols.ot_embedded_terminal_set_default_colors(ctx, h, colors, count,
                            defaultColor(foreground), defaultColor(background)));
        } finally {
            scratch.reset(mark);
        }
    }

    private static int defaultColor(Color color) {
        return color == null || color.intent() == Color.Intent.DEFAULT
                ? OpenTuiConstants.OT_EMBEDDED_TERMINAL_DEFAULT_COLOR : color.rgbValue();
    }

    /**
     * Selects between two cells. Rows count from the top of the visible screen: negative rows reach into the
     * scrollback above it, and rows past either end of the screen select on its first or last row.
     */
    public void setSelection(int startCol, int startRow, int endCol, int endRow) {
        if (startCol < 0 || endCol < 0) {
            throw new IllegalArgumentException(
                    "selection columns must not be negative: startCol=" + startCol + ", endCol=" + endCol);
        }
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

    /** Encodes a key event the way the program asked; empty when the event sends nothing. */
    public byte[] encodeKey(TerminalKey key) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        byte[] name = Native.utf8(key.key());
        byte[] text = Native.utf8(key.text());
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEmbeddedTerminalKey.allocate(scratch);
            raw.set(Native.U32, OtEmbeddedTerminalKey.ACTION_OFFSET, key.action().raw());
            raw.set(Native.U32, OtEmbeddedTerminalKey.COMPOSING_OFFSET, Native.bool(key.composing()));
            raw.set(Native.U32, OtEmbeddedTerminalKey.MODS_OFFSET, key.mods());
            raw.set(Native.U32, OtEmbeddedTerminalKey.CONSUMED_MODS_OFFSET, key.consumedMods());
            raw.set(Native.U32, OtEmbeddedTerminalKey.UNSHIFTED_CODEPOINT_OFFSET, key.unshiftedCodepoint());
            MemorySegment nameBytes = Native.bytes(scratch, name);
            MemorySegment textBytes = Native.bytes(scratch, text);
            return Native.readBytes(context, "ot_embedded_terminal_encode_key", (bytes, capacity, length) ->
                    OpenTuiSymbols.ot_embedded_terminal_encode_key(ctx, h, raw, nameBytes, name.length, textBytes,
                            text.length, bytes, capacity, length));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Encodes a mouse event the way the program asked; empty when it did not ask for this event. */
    public byte[] encodeMouse(TerminalMouse mouse) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEmbeddedTerminalMouse.allocate(scratch);
            raw.set(Native.U32, OtEmbeddedTerminalMouse.ACTION_OFFSET, mouse.action().raw());
            raw.set(Native.U32, OtEmbeddedTerminalMouse.BUTTON_OFFSET, mouse.button());
            raw.set(Native.U32, OtEmbeddedTerminalMouse.MODS_OFFSET, mouse.mods());
            raw.set(Native.U32, OtEmbeddedTerminalMouse.ANY_BUTTON_PRESSED_OFFSET,
                    Native.bool(mouse.anyButtonPressed()));
            if (!Float.isFinite(mouse.x()) || !Float.isFinite(mouse.y())) {
                throw new IllegalArgumentException("mouse coordinates must be finite: (" + mouse.x() + ", " + mouse.y() + ")");
            }
            raw.set(Native.F32, OtEmbeddedTerminalMouse.X_OFFSET, mouse.x());
            raw.set(Native.F32, OtEmbeddedTerminalMouse.Y_OFFSET, mouse.y());
            // Encoding updates the emulator's mouse state, so this must be one call, not a size query and a read.
            MemorySegment bytes = scratch.allocate(MOUSE_BYTES_MAX, 8);
            MemorySegment count = Native.u32Out(scratch);
            OpenTuiException.check("ot_embedded_terminal_encode_mouse",
                    OpenTuiSymbols.ot_embedded_terminal_encode_mouse(ctx, h, raw, bytes, MOUSE_BYTES_MAX, count));
            return Native.toArray(bytes, Math.min(MOUSE_BYTES_MAX, Native.u32(count)));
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
