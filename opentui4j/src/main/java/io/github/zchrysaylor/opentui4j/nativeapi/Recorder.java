package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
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
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneCell;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneRecordCells;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneRecordColorMatrix;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneRecordDraw;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneRecordSlot;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneRecordStack;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneRecordView;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.Arrays;
import java.util.Objects;

/**
 * Records drawing commands for a paint hook, as the binary stream {@code ot_scene_frame_step_with_geometry} plays.
 *
 * <p>Commands draw into the frame when native code paints the slot, inside the slot's clip and opacity. Coordinates
 * are absolute terminal cells. Every record is padded to a multiple of 8 bytes, its header's size filled in.
 *
 * <p>When created by {@link Session#frame}, the recorder writes directly into a reusable off-heap segment so native
 * code reads the recorded stream with zero copies.
 */
public final class Recorder {
    private final boolean offHeap;
    private Arena nativeArena;
    private byte[] heapBuffer;
    private MemorySegment storage;
    private int size;
    private int lastSlot = -1;
    private RecordPhase lastPhase;

    /** Creates an empty standalone recorder backed by a heap buffer. */
    public Recorder() {
        this.offHeap = false;
        this.heapBuffer = new byte[256];
        this.storage = MemorySegment.ofArray(heapBuffer);
    }

    /** Creates a reusable off-heap recorder owned by a {@link Session}; close via {@link #closeNative()}. */
    static Recorder offHeap(int initialCapacity) {
        return new Recorder(initialCapacity);
    }

