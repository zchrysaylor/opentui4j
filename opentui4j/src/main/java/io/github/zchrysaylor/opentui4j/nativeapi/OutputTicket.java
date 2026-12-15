package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtOutputTicket;
import java.lang.foreign.MemorySegment;

/**
 * A copy of queued output the host must deliver, then complete exactly once with
 * {@link Session#completeOutput(OutputTicket, boolean)}.
 */
public final class OutputTicket {
    final MemorySegment raw;
    private boolean completed;

    OutputTicket(MemorySegment raw) {
        this.raw = raw;
    }

    /** The number of bytes copied. */
    public int length() {
        return raw.get(Native.U32, OtOutputTicket.BYTE_COUNT_OFFSET);
    }

    public boolean isEmpty() {
        return length() == 0;
    }

    public boolean isCompleted() {
        return completed;
    }

    void markCompleted() {
        completed = true;
    }

    @Override
    public String toString() {
        return "OutputTicket[" + length() + " bytes" + (completed ? ", completed" : "") + "]";
    }
}
