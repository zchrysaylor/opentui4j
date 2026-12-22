package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.util.Objects;

/**
 * A mouse event for {@link EmbeddedTerminal#encodeMouse(TerminalMouse)}.
 *
 * @param button an {@code OT_EMBEDDED_TERMINAL_BUTTON_*} value; {@code BUTTON_NONE} for motion without a button
 * @param mods {@code OT_EMBEDDED_TERMINAL_MOD_*} bits
 * @param anyButtonPressed whether any button is held
 * @param x the column in the terminal's screen
 * @param y the row in the terminal's screen
 */
public record TerminalMouse(Action action, int button, int mods, boolean anyButtonPressed, float x, float y) {
    /** What the mouse did. */
    public enum Action {
        PRESS(OpenTuiConstants.OT_EMBEDDED_TERMINAL_MOUSE_PRESS),
        RELEASE(OpenTuiConstants.OT_EMBEDDED_TERMINAL_MOUSE_RELEASE),
        MOTION(OpenTuiConstants.OT_EMBEDDED_TERMINAL_MOUSE_MOTION);

        private final int raw;

        Action(int raw) {
            this.raw = raw;
        }

        public int raw() {
            return raw;
        }
    }

    public TerminalMouse {
        Objects.requireNonNull(action, "action");
    }
}
