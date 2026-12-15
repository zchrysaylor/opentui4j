package io.github.zchrysaylor.opentui4j.input;

import java.util.Objects;

/**
 * A key press, repeat, or release.
 *
 * @param code the key
 * @param kind press, repeat, or release
 * @param modifiers held modifiers
 * @param text the text the key inserts, or empty
 * @param kitty whether a Kitty-protocol terminal reported the key
 * @param typed whether the key is a typed character whose code shares the private-use range with Kitty functional keys
 */
public record KeyEvent(KeyCode code, KeyEventKind kind, Modifiers modifiers, String text, boolean kitty, boolean typed) {
    public KeyEvent {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(modifiers, "modifiers");
        text = text == null ? "" : text;
    }

    public KeyEvent(KeyCode code, Modifiers modifiers) {
        this(code, KeyEventKind.PRESS, modifiers, defaultText(code, modifiers), false, false);
    }

    public static KeyEvent press(KeyCode code) {
        return new KeyEvent(code, Modifiers.NONE);
    }

    public static KeyEvent press(KeyCode code, Modifiers modifiers) {
        return new KeyEvent(code, modifiers);
    }

    public static KeyEvent character(char c) {
        return new KeyEvent(new KeyCode.Char(c), Modifiers.NONE);
    }

    public static KeyEvent character(char c, Modifiers modifiers) {
        return new KeyEvent(new KeyCode.Char(c), modifiers);
    }

    public static KeyEvent character(int codePoint, Modifiers modifiers) {
        return new KeyEvent(new KeyCode.Char(codePoint), modifiers);
    }

    /**
     * The press a shortcut names, as a terminal reports it: Shift applies to characters, so {@code "shift+a"} gives
     * {@code Char('A')} with SHIFT.
     *
     * @throws IllegalArgumentException for an unknown shortcut name
     */
    public static KeyEvent fromShortcut(String shortcut) {
        Shortcut parsed = Shortcut.of(shortcut);
        Modifiers modifiers = parsed.modifiers();
        if (parsed.code() instanceof KeyCode.Char character && character.lowercase() != character.codePoint()) {
            modifiers = modifiers.or(Modifiers.SHIFT);
        }
        return new KeyEvent(parsed.code(), modifiers);
    }

    /** The text a key inserts: a character's own text unless Ctrl, Alt, Super, or Meta is held. */
    static String defaultText(KeyCode code, Modifiers modifiers) {
        if (code instanceof KeyCode.Char character
                && !modifiers.hasCtrl() && !modifiers.hasAlt() && !modifiers.hasSuper() && !modifiers.hasMeta()) {
            return character.asString();
        }
        return "";
    }

    /** The same key with another kind. */
    public KeyEvent withKind(KeyEventKind kind) {
        return new KeyEvent(code, kind, modifiers, text, kitty, typed);
    }

    public boolean isPress() {
        return kind == KeyEventKind.PRESS;
    }

    public boolean isRepeat() {
        return kind == KeyEventKind.REPEAT;
    }

    public boolean isRelease() {
        return kind == KeyEventKind.RELEASE;
    }

    /**
     * Whether this press or repeat matches a shortcut such as {@code "q"}, {@code "ctrl+c"}, {@code "shift+tab"},
     * {@code "alt+enter"}, {@code "up"}, {@code "space"}, or {@code "escape"}.
     *
     * @throws IllegalArgumentException for a name {@link Shortcut#parse(String)} rejects, so a typo shows up the first
     *     time a key arrives instead of never matching
     */
    public boolean matches(String shortcut) {
        return Shortcut.of(shortcut).matches(this);
    }

    public boolean matches(Shortcut shortcut) {
        return shortcut.matches(this);
    }

    /** Whether this press or repeat is the key with no modifiers other than locks (and Shift for characters). */
    public boolean matches(KeyCode code) {
        return new Shortcut(code).matches(this);
    }

    /** The canonical key name, such as {@code "return"}, {@code "up"}, {@code "f5"}, {@code "space"}, or {@code "a"}. */
    public String keyName() {
        return code.keyName();
    }

    /** The normalized shortcut this event is. */
    public Shortcut toShortcut() {
        return Shortcut.of(this);
    }
}