    private Recorder(int initialCapacity) {
        this.offHeap = true;
        this.nativeArena = Arena.ofConfined();
        this.storage = nativeArena.allocate(Math.max(256, initialCapacity), 8);
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    /** A copy of the recorded stream. */
    public byte[] toBytes() {
        if (!offHeap) {
            return Arrays.copyOf(heapBuffer, size);
        }
        return Native.toArray(storage, size);
    }

    /** The native backing segment (valid only for {@link #offHeap(int)} recorders). */
    MemorySegment nativeSegment() {
        return storage;
    }

    public void reset() {
        size = 0;
        lastSlot = -1;
        lastPhase = null;
    }

    void closeNative() {
        if (nativeArena != null) {
            nativeArena.close();
            nativeArena = null;
            storage = MemorySegment.NULL;
        }
    }

    private int reserve(int unpaddedLength, int operation) {
        long padded = (unpaddedLength + 7L) & ~7L;
        if (size + padded > OpenTuiConstants.OT_SCENE_RECORD_BYTES_MAX) {
            throw OpenTuiException.usage("paint recording exceeds OT_SCENE_RECORD_BYTES_MAX");
        }
        int needed = (int) (size + padded);
        ensureCapacity(needed);
        int start = size;
        // Zero trailing padding bytes (at most 7 bytes) and write the 8-byte record header.
        for (int i = start + unpaddedLength; i < needed; i++) {
            storage.set(Native.U8, i, (byte) 0);
        }
        storage.set(Native.U32, start, (int) padded);
        storage.set(Native.U32, start + 4L, operation);
        size = needed;
        return start;
    }

    private void ensureCapacity(int needed) {
        long capacity = storage.byteSize();
        if (needed <= capacity) {
            return;
        }
        int nextCap = (int) Math.min(OpenTuiConstants.OT_SCENE_RECORD_BYTES_MAX,
                Math.max((long) needed, capacity * 2L));
        if (!offHeap) {
            heapBuffer = Arrays.copyOf(heapBuffer, nextCap);
            storage = MemorySegment.ofArray(heapBuffer);
        } else {
            Arena nextArena = Arena.ofConfined();
            MemorySegment next = nextArena.allocate(nextCap, 8);
            if (size > 0) {
                MemorySegment.copy(storage, 0, next, 0, size);
            }
            nativeArena.close();
            nativeArena = nextArena;
            storage = next;
        }
    }

    private void requireSlot() {
        if (lastSlot < 0) {
            throw OpenTuiException.usage("paint commands must follow Recorder.begin");
        }
    }

    /** Starts the commands for one phase of one slot. Slots and phases must increase. */
    public void begin(int slotIndex, RecordPhase phase) {
        Objects.requireNonNull(phase, "phase");
        if (lastSlot >= 0 && (slotIndex < lastSlot || (slotIndex == lastSlot && phase.compareTo(lastPhase) <= 0))) {
            throw OpenTuiException.usage("paint slots and phases must be recorded in increasing order");
        }
        int start = reserve(OtSceneRecordSlot.SIZE, OpenTuiConstants.OT_SCENE_RECORD_SLOT);
        storage.set(Native.U32, start + OtSceneRecordSlot.SLOT_OFFSET, slotIndex);
        storage.set(Native.U32, start + OtSceneRecordSlot.PHASE_OFFSET, phase.raw());
        lastSlot = slotIndex;
        lastPhase = phase;
    }

    private int beginDrawRecord(int drawStructSize, Buffer source, byte[] text, byte[] bottom) {
        requireSlot();
        DrawRecords.checkTextLength(text.length, bottom.length);
        MemorySegment srcHandle = source == null ? null : source.h();
        int total = OtSceneRecordDraw.SIZE + drawStructSize + text.length + bottom.length;
        int start = reserve(total, OpenTuiConstants.OT_SCENE_RECORD_DRAW);
        if (srcHandle != null) {
            MemorySegment.copy(srcHandle, 0, storage, start + OtSceneRecordDraw.SOURCE_OFFSET, 16);
        } else {
            storage.asSlice(start + OtSceneRecordDraw.SOURCE_OFFSET, 16).fill((byte) 0);
        }
        storage.set(Native.U32, start + OtSceneRecordDraw.TEXT_LENGTH_OFFSET, text.length);
        storage.set(Native.U32, start + OtSceneRecordDraw.BOTTOM_LENGTH_OFFSET, bottom.length);
        long textOffset = start + OtSceneRecordDraw.SIZE + (long) drawStructSize;
        if (text.length > 0) {
            MemorySegment.copy(text, 0, storage, Native.U8, textOffset, text.length);
        }
        if (bottom.length > 0) {
            MemorySegment.copy(bottom, 0, storage, Native.U8, textOffset + text.length, bottom.length);
        }
        return start + OtSceneRecordDraw.SIZE;
    }

    /** Fills every cell of the target with a space on {@code background}. */
    public void clear(Color background) {
        int drawBase = beginDrawRecord(OtBufferDrawClear.SIZE, null, Native.EMPTY, Native.EMPTY);
        DrawRecords.writeClear(storage, drawBase, background);
    }

    /** Fills a rectangle with a background color. */
    public void fillRect(int x, int y, int width, int height, Color background) {
        int drawBase = beginDrawRecord(OtBufferDrawFill.SIZE, null, Native.EMPTY, Native.EMPTY);
        DrawRecords.writeFill(storage, drawBase, x, y, width, height, background);
    }

    /**
     * Draws one row of text. A {@code null} foreground draws in the terminal's default color; a {@code null}
     * background keeps the background already under each glyph.
     */
    public void drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        byte[] utf8 = Native.utf8(text);
        int drawBase = beginDrawRecord(OtBufferDrawTextRecord.SIZE, null, utf8, Native.EMPTY);
        DrawRecords.writeText(storage, drawBase, x, y, fg, bg, attributes);
    }

    public void drawText(String text, int x, int y, Style style) {
        drawText(text, x, y, style.fg(), style.bg(), style.attributes());
    }

    /** Draws one single-cell character; {@code blend} composites translucent colors over the existing cell. */
    public void drawCell(int x, int y, int codePoint, Style style, boolean blend) {
        int drawBase = beginDrawRecord(OtBufferDrawCell.SIZE, null, Native.EMPTY, Native.EMPTY);
        DrawRecords.writeCell(storage, drawBase, x, y, codePoint, style.fg(), style.bg(), style.attributes(), blend);
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment) {
        drawBox(x, y, width, height, sides, style, borderColor, background, fill, title, titleAlignment, "",
                Alignment.LEFT, null);
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment, String bottomTitle,
            Alignment bottomTitleAlignment, Color titleColor) {
        if (style.chars().length != 11) {
            throw OpenTuiException.usage("border glyphs are 11 code points, got " + style.chars().length);
        }
        byte[] titleBytes = Native.utf8(title);
        byte[] bottomBytes = Native.utf8(bottomTitle);
        int drawBase = beginDrawRecord(OtBufferDrawBox.SIZE, null, titleBytes, bottomBytes);
        DrawRecords.writeBox(storage, drawBase, x, y, width, height, sides, style, borderColor, background, fill,
                titleAlignment, bottomTitleAlignment, titleColor);
    }

