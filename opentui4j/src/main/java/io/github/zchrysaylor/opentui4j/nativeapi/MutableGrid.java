package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
import io.github.zchrysaylor.opentui4j.post.Filter;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawCell;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferLeaseSnapshot;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Direct access to a frame's or buffer's native cells, lent by {@link Draft#withNextBuffer} and
 * {@link Buffer#withCells} for the length of one call. Using it afterwards throws {@link IllegalStateException}.
 *
 * <p>It is also a {@link Filter.Surface}, so existing filters can run on it. Coordinates outside the grid throw
 * {@link IndexOutOfBoundsException}.
 */
public final class MutableGrid implements Filter.Surface {
    /** What {@link #codePoint} returns for a cell that does not hold a single code point. */
    public static final int NOT_A_CODE_POINT = -1;

    private final Context context;
    private final MemorySegment target;
    private final MemorySegment frame;
    private final MemorySegment.Scope scope;
    private final int width;
    private final int height;
    private final MemorySegment chars;
    private final MemorySegment fg;
    private final MemorySegment bg;
    private final MemorySegment attributes;

    private MutableGrid(Context context, MemorySegment target, MemorySegment frame, MemorySegment snapshot,
            Arena arena) {
        this.context = context;
        this.target = target;
        this.frame = frame;
        this.scope = arena.scope();
        this.width = OtBufferLeaseSnapshot.width(snapshot);
        this.height = OtBufferLeaseSnapshot.height(snapshot);
        long cells = (long) width * height;
        this.chars = plane(OtBufferLeaseSnapshot.charPtr(snapshot), cells * 4, arena);
        this.fg = plane(OtBufferLeaseSnapshot.fgPtr(snapshot), cells * 8, arena);
        this.bg = plane(OtBufferLeaseSnapshot.bgPtr(snapshot), cells * 8, arena);
        this.attributes = plane(OtBufferLeaseSnapshot.attributesPtr(snapshot), cells * 4, arena);
    }

    private static MemorySegment plane(long address, long byteSize, Arena arena) {
        return MemorySegment.ofAddress(address).reinterpret(byteSize, arena, null);
    }

    /** Lends the leased cells to {@code action}, then revokes the grid and releases the lease. */
    static void lend(Context context, MemorySegment ctx, MemorySegment target, MemorySegment frame,
            MemorySegment snapshot, Consumer<MutableGrid> action) {
        MemorySegment lease = OtBufferLeaseSnapshot.lease(snapshot);
        try (Arena arena = Arena.ofConfined()) {
            action.accept(new MutableGrid(context, target, frame, snapshot, arena));
        } finally {
            Native.cleanup("ot_buffer_lease_release", OpenTuiSymbols.ot_buffer_lease_release(ctx, lease));
        }
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    private long index(int x, int y) {
        return (long) Objects.checkIndex(y, height) * width + Objects.checkIndex(x, width);
    }

    private static boolean isScalar(int raw) {
        return (raw & OpenTuiConstants.OT_CELL_CHAR_KIND_MASK) == 0;
    }

    /**
     * The cell's code point, 0 for a cell never written, or {@link #NOT_A_CODE_POINT} for part of a wide or
     * multi-code-point glyph and for an image cell.
     */
    @Override
    public int codePoint(int x, int y) {
        int raw = chars.get(Native.U32, index(x, y) * 4);
        return isScalar(raw) ? raw : NOT_A_CODE_POINT;
    }

    /**
     * Replaces the cell's character with one that is a single cell wide, or 0 for none, keeping its colors and
     * attributes. Replacing part of a wide glyph clears the rest of the glyph, and such a cell loses its hyperlink.
     *
     * @throws IllegalArgumentException if {@code cp} is a surrogate, a control character, or not a code point
     * @throws OpenTuiException if the cell holds an image or a glyph in a frame with images
     */
    @Override
    public void setCodePoint(int x, int y, int cp) {
        if (!Character.isValidCodePoint(cp) || (cp >= Character.MIN_SURROGATE && cp <= Character.MAX_SURROGATE)
                || (cp != 0 && Character.isISOControl(cp))) {
            throw new IllegalArgumentException("not a printable code point: 0x" + Integer.toHexString(cp));
        }
        long offset = index(x, y) * 4;
        if (isScalar(chars.get(Native.U32, offset))) {
            chars.set(Native.U32, offset, cp);
            return;
        }
        // Native code counts references to pooled glyphs, so only a checked draw may replace one.
        MemorySegment ctx = context.raw();
        Color oldFg = fg(x, y);
        Color oldBg = bg(x, y);
        Attributes oldAttributes = attributes(x, y);
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment record = scratch.allocate(OtBufferDrawCell.SIZE, 8);
            DrawRecords.writeCell(record, 0, x, y, cp, oldFg, oldBg, oldAttributes, false);
            OpenTuiException.check("ot_buffer_draw", OpenTuiSymbols.ot_buffer_draw(ctx, target, frame, record,
                    MemorySegment.NULL, Native.EMPTY_SEGMENT, 0, Native.EMPTY_SEGMENT, 0));
        } finally {
            scratch.reset(mark);
        }
    }

    @Override
    public Color fg(int x, int y) {
        return Native.color(fg, index(x, y) * 8);
    }

    @Override
    public void setFg(int x, int y, Color color) {
        Native.color(fg, index(x, y) * 8, color);
    }

    @Override
    public Color bg(int x, int y) {
        return Native.color(bg, index(x, y) * 8);
    }

    @Override
    public void setBg(int x, int y, Color color) {
        Native.color(bg, index(x, y) * 8, color);
    }

    @Override
    public Attributes attributes(int x, int y) {
        return Attributes.fromPacked(attributes.get(Native.U32, index(x, y) * 4));
    }

    /** Replaces the cell's text attributes, keeping its hyperlink. */
    @Override
    public void setAttributes(int x, int y, Attributes value) {
        long offset = index(x, y) * 4;
        int linkId = Attributes.linkIdFromPacked(attributes.get(Native.U32, offset));
        attributes.set(Native.U32, offset, value.packWithLink(linkId));
    }

    private void checkLive() {
        if (!scope.isAlive()) {
            throw new IllegalStateException("MutableGrid lease has been released");
        }
    }

    @Override
    public void colorMatrix(ColorMatrix matrix) {
        checkLive();
        applyColorMatrix(context, target, frame, matrix, null);
    }

    /** Transforms cells with {@code matrix}, each weighted by {@code weight}; weights above 1 count as 1. */
    @Override
    public void colorMatrixWeighted(ColorMatrix matrix, Filter.CellWeight weight) {
        checkLive();
        float[] mask = new float[Math.multiplyExact(Math.multiplyExact(width, height), 3)];
        int count = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float value = weight.weight(x, y);
                if (value > 0) {
                    mask[count++] = x;
                    mask[count++] = y;
                    mask[count++] = Math.min(1f, value);
                }
            }
        }
        if (count > 0) {
            applyColorMatrix(context, target, frame, matrix, Arrays.copyOf(mask, count));
        }
    }

    /** Runs {@code ot_buffer_color_matrix} on a buffer, or on a session's draft {@code frame}. */
    static void applyColorMatrix(Context context, MemorySegment target, MemorySegment frame, ColorMatrix matrix,
            float[] mask) {
        MemorySegment ctx = context.raw();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment flat = scratch.allocate(64, 4);
            matrix.writeTo(flat, 0);
            MemorySegment maskSegment = MemorySegment.NULL;
            int maskCount = 0;
            if (mask != null) {
                maskSegment = mask.length > 0 ? scratch.allocate(4L * mask.length, 4) : Native.EMPTY_SEGMENT;
                if (mask.length > 0) {
                    MemorySegment.copy(mask, 0, maskSegment, Native.F32, 0, mask.length);
                }
                maskCount = mask.length;
            }
            MemorySegment strength = scratch.allocate(4, 4);
            strength.set(Native.F32, 0, matrix.strength());
            OpenTuiException.check("ot_buffer_color_matrix", OpenTuiSymbols.ot_buffer_color_matrix(ctx, target, frame,
                    flat, 16, maskSegment, maskCount, strength, matrix.channels().raw()));
        } finally {
            scratch.reset(mark);
        }
    }
}
