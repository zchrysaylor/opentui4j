package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;

/**
 * Options for one frame attempt.
 *
 * @param background color for cells nothing paints
 * @param hitGrid record each painted node's rectangle for {@link Session#hitTest(int, int)}
 * @param excludedHit a node number excluded from this frame's hits; zero excludes nothing
 * @param preserveUnwritten leave cells nothing paints empty (code point zero) instead of spaces
 */
public record FrameOptions(Color background, boolean hitGrid, int excludedHit, int maxLayoutRounds,
        int maxHostRequests, boolean preserveUnwritten) {
    public static final FrameOptions DEFAULT = new FrameOptions(Color.TRANSPARENT, true, 0, 8, 65_536, false);

    public FrameOptions {
        background = Objects.requireNonNullElse(background, Color.TRANSPARENT);
    }

    public FrameOptions withBackground(Color value) {
        return new FrameOptions(value, hitGrid, excludedHit, maxLayoutRounds, maxHostRequests, preserveUnwritten);
    }

    public FrameOptions withHitGrid(boolean value) {
        return new FrameOptions(background, value, excludedHit, maxLayoutRounds, maxHostRequests, preserveUnwritten);
    }

    public FrameOptions withExcludedHit(int value) {
        return new FrameOptions(background, hitGrid, value, maxLayoutRounds, maxHostRequests, preserveUnwritten);
    }

    public FrameOptions withPreserveUnwritten(boolean value) {
        return new FrameOptions(background, hitGrid, excludedHit, maxLayoutRounds, maxHostRequests, value);
    }
}
