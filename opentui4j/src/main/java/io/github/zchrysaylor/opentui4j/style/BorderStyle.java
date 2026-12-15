package io.github.zchrysaylor.opentui4j.style;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Built-in border line styles, mapping to {@code OT_BORDER_*}. */
public enum BorderStyle {
    SINGLE(OpenTuiConstants.OT_BORDER_SINGLE, "┌┐└┘─│┬┴├┤┼"),
    DOUBLE(OpenTuiConstants.OT_BORDER_DOUBLE, "╔╗╚╝═║╦╩╠╣╬"),
    ROUNDED(OpenTuiConstants.OT_BORDER_ROUNDED, "╭╮╰╯─│┬┴├┤┼"),
    HEAVY(OpenTuiConstants.OT_BORDER_HEAVY, "┏┓┗┛━┃┳┻┣┫╋");

    private final int raw;
    private final int[] chars;

    BorderStyle(int raw, String chars) {
        this.raw = raw;
        this.chars = chars.codePoints().toArray();
    }

    public int raw() {
        return raw;
    }

    /**
     * The eleven border code points in native order: corners (top-left, top-right, bottom-left, bottom-right),
     * horizontal, vertical, then the top, bottom, left, and right tees and the cross. Returns a fresh copy.
     */
    public int[] chars() {
        return chars.clone();
    }

    public static BorderStyle fromRaw(int raw) {
        for (BorderStyle style : values()) {
            if (style.raw == raw) {
                return style;
            }
        }
        throw new IllegalArgumentException("unknown border style " + raw);
    }
}
