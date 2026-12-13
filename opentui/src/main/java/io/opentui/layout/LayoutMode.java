package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/** How a node lays out its children, mapping to {@code OT_LAYOUT_MODE_*}. {@code LIST} stacks them as a column with {@code overflow: scroll} does, without a flex pass over them: they never grow or shrink, and the node's direction, wrap, and justification do not move them. */
public enum LayoutMode {
    FLEX(OpenTuiConstants.OT_LAYOUT_MODE_FLEX),
    LIST(OpenTuiConstants.OT_LAYOUT_MODE_LIST);

    private final int raw;

    LayoutMode(int raw) {
        this.raw = raw;
    }

    /** The native constant. */
    public int raw() {
        return raw;
    }

    /** The constant for a native value. */
    public static LayoutMode fromRaw(int raw) {
        for (LayoutMode value : values()) {
            if (value.raw == raw) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown LayoutMode " + raw);
    }
}
