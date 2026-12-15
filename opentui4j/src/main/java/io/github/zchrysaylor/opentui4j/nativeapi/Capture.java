package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferLeaseSnapshot;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A copy of a frame's or buffer's cells. Graphemes are resolved natively, so pooled graphemes (emoji sequences,
 * combining marks) come back whole, and the continuation cells of wide characters have an empty symbol.
 */
public record Capture(int width, int height, List<Cell> cells) {
    public Capture {
        cells = List.copyOf(cells);
    }

    /** The cell at column {@code x} and row {@code y}, or {@code null} outside the capture. */
    public Cell cell(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return null;
        }
        return cells.get(y * width + x);
    }

    /** One row's text, with trailing spaces kept. Empty outside the capture. */
    public String row(int y) {
        if (y < 0 || y >= height) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int x = 0; x < width; x++) {
            out.append(cells.get(y * width + x).symbol());
        }
        return out.toString();
    }

    /** Every row's text joined with newlines, with trailing spaces removed from each row. */
    public String text() {
        List<String> rows = new ArrayList<>(height);
        for (int y = 0; y < height; y++) {
            rows.add(row(y).stripTrailing());
        }
        return String.join("\n", rows);
    }

    @Override
    public String toString() {
        return text();
    }

    /** Reads a live lease's cells, then releases the lease. */
    static Capture fromLease(Context context, MemorySegment ctx, MemorySegment snapshot) {
        MemorySegment lease = snapshot.asSlice(OtBufferLeaseSnapshot.LEASE_OFFSET, 16);
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            int width = snapshot.get(Native.U32, OtBufferLeaseSnapshot.WIDTH_OFFSET);
            int height = snapshot.get(Native.U32, OtBufferLeaseSnapshot.HEIGHT_OFFSET);
            int count = Math.multiplyExact(width, height);
            MemorySegment size = Native.u32Out(scratch);
            OpenTuiException.check("ot_buffer_lease_get_real_char_size",
                    OpenTuiSymbols.ot_buffer_lease_get_real_char_size(ctx, lease, 0, size));
            int byteCount = Native.u32(size);
            MemorySegment bytes = byteCount > 0 ? scratch.allocate(byteCount, 8) : Native.EMPTY_SEGMENT;
            MemorySegment lengths = count > 0 ? scratch.allocate(count, 8) : Native.EMPTY_SEGMENT;
            MemorySegment written = Native.u32Out(scratch);
            OpenTuiException.check("ot_buffer_lease_write_resolved_chars",
                    OpenTuiSymbols.ot_buffer_lease_write_resolved_chars(ctx, lease, bytes, byteCount, 0, lengths,
                            count, written));
            byte[] utf8 = Native.toArray(bytes, Math.min(Native.u32(written), byteCount));
            long cellBytes = (long) count * 8;
            MemorySegment fg = MemorySegment.ofAddress(snapshot.get(Native.U64, OtBufferLeaseSnapshot.FG_PTR_OFFSET))
                    .reinterpret(cellBytes);
            MemorySegment bg = MemorySegment.ofAddress(snapshot.get(Native.U64, OtBufferLeaseSnapshot.BG_PTR_OFFSET))
                    .reinterpret(cellBytes);
            MemorySegment attributes = MemorySegment.ofAddress(
                    snapshot.get(Native.U64, OtBufferLeaseSnapshot.ATTRIBUTES_PTR_OFFSET)).reinterpret((long) count * 4);
            List<Cell> cells = new ArrayList<>(count);
            int offset = 0;
            for (int i = 0; i < count; i++) {
                int length = Byte.toUnsignedInt(lengths.get(Native.U8, i));
                int end = Math.min(offset + length, utf8.length);
                String symbol = new String(utf8, offset, end - offset, StandardCharsets.UTF_8);
                offset = end;
                int packed = attributes.get(Native.U32, (long) i * 4);
                cells.add(new Cell(symbol, Color.readFrom(fg, (long) i * 8), Color.readFrom(bg, (long) i * 8),
                        Attributes.fromPacked(packed), Attributes.linkIdFromPacked(packed)));
            }
            return new Capture(width, height, Collections.unmodifiableList(cells));
        } finally {
            try {
                Native.cleanup("ot_buffer_lease_release", OpenTuiSymbols.ot_buffer_lease_release(ctx, lease));
            } finally {
                scratch.reset(mark);
            }
        }
    }
}
