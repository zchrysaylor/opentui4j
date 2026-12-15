package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** How a node is positioned, mapping to {@code OT_POSITION_*}. */
public enum PositionType {
    RELATIVE(OpenTuiConstants.OT_POSITION_RELATIVE),
    STATIC(OpenTuiConstants.OT_POSITION_STATIC),
    ABSOLUTE(OpenTuiConstants.OT_POSITION_ABSOLUTE);

    private final int raw;

    PositionType(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static PositionType fromRaw(int raw) {
        return LayoutEnums.fromRaw(values(), PositionType::raw, raw, "PositionType");
    }
}
