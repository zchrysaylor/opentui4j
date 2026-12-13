package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** Layout direction for start and end edges, mapping to {@code OT_DIRECTION_*}. */
public enum Direction {
    INHERIT(OpenTuiConstants.OT_DIRECTION_INHERIT),
    LTR(OpenTuiConstants.OT_DIRECTION_LTR),
    RTL(OpenTuiConstants.OT_DIRECTION_RTL);

    private final int raw;

    Direction(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Direction fromRaw(int raw) {
        for (Direction value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown Direction " + raw);
    }
}
