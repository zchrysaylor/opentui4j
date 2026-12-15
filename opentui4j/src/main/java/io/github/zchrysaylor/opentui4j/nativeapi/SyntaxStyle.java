package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorStyle;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;

/** A named-style table for edit and text buffer highlights, which several buffers can share. */
public final class SyntaxStyle extends NativeResource {
    private SyntaxStyle(Context context, MemorySegment handle) {
        super(context, handle);
    }

    public static SyntaxStyle create(Context context) {
        MemorySegment ctx = context.raw();
        MemorySegment handle = Native.createHandle(context, "ot_syntax_style_create",
                out -> OpenTuiSymbols.ot_syntax_style_create(ctx, out));
        return new SyntaxStyle(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_syntax_style_destroy", OpenTuiSymbols.ot_syntax_style_destroy(ctx, handle));
    }

    /** Defines or replaces a named style and returns its id for highlights. {@code null} colors stay unset. */
    public int register(String name, Color fg, Color bg, Attributes attributes) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        byte[] bytes = Native.utf8(name);
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtEditorStyle.allocate(scratch);
            EditorStyles.encodeSupplied(raw, fg, bg, attributes);
            MemorySegment id = Native.u32Out(scratch);
            OpenTuiException.check("ot_syntax_style_register", OpenTuiSymbols.ot_syntax_style_register(ctx, h,
                    Native.bytes(scratch, bytes), bytes.length, raw, id));
            return Native.u32(id);
        } finally {
            scratch.reset(mark);
        }
    }

    /** The id of a registered name, or 0 when the name is unknown. */
    public int resolve(String name) {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.withBytes(context, Native.utf8(name), (allocator, bytes, length) -> {
            MemorySegment id = Native.u32Out(allocator);
            OpenTuiException.check("ot_syntax_style_resolve",
                    OpenTuiSymbols.ot_syntax_style_resolve(ctx, h, bytes, length, id));
            return Native.u32(id);
        });
    }

    /** The number of registered names. */
    public int count() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.queryU32(context, "ot_syntax_style_get_count",
                out -> OpenTuiSymbols.ot_syntax_style_get_count(ctx, h, out));
    }
}
