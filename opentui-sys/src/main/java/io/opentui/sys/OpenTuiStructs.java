// Generated from OpenTUI opentui.h (ABI v2). Do not edit manually.
package io.opentui.sys;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.ValueLayout;

/**
 * Exact memory layouts, field offsets, allocators, and typed accessors for every
 * struct in {@code opentui.h}. All sizes, alignments, and offsets are compiler-verified
 * against OpenTUI's C ABI across macOS, Linux, and Windows.
 */
public final class OpenTuiStructs {
    private OpenTuiStructs() {}

    private static final ValueLayout.OfByte U8 = ValueLayout.JAVA_BYTE;
    private static final ValueLayout.OfShort U16 = ValueLayout.JAVA_SHORT_UNALIGNED;
    private static final ValueLayout.OfInt I32 = ValueLayout.JAVA_INT_UNALIGNED;
    private static final ValueLayout.OfLong I64 = ValueLayout.JAVA_LONG_UNALIGNED;
    private static final ValueLayout.OfFloat F32 = ValueLayout.JAVA_FLOAT_UNALIGNED;
    private static final ValueLayout.OfDouble F64 = ValueLayout.JAVA_DOUBLE_UNALIGNED;

    /** C struct {@code ot_handle} (size=16, align=8). */
    public static final class OtHandle {
        private OtHandle() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long CONTEXT_ID_OFFSET = 0L;
        public static final long SLOT_OFFSET = 8L;
        public static final long GENERATION_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static long contextId(MemorySegment seg) { return seg.get(I64, CONTEXT_ID_OFFSET); }
        public static void contextId(MemorySegment seg, long v) { seg.set(I64, CONTEXT_ID_OFFSET, v); }
        public static int slot(MemorySegment seg) { return seg.get(I32, SLOT_OFFSET); }
        public static void slot(MemorySegment seg, int v) { seg.set(I32, SLOT_OFFSET, v); }
        public static int generation(MemorySegment seg) { return seg.get(I32, GENERATION_OFFSET); }
        public static void generation(MemorySegment seg, int v) { seg.set(I32, GENERATION_OFFSET, v); }
    }

