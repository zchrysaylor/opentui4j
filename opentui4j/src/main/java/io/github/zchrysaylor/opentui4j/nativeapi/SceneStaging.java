package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtScenePropertyUpdate;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneStyleProperty;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/**
 * Per-{@link Session} binary staging buffer for {@code ot_scene_flush}.
 *
 * <p>Batches {@link Node#setLayout(LayoutProperty)} and {@link Node#setPaint(Paint)} writes into a single off-heap
 * byte stream and submits them in one FFM call at the next native read, structural operation, or frame boundary.
 * Paint updates are diffed against the node's previously staged {@link Paint} so only changed fields are encoded.
 */
final class SceneStaging implements AutoCloseable {
    private static final int INITIAL_BYTES = 8 * 1024;
    private static final int MAX_BYTES = Math.min(64 * 1024, OpenTuiConstants.OT_SCENE_PROPERTY_BYTES_MAX);
    private static final int STYLE_RECORD_BYTES = OtScenePropertyUpdate.SIZE + OtSceneStyleProperty.SIZE; // 40
    private static final int MAX_RECORDS = OpenTuiConstants.OT_SCENE_MUTATIONS_MAX;

    private Arena arena;
    private MemorySegment buffer;
    private int byteSize;
    private int recordCount;
    private boolean closed;

    SceneStaging() {
        this.arena = Arena.ofConfined();
        this.buffer = arena.allocate(INITIAL_BYTES, 8);
    }

    boolean hasPending() {
        return byteSize > 0;
    }

    /** Returns whether a style property can be safely staged through {@code ot_scene_flush}. */
    static boolean canStageStyle(LayoutProperty.Encoded p) {
        return (p.group() & ~0xff) == 0 && (p.kind() & ~0xff) == 0 && (p.edge() & ~0xff) == 0
                && (p.unit() & ~0xff) == 0 && Float.isFinite(p.value());
    }

    /** Returns whether a paint value satisfies native value constraints for staging. */
    static boolean canStagePaint(Paint paint) {
        return Float.isFinite(paint.opacity())
                && Double.isFinite(paint.translateX()) && Math.abs(paint.translateX()) <= Float.MAX_VALUE
                && Double.isFinite(paint.translateY()) && Math.abs(paint.translateY()) <= Float.MAX_VALUE;
    }

    /** Appends one {@code OT_SCENE_PROPERTY_STYLE} record (40 bytes). */
    void stageStyle(Session session, MemorySegment nodeHandle, LayoutProperty.Encoded p) {
        ensureSpace(session, STYLE_RECORD_BYTES);
        int start = byteSize;
        MemorySegment.copy(nodeHandle, 0, buffer, start + OtScenePropertyUpdate.NODE_OFFSET, 16);
        buffer.set(Native.U32, start + OtScenePropertyUpdate.FIELDS_OFFSET, OpenTuiConstants.OT_SCENE_PROPERTY_STYLE);
        buffer.set(Native.U32, start + OtScenePropertyUpdate.SIZE_BYTES_OFFSET, STYLE_RECORD_BYTES);
        long payload = start + OtScenePropertyUpdate.SIZE;
        buffer.set(Native.U8, payload + OtSceneStyleProperty.GROUP_OFFSET, (byte) p.group());
        buffer.set(Native.U8, payload + OtSceneStyleProperty.KIND_OFFSET, (byte) p.kind());
        buffer.set(Native.U8, payload + OtSceneStyleProperty.EDGE_OFFSET, (byte) p.edge());
        buffer.set(Native.U8, payload + OtSceneStyleProperty.UNIT_OFFSET, (byte) p.unit());
        buffer.set(Native.U32, payload + OtSceneStyleProperty.FLAGS_OFFSET, p.flags());
        buffer.set(Native.F32, payload + OtSceneStyleProperty.VALUE_OFFSET, p.value());
        buffer.set(Native.U32, payload + OtSceneStyleProperty.RESERVED_OFFSET, 0);
        byteSize = start + STYLE_RECORD_BYTES;
        recordCount++;
    }

