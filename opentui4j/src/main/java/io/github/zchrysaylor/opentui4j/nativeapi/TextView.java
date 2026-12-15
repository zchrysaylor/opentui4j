package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorMeasure;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorViewInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorViewport;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextLine;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;
import java.util.List;

/** A wrapped, scrollable view of a {@link TextBuffer}. Close it before its buffer. */
public final class TextView extends NativeResource {
    private final TextBuffer buffer;

    private TextView(TextBuffer buffer, MemorySegment handle) {
        super(buffer.context(), handle);
        this.buffer = buffer;
    }

    public static TextView create(TextBuffer buffer) {
        MemorySegment ctx = buffer.ctx();
        MemorySegment buf = buffer.h();
        MemorySegment handle = Native.createHandle(buffer.context(), "ot_text_buffer_view_create",
                out -> OpenTuiSymbols.ot_text_buffer_view_create(ctx, buf, out));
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorViewport.allocate(scratch);
            viewport.writeTo(raw);
            OpenTuiException.check("ot_text_buffer_view_set_viewport",
                    OpenTuiSymbols.ot_text_buffer_view_set_viewport(ctx, h, raw, 0));
        } finally {
            scratch.reset(mark);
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
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment measure = OtEditorMeasure.allocate(scratch);
            OpenTuiException.check("ot_text_buffer_view_get_lines",
                    OpenTuiSymbols.ot_text_buffer_view_get_lines(ctx, h, 0, first, MemorySegment.NULL, 0, measure));
            int capacity = Math.min(limit, measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET) - first);
            if (capacity <= 0) {
                return List.of();
            }
            MemorySegment lines = OtSceneTextLine.allocateArray(scratch, capacity);
            OpenTuiException.check("ot_text_buffer_view_get_lines",
                    OpenTuiSymbols.ot_text_buffer_view_get_lines(ctx, h, 0, first, lines, capacity, measure));
            return VisualLine.readLines(lines,
                    Math.min(capacity, measure.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET) - first));
        } finally {
            scratch.reset(mark);
        }
    }

    /** The (line count, widest line) of the content wrapped at {@code width} columns; 0 measures unwrapped. */
    public int[] measure(int width) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorMeasure.allocate(scratch);
            OpenTuiException.check("ot_text_buffer_view_measure",
                    OpenTuiSymbols.ot_text_buffer_view_measure(ctx, h, width, Integer.MAX_VALUE, raw));
            return new int[] {raw.get(Native.U32, OtEditorMeasure.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtEditorMeasure.WIDTH_COLS_MAX_OFFSET)};
        } finally {
            scratch.reset(mark);
        }
    }

    public String selectedText() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_text_buffer_view_get_selected_text", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_text_buffer_view_get_selected_text(ctx, h, bytes, capacity, length));
    }

    private boolean select(MemorySegment raw) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.queryU32(context, "ot_text_buffer_view_select",
                changed -> OpenTuiSymbols.ot_text_buffer_view_select(ctx, h, raw, changed)) != 0;
    }

    /** Starts or extends a selection between two viewport-local cells. Returns whether it changed. */
    public boolean selectLocal(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit,
            SelectionColors colors) {
        Scratch scratch = scratch();
        long mark = scratch.mark();
        try {
            return select(EditorView.localSelection(scratch, anchorX, anchorY, focusX, focusY, extend, unit, colors));
        } finally {
            scratch.reset(mark);
        }
    }

    public void clearSelection() {
        EditorView.resetSelections(context, this::select);
    }

    /** Selected document offsets, or {@code null}. */
    public TextRange selection() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorViewInfo.allocate(scratch);
            OpenTuiException.check("ot_text_buffer_view_get_info",
                    OpenTuiSymbols.ot_text_buffer_view_get_info(ctx, h, raw));
            int start = raw.get(Native.U32, OtEditorViewInfo.SELECTION_START_OFFSET);
            int end = raw.get(Native.U32, OtEditorViewInfo.SELECTION_END_OFFSET);
            if (raw.get(Native.U32, OtEditorViewInfo.SELECTION_PRESENT_OFFSET) == 0 || start == end) {
                return null;
            }
            return new TextRange(start, end);
        } finally {
            scratch.reset(mark);
        }
    }
}
