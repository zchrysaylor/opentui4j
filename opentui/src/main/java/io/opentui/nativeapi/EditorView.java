package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Span;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtEditorMeasure;
import io.opentui.sys.OpenTuiStructs.OtEditorPosition;
import io.opentui.sys.OpenTuiStructs.OtEditorSelection;
import io.opentui.sys.OpenTuiStructs.OtEditorViewInfo;
import io.opentui.sys.OpenTuiStructs.OtEditorViewport;
import io.opentui.sys.OpenTuiStructs.OtSceneTextLine;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;

/** A view of an {@link EditBuffer} with wrapping, scrolling, and selection. Close it before its buffer. */
public final class EditorView extends NativeResource {
    private final EditBuffer buffer;

    private EditorView(EditBuffer buffer, MemorySegment handle) {
        super(buffer.context(), handle);
        this.buffer = buffer;
    }

    public static EditorView create(EditBuffer buffer, int width, int height) {
        MemorySegment handle = Native.newHandle();
        OpenTuiException.check("ot_editor_view_create",
                OpenTuiSymbols.ot_editor_view_create(buffer.ctx(), buffer.h(), width, height, handle));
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
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorViewport.allocate(arena);
            raw.set(Native.U32, OtEditorViewport.X_OFFSET, viewport.x());
            raw.set(Native.U32, OtEditorViewport.Y_OFFSET, viewport.y());
            raw.set(Native.U32, OtEditorViewport.WIDTH_OFFSET, viewport.width());
            raw.set(Native.U32, OtEditorViewport.HEIGHT_OFFSET, viewport.height());
            OpenTuiException.check("ot_editor_view_set_viewport",
                    OpenTuiSymbols.ot_editor_view_set_viewport(ctx(), h(), raw, 0, Native.bool(moveCursor)));
        }
    }

    public EditorViewport getViewport() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorViewport.allocate(arena);
            OpenTuiException.check("ot_editor_view_get_viewport", OpenTuiSymbols.ot_editor_view_get_viewport(ctx(), h(), raw));
            return new EditorViewport(raw.get(Native.U32, OtEditorViewport.X_OFFSET),
                    raw.get(Native.U32, OtEditorViewport.Y_OFFSET), raw.get(Native.U32, OtEditorViewport.WIDTH_OFFSET),
                    raw.get(Native.U32, OtEditorViewport.HEIGHT_OFFSET));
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

    /** Replaces the selection with {@code text}, or inserts it at the cursor, as one undoable edit. */
    public void replaceSelection(String text) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment steps = Native.u32Out(arena);
            OpenTuiException.check("ot_editor_view_replace_selection", OpenTuiSymbols.ot_editor_view_replace_selection(
                    ctx(), h(), Native.bytes(arena, bytes), bytes.length, steps));
        }
    }

    private boolean select(Arena arena, MemorySegment raw) {
        MemorySegment changed = Native.u32Out(arena);
        OpenTuiException.check("ot_editor_view_select", OpenTuiSymbols.ot_editor_view_select(ctx(), h(), raw, changed));
        return Native.u32(changed) != 0;
    }

    static MemorySegment selection(Arena arena, int operation, SelectionColors colors) {
        MemorySegment raw = OtEditorSelection.allocate(arena);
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

    /** Selects {@code start..end} in document display cells, one per newline. */
    public void setSelection(int start, int end, SelectionColors colors) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = selection(arena, OpenTuiConstants.OT_EDITOR_SELECT_SET, colors);
            raw.set(Native.U32, OtEditorSelection.START_OFFSET, start);
            raw.set(Native.U32, OtEditorSelection.END_OFFSET, end);
            select(arena, raw);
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
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = selection(arena,
                    extend ? OpenTuiConstants.OT_EDITOR_SELECT_LOCAL_UPDATE : OpenTuiConstants.OT_EDITOR_SELECT_LOCAL,
                    colors);
            raw.set(Native.U32, OtEditorSelection.BEHAVIOR_OFFSET, unit.raw());
            raw.set(Native.U32, OtEditorSelection.ANCHOR_X_OFFSET, anchorX);
            raw.set(Native.U32, OtEditorSelection.ANCHOR_Y_OFFSET, anchorY);
            raw.set(Native.U32, OtEditorSelection.FOCUS_X_OFFSET, focusX);
            raw.set(Native.U32, OtEditorSelection.FOCUS_Y_OFFSET, focusY);
            raw.set(Native.U32, OtEditorSelection.UPDATE_CURSOR_OFFSET, Native.bool(moveCursor));
            return select(arena, raw);
        }
    }

    public void resetSelection() {
        try (Arena arena = Arena.ofConfined()) {
            select(arena, selection(arena, OpenTuiConstants.OT_EDITOR_SELECT_RESET, null));
            select(arena, selection(arena, OpenTuiConstants.OT_EDITOR_SELECT_LOCAL_RESET, null));
        }
    }

    /** Half-open selection bounds in document display cells, or {@code null}. */
    public TextRange selection() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorViewInfo.allocate(arena);
            OpenTuiException.check("ot_editor_view_get_selection", OpenTuiSymbols.ot_editor_view_get_selection(ctx(), h(), raw));
            if (raw.get(Native.U32, OtEditorViewInfo.SELECTION_PRESENT_OFFSET) == 0) {
                return null;
            }
            return new TextRange(raw.get(Native.U32, OtEditorViewInfo.SELECTION_START_OFFSET),
                    raw.get(Native.U32, OtEditorViewInfo.SELECTION_END_OFFSET));
        }
    }

    /** The selected UTF-8 text. */
    public String selectedText() {
        return Native.readString("ot_editor_view_get_selected_text", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_editor_view_get_selected_text(ctx(), h(), bytes, capacity, length));
    }

    /** Text shown while the buffer is empty. Links are not supported. */
    public void setPlaceholder(List<Span> spans) {
        try (Arena arena = Arena.ofConfined()) {
            SpanEncoding encoded = SpanEncoding.encode(arena, spans, false);
            OpenTuiException.check("ot_editor_view_set_placeholder", OpenTuiSymbols.ot_editor_view_set_placeholder(
                    ctx(), h(), Native.bytes(arena, encoded.bytes), encoded.bytes.length, encoded.chunks,
                    encoded.chunkCount));
        }
    }

    /** Queries an {@code OT_EDITOR_POSITION_*} position. */
    public EditorPosition position(int query) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorPosition.allocate(arena);
            OpenTuiException.check("ot_editor_view_get_position",
                    OpenTuiSymbols.ot_editor_view_get_position(ctx(), h(), query, raw));
            return new EditorPosition(raw.get(Native.U32, OtEditorPosition.VISUAL_ROW_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.VISUAL_COL_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.LOGICAL_ROW_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.LOGICAL_COL_OFFSET),
                    raw.get(Native.U32, OtEditorPosition.OFFSET_OFFSET));
        }
    }

    public EditorPosition cursorPosition() {
        return position(OpenTuiConstants.OT_EDITOR_POSITION_CURSOR);
    }

    /** The viewport's wrapped lines, from its first visible row. */
    public List<VisualLine> lines() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment measure = OtEditorMeasure.allocate(arena);
            OpenTuiException.check("ot_editor_view_get_lines",
                    OpenTuiSymbols.ot_editor_view_get_lines(ctx(), h(), 0, MemorySegment.NULL, 0, measure));
            int count = measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET);
            if (count == 0) {
                return List.of();
            }
            MemorySegment lines = OtSceneTextLine.allocateArray(arena, count);
            OpenTuiException.check("ot_editor_view_get_lines",
                    OpenTuiSymbols.ot_editor_view_get_lines(ctx(), h(), 0, lines, count, measure));
            int filled = Math.min(count, measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET));
            List<VisualLine> out = new ArrayList<>(filled);
            for (int i = 0; i < filled; i++) {
                out.add(Node.readLine(OtSceneTextLine.slice(lines, i)));
            }
            return List.copyOf(out);
        }
    }

    /** The rows and widest row, in that order, the text needs at {@code width} by {@code height} cells. */
    public int[] measure(int width, int height) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorMeasure.allocate(arena);
            OpenTuiException.check("ot_editor_view_measure", OpenTuiSymbols.ot_editor_view_measure(ctx(), h(), width, height, raw));
            return new int[] {raw.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditorMeasure.WIDTH_COLS_MAX_OFFSET)};
        }
    }

    /** Wrapped lines inside the viewport and in total; {@code followCursor} scrolls to the cursor first. */
    public int[] lineCounts(boolean followCursor) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorViewInfo.allocate(arena);
            OpenTuiException.check("ot_editor_view_get_info",
                    OpenTuiSymbols.ot_editor_view_get_info(ctx(), h(), Native.bool(followCursor), raw));
            return new int[] {raw.get(Native.U32, OtEditorViewInfo.VIRTUAL_LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditorViewInfo.TOTAL_VIRTUAL_LINE_COUNT_OFFSET)};
        }
    }

}
