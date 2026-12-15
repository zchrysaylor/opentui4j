package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Rendered geometry of one scroll bar from {@link ScrollState}.
 *
 * @param visible whether the bar is shown
 * @param track x, y, width, height in screen cells
 * @param startArrow x, y, width, height of the start arrow button in screen cells
 * @param endArrow x, y, width, height of the end arrow button in screen cells
 * @param thumbStart offset of the thumb along the track
 * @param thumbSize length of the thumb along the track
 */
public record ScrollBarState(boolean visible, double[] track, double[] startArrow, double[] endArrow,
        double thumbStart, double thumbSize) {}
