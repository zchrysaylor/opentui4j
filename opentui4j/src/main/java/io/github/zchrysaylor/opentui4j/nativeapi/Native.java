package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferLeaseSnapshot;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditBufferOptions;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Package-private FFM helpers shared by the native owners. */
final class Native {
    static final ValueLayout.OfByte U8 = ValueLayout.JAVA_BYTE;
    static final ValueLayout.OfShort U16 = ValueLayout.JAVA_SHORT_UNALIGNED;
    static final ValueLayout.OfInt U32 = ValueLayout.JAVA_INT_UNALIGNED;
    static final ValueLayout.OfLong U64 = ValueLayout.JAVA_LONG_UNALIGNED;
    static final ValueLayout.OfFloat F32 = ValueLayout.JAVA_FLOAT_UNALIGNED;
    static final ValueLayout.OfDouble F64 = ValueLayout.JAVA_DOUBLE_UNALIGNED;

    static final int ABI = OpenTuiConstants.OT_CONTEXT_ABI_VERSION;
    static final int OK = OpenTuiConstants.OT_OK;

    /** A shared empty byte array, for absent payloads and text. */
    static final byte[] EMPTY = new byte[0];

    /** A shared 1-byte non-null native segment for zero-length spans, avoiding per-call allocation. */
    static final MemorySegment EMPTY_SEGMENT = Arena.global().allocate(1, 8);

    private Native() {}

    /** A native call that fills a caller buffer, as the "zero capacity reports the count" queries do. */
    @FunctionalInterface
    interface ByteQuery {
        int call(MemorySegment bytes, int capacity, MemorySegment outLength);
    }

    /** A native call that writes its result through one out pointer and returns a status. */
    @FunctionalInterface
    interface OutCall {
        int call(MemorySegment out);
    }

    /** A native call that takes one byte span and returns a status. */
    @FunctionalInterface
    interface BytesCall {
        int call(MemorySegment bytes, int length);
    }

    /** Work done with one byte span copied into a scratch allocator, which it may allocate more from. */
    @FunctionalInterface
    interface BytesFunction<T> {
        T apply(SegmentAllocator allocator, MemorySegment bytes, int length);
    }

    static byte[] utf8(String text) {
        return text == null ? EMPTY : text.getBytes(StandardCharsets.UTF_8);
    }

    /** UTF-8 bytes of optional text: {@code null} stays {@code null}. */
    static byte[] utf8OrNull(String text) {
        return text == null ? null : utf8(text);
    }

    static String string(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    static String string(MemorySegment segment, long offset, int length) {
        if (length <= 0) {
            return "";
        }
        byte[] bytes = new byte[length];
        MemorySegment.copy(segment, U8, offset, bytes, 0, length);
        return string(bytes);
    }

    /** Copies bytes into native memory; never returns a NULL segment, so empty spans still have a valid pointer. */
    static MemorySegment bytes(SegmentAllocator allocator, byte[] bytes) {
        return bytes(allocator, bytes, 0, bytes.length);
    }

    static MemorySegment bytes(SegmentAllocator allocator, byte[] bytes, int offset, int length) {
        if (length == 0) {
            return EMPTY_SEGMENT;
        }
        MemorySegment segment = allocator.allocate(length, 8);
        MemorySegment.copy(bytes, offset, segment, U8, 0, length);
        return segment;
    }

    /** Copies optional bytes into native memory: {@code null} becomes a NULL pointer. */
    static MemorySegment bytesOrNull(SegmentAllocator allocator, byte[] bytes) {
        return bytes == null ? MemorySegment.NULL : bytes(allocator, bytes);
    }

    /** The length of optional bytes, zero for {@code null}. */
    static int length(byte[] bytes) {
        return bytes == null ? 0 : bytes.length;
    }

    /** Copies {@code bytes} into {@code context}'s scratch memory for the duration of {@code function}. */
    static <T> T withBytes(Context context, byte[] bytes, BytesFunction<T> function) {
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            return function.apply(scratch, bytes(scratch, bytes), bytes.length);
        } finally {
            scratch.reset(mark);
        }
    }

