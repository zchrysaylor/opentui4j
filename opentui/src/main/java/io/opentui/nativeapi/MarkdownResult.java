package io.opentui.nativeapi;

/**
 * What a Markdown call changed.
 *
 * @param removedFrom the first removed block, or -1
 */
public record MarkdownResult(int changed, int committed, int removedFrom) {}
