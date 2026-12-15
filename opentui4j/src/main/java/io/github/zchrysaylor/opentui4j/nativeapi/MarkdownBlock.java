package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * A Markdown block as the engine lists it.
 *
 * @param index the block's preorder index, its id
 * @param parent the parent's index, or -1 for a top-level block
 * @param kind an {@code OT_MD_*} kind
 * @param flags {@code OT_MD_BLOCK_*} flags
 * @param number heading level, list start, column count, or cell column
 */
public record MarkdownBlock(int index, int parent, int kind, int flags, int sourceStart, int sourceEnd, int infoStart,
        int infoEnd, int number) {
    public boolean has(int flag) {
        return (flags & flag) != 0;
    }
}
