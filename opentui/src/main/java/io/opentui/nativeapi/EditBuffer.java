package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.style.Style;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtEditBufferInfo;
import io.opentui.sys.OpenTuiStructs.OtEditBufferOptions;
import io.opentui.sys.OpenTuiStructs.OtEditHighlight;
import io.opentui.sys.OpenTuiStructs.OtEditMark;
import io.opentui.sys.OpenTuiStructs.OtEditorStyle;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/**
 * Editable text with a cursor and undo history. Rows are zero-based logical lines; columns and offsets count display
 * cells, not bytes.
 */
public final class EditBuffer extends NativeResource {
    private EditBuffer(Context context, MemorySegment handle) {
        super(context, handle);
    }

    public static EditBuffer create(Context context, WidthMethod widthMethod) {
        return create(context, widthMethod, 0);
    }

    /** Like {@link #create}, but measures with the width method of the Session whose scene shows it. */
    public static EditBuffer following(Context context, WidthMethod widthMethod) {
        return create(context, widthMethod, OpenTuiConstants.OT_EDIT_BUFFER_FOLLOW_SESSION_WIDTH);
    }

    private static EditBuffer create(Context context, WidthMethod widthMethod, int flags) {
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment options = OtEditBufferOptions.allocate(arena);
            options.set(Native.U32, OtEditBufferOptions.WIDTH_METHOD_OFFSET, widthMethod.raw());
            options.set(Native.U32, OtEditBufferOptions.FLAGS_OFFSET, flags);
            OpenTuiException.check("ot_edit_buffer_create", OpenTuiSymbols.ot_edit_buffer_create(context.raw(), options, handle));
        }
        return new EditBuffer(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_edit_buffer_destroy", OpenTuiSymbols.ot_edit_buffer_destroy(ctx, handle));
    }

    /** Replaces the text and moves the cursor to the start, clearing history. */
    public void setText(String text) {
        setText(text, false);
    }

