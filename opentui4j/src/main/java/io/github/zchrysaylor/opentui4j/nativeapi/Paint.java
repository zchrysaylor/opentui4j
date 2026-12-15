package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;

/**
 * Common paint properties. {@link Node#setPaint(Paint)} replaces all of them; {@link #DEFAULT} matches a new node.
 *
 * @param zIndex paint order among siblings
 * @param opacity multiplies with ancestor opacity, 0 through 1
 * @param fill fill the node's area with {@code background}
 * @param focusable whether this box uses {@code focusedBorderColor} while it or a descendant has focus
 */
public record Paint(int zIndex, float opacity, double translateX, double translateY, Sides border,
        BorderStyle borderStyle, Color borderColor, boolean fill, Color background, boolean focusable,
        Color focusedBorderColor) {
    public static final Paint DEFAULT = new Paint(0, 1f, 0, 0, Sides.NONE, BorderStyle.SINGLE, Color.rgb(255, 255, 255),
            true, Color.TRANSPARENT, false, Color.rgb(0, 170, 255));

    public Paint withZIndex(int v) {
        return new Paint(v, opacity, translateX, translateY, border, borderStyle, borderColor, fill, background,
                focusable, focusedBorderColor);
    }

    public Paint withOpacity(float v) {
        return new Paint(zIndex, v, translateX, translateY, border, borderStyle, borderColor, fill, background,
                focusable, focusedBorderColor);
    }

    public Paint withTranslate(double x, double y) {
        return new Paint(zIndex, opacity, x, y, border, borderStyle, borderColor, fill, background, focusable,
                focusedBorderColor);
    }

    public Paint withBorder(Sides v) {
        return new Paint(zIndex, opacity, translateX, translateY, v, borderStyle, borderColor, fill, background,
                focusable, focusedBorderColor);
    }

    public Paint withBorderStyle(BorderStyle v) {
        return new Paint(zIndex, opacity, translateX, translateY, border, v, borderColor, fill, background, focusable,
                focusedBorderColor);
    }

    public Paint withBorderColor(Color v) {
        return new Paint(zIndex, opacity, translateX, translateY, border, borderStyle, v, fill, background, focusable,
                focusedBorderColor);
    }

    public Paint withFill(boolean v) {
        return new Paint(zIndex, opacity, translateX, translateY, border, borderStyle, borderColor, v, background,
                focusable, focusedBorderColor);
    }

    public Paint withBackground(Color v) {
        return new Paint(zIndex, opacity, translateX, translateY, border, borderStyle, borderColor, fill, v,
                focusable, focusedBorderColor);
    }

    public Paint withFocusable(boolean v) {
        return new Paint(zIndex, opacity, translateX, translateY, border, borderStyle, borderColor, fill, background,
                v, focusedBorderColor);
    }

    public Paint withFocusedBorderColor(Color v) {
        return new Paint(zIndex, opacity, translateX, translateY, border, borderStyle, borderColor, fill, background,
                focusable, v);
    }
}
