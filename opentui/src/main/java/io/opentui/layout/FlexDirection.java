package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** The main axis children are laid out along, mapping to {@code OT_FLEX_DIRECTION_*}. */
public enum FlexDirection {
    COLUMN(OpenTuiConstants.OT_FLEX_DIRECTION_COLUMN),
    COLUMN_REVERSE(OpenTuiConstants.OT_FLEX_DIRECTION_COLUMN_REVERSE),
    ROW(OpenTuiConstants.OT_FLEX_DIRECTION_ROW),
    ROW_REVERSE(OpenTuiConstants.OT_FLEX_DIRECTION_ROW_REVERSE);

    private final int raw;

    FlexDirection(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static FlexDirection fromRaw(int raw) {
        for (FlexDirection value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown FlexDirection " + raw);
    }
}
