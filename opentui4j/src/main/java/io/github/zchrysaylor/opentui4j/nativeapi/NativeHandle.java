package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtHandle;
import java.lang.foreign.MemorySegment;

/**
 * A copied {@code ot_handle} value: the owning Context's id, the slot, and its generation. Handles are
 * generation-checked by native code, so a stale value is rejected rather than misused.
 */
public record NativeHandle(long contextId, int slot, int generation) {
    public static final NativeHandle NONE = new NativeHandle(0, 0, 0);

    public static NativeHandle read(MemorySegment segment, long offset) {
        MemorySegment slice = segment.asSlice(offset, OtHandle.SIZE);
        return new NativeHandle(OtHandle.contextId(slice), OtHandle.slot(slice), OtHandle.generation(slice));
    }

    public void writeTo(MemorySegment segment, long offset) {
        MemorySegment slice = segment.asSlice(offset, OtHandle.SIZE);
        OtHandle.contextId(slice, contextId);
        OtHandle.slot(slice, slot);
        OtHandle.generation(slice, generation);
    }

    public boolean isNone() {
        return contextId == 0 && slot == 0 && generation == 0;
    }
}
