package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * Scroll node options for {@link Node#setScroll(ScrollOptions)}. Both scroll bars use their native defaults
 * (zeroed {@code ot_scene_scroll_bar_options}).
 *
 * @param axes {@code OT_SCENE_SCROLL_X} and/or {@code OT_SCENE_SCROLL_Y}
 * @param follow an {@code OT_SCENE_SCROLL_FOLLOW_*} value
 * @param fills {@code OT_SCENE_SCROLL_FILL_*} bits: which backgrounds paint before the children
 * @param padding viewport padding in whole cells: left, top, right, bottom
 */
public record ScrollOptions(int axes, int follow, boolean culling, int fills, float[] padding,
        Color wrapperBackground, Color viewportBackground, Color contentBackground) {
    public static final ScrollOptions VERTICAL = new ScrollOptions(OpenTuiConstants.OT_SCENE_SCROLL_Y,
            OpenTuiConstants.OT_SCENE_SCROLL_FOLLOW_NONE, true, 0, new float[4], Color.TRANSPARENT, Color.TRANSPARENT,
            Color.TRANSPARENT);

    public ScrollOptions {
        padding = padding == null ? new float[4] : padding.clone();
        if (padding.length != 4) {
            throw new IllegalArgumentException("padding is left, top, right, bottom");
        }
    }
}
