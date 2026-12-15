package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Style;
import java.util.Objects;

/**
 * One cell for {@link Recorder#drawCells}, drawn as a blended single-cell character. A grapheme cluster of several
 * code points needs {@link Recorder#drawText}.
 */
public record PaintCell(int codePoint, Color fg, Color bg, Attributes attributes) {
    public PaintCell {
        fg = Objects.requireNonNullElse(fg, Color.DEFAULT_FG);
        bg = Objects.requireNonNullElse(bg, Color.TRANSPARENT);
        attributes = Objects.requireNonNullElse(attributes, Attributes.NONE);
    }

    public static PaintCell of(int codePoint, Style style) {
        return new PaintCell(codePoint, style.fg(), style.bg(), style.attributes());
    }

    public static PaintCell of(int codePoint, Color fg, Color bg) {
        return new PaintCell(codePoint, fg, bg, Attributes.NONE);
    }
}