    /** Runs a status-returning call on {@code bytes} copied into {@code context}'s scratch memory, checking the status. */
    static void withBytes(Context context, String operation, byte[] bytes, BytesCall call) {
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            OpenTuiException.check(operation, call.call(bytes(scratch, bytes), bytes.length));
        } finally {
            scratch.reset(mark);
        }
    }

    /** As {@link #withBytes(Context, String, byte[], BytesCall)} with the UTF-8 bytes of {@code text}. */
    static void withText(Context context, String operation, String text, BytesCall call) {
        withBytes(context, operation, utf8(text), call);
    }

    /** {@code head} followed by every part. */
    static byte[] concat(byte[] head, byte[]... parts) {
        int length = head.length;
        for (byte[] part : parts) {
            length = Math.addExact(length, part.length);
        }
        byte[] out = Arrays.copyOf(head, length);
        int offset = head.length;
        for (byte[] part : parts) {
            System.arraycopy(part, 0, out, offset, part.length);
            offset += part.length;
        }
        return out;
    }

    /** The array behind a heap segment made by {@link MemorySegment#ofArray(byte[])}. */
    static byte[] heapBytes(MemorySegment segment) {
        return (byte[]) segment.heapBase().orElseThrow();
    }

    static byte[] toArray(MemorySegment segment, long length) {
        byte[] out = new byte[Math.toIntExact(length)];
        MemorySegment.copy(segment, U8, 0, out, 0, out.length);
        return out;
    }

    static MemorySegment u32Out(SegmentAllocator allocator) {
        MemorySegment out = allocator.allocate(ValueLayout.JAVA_INT);
        out.set(ValueLayout.JAVA_INT, 0, 0);
        return out;
    }

    static int u32(MemorySegment out) {
        return out.get(ValueLayout.JAVA_INT, 0);
    }

    /** Runs a call that writes one {@code u32} through {@code context}'s scratch, checks the status, and returns the value. */
    static int queryU32(Context context, String operation, OutCall call) {
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment out = u32Out(scratch);
            OpenTuiException.check(operation, call.call(out));
            return u32(out);
        } finally {
            scratch.reset(mark);
        }
    }

    /** Acquires a buffer lease into a fresh {@code ot_buffer_lease_snapshot} in {@code allocator}. */
    static MemorySegment lease(SegmentAllocator allocator, String operation, OutCall acquire) {
        MemorySegment snapshot = OtBufferLeaseSnapshot.allocate(allocator);
        OpenTuiException.check(operation, acquire.call(snapshot));
        return snapshot;
    }

    static byte[] readBytes(Context context, String operation, ByteQuery query) {
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment length = u32Out(scratch);
            OpenTuiException.check(operation, query.call(MemorySegment.NULL, 0, length));
            int count = u32(length);
            if (count == 0) {
                return EMPTY;
            }
            MemorySegment buffer = scratch.allocate(Integer.toUnsignedLong(count), 8);
            OpenTuiException.check(operation, query.call(buffer, count, length));
            return toArray(buffer, Math.min(Integer.toUnsignedLong(u32(length)), Integer.toUnsignedLong(count)));
        } finally {
            scratch.reset(mark);
        }
    }

    static String readString(Context context, String operation, ByteQuery query) {
        return string(readBytes(context, operation, query));
    }

    /** Allocates a pooled {@code ot_handle} from {@code context}, releasing it if {@code create} fails. */
    static MemorySegment createHandle(Context context, String operation, OutCall create) {
        MemorySegment handle = context.allocateHandle();
        try {
            OpenTuiException.check(operation, create.call(handle));
            return handle;
        } catch (RuntimeException | Error error) {
            context.releaseHandle(handle);
            throw error;
        }
    }

    /** A fresh zeroed {@code ot_handle} in an automatic arena: GC-managed and safe to pass to native code. */
    static MemorySegment newHandle() {
        return newHandle(Arena.ofAuto());
    }

    /** A fresh zeroed {@code ot_handle} in {@code allocator}. */
    static MemorySegment newHandle(SegmentAllocator allocator) {
        MemorySegment handle = allocator.allocate(16, 8);
        handle.fill((byte) 0);
        return handle;
    }

    static void color(MemorySegment segment, long offset, Color color) {
        color.writeTo(segment, offset);
    }

    static Color color(MemorySegment segment, long offset) {
        return Color.readFrom(segment, offset);
    }

    /** One color in its own native {@code ot_rgba} in {@code allocator}. */
    static MemorySegment color(SegmentAllocator allocator, Color color) {
        MemorySegment segment = allocator.allocate(8, 2);
        color(segment, 0, color);
        return segment;
    }

    /** As {@link #color(SegmentAllocator, Color)}, or a NULL pointer for a {@code null} color. */
    static MemorySegment colorOrNull(SegmentAllocator allocator, Color color) {
        return color == null ? MemorySegment.NULL : color(allocator, color);
    }

    /** A populated {@code ot_edit_buffer_options}, as text and edit buffers take. */
    static MemorySegment editBufferOptions(SegmentAllocator allocator, WidthMethod widthMethod, int flags) {
        MemorySegment options = OtEditBufferOptions.allocate(allocator);
        options.set(U32, OtEditBufferOptions.WIDTH_METHOD_OFFSET, widthMethod.raw());
        options.set(U32, OtEditBufferOptions.FLAGS_OFFSET, flags);
        return options;
    }

    static void header(MemorySegment segment, int size) {
        segment.set(U32, 0, size);
        segment.set(U32, 4, ABI);
    }

    /** Reports a failure that cleanup code cannot throw. */
    static void cleanup(String operation, int status) {
        if (status != OK && status != OpenTuiConstants.OT_STALE_HANDLE) {
            System.err.println("opentui: native cleanup " + operation + " failed with status " + status);
        }
    }

    static int bool(boolean value) {
        return value ? 1 : 0;
    }
}
