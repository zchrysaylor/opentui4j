package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;

public record ArrowOptions(ArrowDirection direction, Attributes attributes, Color fg, Color bg) {
    public static final ArrowOptions DEFAULT =
            new ArrowOptions(ArrowDirection.UP, Attributes.NONE, Color.rgb(255, 255, 255), Color.TRANSPARENT);

    public ArrowOptions withDirection(ArrowDirection v) {
        return new ArrowOptions(v, attributes, fg, bg);
    }
}