    /**
     * Appends a tightly-packed visual property record for only the fields that differ between {@code previous} and
     * {@code next}. Does nothing when all fields are equal.
     */
    void stagePaintDiff(Session session, MemorySegment nodeHandle, Paint previous, Paint next) {
        int fields = 0;
        int payloadBytes = 0;
        if (next.zIndex() != previous.zIndex()) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_Z_INDEX;
            payloadBytes += 4;
        }
        if (Float.floatToRawIntBits(next.opacity()) != Float.floatToRawIntBits(previous.opacity())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_OPACITY;
            payloadBytes += 4;
        }
        if (Double.doubleToRawLongBits(next.translateX()) != Double.doubleToRawLongBits(previous.translateX())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_TRANSLATE_X;
            payloadBytes += 8;
        }
        if (Double.doubleToRawLongBits(next.translateY()) != Double.doubleToRawLongBits(previous.translateY())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_TRANSLATE_Y;
            payloadBytes += 8;
        }
        if (!next.border().equals(previous.border())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_BORDER;
            payloadBytes += 4;
        }
        if (next.fill() != previous.fill()) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_SHOULD_FILL;
            payloadBytes += 4;
        }
        if (!next.background().equals(previous.background())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_BACKGROUND;
            payloadBytes += 8;
        }
        if (!next.borderColor().equals(previous.borderColor())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_BORDER_COLOR;
            payloadBytes += 8;
        }
        if (next.borderStyle() != previous.borderStyle()) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_BORDER_STYLE;
            payloadBytes += 4;
        }
        if (next.focusable() != previous.focusable()) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_FOCUSABLE;
            payloadBytes += 4;
        }
        if (!next.focusedBorderColor().equals(previous.focusedBorderColor())) {
            fields |= OpenTuiConstants.OT_SCENE_PROPERTY_FOCUSED_BORDER_COLOR;
            payloadBytes += 8;
        }
        if (fields == 0) {
            return;
        }
        int recordSize = (OtScenePropertyUpdate.SIZE + payloadBytes + 7) & ~7;
        ensureSpace(session, recordSize);
        int start = byteSize;
        MemorySegment.copy(nodeHandle, 0, buffer, start + OtScenePropertyUpdate.NODE_OFFSET, 16);
        buffer.set(Native.U32, start + OtScenePropertyUpdate.FIELDS_OFFSET, fields);
        buffer.set(Native.U32, start + OtScenePropertyUpdate.SIZE_BYTES_OFFSET, recordSize);
        long pos = start + OtScenePropertyUpdate.SIZE;
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_Z_INDEX) != 0) {
            buffer.set(Native.U32, pos, next.zIndex());
            pos += 4;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_OPACITY) != 0) {
            buffer.set(Native.F32, pos, next.opacity());
            pos += 4;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_TRANSLATE_X) != 0) {
            buffer.set(Native.F64, pos, next.translateX());
            pos += 8;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_TRANSLATE_Y) != 0) {
            buffer.set(Native.F64, pos, next.translateY());
            pos += 8;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_BORDER) != 0) {
            buffer.set(Native.U32, pos, next.border().bits());
            pos += 4;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_SHOULD_FILL) != 0) {
            buffer.set(Native.U32, pos, Native.bool(next.fill()));
            pos += 4;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_BACKGROUND) != 0) {
            Native.color(buffer, pos, next.background());
            pos += 8;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_BORDER_COLOR) != 0) {
            Native.color(buffer, pos, next.borderColor());
            pos += 8;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_BORDER_STYLE) != 0) {
            buffer.set(Native.U32, pos, next.borderStyle().raw());
            pos += 4;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_FOCUSABLE) != 0) {
            buffer.set(Native.U32, pos, Native.bool(next.focusable()));
            pos += 4;
        }
        if ((fields & OpenTuiConstants.OT_SCENE_PROPERTY_FOCUSED_BORDER_COLOR) != 0) {
            Native.color(buffer, pos, next.focusedBorderColor());
            pos += 8;
        }
        long end = start + (long) recordSize;
        while (pos < end) {
            buffer.set(Native.U8, pos++, (byte) 0);
        }
        byteSize = (int) end;
        recordCount++;
    }

    /** Submits all staged records to native in one {@code ot_scene_flush} call. */
    void flush(Session session) {
        if (byteSize == 0 || closed) {
            return;
        }
        if (session.isClosed() || session.context().isClosed()) {
            clear();
            return;
        }
        int pendingBytes = byteSize;
        byteSize = 0;
        recordCount = 0;
        MemorySegment ctx = session.ctx();
        Scratch scratch = session.context().scratch();
        long mark = scratch.mark();
        try {
            MemorySegment applied = Native.u32Out(scratch);
            int status = OpenTuiSymbols.ot_scene_flush(ctx, buffer, pendingBytes, applied);
            if (status == OpenTuiConstants.OT_SESSION_CLOSED) {
                return;
            }
            OpenTuiException.check("ot_scene_flush", status);
        } finally {
            scratch.reset(mark);
        }
    }

    void clear() {
        byteSize = 0;
        recordCount = 0;
    }

    private void ensureSpace(Session session, int neededBytes) {
        if (recordCount >= MAX_RECORDS || byteSize + neededBytes > MAX_BYTES) {
            flush(session);
        }
        long capacity = buffer.byteSize();
        if (byteSize + neededBytes <= capacity) {
            return;
        }
        int nextCap = (int) Math.min(MAX_BYTES, Math.max((long) byteSize + neededBytes, capacity * 2L));
        Arena nextArena = Arena.ofConfined();
        MemorySegment next = nextArena.allocate(nextCap, 8);
        if (byteSize > 0) {
            MemorySegment.copy(buffer, 0, next, 0, byteSize);
        }
        arena.close();
        arena = nextArena;
        buffer = next;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        clear();
        arena.close();
        buffer = MemorySegment.NULL;
    }
}
