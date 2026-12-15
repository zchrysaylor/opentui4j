package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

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
