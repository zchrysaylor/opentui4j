package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.BorderStyle;
import io.opentui.style.Color;
import io.opentui.style.Sides;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtBufferDrawBox;
import io.opentui.sys.OpenTuiStructs.OtBufferDrawCell;
import io.opentui.sys.OpenTuiStructs.OtBufferDrawClear;
import io.opentui.sys.OpenTuiStructs.OtBufferDrawCompose;
import io.opentui.sys.OpenTuiStructs.OtBufferDrawFill;
import io.opentui.sys.OpenTuiStructs.OtBufferDrawTextRecord;
import java.lang.foreign.MemorySegment;

/** {@code ot_buffer_draw} records, shared by paint recordings and offscreen buffers, as heap byte arrays. */
final class DrawRecords {
    private DrawRecords() {}

    static void checkText(byte[] text, byte[] bottom) {
        int max = OpenTuiConstants.OT_BUFFER_TEXT_BYTES_MAX;
        if (text.length > max || bottom.length > max) {
            throw OpenTuiException.usage("drawn text exceeds OT_BUFFER_TEXT_BYTES_MAX");
        }
    }

    private static MemorySegment record(int size, int operation) {
        MemorySegment record = MemorySegment.ofArray(new byte[size]);
        record.set(Native.U32, 0, size);
        record.set(Native.U32, 4, Native.ABI);
        record.set(Native.U32, 8, operation);
        return record;
    }

    private static byte[] bytes(MemorySegment record) {
        return (byte[]) record.heapBase().orElseThrow();
    }

    static byte[] clear(Color background) {
        MemorySegment record = record(OtBufferDrawClear.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_CLEAR);
        Native.color(record, OtBufferDrawClear.BACKGROUND_OFFSET, background);
        return bytes(record);
    }

    static byte[] fill(int x, int y, int width, int height, Color background) {
        MemorySegment record = record(OtBufferDrawFill.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_FILL);
        record.set(Native.U32, OtBufferDrawFill.X_OFFSET, x);
        record.set(Native.U32, OtBufferDrawFill.Y_OFFSET, y);
        record.set(Native.U32, OtBufferDrawFill.WIDTH_OFFSET, width);
        record.set(Native.U32, OtBufferDrawFill.HEIGHT_OFFSET, height);
        Native.color(record, OtBufferDrawFill.BACKGROUND_OFFSET, background);
        return bytes(record);
    }

    /** A missing foreground draws in the default color; a missing background keeps the cells' background. */
    static byte[] text(int x, int y, Color fg, Color bg, Attributes attributes) {
        MemorySegment record = record(OtBufferDrawTextRecord.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_TEXT);
        record.set(Native.U32, OtBufferDrawTextRecord.X_OFFSET, x);
        record.set(Native.U32, OtBufferDrawTextRecord.Y_OFFSET, y);
        record.set(Native.U32, OtBufferDrawTextRecord.ATTRIBUTES_OFFSET, attrs(attributes));
        Native.color(record, OtBufferDrawTextRecord.FOREGROUND_OFFSET, fg == null ? Color.DEFAULT_FG : fg);
        if (bg != null) {
            Native.color(record, OtBufferDrawTextRecord.BACKGROUND_OFFSET, bg);
            record.set(Native.U32, 12, OpenTuiConstants.OT_BUFFER_DRAW_HAS_BACKGROUND);
        }
        return bytes(record);
    }

    static byte[] cell(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes, boolean blend) {
        MemorySegment record = record(OtBufferDrawCell.SIZE,
                blend ? OpenTuiConstants.OT_BUFFER_DRAW_CELL_BLEND : OpenTuiConstants.OT_BUFFER_DRAW_CELL);
        record.set(Native.U32, OtBufferDrawCell.X_OFFSET, x);
        record.set(Native.U32, OtBufferDrawCell.Y_OFFSET, y);
        record.set(Native.U32, OtBufferDrawCell.CHARACTER_OFFSET, codePoint);
        record.set(Native.U32, OtBufferDrawCell.ATTRIBUTES_OFFSET, attrs(attributes));
        Native.color(record, OtBufferDrawCell.FOREGROUND_OFFSET, fg == null ? Color.DEFAULT_FG : fg);
        Native.color(record, OtBufferDrawCell.BACKGROUND_OFFSET, bg == null ? Color.TRANSPARENT : bg);
        return bytes(record);
    }

    static byte[] box(int x, int y, int width, int height, Sides sides, BorderStyle style, int[] borderChars,
            Color borderColor, Color background, boolean fill, Alignment titleAlignment,
            Alignment bottomTitleAlignment, Color titleColor) {
        MemorySegment record = record(OtBufferDrawBox.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_BOX);
        int packed = sides.bits() | (fill ? 1 << 4 : 0) | (titleAlignment.raw() << 5)
                | (bottomTitleAlignment.raw() << 7);
        record.set(Native.U32, OtBufferDrawBox.X_OFFSET, x);
        record.set(Native.U32, OtBufferDrawBox.Y_OFFSET, y);
        record.set(Native.U32, OtBufferDrawBox.WIDTH_OFFSET, width);
        record.set(Native.U32, OtBufferDrawBox.HEIGHT_OFFSET, height);
        record.set(Native.U32, OtBufferDrawBox.PACKED_OPTIONS_OFFSET, packed);
        Native.color(record, OtBufferDrawBox.FOREGROUND_OFFSET, borderColor);
        Native.color(record, OtBufferDrawBox.BACKGROUND_OFFSET, background);
        Native.color(record, OtBufferDrawBox.TITLE_COLOR_OFFSET, titleColor == null ? borderColor : titleColor);
        int[] chars = borderChars != null ? borderChars : style.chars();
        if (chars.length != 11) {
            throw OpenTuiException.usage("border glyphs are 11 code points, got " + chars.length);
        }
        for (int i = 0; i < 11; i++) {
            record.set(Native.U32, OtBufferDrawBox.BORDER_CHARS_OFFSET + 4L * i, chars[i]);
        }
        return bytes(record);
    }

    /** Copies a whole source buffer with its top-left cell at a position. */
    static byte[] compose(int x, int y) {
        MemorySegment record = record(OtBufferDrawCompose.SIZE, OpenTuiConstants.OT_BUFFER_DRAW_COMPOSE);
        record.set(Native.U32, OtBufferDrawCompose.X_OFFSET, x);
        record.set(Native.U32, OtBufferDrawCompose.Y_OFFSET, y);
        return bytes(record);
    }

    static int attrs(Attributes attributes) {
        return attributes == null ? 0 : attributes.bits();
    }
}
