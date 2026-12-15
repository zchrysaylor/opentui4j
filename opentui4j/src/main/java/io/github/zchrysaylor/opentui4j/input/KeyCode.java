package io.github.zchrysaylor.opentui4j.input;

import static io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants.*;

import io.github.zchrysaylor.opentui4j.input.KeyCode.Special;
import java.util.Locale;

/**
 * Which key an event names: a character, a named special key, a function key, or an unnamed Kitty functional key.
 *
 * <p>The canonical key name is {@link #keyName()} (an enum's {@code name()} is final, so the interface cannot reuse
 * that method name).
 */
public sealed interface KeyCode permits KeyCode.Char, KeyCode.Special, KeyCode.Function, KeyCode.Other {

    /** The canonical OpenTUI key name: {@code "return"}, {@code "escape"}, {@code "f5"}, {@code "space"}, {@code "a"}. */
    String keyName();

    /** A text key. Shift is already applied: Shift+a reports {@code 'A'}. */
    record Char(int codePoint) implements KeyCode {
        public Char {
            if (!Character.isValidCodePoint(codePoint)) {
                throw new IllegalArgumentException("invalid code point: " + codePoint);
            }
        }

        public Char(char c) {
            this((int) c);
        }

        public String asString() {
            return Character.toString(codePoint);
        }

        /** The single code point for lowercase, or this code point when lowercase is several. */
        public int lowercase() {
            String lower = asString().toLowerCase(Locale.ROOT);
            return lower.codePointCount(0, lower.length()) == 1 ? lower.codePointAt(0) : codePoint;
        }

        /** The single code point for uppercase, or this code point when uppercase is several. */
        public int uppercase() {
            String upper = asString().toUpperCase(Locale.ROOT);
            return upper.codePointCount(0, upper.length()) == 1 ? upper.codePointAt(0) : codePoint;
        }

        @Override
        public String keyName() {
            return codePoint == ' ' ? "space" : Character.toString(lowercase());
        }

        @Override
        public String toString() {
            return "Char[" + asString() + "]";
        }
    }

    /** Named keys that are not text. */
    enum Special implements KeyCode {
        ENTER("return"),
        /** A legacy line feed byte, which terminals send for Ctrl+J and some for Ctrl+Enter. */
        LINE_FEED("linefeed"),
        ESCAPE("escape"),
        TAB("tab"),
        /** Shift+Tab as legacy terminals report it. Shortcuts treat {@code shift+tab} and {@code backtab} alike. */
        BACK_TAB("tab"),
        BACKSPACE("backspace"),
        INSERT("insert"),
        DELETE("delete"),
        LEFT("left"),
        RIGHT("right"),
        UP("up"),
        DOWN("down"),
        PAGE_UP("pageup"),
        PAGE_DOWN("pagedown"),
        HOME("home"),
        END("end"),
        CAPS_LOCK("capslock"),
        SCROLL_LOCK("scrolllock"),
        NUM_LOCK("numlock"),
        PRINT_SCREEN("printscreen"),
        PAUSE("pause"),
        MENU("menu"),
        /** The keypad's center key. */
        KEYPAD_BEGIN("keypadbegin"),
        MEDIA_PLAY("mediaplay"),
        MEDIA_PAUSE("mediapause"),
        MEDIA_PLAY_PAUSE("mediaplaypause"),
        MEDIA_REVERSE("mediareverse"),
        MEDIA_STOP("mediastop"),
        MEDIA_FAST_FORWARD("mediafastforward"),
        MEDIA_REWIND("mediarewind"),
        MEDIA_TRACK_NEXT("mediatracknext"),
        MEDIA_TRACK_PREVIOUS("mediatrackprevious"),
        MEDIA_RECORD("mediarecord"),
        LOWER_VOLUME("lowervolume"),
        RAISE_VOLUME("raisevolume"),
        MUTE_VOLUME("mutevolume"),
        LEFT_SHIFT("leftshift"),
        LEFT_CONTROL("leftcontrol"),
        LEFT_ALT("leftalt"),
        LEFT_SUPER("leftsuper"),
        LEFT_HYPER("lefthyper"),
        LEFT_META("leftmeta"),
        RIGHT_SHIFT("rightshift"),
        RIGHT_CONTROL("rightcontrol"),
        RIGHT_ALT("rightalt"),
        RIGHT_SUPER("rightsuper"),
        RIGHT_HYPER("righthyper"),
        RIGHT_META("rightmeta"),
        ISO_LEVEL3_SHIFT("isolevel3shift"),
        ISO_LEVEL5_SHIFT("isolevel5shift");

        private final String keyName;

        Special(String keyName) {
            this.keyName = keyName;
        }

        @Override
        public String keyName() {
            return keyName;
        }
    }

    /** Function keys F1 through F35. */
    record Function(int number) implements KeyCode {
        public Function {
            if (number < 1 || number > 35) {
                throw new IllegalArgumentException("function key out of range 1..35: " + number);
            }
        }

        @Override
        public String keyName() {
            return "f" + number;
        }
    }

