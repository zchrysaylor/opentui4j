package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Alignment used by {@link Node#scrollIntoView(Node, ScrollAlign, int)}. */
public enum ScrollAlign {
    NEAREST(OpenTuiConstants.OT_SCENE_SCROLL_ALIGN_NEAREST),
    START(OpenTuiConstants.OT_SCENE_SCROLL_ALIGN_START),
    END(OpenTuiConstants.OT_SCENE_SCROLL_ALIGN_END);

    private final int raw;

    ScrollAlign(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static boolean isValid(int raw) {
        return raw == OpenTuiConstants.OT_SCENE_SCROLL_ALIGN_NEAREST
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_ALIGN_START
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_ALIGN_END;
    }
}
