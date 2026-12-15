package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Whether children wrap onto more lines, mapping to {@code OT_FLEX_WRAP_*}. */
public enum Wrap {
    NO_WRAP(OpenTuiConstants.OT_FLEX_WRAP_NONE),
    WRAP(OpenTuiConstants.OT_FLEX_WRAP_WRAP),
    WRAP_REVERSE(OpenTuiConstants.OT_FLEX_WRAP_REVERSE);

    private final int raw;

    Wrap(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Wrap fromRaw(int raw) {
        return LayoutEnums.fromRaw(values(), Wrap::raw, raw, "Wrap");
    }
}
