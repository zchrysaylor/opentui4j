package io.github.zchrysaylor.opentui4j.input;

/** A mouse button. {@link #NONE} is motion or scrolling without a button. */
public enum MouseButton {
    LEFT,
    MIDDLE,
    RIGHT,
    /** Extra button 8 as terminals number it, usually Back. */
    BACK,
    /** Extra button 9 as terminals number it, usually Forward. */
    FORWARD,
    NONE;

    /** Converts a native button code: 0 left, 1 middle, 2 right, 8 back, 9 forward; anything else, including {@code OT_INPUT_MOUSE_BUTTON_NONE}, is {@link #NONE}. */
    public static MouseButton fromNative(int code) {
        return switch (code) {
            case 0 -> LEFT;
            case 1 -> MIDDLE;
            case 2 -> RIGHT;
            case 8 -> BACK;
            case 9 -> FORWARD;
            default -> NONE;
        };
    }
}
