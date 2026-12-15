package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorStyle;
import java.lang.foreign.MemorySegment;

/** {@code ot_editor_style} encoding shared by edit buffers, text buffers, and syntax styles. */
final class EditorStyles {
    static final int DEFAULTS_MASK = OpenTuiConstants.OT_EDITOR_STYLE_FOREGROUND
            | OpenTuiConstants.OT_EDITOR_STYLE_BACKGROUND | OpenTuiConstants.OT_EDITOR_STYLE_ATTRIBUTES;

    private EditorStyles() {}

    /** Colors and attributes; {@code null} colors stay unset. */
    static void encode(MemorySegment raw, Color fg, Color bg, Attributes attributes) {
        int flags = OpenTuiConstants.OT_EDITOR_STYLE_ATTRIBUTES;
        raw.set(Native.U32, OtEditorStyle.ATTRIBUTES_OFFSET, DrawRecords.attrs(attributes));
        if (fg != null) {
            flags |= OpenTuiConstants.OT_EDITOR_STYLE_FOREGROUND;
            Native.color(raw, OtEditorStyle.FOREGROUND_OFFSET, fg);
        }
        if (bg != null) {
            flags |= OpenTuiConstants.OT_EDITOR_STYLE_BACKGROUND;
            Native.color(raw, OtEditorStyle.BACKGROUND_OFFSET, bg);
        }
        raw.set(Native.U32, OtEditorStyle.FLAGS_OFFSET, flags);
    }

    /**
     * Encodes default colors and attributes, as {@link #encode} does, and passes them to a buffer's
     * {@code set_defaults} call, which applies them under {@link #DEFAULTS_MASK}.
     */
    static void setDefaults(Context context, String operation, Color fg, Color bg, Attributes attributes,
            Native.OutCall call) {
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorStyle.allocate(scratch);
            encode(raw, fg, bg, attributes);
            OpenTuiException.check(operation, call.call(raw));
        } finally {
            scratch.reset(mark);
        }
    }

    /** A style that supplies exactly its own attributes, as a registered name or a mark's style value. */
    static void encodeSupplied(MemorySegment raw, Color fg, Color bg, Attributes attributes) {
        encode(raw, fg, bg, attributes);
        int bits = DrawRecords.attrs(attributes);
        raw.set(Native.U32, OtEditorStyle.FLAGS_OFFSET,
                raw.get(Native.U32, OtEditorStyle.FLAGS_OFFSET) | OpenTuiConstants.OT_EDITOR_STYLE_ATTRIBUTE_MASK);
        raw.set(Native.U32, OtEditorStyle.ATTRIBUTES_OFFSET, bits | (bits << 16));
    }
}
