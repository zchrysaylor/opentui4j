package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneLayout;
import java.lang.foreign.MemorySegment;

/**
 * A node's computed geometry in terminal cells, as {@code ot_scene_layout} reports it.
 *
 * @param left offset from the parent's left edge
 * @param top offset from the parent's top edge
 * @param right offset of the right edge from the parent's right edge
 * @param bottom offset of the bottom edge from the parent's bottom edge
 * @param width width in cells
 * @param height height in cells
 * @param screenX absolute column, including ancestor positions and translations
 * @param screenY absolute row, including ancestor positions and translations
 */
public record Rect(float left, float top, float right, float bottom, float width, float height, double screenX,
        double screenY) {
    public static final Rect EMPTY = new Rect(0, 0, 0, 0, 0, 0, 0, 0);

    /** Reads an {@code ot_scene_layout} struct. */
    public static Rect fromSegment(MemorySegment layout) {
        return new Rect(
                OtSceneLayout.left(layout),
                OtSceneLayout.top(layout),
                OtSceneLayout.right(layout),
                OtSceneLayout.bottom(layout),
                OtSceneLayout.width(layout),
                OtSceneLayout.height(layout),
                OtSceneLayout.screenX(layout),
                OtSceneLayout.screenY(layout));
    }

    /** The absolute column of the left edge, rounded down to a cell. */
    public int x() {
        return (int) Math.floor(screenX);
    }

    /** The absolute row of the top edge, rounded down to a cell. */
    public int y() {
        return (int) Math.floor(screenY);
    }

    /** The width rounded to whole cells. */
    public int intWidth() {
        return Math.max(0, Math.round(width));
    }

    /** The height rounded to whole cells. */
    public int intHeight() {
        return Math.max(0, Math.round(height));
    }

    /** Whether the absolute cell {@code (px, py)} lies inside the rectangle. */
    public boolean contains(int px, int py) {
        return contains((double) px, (double) py);
    }

    /** Whether the absolute point {@code (px, py)} lies inside the rectangle. */
    public boolean contains(double px, double py) {
        return px >= screenX && py >= screenY && px < screenX + width && py < screenY + height;
    }

    public boolean isEmpty() {
        return !(width > 0) || !(height > 0);
    }
}
