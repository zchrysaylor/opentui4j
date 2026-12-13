package io.opentui.nativeapi;

/**
 * A scroll node's state.
 *
 * @param changes the {@code OT_SCENE_SCROLL_CHANGED_*} bits of the last SCROLL request
 * @param content x, y, width, height, local to the node
 * @param viewport x, y, width, height, in screen cells of the last prepared frame
 */
public record ScrollState(boolean stuck, int changes, long generation, double offsetX, double offsetY, double maxX,
        double maxY, double[] content, double[] viewport) {}
