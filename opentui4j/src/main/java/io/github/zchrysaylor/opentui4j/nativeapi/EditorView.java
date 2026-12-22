package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorMeasure;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorPosition;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorSelection;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorViewInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorViewport;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextLine;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.util.List;
import java.util.function.Consumer;

/** A view of an {@link EditBuffer} with wrapping, scrolling, and selection. Close it before its buffer. */
public final class EditorView extends NativeResource {
    private final EditBuffer buffer;

    private EditorView(EditBuffer buffer, MemorySegment handle) {
        super(buffer.context(), handle);
        this.buffer = buffer;
    }

    public static EditorView create(EditBuffer buffer, int width, int height) {
        MemorySegment ctx = buffer.ctx();
        MemorySegment buf = buffer.h();
        MemorySegment handle = Native.createHandle(buffer.context(), "ot_editor_view_create",
                out -> OpenTuiSymbols.ot_editor_view_create(ctx, buf, width, height, out));
        return new EditorView(buffer, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_editor_view_destroy", OpenTuiSymbols.ot_editor_view_destroy(ctx, handle));
    }

    public EditBuffer buffer() {
        return buffer;
    }

    /** Moves the viewport. {@code moveCursor} keeps the cursor inside it. */
    public void setViewport(EditorViewport viewport, boolean moveCursor) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorViewport.allocate(scratch);
            viewport.writeTo(raw);
            OpenTuiException.check("ot_editor_view_set_viewport",
                    OpenTuiSymbols.ot_editor_view_set_viewport(ctx, h, raw, 0, Native.bool(moveCursor)));
        } finally {
            scratch.reset(mark);
        }
    }

    public EditorViewport getViewport() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorViewport.allocate(scratch);
            OpenTuiException.check("ot_editor_view_get_viewport",
                    OpenTuiSymbols.ot_editor_view_get_viewport(ctx, h, raw));
            return EditorViewport.readFrom(raw);
        } finally {
            scratch.reset(mark);
        }
    }

    /** The fraction of the viewport kept between the cursor and the edge while scrolling. */
    public void setScrollMargin(float margin) {
        OpenTuiException.check("ot_editor_view_set_scroll_margin",
                OpenTuiSymbols.ot_editor_view_set_scroll_margin(ctx(), h(), margin));
    }

    /** Runs an {@code OT_EDITOR_*} view command. */
    public void command(int command, int argument) {
        OpenTuiException.check("ot_editor_view_command", OpenTuiSymbols.ot_editor_view_command(ctx(), h(), command, argument));
    }

    /** Moves up one wrapped row. */
    public void moveUp() {
        command(OpenTuiConstants.OT_EDITOR_MOVE_UP, 0);
    }

    /** Moves down one wrapped row. */
    public void moveDown() {
        command(OpenTuiConstants.OT_EDITOR_MOVE_DOWN, 0);
    }

    public void gotoVisualLineEnd() {
        command(OpenTuiConstants.OT_EDITOR_GOTO_LINE_END, 0);
    }

    public void deleteSelection() {
        command(OpenTuiConstants.OT_EDITOR_DELETE_SELECTION, 0);
    }

    /** Moves the cursor in document display cells, one per newline. */
    public void setCursorOffset(int offset) {
        command(OpenTuiConstants.OT_EDITOR_CURSOR_OFFSET, offset);
    }

    public void setWrapMode(WrapMode wrap) {
        command(OpenTuiConstants.OT_EDITOR_WRAP_MODE, wrap.raw());
    }

    /** Shows a glyph at tab starts, or hides tab indicators with 0. */
    public void setTabIndicator(int codePoint) {
        command(OpenTuiConstants.OT_EDITOR_TAB_INDICATOR, codePoint);
    }

    /** Replaces the selection with {@code text} (deletion + insertion undo steps), or inserts at the cursor. */
    public void replaceSelection(String text) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Native.withBytes(context, Native.utf8(text), (allocator, bytes, length) -> {
            OpenTuiException.check("ot_editor_view_replace_selection", OpenTuiSymbols.ot_editor_view_replace_selection(
                    ctx, h, bytes, length, Native.u32Out(allocator)));
            return null;
        });
    }

    private boolean select(MemorySegment raw) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.queryU32(context, "ot_editor_view_select",
                changed -> OpenTuiSymbols.ot_editor_view_select(ctx, h, raw, changed)) != 0;
    }

    static MemorySegment selection(SegmentAllocator allocator, int operation, SelectionColors colors) {
        MemorySegment raw = OtEditorSelection.allocate(allocator);
        raw.set(Native.U32, OtEditorSelection.OPERATION_OFFSET, operation);
        int flags = 0;
        if (colors != null && colors.fg() != null) {
            flags |= OpenTuiConstants.OT_SCENE_TEXT_FOREGROUND;
            Native.color(raw, OtEditorSelection.FOREGROUND_OFFSET, colors.fg());
        }
        if (colors != null && colors.bg() != null) {
            flags |= OpenTuiConstants.OT_SCENE_TEXT_BACKGROUND;
            Native.color(raw, OtEditorSelection.BACKGROUND_OFFSET, colors.bg());
        }
        raw.set(Native.U32, OtEditorSelection.FLAGS_OFFSET, flags);
        return raw;
    }

    /** A local select-or-extend request between two viewport-local cells, shared with {@link TextView}. */
    static MemorySegment localSelection(SegmentAllocator allocator, int anchorX, int anchorY, int focusX, int focusY,
            boolean extend, SelectionUnit unit, SelectionColors colors) {
        MemorySegment raw = selection(allocator,
                extend ? OpenTuiConstants.OT_EDITOR_SELECT_LOCAL_UPDATE : OpenTuiConstants.OT_EDITOR_SELECT_LOCAL,
                colors);
        raw.set(Native.U32, OtEditorSelection.BEHAVIOR_OFFSET, unit.raw());
        raw.set(Native.U32, OtEditorSelection.ANCHOR_X_OFFSET, anchorX);
        raw.set(Native.U32, OtEditorSelection.ANCHOR_Y_OFFSET, anchorY);
        raw.set(Native.U32, OtEditorSelection.FOCUS_X_OFFSET, focusX);
        raw.set(Native.U32, OtEditorSelection.FOCUS_Y_OFFSET, focusY);
        return raw;
    }

    /** Sends the document and then the local selection reset through {@code select}, shared with {@link TextView}. */
    static void resetSelections(Context context, Consumer<MemorySegment> select) {
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            select.accept(selection(scratch, OpenTuiConstants.OT_EDITOR_SELECT_RESET, null));
            select.accept(selection(scratch, OpenTuiConstants.OT_EDITOR_SELECT_LOCAL_RESET, null));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Selects {@code start..end} in document display cells, one per newline. */
    public void setSelection(int start, int end, SelectionColors colors) {
        Scratch scratch = scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = selection(scratch, OpenTuiConstants.OT_EDITOR_SELECT_SET, colors);
            raw.set(Native.U32, OtEditorSelection.START_OFFSET, start);
            raw.set(Native.U32, OtEditorSelection.END_OFFSET, end);
            select(raw);
        } finally {
            scratch.reset(mark);
        }
    }

    public void setSelection(int start, int end) {
        setSelection(start, end, SelectionColors.INHERIT);
    }

    /**
     * Starts ({@code extend == false}) or extends a selection between two viewport-local cells, as a mouse drag does.
     * Returns whether the selection changed.
     */
    public boolean selectLocal(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit,
            boolean moveCursor, SelectionColors colors) {
        Scratch scratch = scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = localSelection(scratch, anchorX, anchorY, focusX, focusY, extend, unit, colors);
            raw.set(Native.U32, OtEditorSelection.UPDATE_CURSOR_OFFSET, Native.bool(moveCursor));
            return select(raw);
        } finally {
            scratch.reset(mark);
        }
    }

    public void resetSelection() {
        resetSelections(context, this::select);
    }

    /** Half-open selection bounds in document display cells, or {@code null}. */
    public TextRange selection() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorViewInfo.allocate(scratch);
            OpenTuiException.check("ot_editor_view_get_selection",
                    OpenTuiSymbols.ot_editor_view_get_selection(ctx, h, raw));
            if (raw.get(Native.U32, OtEditorViewInfo.SELECTION_PRESENT_OFFSET) == 0) {
                return null;
            }
            return new TextRange(raw.get(Native.U32, OtEditorViewInfo.SELECTION_START_OFFSET),
                    raw.get(Native.U32, OtEditorViewInfo.SELECTION_END_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    /** The selected UTF-8 text. */
    public String selectedText() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_editor_view_get_selected_text", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_editor_view_get_selected_text(ctx, h, bytes, capacity, length));
    }

    /** Text shown while the buffer is empty. Links are not supported. */
    public void setPlaceholder(List<Span> spans) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            SpanEncoding encoded = SpanEncoding.encode(scratch, spans, false);
            OpenTuiException.check("ot_editor_view_set_placeholder", OpenTuiSymbols.ot_editor_view_set_placeholder(
                    ctx, h, encoded.bytes, encoded.byteLength, encoded.chunks, encoded.chunkCount));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Queries an {@code OT_EDITOR_POSITION_*} position. */
    public EditorPosition position(int query) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorPosition.allocate(scratch);
            OpenTuiException.check("ot_editor_view_get_position",
                    OpenTuiSymbols.ot_editor_view_get_position(ctx, h, query, raw));
            return new EditorPosition(raw.get(Native.U32, OtEditorPosition.VISUAL_ROW_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.VISUAL_COL_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.LOGICAL_ROW_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.LOGICAL_COL_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.OFFSET_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    public EditorPosition cursorPosition() {
        return position(OpenTuiConstants.OT_EDITOR_POSITION_CURSOR);
    }

    /** The viewport's wrapped lines, from its first visible row. */
    public List<VisualLine> lines() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment measure = OtEditorMeasure.allocate(scratch);
            OpenTuiException.check("ot_editor_view_get_lines",
                    OpenTuiSymbols.ot_editor_view_get_lines(ctx, h, 0, MemorySegment.NULL, 0, measure));
            int count = measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET);
            if (count == 0) {
                return List.of();
            }
            MemorySegment lines = OtSceneTextLine.allocateArray(scratch, count);
            OpenTuiException.check("ot_editor_view_get_lines",
                    OpenTuiSymbols.ot_editor_view_get_lines(ctx, h, 0, lines, count, measure));
            return VisualLine.readLines(lines,
                    Math.min(count, measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET)));
        } finally {
            scratch.reset(mark);
        }
    }

    /** The rows and widest row, in that order, the text needs at {@code width} by {@code height} cells. */
    public int[] measure(int width, int height) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorMeasure.allocate(scratch);
            OpenTuiException.check("ot_editor_view_measure",
                    OpenTuiSymbols.ot_editor_view_measure(ctx, h, width, height, raw));
            return new int[] {raw.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditorMeasure.WIDTH_COLS_MAX_OFFSET)};
        } finally {
            scratch.reset(mark);
        }
    }

    /** Wrapped lines inside the viewport and in total; {@code followCursor} scrolls to the cursor first. */
    public int[] lineCounts(boolean followCursor) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorViewInfo.allocate(scratch);
            OpenTuiException.check("ot_editor_view_get_info",
                    OpenTuiSymbols.ot_editor_view_get_info(ctx, h, Native.bool(followCursor), raw));
            return new int[] {raw.get(Native.U32, OtEditorViewInfo.VIRTUAL_LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditorViewInfo.TOTAL_VIRTUAL_LINE_COUNT_OFFSET)};
        } finally {
            scratch.reset(mark);
        }
    }

}
