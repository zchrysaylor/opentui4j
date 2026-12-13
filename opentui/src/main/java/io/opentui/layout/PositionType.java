package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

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
        for (PositionType value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown PositionType " + raw);
    }
}
