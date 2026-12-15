package io.github.zchrysaylor.opentui4j.style;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Horizontal alignment for titles and text, mapping to {@code OT_SCENE_ALIGN_*}. */
public enum Alignment {
    LEFT(OpenTuiConstants.OT_SCENE_ALIGN_LEFT),
    CENTER(OpenTuiConstants.OT_SCENE_ALIGN_CENTER),
    RIGHT(OpenTuiConstants.OT_SCENE_ALIGN_RIGHT);

    private final int raw;

    Alignment(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static Alignment fromRaw(int raw) {
        for (Alignment alignment : values()) {
            if (alignment.raw == raw) {
                return alignment;
            }
        }
        throw new IllegalArgumentException("unknown alignment " + raw);
    }
}