    /**
     * Draws cells in rows of {@code width} from a position, each as a blended single-cell character, in one record.
     * {@code cells} holds at most {@code width * height} cells, row-major.
     */
    public void drawCells(int x, int y, int width, int height, PaintCell[] cells) {
        requireSlot();
        if (width <= 0) {
            throw OpenTuiException.usage("paint cells need a nonzero row width");
        }
        if ((long) width * Math.max(0, height) < cells.length) {
            throw OpenTuiException.usage("more paint cells than width * height");
        }
        int start = reserve(OtSceneRecordCells.SIZE + cells.length * OtSceneCell.SIZE,
                OpenTuiConstants.OT_SCENE_RECORD_CELLS);
        storage.set(Native.U32, start + OtSceneRecordCells.X_OFFSET, x);
        storage.set(Native.U32, start + OtSceneRecordCells.Y_OFFSET, y);
        storage.set(Native.U32, start + OtSceneRecordCells.WIDTH_OFFSET, width);
        storage.set(Native.U32, start + OtSceneRecordCells.COUNT_OFFSET, cells.length);
        long payloadBase = start + (long) OtSceneRecordCells.SIZE;
        for (int i = 0; i < cells.length; i++) {
            long base = payloadBase + (long) i * OtSceneCell.SIZE;
            PaintCell cell = cells[i];
            storage.set(Native.U32, base + OtSceneCell.CHARACTER_OFFSET, cell.codePoint());
            storage.set(Native.U32, base + OtSceneCell.ATTRIBUTES_OFFSET, cell.attributes().bits());
            Native.color(storage, base + OtSceneCell.FOREGROUND_OFFSET, cell.fg());
            Native.color(storage, base + OtSceneCell.BACKGROUND_OFFSET, cell.bg());
        }
    }

    /** Copies an offscreen buffer's cells with its top-left cell at a position, read when the frame plays. */
    public void drawBuffer(Buffer source, int x, int y) {
        int drawBase = beginDrawRecord(OtBufferDrawCompose.SIZE, source, Native.EMPTY, Native.EMPTY);
        DrawRecords.writeCompose(storage, drawBase, x, y);
    }

    private void stack(int operation, int x, int y, int width, int height, float opacity) {
        requireSlot();
        int start = reserve(OtSceneRecordStack.SIZE, OpenTuiConstants.OT_SCENE_RECORD_STACK);
        storage.set(Native.U32, start + OtSceneRecordStack.OPERATION_OFFSET, operation);
        storage.set(Native.U32, start + OtSceneRecordStack.X_OFFSET, x);
        storage.set(Native.U32, start + OtSceneRecordStack.Y_OFFSET, y);
        storage.set(Native.U32, start + OtSceneRecordStack.WIDTH_OFFSET, width);
        storage.set(Native.U32, start + OtSceneRecordStack.HEIGHT_OFFSET, height);
        storage.set(Native.F32, start + OtSceneRecordStack.OPACITY_OFFSET, opacity);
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
        requireSlot();
        int start = reserve(OtSceneRecordView.SIZE, operation);
        MemorySegment.copy(source, 0, storage, start + OtSceneRecordView.SOURCE_OFFSET, 16);
        storage.set(Native.U32, start + OtSceneRecordView.X_OFFSET, x);
        storage.set(Native.U32, start + OtSceneRecordView.Y_OFFSET, y);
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
        requireSlot();
        int maskLen = mask == null ? 0 : mask.length;
        int start = reserve(OtSceneRecordColorMatrix.SIZE + maskLen * 4,
                OpenTuiConstants.OT_SCENE_RECORD_COLOR_MATRIX);
        matrix.writeTo(storage, start + OtSceneRecordColorMatrix.MATRIX_OFFSET);
        storage.set(Native.F32, start + OtSceneRecordColorMatrix.STRENGTH_OFFSET, matrix.strength());
        storage.set(Native.U32, start + OtSceneRecordColorMatrix.CHANNEL_OFFSET, matrix.channels().raw());
        storage.set(Native.U32, start + OtSceneRecordColorMatrix.HAS_MASK_OFFSET, Native.bool(mask != null));
        storage.set(Native.U32, start + OtSceneRecordColorMatrix.MASK_COUNT_OFFSET, maskLen);
        if (maskLen > 0) {
            MemorySegment.copy(mask, 0, storage, Native.F32, start + (long) OtSceneRecordColorMatrix.SIZE, maskLen);
        }
    }
}
