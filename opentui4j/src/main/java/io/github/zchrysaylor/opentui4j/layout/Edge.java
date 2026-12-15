package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** A side or group of sides for margin, padding, and position, mapping to {@code OT_EDGE_*}. */
public enum Edge {
    ALL(OpenTuiConstants.OT_EDGE_ALL),
    LEFT(OpenTuiConstants.OT_EDGE_LEFT),
    TOP(OpenTuiConstants.OT_EDGE_TOP),
    RIGHT(OpenTuiConstants.OT_EDGE_RIGHT),
    BOTTOM(OpenTuiConstants.OT_EDGE_BOTTOM),
    START(OpenTuiConstants.OT_EDGE_START),
    END(OpenTuiConstants.OT_EDGE_END),
    HORIZONTAL(OpenTuiConstants.OT_EDGE_HORIZONTAL),
    VERTICAL(OpenTuiConstants.OT_EDGE_VERTICAL);

    private final int raw;

    Edge(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Edge fromRaw(int raw) {
        return LayoutEnums.fromRaw(values(), Edge::raw, raw, "Edge");
    }
}
