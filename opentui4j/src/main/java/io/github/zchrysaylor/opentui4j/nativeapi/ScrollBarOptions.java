package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.util.Objects;

/**
 * One scroll bar of a scroll node, for {@link Node#setScroll(ScrollOptions, ScrollBarOptions, ScrollBarOptions)}.
 *
 * @param policy an {@code OT_SCENE_SCROLL_BAR_AUTO/ALWAYS/NEVER} value
 * @param placement {@code OT_SCENE_SCROLL_BAR_INSET} or {@code OT_SCENE_SCROLL_BAR_OVERLAY}
 * @param thickness 1..255 cells
 * @param gap 0..255 cells between the content and the track
 * @param arrows whether the bar has arrow buttons at its ends
 * @param thumb the track foreground, which the thumb paints in
 * @param track the track background
 */
public record ScrollBarOptions(int policy, int placement, int thickness, int gap, boolean arrows, Color thumb,
        Color track) {
    /** An automatic one-cell inset bar without arrows, in transparent colors (native defaults). */
    public static final ScrollBarOptions AUTO = new ScrollBarOptions(OpenTuiConstants.OT_SCENE_SCROLL_BAR_AUTO,
            OpenTuiConstants.OT_SCENE_SCROLL_BAR_INSET, 1, 0, false, Color.TRANSPARENT, Color.TRANSPARENT);
    /** An automatic one-cell overlay bar without arrows, in transparent colors. */
    public static final ScrollBarOptions OVERLAY = AUTO.withPlacement(OpenTuiConstants.OT_SCENE_SCROLL_BAR_OVERLAY);
    /** A bar that never shows. */
    public static final ScrollBarOptions NEVER = AUTO.withPolicy(OpenTuiConstants.OT_SCENE_SCROLL_BAR_NEVER);

    public ScrollBarOptions {
        if (!ScrollBarPolicy.isValid(policy)) {
            throw new IllegalArgumentException("invalid scroll bar policy: " + policy);
        }
        if (!ScrollBarPlacement.isValid(placement)) {
            throw new IllegalArgumentException("invalid scroll bar placement: " + placement);
        }
        Objects.requireNonNull(thumb, "thumb");
        Objects.requireNonNull(track, "track");
        thickness = Math.clamp(thickness, 1, 255);
        gap = Math.clamp(gap, 0, 255);
    }

    public ScrollBarOptions withPolicy(int value) {
        return new ScrollBarOptions(value, placement, thickness, gap, arrows, thumb, track);
    }

    public ScrollBarOptions withPolicy(ScrollBarPolicy value) {
        return withPolicy(Objects.requireNonNull(value, "policy").raw());
    }

    public ScrollBarOptions withPlacement(int value) {
        return new ScrollBarOptions(policy, value, thickness, gap, arrows, thumb, track);
    }

    public ScrollBarOptions withPlacement(ScrollBarPlacement value) {
        return withPlacement(Objects.requireNonNull(value, "placement").raw());
    }

    public ScrollBarOptions withThickness(int value) {
        return new ScrollBarOptions(policy, placement, value, gap, arrows, thumb, track);
    }

    public ScrollBarOptions withGap(int value) {
        return new ScrollBarOptions(policy, placement, thickness, value, arrows, thumb, track);
    }

    public ScrollBarOptions withArrows(boolean value) {
        return new ScrollBarOptions(policy, placement, thickness, gap, value, thumb, track);
    }

    public ScrollBarOptions withColors(Color thumbColor, Color trackColor) {
        return new ScrollBarOptions(policy, placement, thickness, gap, arrows, thumbColor, trackColor);
    }
}
