package io.github.zchrysaylor.opentui4j.input;

import java.util.Objects;

/** A mouse event at a zero-based cell. */
public record MouseEvent(MouseEventKind kind, MouseButton button, int x, int y, Modifiers modifiers) {
    public MouseEvent {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(button, "button");
        Objects.requireNonNull(modifiers, "modifiers");
    }

    public MouseEvent(MouseEventKind kind, MouseButton button, int x, int y) {
        this(kind, button, x, y, Modifiers.NONE);
    }

    public boolean isScroll() {
        return kind.isScroll();
    }

    /** -1 for scroll up, 1 for scroll down, else 0. */
    public int scrollDeltaY() {
        return switch (kind) {
            case SCROLL_UP -> -1;
            case SCROLL_DOWN -> 1;
            default -> 0;
        };
    }

    /** -1 for scroll left, 1 for scroll right, else 0. */
    public int scrollDeltaX() {
        return switch (kind) {
            case SCROLL_LEFT -> -1;
            case SCROLL_RIGHT -> 1;
            default -> 0;
        };
    }
}
