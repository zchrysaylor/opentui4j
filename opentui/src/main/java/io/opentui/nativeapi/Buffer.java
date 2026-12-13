package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.BorderStyle;
import io.opentui.style.Color;
import io.opentui.style.Sides;
import io.opentui.style.Style;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtBufferLeaseSnapshot;
import io.opentui.sys.OpenTuiStructs.OtBufferOptions;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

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
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment options = OtBufferOptions.allocate(arena);
            options.set(Native.U32, OtBufferOptions.WIDTH_OFFSET, width);
            options.set(Native.U32, OtBufferOptions.HEIGHT_OFFSET, height);
            options.set(Native.U32, OtBufferOptions.WIDTH_METHOD_OFFSET, widthMethod.raw());
            options.set(Native.U32, OtBufferOptions.FLAGS_OFFSET, flags);
            OpenTuiException.check("ot_buffer_create", OpenTuiSymbols.ot_buffer_create(context.raw(), options, handle));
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

    private void draw(byte[] record, Buffer source, byte[] text, byte[] bottom) {
        DrawRecords.checkText(text, bottom);
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx(), h(), MemorySegment.NULL,
                    Native.bytes(arena, record), source == null ? MemorySegment.NULL : source.h(),
                    Native.bytes(arena, text), text.length, Native.bytes(arena, bottom), bottom.length));
        }
    }

    private static final byte[] NONE = new byte[0];

    /** Fills every cell with a space on {@code background}, with no attributes. */
    public void clear(Color background) {
        draw(DrawRecords.clear(background), null, NONE, NONE);
    }

    /** Fills a rectangle with a background color, keeping its characters. */
    public void fillRect(int x, int y, int width, int height, Color background) {
        draw(DrawRecords.fill(x, y, width, height, background), null, NONE, NONE);
    }

    /** Draws one row of text. {@code null} fg uses the default color; {@code null} bg keeps the cells' background. */
    public void drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        draw(DrawRecords.text(x, y, fg, bg, attributes), null, Native.utf8(text), NONE);
    }

    public void drawText(String text, int x, int y, Style style) {
        drawText(text, x, y, style.fg(), style.bg(), style.attributes());
    }

    /** Draws one single-cell character, replacing the cell. */
    public void setCell(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes) {
        draw(DrawRecords.cell(x, y, codePoint, fg, bg, attributes, false), null, NONE, NONE);
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment) {
        byte[] record = DrawRecords.box(x, y, width, height, sides, style, null, borderColor, background, fill,
                titleAlignment, Alignment.LEFT, null);
        draw(record, null, Native.utf8(title), NONE);
    }

    /** Copies all of {@code source}'s cells into this buffer with their top-left cell at a position. */
    public void compose(Buffer source, int x, int y) {
        draw(DrawRecords.compose(x, y), source, NONE, NONE);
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
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment snapshot = OtBufferLeaseSnapshot.allocate(arena);
            OpenTuiException.check("ot_buffer_acquire_lease", OpenTuiSymbols.ot_buffer_acquire_lease(ctx(), h(), snapshot));
            return Capture.fromLease(ctx(), snapshot);
        }
    }

    /**
     * For each row, the columns up to {@code columns} without trailing never-written cells (character 0). The
     * continuation cells of a trailing wide character count: they take terminal columns.
     */
    public int[] rowWidths(int columns) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment snapshot = OtBufferLeaseSnapshot.allocate(arena);
            OpenTuiException.check("ot_buffer_acquire_lease", OpenTuiSymbols.ot_buffer_acquire_lease(ctx(), h(), snapshot));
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
                Native.cleanup("ot_buffer_lease_release", OpenTuiSymbols.ot_buffer_lease_release(ctx(), lease));
            }
        }
    }
}
