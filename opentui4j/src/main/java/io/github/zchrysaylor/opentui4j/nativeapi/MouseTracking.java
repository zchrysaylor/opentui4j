package io.github.zchrysaylor.opentui4j.nativeapi;

/** Mouse reporting requested from the terminal. */
public enum MouseTracking {
    OFF,
    /** Presses, releases, wheel, and drags. */
    BUTTONS,
    /** Everything in {@link #BUTTONS}, plus motion without a pressed button. */
    MOTION;

    int controlArgument() {
        return ordinal();
    }
}
