package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * A scroll node's state.
 *
 * @param changes the {@code OT_SCENE_SCROLL_CHANGED_*} bits of the last SCROLL request
 * @param content x, y, width, height, local to the node
 * @param viewport x, y, width, height, in screen cells of the last prepared frame
 * @param horizontalBar rendered state of the horizontal scroll bar, or {@code null}
 * @param verticalBar rendered state of the vertical scroll bar, or {@code null}
 */
public record ScrollState(boolean stuck, int changes, long generation, double offsetX, double offsetY, double maxX,
        double maxY, double[] content, double[] viewport, ScrollBarState horizontalBar, ScrollBarState verticalBar) {
    public ScrollState(boolean stuck, int changes, long generation, double offsetX, double offsetY, double maxX,
            double maxY, double[] content, double[] viewport) {
        this(stuck, changes, generation, offsetX, offsetY, maxX, maxY, content, viewport, null, null);
    }
}
