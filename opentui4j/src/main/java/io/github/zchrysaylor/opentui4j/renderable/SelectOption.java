package io.github.zchrysaylor.opentui4j.renderable;

import java.util.Objects;

/**
 * One option of a {@link SelectRenderable} or {@link TabSelectRenderable}.
 *
 * @param name the label
 * @param description a secondary line, or empty
 * @param value an application value, or {@code null}
 */
public record SelectOption(String name, String description, Object value) {
    public SelectOption {
        name = Objects.requireNonNullElse(name, "");
        description = Objects.requireNonNullElse(description, "");
    }

    public static SelectOption of(String name) {
        return new SelectOption(name, "", null);
    }

    public static SelectOption of(String name, String description) {
        return new SelectOption(name, description, null);
    }

    public static SelectOption of(String name, String description, Object value) {
        return new SelectOption(name, description, value);
    }
}
