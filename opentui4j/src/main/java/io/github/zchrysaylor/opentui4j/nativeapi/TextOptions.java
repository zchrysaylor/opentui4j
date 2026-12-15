package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * Text node options. {@link Node#setTextOptions(TextOptions)} replaces all of them; {@link #DEFAULT} matches a new
 * text node.
 *
 * @param fg color for text without a span color
 * @param bg background for text without a span background
 * @param truncate truncate lines that do not fit instead of overflowing
 * @param firstLineOffset display columns reserved before the first line
 * @param tabIndicator code point drawn at tab starts, or 0 to hide tab indicators
 * @param tabColor tab indicator color, or {@code null}
 */
public record TextOptions(Color fg, Color bg, Attributes attributes, WrapMode wrap, boolean truncate,
        int firstLineOffset, double scrollX, double scrollY, int tabIndicator, Color tabColor, Alignment align) {
    public static final TextOptions DEFAULT = new TextOptions(Color.rgb(255, 255, 255), Color.TRANSPARENT,
            Attributes.NONE, WrapMode.WORD, false, 0, 0, 0, 0, null, Alignment.LEFT);

    public TextOptions withFg(Color v) {
        return new TextOptions(v, bg, attributes, wrap, truncate, firstLineOffset, scrollX, scrollY, tabIndicator,
                tabColor, align);
    }

    public TextOptions withBg(Color v) {
        return new TextOptions(fg, v, attributes, wrap, truncate, firstLineOffset, scrollX, scrollY, tabIndicator,
                tabColor, align);
    }

    public TextOptions withAttributes(Attributes v) {
        return new TextOptions(fg, bg, v, wrap, truncate, firstLineOffset, scrollX, scrollY, tabIndicator, tabColor,
                align);
    }

    public TextOptions withWrap(WrapMode v) {
        return new TextOptions(fg, bg, attributes, v, truncate, firstLineOffset, scrollX, scrollY, tabIndicator,
                tabColor, align);
    }

    public TextOptions withTruncate(boolean v) {
        return new TextOptions(fg, bg, attributes, wrap, v, firstLineOffset, scrollX, scrollY, tabIndicator, tabColor,
                align);
    }

    public TextOptions withScroll(double x, double y) {
        return new TextOptions(fg, bg, attributes, wrap, truncate, firstLineOffset, x, y, tabIndicator, tabColor,
                align);
    }

    public TextOptions withAlign(Alignment v) {
        return new TextOptions(fg, bg, attributes, wrap, truncate, firstLineOffset, scrollX, scrollY, tabIndicator,
                tabColor, v);
    }
}
