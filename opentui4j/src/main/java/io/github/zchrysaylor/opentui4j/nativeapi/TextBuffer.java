package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtHighlightRun;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtTextBufferInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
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
        MemorySegment ctx = context.raw();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        MemorySegment handle;
        try {
            MemorySegment options = Native.editBufferOptions(scratch, widthMethod, flags);
            handle = Native.createHandle(context, "ot_text_buffer_create",
                    out -> OpenTuiSymbols.ot_text_buffer_create(ctx, options, out));
        } finally {
            scratch.reset(mark);
        }
        return new TextBuffer(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_text_buffer_destroy", OpenTuiSymbols.ot_text_buffer_destroy(ctx, handle));
    }

    public void setText(String text) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Native.withText(context, "ot_text_buffer_set_text", text,
                (bytes, length) -> OpenTuiSymbols.ot_text_buffer_set_text(ctx, h, bytes, length));
    }

    /** Appends text with the default style. */
    public void append(String text) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Native.withText(context, "ot_text_buffer_append", text,
                (bytes, length) -> OpenTuiSymbols.ot_text_buffer_append(ctx, h, bytes, length));
    }

    /** Removes all text; {@code reset} also drops styles and highlights. */
    public void clear(boolean reset) {
        OpenTuiException.check("ot_text_buffer_clear", OpenTuiSymbols.ot_text_buffer_clear(ctx(), h(), Native.bool(reset)));
    }

    /** Replaces the text with styled spans. Links become OSC 8 hyperlinks. */
    public void setSpans(List<Span> spans) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            SpanEncoding encoded = SpanEncoding.encode(scratch, spans, true);
            OpenTuiException.check("ot_text_buffer_set_styled_text", OpenTuiSymbols.ot_text_buffer_set_styled_text(
                    ctx, h, encoded.bytes, encoded.byteLength, encoded.chunks, encoded.chunkCount, encoded.urls,
                    encoded.urlLength));
        } finally {
            scratch.reset(mark);
        }
    }

    public void setSyntaxStyle(SyntaxStyle style) {
        OpenTuiException.check("ot_text_buffer_set_syntax_style", OpenTuiSymbols.ot_text_buffer_set_syntax_style(
                ctx(), h(), opt(style)));
    }

    public String text() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_text_buffer_get_text",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_text_buffer_get_text(ctx, h, bytes, capacity, length));
    }

    public TextBufferInfo info() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtTextBufferInfo.allocate(scratch);
            OpenTuiException.check("ot_text_buffer_get_info", OpenTuiSymbols.ot_text_buffer_get_info(ctx, h, raw));
            return new TextBufferInfo(raw.get(Native.U64, OtTextBufferInfo.CONTENT_EPOCH_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.BYTE_COUNT_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.TEXT_LENGTH_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtTextBufferInfo.TAB_WIDTH_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Colors and attributes for text without its own style; {@code null} colors stay unset. */
    public void setDefaults(Color fg, Color bg, Attributes attributes) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        EditorStyles.setDefaults(context, "ot_text_buffer_set_defaults", fg, bg, attributes,
                raw -> OpenTuiSymbols.ot_text_buffer_set_defaults(ctx, h, EditorStyles.DEFAULTS_MASK, raw));
    }

    public void setTabWidth(int width) {
        OpenTuiException.check("ot_text_buffer_set_tab_width", OpenTuiSymbols.ot_text_buffer_set_tab_width(ctx(), h(), width));
    }

    public void setWidthMethod(WidthMethod widthMethod) {
        OpenTuiException.check("ot_text_buffer_set_width_method",
                OpenTuiSymbols.ot_text_buffer_set_width_method(ctx(), h(), widthMethod.raw()));
    }

    /**
     * Replaces highlight layer {@code layerId} over UTF-8 byte range {@code [startByte, endByte)} with sorted,
     * non-overlapping runs whose group sets come from {@link Context#internGroupSet(String)}.
     */
    public void setHighlightLayer(int layerId, int startByte, int endByte, int[] runStartBytes, int[] runEndBytes,
            int[] runGroupSets, int runCount) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        if (runCount == 0) {
            OpenTuiException.check("ot_text_buffer_set_layer", OpenTuiSymbols.ot_text_buffer_set_layer(
                    ctx, h, layerId, startByte, endByte, MemorySegment.NULL, 0));
            return;
        }
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment runs = scratch.allocate((long) runCount * OtHighlightRun.SIZE, OtHighlightRun.ALIGNMENT);
            for (int i = 0; i < runCount; i++) {
                long base = (long) i * OtHighlightRun.SIZE;
                runs.set(Native.U32, base + OtHighlightRun.START_BYTE_OFFSET, runStartBytes[i]);
                runs.set(Native.U32, base + OtHighlightRun.END_BYTE_OFFSET, runEndBytes[i]);
                runs.set(Native.U32, base + OtHighlightRun.GROUP_SET_OFFSET, runGroupSets[i]);
            }
            OpenTuiException.check("ot_text_buffer_set_layer", OpenTuiSymbols.ot_text_buffer_set_layer(
                    ctx, h, layerId, startByte, endByte, runs, runCount));
        } finally {
            scratch.reset(mark);
        }
    }
}
