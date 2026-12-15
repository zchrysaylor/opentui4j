package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** How native code measures text in terminal cells. */
public enum WidthMethod {
    /** Adds up code point widths, like {@code wcwidth(3)}. */
    WCWIDTH(OpenTuiConstants.OT_WIDTH_METHOD_WCWIDTH),
    /** Measures each grapheme cluster as a whole. */
    UNICODE(OpenTuiConstants.OT_WIDTH_METHOD_UNICODE),
    /** Like {@link #UNICODE}, but zero-width joiners do not join. */
    NO_ZWJ(OpenTuiConstants.OT_WIDTH_METHOD_NO_ZWJ),
    /** Like {@link #UNICODE}, but a character with several visible code points is at least two cells wide. */
    UNICODE_WIDE(OpenTuiConstants.OT_WIDTH_METHOD_UNICODE_WIDE);

    private final int raw;

    WidthMethod(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    /** Unknown codes count as {@link #UNICODE}, the default. */
    public static WidthMethod fromRaw(int raw) {
        for (WidthMethod method : values()) {
            if (method.raw == raw) {
                return method;
            }
        }
        return UNICODE;
    }
}
