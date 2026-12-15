package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Kitty keyboard protocol flags. Native code enables them only when the terminal supports the protocol. */
public record KittyKeyboard(int bits) {
    public static final KittyKeyboard OFF = new KittyKeyboard(0);
    public static final KittyKeyboard DISAMBIGUATE = new KittyKeyboard(OpenTuiConstants.OT_KITTY_KEYBOARD_DISAMBIGUATE);
    public static final KittyKeyboard EVENT_TYPES = new KittyKeyboard(OpenTuiConstants.OT_KITTY_KEYBOARD_EVENT_TYPES);
    public static final KittyKeyboard ALTERNATE_KEYS =
            new KittyKeyboard(OpenTuiConstants.OT_KITTY_KEYBOARD_ALTERNATE_KEYS);
    public static final KittyKeyboard ALL_KEYS_AS_ESCAPES =
            new KittyKeyboard(OpenTuiConstants.OT_KITTY_KEYBOARD_ALL_KEYS_AS_ESCAPES);
    public static final KittyKeyboard ASSOCIATED_TEXT = new KittyKeyboard(OpenTuiConstants.OT_KITTY_KEYBOARD_REPORT_TEXT);

    public KittyKeyboard {
        bits &= OpenTuiConstants.OT_KITTY_KEYBOARD_ALL;
    }

    public KittyKeyboard or(KittyKeyboard other) {
        return new KittyKeyboard(bits | other.bits);
    }

    public boolean contains(KittyKeyboard other) {
        return (bits & other.bits) == other.bits;
    }
}
