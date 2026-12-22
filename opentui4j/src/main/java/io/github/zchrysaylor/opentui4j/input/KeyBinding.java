package io.github.zchrysaylor.opentui4j.input;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A key with exact modifiers and the action it runs, as {@code @opentui/core}'s configurable key bindings are. A binding
 * without an action turns a default binding for the same key off.
 *
 * <p>Names are {@link KeyCode#keyName()}s, so letters are lowercase and Shift is a modifier: Shift+A is {@code "a"} with
 * {@code shift}. {@code meta} is Alt (Option) or Meta.
 *
 * @param name the key name, or an alias from the {@link KeyAliasMap} the bindings are used with
 * @param action the action, or {@code null} to unbind the key
 * @param <A> the action type, usually an enum
 */
public record KeyBinding<A>(String name, boolean ctrl, boolean shift, boolean meta, boolean superKey, A action) {
    public KeyBinding {
        Objects.requireNonNull(name, "name");
        if (name.isEmpty()) {
            throw new IllegalArgumentException("a key binding needs a key name");
        }
    }

    /**
     * A binding for a key such as {@code "return"}, {@code "ctrl+shift+z"}, {@code "alt+left"}, {@code "ctrl++"}, or
     * {@code "A"} (the same as {@code "shift+a"}). Modifiers are {@code ctrl} (or {@code control}), {@code shift},
     * {@code meta} (or {@code alt}, {@code option}), and {@code super} (or {@code cmd}).
     *
     * @throws IllegalArgumentException for an unknown modifier or a missing key name
     */
    public static <A> KeyBinding<A> of(String shortcut, A action) {
        Objects.requireNonNull(shortcut, "shortcut");
        // The key itself may be '+', alone or after modifiers.
        int split = shortcut.equals("+") || shortcut.endsWith("++")
                ? shortcut.length() - 2
                : shortcut.lastIndexOf('+');
        String name = shortcut.substring(split + 1);
        boolean ctrl = false;
        boolean shift = false;
        boolean meta = false;
        boolean superKey = false;
        if (split >= 0) {
            for (String modifier : shortcut.substring(0, split).split("\\+", -1)) {
                switch (modifier.toLowerCase(Locale.ROOT)) {
                    case "ctrl", "control" -> ctrl = true;
                    case "shift" -> shift = true;
                    case "meta", "alt", "option" -> meta = true;
                    case "super", "cmd" -> superKey = true;
                    default -> throw new IllegalArgumentException(
                            "unknown modifier \"" + modifier + "\" in key binding \"" + shortcut + "\"");
                }
            }
        }
        if (name.equals(" ")) {
            name = "space";
        } else if (!name.isEmpty()) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (name.codePointCount(0, name.length()) == 1 && !lower.equals(name)) {
                shift = true;
            }
            name = lower;
        }
        return new KeyBinding<>(name, ctrl, shift, meta, superKey, action);
    }

    public static <A> KeyBinding<A> of(String name, boolean ctrl, boolean shift, boolean meta, boolean superKey, A action) {
        return new KeyBinding<>(name, ctrl, shift, meta, superKey, action);
    }

    /** A binding that turns the default binding for {@code shortcut} off. */
    public static <A> KeyBinding<A> unbind(String shortcut) {
        return of(shortcut, null);
    }

    public boolean isUnbind() {
        return action == null;
    }

    /** The key in the form {@link #of(String, Object)} reads, such as {@code ctrl+shift+y}. */
    public String shortcut() {
        StringBuilder out = new StringBuilder();
        if (ctrl) out.append("ctrl+");
        if (shift) out.append("shift+");
        if (meta) out.append("meta+");
        if (superKey) out.append("super+");
        return out.append(name).toString();
    }

    private Key key() {
        return new Key(name, ctrl, shift, meta, superKey);
    }

    private record Key(String name, boolean ctrl, boolean shift, boolean meta, boolean superKey) {
        Key withName(String name) {
            return new Key(name, ctrl, shift, meta, superKey);
        }

        Key withoutShift() {
            return new Key(name, ctrl, false, meta, superKey);
        }
    }

    /** Key bindings merged for lookup. Immutable. */
    public static final class Table<A> {
        private final List<KeyBinding<A>> bindings;
        /** Unbound keys map to {@code null}. */
        private final Map<Key, A> actions;

        private Table(List<KeyBinding<A>> bindings, Map<Key, A> actions) {
            this.bindings = bindings;
            this.actions = actions;
        }

        /**
         * Merges bindings. An override replaces the default for the same key and modifiers, or removes it if it has no
         * action; of several bindings for one key the last counts. A binding for an alias also binds the key the alias
         * stands for, so {@code unbind("enter")} removes a default for {@code "return"}.
         */
        public static <A> Table<A> merge(List<KeyBinding<A>> defaults, List<KeyBinding<A>> overrides, KeyAliasMap aliases) {
            Map<Key, KeyBinding<A>> merged = new LinkedHashMap<>();
            Map<Key, A> actions = new HashMap<>();
            for (List<KeyBinding<A>> layer : List.of(defaults, overrides)) {
                for (KeyBinding<A> binding : layer) {
                    Key key = binding.key();
                    merged.put(key, binding);
                    actions.put(key, binding.action());
                    String resolved = resolveAll(aliases, key.name());
                    if (!resolved.equals(key.name())) {
                        actions.put(key.withName(resolved), binding.action());
                    }
                }
            }
            // An alias or canonical key in a later binding can replace or unbind an earlier binding.
            List<KeyBinding<A>> bound = merged.values().stream()
                    .filter(binding -> {
                        if (binding.isUnbind()) {
                            return false;
                        }
                        Key key = binding.key();
                        String resolved = resolveAll(aliases, key.name());
                        Key effective = resolved.equals(key.name()) ? key : key.withName(resolved);
                        return binding.action().equals(actions.get(key))
                                && binding.action().equals(actions.get(effective));
                    })
                    .toList();
            return new Table<>(bound, actions);
        }

        private static String resolveAll(KeyAliasMap aliases, String name) {
            String current = name;
            for (int hop = 0; hop < 8; hop++) {
                String next = aliases.resolve(current);
                if (next.equals(current)) {
                    return current;
                }
                current = next;
            }
            return current;
        }

        /** Merges with {@link KeyAliasMap#DEFAULT}. */
        public static <A> Table<A> merge(List<KeyBinding<A>> defaults, List<KeyBinding<A>> overrides) {
            return merge(defaults, overrides, KeyAliasMap.DEFAULT);
        }

        /** The bindings in effect, as written: aliases are not resolved. */
        public List<KeyBinding<A>> bindings() {
            return bindings;
        }

        /**
         * The action for a key press or repeat. Ctrl, Shift, Alt or Meta, and Super must match exactly; Hyper and lock
         * keys do not count. A symbol typed with Shift, such as {@code ?}, also matches a binding without Shift, since
         * only some terminals report that Shift.
         */
        public Optional<A> match(KeyEvent event) {
            if (event.isRelease()) {
                return Optional.empty();
            }
            KeyCode code = event.code();
            Modifiers modifiers = event.modifiers();
            boolean upper = code instanceof KeyCode.Char character && character.lowercase() != character.codePoint();
            boolean shift = modifiers.hasShift() || upper || code == KeyCode.Special.BACK_TAB;
            Key key = new Key(event.keyName(), modifiers.hasCtrl(), shift, modifiers.hasAlt() || modifiers.hasMeta(),
                    modifiers.hasSuper());
            if (shift && !actions.containsKey(key) && isSymbol(code)) {
                key = key.withoutShift();
            }
            return Optional.ofNullable(actions.get(key));
        }

        /** Whether the key is a character that has no case, so Shift chose the character itself. */
        private static boolean isSymbol(KeyCode code) {
            return code instanceof KeyCode.Char character && character.codePoint() != ' '
                    && character.lowercase() == character.uppercase();
        }
    }
}
