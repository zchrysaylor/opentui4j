package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** How content beyond a node's bounds is handled, mapping to {@code OT_OVERFLOW_*}. */
public enum Overflow {
    VISIBLE(OpenTuiConstants.OT_OVERFLOW_VISIBLE),
    HIDDEN(OpenTuiConstants.OT_OVERFLOW_HIDDEN),
    SCROLL(OpenTuiConstants.OT_OVERFLOW_SCROLL);

    private final int raw;

    Overflow(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Overflow fromRaw(int raw) {
        for (Overflow value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown Overflow " + raw);
    }
}
