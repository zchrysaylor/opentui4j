package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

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
        return LayoutEnums.fromRaw(values(), Overflow::raw, raw, "Overflow");
    }
}
