package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.style.Span;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtEditBufferOptions;
import io.opentui.sys.OpenTuiStructs.OtEditorStyle;
import io.opentui.sys.OpenTuiStructs.OtTextBufferInfo;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.List;

/** Shared, read-only styled text. {@link TextView}s of it wrap and scroll independently. */
public final class TextBuffer extends NativeResource {
    private TextBuffer(Context context, MemorySegment handle) {
        super(context, handle);
    }

    public static TextBuffer create(Context context, WidthMethod widthMethod) {
        return create(context, widthMethod, 0);
    }

    /** Like {@link #create}, but measures with the width method of the Session whose scene shows it. */
    public static TextBuffer following(Context context, WidthMethod widthMethod) {
        return create(context, widthMethod, OpenTuiConstants.OT_EDIT_BUFFER_FOLLOW_SESSION_WIDTH);
    }

    private static TextBuffer create(Context context, WidthMethod widthMethod, int flags) {
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment options = OtEditBufferOptions.allocate(arena);
            options.set(Native.U32, OtEditBufferOptions.WIDTH_METHOD_OFFSET, widthMethod.raw());
            options.set(Native.U32, OtEditBufferOptions.FLAGS_OFFSET, flags);
            OpenTuiException.check("ot_text_buffer_create", OpenTuiSymbols.ot_text_buffer_create(context.raw(), options, handle));
        }
        return new TextBuffer(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_text_buffer_destroy", OpenTuiSymbols.ot_text_buffer_destroy(ctx, handle));
    }

    public void setText(String text) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_text_buffer_set_text",
                    OpenTuiSymbols.ot_text_buffer_set_text(ctx(), h(), Native.bytes(arena, bytes), bytes.length));
        }
    }

    /** Appends text with the default style. */
    public void append(String text) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_text_buffer_append",
                    OpenTuiSymbols.ot_text_buffer_append(ctx(), h(), Native.bytes(arena, bytes), bytes.length));
        }
    }

    /** Removes all text; {@code reset} also drops styles and highlights. */
    public void clear(boolean reset) {
        OpenTuiException.check("ot_text_buffer_clear", OpenTuiSymbols.ot_text_buffer_clear(ctx(), h(), Native.bool(reset)));
    }

    /** Replaces the text with styled spans. Links become OSC 8 hyperlinks. */
    public void setSpans(List<Span> spans) {
        try (Arena arena = Arena.ofConfined()) {
            SpanEncoding encoded = SpanEncoding.encode(arena, spans, true);
            OpenTuiException.check("ot_text_buffer_set_styled_text", OpenTuiSymbols.ot_text_buffer_set_styled_text(
                    ctx(), h(), Native.bytes(arena, encoded.bytes), encoded.bytes.length, encoded.chunks,
                    encoded.chunkCount, Native.bytes(arena, encoded.urls), encoded.urls.length));
        }
    }

    public void setSyntaxStyle(SyntaxStyle style) {
        OpenTuiException.check("ot_text_buffer_set_syntax_style", OpenTuiSymbols.ot_text_buffer_set_syntax_style(
                ctx(), h(), style == null ? MemorySegment.NULL : style.h()));
    }

    public String text() {
        return Native.readString("ot_text_buffer_get_text",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_text_buffer_get_text(ctx(), h(), bytes, capacity, length));
    }

    public TextBufferInfo info() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtTextBufferInfo.allocate(arena);
            OpenTuiException.check("ot_text_buffer_get_info", OpenTuiSymbols.ot_text_buffer_get_info(ctx(), h(), raw));
            return new TextBufferInfo(raw.get(Native.U64, OtTextBufferInfo.CONTENT_EPOCH_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.BYTE_COUNT_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.TEXT_LENGTH_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.TAB_WIDTH_OFFSET));
        }
    }

    /** Colors and attributes for text without its own style; {@code null} colors stay unset. */
    public void setDefaults(Color fg, Color bg, Attributes attributes) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorStyle.allocate(arena);
            EditorStyles.encode(raw, fg, bg, attributes);
            OpenTuiException.check("ot_text_buffer_set_defaults",
                    OpenTuiSymbols.ot_text_buffer_set_defaults(ctx(), h(), EditorStyles.DEFAULTS_MASK, raw));
        }
    }

    public void setTabWidth(int width) {
        OpenTuiException.check("ot_text_buffer_set_tab_width", OpenTuiSymbols.ot_text_buffer_set_tab_width(ctx(), h(), width));
    }

    public void setWidthMethod(WidthMethod widthMethod) {
        OpenTuiException.check("ot_text_buffer_set_width_method",
                OpenTuiSymbols.ot_text_buffer_set_width_method(ctx(), h(), widthMethod.raw()));
    }
}
