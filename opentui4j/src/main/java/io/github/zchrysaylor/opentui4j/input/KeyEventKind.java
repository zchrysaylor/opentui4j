package io.github.zchrysaylor.opentui4j.input;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Whether a key went down, repeated, or came up. Terminals without Kitty event reporting send only presses. */
public enum KeyEventKind {
    PRESS(OpenTuiConstants.OT_INPUT_KEY_PRESS),
    REPEAT(OpenTuiConstants.OT_INPUT_KEY_REPEAT),
    RELEASE(OpenTuiConstants.OT_INPUT_KEY_RELEASE);

    private final int nativeValue;

    KeyEventKind(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    /** The native {@code OT_INPUT_KEY_PRESS/REPEAT/RELEASE} value. */
    public int nativeValue() {
        return nativeValue;
    }

    /** Converts a native action; unknown values are presses. */
    public static KeyEventKind fromNative(int action) {
        if (action == OpenTuiConstants.OT_INPUT_KEY_REPEAT) {
            return REPEAT;
        }
        if (action == OpenTuiConstants.OT_INPUT_KEY_RELEASE) {
            return RELEASE;
        }
        return PRESS;
    }
}
