package io.github.zchrysaylor.opentui4j.input;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** What a mouse event reports. */
public enum MouseEventKind {
    DOWN,
    UP,
    /** Motion without a pressed button. */
    MOVE,
    /** Motion with a pressed button. */
    DRAG,
    /** Sent to a captured renderable when a drag ends on button release. */
    DRAG_END,
    /** Sent to the renderable under the pointer when a drag ends on button release. */
    DROP,
    SCROLL_UP,
    SCROLL_DOWN,
    SCROLL_LEFT,
    SCROLL_RIGHT;

    /**
     * Converts a native {@code OT_INPUT_MOUSE_*} action. For {@code OT_INPUT_MOUSE_SCROLL} the low two bits of
     * {@code code} pick the direction: up, down, left, right.
     */
    public static MouseEventKind fromNative(int action, int code) {
        return switch (action) {
            case OpenTuiConstants.OT_INPUT_MOUSE_DOWN -> DOWN;
            case OpenTuiConstants.OT_INPUT_MOUSE_UP -> UP;
            case OpenTuiConstants.OT_INPUT_MOUSE_DRAG -> DRAG;
            case OpenTuiConstants.OT_INPUT_MOUSE_SCROLL -> switch (code & 3) {
                case 0 -> SCROLL_UP;
                case 1 -> SCROLL_DOWN;
                case 2 -> SCROLL_LEFT;
                default -> SCROLL_RIGHT;
            };
            default -> MOVE;
        };
    }

    public boolean isScroll() {
        return this == SCROLL_UP || this == SCROLL_DOWN || this == SCROLL_LEFT || this == SCROLL_RIGHT;
    }
}
