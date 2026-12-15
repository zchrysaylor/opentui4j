package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Request kind for {@link Node#scrollRequest(int, Node, int, int)}. */
public enum ScrollRequestKind {
    INTO_VIEW(OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_INTO_VIEW),
    ANCHOR(OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_ANCHOR),
    LAYOUT(OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_LAYOUT);

    private final int raw;

    ScrollRequestKind(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static boolean isValid(int raw) {
        return raw == OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_INTO_VIEW
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_ANCHOR
                || raw == OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_LAYOUT;
    }
}
