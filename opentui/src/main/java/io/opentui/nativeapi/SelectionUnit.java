package io.opentui.nativeapi;

import io.opentui.sys.OpenTuiConstants;

/** How a mouse selection grows. */
public enum SelectionUnit {
    CELL(OpenTuiConstants.OT_SELECTION_CELL),
    WORD(OpenTuiConstants.OT_SELECTION_WORD),
    LINE(OpenTuiConstants.OT_SELECTION_LINE);

    private final int raw;

    SelectionUnit(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
