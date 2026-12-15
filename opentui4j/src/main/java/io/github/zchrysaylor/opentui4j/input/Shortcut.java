package io.github.zchrysaylor.opentui4j.input;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A key with modifiers, such as {@code ctrl+c}, normalized so equal shortcuts compare equal.
 *
 * <p>Shift is part of a character: {@code "shift+a"} and {@code "A"} are the same shortcut, and both match a key that
 * reports {@code Char('A')} with or without Shift. Shift+Tab is always {@link KeyCode.Special#BACK_TAB} with Shift.
 * Lock keys are ignored.
 */
public record Shortcut(KeyCode code, Modifiers modifiers) {

    private static final Map<String, KeyCode> NAMED = Map.ofEntries(
            Map.entry("enter", KeyCode.Special.ENTER),
            Map.entry("return", KeyCode.Special.ENTER),
            Map.entry("linefeed", KeyCode.Special.LINE_FEED),
            Map.entry("tab", KeyCode.Special.TAB),
            Map.entry("backtab", KeyCode.Special.BACK_TAB),
            Map.entry("backspace", KeyCode.Special.BACKSPACE),
            Map.entry("escape", KeyCode.Special.ESCAPE),
            Map.entry("esc", KeyCode.Special.ESCAPE),
            Map.entry("up", KeyCode.Special.UP),
            Map.entry("down", KeyCode.Special.DOWN),
            Map.entry("left", KeyCode.Special.LEFT),
            Map.entry("right", KeyCode.Special.RIGHT),
            Map.entry("home", KeyCode.Special.HOME),
            Map.entry("end", KeyCode.Special.END),
            Map.entry("pageup", KeyCode.Special.PAGE_UP),
            Map.entry("pagedown", KeyCode.Special.PAGE_DOWN),
            Map.entry("insert", KeyCode.Special.INSERT),
            Map.entry("delete", KeyCode.Special.DELETE),
            Map.entry("del", KeyCode.Special.DELETE),
            Map.entry("space", new KeyCode.Char(' ')),
            Map.entry("capslock", KeyCode.Special.CAPS_LOCK),
            Map.entry("scrolllock", KeyCode.Special.SCROLL_LOCK),
            Map.entry("numlock", KeyCode.Special.NUM_LOCK),
            Map.entry("printscreen", KeyCode.Special.PRINT_SCREEN),
            Map.entry("pause", KeyCode.Special.PAUSE),
            Map.entry("menu", KeyCode.Special.MENU),
            Map.entry("keypadbegin", KeyCode.Special.KEYPAD_BEGIN));

    /** Normalizes Shift into characters and Shift+Tab into BackTab, and drops lock keys. */
    public Shortcut {
        Objects.requireNonNull(code, "code");
        modifiers = Objects.requireNonNull(modifiers, "modifiers").withoutLocks();
        if (code instanceof KeyCode.Char character) {
            if (modifiers.hasShift()) {
                modifiers = modifiers.without(Modifiers.SHIFT);
                code = new KeyCode.Char(character.uppercase());
            }
        } else if (code == KeyCode.Special.BACK_TAB || (code == KeyCode.Special.TAB && modifiers.hasShift())) {
            code = KeyCode.Special.BACK_TAB;
            modifiers = modifiers.or(Modifiers.SHIFT);
        }
    }

    public Shortcut(KeyCode code) {
        this(code, Modifiers.NONE);
    }

    /** The shortcut a key event is, normalized. */
    public static Shortcut of(KeyEvent key) {
        return new Shortcut(key.code(), key.modifiers());
    }

    /**
     * Parses names such as {@code "q"}, {@code "ctrl+c"}, {@code "shift+tab"}, {@code "alt+enter"}, {@code "ctrl++"},
     * {@code "esc"}, {@code "space"}, or {@code "f5"}.
     *
     * <p>Modifiers are {@code shift}, {@code alt} (or {@code option}), {@code ctrl} (or {@code control}), {@code super}
     * (or {@code cmd}), {@code hyper}, and {@code meta}. Key names are case-insensitive except single characters;
     * {@code key57441} names a Kitty functional key by number. Returns empty for an unknown name.
     */
    public static Optional<Shortcut> parse(String text) {
        if (text == null || text.isEmpty()) {
            return Optional.empty();
        }
        String[] parts = text.split("\\+", -1);
        Modifiers modifiers = Modifiers.NONE;
        String key = null;
        for (int index = 0; index < parts.length; index++) {
            String part = parts[index];
            // A trailing empty pair means the key itself is '+', as in "ctrl++".
            if (part.isEmpty() && index + 1 < parts.length && parts[index + 1].isEmpty()) {
                index++;
                part = "+";
            }
            if (index + 1 < parts.length) {
                Modifiers modifier = switch (part.toLowerCase(Locale.ROOT)) {
                    case "shift" -> Modifiers.SHIFT;
                    case "alt", "option" -> Modifiers.ALT;
                    case "ctrl", "control" -> Modifiers.CTRL;
                    case "super", "cmd" -> Modifiers.SUPER;
                    case "hyper" -> Modifiers.HYPER;
                    case "meta" -> Modifiers.META;
                    default -> null;
                };
                if (modifier == null) {
                    return Optional.empty();
                }
                modifiers = modifiers.or(modifier);
            } else {
                key = part;
            }
        }
        if (key == null || key.isEmpty()) {
            return Optional.empty();
        }
        if (key.codePointCount(0, key.length()) == 1) {
            return Optional.of(new Shortcut(new KeyCode.Char(key.codePointAt(0)), modifiers));
        }
        String lower = key.toLowerCase(Locale.ROOT);
        KeyCode code = NAMED.get(lower);
        if (code == null) {
            code = numbered(lower);
        }
        return code == null ? Optional.empty() : Optional.of(new Shortcut(code, modifiers));
    }

    /** Parses like {@link #parse(String)}, throwing {@link IllegalArgumentException} for an unknown name. */
    public static Shortcut of(String text) {
        return parse(text).orElseThrow(() -> new IllegalArgumentException("unknown shortcut \"" + text + "\""));
    }

    private static KeyCode numbered(String name) {
        try {
            if (name.startsWith("f") && name.length() <= 3) {
                int number = Integer.parseInt(name.substring(1));
                return number >= 1 && number <= 35 && Character.isDigit(name.charAt(1)) ? new KeyCode.Function(number) : null;
            }
            if (name.startsWith("key") && name.length() > 3 && Character.isDigit(name.charAt(3))) {
                return KeyCode.fromNativeCode(Integer.parseInt(name.substring(3)));
            }
        } catch (NumberFormatException ignored) {
            // Not a number: an unknown name.
        }
        return null;
    }

    /** Whether a press or repeat of {@code key} is this shortcut. Releases never match. */
    public boolean matches(KeyEvent key) {
        return key.kind() != KeyEventKind.RELEASE && of(key).equals(this);
    }

    /** The shortcut in the form {@link #parse(String)} reads, such as {@code ctrl+shift+a} or {@code alt+enter}. */
    @Override
    public String toString() {
        Modifiers shown = modifiers;
        String name;
        if (code instanceof KeyCode.Char character) {
            int lower = character.lowercase();
            if (lower != character.codePoint()) {
                shown = shown.or(Modifiers.SHIFT);
            }
            name = character.codePoint() == ' ' ? "space" : Character.toString(lower);
        } else {
            name = code.keyName();
        }
        StringBuilder builder = new StringBuilder();
        if (shown.hasCtrl()) builder.append("ctrl+");
        if (shown.hasAlt()) builder.append("alt+");
        if (shown.hasShift()) builder.append("shift+");
        if (shown.hasSuper()) builder.append("super+");
        if (shown.hasHyper()) builder.append("hyper+");
        if (shown.hasMeta()) builder.append("meta+");
        return builder.append(name).toString();
    }
}
