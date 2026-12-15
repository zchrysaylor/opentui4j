package io.github.zchrysaylor.opentui4j.nativeapi;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.util.ArrayDeque;
import java.util.ArrayList;

/**
 * Single-thread-confined native scratch bump allocator and {@code ot_handle} pool owned by a {@link Context}.
 *
 * <p>Replaces per-call {@code Arena.ofConfined()} ({@code malloc}/{@code free}) and per-handle {@code Arena.ofAuto()}
 * (GC {@code Cleaner}) with O(1) bump-pointer slicing and slab-backed handle reuse. Arbitrary re-entrant nesting
 * (such as measure callbacks or frame hooks running inside a native call) is safe via stack-disciplined
 * {@link #mark()}/{@link #reset(long)} frames. Allocations larger than the remaining slab automatically spill to a
 * confined {@link Arena} that closes on {@link #reset(long)}.
 */
final class Scratch implements SegmentAllocator, AutoCloseable {
    private static final long SLAB_SIZE = 16 * 1024;
    private static final int HANDLE_SIZE = 16;
    private static final int HANDLES_PER_SLAB = 256;

    private final Arena arena = Arena.ofConfined();
    private final MemorySegment slab = arena.allocate(SLAB_SIZE, 8);
    private long offset;
    private ArrayList<Arena> spills;
    private int spillCount;

    private final ArrayDeque<MemorySegment> freeHandles = new ArrayDeque<>();
    private MemorySegment handleSlab;
    private int handleCursor;
    private boolean closed;

    /** Captures the current scratch stack frame; pass to {@link #reset(long)} in a {@code finally} block. */
    long mark() {
        return ((long) spillCount << 32) | offset;
    }

    /** Restores the scratch bump pointer and closes any overflow arenas allocated since {@code mark}. */
    void reset(long mark) {
        offset = mark & 0xFFFF_FFFFL;
        int savedSpills = (int) (mark >>> 32);
        if (spillCount > savedSpills) {
            while (spillCount > savedSpills) {
                Arena spill = spills.remove(--spillCount);
                spill.close();
            }
        }
    }

    @Override
    public MemorySegment allocate(long byteSize, long byteAlignment) {
        if (byteSize < 0) {
            throw new IllegalArgumentException("negative allocation size: " + byteSize);
        }
        if (byteAlignment <= 0 || (byteAlignment & (byteAlignment - 1)) != 0) {
            throw new IllegalArgumentException("alignment must be a power of two: " + byteAlignment);
        }
        long aligned = (offset + byteAlignment - 1) & ~(byteAlignment - 1);
        long end = aligned + byteSize;
        if (end >= aligned && end <= SLAB_SIZE) {
            offset = end;
            return slab.asSlice(aligned, byteSize);
        }
        Arena spill = Arena.ofConfined();
        if (spills == null) {
            spills = new ArrayList<>(4);
        }
        spills.add(spill);
        spillCount++;
        return spill.allocate(byteSize, byteAlignment);
    }

    /** Allocates a zeroed 16-byte {@code ot_handle} backed by this Context's handle slabs. */
    MemorySegment allocateHandle() {
        MemorySegment handle = freeHandles.pollFirst();
        if (handle == null) {
            if (handleSlab == null || handleCursor >= HANDLES_PER_SLAB) {
                handleSlab = arena.allocate((long) HANDLES_PER_SLAB * HANDLE_SIZE, 8);
                handleCursor = 0;
            }
            handle = handleSlab.asSlice((long) handleCursor++ * HANDLE_SIZE, HANDLE_SIZE);
        }
        handle.fill((byte) 0);
        return handle;
    }

    /** Returns a released {@code ot_handle} slot to the pool for reuse. */
    void releaseHandle(MemorySegment handle) {
        if (!closed && handle != null) {
            freeHandles.addFirst(handle);
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (spills != null) {
            for (int i = spills.size() - 1; i >= 0; i--) {
                spills.get(i).close();
            }
            spills.clear();
            spillCount = 0;
        }
        freeHandles.clear();
        handleSlab = null;
        arena.close();
    }
}
