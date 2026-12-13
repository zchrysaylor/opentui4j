package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** Cross-axis alignment, mapping to {@code OT_ALIGN_*}. */
public enum Align {
    AUTO(OpenTuiConstants.OT_ALIGN_AUTO),
    START(OpenTuiConstants.OT_ALIGN_FLEX_START),
    CENTER(OpenTuiConstants.OT_ALIGN_CENTER),
    END(OpenTuiConstants.OT_ALIGN_FLEX_END),
    STRETCH(OpenTuiConstants.OT_ALIGN_STRETCH),
    BASELINE(OpenTuiConstants.OT_ALIGN_BASELINE),
    SPACE_BETWEEN(OpenTuiConstants.OT_ALIGN_SPACE_BETWEEN),
    SPACE_AROUND(OpenTuiConstants.OT_ALIGN_SPACE_AROUND),
    SPACE_EVENLY(OpenTuiConstants.OT_ALIGN_SPACE_EVENLY);

    private final int raw;

    Align(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Align fromRaw(int raw) {
        for (Align value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown Align " + raw);
    }
}
