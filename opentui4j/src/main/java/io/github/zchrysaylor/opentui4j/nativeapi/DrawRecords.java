package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawBox;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawCell;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawClear;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawCompose;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawFill;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawHeader;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtBufferDrawTextRecord;
import java.lang.foreign.MemorySegment;

/**
 * Direct-to-segment encoders for {@code ot_buffer_draw} records, shared by paint recordings ({@link Recorder}) and
 * offscreen buffers ({@link Buffer}) without intermediate heap {@code byte[]} allocations.
 */
final class DrawRecords {
    private DrawRecords() {}

    static void checkText(byte[] text, byte[] bottom) {
        checkTextLength(text.length, bottom.length);
    }

    static void checkTextLength(int textLength, int bottomLength) {
        int max = OpenTuiConstants.OT_BUFFER_TEXT_BYTES_MAX;
        if (textLength > max || bottomLength > max) {
            throw OpenTuiException.usage("drawn text exceeds OT_BUFFER_TEXT_BYTES_MAX");
        }
    }

    private static void initHeader(MemorySegment target, long base, int size, int operation) {
        target.asSlice(base, size).fill((byte) 0);
        target.set(Native.U32, base, size);
        target.set(Native.U32, base + 4, Native.ABI);
        target.set(Native.U32, base + OtBufferDrawHeader.OPERATION_OFFSET, operation);
    }

    static int writeClear(MemorySegment target, long base, Color background) {
        initHeader(target, base, OtBufferDrawClear.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_CLEAR);
        Native.color(target, base + OtBufferDrawClear.BACKGROUND_OFFSET, background);
        return OtBufferDrawClear.SIZE;
    }

    static int writeFill(MemorySegment target, long base, int x, int y, int width, int height, Color background) {
        initHeader(target, base, OtBufferDrawFill.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_FILL);
        target.set(Native.U32, base + OtBufferDrawFill.X_OFFSET, x);
        target.set(Native.U32, base + OtBufferDrawFill.Y_OFFSET, y);
        target.set(Native.U32, base + OtBufferDrawFill.WIDTH_OFFSET, width);
        target.set(Native.U32, base + OtBufferDrawFill.HEIGHT_OFFSET, height);
        Native.color(target, base + OtBufferDrawFill.BACKGROUND_OFFSET, background);
        return OtBufferDrawFill.SIZE;
    }

    /** A missing foreground draws in the default color; a missing background keeps the cells' background. */
    static int writeText(MemorySegment target, long base, int x, int y, Color fg, Color bg, Attributes attributes) {
        initHeader(target, base, OtBufferDrawTextRecord.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_TEXT);
        target.set(Native.U32, base + OtBufferDrawTextRecord.X_OFFSET, x);
        target.set(Native.U32, base + OtBufferDrawTextRecord.Y_OFFSET, y);
        target.set(Native.U32, base + OtBufferDrawTextRecord.ATTRIBUTES_OFFSET, attrs(attributes));
        Native.color(target, base + OtBufferDrawTextRecord.FOREGROUND_OFFSET, fg == null ? Color.DEFAULT_FG : fg);
        if (bg != null) {
            Native.color(target, base + OtBufferDrawTextRecord.BACKGROUND_OFFSET, bg);
            target.set(Native.U32, base + OtBufferDrawHeader.FLAGS_OFFSET, OpenTuiConstants.OT_BUFFER_DRAW_HAS_BACKGROUND);
        }
        return OtBufferDrawTextRecord.SIZE;
    }

    static int writeCell(MemorySegment target, long base, int x, int y, int codePoint, Color fg, Color bg,
            Attributes attributes, boolean blend) {
        initHeader(target, base, OtBufferDrawCell.SIZE,
                blend ? OpenTuiConstants.OT_BUFFER_DRAW_CELL_BLEND : OpenTuiConstants.OT_BUFFER_DRAW_CELL);
        target.set(Native.U32, base + OtBufferDrawCell.X_OFFSET, x);
        target.set(Native.U32, base + OtBufferDrawCell.Y_OFFSET, y);
        target.set(Native.U32, base + OtBufferDrawCell.CHARACTER_OFFSET, codePoint);
        target.set(Native.U32, base + OtBufferDrawCell.ATTRIBUTES_OFFSET, attrs(attributes));
        Native.color(target, base + OtBufferDrawCell.FOREGROUND_OFFSET, fg == null ? Color.DEFAULT_FG : fg);
        Native.color(target, base + OtBufferDrawCell.BACKGROUND_OFFSET, bg == null ? Color.TRANSPARENT : bg);
        return OtBufferDrawCell.SIZE;
    }

    static int writeBox(MemorySegment target, long base, int x, int y, int width, int height, Sides sides,
            BorderStyle style, Color borderColor, Color background, boolean fill, Alignment titleAlignment,
            Alignment bottomTitleAlignment, Color titleColor) {
        int[] chars = style.chars();
        if (chars.length != 11) {
            throw OpenTuiException.usage("border glyphs are 11 code points, got " + chars.length);
        }
        initHeader(target, base, OtBufferDrawBox.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_BOX);
        int packed = sides.bits() | (fill ? 1 << 4 : 0) | (titleAlignment.raw() << 5)
                | (bottomTitleAlignment.raw() << 7);
        target.set(Native.U32, base + OtBufferDrawBox.X_OFFSET, x);
        target.set(Native.U32, base + OtBufferDrawBox.Y_OFFSET, y);
        target.set(Native.U32, base + OtBufferDrawBox.WIDTH_OFFSET, width);
        target.set(Native.U32, base + OtBufferDrawBox.HEIGHT_OFFSET, height);
        target.set(Native.U32, base + OtBufferDrawBox.PACKED_OPTIONS_OFFSET, packed);
        Native.color(target, base + OtBufferDrawBox.FOREGROUND_OFFSET, borderColor);
        Native.color(target, base + OtBufferDrawBox.BACKGROUND_OFFSET, background);
        Native.color(target, base + OtBufferDrawBox.TITLE_COLOR_OFFSET, titleColor == null ? borderColor : titleColor);
        for (int i = 0; i < 11; i++) {
            target.set(Native.U32, base + OtBufferDrawBox.BORDER_CHARS_OFFSET + 4L * i, chars[i]);
        }
        return OtBufferDrawBox.SIZE;
    }

    /** Copies a whole source buffer with its top-left cell at a position. */
    static int writeCompose(MemorySegment target, long base, int x, int y) {
        initHeader(target, base, OtBufferDrawCompose.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_COMPOSE);
        target.set(Native.U32, base + OtBufferDrawCompose.X_OFFSET, x);
        target.set(Native.U32, base + OtBufferDrawCompose.Y_OFFSET, y);
        return OtBufferDrawCompose.SIZE;
    }

    static int attrs(Attributes attributes) {
        return attributes == null ? 0 : attributes.bits();
    }
}
