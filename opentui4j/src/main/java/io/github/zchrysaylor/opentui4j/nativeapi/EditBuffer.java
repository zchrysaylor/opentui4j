package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditBufferInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditHighlight;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditMark;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorStyle;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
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
        MemorySegment ctx = context.raw();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        MemorySegment handle;
        try {
            MemorySegment options = Native.editBufferOptions(scratch, widthMethod, flags);
            handle = Native.createHandle(context, "ot_edit_buffer_create",
                    out -> OpenTuiSymbols.ot_edit_buffer_create(ctx, options, out));
        } finally {
            scratch.reset(mark);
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Native.withText(context, "ot_edit_buffer_set_text", text, (bytes, length) ->
                OpenTuiSymbols.ot_edit_buffer_set_text(ctx, h, bytes, length, Native.bool(undoable)));
    }

    /** Inserts text at the cursor. */
    public void insertText(String text) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Native.withText(context, "ot_edit_buffer_insert_text", text,
                (bytes, length) -> OpenTuiSymbols.ot_edit_buffer_insert_text(ctx, h, bytes, length));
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_edit_buffer_get_text",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_edit_buffer_get_text(ctx, h, bytes, capacity, length));
    }

    /** Reads {@code start..end} in document display cells, one per newline. */
    public String getRange(int start, int end) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_edit_buffer_get_range", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_edit_buffer_get_range(ctx, h, 0, 0, start, 0, end, bytes, capacity, length));
    }

    public EditInfo info() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditBufferInfo.allocate(scratch);
            OpenTuiException.check("ot_edit_buffer_get_info", OpenTuiSymbols.ot_edit_buffer_get_info(ctx, h, raw));
            return new EditInfo(raw.get(Native.U64, OtEditBufferInfo.CONTENT_EPOCH_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.BYTE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CURSOR_ROW_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CURSOR_COL_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CURSOR_OFFSET_OFFSET),
                    raw.get(Native.U32, OtEditBufferInfo.CAN_UNDO_OFFSET) != 0,
                    raw.get(Native.U32, OtEditBufferInfo.CAN_REDO_OFFSET) != 0,
                    raw.get(Native.U32, OtEditBufferInfo.TAB_WIDTH_OFFSET));
        } finally {
            scratch.reset(mark);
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment bytes = scratch.allocate(64, 8);
            MemorySegment length = Native.u32Out(scratch);
            OpenTuiException.check("ot_edit_buffer_history",
                    OpenTuiSymbols.ot_edit_buffer_history(ctx, h, Native.bool(redo), bytes, 64, length));
            return Native.u32(length) != 0;
        } finally {
            scratch.reset(mark);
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        EditorStyles.setDefaults(context, "ot_edit_buffer_set_defaults", fg, bg, attributes,
                raw -> OpenTuiSymbols.ot_edit_buffer_set_defaults(ctx, h, EditorStyles.DEFAULTS_MASK, raw));
    }

    /** Uses {@code style} for highlight ids, or none with {@code null}. */
    public void setSyntaxStyle(SyntaxStyle style) {
        OpenTuiException.check("ot_edit_buffer_set_syntax_style", OpenTuiSymbols.ot_edit_buffer_set_syntax_style(
                ctx(), h(), opt(style)));
    }

    /**
     * Adds a highlight over document display cells {@code start..end}, excluding newlines.
     *
     * @param styleId an id from {@link SyntaxStyle#register}
     * @param priority higher draws over lower, at most 255
     * @param tag a caller-chosen tag for {@link #removeHighlights(int)}, at most 65535
     */
    public void addHighlight(int start, int end, int styleId, int priority, int tag) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditHighlight.allocate(scratch);
            raw.set(Native.U32, OtEditHighlight.START_OFFSET, start);
            raw.set(Native.U32, OtEditHighlight.END_OFFSET, end);
            raw.set(Native.U32, OtEditHighlight.STYLE_ID_OFFSET, styleId);
            raw.set(Native.U32, OtEditHighlight.PRIORITY_OFFSET, priority);
            raw.set(Native.U32, OtEditHighlight.REF_OFFSET, tag);
            OpenTuiException.check("ot_edit_buffer_highlight", OpenTuiSymbols.ot_edit_buffer_highlight(ctx, h,
                    OpenTuiConstants.OT_EDIT_HIGHLIGHT_ADD_RANGE, 0, raw));
        } finally {
            scratch.reset(mark);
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditMark.allocate(scratch);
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
            MemorySegment id = Native.u32Out(scratch);
            OpenTuiException.check("ot_edit_buffer_mark",
                    OpenTuiSymbols.ot_edit_buffer_mark(ctx, h, OpenTuiConstants.OT_EDIT_MARK_ADD, raw, id));
            return Native.u32(id);
        } finally {
            scratch.reset(mark);
        }
    }

    /** Removes mark {@code id}. Returns whether there was one. */
    public boolean removeMark(int id) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditMark.allocate(scratch);
            raw.set(Native.U32, OtEditMark.ID_OFFSET, id);
            MemorySegment out = Native.u32Out(scratch);
            OpenTuiException.check("ot_edit_buffer_mark",
                    OpenTuiSymbols.ot_edit_buffer_mark(ctx, h, OpenTuiConstants.OT_EDIT_MARK_REMOVE, raw, out));
            return Native.u32(out) != 0;
        } finally {
            scratch.reset(mark);
        }
    }

    public void clearMarks() {
        OpenTuiException.check("ot_edit_buffer_mark", OpenTuiSymbols.ot_edit_buffer_mark(ctx(), h(),
                OpenTuiConstants.OT_EDIT_MARK_CLEAR, MemorySegment.NULL, MemorySegment.NULL));
    }
}
