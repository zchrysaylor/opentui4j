package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.util.Objects;

/**
 * A key event for {@link EmbeddedTerminal#encodeKey(TerminalKey)}.
 *
 * @param key the physical key's W3C code, such as {@code KeyA}, {@code Enter}, or {@code ArrowUp}; empty when unknown
 * @param mods {@code OT_EMBEDDED_TERMINAL_MOD_*} bits
 * @param consumedMods the modifiers that produced {@code text}, such as shift for {@code A}
 * @param text the text the key types; empty for none
 * @param unshiftedCodepoint the code point the key types without modifiers, or 0
 * @param composing whether an input method is composing
 */
public record TerminalKey(Action action, String key, int mods, int consumedMods, String text, int unshiftedCodepoint,
        boolean composing) {
    /** What happened to the key. */
    public enum Action {
        RELEASE(OpenTuiConstants.OT_EMBEDDED_TERMINAL_KEY_RELEASE),
        PRESS(OpenTuiConstants.OT_EMBEDDED_TERMINAL_KEY_PRESS),
        REPEAT(OpenTuiConstants.OT_EMBEDDED_TERMINAL_KEY_REPEAT);

        private final int raw;

        Action(int raw) {
            this.raw = raw;
        }

        public int raw() {
            return raw;
        }
    }

    public TerminalKey {
        action = Objects.requireNonNullElse(action, Action.PRESS);
        key = Objects.requireNonNullElse(key, "");
        text = Objects.requireNonNullElse(text, "");
    }

    /** A press of a key that types no text. */
    public static TerminalKey press(String key, int mods) {
        return new TerminalKey(Action.PRESS, key, mods, 0, "", 0, false);
    }
}
