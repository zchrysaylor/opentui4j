package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawBox;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawCell;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawClear;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawCompose;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawFill;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawTextRecord;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferLeaseSnapshot;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * An offscreen grid of cells owned by a Context. Draw into it once and show it in any number of frames with
 * {@link Recorder#drawBuffer} or {@link Node#setSurface(Buffer)}. Coordinates are cells from the top-left corner;
 * drawing outside the buffer is cut off.
 */
public final class Buffer extends NativeResource {
    private int width;
    private int height;

    private Buffer(Context context, MemorySegment handle, int width, int height) {
        super(context, handle);
        this.width = width;
        this.height = height;
    }

    /** A {@code width} by {@code height} buffer of blank cells. */
    public static Buffer create(Context context, int width, int height, WidthMethod widthMethod) {
        return create(context, width, height, widthMethod, 0);
    }

    /** Like {@link #create}, but drawing this buffer elsewhere blends its cells by their alpha. */
    public static Buffer withAlpha(Context context, int width, int height, WidthMethod widthMethod) {
        return create(context, width, height, widthMethod, OpenTuiConstants.OT_BUFFER_RESPECT_ALPHA);
    }

    private static Buffer create(Context context, int width, int height, WidthMethod widthMethod, int flags) {
        MemorySegment ctx = context.raw();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        MemorySegment handle;
        try {
            MemorySegment options = OtBufferOptions.allocate(scratch);
            options.set(Native.U32, OtBufferOptions.WIDTH_OFFSET, width);
            options.set(Native.U32, OtBufferOptions.HEIGHT_OFFSET, height);
            options.set(Native.U32, OtBufferOptions.WIDTH_METHOD_OFFSET, widthMethod.raw());
            options.set(Native.U32, OtBufferOptions.FLAGS_OFFSET, flags);
            handle = Native.createHandle(context, "ot_buffer_create",
                    out -> OpenTuiSymbols.ot_buffer_create(ctx, options, out));
        } finally {
            scratch.reset(mark);
        }
        return new Buffer(context, handle, width, height);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_buffer_destroy", OpenTuiSymbols.ot_buffer_destroy(ctx, handle));
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Changes the size. A new size clears every cell; the same size changes nothing. */
    public void resize(int width, int height) {
        OpenTuiException.check("ot_buffer_resize", OpenTuiSymbols.ot_buffer_resize(ctx(), h(), width, height));
        this.width = width;
        this.height = height;
    }

    /** Fills every cell with a space on {@code background}, with no attributes. */
    public void clear(Color background) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawClear.SIZE, 8);
            DrawRecords.writeClear(record, 0, background);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, h, MemorySegment.NULL, record,
                    MemorySegment.NULL, Native.EMPTY_SEGMENT, 0, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Fills a rectangle with a background color, keeping its characters. */
    public void fillRect(int x, int y, int width, int height, Color background) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawFill.SIZE, 8);
            DrawRecords.writeFill(record, 0, x, y, width, height, background);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, h, MemorySegment.NULL, record,
                    MemorySegment.NULL, Native.EMPTY_SEGMENT, 0, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Draws one row of text. {@code null} fg uses the default color; {@code null} bg keeps the cells' background. */
    public void drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        byte[] utf8 = Native.utf8(text);
        DrawRecords.checkTextLength(utf8.length, 0);
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawTextRecord.SIZE, 8);
            DrawRecords.writeText(record, 0, x, y, fg, bg, attributes);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, h, MemorySegment.NULL, record,
                    MemorySegment.NULL, Native.bytes(scratch, utf8), utf8.length, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    public void drawText(String text, int x, int y, Style style) {
        drawText(text, x, y, style.fg(), style.bg(), style.attributes());
    }

    /** Draws one single-cell character, replacing the cell. */
    public void setCell(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes) {
        drawCell(x, y, codePoint, fg, bg, attributes, false);
    }

    /** Draws one single-cell character, blending its colors over the cell by their alpha. */
    public void setCellBlend(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes) {
        drawCell(x, y, codePoint, fg, bg, attributes, true);
    }

    private void drawCell(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes, boolean blend) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawCell.SIZE, 8);
            DrawRecords.writeCell(record, 0, x, y, codePoint, fg, bg, attributes, blend);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, h, MemorySegment.NULL, record,
                    MemorySegment.NULL, Native.EMPTY_SEGMENT, 0, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment) {
        byte[] utf8 = Native.utf8(title);
        DrawRecords.checkTextLength(utf8.length, 0);
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawBox.SIZE, 8);
            DrawRecords.writeBox(record, 0, x, y, width, height, sides, style, borderColor, background, fill,
                    titleAlignment, Alignment.LEFT, null);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, h, MemorySegment.NULL, record,
                    MemorySegment.NULL, Native.bytes(scratch, utf8), utf8.length, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Copies all of {@code source}'s cells into this buffer with their top-left cell at a position. */
    public void compose(Buffer source, int x, int y) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        MemorySegment src = opt(source);
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawCompose.SIZE, 8);
            DrawRecords.writeCompose(record, 0, x, y);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, h, MemorySegment.NULL, record,
                    src, Native.EMPTY_SEGMENT, 0, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Draws a text view's visible lines at a position. */
    public void drawTextView(TextView view, int x, int y) {
        OpenTuiException.check("ot_buffer_draw_text_view",
                OpenTuiSymbols.ot_buffer_draw_text_view(ctx(), h(), MemorySegment.NULL, view.h(), x, y));
    }

    /** Draws an editor view's visible lines at a position. */
    public void drawEditorView(EditorView view, int x, int y) {
        OpenTuiException.check("ot_buffer_draw_editor_view",
                OpenTuiSymbols.ot_buffer_draw_editor_view(ctx(), h(), MemorySegment.NULL, view.h(), x, y));
    }

    /** Copies the cells. */
    public Capture capture() {
        MemorySegment ctx = ctx();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            return Capture.fromLease(context, ctx, lease(scratch));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Lends the cells to {@code action} for direct reads and writes. */
    public void withCells(Consumer<MutableGrid> action) {
        Objects.requireNonNull(action, "action");
        MemorySegment ctx = ctx();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MutableGrid.lend(context, ctx, h(), MemorySegment.NULL, lease(scratch), action);
        } finally {
            scratch.reset(mark);
        }
    }

    private MemorySegment lease(SegmentAllocator allocator) {
        return Native.lease(allocator, "ot_buffer_acquire_lease",
                snapshot -> OpenTuiSymbols.ot_buffer_acquire_lease(ctx(), h(), snapshot));
    }

    /**
     * For each row, the columns up to {@code columns} without trailing never-written cells (character 0). The
     * continuation cells of a trailing wide character count: they take terminal columns.
     */
    public int[] rowWidths(int columns) {
        MemorySegment ctx = ctx();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment snapshot = lease(scratch);
            MemorySegment lease = snapshot.asSlice(OtBufferLeaseSnapshot.LEASE_OFFSET, 16);
            try {
                int w = snapshot.get(Native.U32, OtBufferLeaseSnapshot.WIDTH_OFFSET);
                int rows = snapshot.get(Native.U32, OtBufferLeaseSnapshot.HEIGHT_OFFSET);
                MemorySegment chars = MemorySegment.ofAddress(snapshot.get(Native.U64,
                        OtBufferLeaseSnapshot.CHAR_PTR_OFFSET)).reinterpret((long) w * rows * 4L);
                int limit = Math.max(0, Math.min(columns, w));
                int[] widths = new int[rows];
                for (int y = 0; y < rows; y++) {
                    int x = limit;
                    while (x > 0 && chars.get(Native.U32, ((long) y * w + x - 1) * 4L) == 0) {
                        x--;
                    }
                    widths[y] = x;
                }
                return widths;
            } finally {
                Native.cleanup("ot_buffer_lease_release", OpenTuiSymbols.ot_buffer_lease_release(ctx, lease));
            }
        } finally {
            scratch.reset(mark);
        }
    }
}
