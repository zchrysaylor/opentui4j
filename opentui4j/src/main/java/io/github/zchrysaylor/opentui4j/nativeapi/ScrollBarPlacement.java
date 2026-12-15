package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Placement mode for a scroll bar relative to scroll content. */
public enum ScrollBarPlacement {
    INSET(OpenTuiConstants.OT_SCENE_SCROLL_BAR_INSET),
    OVERLAY(OpenTuiConstants.OT_SCENE_SCROLL_BAR_OVERLAY);

    private final int raw;

    ScrollBarPlacement(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static boolean isValid(int raw) {
        return raw == OpenTuiConstants.OT_SCENE_SCROLL_BAR_INSET
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_BAR_OVERLAY;
    }
}
