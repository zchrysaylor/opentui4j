package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Alignment;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtEditorMeasure;
import io.opentui.sys.OpenTuiStructs.OtEditorSelection;
import io.opentui.sys.OpenTuiStructs.OtEditorViewInfo;
import io.opentui.sys.OpenTuiStructs.OtEditorViewport;
import io.opentui.sys.OpenTuiStructs.OtSceneTextLine;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;

/** A wrapped, scrollable view of a {@link TextBuffer}. Close it before its buffer. */
public final class TextView extends NativeResource {
    private final TextBuffer buffer;

    private TextView(TextBuffer buffer, MemorySegment handle) {
        super(buffer.context(), handle);
        this.buffer = buffer;
    }

    public static TextView create(TextBuffer buffer) {
        MemorySegment handle = Native.newHandle();
        OpenTuiException.check("ot_text_buffer_view_create",
                OpenTuiSymbols.ot_text_buffer_view_create(buffer.ctx(), buffer.h(), handle));
        return new TextView(buffer, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_text_buffer_view_destroy", OpenTuiSymbols.ot_text_buffer_view_destroy(ctx, handle));
    }

    public TextBuffer buffer() {
        return buffer;
    }

    /** Moves the viewport. A bound scene node sets the size from its layout each frame and keeps the position. */
    public void setViewport(EditorViewport viewport) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorViewport.allocate(arena);
            raw.set(Native.U32, OtEditorViewport.X_OFFSET, viewport.x());
            raw.set(Native.U32, OtEditorViewport.Y_OFFSET, viewport.y());
            raw.set(Native.U32, OtEditorViewport.WIDTH_OFFSET, viewport.width());
            raw.set(Native.U32, OtEditorViewport.HEIGHT_OFFSET, viewport.height());
            OpenTuiException.check("ot_text_buffer_view_set_viewport",
                    OpenTuiSymbols.ot_text_buffer_view_set_viewport(ctx(), h(), raw, 0));
        }
    }

    /** Runs an {@code OT_TEXT_VIEW_*} command. */
    public void command(int command, int argument) {
        OpenTuiException.check("ot_text_buffer_view_command",
                OpenTuiSymbols.ot_text_buffer_view_command(ctx(), h(), command, argument));
    }

    public void setWrapMode(WrapMode wrap) {
        command(OpenTuiConstants.OT_TEXT_VIEW_WRAP_MODE, wrap.raw());
    }

    public void setAlign(Alignment align) {
        command(OpenTuiConstants.OT_TEXT_VIEW_TEXT_ALIGN, align.raw());
    }

    public void setTabIndicator(int codePoint) {
        command(OpenTuiConstants.OT_TEXT_VIEW_TAB_INDICATOR, codePoint);
    }

    /** Wrapped lines of the viewport from its row {@code first}, at most {@code limit}. */
    public List<VisualLine> lines(int first, int limit) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment measure = OtEditorMeasure.allocate(arena);
            OpenTuiException.check("ot_text_buffer_view_get_lines",
                    OpenTuiSymbols.ot_text_buffer_view_get_lines(ctx(), h(), 0, first, MemorySegment.NULL, 0, measure));
            int capacity = Math.min(limit, measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET) - first);
            if (capacity <= 0) {
                return List.of();
            }
            MemorySegment lines = OtSceneTextLine.allocateArray(arena, capacity);
            OpenTuiException.check("ot_text_buffer_view_get_lines",
                    OpenTuiSymbols.ot_text_buffer_view_get_lines(ctx(), h(), 0, first, lines, capacity, measure));
            int filled = Math.min(capacity, measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET) - first);
            List<VisualLine> out = new ArrayList<>(Math.max(0, filled));
            for (int i = 0; i < filled; i++) {
                out.add(Node.readLine(OtSceneTextLine.slice(lines, i)));
            }
            return List.copyOf(out);
        }
    }

    /** The (line count, widest line) of the content wrapped at {@code width} columns; 0 measures unwrapped. */
    public int[] measure(int width) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorMeasure.allocate(arena);
            OpenTuiException.check("ot_text_buffer_view_measure",
                    OpenTuiSymbols.ot_text_buffer_view_measure(ctx(), h(), width, Integer.MAX_VALUE, raw));
            return new int[] {raw.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditorMeasure.WIDTH_COLS_MAX_OFFSET)};
        }
    }

    public String selectedText() {
        return Native.readString("ot_text_buffer_view_get_selected_text", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_text_buffer_view_get_selected_text(ctx(), h(), bytes, capacity, length));
    }

    private boolean select(Arena arena, MemorySegment raw) {
        MemorySegment changed = Native.u32Out(arena);
        OpenTuiException.check("ot_text_buffer_view_select", OpenTuiSymbols.ot_text_buffer_view_select(ctx(), h(), raw, changed));
        return Native.u32(changed) != 0;
    }

    /** Starts or extends a selection between two viewport-local cells. Returns whether it changed. */
    public boolean selectLocal(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit,
            SelectionColors colors) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = EditorView.selection(arena,
                    extend ? OpenTuiConstants.OT_EDITOR_SELECT_LOCAL_UPDATE : OpenTuiConstants.OT_EDITOR_SELECT_LOCAL,
                    colors);
            raw.set(Native.U32, OtEditorSelection.BEHAVIOR_OFFSET, unit.raw());
            raw.set(Native.U32, OtEditorSelection.ANCHOR_X_OFFSET, anchorX);
            raw.set(Native.U32, OtEditorSelection.ANCHOR_Y_OFFSET, anchorY);
            raw.set(Native.U32, OtEditorSelection.FOCUS_X_OFFSET, focusX);
            raw.set(Native.U32, OtEditorSelection.FOCUS_Y_OFFSET, focusY);
            return select(arena, raw);
        }
    }

    public void clearSelection() {
        try (Arena arena = Arena.ofConfined()) {
            select(arena, EditorView.selection(arena, OpenTuiConstants.OT_EDITOR_SELECT_RESET, null));
            select(arena, EditorView.selection(arena, OpenTuiConstants.OT_EDITOR_SELECT_LOCAL_RESET, null));
        }
    }

    /** Selected document offsets, or {@code null}. */
    public TextRange selection() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorViewInfo.allocate(arena);
            OpenTuiException.check("ot_text_buffer_view_get_info", OpenTuiSymbols.ot_text_buffer_view_get_info(ctx(), h(), raw));
            int start = raw.get(Native.U32, OtEditorViewInfo.SELECTION_START_OFFSET);
            int end = raw.get(Native.U32, OtEditorViewInfo.SELECTION_END_OFFSET);
            if (raw.get(Native.U32, OtEditorViewInfo.SELECTION_PRESENT_OFFSET) == 0 || start == end) {
                return null;
            }
            return new TextRange(start, end);
        }
    }
}
