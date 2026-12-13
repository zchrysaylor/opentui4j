package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** Whether sizes include padding and border, mapping to {@code OT_BOX_SIZING_*}. */
public enum BoxSizing {
    BORDER_BOX(OpenTuiConstants.OT_BOX_SIZING_BORDER_BOX),
    CONTENT_BOX(OpenTuiConstants.OT_BOX_SIZING_CONTENT_BOX);

    private final int raw;

    BoxSizing(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static BoxSizing fromRaw(int raw) {
        for (BoxSizing value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown BoxSizing " + raw);
    }
}