    /** Replaces the text and moves the cursor to the start. {@code undoable} keeps history and adds an undo point. */
    public void setText(String text, boolean undoable) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_edit_buffer_set_text", OpenTuiSymbols.ot_edit_buffer_set_text(ctx(), h(),
                    Native.bytes(arena, bytes), bytes.length, Native.bool(undoable)));
        }
    }

    /** Inserts text at the cursor. */
    public void insertText(String text) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_edit_buffer_insert_text",
                    OpenTuiSymbols.ot_edit_buffer_insert_text(ctx(), h(), Native.bytes(arena, bytes), bytes.length));
        }
    }

    /** Deletes a half-open range between (row, display column) pairs. */
    public void deleteRange(int startRow, int startCol, int endRow, int endCol) {
        OpenTuiException.check("ot_edit_buffer_delete_range",
                OpenTuiSymbols.ot_edit_buffer_delete_range(ctx(), h(), startRow, startCol, endRow, endCol));
    }

    /** Sets the cursor by zero-based logical row and display-cell column. */
    public void setCursor(int row, int col) {
        OpenTuiException.check("ot_edit_buffer_set_cursor", OpenTuiSymbols.ot_edit_buffer_set_cursor(ctx(), h(), row, col));
    }

    /** UTF-8 text with LF line endings. */
    public String getText() {
        return Native.readString("ot_edit_buffer_get_text",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_edit_buffer_get_text(ctx(), h(), bytes, capacity, length));
    }

    /** Reads {@code start..end} in document display cells, one per newline. */
    public String getRange(int start, int end) {
        return Native.readString("ot_edit_buffer_get_range", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_edit_buffer_get_range(ctx(), h(), 0, 0, start, 0, end, bytes, capacity, length));
    }

    public EditInfo info() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditBufferInfo.allocate(arena);
            OpenTuiException.check("ot_edit_buffer_get_info", OpenTuiSymbols.ot_edit_buffer_get_info(ctx(), h(), raw));
            return new EditInfo(raw.get(Native.U64, OtEditBufferInfo.CONTENT_EPOCH_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.BYTE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CURSOR_ROW_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CURSOR_COL_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CURSOR_OFFSET_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CAN_UNDO_OFFSET) != 0,
                    raw.get(Native.U32, OtEditBufferInfo.CAN_REDO_OFFSET) != 0,
                    raw.get(Native.U32, OtEditBufferInfo.TAB_WIDTH_OFFSET));
        }
    }

    public void setTabWidth(int width) {
        OpenTuiException.check("ot_edit_buffer_set_tab_width", OpenTuiSymbols.ot_edit_buffer_set_tab_width(ctx(), h(), width));
    }

    /** Runs a command with its argument (a line, an offset, or {@code OT_EDIT_ATOMIC} for moves and deletes). */
    public void command(EditCommand command, int argument) {
        OpenTuiException.check("ot_edit_buffer_command",
                OpenTuiSymbols.ot_edit_buffer_command(ctx(), h(), command.raw(), argument));
    }

    public void command(EditCommand command) {
        command(command, 0);
    }

    private boolean history(boolean redo) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment bytes = arena.allocate(64, 8);
            MemorySegment length = Native.u32Out(arena);
            OpenTuiException.check("ot_edit_buffer_history",
                    OpenTuiSymbols.ot_edit_buffer_history(ctx(), h(), Native.bool(redo), bytes, 64, length));
            return Native.u32(length) != 0;
        }
    }

    /** Undoes one step. Returns whether there was one. */
    public boolean undo() {
        return history(false);
    }

    /** Redoes one step. Returns whether there was one. */
    public boolean redo() {
        return history(true);
    }

    /** Sets the colors and attributes of unhighlighted text; {@code null} colors stay unset. */
    public void setDefaults(Color fg, Color bg, Attributes attributes) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorStyle.allocate(arena);
            EditorStyles.encode(raw, fg, bg, attributes);
            OpenTuiException.check("ot_edit_buffer_set_defaults",
                    OpenTuiSymbols.ot_edit_buffer_set_defaults(ctx(), h(), EditorStyles.DEFAULTS_MASK, raw));
        }
    }

    /** Uses {@code style} for highlight ids, or none with {@code null}. */
    public void setSyntaxStyle(SyntaxStyle style) {
        OpenTuiException.check("ot_edit_buffer_set_syntax_style", OpenTuiSymbols.ot_edit_buffer_set_syntax_style(
                ctx(), h(), style == null ? MemorySegment.NULL : style.h()));
    }

    /**
     * Adds a highlight over document display cells {@code start..end}, excluding newlines.
     *
     * @param styleId an id from {@link SyntaxStyle#register}
     * @param priority higher draws over lower, at most 255
     * @param tag a caller-chosen tag for {@link #removeHighlights(int)}, at most 65535
     */
    public void addHighlight(int start, int end, int styleId, int priority, int tag) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditHighlight.allocate(arena);
            raw.set(Native.U32, OtEditHighlight.START_OFFSET, start);
            raw.set(Native.U32, OtEditHighlight.END_OFFSET, end);
            raw.set(Native.U32, OtEditHighlight.STYLE_ID_OFFSET, styleId);
            raw.set(Native.U32, OtEditHighlight.PRIORITY_OFFSET, priority);
            raw.set(Native.U32, OtEditHighlight.REF_OFFSET, tag);
            OpenTuiException.check("ot_edit_buffer_highlight", OpenTuiSymbols.ot_edit_buffer_highlight(ctx(), h(),
                    OpenTuiConstants.OT_EDIT_HIGHLIGHT_ADD_RANGE, 0, raw));
        }
    }

    public void removeHighlights(int tag) {
        OpenTuiException.check("ot_edit_buffer_highlight", OpenTuiSymbols.ot_edit_buffer_highlight(ctx(), h(),
                OpenTuiConstants.OT_EDIT_HIGHLIGHT_REMOVE_REF, tag, MemorySegment.NULL));
    }

    /** Removes every highlight and empties every layer. */
    public void clearHighlights() {
        OpenTuiException.check("ot_edit_buffer_highlight", OpenTuiSymbols.ot_edit_buffer_highlight(ctx(), h(),
                OpenTuiConstants.OT_EDIT_HIGHLIGHT_CLEAR_ALL, 0, MemorySegment.NULL));
    }

    /**
     * Adds a mark over cursor offsets {@code start..end} and returns its id. An atomic mark moves and deletes as one
     * unit; a non-null {@code style} paints by value at {@code priority}.
     */
    public int addMark(int start, int end, boolean atomic, Style style, int priority) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditMark.allocate(arena);
            raw.set(Native.U32, OtEditMark.START_OFFSET, start);
            raw.set(Native.U32, OtEditMark.END_OFFSET, end);
            raw.set(Native.U32, OtEditMark.PRIORITY_OFFSET, priority);
            int flags = atomic ? OpenTuiConstants.OT_EDIT_MARK_ATOMIC : 0;
            if (style != null) {
                flags |= OpenTuiConstants.OT_EDIT_MARK_STYLE_VALUE;
                MemorySegment value = raw.asSlice(OtEditMark.VALUE_OFFSET, OtEditorStyle.SIZE);
                Native.header(value, OtEditorStyle.SIZE);
                EditorStyles.encodeSupplied(value, style.fg(), style.bg(), style.attributes());
            }
            raw.set(Native.U32, OtEditMark.FLAGS_OFFSET, flags);
            MemorySegment id = Native.u32Out(arena);
            OpenTuiException.check("ot_edit_buffer_mark",
                    OpenTuiSymbols.ot_edit_buffer_mark(ctx(), h(), OpenTuiConstants.OT_EDIT_MARK_ADD, raw, id));
            return Native.u32(id);
        }
    }

    /** Removes mark {@code id}. Returns whether there was one. */
    public boolean removeMark(int id) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditMark.allocate(arena);
            raw.set(Native.U32, OtEditMark.ID_OFFSET, id);
            MemorySegment out = Native.u32Out(arena);
            OpenTuiException.check("ot_edit_buffer_mark",
                    OpenTuiSymbols.ot_edit_buffer_mark(ctx(), h(), OpenTuiConstants.OT_EDIT_MARK_REMOVE, raw, out));
            return Native.u32(out) != 0;
        }
    }

    public void clearMarks() {
        OpenTuiException.check("ot_edit_buffer_mark", OpenTuiSymbols.ot_edit_buffer_mark(ctx(), h(),
                OpenTuiConstants.OT_EDIT_MARK_CLEAR, MemorySegment.NULL, MemorySegment.NULL));
    }
}
