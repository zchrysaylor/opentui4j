package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Which gaps a gap length sets, mapping to {@code OT_GUTTER_*}. */
public enum Gutter {
    ALL(OpenTuiConstants.OT_GUTTER_ALL),
    COLUMN(OpenTuiConstants.OT_GUTTER_COLUMN),
    ROW(OpenTuiConstants.OT_GUTTER_ROW);

    private final int raw;

    Gutter(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static Gutter fromRaw(int raw) {
        return LayoutEnums.fromRaw(values(), Gutter::raw, raw, "Gutter");
    }
}
