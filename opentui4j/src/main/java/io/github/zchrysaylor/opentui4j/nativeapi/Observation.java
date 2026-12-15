package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Which geometry {@link Node#layout(Observation)} reads. */
public enum Observation {
    /** Geometry from the latest frame preparation, with current screen coordinates. */
    PUBLIC(OpenTuiConstants.OT_LAYOUT_PUBLIC),
    /** Raw Yoga results, with zero screen coordinates. */
    YOGA(OpenTuiConstants.OT_LAYOUT_YOGA),
    /** Prepared paint geometry. */
    PAINT(OpenTuiConstants.OT_LAYOUT_PAINT),
    /** Paint geometry inset by padding for text nodes (equals {@link #PAINT} for other nodes). */
    CONTENT(OpenTuiConstants.OT_LAYOUT_CONTENT);

    private final int raw;

    Observation(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