    /** C struct {@code ot_scene_slider_options} (size=64, align=8). */
    public static final class OtSceneSliderOptions {
        private OtSceneSliderOptions() {}
        public static final int SIZE = 64;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long ORIENTATION_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;
        public static final long MIN_OFFSET = 16L;
        public static final long MAX_OFFSET = 24L;
        public static final long VALUE_OFFSET = 32L;
        public static final long VIEWPORT_SIZE_OFFSET = 40L;
        public static final long FOREGROUND_OFFSET = 48L;
        public static final long BACKGROUND_OFFSET = 56L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int orientation(MemorySegment seg) { return seg.get(I32, ORIENTATION_OFFSET); }
        public static void orientation(MemorySegment seg, int v) { seg.set(I32, ORIENTATION_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static double min(MemorySegment seg) { return seg.get(F64, MIN_OFFSET); }
        public static void min(MemorySegment seg, double v) { seg.set(F64, MIN_OFFSET, v); }
        public static double max(MemorySegment seg) { return seg.get(F64, MAX_OFFSET); }
        public static void max(MemorySegment seg, double v) { seg.set(F64, MAX_OFFSET, v); }
        public static double value(MemorySegment seg) { return seg.get(F64, VALUE_OFFSET); }
        public static void value(MemorySegment seg, double v) { seg.set(F64, VALUE_OFFSET, v); }
        public static double viewportSize(MemorySegment seg) { return seg.get(F64, VIEWPORT_SIZE_OFFSET); }
        public static void viewportSize(MemorySegment seg, double v) { seg.set(F64, VIEWPORT_SIZE_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_scene_slider_thumb} (size=24, align=8). */
    public static final class OtSceneSliderThumb {
        private OtSceneSliderThumb() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long SIZE_OFFSET = 8L;
        public static final long START_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static double size(MemorySegment seg) { return seg.get(F64, SIZE_OFFSET); }
        public static void size(MemorySegment seg, double v) { seg.set(F64, SIZE_OFFSET, v); }
        public static double start(MemorySegment seg) { return seg.get(F64, START_OFFSET); }
        public static void start(MemorySegment seg, double v) { seg.set(F64, START_OFFSET, v); }
    }

    /** C struct {@code ot_scene_arrow_options} (size=32, align=4). */
    public static final class OtSceneArrowOptions {
        private OtSceneArrowOptions() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long DIRECTION_OFFSET = 8L;
        public static final long ATTRIBUTES_OFFSET = 12L;
        public static final long FOREGROUND_OFFSET = 16L;
        public static final long BACKGROUND_OFFSET = 24L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int direction(MemorySegment seg) { return seg.get(I32, DIRECTION_OFFSET); }
        public static void direction(MemorySegment seg, int v) { seg.set(I32, DIRECTION_OFFSET, v); }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_scene_text_options} (size=80, align=8). */
    public static final class OtSceneTextOptions {
        private OtSceneTextOptions() {}
        public static final int SIZE = 80;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FOREGROUND_OFFSET = 8L;
        public static final long BACKGROUND_OFFSET = 16L;
        public static final long ATTRIBUTES_OFFSET = 24L;
        public static final long WRAP_MODE_OFFSET = 28L;
        public static final long TRUNCATE_OFFSET = 32L;
        public static final long FIRST_LINE_OFFSET_OFFSET = 36L;
        public static final long SCROLL_X_OFFSET = 40L;
        public static final long SCROLL_Y_OFFSET = 48L;
        public static final long TAB_INDICATOR_OFFSET = 56L;
        public static final long TAB_COLOR_SET_OFFSET = 60L;
        public static final long TAB_COLOR_OFFSET = 64L;
        public static final long TEXT_ALIGN_OFFSET = 72L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static int wrapMode(MemorySegment seg) { return seg.get(I32, WRAP_MODE_OFFSET); }
        public static void wrapMode(MemorySegment seg, int v) { seg.set(I32, WRAP_MODE_OFFSET, v); }
        public static int truncate(MemorySegment seg) { return seg.get(I32, TRUNCATE_OFFSET); }
        public static void truncate(MemorySegment seg, int v) { seg.set(I32, TRUNCATE_OFFSET, v); }
        public static int firstLineOffset(MemorySegment seg) { return seg.get(I32, FIRST_LINE_OFFSET_OFFSET); }
        public static void firstLineOffset(MemorySegment seg, int v) { seg.set(I32, FIRST_LINE_OFFSET_OFFSET, v); }
        public static double scrollX(MemorySegment seg) { return seg.get(F64, SCROLL_X_OFFSET); }
        public static void scrollX(MemorySegment seg, double v) { seg.set(F64, SCROLL_X_OFFSET, v); }
        public static double scrollY(MemorySegment seg) { return seg.get(F64, SCROLL_Y_OFFSET); }
        public static void scrollY(MemorySegment seg, double v) { seg.set(F64, SCROLL_Y_OFFSET, v); }
        public static int tabIndicator(MemorySegment seg) { return seg.get(I32, TAB_INDICATOR_OFFSET); }
        public static void tabIndicator(MemorySegment seg, int v) { seg.set(I32, TAB_INDICATOR_OFFSET, v); }
        public static int tabColorSet(MemorySegment seg) { return seg.get(I32, TAB_COLOR_SET_OFFSET); }
        public static void tabColorSet(MemorySegment seg, int v) { seg.set(I32, TAB_COLOR_SET_OFFSET, v); }
        public static MemorySegment tabColor(MemorySegment seg) { return seg.asSlice(TAB_COLOR_OFFSET, 8L); }
        public static short tabColorAt(MemorySegment seg, int i) { return seg.get(U16, TAB_COLOR_OFFSET + (long) i * 2L); }
        public static void tabColorAt(MemorySegment seg, int i, short v) { seg.set(U16, TAB_COLOR_OFFSET + (long) i * 2L, v); }
        public static void tabColor(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, TAB_COLOR_OFFSET, w0);
            seg.set(U16, TAB_COLOR_OFFSET + 2L, w1);
            seg.set(U16, TAB_COLOR_OFFSET + 4L, w2);
            seg.set(U16, TAB_COLOR_OFFSET + 6L, w3);
        }
        public static int textAlign(MemorySegment seg) { return seg.get(I32, TEXT_ALIGN_OFFSET); }
        public static void textAlign(MemorySegment seg, int v) { seg.set(I32, TEXT_ALIGN_OFFSET, v); }
    }

    /** C struct {@code ot_scene_text_selection_options} (size=56, align=4). */
    public static final class OtSceneTextSelectionOptions {
        private OtSceneTextSelectionOptions() {}
        public static final int SIZE = 56;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long OPERATION_OFFSET = 8L;
        public static final long BEHAVIOR_OFFSET = 12L;
        public static final long ANCHOR_X_OFFSET = 16L;
        public static final long ANCHOR_Y_OFFSET = 20L;
        public static final long FOCUS_X_OFFSET = 24L;
        public static final long FOCUS_Y_OFFSET = 28L;
        public static final long FLAGS_OFFSET = 32L;
        public static final long RESERVED_OFFSET = 36L;
        public static final long BACKGROUND_OFFSET = 40L;
        public static final long FOREGROUND_OFFSET = 48L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int operation(MemorySegment seg) { return seg.get(I32, OPERATION_OFFSET); }
        public static void operation(MemorySegment seg, int v) { seg.set(I32, OPERATION_OFFSET, v); }
        public static int behavior(MemorySegment seg) { return seg.get(I32, BEHAVIOR_OFFSET); }
        public static void behavior(MemorySegment seg, int v) { seg.set(I32, BEHAVIOR_OFFSET, v); }
        public static int anchorX(MemorySegment seg) { return seg.get(I32, ANCHOR_X_OFFSET); }
        public static void anchorX(MemorySegment seg, int v) { seg.set(I32, ANCHOR_X_OFFSET, v); }
        public static int anchorY(MemorySegment seg) { return seg.get(I32, ANCHOR_Y_OFFSET); }
        public static void anchorY(MemorySegment seg, int v) { seg.set(I32, ANCHOR_Y_OFFSET, v); }
        public static int focusX(MemorySegment seg) { return seg.get(I32, FOCUS_X_OFFSET); }
        public static void focusX(MemorySegment seg, int v) { seg.set(I32, FOCUS_X_OFFSET, v); }
        public static int focusY(MemorySegment seg) { return seg.get(I32, FOCUS_Y_OFFSET); }
        public static void focusY(MemorySegment seg, int v) { seg.set(I32, FOCUS_Y_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_styled_text_chunk} (size=48, align=4). */
    public static final class OtStyledTextChunk {
        private OtStyledTextChunk() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long BYTE_COUNT_OFFSET = 8L;
        public static final long FLAGS_OFFSET = 12L;
        public static final long FOREGROUND_OFFSET = 16L;
        public static final long BACKGROUND_OFFSET = 24L;
        public static final long ATTRIBUTES_OFFSET = 32L;
        public static final long RESERVED_OFFSET = 36L;
        public static final long LINK_OFFSET_OFFSET = 40L;
        public static final long LINK_BYTE_COUNT_OFFSET = 44L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static int linkOffset(MemorySegment seg) { return seg.get(I32, LINK_OFFSET_OFFSET); }
        public static void linkOffset(MemorySegment seg, int v) { seg.set(I32, LINK_OFFSET_OFFSET, v); }
        public static int linkByteCount(MemorySegment seg) { return seg.get(I32, LINK_BYTE_COUNT_OFFSET); }
        public static void linkByteCount(MemorySegment seg, int v) { seg.set(I32, LINK_BYTE_COUNT_OFFSET, v); }
    }

    /** C struct {@code ot_scene_text_info} (size=32, align=4). */
    public static final class OtSceneTextInfo {
        private OtSceneTextInfo() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long BYTE_COUNT_OFFSET = 8L;
        public static final long TEXT_LENGTH_OFFSET = 12L;
        public static final long LINE_COUNT_OFFSET = 16L;
        public static final long VIRTUAL_LINE_COUNT_OFFSET = 20L;
        public static final long WIDTH_COLS_MAX_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int textLength(MemorySegment seg) { return seg.get(I32, TEXT_LENGTH_OFFSET); }
        public static void textLength(MemorySegment seg, int v) { seg.set(I32, TEXT_LENGTH_OFFSET, v); }
        public static int lineCount(MemorySegment seg) { return seg.get(I32, LINE_COUNT_OFFSET); }
        public static void lineCount(MemorySegment seg, int v) { seg.set(I32, LINE_COUNT_OFFSET, v); }
        public static int virtualLineCount(MemorySegment seg) { return seg.get(I32, VIRTUAL_LINE_COUNT_OFFSET); }
        public static void virtualLineCount(MemorySegment seg, int v) { seg.set(I32, VIRTUAL_LINE_COUNT_OFFSET, v); }
        public static int widthColsMax(MemorySegment seg) { return seg.get(I32, WIDTH_COLS_MAX_OFFSET); }
        public static void widthColsMax(MemorySegment seg, int v) { seg.set(I32, WIDTH_COLS_MAX_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_scene_text_line} (size=16, align=4). */
    public static final class OtSceneTextLine {
        private OtSceneTextLine() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long START_COLS_OFFSET = 0L;
        public static final long WIDTH_COLS_OFFSET = 4L;
        public static final long SOURCE_LINE_OFFSET = 8L;
        public static final long WRAP_INDEX_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int startCols(MemorySegment seg) { return seg.get(I32, START_COLS_OFFSET); }
        public static void startCols(MemorySegment seg, int v) { seg.set(I32, START_COLS_OFFSET, v); }
        public static int widthCols(MemorySegment seg) { return seg.get(I32, WIDTH_COLS_OFFSET); }
        public static void widthCols(MemorySegment seg, int v) { seg.set(I32, WIDTH_COLS_OFFSET, v); }
        public static int sourceLine(MemorySegment seg) { return seg.get(I32, SOURCE_LINE_OFFSET); }
        public static void sourceLine(MemorySegment seg, int v) { seg.set(I32, SOURCE_LINE_OFFSET, v); }
        public static int wrapIndex(MemorySegment seg) { return seg.get(I32, WRAP_INDEX_OFFSET); }
        public static void wrapIndex(MemorySegment seg, int v) { seg.set(I32, WRAP_INDEX_OFFSET, v); }
    }

    /** C struct {@code ot_scene_paint_options} (size=80, align=8). */
    public static final class OtScenePaintOptions {
        private OtScenePaintOptions() {}
        public static final int SIZE = 80;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long Z_INDEX_OFFSET = 8L;
        public static final long OPACITY_OFFSET = 12L;
        public static final long TRANSLATE_X_OFFSET = 16L;
        public static final long TRANSLATE_Y_OFFSET = 24L;
        public static final long BORDER_SIDES_OFFSET = 32L;
        public static final long SHOULD_FILL_OFFSET = 36L;
        public static final long BACKGROUND_OFFSET = 40L;
        public static final long BORDER_COLOR_OFFSET = 48L;
        public static final long BORDER_STYLE_OFFSET = 56L;
        public static final long FOCUSABLE_OFFSET = 60L;
        public static final long FOCUSED_BORDER_COLOR_OFFSET = 64L;
        public static final long RESERVED_OFFSET = 72L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int zIndex(MemorySegment seg) { return seg.get(I32, Z_INDEX_OFFSET); }
        public static void zIndex(MemorySegment seg, int v) { seg.set(I32, Z_INDEX_OFFSET, v); }
        public static float opacity(MemorySegment seg) { return seg.get(F32, OPACITY_OFFSET); }
        public static void opacity(MemorySegment seg, float v) { seg.set(F32, OPACITY_OFFSET, v); }
        public static double translateX(MemorySegment seg) { return seg.get(F64, TRANSLATE_X_OFFSET); }
        public static void translateX(MemorySegment seg, double v) { seg.set(F64, TRANSLATE_X_OFFSET, v); }
        public static double translateY(MemorySegment seg) { return seg.get(F64, TRANSLATE_Y_OFFSET); }
        public static void translateY(MemorySegment seg, double v) { seg.set(F64, TRANSLATE_Y_OFFSET, v); }
        public static int borderSides(MemorySegment seg) { return seg.get(I32, BORDER_SIDES_OFFSET); }
        public static void borderSides(MemorySegment seg, int v) { seg.set(I32, BORDER_SIDES_OFFSET, v); }
        public static int shouldFill(MemorySegment seg) { return seg.get(I32, SHOULD_FILL_OFFSET); }
        public static void shouldFill(MemorySegment seg, int v) { seg.set(I32, SHOULD_FILL_OFFSET, v); }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment borderColor(MemorySegment seg) { return seg.asSlice(BORDER_COLOR_OFFSET, 8L); }
        public static short borderColorAt(MemorySegment seg, int i) { return seg.get(U16, BORDER_COLOR_OFFSET + (long) i * 2L); }
        public static void borderColorAt(MemorySegment seg, int i, short v) { seg.set(U16, BORDER_COLOR_OFFSET + (long) i * 2L, v); }
        public static void borderColor(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BORDER_COLOR_OFFSET, w0);
            seg.set(U16, BORDER_COLOR_OFFSET + 2L, w1);
            seg.set(U16, BORDER_COLOR_OFFSET + 4L, w2);
            seg.set(U16, BORDER_COLOR_OFFSET + 6L, w3);
        }
        public static int borderStyle(MemorySegment seg) { return seg.get(I32, BORDER_STYLE_OFFSET); }
        public static void borderStyle(MemorySegment seg, int v) { seg.set(I32, BORDER_STYLE_OFFSET, v); }
        public static int focusable(MemorySegment seg) { return seg.get(I32, FOCUSABLE_OFFSET); }
        public static void focusable(MemorySegment seg, int v) { seg.set(I32, FOCUSABLE_OFFSET, v); }
        public static MemorySegment focusedBorderColor(MemorySegment seg) { return seg.asSlice(FOCUSED_BORDER_COLOR_OFFSET, 8L); }
        public static short focusedBorderColorAt(MemorySegment seg, int i) { return seg.get(U16, FOCUSED_BORDER_COLOR_OFFSET + (long) i * 2L); }
        public static void focusedBorderColorAt(MemorySegment seg, int i, short v) { seg.set(U16, FOCUSED_BORDER_COLOR_OFFSET + (long) i * 2L, v); }
        public static void focusedBorderColor(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOCUSED_BORDER_COLOR_OFFSET, w0);
            seg.set(U16, FOCUSED_BORDER_COLOR_OFFSET + 2L, w1);
            seg.set(U16, FOCUSED_BORDER_COLOR_OFFSET + 4L, w2);
            seg.set(U16, FOCUSED_BORDER_COLOR_OFFSET + 6L, w3);
        }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_scene_box_details} (size=76, align=4). */
    public static final class OtSceneBoxDetails {
        private OtSceneBoxDetails() {}
        public static final int SIZE = 76;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long TITLE_ALIGNMENT_OFFSET = 8L;
        public static final long BOTTOM_TITLE_ALIGNMENT_OFFSET = 12L;
        public static final long FLAGS_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;
        public static final long TITLE_COLOR_OFFSET = 24L;
        public static final long BORDER_CHARACTERS_OFFSET = 32L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int titleAlignment(MemorySegment seg) { return seg.get(I32, TITLE_ALIGNMENT_OFFSET); }
        public static void titleAlignment(MemorySegment seg, int v) { seg.set(I32, TITLE_ALIGNMENT_OFFSET, v); }
        public static int bottomTitleAlignment(MemorySegment seg) { return seg.get(I32, BOTTOM_TITLE_ALIGNMENT_OFFSET); }
        public static void bottomTitleAlignment(MemorySegment seg, int v) { seg.set(I32, BOTTOM_TITLE_ALIGNMENT_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment titleColor(MemorySegment seg) { return seg.asSlice(TITLE_COLOR_OFFSET, 8L); }
        public static short titleColorAt(MemorySegment seg, int i) { return seg.get(U16, TITLE_COLOR_OFFSET + (long) i * 2L); }
        public static void titleColorAt(MemorySegment seg, int i, short v) { seg.set(U16, TITLE_COLOR_OFFSET + (long) i * 2L, v); }
        public static void titleColor(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, TITLE_COLOR_OFFSET, w0);
            seg.set(U16, TITLE_COLOR_OFFSET + 2L, w1);
            seg.set(U16, TITLE_COLOR_OFFSET + 4L, w2);
            seg.set(U16, TITLE_COLOR_OFFSET + 6L, w3);
        }
        public static MemorySegment borderCharacters(MemorySegment seg) { return seg.asSlice(BORDER_CHARACTERS_OFFSET, 44L); }
        public static int borderCharactersAt(MemorySegment seg, int i) { return seg.get(I32, BORDER_CHARACTERS_OFFSET + (long) i * 4L); }
        public static void borderCharactersAt(MemorySegment seg, int i, int v) { seg.set(I32, BORDER_CHARACTERS_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_scene_style_value} (size=16, align=4). */
    public static final class OtSceneStyleValue {
        private OtSceneStyleValue() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long UNIT_OFFSET = 8L;
        public static final long VALUE_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int unit(MemorySegment seg) { return seg.get(I32, UNIT_OFFSET); }
        public static void unit(MemorySegment seg, int v) { seg.set(I32, UNIT_OFFSET, v); }
        public static float value(MemorySegment seg) { return seg.get(F32, VALUE_OFFSET); }
        public static void value(MemorySegment seg, float v) { seg.set(F32, VALUE_OFFSET, v); }
    }

    /** C struct {@code ot_scene_layout} (size=48, align=8). */
    public static final class OtSceneLayout {
        private OtSceneLayout() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long LEFT_OFFSET = 8L;
        public static final long TOP_OFFSET = 12L;
        public static final long RIGHT_OFFSET = 16L;
        public static final long BOTTOM_OFFSET = 20L;
        public static final long WIDTH_OFFSET = 24L;
        public static final long HEIGHT_OFFSET = 28L;
        public static final long SCREEN_X_OFFSET = 32L;
        public static final long SCREEN_Y_OFFSET = 40L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static float left(MemorySegment seg) { return seg.get(F32, LEFT_OFFSET); }
        public static void left(MemorySegment seg, float v) { seg.set(F32, LEFT_OFFSET, v); }
        public static float top(MemorySegment seg) { return seg.get(F32, TOP_OFFSET); }
        public static void top(MemorySegment seg, float v) { seg.set(F32, TOP_OFFSET, v); }
        public static float right(MemorySegment seg) { return seg.get(F32, RIGHT_OFFSET); }
        public static void right(MemorySegment seg, float v) { seg.set(F32, RIGHT_OFFSET, v); }
        public static float bottom(MemorySegment seg) { return seg.get(F32, BOTTOM_OFFSET); }
        public static void bottom(MemorySegment seg, float v) { seg.set(F32, BOTTOM_OFFSET, v); }
        public static float width(MemorySegment seg) { return seg.get(F32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, float v) { seg.set(F32, WIDTH_OFFSET, v); }
        public static float height(MemorySegment seg) { return seg.get(F32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, float v) { seg.set(F32, HEIGHT_OFFSET, v); }
        public static double screenX(MemorySegment seg) { return seg.get(F64, SCREEN_X_OFFSET); }
        public static void screenX(MemorySegment seg, double v) { seg.set(F64, SCREEN_X_OFFSET, v); }
        public static double screenY(MemorySegment seg) { return seg.get(F64, SCREEN_Y_OFFSET); }
        public static void screenY(MemorySegment seg, double v) { seg.set(F64, SCREEN_Y_OFFSET, v); }
    }

    /** C struct {@code ot_scene_stats} (size=224, align=8). */
    public static final class OtSceneStats {
        private OtSceneStats() {}
        public static final int SIZE = 224;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long LAST_FRAME_TIME_OFFSET = 8L;
        public static final long AVERAGE_FRAME_TIME_OFFSET = 16L;
        public static final long RENDER_TIME_OFFSET = 24L;
        public static final long STDOUT_WRITE_TIME_OFFSET = 32L;
        public static final long FRAME_COUNT_OFFSET = 40L;
        public static final long CELLS_UPDATED_OFFSET = 48L;
        public static final long AVERAGE_CELLS_UPDATED_OFFSET = 52L;
        public static final long RENDER_TIME_VALID_OFFSET = 56L;
        public static final long STDOUT_WRITE_TIME_VALID_OFFSET = 60L;
        public static final long WORK_FRAME_ID_OFFSET = 64L;
        public static final long CANDIDATE_VISITS_OFFSET = 72L;
        public static final long PAINT_VISITS_OFFSET = 80L;
        public static final long VIEW_PREPARATIONS_OFFSET = 88L;
        public static final long GEOMETRY_READS_OFFSET = 96L;
        public static final long YOGA_SOLVES_OFFSET = 104L;
        public static final long FEEDBACK_OPERATIONS_OFFSET = 112L;
        public static final long VISIBILITY_STEPS_OFFSET = 120L;
        public static final long VIEWPORT_CHILD_REFRESHES_OFFSET = 128L;
        public static final long OVERLAP_TESTS_OFFSET = 136L;
        public static final long MEMBERS_PAINTED_OFFSET = 144L;
        public static final long MEMBER_CELLS_OFFSET = 152L;
        public static final long CELLS_CLEARED_OFFSET = 160L;
        public static final long HIT_CELLS_WRITTEN_OFFSET = 168L;
        public static final long HIT_CELLS_CLEARED_OFFSET = 176L;
        public static final long HIT_CELLS_COMPARED_OFFSET = 184L;
        public static final long ROWS_COMPARED_OFFSET = 192L;
        public static final long ROWS_DIFFED_OFFSET = 200L;
        public static final long FULL_PATH_REASONS_OFFSET = 208L;
        public static final long HOST_REQUESTS_OFFSET = 212L;
        public static final long LAYOUT_ROUNDS_OFFSET = 216L;
        public static final long DAMAGE_ROWS_OFFSET = 220L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static double lastFrameTime(MemorySegment seg) { return seg.get(F64, LAST_FRAME_TIME_OFFSET); }
        public static void lastFrameTime(MemorySegment seg, double v) { seg.set(F64, LAST_FRAME_TIME_OFFSET, v); }
        public static double averageFrameTime(MemorySegment seg) { return seg.get(F64, AVERAGE_FRAME_TIME_OFFSET); }
        public static void averageFrameTime(MemorySegment seg, double v) { seg.set(F64, AVERAGE_FRAME_TIME_OFFSET, v); }
        public static double renderTime(MemorySegment seg) { return seg.get(F64, RENDER_TIME_OFFSET); }
        public static void renderTime(MemorySegment seg, double v) { seg.set(F64, RENDER_TIME_OFFSET, v); }
        public static double stdoutWriteTime(MemorySegment seg) { return seg.get(F64, STDOUT_WRITE_TIME_OFFSET); }
        public static void stdoutWriteTime(MemorySegment seg, double v) { seg.set(F64, STDOUT_WRITE_TIME_OFFSET, v); }
        public static long frameCount(MemorySegment seg) { return seg.get(I64, FRAME_COUNT_OFFSET); }
        public static void frameCount(MemorySegment seg, long v) { seg.set(I64, FRAME_COUNT_OFFSET, v); }
        public static int cellsUpdated(MemorySegment seg) { return seg.get(I32, CELLS_UPDATED_OFFSET); }
        public static void cellsUpdated(MemorySegment seg, int v) { seg.set(I32, CELLS_UPDATED_OFFSET, v); }
        public static int averageCellsUpdated(MemorySegment seg) { return seg.get(I32, AVERAGE_CELLS_UPDATED_OFFSET); }
        public static void averageCellsUpdated(MemorySegment seg, int v) { seg.set(I32, AVERAGE_CELLS_UPDATED_OFFSET, v); }
        public static int renderTimeValid(MemorySegment seg) { return seg.get(I32, RENDER_TIME_VALID_OFFSET); }
        public static void renderTimeValid(MemorySegment seg, int v) { seg.set(I32, RENDER_TIME_VALID_OFFSET, v); }
        public static int stdoutWriteTimeValid(MemorySegment seg) { return seg.get(I32, STDOUT_WRITE_TIME_VALID_OFFSET); }
        public static void stdoutWriteTimeValid(MemorySegment seg, int v) { seg.set(I32, STDOUT_WRITE_TIME_VALID_OFFSET, v); }
        public static long workFrameId(MemorySegment seg) { return seg.get(I64, WORK_FRAME_ID_OFFSET); }
        public static void workFrameId(MemorySegment seg, long v) { seg.set(I64, WORK_FRAME_ID_OFFSET, v); }
        public static long candidateVisits(MemorySegment seg) { return seg.get(I64, CANDIDATE_VISITS_OFFSET); }
        public static void candidateVisits(MemorySegment seg, long v) { seg.set(I64, CANDIDATE_VISITS_OFFSET, v); }
        public static long paintVisits(MemorySegment seg) { return seg.get(I64, PAINT_VISITS_OFFSET); }
        public static void paintVisits(MemorySegment seg, long v) { seg.set(I64, PAINT_VISITS_OFFSET, v); }
        public static long viewPreparations(MemorySegment seg) { return seg.get(I64, VIEW_PREPARATIONS_OFFSET); }
        public static void viewPreparations(MemorySegment seg, long v) { seg.set(I64, VIEW_PREPARATIONS_OFFSET, v); }
        public static long geometryReads(MemorySegment seg) { return seg.get(I64, GEOMETRY_READS_OFFSET); }
        public static void geometryReads(MemorySegment seg, long v) { seg.set(I64, GEOMETRY_READS_OFFSET, v); }
        public static long yogaSolves(MemorySegment seg) { return seg.get(I64, YOGA_SOLVES_OFFSET); }
        public static void yogaSolves(MemorySegment seg, long v) { seg.set(I64, YOGA_SOLVES_OFFSET, v); }
        public static long feedbackOperations(MemorySegment seg) { return seg.get(I64, FEEDBACK_OPERATIONS_OFFSET); }
        public static void feedbackOperations(MemorySegment seg, long v) { seg.set(I64, FEEDBACK_OPERATIONS_OFFSET, v); }
        public static long visibilitySteps(MemorySegment seg) { return seg.get(I64, VISIBILITY_STEPS_OFFSET); }
        public static void visibilitySteps(MemorySegment seg, long v) { seg.set(I64, VISIBILITY_STEPS_OFFSET, v); }
        public static long viewportChildRefreshes(MemorySegment seg) { return seg.get(I64, VIEWPORT_CHILD_REFRESHES_OFFSET); }
        public static void viewportChildRefreshes(MemorySegment seg, long v) { seg.set(I64, VIEWPORT_CHILD_REFRESHES_OFFSET, v); }
        public static long overlapTests(MemorySegment seg) { return seg.get(I64, OVERLAP_TESTS_OFFSET); }
        public static void overlapTests(MemorySegment seg, long v) { seg.set(I64, OVERLAP_TESTS_OFFSET, v); }
        public static long membersPainted(MemorySegment seg) { return seg.get(I64, MEMBERS_PAINTED_OFFSET); }
        public static void membersPainted(MemorySegment seg, long v) { seg.set(I64, MEMBERS_PAINTED_OFFSET, v); }
        public static long memberCells(MemorySegment seg) { return seg.get(I64, MEMBER_CELLS_OFFSET); }
        public static void memberCells(MemorySegment seg, long v) { seg.set(I64, MEMBER_CELLS_OFFSET, v); }
        public static long cellsCleared(MemorySegment seg) { return seg.get(I64, CELLS_CLEARED_OFFSET); }
        public static void cellsCleared(MemorySegment seg, long v) { seg.set(I64, CELLS_CLEARED_OFFSET, v); }
        public static long hitCellsWritten(MemorySegment seg) { return seg.get(I64, HIT_CELLS_WRITTEN_OFFSET); }
        public static void hitCellsWritten(MemorySegment seg, long v) { seg.set(I64, HIT_CELLS_WRITTEN_OFFSET, v); }
        public static long hitCellsCleared(MemorySegment seg) { return seg.get(I64, HIT_CELLS_CLEARED_OFFSET); }
        public static void hitCellsCleared(MemorySegment seg, long v) { seg.set(I64, HIT_CELLS_CLEARED_OFFSET, v); }
        public static long hitCellsCompared(MemorySegment seg) { return seg.get(I64, HIT_CELLS_COMPARED_OFFSET); }
        public static void hitCellsCompared(MemorySegment seg, long v) { seg.set(I64, HIT_CELLS_COMPARED_OFFSET, v); }
        public static long rowsCompared(MemorySegment seg) { return seg.get(I64, ROWS_COMPARED_OFFSET); }
        public static void rowsCompared(MemorySegment seg, long v) { seg.set(I64, ROWS_COMPARED_OFFSET, v); }
        public static long rowsDiffed(MemorySegment seg) { return seg.get(I64, ROWS_DIFFED_OFFSET); }
        public static void rowsDiffed(MemorySegment seg, long v) { seg.set(I64, ROWS_DIFFED_OFFSET, v); }
        public static int fullPathReasons(MemorySegment seg) { return seg.get(I32, FULL_PATH_REASONS_OFFSET); }
        public static void fullPathReasons(MemorySegment seg, int v) { seg.set(I32, FULL_PATH_REASONS_OFFSET, v); }
        public static int hostRequests(MemorySegment seg) { return seg.get(I32, HOST_REQUESTS_OFFSET); }
        public static void hostRequests(MemorySegment seg, int v) { seg.set(I32, HOST_REQUESTS_OFFSET, v); }
        public static int layoutRounds(MemorySegment seg) { return seg.get(I32, LAYOUT_ROUNDS_OFFSET); }
        public static void layoutRounds(MemorySegment seg, int v) { seg.set(I32, LAYOUT_ROUNDS_OFFSET, v); }
        public static int damageRows(MemorySegment seg) { return seg.get(I32, DAMAGE_ROWS_OFFSET); }
        public static void damageRows(MemorySegment seg, int v) { seg.set(I32, DAMAGE_ROWS_OFFSET, v); }
    }

    /** C struct {@code ot_scene_cursor_state} (size=48, align=4). */
    public static final class OtSceneCursorState {
        private OtSceneCursorState() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long VISIBLE_OFFSET = 16L;
        public static final long STYLE_OFFSET = 20L;
        public static final long BLINKING_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;
        public static final long R_OFFSET = 32L;
        public static final long G_OFFSET = 36L;
        public static final long B_OFFSET = 40L;
        public static final long A_OFFSET = 44L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int visible(MemorySegment seg) { return seg.get(I32, VISIBLE_OFFSET); }
        public static void visible(MemorySegment seg, int v) { seg.set(I32, VISIBLE_OFFSET, v); }
        public static int style(MemorySegment seg) { return seg.get(I32, STYLE_OFFSET); }
        public static void style(MemorySegment seg, int v) { seg.set(I32, STYLE_OFFSET, v); }
        public static int blinking(MemorySegment seg) { return seg.get(I32, BLINKING_OFFSET); }
        public static void blinking(MemorySegment seg, int v) { seg.set(I32, BLINKING_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static float r(MemorySegment seg) { return seg.get(F32, R_OFFSET); }
        public static void r(MemorySegment seg, float v) { seg.set(F32, R_OFFSET, v); }
        public static float g(MemorySegment seg) { return seg.get(F32, G_OFFSET); }
        public static void g(MemorySegment seg, float v) { seg.set(F32, G_OFFSET, v); }
        public static float b(MemorySegment seg) { return seg.get(F32, B_OFFSET); }
        public static void b(MemorySegment seg, float v) { seg.set(F32, B_OFFSET, v); }
        public static float a(MemorySegment seg) { return seg.get(F32, A_OFFSET); }
        public static void a(MemorySegment seg, float v) { seg.set(F32, A_OFFSET, v); }
    }

    /** C struct {@code ot_scene_hooks} (size=40, align=8). */
    public static final class OtSceneHooks {
        private OtSceneHooks() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;
        public static final long GENERATION_OFFSET = 16L;
        public static final long INITIAL_WIDTH_OFFSET = 24L;
        public static final long INITIAL_HEIGHT_OFFSET = 32L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static long generation(MemorySegment seg) { return seg.get(I64, GENERATION_OFFSET); }
        public static void generation(MemorySegment seg, long v) { seg.set(I64, GENERATION_OFFSET, v); }
        public static double initialWidth(MemorySegment seg) { return seg.get(F64, INITIAL_WIDTH_OFFSET); }
        public static void initialWidth(MemorySegment seg, double v) { seg.set(F64, INITIAL_WIDTH_OFFSET, v); }
        public static double initialHeight(MemorySegment seg) { return seg.get(F64, INITIAL_HEIGHT_OFFSET); }
        public static void initialHeight(MemorySegment seg, double v) { seg.set(F64, INITIAL_HEIGHT_OFFSET, v); }
    }

    /** C struct {@code ot_scene_frame_options} (size=36, align=4). */
    public static final class OtSceneFrameOptions {
        private OtSceneFrameOptions() {}
        public static final int SIZE = 36;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long BACKGROUND_OFFSET = 8L;
        public static final long USE_MOUSE_OFFSET = 16L;
        public static final long EXCLUDED_HIT_NUM_OFFSET = 20L;
        public static final long MAX_LAYOUT_ROUNDS_OFFSET = 24L;
        public static final long MAX_HOST_REQUESTS_OFFSET = 28L;
        public static final long PRESERVE_UNWRITTEN_OFFSET = 32L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static int useMouse(MemorySegment seg) { return seg.get(I32, USE_MOUSE_OFFSET); }
        public static void useMouse(MemorySegment seg, int v) { seg.set(I32, USE_MOUSE_OFFSET, v); }
        public static int excludedHitNum(MemorySegment seg) { return seg.get(I32, EXCLUDED_HIT_NUM_OFFSET); }
        public static void excludedHitNum(MemorySegment seg, int v) { seg.set(I32, EXCLUDED_HIT_NUM_OFFSET, v); }
        public static int maxLayoutRounds(MemorySegment seg) { return seg.get(I32, MAX_LAYOUT_ROUNDS_OFFSET); }
        public static void maxLayoutRounds(MemorySegment seg, int v) { seg.set(I32, MAX_LAYOUT_ROUNDS_OFFSET, v); }
        public static int maxHostRequests(MemorySegment seg) { return seg.get(I32, MAX_HOST_REQUESTS_OFFSET); }
        public static void maxHostRequests(MemorySegment seg, int v) { seg.set(I32, MAX_HOST_REQUESTS_OFFSET, v); }
        public static int preserveUnwritten(MemorySegment seg) { return seg.get(I32, PRESERVE_UNWRITTEN_OFFSET); }
        public static void preserveUnwritten(MemorySegment seg, int v) { seg.set(I32, PRESERVE_UNWRITTEN_OFFSET, v); }
    }

    /** C struct {@code ot_scene_frame_request} (size=112, align=8). */
    public static final class OtSceneFrameRequest {
        private OtSceneFrameRequest() {}
        public static final int SIZE = 112;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long SESSION_OFFSET = 8L;
        public static final long ROOT_OFFSET = 24L;
        public static final long NODE_OFFSET = 40L;
        public static final long FRAME_ID_OFFSET = 56L;
        public static final long REQUEST_ID_OFFSET = 64L;
        public static final long LAYOUT_EPOCH_OFFSET = 72L;
        public static final long HOOK_GENERATION_OFFSET = 80L;
        public static final long KIND_OFFSET = 88L;
        public static final long NUM_OFFSET = 92L;
        public static final long WIDTH_OFFSET = 96L;
        public static final long HEIGHT_OFFSET = 100L;
        public static final long RESERVED_OFFSET = 104L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static MemorySegment session(MemorySegment seg) { return seg.asSlice(SESSION_OFFSET, 16L); }
        public static MemorySegment root(MemorySegment seg) { return seg.asSlice(ROOT_OFFSET, 16L); }
        public static MemorySegment node(MemorySegment seg) { return seg.asSlice(NODE_OFFSET, 16L); }
        public static long frameId(MemorySegment seg) { return seg.get(I64, FRAME_ID_OFFSET); }
        public static void frameId(MemorySegment seg, long v) { seg.set(I64, FRAME_ID_OFFSET, v); }
        public static long requestId(MemorySegment seg) { return seg.get(I64, REQUEST_ID_OFFSET); }
        public static void requestId(MemorySegment seg, long v) { seg.set(I64, REQUEST_ID_OFFSET, v); }
        public static long layoutEpoch(MemorySegment seg) { return seg.get(I64, LAYOUT_EPOCH_OFFSET); }
        public static void layoutEpoch(MemorySegment seg, long v) { seg.set(I64, LAYOUT_EPOCH_OFFSET, v); }
        public static long hookGeneration(MemorySegment seg) { return seg.get(I64, HOOK_GENERATION_OFFSET); }
        public static void hookGeneration(MemorySegment seg, long v) { seg.set(I64, HOOK_GENERATION_OFFSET, v); }
        public static int kind(MemorySegment seg) { return seg.get(I32, KIND_OFFSET); }
        public static void kind(MemorySegment seg, int v) { seg.set(I32, KIND_OFFSET, v); }
        public static int num(MemorySegment seg) { return seg.get(I32, NUM_OFFSET); }
        public static void num(MemorySegment seg, int v) { seg.set(I32, NUM_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static MemorySegment reserved(MemorySegment seg) { return seg.asSlice(RESERVED_OFFSET, 8L); }
        public static int reservedAt(MemorySegment seg, int i) { return seg.get(I32, RESERVED_OFFSET + (long) i * 4L); }
        public static void reservedAt(MemorySegment seg, int i, int v) { seg.set(I32, RESERVED_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_scene_frame_geometry} (size=112, align=8). */
    public static final class OtSceneFrameGeometry {
        private OtSceneFrameGeometry() {}
        public static final int SIZE = 112;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;
        public static final long PAINT_OFFSET = 16L;
        public static final long PUBLIC_LAYOUT_OFFSET = 64L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment paint(MemorySegment seg) { return seg.asSlice(PAINT_OFFSET, 48L); }
        public static MemorySegment publicLayout(MemorySegment seg) { return seg.asSlice(PUBLIC_LAYOUT_OFFSET, 48L); }
    }

    /** C struct {@code ot_scene_paint_slot} (size=152, align=8). */
    public static final class OtScenePaintSlot {
        private OtScenePaintSlot() {}
        public static final int SIZE = 152;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long NODE_OFFSET = 0L;
        public static final long HOOK_GENERATION_OFFSET = 16L;
        public static final long NUM_OFFSET = 24L;
        public static final long HOOKS_OFFSET = 28L;
        public static final long CLIP_X_OFFSET = 32L;
        public static final long CLIP_Y_OFFSET = 36L;
        public static final long CLIP_WIDTH_OFFSET = 40L;
        public static final long CLIP_HEIGHT_OFFSET = 44L;
        public static final long OPACITY_OFFSET = 48L;
        public static final long FLAGS_OFFSET = 52L;
        public static final long PAINT_OFFSET = 56L;
        public static final long PUBLIC_LAYOUT_OFFSET = 104L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment node(MemorySegment seg) { return seg.asSlice(NODE_OFFSET, 16L); }
        public static long hookGeneration(MemorySegment seg) { return seg.get(I64, HOOK_GENERATION_OFFSET); }
        public static void hookGeneration(MemorySegment seg, long v) { seg.set(I64, HOOK_GENERATION_OFFSET, v); }
        public static int num(MemorySegment seg) { return seg.get(I32, NUM_OFFSET); }
        public static void num(MemorySegment seg, int v) { seg.set(I32, NUM_OFFSET, v); }
        public static int hooks(MemorySegment seg) { return seg.get(I32, HOOKS_OFFSET); }
        public static void hooks(MemorySegment seg, int v) { seg.set(I32, HOOKS_OFFSET, v); }
        public static int clipX(MemorySegment seg) { return seg.get(I32, CLIP_X_OFFSET); }
        public static void clipX(MemorySegment seg, int v) { seg.set(I32, CLIP_X_OFFSET, v); }
        public static int clipY(MemorySegment seg) { return seg.get(I32, CLIP_Y_OFFSET); }
        public static void clipY(MemorySegment seg, int v) { seg.set(I32, CLIP_Y_OFFSET, v); }
        public static int clipWidth(MemorySegment seg) { return seg.get(I32, CLIP_WIDTH_OFFSET); }
        public static void clipWidth(MemorySegment seg, int v) { seg.set(I32, CLIP_WIDTH_OFFSET, v); }
        public static int clipHeight(MemorySegment seg) { return seg.get(I32, CLIP_HEIGHT_OFFSET); }
        public static void clipHeight(MemorySegment seg, int v) { seg.set(I32, CLIP_HEIGHT_OFFSET, v); }
        public static float opacity(MemorySegment seg) { return seg.get(F32, OPACITY_OFFSET); }
        public static void opacity(MemorySegment seg, float v) { seg.set(F32, OPACITY_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static MemorySegment paint(MemorySegment seg) { return seg.asSlice(PAINT_OFFSET, 48L); }
        public static MemorySegment publicLayout(MemorySegment seg) { return seg.asSlice(PUBLIC_LAYOUT_OFFSET, 48L); }
    }

    /** C struct {@code ot_scene_property_update} (size=24, align=8). */
    public static final class OtScenePropertyUpdate {
        private OtScenePropertyUpdate() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long NODE_OFFSET = 0L;
        public static final long FIELDS_OFFSET = 16L;
        public static final long SIZE_BYTES_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment node(MemorySegment seg) { return seg.asSlice(NODE_OFFSET, 16L); }
        public static int fields(MemorySegment seg) { return seg.get(I32, FIELDS_OFFSET); }
        public static void fields(MemorySegment seg, int v) { seg.set(I32, FIELDS_OFFSET, v); }
        public static int sizeBytes(MemorySegment seg) { return seg.get(I32, SIZE_BYTES_OFFSET); }
        public static void sizeBytes(MemorySegment seg, int v) { seg.set(I32, SIZE_BYTES_OFFSET, v); }
    }

    /** C struct {@code ot_scene_style_property} (size=16, align=4). */
    public static final class OtSceneStyleProperty {
        private OtSceneStyleProperty() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long GROUP_OFFSET = 0L;
        public static final long KIND_OFFSET = 1L;
        public static final long EDGE_OFFSET = 2L;
        public static final long UNIT_OFFSET = 3L;
        public static final long FLAGS_OFFSET = 4L;
        public static final long VALUE_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static byte group(MemorySegment seg) { return seg.get(U8, GROUP_OFFSET); }
        public static void group(MemorySegment seg, byte v) { seg.set(U8, GROUP_OFFSET, v); }
        public static byte kind(MemorySegment seg) { return seg.get(U8, KIND_OFFSET); }
        public static void kind(MemorySegment seg, byte v) { seg.set(U8, KIND_OFFSET, v); }
        public static byte edge(MemorySegment seg) { return seg.get(U8, EDGE_OFFSET); }
        public static void edge(MemorySegment seg, byte v) { seg.set(U8, EDGE_OFFSET, v); }
        public static byte unit(MemorySegment seg) { return seg.get(U8, UNIT_OFFSET); }
        public static void unit(MemorySegment seg, byte v) { seg.set(U8, UNIT_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static float value(MemorySegment seg) { return seg.get(F32, VALUE_OFFSET); }
        public static void value(MemorySegment seg, float v) { seg.set(F32, VALUE_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_scene_scroll_bar_options} (size=40, align=4). */
    public static final class OtSceneScrollBarOptions {
        private OtSceneScrollBarOptions() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long POLICY_OFFSET = 0L;
        public static final long PLACEMENT_OFFSET = 4L;
        public static final long THICKNESS_OFFSET = 8L;
        public static final long GAP_OFFSET = 12L;
        public static final long ARROWS_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;
        public static final long TRACK_FOREGROUND_OFFSET = 24L;
        public static final long TRACK_BACKGROUND_OFFSET = 32L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int policy(MemorySegment seg) { return seg.get(I32, POLICY_OFFSET); }
        public static void policy(MemorySegment seg, int v) { seg.set(I32, POLICY_OFFSET, v); }
        public static int placement(MemorySegment seg) { return seg.get(I32, PLACEMENT_OFFSET); }
        public static void placement(MemorySegment seg, int v) { seg.set(I32, PLACEMENT_OFFSET, v); }
        public static int thickness(MemorySegment seg) { return seg.get(I32, THICKNESS_OFFSET); }
        public static void thickness(MemorySegment seg, int v) { seg.set(I32, THICKNESS_OFFSET, v); }
        public static int gap(MemorySegment seg) { return seg.get(I32, GAP_OFFSET); }
        public static void gap(MemorySegment seg, int v) { seg.set(I32, GAP_OFFSET, v); }
        public static int arrows(MemorySegment seg) { return seg.get(I32, ARROWS_OFFSET); }
        public static void arrows(MemorySegment seg, int v) { seg.set(I32, ARROWS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment trackForeground(MemorySegment seg) { return seg.asSlice(TRACK_FOREGROUND_OFFSET, 8L); }
        public static short trackForegroundAt(MemorySegment seg, int i) { return seg.get(U16, TRACK_FOREGROUND_OFFSET + (long) i * 2L); }
        public static void trackForegroundAt(MemorySegment seg, int i, short v) { seg.set(U16, TRACK_FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void trackForeground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, TRACK_FOREGROUND_OFFSET, w0);
            seg.set(U16, TRACK_FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, TRACK_FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, TRACK_FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment trackBackground(MemorySegment seg) { return seg.asSlice(TRACK_BACKGROUND_OFFSET, 8L); }
        public static short trackBackgroundAt(MemorySegment seg, int i) { return seg.get(U16, TRACK_BACKGROUND_OFFSET + (long) i * 2L); }
        public static void trackBackgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, TRACK_BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void trackBackground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, TRACK_BACKGROUND_OFFSET, w0);
            seg.set(U16, TRACK_BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, TRACK_BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, TRACK_BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_scene_scroll_options} (size=144, align=4). */
    public static final class OtSceneScrollOptions {
        private OtSceneScrollOptions() {}
        public static final int SIZE = 144;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long AXES_OFFSET = 8L;
        public static final long FOLLOW_OFFSET = 12L;
        public static final long CULLING_OFFSET = 16L;
        public static final long FILLS_OFFSET = 20L;
        public static final long PADDING_OFFSET = 24L;
        public static final long WRAPPER_BACKGROUND_OFFSET = 40L;
        public static final long VIEWPORT_BACKGROUND_OFFSET = 48L;
        public static final long CONTENT_BACKGROUND_OFFSET = 56L;
        public static final long BARS_OFFSET = 64L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int axes(MemorySegment seg) { return seg.get(I32, AXES_OFFSET); }
        public static void axes(MemorySegment seg, int v) { seg.set(I32, AXES_OFFSET, v); }
        public static int follow(MemorySegment seg) { return seg.get(I32, FOLLOW_OFFSET); }
        public static void follow(MemorySegment seg, int v) { seg.set(I32, FOLLOW_OFFSET, v); }
        public static int culling(MemorySegment seg) { return seg.get(I32, CULLING_OFFSET); }
        public static void culling(MemorySegment seg, int v) { seg.set(I32, CULLING_OFFSET, v); }
        public static int fills(MemorySegment seg) { return seg.get(I32, FILLS_OFFSET); }
        public static void fills(MemorySegment seg, int v) { seg.set(I32, FILLS_OFFSET, v); }
        public static MemorySegment padding(MemorySegment seg) { return seg.asSlice(PADDING_OFFSET, 16L); }
        public static float paddingAt(MemorySegment seg, int i) { return seg.get(F32, PADDING_OFFSET + (long) i * 4L); }
        public static void paddingAt(MemorySegment seg, int i, float v) { seg.set(F32, PADDING_OFFSET + (long) i * 4L, v); }
        public static MemorySegment wrapperBackground(MemorySegment seg) { return seg.asSlice(WRAPPER_BACKGROUND_OFFSET, 8L); }
        public static short wrapperBackgroundAt(MemorySegment seg, int i) { return seg.get(U16, WRAPPER_BACKGROUND_OFFSET + (long) i * 2L); }
        public static void wrapperBackgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, WRAPPER_BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void wrapperBackground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, WRAPPER_BACKGROUND_OFFSET, w0);
            seg.set(U16, WRAPPER_BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, WRAPPER_BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, WRAPPER_BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment viewportBackground(MemorySegment seg) { return seg.asSlice(VIEWPORT_BACKGROUND_OFFSET, 8L); }
        public static short viewportBackgroundAt(MemorySegment seg, int i) { return seg.get(U16, VIEWPORT_BACKGROUND_OFFSET + (long) i * 2L); }
        public static void viewportBackgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, VIEWPORT_BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void viewportBackground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, VIEWPORT_BACKGROUND_OFFSET, w0);
            seg.set(U16, VIEWPORT_BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, VIEWPORT_BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, VIEWPORT_BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment contentBackground(MemorySegment seg) { return seg.asSlice(CONTENT_BACKGROUND_OFFSET, 8L); }
        public static short contentBackgroundAt(MemorySegment seg, int i) { return seg.get(U16, CONTENT_BACKGROUND_OFFSET + (long) i * 2L); }
        public static void contentBackgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, CONTENT_BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void contentBackground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, CONTENT_BACKGROUND_OFFSET, w0);
            seg.set(U16, CONTENT_BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, CONTENT_BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, CONTENT_BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment bars(MemorySegment seg) { return seg.asSlice(BARS_OFFSET, 80L); }
        public static MemorySegment barsAt(MemorySegment seg, int i) { return seg.asSlice(BARS_OFFSET + (long) i * OtSceneScrollBarOptions.SIZE, OtSceneScrollBarOptions.SIZE); }
    }

    /** C struct {@code ot_scene_scroll_bar_state} (size=120, align=8). */
    public static final class OtSceneScrollBarState {
        private OtSceneScrollBarState() {}
        public static final int SIZE = 120;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long VISIBLE_OFFSET = 0L;
        public static final long RESERVED_OFFSET = 4L;
        public static final long TRACK_OFFSET = 8L;
        public static final long START_ARROW_OFFSET = 40L;
        public static final long END_ARROW_OFFSET = 72L;
        public static final long THUMB_START_OFFSET = 104L;
        public static final long THUMB_SIZE_OFFSET = 112L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int visible(MemorySegment seg) { return seg.get(I32, VISIBLE_OFFSET); }
        public static void visible(MemorySegment seg, int v) { seg.set(I32, VISIBLE_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment track(MemorySegment seg) { return seg.asSlice(TRACK_OFFSET, 32L); }
        public static double trackAt(MemorySegment seg, int i) { return seg.get(F64, TRACK_OFFSET + (long) i * 8L); }
        public static void trackAt(MemorySegment seg, int i, double v) { seg.set(F64, TRACK_OFFSET + (long) i * 8L, v); }
        public static MemorySegment startArrow(MemorySegment seg) { return seg.asSlice(START_ARROW_OFFSET, 32L); }
        public static double startArrowAt(MemorySegment seg, int i) { return seg.get(F64, START_ARROW_OFFSET + (long) i * 8L); }
        public static void startArrowAt(MemorySegment seg, int i, double v) { seg.set(F64, START_ARROW_OFFSET + (long) i * 8L, v); }
        public static MemorySegment endArrow(MemorySegment seg) { return seg.asSlice(END_ARROW_OFFSET, 32L); }
        public static double endArrowAt(MemorySegment seg, int i) { return seg.get(F64, END_ARROW_OFFSET + (long) i * 8L); }
        public static void endArrowAt(MemorySegment seg, int i, double v) { seg.set(F64, END_ARROW_OFFSET + (long) i * 8L, v); }
        public static double thumbStart(MemorySegment seg) { return seg.get(F64, THUMB_START_OFFSET); }
        public static void thumbStart(MemorySegment seg, double v) { seg.set(F64, THUMB_START_OFFSET, v); }
        public static double thumbSize(MemorySegment seg) { return seg.get(F64, THUMB_SIZE_OFFSET); }
        public static void thumbSize(MemorySegment seg, double v) { seg.set(F64, THUMB_SIZE_OFFSET, v); }
    }

    /** C struct {@code ot_scene_scroll_state} (size=360, align=8). */
    public static final class OtSceneScrollState {
        private OtSceneScrollState() {}
        public static final int SIZE = 360;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long STUCK_OFFSET = 8L;
        public static final long CHANGES_OFFSET = 12L;
        public static final long GENERATION_OFFSET = 16L;
        public static final long OFFSET_OFFSET = 24L;
        public static final long MAX_OFFSET = 40L;
        public static final long CONTENT_OFFSET = 56L;
        public static final long VIEWPORT_OFFSET = 88L;
        public static final long BARS_OFFSET = 120L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int stuck(MemorySegment seg) { return seg.get(I32, STUCK_OFFSET); }
        public static void stuck(MemorySegment seg, int v) { seg.set(I32, STUCK_OFFSET, v); }
        public static int changes(MemorySegment seg) { return seg.get(I32, CHANGES_OFFSET); }
        public static void changes(MemorySegment seg, int v) { seg.set(I32, CHANGES_OFFSET, v); }
        public static long generation(MemorySegment seg) { return seg.get(I64, GENERATION_OFFSET); }
        public static void generation(MemorySegment seg, long v) { seg.set(I64, GENERATION_OFFSET, v); }
        public static MemorySegment offset(MemorySegment seg) { return seg.asSlice(OFFSET_OFFSET, 16L); }
        public static double offsetAt(MemorySegment seg, int i) { return seg.get(F64, OFFSET_OFFSET + (long) i * 8L); }
        public static void offsetAt(MemorySegment seg, int i, double v) { seg.set(F64, OFFSET_OFFSET + (long) i * 8L, v); }
        public static MemorySegment max(MemorySegment seg) { return seg.asSlice(MAX_OFFSET, 16L); }
        public static double maxAt(MemorySegment seg, int i) { return seg.get(F64, MAX_OFFSET + (long) i * 8L); }
        public static void maxAt(MemorySegment seg, int i, double v) { seg.set(F64, MAX_OFFSET + (long) i * 8L, v); }
        public static MemorySegment content(MemorySegment seg) { return seg.asSlice(CONTENT_OFFSET, 32L); }
        public static double contentAt(MemorySegment seg, int i) { return seg.get(F64, CONTENT_OFFSET + (long) i * 8L); }
        public static void contentAt(MemorySegment seg, int i, double v) { seg.set(F64, CONTENT_OFFSET + (long) i * 8L, v); }
        public static MemorySegment viewport(MemorySegment seg) { return seg.asSlice(VIEWPORT_OFFSET, 32L); }
        public static double viewportAt(MemorySegment seg, int i) { return seg.get(F64, VIEWPORT_OFFSET + (long) i * 8L); }
        public static void viewportAt(MemorySegment seg, int i, double v) { seg.set(F64, VIEWPORT_OFFSET + (long) i * 8L, v); }
        public static MemorySegment bars(MemorySegment seg) { return seg.asSlice(BARS_OFFSET, 240L); }
        public static MemorySegment barsAt(MemorySegment seg, int i) { return seg.asSlice(BARS_OFFSET + (long) i * OtSceneScrollBarState.SIZE, OtSceneScrollBarState.SIZE); }
    }

    /** C struct {@code ot_session_options} (size=32, align=8). */
    public static final class OtSessionOptions {
        private OtSessionOptions() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long CHUNK_SIZE_OFFSET = 8L;
        public static final long SPAN_CAPACITY_OFFSET = 12L;
        public static final long MAX_BYTES_OFFSET = 16L;
        public static final long CONTROL_CAPACITY_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int chunkSize(MemorySegment seg) { return seg.get(I32, CHUNK_SIZE_OFFSET); }
        public static void chunkSize(MemorySegment seg, int v) { seg.set(I32, CHUNK_SIZE_OFFSET, v); }
        public static int spanCapacity(MemorySegment seg) { return seg.get(I32, SPAN_CAPACITY_OFFSET); }
        public static void spanCapacity(MemorySegment seg, int v) { seg.set(I32, SPAN_CAPACITY_OFFSET, v); }
        public static long maxBytes(MemorySegment seg) { return seg.get(I64, MAX_BYTES_OFFSET); }
        public static void maxBytes(MemorySegment seg, long v) { seg.set(I64, MAX_BYTES_OFFSET, v); }
        public static int controlCapacity(MemorySegment seg) { return seg.get(I32, CONTROL_CAPACITY_OFFSET); }
        public static void controlCapacity(MemorySegment seg, int v) { seg.set(I32, CONTROL_CAPACITY_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_output_ticket} (size=32, align=8). */
    public static final class OtOutputTicket {
        private OtOutputTicket() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long SESSION_OFFSET = 0L;
        public static final long REQUEST_ID_OFFSET = 16L;
        public static final long BYTE_COUNT_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment session(MemorySegment seg) { return seg.asSlice(SESSION_OFFSET, 16L); }
        public static long requestId(MemorySegment seg) { return seg.get(I64, REQUEST_ID_OFFSET); }
        public static void requestId(MemorySegment seg, long v) { seg.set(I64, REQUEST_ID_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_session_renderer_options} (size=24, align=4). */
    public static final class OtSessionRendererOptions {
        private OtSessionRendererOptions() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long WIDTH_OFFSET = 8L;
        public static final long HEIGHT_OFFSET = 12L;
        public static final long REMOTE_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int remote(MemorySegment seg) { return seg.get(I32, REMOTE_OFFSET); }
        public static void remote(MemorySegment seg, int v) { seg.set(I32, REMOTE_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_session_renderer_env_options} (size=32, align=4). */
    public static final class OtSessionRendererEnvOptions {
        private OtSessionRendererEnvOptions() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long WIDTH_OFFSET = 8L;
        public static final long HEIGHT_OFFSET = 12L;
        public static final long REMOTE_MODE_OFFSET = 16L;
        public static final long ENTRY_COUNT_OFFSET = 20L;
        public static final long BYTE_COUNT_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int remoteMode(MemorySegment seg) { return seg.get(I32, REMOTE_MODE_OFFSET); }
        public static void remoteMode(MemorySegment seg, int v) { seg.set(I32, REMOTE_MODE_OFFSET, v); }
        public static int entryCount(MemorySegment seg) { return seg.get(I32, ENTRY_COUNT_OFFSET); }
        public static void entryCount(MemorySegment seg, int v) { seg.set(I32, ENTRY_COUNT_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_split_snapshot} (size=24, align=8). */
    public static final class OtSplitSnapshot {
        private OtSplitSnapshot() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long BUFFER_OFFSET = 0L;
        public static final long ROW_COLUMNS_OFFSET = 16L;
        public static final long FLAGS_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment buffer(MemorySegment seg) { return seg.asSlice(BUFFER_OFFSET, 16L); }
        public static int rowColumns(MemorySegment seg) { return seg.get(I32, ROW_COLUMNS_OFFSET); }
        public static void rowColumns(MemorySegment seg, int v) { seg.set(I32, ROW_COLUMNS_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
    }

    /** C struct {@code ot_split_control} (size=36, align=4). */
    public static final class OtSplitControl {
        private OtSplitControl() {}
        public static final int SIZE = 36;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long COMMAND_OFFSET = 8L;
        public static final long ARGUMENTS_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int command(MemorySegment seg) { return seg.get(I32, COMMAND_OFFSET); }
        public static void command(MemorySegment seg, int v) { seg.set(I32, COMMAND_OFFSET, v); }
        public static MemorySegment arguments(MemorySegment seg) { return seg.asSlice(ARGUMENTS_OFFSET, 24L); }
        public static int argumentsAt(MemorySegment seg, int i) { return seg.get(I32, ARGUMENTS_OFFSET + (long) i * 4L); }
        public static void argumentsAt(MemorySegment seg, int i, int v) { seg.set(I32, ARGUMENTS_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_session_renderer_state} (size=40, align=8). */
    public static final class OtSessionRendererState {
        private OtSessionRendererState() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long WIDTH_OFFSET = 8L;
        public static final long HEIGHT_OFFSET = 12L;
        public static final long FRAME_COUNT_OFFSET = 16L;
        public static final long FRAME_PENDING_OFFSET = 24L;
        public static final long IMAGE_UPLOADS_PENDING_OFFSET = 28L;
        public static final long DROPPED_FRAMES_OFFSET = 32L;
        public static final long DROPPED_FRAME_BYTES_OFFSET = 36L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static long frameCount(MemorySegment seg) { return seg.get(I64, FRAME_COUNT_OFFSET); }
        public static void frameCount(MemorySegment seg, long v) { seg.set(I64, FRAME_COUNT_OFFSET, v); }
        public static int framePending(MemorySegment seg) { return seg.get(I32, FRAME_PENDING_OFFSET); }
        public static void framePending(MemorySegment seg, int v) { seg.set(I32, FRAME_PENDING_OFFSET, v); }
        public static int imageUploadsPending(MemorySegment seg) { return seg.get(I32, IMAGE_UPLOADS_PENDING_OFFSET); }
        public static void imageUploadsPending(MemorySegment seg, int v) { seg.set(I32, IMAGE_UPLOADS_PENDING_OFFSET, v); }
        public static int droppedFrames(MemorySegment seg) { return seg.get(I32, DROPPED_FRAMES_OFFSET); }
        public static void droppedFrames(MemorySegment seg, int v) { seg.set(I32, DROPPED_FRAMES_OFFSET, v); }
        public static int droppedFrameBytes(MemorySegment seg) { return seg.get(I32, DROPPED_FRAME_BYTES_OFFSET); }
        public static void droppedFrameBytes(MemorySegment seg, int v) { seg.set(I32, DROPPED_FRAME_BYTES_OFFSET, v); }
    }

    /** C struct {@code ot_buffer_options} (size=24, align=4). */
    public static final class OtBufferOptions {
        private OtBufferOptions() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long WIDTH_OFFSET = 8L;
        public static final long HEIGHT_OFFSET = 12L;
        public static final long WIDTH_METHOD_OFFSET = 16L;
        public static final long FLAGS_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int widthMethod(MemorySegment seg) { return seg.get(I32, WIDTH_METHOD_OFFSET); }
        public static void widthMethod(MemorySegment seg, int v) { seg.set(I32, WIDTH_METHOD_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
    }

    /** C struct {@code ot_unicode_char} (size=8, align=4). */
    public static final class OtUnicodeChar {
        private OtUnicodeChar() {}
        public static final int SIZE = 8;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long WIDTH_OFFSET = 0L;
        public static final long CHARACTER_OFFSET = 4L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int character(MemorySegment seg) { return seg.get(I32, CHARACTER_OFFSET); }
        public static void character(MemorySegment seg, int v) { seg.set(I32, CHARACTER_OFFSET, v); }
    }

    /** C struct {@code ot_embedded_terminal_options} (size=24, align=4). */
    public static final class OtEmbeddedTerminalOptions {
        private OtEmbeddedTerminalOptions() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long COLS_OFFSET = 8L;
        public static final long ROWS_OFFSET = 12L;
        public static final long MAX_SCROLLBACK_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int cols(MemorySegment seg) { return seg.get(I32, COLS_OFFSET); }
        public static void cols(MemorySegment seg, int v) { seg.set(I32, COLS_OFFSET, v); }
        public static int rows(MemorySegment seg) { return seg.get(I32, ROWS_OFFSET); }
        public static void rows(MemorySegment seg, int v) { seg.set(I32, ROWS_OFFSET, v); }
        public static int maxScrollback(MemorySegment seg) { return seg.get(I32, MAX_SCROLLBACK_OFFSET); }
        public static void maxScrollback(MemorySegment seg, int v) { seg.set(I32, MAX_SCROLLBACK_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_embedded_terminal_cursor} (size=56, align=4). */
    public static final class OtEmbeddedTerminalCursor {
        private OtEmbeddedTerminalCursor() {}
        public static final int SIZE = 56;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long HAS_VALUE_OFFSET = 16L;
        public static final long VISIBLE_OFFSET = 20L;
        public static final long BLINKING_OFFSET = 24L;
        public static final long WIDE_TAIL_OFFSET = 28L;
        public static final long STYLE_OFFSET = 32L;
        public static final long COLOR_HAS_VALUE_OFFSET = 36L;
        public static final long COLOR_R_OFFSET = 40L;
        public static final long COLOR_G_OFFSET = 44L;
        public static final long COLOR_B_OFFSET = 48L;
        public static final long RESERVED_OFFSET = 52L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int hasValue(MemorySegment seg) { return seg.get(I32, HAS_VALUE_OFFSET); }
        public static void hasValue(MemorySegment seg, int v) { seg.set(I32, HAS_VALUE_OFFSET, v); }
        public static int visible(MemorySegment seg) { return seg.get(I32, VISIBLE_OFFSET); }
        public static void visible(MemorySegment seg, int v) { seg.set(I32, VISIBLE_OFFSET, v); }
        public static int blinking(MemorySegment seg) { return seg.get(I32, BLINKING_OFFSET); }
        public static void blinking(MemorySegment seg, int v) { seg.set(I32, BLINKING_OFFSET, v); }
        public static int wideTail(MemorySegment seg) { return seg.get(I32, WIDE_TAIL_OFFSET); }
        public static void wideTail(MemorySegment seg, int v) { seg.set(I32, WIDE_TAIL_OFFSET, v); }
        public static int style(MemorySegment seg) { return seg.get(I32, STYLE_OFFSET); }
        public static void style(MemorySegment seg, int v) { seg.set(I32, STYLE_OFFSET, v); }
        public static int colorHasValue(MemorySegment seg) { return seg.get(I32, COLOR_HAS_VALUE_OFFSET); }
        public static void colorHasValue(MemorySegment seg, int v) { seg.set(I32, COLOR_HAS_VALUE_OFFSET, v); }
        public static int colorR(MemorySegment seg) { return seg.get(I32, COLOR_R_OFFSET); }
        public static void colorR(MemorySegment seg, int v) { seg.set(I32, COLOR_R_OFFSET, v); }
        public static int colorG(MemorySegment seg) { return seg.get(I32, COLOR_G_OFFSET); }
        public static void colorG(MemorySegment seg, int v) { seg.set(I32, COLOR_G_OFFSET, v); }
        public static int colorB(MemorySegment seg) { return seg.get(I32, COLOR_B_OFFSET); }
        public static void colorB(MemorySegment seg, int v) { seg.set(I32, COLOR_B_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_embedded_terminal_scrollbar} (size=24, align=4). */
    public static final class OtEmbeddedTerminalScrollbar {
        private OtEmbeddedTerminalScrollbar() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long OFFSET_OFFSET = 8L;
        public static final long TOTAL_OFFSET = 12L;
        public static final long VISIBLE_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int offset(MemorySegment seg) { return seg.get(I32, OFFSET_OFFSET); }
        public static void offset(MemorySegment seg, int v) { seg.set(I32, OFFSET_OFFSET, v); }
        public static int total(MemorySegment seg) { return seg.get(I32, TOTAL_OFFSET); }
        public static void total(MemorySegment seg, int v) { seg.set(I32, TOTAL_OFFSET, v); }
        public static int visible(MemorySegment seg) { return seg.get(I32, VISIBLE_OFFSET); }
        public static void visible(MemorySegment seg, int v) { seg.set(I32, VISIBLE_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_embedded_terminal_key} (size=32, align=4). */
    public static final class OtEmbeddedTerminalKey {
        private OtEmbeddedTerminalKey() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long ACTION_OFFSET = 8L;
        public static final long COMPOSING_OFFSET = 12L;
        public static final long MODS_OFFSET = 16L;
        public static final long CONSUMED_MODS_OFFSET = 20L;
        public static final long UNSHIFTED_CODEPOINT_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int action(MemorySegment seg) { return seg.get(I32, ACTION_OFFSET); }
        public static void action(MemorySegment seg, int v) { seg.set(I32, ACTION_OFFSET, v); }
        public static int composing(MemorySegment seg) { return seg.get(I32, COMPOSING_OFFSET); }
        public static void composing(MemorySegment seg, int v) { seg.set(I32, COMPOSING_OFFSET, v); }
        public static int mods(MemorySegment seg) { return seg.get(I32, MODS_OFFSET); }
        public static void mods(MemorySegment seg, int v) { seg.set(I32, MODS_OFFSET, v); }
        public static int consumedMods(MemorySegment seg) { return seg.get(I32, CONSUMED_MODS_OFFSET); }
        public static void consumedMods(MemorySegment seg, int v) { seg.set(I32, CONSUMED_MODS_OFFSET, v); }
        public static int unshiftedCodepoint(MemorySegment seg) { return seg.get(I32, UNSHIFTED_CODEPOINT_OFFSET); }
        public static void unshiftedCodepoint(MemorySegment seg, int v) { seg.set(I32, UNSHIFTED_CODEPOINT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_embedded_terminal_mouse} (size=32, align=4). */
    public static final class OtEmbeddedTerminalMouse {
        private OtEmbeddedTerminalMouse() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long ACTION_OFFSET = 8L;
        public static final long BUTTON_OFFSET = 12L;
        public static final long MODS_OFFSET = 16L;
        public static final long ANY_BUTTON_PRESSED_OFFSET = 20L;
        public static final long X_OFFSET = 24L;
        public static final long Y_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int action(MemorySegment seg) { return seg.get(I32, ACTION_OFFSET); }
        public static void action(MemorySegment seg, int v) { seg.set(I32, ACTION_OFFSET, v); }
        public static int button(MemorySegment seg) { return seg.get(I32, BUTTON_OFFSET); }
        public static void button(MemorySegment seg, int v) { seg.set(I32, BUTTON_OFFSET, v); }
        public static int mods(MemorySegment seg) { return seg.get(I32, MODS_OFFSET); }
        public static void mods(MemorySegment seg, int v) { seg.set(I32, MODS_OFFSET, v); }
        public static int anyButtonPressed(MemorySegment seg) { return seg.get(I32, ANY_BUTTON_PRESSED_OFFSET); }
        public static void anyButtonPressed(MemorySegment seg, int v) { seg.set(I32, ANY_BUTTON_PRESSED_OFFSET, v); }
        public static float x(MemorySegment seg) { return seg.get(F32, X_OFFSET); }
        public static void x(MemorySegment seg, float v) { seg.set(F32, X_OFFSET, v); }
        public static float y(MemorySegment seg) { return seg.get(F32, Y_OFFSET); }
        public static void y(MemorySegment seg, float v) { seg.set(F32, Y_OFFSET, v); }
    }

    /** C struct {@code ot_edit_buffer_options} (size=16, align=4). */
    public static final class OtEditBufferOptions {
        private OtEditBufferOptions() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long WIDTH_METHOD_OFFSET = 8L;
        public static final long FLAGS_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int widthMethod(MemorySegment seg) { return seg.get(I32, WIDTH_METHOD_OFFSET); }
        public static void widthMethod(MemorySegment seg, int v) { seg.set(I32, WIDTH_METHOD_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
    }

    /** C struct {@code ot_edit_buffer_info} (size=48, align=8). */
    public static final class OtEditBufferInfo {
        private OtEditBufferInfo() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long CONTENT_EPOCH_OFFSET = 8L;
        public static final long BYTE_COUNT_OFFSET = 16L;
        public static final long LINE_COUNT_OFFSET = 20L;
        public static final long CURSOR_ROW_OFFSET = 24L;
        public static final long CURSOR_COL_OFFSET = 28L;
        public static final long CURSOR_OFFSET_OFFSET = 32L;
        public static final long CAN_UNDO_OFFSET = 36L;
        public static final long CAN_REDO_OFFSET = 40L;
        public static final long TAB_WIDTH_OFFSET = 44L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static long contentEpoch(MemorySegment seg) { return seg.get(I64, CONTENT_EPOCH_OFFSET); }
        public static void contentEpoch(MemorySegment seg, long v) { seg.set(I64, CONTENT_EPOCH_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int lineCount(MemorySegment seg) { return seg.get(I32, LINE_COUNT_OFFSET); }
        public static void lineCount(MemorySegment seg, int v) { seg.set(I32, LINE_COUNT_OFFSET, v); }
        public static int cursorRow(MemorySegment seg) { return seg.get(I32, CURSOR_ROW_OFFSET); }
        public static void cursorRow(MemorySegment seg, int v) { seg.set(I32, CURSOR_ROW_OFFSET, v); }
        public static int cursorCol(MemorySegment seg) { return seg.get(I32, CURSOR_COL_OFFSET); }
        public static void cursorCol(MemorySegment seg, int v) { seg.set(I32, CURSOR_COL_OFFSET, v); }
        public static int cursorOffset(MemorySegment seg) { return seg.get(I32, CURSOR_OFFSET_OFFSET); }
        public static void cursorOffset(MemorySegment seg, int v) { seg.set(I32, CURSOR_OFFSET_OFFSET, v); }
        public static int canUndo(MemorySegment seg) { return seg.get(I32, CAN_UNDO_OFFSET); }
        public static void canUndo(MemorySegment seg, int v) { seg.set(I32, CAN_UNDO_OFFSET, v); }
        public static int canRedo(MemorySegment seg) { return seg.get(I32, CAN_REDO_OFFSET); }
        public static void canRedo(MemorySegment seg, int v) { seg.set(I32, CAN_REDO_OFFSET, v); }
        public static int tabWidth(MemorySegment seg) { return seg.get(I32, TAB_WIDTH_OFFSET); }
        public static void tabWidth(MemorySegment seg, int v) { seg.set(I32, TAB_WIDTH_OFFSET, v); }
    }

    /** C struct {@code ot_scene_editor_options} (size=40, align=4). */
    public static final class OtSceneEditorOptions {
        private OtSceneEditorOptions() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long SHOW_CURSOR_OFFSET = 8L;
        public static final long STYLE_OFFSET = 12L;
        public static final long BLINKING_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;
        public static final long COLOR_OFFSET = 24L;
        public static final long MOUSE_POINTER_OFFSET = 32L;
        public static final long RESERVED2_OFFSET = 36L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int showCursor(MemorySegment seg) { return seg.get(I32, SHOW_CURSOR_OFFSET); }
        public static void showCursor(MemorySegment seg, int v) { seg.set(I32, SHOW_CURSOR_OFFSET, v); }
        public static int style(MemorySegment seg) { return seg.get(I32, STYLE_OFFSET); }
        public static void style(MemorySegment seg, int v) { seg.set(I32, STYLE_OFFSET, v); }
        public static int blinking(MemorySegment seg) { return seg.get(I32, BLINKING_OFFSET); }
        public static void blinking(MemorySegment seg, int v) { seg.set(I32, BLINKING_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment color(MemorySegment seg) { return seg.asSlice(COLOR_OFFSET, 8L); }
        public static short colorAt(MemorySegment seg, int i) { return seg.get(U16, COLOR_OFFSET + (long) i * 2L); }
        public static void colorAt(MemorySegment seg, int i, short v) { seg.set(U16, COLOR_OFFSET + (long) i * 2L, v); }
        public static void color(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, COLOR_OFFSET, w0);
            seg.set(U16, COLOR_OFFSET + 2L, w1);
            seg.set(U16, COLOR_OFFSET + 4L, w2);
            seg.set(U16, COLOR_OFFSET + 6L, w3);
        }
        public static int mousePointer(MemorySegment seg) { return seg.get(I32, MOUSE_POINTER_OFFSET); }
        public static void mousePointer(MemorySegment seg, int v) { seg.set(I32, MOUSE_POINTER_OFFSET, v); }
        public static int reserved2(MemorySegment seg) { return seg.get(I32, RESERVED2_OFFSET); }
        public static void reserved2(MemorySegment seg, int v) { seg.set(I32, RESERVED2_OFFSET, v); }
    }

    /** C struct {@code ot_edit_position} (size=24, align=4). */
    public static final class OtEditPosition {
        private OtEditPosition() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long VALID_OFFSET = 8L;
        public static final long ROW_OFFSET = 12L;
        public static final long COL_OFFSET = 16L;
        public static final long OFFSET_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int valid(MemorySegment seg) { return seg.get(I32, VALID_OFFSET); }
        public static void valid(MemorySegment seg, int v) { seg.set(I32, VALID_OFFSET, v); }
        public static int row(MemorySegment seg) { return seg.get(I32, ROW_OFFSET); }
        public static void row(MemorySegment seg, int v) { seg.set(I32, ROW_OFFSET, v); }
        public static int col(MemorySegment seg) { return seg.get(I32, COL_OFFSET); }
        public static void col(MemorySegment seg, int v) { seg.set(I32, COL_OFFSET, v); }
        public static int offset(MemorySegment seg) { return seg.get(I32, OFFSET_OFFSET); }
        public static void offset(MemorySegment seg, int v) { seg.set(I32, OFFSET_OFFSET, v); }
    }

    /** C struct {@code ot_editor_style} (size=32, align=4). */
    public static final class OtEditorStyle {
        private OtEditorStyle() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long ATTRIBUTES_OFFSET = 12L;
        public static final long FOREGROUND_OFFSET = 16L;
        public static final long BACKGROUND_OFFSET = 24L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_edit_highlight} (size=20, align=4). */
    public static final class OtEditHighlight {
        private OtEditHighlight() {}
        public static final int SIZE = 20;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long START_OFFSET = 0L;
        public static final long END_OFFSET = 4L;
        public static final long STYLE_ID_OFFSET = 8L;
        public static final long PRIORITY_OFFSET = 12L;
        public static final long REF_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int start(MemorySegment seg) { return seg.get(I32, START_OFFSET); }
        public static void start(MemorySegment seg, int v) { seg.set(I32, START_OFFSET, v); }
        public static int end(MemorySegment seg) { return seg.get(I32, END_OFFSET); }
        public static void end(MemorySegment seg, int v) { seg.set(I32, END_OFFSET, v); }
        public static int styleId(MemorySegment seg) { return seg.get(I32, STYLE_ID_OFFSET); }
        public static void styleId(MemorySegment seg, int v) { seg.set(I32, STYLE_ID_OFFSET, v); }
        public static int priority(MemorySegment seg) { return seg.get(I32, PRIORITY_OFFSET); }
        public static void priority(MemorySegment seg, int v) { seg.set(I32, PRIORITY_OFFSET, v); }
        public static int ref(MemorySegment seg) { return seg.get(I32, REF_OFFSET); }
        public static void ref(MemorySegment seg, int v) { seg.set(I32, REF_OFFSET, v); }
    }

    /** C struct {@code ot_highlight_run} (size=12, align=4). */
    public static final class OtHighlightRun {
        private OtHighlightRun() {}
        public static final int SIZE = 12;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long START_BYTE_OFFSET = 0L;
        public static final long END_BYTE_OFFSET = 4L;
        public static final long GROUP_SET_OFFSET = 8L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int startByte(MemorySegment seg) { return seg.get(I32, START_BYTE_OFFSET); }
        public static void startByte(MemorySegment seg, int v) { seg.set(I32, START_BYTE_OFFSET, v); }
        public static int endByte(MemorySegment seg) { return seg.get(I32, END_BYTE_OFFSET); }
        public static void endByte(MemorySegment seg, int v) { seg.set(I32, END_BYTE_OFFSET, v); }
        public static int groupSet(MemorySegment seg) { return seg.get(I32, GROUP_SET_OFFSET); }
        public static void groupSet(MemorySegment seg, int v) { seg.set(I32, GROUP_SET_OFFSET, v); }
    }

    /** C struct {@code ot_edit_mark} (size=76, align=4). */
    public static final class OtEditMark {
        private OtEditMark() {}
        public static final int SIZE = 76;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long ID_OFFSET = 8L;
        public static final long KIND_OFFSET = 12L;
        public static final long FLAGS_OFFSET = 16L;
        public static final long STYLE_OFFSET = 20L;
        public static final long VALUE_OFFSET = 24L;
        public static final long PRIORITY_OFFSET = 56L;
        public static final long START_OFFSET = 60L;
        public static final long END_OFFSET = 64L;
        public static final long START_BYTE_OFFSET = 68L;
        public static final long END_BYTE_OFFSET = 72L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int id(MemorySegment seg) { return seg.get(I32, ID_OFFSET); }
        public static void id(MemorySegment seg, int v) { seg.set(I32, ID_OFFSET, v); }
        public static int kind(MemorySegment seg) { return seg.get(I32, KIND_OFFSET); }
        public static void kind(MemorySegment seg, int v) { seg.set(I32, KIND_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int style(MemorySegment seg) { return seg.get(I32, STYLE_OFFSET); }
        public static void style(MemorySegment seg, int v) { seg.set(I32, STYLE_OFFSET, v); }
        public static MemorySegment value(MemorySegment seg) { return seg.asSlice(VALUE_OFFSET, 32L); }
        public static int priority(MemorySegment seg) { return seg.get(I32, PRIORITY_OFFSET); }
        public static void priority(MemorySegment seg, int v) { seg.set(I32, PRIORITY_OFFSET, v); }
        public static int start(MemorySegment seg) { return seg.get(I32, START_OFFSET); }
        public static void start(MemorySegment seg, int v) { seg.set(I32, START_OFFSET, v); }
        public static int end(MemorySegment seg) { return seg.get(I32, END_OFFSET); }
        public static void end(MemorySegment seg, int v) { seg.set(I32, END_OFFSET, v); }
        public static int startByte(MemorySegment seg) { return seg.get(I32, START_BYTE_OFFSET); }
        public static void startByte(MemorySegment seg, int v) { seg.set(I32, START_BYTE_OFFSET, v); }
        public static int endByte(MemorySegment seg) { return seg.get(I32, END_BYTE_OFFSET); }
        public static void endByte(MemorySegment seg, int v) { seg.set(I32, END_BYTE_OFFSET, v); }
    }

    /** C struct {@code ot_markdown_options} (size=296, align=8). */
    public static final class OtMarkdownOptions {
        private OtMarkdownOptions() {}
        public static final int SIZE = 296;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long SOURCE_BYTE_LIMIT_OFFSET = 12L;
        public static final long SYNTAX_STYLE_OFFSET = 16L;
        public static final long HOOK_FILTER_BYTE_COUNT_OFFSET = 32L;
        public static final long RESERVED_OFFSET = 36L;
        public static final long HOOK_FILTER_OFFSET = 40L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int sourceByteLimit(MemorySegment seg) { return seg.get(I32, SOURCE_BYTE_LIMIT_OFFSET); }
        public static void sourceByteLimit(MemorySegment seg, int v) { seg.set(I32, SOURCE_BYTE_LIMIT_OFFSET, v); }
        public static MemorySegment syntaxStyle(MemorySegment seg) { return seg.asSlice(SYNTAX_STYLE_OFFSET, 16L); }
        public static int hookFilterByteCount(MemorySegment seg) { return seg.get(I32, HOOK_FILTER_BYTE_COUNT_OFFSET); }
        public static void hookFilterByteCount(MemorySegment seg, int v) { seg.set(I32, HOOK_FILTER_BYTE_COUNT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment hookFilter(MemorySegment seg) { return seg.asSlice(HOOK_FILTER_OFFSET, 256L); }
        public static byte hookFilterAt(MemorySegment seg, int i) { return seg.get(U8, HOOK_FILTER_OFFSET + i); }
        public static void hookFilterAt(MemorySegment seg, int i, byte v) { seg.set(U8, HOOK_FILTER_OFFSET + i, v); }
    }

    /** C struct {@code ot_markdown_result} (size=12, align=4). */
    public static final class OtMarkdownResult {
        private OtMarkdownResult() {}
        public static final int SIZE = 12;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long CHANGED_BLOCK_COUNT_OFFSET = 0L;
        public static final long COMMITTED_TOP_LEVEL_COUNT_OFFSET = 4L;
        public static final long REMOVED_FROM_INDEX_OFFSET = 8L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int changedBlockCount(MemorySegment seg) { return seg.get(I32, CHANGED_BLOCK_COUNT_OFFSET); }
        public static void changedBlockCount(MemorySegment seg, int v) { seg.set(I32, CHANGED_BLOCK_COUNT_OFFSET, v); }
        public static int committedTopLevelCount(MemorySegment seg) { return seg.get(I32, COMMITTED_TOP_LEVEL_COUNT_OFFSET); }
        public static void committedTopLevelCount(MemorySegment seg, int v) { seg.set(I32, COMMITTED_TOP_LEVEL_COUNT_OFFSET, v); }
        public static int removedFromIndex(MemorySegment seg) { return seg.get(I32, REMOVED_FROM_INDEX_OFFSET); }
        public static void removedFromIndex(MemorySegment seg, int v) { seg.set(I32, REMOVED_FROM_INDEX_OFFSET, v); }
    }

    /** C struct {@code ot_markdown_block} (size=32, align=4). */
    public static final class OtMarkdownBlock {
        private OtMarkdownBlock() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long INDEX_OFFSET = 0L;
        public static final long PARENT_INDEX_OFFSET = 4L;
        public static final long KIND_OFFSET = 8L;
        public static final long FLAGS_OFFSET = 10L;
        public static final long SOURCE_START_BYTE_OFFSET = 12L;
        public static final long SOURCE_END_BYTE_OFFSET = 16L;
        public static final long INFO_START_BYTE_OFFSET = 20L;
        public static final long INFO_END_BYTE_OFFSET = 24L;
        public static final long NUMBER_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int index(MemorySegment seg) { return seg.get(I32, INDEX_OFFSET); }
        public static void index(MemorySegment seg, int v) { seg.set(I32, INDEX_OFFSET, v); }
        public static int parentIndex(MemorySegment seg) { return seg.get(I32, PARENT_INDEX_OFFSET); }
        public static void parentIndex(MemorySegment seg, int v) { seg.set(I32, PARENT_INDEX_OFFSET, v); }
        public static short kind(MemorySegment seg) { return seg.get(U16, KIND_OFFSET); }
        public static void kind(MemorySegment seg, short v) { seg.set(U16, KIND_OFFSET, v); }
        public static short flags(MemorySegment seg) { return seg.get(U16, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, short v) { seg.set(U16, FLAGS_OFFSET, v); }
        public static int sourceStartByte(MemorySegment seg) { return seg.get(I32, SOURCE_START_BYTE_OFFSET); }
        public static void sourceStartByte(MemorySegment seg, int v) { seg.set(I32, SOURCE_START_BYTE_OFFSET, v); }
        public static int sourceEndByte(MemorySegment seg) { return seg.get(I32, SOURCE_END_BYTE_OFFSET); }
        public static void sourceEndByte(MemorySegment seg, int v) { seg.set(I32, SOURCE_END_BYTE_OFFSET, v); }
        public static int infoStartByte(MemorySegment seg) { return seg.get(I32, INFO_START_BYTE_OFFSET); }
        public static void infoStartByte(MemorySegment seg, int v) { seg.set(I32, INFO_START_BYTE_OFFSET, v); }
        public static int infoEndByte(MemorySegment seg) { return seg.get(I32, INFO_END_BYTE_OFFSET); }
        public static void infoEndByte(MemorySegment seg, int v) { seg.set(I32, INFO_END_BYTE_OFFSET, v); }
        public static int number(MemorySegment seg) { return seg.get(I32, NUMBER_OFFSET); }
        public static void number(MemorySegment seg, int v) { seg.set(I32, NUMBER_OFFSET, v); }
    }

    /** C struct {@code ot_editor_viewport} (size=24, align=4). */
    public static final class OtEditorViewport {
        private OtEditorViewport() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long WIDTH_OFFSET = 16L;
        public static final long HEIGHT_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
    }

    /** C struct {@code ot_editor_selection} (size=72, align=4). */
    public static final class OtEditorSelection {
        private OtEditorSelection() {}
        public static final int SIZE = 72;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long OPERATION_OFFSET = 8L;
        public static final long BEHAVIOR_OFFSET = 12L;
        public static final long START_OFFSET = 16L;
        public static final long END_OFFSET = 20L;
        public static final long ANCHOR_X_OFFSET = 24L;
        public static final long ANCHOR_Y_OFFSET = 28L;
        public static final long FOCUS_X_OFFSET = 32L;
        public static final long FOCUS_Y_OFFSET = 36L;
        public static final long UPDATE_CURSOR_OFFSET = 40L;
        public static final long FOLLOW_CURSOR_OFFSET = 44L;
        public static final long FLAGS_OFFSET = 48L;
        public static final long RESERVED_OFFSET = 52L;
        public static final long FOREGROUND_OFFSET = 56L;
        public static final long BACKGROUND_OFFSET = 64L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int operation(MemorySegment seg) { return seg.get(I32, OPERATION_OFFSET); }
        public static void operation(MemorySegment seg, int v) { seg.set(I32, OPERATION_OFFSET, v); }
        public static int behavior(MemorySegment seg) { return seg.get(I32, BEHAVIOR_OFFSET); }
        public static void behavior(MemorySegment seg, int v) { seg.set(I32, BEHAVIOR_OFFSET, v); }
        public static int start(MemorySegment seg) { return seg.get(I32, START_OFFSET); }
        public static void start(MemorySegment seg, int v) { seg.set(I32, START_OFFSET, v); }
        public static int end(MemorySegment seg) { return seg.get(I32, END_OFFSET); }
        public static void end(MemorySegment seg, int v) { seg.set(I32, END_OFFSET, v); }
        public static int anchorX(MemorySegment seg) { return seg.get(I32, ANCHOR_X_OFFSET); }
        public static void anchorX(MemorySegment seg, int v) { seg.set(I32, ANCHOR_X_OFFSET, v); }
        public static int anchorY(MemorySegment seg) { return seg.get(I32, ANCHOR_Y_OFFSET); }
        public static void anchorY(MemorySegment seg, int v) { seg.set(I32, ANCHOR_Y_OFFSET, v); }
        public static int focusX(MemorySegment seg) { return seg.get(I32, FOCUS_X_OFFSET); }
        public static void focusX(MemorySegment seg, int v) { seg.set(I32, FOCUS_X_OFFSET, v); }
        public static int focusY(MemorySegment seg) { return seg.get(I32, FOCUS_Y_OFFSET); }
        public static void focusY(MemorySegment seg, int v) { seg.set(I32, FOCUS_Y_OFFSET, v); }
        public static int updateCursor(MemorySegment seg) { return seg.get(I32, UPDATE_CURSOR_OFFSET); }
        public static void updateCursor(MemorySegment seg, int v) { seg.set(I32, UPDATE_CURSOR_OFFSET, v); }
        public static int followCursor(MemorySegment seg) { return seg.get(I32, FOLLOW_CURSOR_OFFSET); }
        public static void followCursor(MemorySegment seg, int v) { seg.set(I32, FOLLOW_CURSOR_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_editor_view_info} (size=32, align=4). */
    public static final class OtEditorViewInfo {
        private OtEditorViewInfo() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long VIRTUAL_LINE_COUNT_OFFSET = 8L;
        public static final long TOTAL_VIRTUAL_LINE_COUNT_OFFSET = 12L;
        public static final long SELECTION_PRESENT_OFFSET = 16L;
        public static final long SELECTION_START_OFFSET = 20L;
        public static final long SELECTION_END_OFFSET = 24L;
        public static final long SELECTION_OCCUPANCY_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int virtualLineCount(MemorySegment seg) { return seg.get(I32, VIRTUAL_LINE_COUNT_OFFSET); }
        public static void virtualLineCount(MemorySegment seg, int v) { seg.set(I32, VIRTUAL_LINE_COUNT_OFFSET, v); }
        public static int totalVirtualLineCount(MemorySegment seg) { return seg.get(I32, TOTAL_VIRTUAL_LINE_COUNT_OFFSET); }
        public static void totalVirtualLineCount(MemorySegment seg, int v) { seg.set(I32, TOTAL_VIRTUAL_LINE_COUNT_OFFSET, v); }
        public static int selectionPresent(MemorySegment seg) { return seg.get(I32, SELECTION_PRESENT_OFFSET); }
        public static void selectionPresent(MemorySegment seg, int v) { seg.set(I32, SELECTION_PRESENT_OFFSET, v); }
        public static int selectionStart(MemorySegment seg) { return seg.get(I32, SELECTION_START_OFFSET); }
        public static void selectionStart(MemorySegment seg, int v) { seg.set(I32, SELECTION_START_OFFSET, v); }
        public static int selectionEnd(MemorySegment seg) { return seg.get(I32, SELECTION_END_OFFSET); }
        public static void selectionEnd(MemorySegment seg, int v) { seg.set(I32, SELECTION_END_OFFSET, v); }
        public static int selectionOccupancy(MemorySegment seg) { return seg.get(I32, SELECTION_OCCUPANCY_OFFSET); }
        public static void selectionOccupancy(MemorySegment seg, int v) { seg.set(I32, SELECTION_OCCUPANCY_OFFSET, v); }
    }

    /** C struct {@code ot_editor_position} (size=28, align=4). */
    public static final class OtEditorPosition {
        private OtEditorPosition() {}
        public static final int SIZE = 28;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long VISUAL_ROW_OFFSET = 8L;
        public static final long VISUAL_COL_OFFSET = 12L;
        public static final long LOGICAL_ROW_OFFSET = 16L;
        public static final long LOGICAL_COL_OFFSET = 20L;
        public static final long OFFSET_OFFSET = 24L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int visualRow(MemorySegment seg) { return seg.get(I32, VISUAL_ROW_OFFSET); }
        public static void visualRow(MemorySegment seg, int v) { seg.set(I32, VISUAL_ROW_OFFSET, v); }
        public static int visualCol(MemorySegment seg) { return seg.get(I32, VISUAL_COL_OFFSET); }
        public static void visualCol(MemorySegment seg, int v) { seg.set(I32, VISUAL_COL_OFFSET, v); }
        public static int logicalRow(MemorySegment seg) { return seg.get(I32, LOGICAL_ROW_OFFSET); }
        public static void logicalRow(MemorySegment seg, int v) { seg.set(I32, LOGICAL_ROW_OFFSET, v); }
        public static int logicalCol(MemorySegment seg) { return seg.get(I32, LOGICAL_COL_OFFSET); }
        public static void logicalCol(MemorySegment seg, int v) { seg.set(I32, LOGICAL_COL_OFFSET, v); }
        public static int offset(MemorySegment seg) { return seg.get(I32, OFFSET_OFFSET); }
        public static void offset(MemorySegment seg, int v) { seg.set(I32, OFFSET_OFFSET, v); }
    }

    /** C struct {@code ot_editor_measure} (size=16, align=4). */
    public static final class OtEditorMeasure {
        private OtEditorMeasure() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long LINE_COUNT_OFFSET = 8L;
        public static final long WIDTH_COLS_MAX_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int lineCount(MemorySegment seg) { return seg.get(I32, LINE_COUNT_OFFSET); }
        public static void lineCount(MemorySegment seg, int v) { seg.set(I32, LINE_COUNT_OFFSET, v); }
        public static int widthColsMax(MemorySegment seg) { return seg.get(I32, WIDTH_COLS_MAX_OFFSET); }
        public static void widthColsMax(MemorySegment seg, int v) { seg.set(I32, WIDTH_COLS_MAX_OFFSET, v); }
    }

    /** C struct {@code ot_image_info} (size=32, align=4). */
    public static final class OtImageInfo {
        private OtImageInfo() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long WIDTH_OFFSET = 0L;
        public static final long HEIGHT_OFFSET = 4L;
        public static final long SOURCE_WIDTH_OFFSET = 8L;
        public static final long SOURCE_HEIGHT_OFFSET = 12L;
        public static final long FORMAT_OFFSET = 16L;
        public static final long COLOR_STATUS_OFFSET = 20L;
        public static final long ORIENTATION_OFFSET = 24L;
        public static final long HAS_ALPHA_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int sourceWidth(MemorySegment seg) { return seg.get(I32, SOURCE_WIDTH_OFFSET); }
        public static void sourceWidth(MemorySegment seg, int v) { seg.set(I32, SOURCE_WIDTH_OFFSET, v); }
        public static int sourceHeight(MemorySegment seg) { return seg.get(I32, SOURCE_HEIGHT_OFFSET); }
        public static void sourceHeight(MemorySegment seg, int v) { seg.set(I32, SOURCE_HEIGHT_OFFSET, v); }
        public static int format(MemorySegment seg) { return seg.get(I32, FORMAT_OFFSET); }
        public static void format(MemorySegment seg, int v) { seg.set(I32, FORMAT_OFFSET, v); }
        public static int colorStatus(MemorySegment seg) { return seg.get(I32, COLOR_STATUS_OFFSET); }
        public static void colorStatus(MemorySegment seg, int v) { seg.set(I32, COLOR_STATUS_OFFSET, v); }
        public static int orientation(MemorySegment seg) { return seg.get(I32, ORIENTATION_OFFSET); }
        public static void orientation(MemorySegment seg, int v) { seg.set(I32, ORIENTATION_OFFSET, v); }
        public static int hasAlpha(MemorySegment seg) { return seg.get(I32, HAS_ALPHA_OFFSET); }
        public static void hasAlpha(MemorySegment seg, int v) { seg.set(I32, HAS_ALPHA_OFFSET, v); }
    }

    /** C struct {@code ot_image_pixels} (size=32, align=8). */
    public static final class OtImagePixels {
        private OtImagePixels() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long LEASE_OFFSET = 0L;
        public static final long PIXELS_OFFSET = 16L;
        public static final long BYTE_COUNT_OFFSET = 24L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment lease(MemorySegment seg) { return seg.asSlice(LEASE_OFFSET, 16L); }
        public static long pixels(MemorySegment seg) { return seg.get(I64, PIXELS_OFFSET); }
        public static void pixels(MemorySegment seg, long v) { seg.set(I64, PIXELS_OFFSET, v); }
        public static long byteCount(MemorySegment seg) { return seg.get(I64, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, long v) { seg.set(I64, BYTE_COUNT_OFFSET, v); }
    }

    /** C struct {@code ot_video_info} (size=32, align=8). */
    public static final class OtVideoInfo {
        private OtVideoInfo() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long DURATION_US_OFFSET = 0L;
        public static final long WIDTH_OFFSET = 8L;
        public static final long HEIGHT_OFFSET = 12L;
        public static final long FPS_NUM_OFFSET = 16L;
        public static final long FPS_DEN_OFFSET = 20L;
        public static final long HAS_AUDIO_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static long durationUs(MemorySegment seg) { return seg.get(I64, DURATION_US_OFFSET); }
        public static void durationUs(MemorySegment seg, long v) { seg.set(I64, DURATION_US_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int fpsNum(MemorySegment seg) { return seg.get(I32, FPS_NUM_OFFSET); }
        public static void fpsNum(MemorySegment seg, int v) { seg.set(I32, FPS_NUM_OFFSET, v); }
        public static int fpsDen(MemorySegment seg) { return seg.get(I32, FPS_DEN_OFFSET); }
        public static void fpsDen(MemorySegment seg, int v) { seg.set(I32, FPS_DEN_OFFSET, v); }
        public static int hasAudio(MemorySegment seg) { return seg.get(I32, HAS_AUDIO_OFFSET); }
        public static void hasAudio(MemorySegment seg, int v) { seg.set(I32, HAS_AUDIO_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_video_state} (size=24, align=8). */
    public static final class OtVideoState {
        private OtVideoState() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long CURRENT_TIME_US_OFFSET = 0L;
        public static final long FRAME_PTS_US_OFFSET = 8L;
        public static final long FLAGS_OFFSET = 16L;
        public static final long QUALITY_TIER_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static long currentTimeUs(MemorySegment seg) { return seg.get(I64, CURRENT_TIME_US_OFFSET); }
        public static void currentTimeUs(MemorySegment seg, long v) { seg.set(I64, CURRENT_TIME_US_OFFSET, v); }
        public static long framePtsUs(MemorySegment seg) { return seg.get(I64, FRAME_PTS_US_OFFSET); }
        public static void framePtsUs(MemorySegment seg, long v) { seg.set(I64, FRAME_PTS_US_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int qualityTier(MemorySegment seg) { return seg.get(I32, QUALITY_TIER_OFFSET); }
        public static void qualityTier(MemorySegment seg, int v) { seg.set(I32, QUALITY_TIER_OFFSET, v); }
    }

    /** C struct {@code ot_image_draw_options} (size=64, align=4). */
    public static final class OtImageDrawOptions {
        private OtImageDrawOptions() {}
        public static final int SIZE = 64;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long PROTOCOL_OFFSET = 12L;
        public static final long X_OFFSET = 16L;
        public static final long Y_OFFSET = 20L;
        public static final long WIDTH_OFFSET = 24L;
        public static final long HEIGHT_OFFSET = 28L;
        public static final long PIXEL_WIDTH_OFFSET = 32L;
        public static final long PIXEL_HEIGHT_OFFSET = 36L;
        public static final long SOURCE_X_OFFSET = 40L;
        public static final long SOURCE_Y_OFFSET = 44L;
        public static final long SOURCE_WIDTH_OFFSET = 48L;
        public static final long SOURCE_HEIGHT_OFFSET = 52L;
        public static final long RESERVED_OFFSET = 56L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int protocol(MemorySegment seg) { return seg.get(I32, PROTOCOL_OFFSET); }
        public static void protocol(MemorySegment seg, int v) { seg.set(I32, PROTOCOL_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int pixelWidth(MemorySegment seg) { return seg.get(I32, PIXEL_WIDTH_OFFSET); }
        public static void pixelWidth(MemorySegment seg, int v) { seg.set(I32, PIXEL_WIDTH_OFFSET, v); }
        public static int pixelHeight(MemorySegment seg) { return seg.get(I32, PIXEL_HEIGHT_OFFSET); }
        public static void pixelHeight(MemorySegment seg, int v) { seg.set(I32, PIXEL_HEIGHT_OFFSET, v); }
        public static int sourceX(MemorySegment seg) { return seg.get(I32, SOURCE_X_OFFSET); }
        public static void sourceX(MemorySegment seg, int v) { seg.set(I32, SOURCE_X_OFFSET, v); }
        public static int sourceY(MemorySegment seg) { return seg.get(I32, SOURCE_Y_OFFSET); }
        public static void sourceY(MemorySegment seg, int v) { seg.set(I32, SOURCE_Y_OFFSET, v); }
        public static int sourceWidth(MemorySegment seg) { return seg.get(I32, SOURCE_WIDTH_OFFSET); }
        public static void sourceWidth(MemorySegment seg, int v) { seg.set(I32, SOURCE_WIDTH_OFFSET, v); }
        public static int sourceHeight(MemorySegment seg) { return seg.get(I32, SOURCE_HEIGHT_OFFSET); }
        public static void sourceHeight(MemorySegment seg, int v) { seg.set(I32, SOURCE_HEIGHT_OFFSET, v); }
        public static MemorySegment reserved(MemorySegment seg) { return seg.asSlice(RESERVED_OFFSET, 8L); }
        public static int reservedAt(MemorySegment seg, int i) { return seg.get(I32, RESERVED_OFFSET + (long) i * 4L); }
        public static void reservedAt(MemorySegment seg, int i, int v) { seg.set(I32, RESERVED_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_session_kitty_image_transport} (size=32, align=4). */
    public static final class OtSessionKittyImageTransport {
        private OtSessionKittyImageTransport() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long REQUESTED_OFFSET = 8L;
        public static final long EFFECTIVE_OFFSET = 12L;
        public static final long FILE_STATE_OFFSET = 16L;
        public static final long FALLBACK_OFFSET = 20L;
        public static final long PENDING_FILES_OFFSET = 24L;
        public static final long PENDING_BYTES_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int requested(MemorySegment seg) { return seg.get(I32, REQUESTED_OFFSET); }
        public static void requested(MemorySegment seg, int v) { seg.set(I32, REQUESTED_OFFSET, v); }
        public static int effective(MemorySegment seg) { return seg.get(I32, EFFECTIVE_OFFSET); }
        public static void effective(MemorySegment seg, int v) { seg.set(I32, EFFECTIVE_OFFSET, v); }
        public static int fileState(MemorySegment seg) { return seg.get(I32, FILE_STATE_OFFSET); }
        public static void fileState(MemorySegment seg, int v) { seg.set(I32, FILE_STATE_OFFSET, v); }
        public static int fallback(MemorySegment seg) { return seg.get(I32, FALLBACK_OFFSET); }
        public static void fallback(MemorySegment seg, int v) { seg.set(I32, FALLBACK_OFFSET, v); }
        public static int pendingFiles(MemorySegment seg) { return seg.get(I32, PENDING_FILES_OFFSET); }
        public static void pendingFiles(MemorySegment seg, int v) { seg.set(I32, PENDING_FILES_OFFSET, v); }
        public static int pendingBytes(MemorySegment seg) { return seg.get(I32, PENDING_BYTES_OFFSET); }
        public static void pendingBytes(MemorySegment seg, int v) { seg.set(I32, PENDING_BYTES_OFFSET, v); }
    }

    /** C struct {@code ot_text_buffer_info} (size=40, align=8). */
    public static final class OtTextBufferInfo {
        private OtTextBufferInfo() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long CONTENT_EPOCH_OFFSET = 8L;
        public static final long BYTE_COUNT_OFFSET = 16L;
        public static final long TEXT_LENGTH_OFFSET = 20L;
        public static final long LINE_COUNT_OFFSET = 24L;
        public static final long HIGHLIGHT_COUNT_OFFSET = 28L;
        public static final long TAB_WIDTH_OFFSET = 32L;
        public static final long RESERVED_OFFSET = 36L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static long contentEpoch(MemorySegment seg) { return seg.get(I64, CONTENT_EPOCH_OFFSET); }
        public static void contentEpoch(MemorySegment seg, long v) { seg.set(I64, CONTENT_EPOCH_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int textLength(MemorySegment seg) { return seg.get(I32, TEXT_LENGTH_OFFSET); }
        public static void textLength(MemorySegment seg, int v) { seg.set(I32, TEXT_LENGTH_OFFSET, v); }
        public static int lineCount(MemorySegment seg) { return seg.get(I32, LINE_COUNT_OFFSET); }
        public static void lineCount(MemorySegment seg, int v) { seg.set(I32, LINE_COUNT_OFFSET, v); }
        public static int highlightCount(MemorySegment seg) { return seg.get(I32, HIGHLIGHT_COUNT_OFFSET); }
        public static void highlightCount(MemorySegment seg, int v) { seg.set(I32, HIGHLIGHT_COUNT_OFFSET, v); }
        public static int tabWidth(MemorySegment seg) { return seg.get(I32, TAB_WIDTH_OFFSET); }
        public static void tabWidth(MemorySegment seg, int v) { seg.set(I32, TAB_WIDTH_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_text_buffer_replacement} (size=56, align=8). */
    public static final class OtTextBufferReplacement {
        private OtTextBufferReplacement() {}
        public static final int SIZE = 56;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long BUFFER_OFFSET = 8L;
        public static final long VIEW_OFFSET = 24L;
        public static final long BYTE_OFFSET_OFFSET = 40L;
        public static final long BYTE_COUNT_OFFSET = 44L;
        public static final long CHUNK_OFFSET_OFFSET = 48L;
        public static final long CHUNK_COUNT_OFFSET = 52L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static MemorySegment buffer(MemorySegment seg) { return seg.asSlice(BUFFER_OFFSET, 16L); }
        public static MemorySegment view(MemorySegment seg) { return seg.asSlice(VIEW_OFFSET, 16L); }
        public static int byteOffset(MemorySegment seg) { return seg.get(I32, BYTE_OFFSET_OFFSET); }
        public static void byteOffset(MemorySegment seg, int v) { seg.set(I32, BYTE_OFFSET_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int chunkOffset(MemorySegment seg) { return seg.get(I32, CHUNK_OFFSET_OFFSET); }
        public static void chunkOffset(MemorySegment seg, int v) { seg.set(I32, CHUNK_OFFSET_OFFSET, v); }
        public static int chunkCount(MemorySegment seg) { return seg.get(I32, CHUNK_COUNT_OFFSET); }
        public static void chunkCount(MemorySegment seg, int v) { seg.set(I32, CHUNK_COUNT_OFFSET, v); }
    }

    /** C struct {@code ot_text_buffer_replacement_info} (size=8, align=4). */
    public static final class OtTextBufferReplacementInfo {
        private OtTextBufferReplacementInfo() {}
        public static final int SIZE = 8;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long TEXT_LENGTH_OFFSET = 0L;
        public static final long BYTE_COUNT_OFFSET = 4L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int textLength(MemorySegment seg) { return seg.get(I32, TEXT_LENGTH_OFFSET); }
        public static void textLength(MemorySegment seg, int v) { seg.set(I32, TEXT_LENGTH_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
    }

    /** C struct {@code ot_buffer_draw_header} (size=16, align=4). */
    public static final class OtBufferDrawHeader {
        private OtBufferDrawHeader() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long OPERATION_OFFSET = 8L;
        public static final long FLAGS_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int operation(MemorySegment seg) { return seg.get(I32, OPERATION_OFFSET); }
        public static void operation(MemorySegment seg, int v) { seg.set(I32, OPERATION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
    }

    /** C struct {@code ot_buffer_draw_clear} (size=24, align=4). */
    public static final class OtBufferDrawClear {
        private OtBufferDrawClear() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long BACKGROUND_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_buffer_draw_fill} (size=40, align=4). */
    public static final class OtBufferDrawFill {
        private OtBufferDrawFill() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 16L;
        public static final long Y_OFFSET = 20L;
        public static final long WIDTH_OFFSET = 24L;
        public static final long HEIGHT_OFFSET = 28L;
        public static final long BACKGROUND_OFFSET = 32L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_buffer_draw_text_record} (size=48, align=4). */
    public static final class OtBufferDrawTextRecord {
        private OtBufferDrawTextRecord() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 16L;
        public static final long Y_OFFSET = 20L;
        public static final long ATTRIBUTES_OFFSET = 24L;
        public static final long FOREGROUND_OFFSET = 28L;
        public static final long BACKGROUND_OFFSET = 36L;
        public static final long MAX_WIDTH_OFFSET = 44L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static int maxWidth(MemorySegment seg) { return seg.get(I32, MAX_WIDTH_OFFSET); }
        public static void maxWidth(MemorySegment seg, int v) { seg.set(I32, MAX_WIDTH_OFFSET, v); }
    }

    /** C struct {@code ot_buffer_draw_cell} (size=48, align=4). */
    public static final class OtBufferDrawCell {
        private OtBufferDrawCell() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 16L;
        public static final long Y_OFFSET = 20L;
        public static final long CHARACTER_OFFSET = 24L;
        public static final long ATTRIBUTES_OFFSET = 28L;
        public static final long FOREGROUND_OFFSET = 32L;
        public static final long BACKGROUND_OFFSET = 40L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int character(MemorySegment seg) { return seg.get(I32, CHARACTER_OFFSET); }
        public static void character(MemorySegment seg, int v) { seg.set(I32, CHARACTER_OFFSET, v); }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_buffer_draw_box} (size=104, align=4). */
    public static final class OtBufferDrawBox {
        private OtBufferDrawBox() {}
        public static final int SIZE = 104;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 16L;
        public static final long Y_OFFSET = 20L;
        public static final long WIDTH_OFFSET = 24L;
        public static final long HEIGHT_OFFSET = 28L;
        public static final long PACKED_OPTIONS_OFFSET = 32L;
        public static final long FOREGROUND_OFFSET = 36L;
        public static final long BACKGROUND_OFFSET = 44L;
        public static final long TITLE_COLOR_OFFSET = 52L;
        public static final long BORDER_CHARS_OFFSET = 60L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int packedOptions(MemorySegment seg) { return seg.get(I32, PACKED_OPTIONS_OFFSET); }
        public static void packedOptions(MemorySegment seg, int v) { seg.set(I32, PACKED_OPTIONS_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment titleColor(MemorySegment seg) { return seg.asSlice(TITLE_COLOR_OFFSET, 8L); }
        public static short titleColorAt(MemorySegment seg, int i) { return seg.get(U16, TITLE_COLOR_OFFSET + (long) i * 2L); }
        public static void titleColorAt(MemorySegment seg, int i, short v) { seg.set(U16, TITLE_COLOR_OFFSET + (long) i * 2L, v); }
        public static void titleColor(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, TITLE_COLOR_OFFSET, w0);
            seg.set(U16, TITLE_COLOR_OFFSET + 2L, w1);
            seg.set(U16, TITLE_COLOR_OFFSET + 4L, w2);
            seg.set(U16, TITLE_COLOR_OFFSET + 6L, w3);
        }
        public static MemorySegment borderChars(MemorySegment seg) { return seg.asSlice(BORDER_CHARS_OFFSET, 44L); }
        public static int borderCharsAt(MemorySegment seg, int i) { return seg.get(I32, BORDER_CHARS_OFFSET + (long) i * 4L); }
        public static void borderCharsAt(MemorySegment seg, int i, int v) { seg.set(I32, BORDER_CHARS_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_buffer_draw_compose} (size=40, align=4). */
    public static final class OtBufferDrawCompose {
        private OtBufferDrawCompose() {}
        public static final int SIZE = 40;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 16L;
        public static final long Y_OFFSET = 20L;
        public static final long SOURCE_X_OFFSET = 24L;
        public static final long SOURCE_Y_OFFSET = 28L;
        public static final long SOURCE_WIDTH_OFFSET = 32L;
        public static final long SOURCE_HEIGHT_OFFSET = 36L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int sourceX(MemorySegment seg) { return seg.get(I32, SOURCE_X_OFFSET); }
        public static void sourceX(MemorySegment seg, int v) { seg.set(I32, SOURCE_X_OFFSET, v); }
        public static int sourceY(MemorySegment seg) { return seg.get(I32, SOURCE_Y_OFFSET); }
        public static void sourceY(MemorySegment seg, int v) { seg.set(I32, SOURCE_Y_OFFSET, v); }
        public static int sourceWidth(MemorySegment seg) { return seg.get(I32, SOURCE_WIDTH_OFFSET); }
        public static void sourceWidth(MemorySegment seg, int v) { seg.set(I32, SOURCE_WIDTH_OFFSET, v); }
        public static int sourceHeight(MemorySegment seg) { return seg.get(I32, SOURCE_HEIGHT_OFFSET); }
        public static void sourceHeight(MemorySegment seg, int v) { seg.set(I32, SOURCE_HEIGHT_OFFSET, v); }
    }

    /** C struct {@code ot_buffer_draw_alpha} (size=20, align=4). */
    public static final class OtBufferDrawAlpha {
        private OtBufferDrawAlpha() {}
        public static final int SIZE = 20;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long ENABLED_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 16L); }
        public static int enabled(MemorySegment seg) { return seg.get(I32, ENABLED_OFFSET); }
        public static void enabled(MemorySegment seg, int v) { seg.set(I32, ENABLED_OFFSET, v); }
    }

    /** C struct {@code ot_buffer_grid_options} (size=76, align=4). */
    public static final class OtBufferGridOptions {
        private OtBufferGridOptions() {}
        public static final int SIZE = 76;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;
        public static final long FOREGROUND_OFFSET = 16L;
        public static final long BACKGROUND_OFFSET = 24L;
        public static final long BORDER_CHARS_OFFSET = 32L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment borderChars(MemorySegment seg) { return seg.asSlice(BORDER_CHARS_OFFSET, 44L); }
        public static int borderCharsAt(MemorySegment seg, int i) { return seg.get(I32, BORDER_CHARS_OFFSET + (long) i * 4L); }
        public static void borderCharsAt(MemorySegment seg, int i, int v) { seg.set(I32, BORDER_CHARS_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_buffer_lease_snapshot} (size=80, align=8). */
    public static final class OtBufferLeaseSnapshot {
        private OtBufferLeaseSnapshot() {}
        public static final int SIZE = 80;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long LEASE_OFFSET = 8L;
        public static final long WIDTH_OFFSET = 24L;
        public static final long HEIGHT_OFFSET = 28L;
        public static final long GENERATION_OFFSET = 32L;
        public static final long CHAR_PTR_OFFSET = 40L;
        public static final long FG_PTR_OFFSET = 48L;
        public static final long BG_PTR_OFFSET = 56L;
        public static final long ATTRIBUTES_PTR_OFFSET = 64L;
        public static final long RESERVED_OFFSET = 72L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static MemorySegment lease(MemorySegment seg) { return seg.asSlice(LEASE_OFFSET, 16L); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static long generation(MemorySegment seg) { return seg.get(I64, GENERATION_OFFSET); }
        public static void generation(MemorySegment seg, long v) { seg.set(I64, GENERATION_OFFSET, v); }
        public static long charPtr(MemorySegment seg) { return seg.get(I64, CHAR_PTR_OFFSET); }
        public static void charPtr(MemorySegment seg, long v) { seg.set(I64, CHAR_PTR_OFFSET, v); }
        public static long fgPtr(MemorySegment seg) { return seg.get(I64, FG_PTR_OFFSET); }
        public static void fgPtr(MemorySegment seg, long v) { seg.set(I64, FG_PTR_OFFSET, v); }
        public static long bgPtr(MemorySegment seg) { return seg.get(I64, BG_PTR_OFFSET); }
        public static void bgPtr(MemorySegment seg, long v) { seg.set(I64, BG_PTR_OFFSET, v); }
        public static long attributesPtr(MemorySegment seg) { return seg.get(I64, ATTRIBUTES_PTR_OFFSET); }
        public static void attributesPtr(MemorySegment seg, long v) { seg.set(I64, ATTRIBUTES_PTR_OFFSET, v); }
        public static long reserved(MemorySegment seg) { return seg.get(I64, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, long v) { seg.set(I64, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_session_terminal_options} (size=16, align=4). */
    public static final class OtSessionTerminalOptions {
        private OtSessionTerminalOptions() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long KITTY_KEYBOARD_FLAGS_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int kittyKeyboardFlags(MemorySegment seg) { return seg.get(I32, KITTY_KEYBOARD_FLAGS_OFFSET); }
        public static void kittyKeyboardFlags(MemorySegment seg, int v) { seg.set(I32, KITTY_KEYBOARD_FLAGS_OFFSET, v); }
    }

    /** C struct {@code ot_session_control_options} (size=20, align=4). */
    public static final class OtSessionControlOptions {
        private OtSessionControlOptions() {}
        public static final int SIZE = 20;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long KIND_OFFSET = 8L;
        public static final long ARGUMENT_OFFSET = 12L;
        public static final long RESERVED_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int kind(MemorySegment seg) { return seg.get(I32, KIND_OFFSET); }
        public static void kind(MemorySegment seg, int v) { seg.set(I32, KIND_OFFSET, v); }
        public static int argument(MemorySegment seg) { return seg.get(I32, ARGUMENT_OFFSET); }
        public static void argument(MemorySegment seg, int v) { seg.set(I32, ARGUMENT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_session_cursor_update} (size=24, align=4). */
    public static final class OtSessionCursorUpdate {
        private OtSessionCursorUpdate() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long FIELDS_OFFSET = 0L;
        public static final long X_OFFSET = 4L;
        public static final long Y_OFFSET = 8L;
        public static final long VISIBLE_OFFSET = 12L;
        public static final long STYLE_OFFSET = 13L;
        public static final long BLINKING_OFFSET = 14L;
        public static final long MOUSE_POINTER_OFFSET = 15L;
        public static final long COLOR_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int fields(MemorySegment seg) { return seg.get(I32, FIELDS_OFFSET); }
        public static void fields(MemorySegment seg, int v) { seg.set(I32, FIELDS_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static byte visible(MemorySegment seg) { return seg.get(U8, VISIBLE_OFFSET); }
        public static void visible(MemorySegment seg, byte v) { seg.set(U8, VISIBLE_OFFSET, v); }
        public static byte style(MemorySegment seg) { return seg.get(U8, STYLE_OFFSET); }
        public static void style(MemorySegment seg, byte v) { seg.set(U8, STYLE_OFFSET, v); }
        public static byte blinking(MemorySegment seg) { return seg.get(U8, BLINKING_OFFSET); }
        public static void blinking(MemorySegment seg, byte v) { seg.set(U8, BLINKING_OFFSET, v); }
        public static byte mousePointer(MemorySegment seg) { return seg.get(U8, MOUSE_POINTER_OFFSET); }
        public static void mousePointer(MemorySegment seg, byte v) { seg.set(U8, MOUSE_POINTER_OFFSET, v); }
        public static MemorySegment color(MemorySegment seg) { return seg.asSlice(COLOR_OFFSET, 8L); }
        public static short colorAt(MemorySegment seg, int i) { return seg.get(U16, COLOR_OFFSET + (long) i * 2L); }
        public static void colorAt(MemorySegment seg, int i, short v) { seg.set(U16, COLOR_OFFSET + (long) i * 2L, v); }
        public static void color(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, COLOR_OFFSET, w0);
            seg.set(U16, COLOR_OFFSET + 2L, w1);
            seg.set(U16, COLOR_OFFSET + 4L, w2);
            seg.set(U16, COLOR_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_session_program_status} (size=32, align=4). */
    public static final class OtSessionProgramStatus {
        private OtSessionProgramStatus() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STATE_OFFSET = 0L;
        public static final long KIND_OFFSET = 4L;
        public static final long FIELDS_OFFSET = 8L;
        public static final long PROGRESS_OFFSET = 12L;
        public static final long ID_LEN_OFFSET = 16L;
        public static final long APP_LEN_OFFSET = 20L;
        public static final long TITLE_LEN_OFFSET = 24L;
        public static final long MESSAGE_LEN_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int state(MemorySegment seg) { return seg.get(I32, STATE_OFFSET); }
        public static void state(MemorySegment seg, int v) { seg.set(I32, STATE_OFFSET, v); }
        public static int kind(MemorySegment seg) { return seg.get(I32, KIND_OFFSET); }
        public static void kind(MemorySegment seg, int v) { seg.set(I32, KIND_OFFSET, v); }
        public static int fields(MemorySegment seg) { return seg.get(I32, FIELDS_OFFSET); }
        public static void fields(MemorySegment seg, int v) { seg.set(I32, FIELDS_OFFSET, v); }
        public static int progress(MemorySegment seg) { return seg.get(I32, PROGRESS_OFFSET); }
        public static void progress(MemorySegment seg, int v) { seg.set(I32, PROGRESS_OFFSET, v); }
        public static int idLen(MemorySegment seg) { return seg.get(I32, ID_LEN_OFFSET); }
        public static void idLen(MemorySegment seg, int v) { seg.set(I32, ID_LEN_OFFSET, v); }
        public static int appLen(MemorySegment seg) { return seg.get(I32, APP_LEN_OFFSET); }
        public static void appLen(MemorySegment seg, int v) { seg.set(I32, APP_LEN_OFFSET, v); }
        public static int titleLen(MemorySegment seg) { return seg.get(I32, TITLE_LEN_OFFSET); }
        public static void titleLen(MemorySegment seg, int v) { seg.set(I32, TITLE_LEN_OFFSET, v); }
        public static int messageLen(MemorySegment seg) { return seg.get(I32, MESSAGE_LEN_OFFSET); }
        public static void messageLen(MemorySegment seg, int v) { seg.set(I32, MESSAGE_LEN_OFFSET, v); }
    }

    /** C struct {@code ot_session_program_resume} (size=32, align=8). */
    public static final class OtSessionProgramResume {
        private OtSessionProgramResume() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long TIME_OFFSET = 0L;
        public static final long PID_OFFSET = 8L;
        public static final long FLAGS_OFFSET = 12L;
        public static final long TOKEN_LEN_OFFSET = 16L;
        public static final long CWD_LEN_OFFSET = 20L;
        public static final long ARGC_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static long time(MemorySegment seg) { return seg.get(I64, TIME_OFFSET); }
        public static void time(MemorySegment seg, long v) { seg.set(I64, TIME_OFFSET, v); }
        public static int pid(MemorySegment seg) { return seg.get(I32, PID_OFFSET); }
        public static void pid(MemorySegment seg, int v) { seg.set(I32, PID_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int tokenLen(MemorySegment seg) { return seg.get(I32, TOKEN_LEN_OFFSET); }
        public static void tokenLen(MemorySegment seg, int v) { seg.set(I32, TOKEN_LEN_OFFSET, v); }
        public static int cwdLen(MemorySegment seg) { return seg.get(I32, CWD_LEN_OFFSET); }
        public static void cwdLen(MemorySegment seg, int v) { seg.set(I32, CWD_LEN_OFFSET, v); }
        public static int argc(MemorySegment seg) { return seg.get(I32, ARGC_OFFSET); }
        public static void argc(MemorySegment seg, int v) { seg.set(I32, ARGC_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_session_capabilities} (size=144, align=4). */
    public static final class OtSessionCapabilities {
        private OtSessionCapabilities() {}
        public static final int SIZE = 144;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long WIDTH_METHOD_OFFSET = 12L;
        public static final long MULTIPLEXER_OFFSET = 16L;
        public static final long IMAGE_PROTOCOL_OFFSET = 20L;
        public static final long OSC52_SUPPORT_OFFSET = 24L;
        public static final long KITTY_KEYBOARD_FLAGS_OFFSET = 28L;
        public static final long TERM_NAME_LEN_OFFSET = 32L;
        public static final long TERM_VERSION_LEN_OFFSET = 36L;
        public static final long TERM_FROM_XTVERSION_OFFSET = 40L;
        public static final long RESERVED_OFFSET = 44L;
        public static final long TERM_NAME_OFFSET = 48L;
        public static final long TERM_VERSION_OFFSET = 112L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int widthMethod(MemorySegment seg) { return seg.get(I32, WIDTH_METHOD_OFFSET); }
        public static void widthMethod(MemorySegment seg, int v) { seg.set(I32, WIDTH_METHOD_OFFSET, v); }
        public static int multiplexer(MemorySegment seg) { return seg.get(I32, MULTIPLEXER_OFFSET); }
        public static void multiplexer(MemorySegment seg, int v) { seg.set(I32, MULTIPLEXER_OFFSET, v); }
        public static int imageProtocol(MemorySegment seg) { return seg.get(I32, IMAGE_PROTOCOL_OFFSET); }
        public static void imageProtocol(MemorySegment seg, int v) { seg.set(I32, IMAGE_PROTOCOL_OFFSET, v); }
        public static int osc52Support(MemorySegment seg) { return seg.get(I32, OSC52_SUPPORT_OFFSET); }
        public static void osc52Support(MemorySegment seg, int v) { seg.set(I32, OSC52_SUPPORT_OFFSET, v); }
        public static int kittyKeyboardFlags(MemorySegment seg) { return seg.get(I32, KITTY_KEYBOARD_FLAGS_OFFSET); }
        public static void kittyKeyboardFlags(MemorySegment seg, int v) { seg.set(I32, KITTY_KEYBOARD_FLAGS_OFFSET, v); }
        public static int termNameLen(MemorySegment seg) { return seg.get(I32, TERM_NAME_LEN_OFFSET); }
        public static void termNameLen(MemorySegment seg, int v) { seg.set(I32, TERM_NAME_LEN_OFFSET, v); }
        public static int termVersionLen(MemorySegment seg) { return seg.get(I32, TERM_VERSION_LEN_OFFSET); }
        public static void termVersionLen(MemorySegment seg, int v) { seg.set(I32, TERM_VERSION_LEN_OFFSET, v); }
        public static int termFromXtversion(MemorySegment seg) { return seg.get(I32, TERM_FROM_XTVERSION_OFFSET); }
        public static void termFromXtversion(MemorySegment seg, int v) { seg.set(I32, TERM_FROM_XTVERSION_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment termName(MemorySegment seg) { return seg.asSlice(TERM_NAME_OFFSET, 64L); }
        public static byte termNameAt(MemorySegment seg, int i) { return seg.get(U8, TERM_NAME_OFFSET + i); }
        public static void termNameAt(MemorySegment seg, int i, byte v) { seg.set(U8, TERM_NAME_OFFSET + i, v); }
        public static MemorySegment termVersion(MemorySegment seg) { return seg.asSlice(TERM_VERSION_OFFSET, 32L); }
        public static byte termVersionAt(MemorySegment seg, int i) { return seg.get(U8, TERM_VERSION_OFFSET + i); }
        public static void termVersionAt(MemorySegment seg, int i, byte v) { seg.set(U8, TERM_VERSION_OFFSET + i, v); }
    }

    /** C struct {@code ot_session_pump_result} (size=24, align=8). */
    public static final class OtSessionPumpResult {
        private OtSessionPumpResult() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long STATUS_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;
        public static final long DEADLINE_NS_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int status(MemorySegment seg) { return seg.get(I32, STATUS_OFFSET); }
        public static void status(MemorySegment seg, int v) { seg.set(I32, STATUS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static long deadlineNs(MemorySegment seg) { return seg.get(I64, DEADLINE_NS_OFFSET); }
        public static void deadlineNs(MemorySegment seg, long v) { seg.set(I64, DEADLINE_NS_OFFSET, v); }
    }

    /** C struct {@code ot_input_event} (size=32, align=4). */
    public static final class OtInputEvent {
        private OtInputEvent() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long KIND_OFFSET = 0L;
        public static final long ACTION_OFFSET = 1L;
        public static final long MODIFIERS_OFFSET = 2L;
        public static final long FLAGS_OFFSET = 3L;
        public static final long CODE_OFFSET = 4L;
        public static final long BASE_CODE_OFFSET = 8L;
        public static final long X_OFFSET = 12L;
        public static final long Y_OFFSET = 14L;
        public static final long RAW_OFFSET_OFFSET = 16L;
        public static final long RAW_LEN_OFFSET = 20L;
        public static final long TEXT_OFFSET_OFFSET = 24L;
        public static final long TEXT_LEN_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static byte kind(MemorySegment seg) { return seg.get(U8, KIND_OFFSET); }
        public static void kind(MemorySegment seg, byte v) { seg.set(U8, KIND_OFFSET, v); }
        public static byte action(MemorySegment seg) { return seg.get(U8, ACTION_OFFSET); }
        public static void action(MemorySegment seg, byte v) { seg.set(U8, ACTION_OFFSET, v); }
        public static byte modifiers(MemorySegment seg) { return seg.get(U8, MODIFIERS_OFFSET); }
        public static void modifiers(MemorySegment seg, byte v) { seg.set(U8, MODIFIERS_OFFSET, v); }
        public static byte flags(MemorySegment seg) { return seg.get(U8, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, byte v) { seg.set(U8, FLAGS_OFFSET, v); }
        public static int code(MemorySegment seg) { return seg.get(I32, CODE_OFFSET); }
        public static void code(MemorySegment seg, int v) { seg.set(I32, CODE_OFFSET, v); }
        public static int baseCode(MemorySegment seg) { return seg.get(I32, BASE_CODE_OFFSET); }
        public static void baseCode(MemorySegment seg, int v) { seg.set(I32, BASE_CODE_OFFSET, v); }
        public static short x(MemorySegment seg) { return seg.get(U16, X_OFFSET); }
        public static void x(MemorySegment seg, short v) { seg.set(U16, X_OFFSET, v); }
        public static short y(MemorySegment seg) { return seg.get(U16, Y_OFFSET); }
        public static void y(MemorySegment seg, short v) { seg.set(U16, Y_OFFSET, v); }
        public static int rawOffset(MemorySegment seg) { return seg.get(I32, RAW_OFFSET_OFFSET); }
        public static void rawOffset(MemorySegment seg, int v) { seg.set(I32, RAW_OFFSET_OFFSET, v); }
        public static int rawLen(MemorySegment seg) { return seg.get(I32, RAW_LEN_OFFSET); }
        public static void rawLen(MemorySegment seg, int v) { seg.set(I32, RAW_LEN_OFFSET, v); }
        public static int textOffset(MemorySegment seg) { return seg.get(I32, TEXT_OFFSET_OFFSET); }
        public static void textOffset(MemorySegment seg, int v) { seg.set(I32, TEXT_OFFSET_OFFSET, v); }
        public static int textLen(MemorySegment seg) { return seg.get(I32, TEXT_LEN_OFFSET); }
        public static void textLen(MemorySegment seg, int v) { seg.set(I32, TEXT_LEN_OFFSET, v); }
    }

    /** C struct {@code ot_input_drain} (size=32, align=8). */
    public static final class OtInputDrain {
        private OtInputDrain() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long CONSUMED_OFFSET = 8L;
        public static final long COUNT_OFFSET = 12L;
        public static final long PAYLOAD_LEN_OFFSET = 16L;
        public static final long DISCARDED_OFFSET = 20L;
        public static final long DEADLINE_NS_OFFSET = 24L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int consumed(MemorySegment seg) { return seg.get(I32, CONSUMED_OFFSET); }
        public static void consumed(MemorySegment seg, int v) { seg.set(I32, CONSUMED_OFFSET, v); }
        public static int count(MemorySegment seg) { return seg.get(I32, COUNT_OFFSET); }
        public static void count(MemorySegment seg, int v) { seg.set(I32, COUNT_OFFSET, v); }
        public static int payloadLen(MemorySegment seg) { return seg.get(I32, PAYLOAD_LEN_OFFSET); }
        public static void payloadLen(MemorySegment seg, int v) { seg.set(I32, PAYLOAD_LEN_OFFSET, v); }
        public static int discarded(MemorySegment seg) { return seg.get(I32, DISCARDED_OFFSET); }
        public static void discarded(MemorySegment seg, int v) { seg.set(I32, DISCARDED_OFFSET, v); }
        public static long deadlineNs(MemorySegment seg) { return seg.get(I64, DEADLINE_NS_OFFSET); }
        public static void deadlineNs(MemorySegment seg, long v) { seg.set(I64, DEADLINE_NS_OFFSET, v); }
    }

    /** C struct {@code ot_context_options} (size=32, align=4). */
    public static final class OtContextOptions {
        private OtContextOptions() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long OBJECT_CAPACITY_OFFSET = 12L;
        public static final long RENDER_CELLS_MAX_OFFSET = 16L;
        public static final long RESERVED_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int objectCapacity(MemorySegment seg) { return seg.get(I32, OBJECT_CAPACITY_OFFSET); }
        public static void objectCapacity(MemorySegment seg, int v) { seg.set(I32, OBJECT_CAPACITY_OFFSET, v); }
        public static int renderCellsMax(MemorySegment seg) { return seg.get(I32, RENDER_CELLS_MAX_OFFSET); }
        public static void renderCellsMax(MemorySegment seg, int v) { seg.set(I32, RENDER_CELLS_MAX_OFFSET, v); }
        public static MemorySegment reserved(MemorySegment seg) { return seg.asSlice(RESERVED_OFFSET, 12L); }
        public static int reservedAt(MemorySegment seg, int i) { return seg.get(I32, RESERVED_OFFSET + (long) i * 4L); }
        public static void reservedAt(MemorySegment seg, int i, int v) { seg.set(I32, RESERVED_OFFSET + (long) i * 4L, v); }
    }

    /** C struct {@code ot_context_error} (size=16, align=4). */
    public static final class OtContextError {
        private OtContextError() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long STATUS_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int status(MemorySegment seg) { return seg.get(I32, STATUS_OFFSET); }
        public static void status(MemorySegment seg, int v) { seg.set(I32, STATUS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_diagnostic} (size=4112, align=4). */
    public static final class OtDiagnostic {
        private OtDiagnostic() {}
        public static final int SIZE = 4112;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long LEVEL_OFFSET = 0L;
        public static final long MESSAGE_LEN_OFFSET = 4L;
        public static final long FLAGS_OFFSET = 8L;
        public static final long RESERVED_OFFSET = 12L;
        public static final long MESSAGE_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int level(MemorySegment seg) { return seg.get(I32, LEVEL_OFFSET); }
        public static void level(MemorySegment seg, int v) { seg.set(I32, LEVEL_OFFSET, v); }
        public static int messageLen(MemorySegment seg) { return seg.get(I32, MESSAGE_LEN_OFFSET); }
        public static void messageLen(MemorySegment seg, int v) { seg.set(I32, MESSAGE_LEN_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
        public static MemorySegment message(MemorySegment seg) { return seg.asSlice(MESSAGE_OFFSET, 4096L); }
        public static byte messageAt(MemorySegment seg, int i) { return seg.get(U8, MESSAGE_OFFSET + i); }
        public static void messageAt(MemorySegment seg, int i, byte v) { seg.set(U8, MESSAGE_OFFSET + i, v); }
    }

    /** C struct {@code ot_diagnostic_drain} (size=24, align=8). */
    public static final class OtDiagnosticDrain {
        private OtDiagnosticDrain() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long STRUCT_SIZE_OFFSET = 0L;
        public static final long ABI_VERSION_OFFSET = 4L;
        public static final long COUNT_OFFSET = 8L;
        public static final long REMAINING_OFFSET = 12L;
        public static final long DROPPED_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);
            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            for (long i = 0; i < count; i++) {
                init(slice(array, i));
            }
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int structSize(MemorySegment seg) { return seg.get(I32, STRUCT_SIZE_OFFSET); }
        public static void structSize(MemorySegment seg, int v) { seg.set(I32, STRUCT_SIZE_OFFSET, v); }
        public static int abiVersion(MemorySegment seg) { return seg.get(I32, ABI_VERSION_OFFSET); }
        public static void abiVersion(MemorySegment seg, int v) { seg.set(I32, ABI_VERSION_OFFSET, v); }
        public static int count(MemorySegment seg) { return seg.get(I32, COUNT_OFFSET); }
        public static void count(MemorySegment seg, int v) { seg.set(I32, COUNT_OFFSET, v); }
        public static int remaining(MemorySegment seg) { return seg.get(I32, REMAINING_OFFSET); }
        public static void remaining(MemorySegment seg, int v) { seg.set(I32, REMAINING_OFFSET, v); }
        public static long dropped(MemorySegment seg) { return seg.get(I64, DROPPED_OFFSET); }
        public static void dropped(MemorySegment seg, long v) { seg.set(I64, DROPPED_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_header} (size=8, align=4). */
    public static final class OtSceneRecordHeader {
        private OtSceneRecordHeader() {}
        public static final int SIZE = 8;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long SIZE_OFFSET = 0L;
        public static final long OPERATION_OFFSET = 4L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int size(MemorySegment seg) { return seg.get(I32, SIZE_OFFSET); }
        public static void size(MemorySegment seg, int v) { seg.set(I32, SIZE_OFFSET, v); }
        public static int operation(MemorySegment seg) { return seg.get(I32, OPERATION_OFFSET); }
        public static void operation(MemorySegment seg, int v) { seg.set(I32, OPERATION_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_slot} (size=16, align=4). */
    public static final class OtSceneRecordSlot {
        private OtSceneRecordSlot() {}
        public static final int SIZE = 16;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long SLOT_OFFSET = 8L;
        public static final long PHASE_OFFSET = 12L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static int slot(MemorySegment seg) { return seg.get(I32, SLOT_OFFSET); }
        public static void slot(MemorySegment seg, int v) { seg.set(I32, SLOT_OFFSET, v); }
        public static int phase(MemorySegment seg) { return seg.get(I32, PHASE_OFFSET); }
        public static void phase(MemorySegment seg, int v) { seg.set(I32, PHASE_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_draw} (size=32, align=8). */
    public static final class OtSceneRecordDraw {
        private OtSceneRecordDraw() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long SOURCE_OFFSET = 8L;
        public static final long TEXT_LENGTH_OFFSET = 24L;
        public static final long BOTTOM_LENGTH_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static MemorySegment source(MemorySegment seg) { return seg.asSlice(SOURCE_OFFSET, 16L); }
        public static int textLength(MemorySegment seg) { return seg.get(I32, TEXT_LENGTH_OFFSET); }
        public static void textLength(MemorySegment seg, int v) { seg.set(I32, TEXT_LENGTH_OFFSET, v); }
        public static int bottomLength(MemorySegment seg) { return seg.get(I32, BOTTOM_LENGTH_OFFSET); }
        public static void bottomLength(MemorySegment seg, int v) { seg.set(I32, BOTTOM_LENGTH_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_stack} (size=32, align=4). */
    public static final class OtSceneRecordStack {
        private OtSceneRecordStack() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long OPERATION_OFFSET = 8L;
        public static final long X_OFFSET = 12L;
        public static final long Y_OFFSET = 16L;
        public static final long WIDTH_OFFSET = 20L;
        public static final long HEIGHT_OFFSET = 24L;
        public static final long OPACITY_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static int operation(MemorySegment seg) { return seg.get(I32, OPERATION_OFFSET); }
        public static void operation(MemorySegment seg, int v) { seg.set(I32, OPERATION_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static float opacity(MemorySegment seg) { return seg.get(F32, OPACITY_OFFSET); }
        public static void opacity(MemorySegment seg, float v) { seg.set(F32, OPACITY_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_grid} (size=92, align=4). */
    public static final class OtSceneRecordGrid {
        private OtSceneRecordGrid() {}
        public static final int SIZE = 92;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long OPTIONS_OFFSET = 8L;
        public static final long COLUMN_COUNT_OFFSET = 84L;
        public static final long ROW_COUNT_OFFSET = 88L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static MemorySegment options(MemorySegment seg) { return seg.asSlice(OPTIONS_OFFSET, 76L); }
        public static int columnCount(MemorySegment seg) { return seg.get(I32, COLUMN_COUNT_OFFSET); }
        public static void columnCount(MemorySegment seg, int v) { seg.set(I32, COLUMN_COUNT_OFFSET, v); }
        public static int rowCount(MemorySegment seg) { return seg.get(I32, ROW_COUNT_OFFSET); }
        public static void rowCount(MemorySegment seg, int v) { seg.set(I32, ROW_COUNT_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_packed} (size=32, align=4). */
    public static final class OtSceneRecordPacked {
        private OtSceneRecordPacked() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long WIDTH_OFFSET = 16L;
        public static final long HEIGHT_OFFSET = 20L;
        public static final long BYTE_COUNT_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_supersample} (size=32, align=4). */
    public static final class OtSceneRecordSupersample {
        private OtSceneRecordSupersample() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long FORMAT_OFFSET = 16L;
        public static final long STRIDE_OFFSET = 20L;
        public static final long BYTE_COUNT_OFFSET = 24L;
        public static final long RESERVED_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int format(MemorySegment seg) { return seg.get(I32, FORMAT_OFFSET); }
        public static void format(MemorySegment seg, int v) { seg.set(I32, FORMAT_OFFSET, v); }
        public static int stride(MemorySegment seg) { return seg.get(I32, STRIDE_OFFSET); }
        public static void stride(MemorySegment seg, int v) { seg.set(I32, STRIDE_OFFSET, v); }
        public static int byteCount(MemorySegment seg) { return seg.get(I32, BYTE_COUNT_OFFSET); }
        public static void byteCount(MemorySegment seg, int v) { seg.set(I32, BYTE_COUNT_OFFSET, v); }
        public static int reserved(MemorySegment seg) { return seg.get(I32, RESERVED_OFFSET); }
        public static void reserved(MemorySegment seg, int v) { seg.set(I32, RESERVED_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_grayscale} (size=48, align=4). */
    public static final class OtSceneRecordGrayscale {
        private OtSceneRecordGrayscale() {}
        public static final int SIZE = 48;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long WIDTH_OFFSET = 16L;
        public static final long HEIGHT_OFFSET = 20L;
        public static final long FLAGS_OFFSET = 24L;
        public static final long SAMPLE_COUNT_OFFSET = 28L;
        public static final long FOREGROUND_OFFSET = 32L;
        public static final long BACKGROUND_OFFSET = 40L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int height(MemorySegment seg) { return seg.get(I32, HEIGHT_OFFSET); }
        public static void height(MemorySegment seg, int v) { seg.set(I32, HEIGHT_OFFSET, v); }
        public static int flags(MemorySegment seg) { return seg.get(I32, FLAGS_OFFSET); }
        public static void flags(MemorySegment seg, int v) { seg.set(I32, FLAGS_OFFSET, v); }
        public static int sampleCount(MemorySegment seg) { return seg.get(I32, SAMPLE_COUNT_OFFSET); }
        public static void sampleCount(MemorySegment seg, int v) { seg.set(I32, SAMPLE_COUNT_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_scene_record_color_matrix} (size=88, align=4). */
    public static final class OtSceneRecordColorMatrix {
        private OtSceneRecordColorMatrix() {}
        public static final int SIZE = 88;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long MATRIX_OFFSET = 8L;
        public static final long STRENGTH_OFFSET = 72L;
        public static final long CHANNEL_OFFSET = 76L;
        public static final long HAS_MASK_OFFSET = 80L;
        public static final long MASK_COUNT_OFFSET = 84L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static MemorySegment matrix(MemorySegment seg) { return seg.asSlice(MATRIX_OFFSET, 64L); }
        public static float matrixAt(MemorySegment seg, int i) { return seg.get(F32, MATRIX_OFFSET + (long) i * 4L); }
        public static void matrixAt(MemorySegment seg, int i, float v) { seg.set(F32, MATRIX_OFFSET + (long) i * 4L, v); }
        public static float strength(MemorySegment seg) { return seg.get(F32, STRENGTH_OFFSET); }
        public static void strength(MemorySegment seg, float v) { seg.set(F32, STRENGTH_OFFSET, v); }
        public static int channel(MemorySegment seg) { return seg.get(I32, CHANNEL_OFFSET); }
        public static void channel(MemorySegment seg, int v) { seg.set(I32, CHANNEL_OFFSET, v); }
        public static int hasMask(MemorySegment seg) { return seg.get(I32, HAS_MASK_OFFSET); }
        public static void hasMask(MemorySegment seg, int v) { seg.set(I32, HAS_MASK_OFFSET, v); }
        public static int maskCount(MemorySegment seg) { return seg.get(I32, MASK_COUNT_OFFSET); }
        public static void maskCount(MemorySegment seg, int v) { seg.set(I32, MASK_COUNT_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_view} (size=32, align=8). */
    public static final class OtSceneRecordView {
        private OtSceneRecordView() {}
        public static final int SIZE = 32;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long SOURCE_OFFSET = 8L;
        public static final long X_OFFSET = 24L;
        public static final long Y_OFFSET = 28L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static MemorySegment source(MemorySegment seg) { return seg.asSlice(SOURCE_OFFSET, 16L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
    }

    /** C struct {@code ot_scene_record_image} (size=88, align=8). */
    public static final class OtSceneRecordImage {
        private OtSceneRecordImage() {}
        public static final int SIZE = 88;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long IMAGE_OFFSET = 8L;
        public static final long OPTIONS_OFFSET = 24L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static MemorySegment image(MemorySegment seg) { return seg.asSlice(IMAGE_OFFSET, 16L); }
        public static MemorySegment options(MemorySegment seg) { return seg.asSlice(OPTIONS_OFFSET, 64L); }
    }

    /** C struct {@code ot_scene_record_unicode} (size=56, align=8). */
    public static final class OtSceneRecordUnicode {
        private OtSceneRecordUnicode() {}
        public static final int SIZE = 56;
        public static final int ALIGNMENT = 8;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long UNICODE_OFFSET = 8L;
        public static final long INDEX_OFFSET = 24L;
        public static final long X_OFFSET = 28L;
        public static final long Y_OFFSET = 32L;
        public static final long ATTRIBUTES_OFFSET = 36L;
        public static final long FOREGROUND_OFFSET = 40L;
        public static final long BACKGROUND_OFFSET = 48L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static MemorySegment unicode(MemorySegment seg) { return seg.asSlice(UNICODE_OFFSET, 16L); }
        public static int index(MemorySegment seg) { return seg.get(I32, INDEX_OFFSET); }
        public static void index(MemorySegment seg, int v) { seg.set(I32, INDEX_OFFSET, v); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_scene_cell} (size=24, align=4). */
    public static final class OtSceneCell {
        private OtSceneCell() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long CHARACTER_OFFSET = 0L;
        public static final long ATTRIBUTES_OFFSET = 4L;
        public static final long FOREGROUND_OFFSET = 8L;
        public static final long BACKGROUND_OFFSET = 16L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static int character(MemorySegment seg) { return seg.get(I32, CHARACTER_OFFSET); }
        public static void character(MemorySegment seg, int v) { seg.set(I32, CHARACTER_OFFSET, v); }
        public static int attributes(MemorySegment seg) { return seg.get(I32, ATTRIBUTES_OFFSET); }
        public static void attributes(MemorySegment seg, int v) { seg.set(I32, ATTRIBUTES_OFFSET, v); }
        public static MemorySegment foreground(MemorySegment seg) { return seg.asSlice(FOREGROUND_OFFSET, 8L); }
        public static short foregroundAt(MemorySegment seg, int i) { return seg.get(U16, FOREGROUND_OFFSET + (long) i * 2L); }
        public static void foregroundAt(MemorySegment seg, int i, short v) { seg.set(U16, FOREGROUND_OFFSET + (long) i * 2L, v); }
        public static void foreground(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, FOREGROUND_OFFSET, w0);
            seg.set(U16, FOREGROUND_OFFSET + 2L, w1);
            seg.set(U16, FOREGROUND_OFFSET + 4L, w2);
            seg.set(U16, FOREGROUND_OFFSET + 6L, w3);
        }
        public static MemorySegment background(MemorySegment seg) { return seg.asSlice(BACKGROUND_OFFSET, 8L); }
        public static short backgroundAt(MemorySegment seg, int i) { return seg.get(U16, BACKGROUND_OFFSET + (long) i * 2L); }
        public static void backgroundAt(MemorySegment seg, int i, short v) { seg.set(U16, BACKGROUND_OFFSET + (long) i * 2L, v); }
        public static void background(MemorySegment seg, short w0, short w1, short w2, short w3) {
            seg.set(U16, BACKGROUND_OFFSET, w0);
            seg.set(U16, BACKGROUND_OFFSET + 2L, w1);
            seg.set(U16, BACKGROUND_OFFSET + 4L, w2);
            seg.set(U16, BACKGROUND_OFFSET + 6L, w3);
        }
    }

    /** C struct {@code ot_scene_record_cells} (size=24, align=4). */
    public static final class OtSceneRecordCells {
        private OtSceneRecordCells() {}
        public static final int SIZE = 24;
        public static final int ALIGNMENT = 4;
        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);

        public static final long HEADER_OFFSET = 0L;
        public static final long X_OFFSET = 8L;
        public static final long Y_OFFSET = 12L;
        public static final long WIDTH_OFFSET = 16L;
        public static final long COUNT_OFFSET = 20L;

        public static MemorySegment init(MemorySegment seg) {
            seg.fill((byte) 0);
            return seg;
        }

        public static MemorySegment allocate(SegmentAllocator allocator) {
            return init(allocator.allocate(SIZE, ALIGNMENT));
        }

        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {
            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);
            array.fill((byte) 0);
            return array;
        }

        public static MemorySegment slice(MemorySegment array, long index) {
            return array.asSlice(index * SIZE, SIZE);
        }

        public static MemorySegment header(MemorySegment seg) { return seg.asSlice(HEADER_OFFSET, 8L); }
        public static int x(MemorySegment seg) { return seg.get(I32, X_OFFSET); }
        public static void x(MemorySegment seg, int v) { seg.set(I32, X_OFFSET, v); }
        public static int y(MemorySegment seg) { return seg.get(I32, Y_OFFSET); }
        public static void y(MemorySegment seg, int v) { seg.set(I32, Y_OFFSET, v); }
        public static int width(MemorySegment seg) { return seg.get(I32, WIDTH_OFFSET); }
        public static void width(MemorySegment seg, int v) { seg.set(I32, WIDTH_OFFSET, v); }
        public static int count(MemorySegment seg) { return seg.get(I32, COUNT_OFFSET); }
        public static void count(MemorySegment seg, int v) { seg.set(I32, COUNT_OFFSET, v); }
    }

}
