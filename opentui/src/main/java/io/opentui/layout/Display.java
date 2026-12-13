package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** Whether a node takes part in layout, mapping to {@code OT_DISPLAY_*}. */
public enum Display {
    FLEX(OpenTuiConstants.OT_DISPLAY_FLEX),
    NONE(OpenTuiConstants.OT_DISPLAY_NONE);

    private final int raw;

    Display(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Display fromRaw(int raw) {
        for (Display value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown Display " + raw);
    }
}
