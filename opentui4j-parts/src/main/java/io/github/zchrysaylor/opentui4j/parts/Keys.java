package io.github.zchrysaylor.opentui4j.parts;

import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;

/** Key classification shared by the parts. */
public final class Keys {
    private Keys() {}

    /** Whether the event is a press or repeat with no modifiers other than locks. */
    public static boolean plain(KeyEvent key) {
        return !key.isRelease() && key.modifiers().withoutLocks().isEmpty();
    }

    /** Whether the event is a press or repeat with Shift as the only modifier. */
    public static boolean shiftOnly(KeyEvent key) {
        return !key.isRelease() && key.modifiers().withoutLocks().equals(Modifiers.SHIFT);
    }

    public static boolean isSpace(KeyEvent key) {
        return key.code() instanceof KeyCode.Char c && c.codePoint() == ' ';
    }

    public static boolean isEnter(KeyEvent key) {
        return key.code() == KeyCode.Special.ENTER;
    }

    public static boolean is(KeyEvent key, KeyCode.Special special) {
        return key.code() == special;
    }

    /** Tab or Shift+Tab (including the legacy back-tab code). */
    public static boolean isTab(KeyEvent key) {
        return key.code() == KeyCode.Special.TAB || key.code() == KeyCode.Special.BACK_TAB;
    }

    /** Whether a Tab key moves backwards. */
    public static boolean isBackTab(KeyEvent key) {
        return key.code() == KeyCode.Special.BACK_TAB || (key.code() == KeyCode.Special.TAB && key.modifiers().hasShift());
    }
}
