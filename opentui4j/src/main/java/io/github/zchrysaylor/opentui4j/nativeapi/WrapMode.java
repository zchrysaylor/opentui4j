package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** How text wraps at the node's width. */
public enum WrapMode {
    NONE(OpenTuiConstants.OT_SCENE_WRAP_NONE),
    CHAR(OpenTuiConstants.OT_SCENE_WRAP_CHAR),
    WORD(OpenTuiConstants.OT_SCENE_WRAP_WORD);

    private final int raw;

    WrapMode(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
