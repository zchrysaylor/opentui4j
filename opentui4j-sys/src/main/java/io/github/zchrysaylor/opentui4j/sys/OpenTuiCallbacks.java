package io.github.zchrysaylor.opentui4j.sys;

import java.lang.foreign.Arena;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Factory for native upcall stubs corresponding to callback typedefs in {@code opentui.h}.
 *
 * <p>Every trampoline catches {@link Throwable} so a Java exception never unwinds across
 * native Zig/C stack frames (which {@code opentui.h} forbids as undefined behavior).
 */
public final class OpenTuiCallbacks {
    private static final Linker LINKER = Linker.nativeLinker();

    private OpenTuiCallbacks() {}

    /** Matches {@code ot_output_write_callback(void *user_data, const uint8_t *bytes, uint32_t byte_count) -> int64_t}. */
    @FunctionalInterface
    public interface OutputWriteCallback {
        long write(MemorySegment userData, MemorySegment bytes, int byteCount);
    }

    /** Matches {@code ot_scene_measure_callback(uint64_t context_id, uint32_t slot, uint32_t generation, float width, uint32_t width_mode, float height, uint32_t height_mode, ot_scene_measure_result *out)}. */
    @FunctionalInterface
    public interface SceneMeasureCallback {
        void measure(
            long contextId,
            int slot,
            int generation,
            float width,
            int widthMode,
            float height,
            int heightMode,
            MemorySegment outResult
        );
    }

    /** Matches {@code ot_edit_event_callback(uint64_t context_id, uint32_t slot, uint32_t generation, uint32_t event_kind)}. */
    @FunctionalInterface
    public interface EditEventCallback {
        void onEvent(long contextId, int slot, int generation, int eventKind);
    }

    private static final MethodHandle OUTPUT_WRITE_TRAMPOLINE;
    private static final MethodHandle SCENE_MEASURE_TRAMPOLINE;
    private static final MethodHandle EDIT_EVENT_TRAMPOLINE;

    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            OUTPUT_WRITE_TRAMPOLINE = lookup.findStatic(
                OpenTuiCallbacks.class,
                "invokeOutputWrite",
                MethodType.methodType(long.class, OutputWriteCallback.class, MemorySegment.class, MemorySegment.class, int.class)
            );
            SCENE_MEASURE_TRAMPOLINE = lookup.findStatic(
                OpenTuiCallbacks.class,
                "invokeSceneMeasure",
                MethodType.methodType(
                    void.class,
                    SceneMeasureCallback.class,
                    long.class,
                    int.class,
                    int.class,
                    float.class,
                    int.class,
                    float.class,
                    int.class,
                    MemorySegment.class
                )
            );
            EDIT_EVENT_TRAMPOLINE = lookup.findStatic(
                OpenTuiCallbacks.class,
                "invokeEditEvent",
                MethodType.methodType(void.class, EditEventCallback.class, long.class, int.class, int.class, int.class)
            );
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static MemorySegment outputWriteStub(OutputWriteCallback callback, Arena arena) {
        return LINKER.upcallStub(
            OUTPUT_WRITE_TRAMPOLINE.bindTo(callback),
            OpenTuiSymbols.CallbackDescriptors.OT_OUTPUT_WRITE_CALLBACK,
            arena
        );
    }

    public static MemorySegment sceneMeasureStub(SceneMeasureCallback callback, Arena arena) {
        return LINKER.upcallStub(
            SCENE_MEASURE_TRAMPOLINE.bindTo(callback),
            OpenTuiSymbols.CallbackDescriptors.OT_SCENE_MEASURE_CALLBACK,
            arena
        );
    }

    public static MemorySegment editEventStub(EditEventCallback callback, Arena arena) {
        return LINKER.upcallStub(
            EDIT_EVENT_TRAMPOLINE.bindTo(callback),
            OpenTuiSymbols.CallbackDescriptors.OT_EDIT_EVENT_CALLBACK,
            arena
        );
    }

    private static long invokeOutputWrite(
        OutputWriteCallback callback,
        MemorySegment userData,
        MemorySegment bytes,
        int byteCount
    ) {
        try {
            MemorySegment view = byteCount > 0 ? bytes.reinterpret(Integer.toUnsignedLong(byteCount)) : MemorySegment.NULL;
            return callback.write(userData, view, byteCount);
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    private static void invokeSceneMeasure(
        SceneMeasureCallback callback,
        long contextId,
        int slot,
        int generation,
        float width,
        int widthMode,
        float height,
        int heightMode,
        MemorySegment outResult
    ) {
        try {
            MemorySegment out = outResult.reinterpret(8L); // float[2]: width, height
            callback.measure(contextId, slot, generation, width, widthMode, height, heightMode, out);
        } catch (Throwable ignored) {
            // Never unwind through native frames
        }
    }

    private static void invokeEditEvent(
        EditEventCallback callback,
        long contextId,
        int slot,
        int generation,
        int eventKind
    ) {
        try {
            callback.onEvent(contextId, slot, generation, eventKind);
        } catch (Throwable ignored) {
            // Never unwind through native frames
        }
    }
}
