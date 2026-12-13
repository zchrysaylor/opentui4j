package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** Main-axis distribution of children, mapping to {@code OT_JUSTIFY_*}. */
public enum Justify {
    START(OpenTuiConstants.OT_JUSTIFY_FLEX_START),
    CENTER(OpenTuiConstants.OT_JUSTIFY_CENTER),
    END(OpenTuiConstants.OT_JUSTIFY_FLEX_END),
    SPACE_BETWEEN(OpenTuiConstants.OT_JUSTIFY_SPACE_BETWEEN),
    SPACE_AROUND(OpenTuiConstants.OT_JUSTIFY_SPACE_AROUND),
    SPACE_EVENLY(OpenTuiConstants.OT_JUSTIFY_SPACE_EVENLY);

    private final int raw;

    Justify(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Justify fromRaw(int raw) {
        for (Justify value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown Justify " + raw);
    }
}
