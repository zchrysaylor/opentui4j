package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;

/**
 * Box titles and custom border glyphs. {@link Node#setBoxDetails(BoxDetails)} replaces all of them.
 *
 * @param title single-row title drawn on the top border
 * @param bottomTitle single-row title drawn on the bottom border
 * @param titleColor title color; the border color when {@code null}
 * @param borderChars 11 single-cell glyphs in {@link io.github.zchrysaylor.opentui4j.style.BorderStyle#chars()} order, or {@code null}
 */
public record BoxDetails(String title, Alignment titleAlignment, String bottomTitle, Alignment bottomTitleAlignment,
        Color titleColor, int[] borderChars) {
    public static final BoxDetails NONE = new BoxDetails("", Alignment.LEFT, "", Alignment.LEFT, null, null);

    public BoxDetails {
        title = Objects.requireNonNullElse(title, "");
        bottomTitle = Objects.requireNonNullElse(bottomTitle, "");
        titleAlignment = Objects.requireNonNullElse(titleAlignment, Alignment.LEFT);
        bottomTitleAlignment = Objects.requireNonNullElse(bottomTitleAlignment, Alignment.LEFT);
        if (borderChars != null && borderChars.length != 11) {
            throw new IllegalArgumentException("border glyphs are 11 code points, got " + borderChars.length);
        }
        borderChars = borderChars == null ? null : borderChars.clone();
    }

    public static BoxDetails title(String title) {
        return NONE.withTitle(title, Alignment.LEFT);
    }

    public BoxDetails withTitle(String value, Alignment alignment) {
        return new BoxDetails(value, alignment, bottomTitle, bottomTitleAlignment, titleColor, borderChars);
    }

    public BoxDetails withBottomTitle(String value, Alignment alignment) {
        return new BoxDetails(title, titleAlignment, value, alignment, titleColor, borderChars);
    }

    public BoxDetails withTitleColor(Color value) {
        return new BoxDetails(title, titleAlignment, bottomTitle, bottomTitleAlignment, value, borderChars);
    }

    public BoxDetails withBorderChars(int[] value) {
        return new BoxDetails(title, titleAlignment, bottomTitle, bottomTitleAlignment, titleColor, value);
    }
}
