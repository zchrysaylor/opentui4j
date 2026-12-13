package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Color;
import io.opentui.sys.OpenTuiConstants;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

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

    private Native() {}

    /** A native call that fills a caller buffer, as the "zero capacity reports the count" queries do. */
    @FunctionalInterface
    interface ByteQuery {
        int call(MemorySegment bytes, int capacity, MemorySegment outLength);
    }

    static byte[] utf8(String text) {
        return text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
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
    static MemorySegment bytes(Arena arena, byte[] bytes) {
        return bytes(arena, bytes, 0, bytes.length);
    }

    static MemorySegment bytes(Arena arena, byte[] bytes, int offset, int length) {
        MemorySegment segment = arena.allocate(Math.max(1, length), 8);
        MemorySegment.copy(bytes, offset, segment, U8, 0, length);
        return segment;
    }

    static MemorySegment text(Arena arena, String text) {
        return bytes(arena, utf8(text));
    }

    static byte[] toArray(MemorySegment segment, long length) {
        byte[] out = new byte[Math.toIntExact(length)];
        MemorySegment.copy(segment, U8, 0, out, 0, out.length);
        return out;
    }

    static MemorySegment u32Out(Arena arena) {
        MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
        out.set(ValueLayout.JAVA_INT, 0, 0);
        return out;
    }

    static int u32(MemorySegment out) {
        return out.get(ValueLayout.JAVA_INT, 0);
    }

    static byte[] readBytes(String operation, ByteQuery query) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment length = u32Out(arena);
            OpenTuiException.check(operation, query.call(MemorySegment.NULL, 0, length));
            int count = u32(length);
            if (count == 0) {
                return new byte[0];
            }
            MemorySegment buffer = arena.allocate(Integer.toUnsignedLong(count), 8);
            OpenTuiException.check(operation, query.call(buffer, count, length));
            return toArray(buffer, Math.min(Integer.toUnsignedLong(u32(length)), Integer.toUnsignedLong(count)));
        }
    }

    static String readString(String operation, ByteQuery query) {
        return string(readBytes(operation, query));
    }

    /** A fresh zeroed {@code ot_handle} in an automatic arena: cheap, GC-managed, and safe to pass to native code. */
    static MemorySegment newHandle() {
        MemorySegment handle = Arena.ofAuto().allocate(16, 8);
        handle.fill((byte) 0);
        return handle;
    }

    static MemorySegment copyHandle(MemorySegment source, long offset) {
        MemorySegment handle = newHandle();
        MemorySegment.copy(source, offset, handle, 0, 16);
        return handle;
    }

    static void color(MemorySegment segment, long offset, Color color) {
        color.writeTo(segment, offset);
    }

    static Color color(MemorySegment segment, long offset) {
        return Color.readFrom(segment, offset);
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
