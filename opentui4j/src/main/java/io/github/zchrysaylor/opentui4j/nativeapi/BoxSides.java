package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * Per-side overrides of a box's border style and color. {@link Node#setBoxSides(BoxSides)} replaces all of them. A
 * {@code null} style or color takes the box's {@link Paint} value.
 *
 * <p>Custom border characters ({@link BoxDetails#borderChars()}) win over styles, and a focused box's border color wins
 * over every side's color. A corner takes the top or bottom side's color.
 */
public record BoxSides(BorderStyle topStyle, BorderStyle rightStyle, BorderStyle bottomStyle, BorderStyle leftStyle,
        Color topColor, Color rightColor, Color bottomColor, Color leftColor) {
    /** No overrides. */
    public static final BoxSides NONE = new BoxSides(null, null, null, null, null, null, null, null);

    public BoxSides withTopStyle(BorderStyle value) {
        return new BoxSides(value, rightStyle, bottomStyle, leftStyle, topColor, rightColor, bottomColor, leftColor);
    }

    public BoxSides withRightStyle(BorderStyle value) {
        return new BoxSides(topStyle, value, bottomStyle, leftStyle, topColor, rightColor, bottomColor, leftColor);
    }

    public BoxSides withBottomStyle(BorderStyle value) {
        return new BoxSides(topStyle, rightStyle, value, leftStyle, topColor, rightColor, bottomColor, leftColor);
    }

    public BoxSides withLeftStyle(BorderStyle value) {
        return new BoxSides(topStyle, rightStyle, bottomStyle, value, topColor, rightColor, bottomColor, leftColor);
    }

    public BoxSides withTopColor(Color value) {
        return new BoxSides(topStyle, rightStyle, bottomStyle, leftStyle, value, rightColor, bottomColor, leftColor);
    }

    public BoxSides withRightColor(Color value) {
        return new BoxSides(topStyle, rightStyle, bottomStyle, leftStyle, topColor, value, bottomColor, leftColor);
    }

    public BoxSides withBottomColor(Color value) {
        return new BoxSides(topStyle, rightStyle, bottomStyle, leftStyle, topColor, rightColor, value, leftColor);
    }

    public BoxSides withLeftColor(Color value) {
        return new BoxSides(topStyle, rightStyle, bottomStyle, leftStyle, topColor, rightColor, bottomColor, value);
    }

    /** Whether no side overrides anything. */
    public boolean isEmpty() {
        return equals(NONE);
    }
}
