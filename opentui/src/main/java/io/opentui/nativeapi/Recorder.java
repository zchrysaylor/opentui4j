package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.post.ColorMatrix;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.BorderStyle;
import io.opentui.style.Color;
import io.opentui.style.Sides;
import io.opentui.style.Style;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtSceneCell;
import io.opentui.sys.OpenTuiStructs.OtSceneRecordCells;
import io.opentui.sys.OpenTuiStructs.OtSceneRecordColorMatrix;
import io.opentui.sys.OpenTuiStructs.OtSceneRecordDraw;
import io.opentui.sys.OpenTuiStructs.OtSceneRecordSlot;
import io.opentui.sys.OpenTuiStructs.OtSceneRecordStack;
import io.opentui.sys.OpenTuiStructs.OtSceneRecordView;
import java.lang.foreign.MemorySegment;
import java.util.Arrays;
import java.util.Objects;

/**
 * Records drawing commands for a paint hook, as the binary stream {@code ot_scene_frame_step_with_geometry} plays.
 *
 * <p>Commands draw into the frame when native code paints the slot, inside the slot's clip and opacity. Coordinates
 * are absolute terminal cells. Every record is padded to a multiple of 8 bytes, its header's size filled in.
 */
public final class Recorder {
    private byte[] buffer = new byte[256];
    private int size;
    private int lastSlot = -1;
    private RecordPhase lastPhase;

    /** Creates an empty recorder; {@link Session#frame} hands one to {@link HostRequest.Record}. */
    public Recorder() {}

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    /** A copy of the recorded stream. */
    public byte[] toBytes() {
        return Arrays.copyOf(buffer, size);
    }

    public void reset() {
        size = 0;
        lastSlot = -1;
        lastPhase = null;
    }

    /** Appends one record: {@code head} starts with an {@code ot_scene_record_header}, whose size this fills in. */
    private void push(byte[] head, byte[]... tails) {
        long length = head.length;
        for (byte[] tail : tails) {
            length += tail.length;
        }
        long padded = (length + 7) & ~7L;
        if (size + padded > OpenTuiConstants.OT_SCENE_RECORD_BYTES_MAX) {
            throw OpenTuiException.usage("paint recording exceeds OT_SCENE_RECORD_BYTES_MAX");
        }
        int needed = (int) (size + padded);
        if (needed > buffer.length) {
            buffer = Arrays.copyOf(buffer, Math.max(needed, buffer.length * 2));
        }
        int start = size;
        int offset = start;
        System.arraycopy(head, 0, buffer, offset, head.length);
        offset += head.length;
        for (byte[] tail : tails) {
            System.arraycopy(tail, 0, buffer, offset, tail.length);
            offset += tail.length;
        }
        Arrays.fill(buffer, offset, needed, (byte) 0);
        MemorySegment.ofArray(buffer).set(Native.U32, start, (int) padded);
        size = needed;
    }

    private static MemorySegment head(int size, int operation) {
        MemorySegment record = MemorySegment.ofArray(new byte[size]);
        record.set(Native.U32, 4, operation);
        return record;
    }

    private static byte[] bytes(MemorySegment record) {
        return (byte[]) record.heapBase().orElseThrow();
    }

    private void command(byte[] head, byte[]... tails) {
        if (lastSlot < 0) {
            throw OpenTuiException.usage("paint commands must follow Recorder.begin");
        }
        push(head, tails);
    }

    /** Starts the commands for one phase of one slot. Slots and phases must increase. */
    public void begin(int slotIndex, RecordPhase phase) {
        Objects.requireNonNull(phase, "phase");
        if (lastSlot >= 0 && (slotIndex < lastSlot || (slotIndex == lastSlot && phase.compareTo(lastPhase) <= 0))) {
            throw OpenTuiException.usage("paint slots and phases must be recorded in increasing order");
        }
        MemorySegment record = head(OtSceneRecordSlot.SIZE, OpenTuiConstants.OT_SCENE_RECORD_SLOT);
        record.set(Native.U32, OtSceneRecordSlot.SLOT_OFFSET, slotIndex);
        record.set(Native.U32, OtSceneRecordSlot.PHASE_OFFSET, phase.raw());
        push(bytes(record));
        lastSlot = slotIndex;
        lastPhase = phase;
    }

