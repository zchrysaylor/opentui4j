package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.layout.Rect;

/**
 * One node whose paint hooks a frame asks the host to record.
 *
 * @param index the slot's index for {@link Recorder#begin(int, RecordPhase)}
 * @param hooks the paint hooks to record
 * @param paint the geometry native code paints the node at
 */
public record PaintSlot(int index, NativeHandle node, int num, Hooks hooks, int clipX, int clipY, int clipWidth,
        int clipHeight, float opacity, Rect paint) {
    /** The paint rectangle's left screen column. */
    public int x() {
        return (int) paint.screenX();
    }

    /** The paint rectangle's top screen row. */
    public int y() {
        return (int) paint.screenY();
    }
}
