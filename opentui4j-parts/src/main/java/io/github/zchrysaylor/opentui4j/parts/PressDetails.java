package io.github.zchrysaylor.opentui4j.parts;

import java.util.Objects;

/**
 * The gesture that produced one semantic press, as tuiparts' {@code PressDetails}.
 *
 * @param source what produced the press
 */
public record PressDetails(Source source) {
    /** What produced a press. */
    public enum Source {
        /** A call to {@code press()}. */
        IMPERATIVE,
        /** An unmodified Space or Enter. */
        KEYBOARD,
        /** A primary-button press and release on the widget. */
        POINTER
    }

    public static final PressDetails IMPERATIVE = new PressDetails(Source.IMPERATIVE);
    public static final PressDetails KEYBOARD = new PressDetails(Source.KEYBOARD);
    public static final PressDetails POINTER = new PressDetails(Source.POINTER);

    public PressDetails {
        Objects.requireNonNull(source, "source");
    }

    /** The shared instance for {@code source}. */
    public static PressDetails of(Source source) {
        return switch (source) {
            case IMPERATIVE -> IMPERATIVE;
            case KEYBOARD -> KEYBOARD;
            case POINTER -> POINTER;
        };
    }
}