    private void draw(byte[] draw, Buffer source, byte[] text, byte[] bottom) {
        DrawRecords.checkText(text, bottom);
        MemorySegment head = head(OtSceneRecordDraw.SIZE, OpenTuiConstants.OT_SCENE_RECORD_DRAW);
        if (source != null) {
            MemorySegment.copy(source.h(), 0, head, OtSceneRecordDraw.SOURCE_OFFSET, 16);
        }
        head.set(Native.U32, OtSceneRecordDraw.TEXT_LENGTH_OFFSET, text.length);
        head.set(Native.U32, OtSceneRecordDraw.BOTTOM_LENGTH_OFFSET, bottom.length);
        command(bytes(head), draw, text, bottom);
    }

    private static final byte[] NONE = new byte[0];

    /** Fills every cell of the target with a space on {@code background}. */
    public void clear(Color background) {
        draw(DrawRecords.clear(background), null, NONE, NONE);
    }

    /** Fills a rectangle with a background color. */
    public void fillRect(int x, int y, int width, int height, Color background) {
        draw(DrawRecords.fill(x, y, width, height, background), null, NONE, NONE);
    }

    /**
     * Draws one row of text. A {@code null} foreground draws in the terminal's default color; a {@code null}
     * background keeps the background already under each glyph.
     */
    public void drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        draw(DrawRecords.text(x, y, fg, bg, attributes), null, Native.utf8(text), NONE);
    }

    public void drawText(String text, int x, int y, Style style) {
        drawText(text, x, y, style.fg(), style.bg(), style.attributes());
    }

    /** Draws one single-cell character; {@code blend} composites translucent colors over the existing cell. */
    public void drawCell(int x, int y, int codePoint, Style style, boolean blend) {
        draw(DrawRecords.cell(x, y, codePoint, style.fg(), style.bg(), style.attributes(), blend), null, NONE, NONE);
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment) {
        drawBox(x, y, width, height, sides, style, borderColor, background, fill, title, titleAlignment, "",
                Alignment.LEFT, null);
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment, String bottomTitle,
            Alignment bottomTitleAlignment, Color titleColor) {
        byte[] record = DrawRecords.box(x, y, width, height, sides, style, null, borderColor, background, fill,
                titleAlignment, bottomTitleAlignment, titleColor);
        draw(record, null, Native.utf8(title), Native.utf8(bottomTitle));
    }

    /**
     * Draws cells in rows of {@code width} from a position, each as a blended single-cell character, in one record.
     * {@code cells} holds at most {@code width * height} cells, row-major.
     */
    public void drawCells(int x, int y, int width, int height, PaintCell[] cells) {
        if (width <= 0) {
            throw OpenTuiException.usage("paint cells need a nonzero row width");
        }
        if ((long) width * Math.max(0, height) < cells.length) {
            throw OpenTuiException.usage("more paint cells than width * height");
        }
        MemorySegment record = head(OtSceneRecordCells.SIZE, OpenTuiConstants.OT_SCENE_RECORD_CELLS);
        record.set(Native.U32, OtSceneRecordCells.X_OFFSET, x);
        record.set(Native.U32, OtSceneRecordCells.Y_OFFSET, y);
        record.set(Native.U32, OtSceneRecordCells.WIDTH_OFFSET, width);
        record.set(Native.U32, OtSceneRecordCells.COUNT_OFFSET, cells.length);
        MemorySegment payload = MemorySegment.ofArray(new byte[cells.length * OtSceneCell.SIZE]);
        for (int i = 0; i < cells.length; i++) {
            long base = (long) i * OtSceneCell.SIZE;
            PaintCell cell = cells[i];
            payload.set(Native.U32, base + OtSceneCell.CHARACTER_OFFSET, cell.codePoint());
            payload.set(Native.U32, base + OtSceneCell.ATTRIBUTES_OFFSET, cell.attributes().bits());
            Native.color(payload, base + OtSceneCell.FOREGROUND_OFFSET, cell.fg());
            Native.color(payload, base + OtSceneCell.BACKGROUND_OFFSET, cell.bg());
        }
        command(bytes(record), bytes(payload));
    }

    /** Copies an offscreen buffer's cells with its top-left cell at a position, read when the frame plays. */
    public void drawBuffer(Buffer source, int x, int y) {
        draw(DrawRecords.compose(x, y), source, NONE, NONE);
    }

    private void stack(int operation, int x, int y, int width, int height, float opacity) {
        MemorySegment record = head(OtSceneRecordStack.SIZE, OpenTuiConstants.OT_SCENE_RECORD_STACK);
        record.set(Native.U32, OtSceneRecordStack.OPERATION_OFFSET, operation);
        record.set(Native.U32, OtSceneRecordStack.X_OFFSET, x);
        record.set(Native.U32, OtSceneRecordStack.Y_OFFSET, y);
        record.set(Native.U32, OtSceneRecordStack.WIDTH_OFFSET, width);
        record.set(Native.U32, OtSceneRecordStack.HEIGHT_OFFSET, height);
        record.set(Native.F32, OtSceneRecordStack.OPACITY_OFFSET, opacity);
        command(bytes(record));
    }

    /** Intersects the clip with a rectangle until the matching {@link #popScissor()} or the end of the phase. */
    public void pushScissor(int x, int y, int width, int height) {
        stack(OpenTuiConstants.OT_BUFFER_STACK_PUSH_SCISSOR, x, y, width, height, 0f);
    }

    public void popScissor() {
        stack(OpenTuiConstants.OT_BUFFER_STACK_POP_SCISSOR, 0, 0, 0, 0, 0f);
    }

    /** Multiplies opacity until the matching {@link #popOpacity()} or the end of the phase. */
    public void pushOpacity(float opacity) {
        stack(OpenTuiConstants.OT_BUFFER_STACK_PUSH_OPACITY, 0, 0, 0, 0, opacity);
    }

    public void popOpacity() {
        stack(OpenTuiConstants.OT_BUFFER_STACK_POP_OPACITY, 0, 0, 0, 0, 0f);
    }

    private void view(int operation, MemorySegment source, int x, int y) {
        MemorySegment record = head(OtSceneRecordView.SIZE, operation);
        MemorySegment.copy(source, 0, record, OtSceneRecordView.SOURCE_OFFSET, 16);
        record.set(Native.U32, OtSceneRecordView.X_OFFSET, x);
        record.set(Native.U32, OtSceneRecordView.Y_OFFSET, y);
        command(bytes(record));
    }

    /** Draws a text view's visible lines with their top-left cell at a position. */
    public void drawTextView(TextView view, int x, int y) {
        view(OpenTuiConstants.OT_SCENE_RECORD_TEXT_VIEW, view.h(), x, y);
    }

    /** Draws an editor view's visible lines with their top-left cell at a position. */
    public void drawEditorView(EditorView view, int x, int y) {
        view(OpenTuiConstants.OT_SCENE_RECORD_EDITOR_VIEW, view.h(), x, y);
    }

    /** Draws the native body of a text, box, slider, or arrow node as the node itself would paint it. */
    public void drawSceneBody(Node node, int x, int y) {
        view(OpenTuiConstants.OT_SCENE_RECORD_SCENE_BODY, node.h(), x, y);
    }

    /**
     * Transforms colors already painted when the slot plays. {@code mask} holds {@code (x, y, weight)} triples of
     * absolute cells; {@code null} transforms every cell of the frame.
     */
    public void colorMatrix(ColorMatrix matrix, float[] mask) {
        MemorySegment record = head(OtSceneRecordColorMatrix.SIZE, OpenTuiConstants.OT_SCENE_RECORD_COLOR_MATRIX);
        matrix.writeTo(record, OtSceneRecordColorMatrix.MATRIX_OFFSET);
        record.set(Native.F32, OtSceneRecordColorMatrix.STRENGTH_OFFSET, matrix.strength());
        record.set(Native.U32, OtSceneRecordColorMatrix.CHANNEL_OFFSET, matrix.channels().raw());
        record.set(Native.U32, OtSceneRecordColorMatrix.HAS_MASK_OFFSET, Native.bool(mask != null));
        record.set(Native.U32, OtSceneRecordColorMatrix.MASK_COUNT_OFFSET, mask == null ? 0 : mask.length);
        byte[] floats = NONE;
        if (mask != null) {
            MemorySegment values = MemorySegment.ofArray(new byte[mask.length * 4]);
            for (int i = 0; i < mask.length; i++) {
                values.set(Native.F32, 4L * i, mask[i]);
            }
            floats = bytes(values);
        }
        command(bytes(record), floats);
    }
}
