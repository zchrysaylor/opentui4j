package io.opentui.nativeapi;

import io.opentui.style.Span;
import io.opentui.style.Style;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtStyledTextChunk;
import java.io.ByteArrayOutputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;

/** Styled spans encoded as text bytes, {@code ot_styled_text_chunk} records, and a URL pool. */
final class SpanEncoding {
    final byte[] bytes;
    final MemorySegment chunks;
    final int chunkCount;
    final byte[] urls;

    private SpanEncoding(byte[] bytes, MemorySegment chunks, int chunkCount, byte[] urls) {
        this.bytes = bytes;
        this.chunks = chunks;
        this.chunkCount = chunkCount;
        this.urls = urls;
    }

    static SpanEncoding encode(Arena arena, List<Span> spans, boolean links) {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        ByteArrayOutputStream urls = new ByteArrayOutputStream();
        List<Span> kept = new ArrayList<>();
        for (Span span : spans) {
            // Native code requires a positive byte count for every chunk.
            if (!span.text().isEmpty()) {
                kept.add(span);
            }
        }
        MemorySegment chunks = OtStyledTextChunk.allocateArray(arena, Math.max(1, kept.size()));
        for (int i = 0; i < kept.size(); i++) {
            Span span = kept.get(i);
            byte[] content = Native.utf8(span.text());
            MemorySegment chunk = OtStyledTextChunk.slice(chunks, i);
            Style style = span.style();
            int flags = 0;
            chunk.set(Native.U32, OtStyledTextChunk.BYTE_COUNT_OFFSET, content.length);
            chunk.set(Native.U32, OtStyledTextChunk.ATTRIBUTES_OFFSET, style.attributes().bits());
            if (style.fg() != null) {
                flags |= OpenTuiConstants.OT_SCENE_TEXT_FOREGROUND;
                Native.color(chunk, OtStyledTextChunk.FOREGROUND_OFFSET, style.fg());
            }
            if (style.bg() != null) {
                flags |= OpenTuiConstants.OT_SCENE_TEXT_BACKGROUND;
                Native.color(chunk, OtStyledTextChunk.BACKGROUND_OFFSET, style.bg());
            }
            String url = style.link();
            if (links && url != null && !url.isEmpty()) {
                byte[] encoded = Native.utf8(url);
                flags |= OpenTuiConstants.OT_SCENE_TEXT_LINK;
                chunk.set(Native.U32, OtStyledTextChunk.LINK_OFFSET_OFFSET, urls.size());
                chunk.set(Native.U32, OtStyledTextChunk.LINK_BYTE_COUNT_OFFSET, encoded.length);
                urls.writeBytes(encoded);
            }
            chunk.set(Native.U32, OtStyledTextChunk.FLAGS_OFFSET, flags);
            text.writeBytes(content);
        }
        return new SpanEncoding(text.toByteArray(), chunks, kept.size(), urls.toByteArray());
    }
}
