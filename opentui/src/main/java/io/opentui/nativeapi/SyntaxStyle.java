package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.sys.OpenTuiStructs.OtEditorStyle;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/** A named-style table for edit and text buffer highlights, which several buffers can share. */
public final class SyntaxStyle extends NativeResource {
    private SyntaxStyle(Context context, MemorySegment handle) {
        super(context, handle);
    }

    public static SyntaxStyle create(Context context) {
        MemorySegment handle = Native.newHandle();
        OpenTuiException.check("ot_syntax_style_create", OpenTuiSymbols.ot_syntax_style_create(context.raw(), handle));
        return new SyntaxStyle(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_syntax_style_destroy", OpenTuiSymbols.ot_syntax_style_destroy(ctx, handle));
    }

    /** Defines or replaces a named style and returns its id for highlights. {@code null} colors stay unset. */
    public int register(String name, Color fg, Color bg, Attributes attributes) {
        byte[] bytes = Native.utf8(name);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorStyle.allocate(arena);
            EditorStyles.encodeSupplied(raw, fg, bg, attributes);
            MemorySegment id = Native.u32Out(arena);
            OpenTuiException.check("ot_syntax_style_register", OpenTuiSymbols.ot_syntax_style_register(ctx(), h(),
                    Native.bytes(arena, bytes), bytes.length, raw, id));
            return Native.u32(id);
        }
    }

    /** The id of a registered name, or 0 when the name is unknown. */
    public int resolve(String name) {
        byte[] bytes = Native.utf8(name);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment id = Native.u32Out(arena);
            OpenTuiException.check("ot_syntax_style_resolve",
                    OpenTuiSymbols.ot_syntax_style_resolve(ctx(), h(), Native.bytes(arena, bytes), bytes.length, id));
            return Native.u32(id);
        }
    }

    /** The number of registered names. */
    public int count() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = Native.u32Out(arena);
            OpenTuiException.check("ot_syntax_style_get_count", OpenTuiSymbols.ot_syntax_style_get_count(ctx(), h(), out));
            return Native.u32(out);
        }
    }
}
