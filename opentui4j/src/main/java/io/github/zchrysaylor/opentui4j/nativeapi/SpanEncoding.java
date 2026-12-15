package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtStyledTextChunk;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.util.List;

/** Styled spans encoded directly into native segments for text bytes, {@code ot_styled_text_chunk}s, and URL bytes. */
final class SpanEncoding {
    final MemorySegment bytes;
    final int byteLength;
    final MemorySegment chunks;
    final int chunkCount;
    final MemorySegment urls;
    final int urlLength;

    private SpanEncoding(MemorySegment bytes, int byteLength, MemorySegment chunks, int chunkCount,
            MemorySegment urls, int urlLength) {
        this.bytes = bytes;
        this.byteLength = byteLength;
        this.chunks = chunks;
        this.chunkCount = chunkCount;
        this.urls = urls;
        this.urlLength = urlLength;
    }

    static SpanEncoding encode(SegmentAllocator allocator, List<Span> spans, boolean links) {
        int n = spans.size();
        if (n == 0) {
            return new SpanEncoding(Native.EMPTY_SEGMENT, 0, OtStyledTextChunk.allocateArray(allocator, 1), 0,
                    Native.EMPTY_SEGMENT, 0);
        }
        Span[] keptSpans = new Span[n];
        byte[][] keptText = new byte[n][];
        byte[][] keptUrls = null;
        int keptCount = 0;
        int totalTextBytes = 0;
        int totalUrlBytes = 0;

        for (int i = 0; i < n; i++) {
            Span span = spans.get(i);
            // Native code requires a positive byte count for every chunk.
            if (span.text().isEmpty()) {
                continue;
            }
            byte[] content = Native.utf8(span.text());
            keptSpans[keptCount] = span;
            keptText[keptCount] = content;
            totalTextBytes += content.length;
            if (links) {
                String url = span.style().link();
                if (url != null && !url.isEmpty()) {
                    if (keptUrls == null) {
                        keptUrls = new byte[n][];
                    }
                    byte[] encodedUrl = Native.utf8(url);
                    keptUrls[keptCount] = encodedUrl;
                    totalUrlBytes += encodedUrl.length;
                }
            }
            keptCount++;
        }

        MemorySegment chunks = OtStyledTextChunk.allocateArray(allocator, Math.max(1, keptCount));
        if (keptCount == 0) {
            return new SpanEncoding(Native.EMPTY_SEGMENT, 0, chunks, 0, Native.EMPTY_SEGMENT, 0);
        }
        MemorySegment textSeg = totalTextBytes > 0 ? allocator.allocate(totalTextBytes, 8) : Native.EMPTY_SEGMENT;
        MemorySegment urlSeg = totalUrlBytes > 0 ? allocator.allocate(totalUrlBytes, 8) : Native.EMPTY_SEGMENT;
        int textPos = 0;
        int urlPos = 0;

        for (int i = 0; i < keptCount; i++) {
            Span span = keptSpans[i];
            byte[] content = keptText[i];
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
            if (keptUrls != null && keptUrls[i] != null) {
                byte[] encodedUrl = keptUrls[i];
                flags |= OpenTuiConstants.OT_SCENE_TEXT_LINK;
                chunk.set(Native.U32, OtStyledTextChunk.LINK_OFFSET_OFFSET, urlPos);
                chunk.set(Native.U32, OtStyledTextChunk.LINK_BYTE_COUNT_OFFSET, encodedUrl.length);
                MemorySegment.copy(encodedUrl, 0, urlSeg, Native.U8, urlPos, encodedUrl.length);
                urlPos += encodedUrl.length;
            }
            chunk.set(Native.U32, OtStyledTextChunk.FLAGS_OFFSET, flags);
            MemorySegment.copy(content, 0, textSeg, Native.U8, textPos, content.length);
            textPos += content.length;
        }
        return new SpanEncoding(textSeg, totalTextBytes, chunks, keptCount, urlSeg, totalUrlBytes);
    }
}
