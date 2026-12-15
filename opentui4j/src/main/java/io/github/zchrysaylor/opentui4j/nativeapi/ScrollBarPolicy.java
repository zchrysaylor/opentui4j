package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Visibility policy for a scroll bar. */
public enum ScrollBarPolicy {
    AUTO(OpenTuiConstants.OT_SCENE_SCROLL_BAR_AUTO),
    ALWAYS(OpenTuiConstants.OT_SCENE_SCROLL_BAR_ALWAYS),
    NEVER(OpenTuiConstants.OT_SCENE_SCROLL_BAR_NEVER);

    private final int raw;

    ScrollBarPolicy(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static boolean isValid(int raw) {
        return raw == OpenTuiConstants.OT_SCENE_SCROLL_BAR_AUTO
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_BAR_ALWAYS
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_BAR_NEVER;
    }
}
