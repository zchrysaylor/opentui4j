package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Cursor shape for {@link CursorUpdate}. */
public enum CursorStyle {
    BLOCK(OpenTuiConstants.OT_CURSOR_STYLE_BLOCK),
    LINE(OpenTuiConstants.OT_CURSOR_STYLE_LINE),
    UNDERLINE(OpenTuiConstants.OT_CURSOR_STYLE_UNDERLINE),
    DEFAULT(OpenTuiConstants.OT_CURSOR_STYLE_DEFAULT);

    private final int raw;

    CursorStyle(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static CursorStyle fromRaw(int raw) {
        for (CursorStyle style : values()) {
            if (style.raw == raw) {
                return style;
            }
        }
        return DEFAULT;
    }
}
