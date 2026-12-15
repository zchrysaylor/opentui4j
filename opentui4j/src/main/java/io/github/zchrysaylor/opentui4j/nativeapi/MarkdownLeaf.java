package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * A leaf's parser output: display text, the number of styled chunks, and one {@code OT_MD_SPAN_*} word per chunk.
 */
public record MarkdownLeaf(String text, int chunkCount, int[] spans) {}