    /** A Kitty functional key this library does not name, by its code. */
    record Other(int code) implements KeyCode {
        @Override
        public String keyName() {
            return "key" + code;
        }
    }

    static KeyCode character(int codePoint) {
        return new Char(codePoint);
    }

    static KeyCode function(int number) {
        return new Function(number);
    }

    /**
     * Converts a native {@code OT_INPUT_KEY_*} code or Unicode code point. Keypad keys become the keys they stand
     * for: keypad 1 is {@code Char('1')}, keypad Enter is {@link Special#ENTER}, keypad Left is {@link Special#LEFT}.
     */
    static KeyCode fromNativeCode(int code) {
        switch (code) {
            case OT_INPUT_KEY_ESCAPE: return Special.ESCAPE;
            case OT_INPUT_KEY_ENTER, OT_INPUT_KEY_KP_ENTER: return Special.ENTER;
            case 10: return Special.LINE_FEED;
            case OT_INPUT_KEY_TAB: return Special.TAB;
            case OT_INPUT_KEY_BACKSPACE, 8: return Special.BACKSPACE;
            case OT_INPUT_KEY_KP_DECIMAL: return new Char('.');
            case OT_INPUT_KEY_KP_DIVIDE: return new Char('/');
            case OT_INPUT_KEY_KP_MULTIPLY: return new Char('*');
            case OT_INPUT_KEY_KP_SUBTRACT: return new Char('-');
            case OT_INPUT_KEY_KP_ADD: return new Char('+');
            case OT_INPUT_KEY_KP_EQUAL: return new Char('=');
            case OT_INPUT_KEY_KP_SEPARATOR: return new Char(',');
            case OT_INPUT_KEY_KP_BEGIN: return Special.KEYPAD_BEGIN;
            default: break;
        }
        if (code >= OT_INPUT_KEY_INSERT && code <= OT_INPUT_KEY_MENU) {
            return NativeKeys.FUNCTIONAL[code - OT_INPUT_KEY_INSERT];
        }
        if (code >= OT_INPUT_KEY_F1 && code <= OT_INPUT_KEY_F35) {
            return new Function(code - OT_INPUT_KEY_F1 + 1);
        }
        if (code >= OT_INPUT_KEY_KP_0 && code <= OT_INPUT_KEY_KP_9) {
            return new Char('0' + (code - OT_INPUT_KEY_KP_0));
        }
        if (code >= OT_INPUT_KEY_KP_LEFT && code <= OT_INPUT_KEY_KP_DELETE) {
            return NativeKeys.KEYPAD[code - OT_INPUT_KEY_KP_LEFT];
        }
        if (code >= OT_INPUT_KEY_MEDIA_PLAY && code <= OT_INPUT_KEY_ISO_LEVEL5_SHIFT) {
            return NativeKeys.MEDIA_AND_MODIFIERS[code - OT_INPUT_KEY_MEDIA_PLAY];
        }
        if (Character.isValidCodePoint(code) && code > 0) {
            return new Char(code);
        }
        return new Other(code);
    }
}

/** Lookup tables for {@link KeyCode#fromNativeCode(int)}, in native code order. */
final class NativeKeys {
    private NativeKeys() {}

    static final Special[] FUNCTIONAL = {
        Special.INSERT, Special.DELETE, Special.LEFT, Special.RIGHT, Special.UP, Special.DOWN,
        Special.PAGE_UP, Special.PAGE_DOWN, Special.HOME, Special.END, Special.CAPS_LOCK,
        Special.SCROLL_LOCK, Special.NUM_LOCK, Special.PRINT_SCREEN, Special.PAUSE, Special.MENU,
    };

    static final Special[] KEYPAD = {
        Special.LEFT, Special.RIGHT, Special.UP, Special.DOWN, Special.PAGE_UP, Special.PAGE_DOWN,
        Special.HOME, Special.END, Special.INSERT, Special.DELETE,
    };

    static final Special[] MEDIA_AND_MODIFIERS = {
        Special.MEDIA_PLAY, Special.MEDIA_PAUSE, Special.MEDIA_PLAY_PAUSE, Special.MEDIA_REVERSE,
        Special.MEDIA_STOP, Special.MEDIA_FAST_FORWARD, Special.MEDIA_REWIND, Special.MEDIA_TRACK_NEXT,
        Special.MEDIA_TRACK_PREVIOUS, Special.MEDIA_RECORD, Special.LOWER_VOLUME, Special.RAISE_VOLUME,
        Special.MUTE_VOLUME, Special.LEFT_SHIFT, Special.LEFT_CONTROL, Special.LEFT_ALT, Special.LEFT_SUPER,
        Special.LEFT_HYPER, Special.LEFT_META, Special.RIGHT_SHIFT, Special.RIGHT_CONTROL, Special.RIGHT_ALT,
        Special.RIGHT_SUPER, Special.RIGHT_HYPER, Special.RIGHT_META, Special.ISO_LEVEL3_SHIFT,
        Special.ISO_LEVEL5_SHIFT,
    };
}
