package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.sys.OpenTuiStructs.OtMarkdownBlock;
import io.opentui.sys.OpenTuiStructs.OtMarkdownOptions;
import io.opentui.sys.OpenTuiStructs.OtMarkdownResult;
import io.opentui.sys.OpenTuiStructs.OtStyledTextChunk;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.List;

/** A streamed Markdown document of the native engine ({@code ot_markdown_*}). */
public final class MarkdownDoc extends NativeResource {
    private MarkdownDoc(Context context, MemorySegment handle) {
        super(context, handle);
    }

    public static MarkdownDoc create(Context context) {
        return create(context, 0, null);
    }

    /** A document with {@code OT_MD_*} {@code flags}, whose leaves resolve styles through {@code style}. */
    public static MarkdownDoc create(Context context, int flags, SyntaxStyle style) {
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_markdown_create",
                    OpenTuiSymbols.ot_markdown_create(context.raw(), options(arena, flags, style), handle));
        }
        return new MarkdownDoc(context, handle);
    }

    private static MemorySegment options(Arena arena, int flags, SyntaxStyle style) {
        MemorySegment raw = OtMarkdownOptions.allocate(arena);
        Native.header(raw, OtMarkdownOptions.SIZE);
        raw.set(Native.U32, OtMarkdownOptions.FLAGS_OFFSET, flags);
        if (style != null) {
            MemorySegment.copy(style.h(), 0, raw, OtMarkdownOptions.SYNTAX_STYLE_OFFSET, 16);
        }
        return raw;
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_markdown_destroy", OpenTuiSymbols.ot_markdown_destroy(ctx, handle));
    }

    @FunctionalInterface
    private interface Call {
        int run(MemorySegment out);
    }

    private static MarkdownResult call(String operation, Arena arena, Call call) {
        MemorySegment out = OtMarkdownResult.allocate(arena);
        OpenTuiException.check(operation, call.run(out));
        return new MarkdownResult(out.get(Native.U32, OtMarkdownResult.CHANGED_BLOCK_COUNT_OFFSET),
                out.get(Native.U32, OtMarkdownResult.COMMITTED_TOP_LEVEL_COUNT_OFFSET),
                out.get(Native.U32, OtMarkdownResult.REMOVED_FROM_INDEX_OFFSET));
    }

    public MarkdownResult setOptions(int flags, SyntaxStyle style) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = options(arena, flags, style);
            return call("ot_markdown_set_options", arena, out -> OpenTuiSymbols.ot_markdown_set_options(ctx(), h(), raw, out));
        }
    }

    /** Appends streamed source text. */
    public MarkdownResult append(String text) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment = Native.bytes(arena, bytes);
            return call("ot_markdown_append", arena,
                    out -> OpenTuiSymbols.ot_markdown_append(ctx(), h(), segment, bytes.length, out));
        }
    }

    /** Replaces the whole source. */
    public MarkdownResult set(String text) {
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment = Native.bytes(arena, bytes);
            return call("ot_markdown_set", arena, out -> OpenTuiSymbols.ot_markdown_set(ctx(), h(), segment, bytes.length, out));
        }
    }

    /** Ends the stream, committing every open block. */
    public MarkdownResult finish() {
        try (Arena arena = Arena.ofConfined()) {
            return call("ot_markdown_finish", arena, out -> OpenTuiSymbols.ot_markdown_finish(ctx(), h(), out));
        }
    }

    /** A copy of the source. */
    public String source() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment pointer = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment length = Native.u32Out(arena);
            OpenTuiException.check("ot_markdown_get_source", OpenTuiSymbols.ot_markdown_get_source(ctx(), h(), pointer, length));
            int count = Native.u32(length);
            if (count == 0) {
                return "";
            }
            return Native.string(pointer.get(ValueLayout.ADDRESS, 0).reinterpret(count), 0, count);
        }
    }

    /** The blocks changed since the last read, in document order, acknowledging them. */
    public List<MarkdownBlock> readChanges() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment length = Native.u32Out(arena);
            OpenTuiException.check("ot_markdown_read_changes",
                    OpenTuiSymbols.ot_markdown_read_changes(ctx(), h(), MemorySegment.NULL, 0, length));
            int count = Native.u32(length);
            if (count == 0) {
                return List.of();
            }
            MemorySegment blocks = OtMarkdownBlock.allocateArray(arena, count);
            OpenTuiException.check("ot_markdown_read_changes",
                    OpenTuiSymbols.ot_markdown_read_changes(ctx(), h(), blocks, count, length));
            int filled = Math.min(count, Native.u32(length));
            List<MarkdownBlock> out = new ArrayList<>(filled);
            for (int i = 0; i < filled; i++) {
                MemorySegment raw = OtMarkdownBlock.slice(blocks, i);
                out.add(new MarkdownBlock(raw.get(Native.U32, OtMarkdownBlock.INDEX_OFFSET),
                        raw.get(Native.U32, OtMarkdownBlock.PARENT_INDEX_OFFSET),
                        Short.toUnsignedInt(raw.get(Native.U16, OtMarkdownBlock.KIND_OFFSET)),
                        Short.toUnsignedInt(raw.get(Native.U16, OtMarkdownBlock.FLAGS_OFFSET)),
                        raw.get(Native.U32, OtMarkdownBlock.SOURCE_START_BYTE_OFFSET),
                        raw.get(Native.U32, OtMarkdownBlock.SOURCE_END_BYTE_OFFSET),
                        raw.get(Native.U32, OtMarkdownBlock.INFO_START_BYTE_OFFSET),
                        raw.get(Native.U32, OtMarkdownBlock.INFO_END_BYTE_OFFSET),
                        raw.get(Native.U32, OtMarkdownBlock.NUMBER_OFFSET)));
            }
            return List.copyOf(out);
        }
    }

    /** Inline leaf {@code index}'s source, without container markers. */
    public String readSource(int index) {
        return Native.readString("ot_markdown_read_source", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_markdown_read_source(ctx(), h(), index, bytes, capacity, length));
    }

    /** Leaf {@code index}'s parser output. */
    public MarkdownLeaf readLeaf(int index) {
        final String operation = "ot_markdown_read_leaf";
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment byteCount = Native.u32Out(arena);
            MemorySegment chunkCount = Native.u32Out(arena);
            MemorySegment urlCount = Native.u32Out(arena);
            OpenTuiException.check(operation, OpenTuiSymbols.ot_markdown_read_leaf(ctx(), h(), index,
                    MemorySegment.NULL, 0, byteCount, MemorySegment.NULL, MemorySegment.NULL, 0, chunkCount,
                    MemorySegment.NULL, 0, urlCount));
            int bytes = Native.u32(byteCount);
            int chunks = Native.u32(chunkCount);
            int urls = Native.u32(urlCount);
            if (bytes + chunks + urls == 0) {
                return new MarkdownLeaf("", 0, new int[0]);
            }
            MemorySegment text = arena.allocate(Math.max(1, bytes), 8);
            MemorySegment chunkRecords = OtStyledTextChunk.allocateArray(arena, Math.max(1, chunks));
            MemorySegment spans = arena.allocate(Math.max(4, 4L * chunks), 4);
            MemorySegment urlBytes = arena.allocate(Math.max(1, urls), 8);
            OpenTuiException.check(operation, OpenTuiSymbols.ot_markdown_read_leaf(ctx(), h(), index, text, bytes,
                    byteCount, chunkRecords, spans, chunks, chunkCount, urlBytes, urls, urlCount));
            int chunksRead = Math.min(chunks, Native.u32(chunkCount));
            int[] spanWords = new int[chunksRead];
            for (int i = 0; i < chunksRead; i++) {
                spanWords[i] = spans.get(Native.U32, 4L * i);
            }
            return new MarkdownLeaf(Native.string(text, 0, Math.min(bytes, Native.u32(byteCount))), chunksRead,
                    spanWords);
        }
    }

    /** Binds a scene text node to paragraph or heading {@code index}, which the doc then writes. */
    public void bind(int index, Node node) {
        OpenTuiException.check("ot_markdown_bind", OpenTuiSymbols.ot_markdown_bind(ctx(), h(), index, node.h()));
    }
}
