package io.github.zchrysaylor.opentui4j.input;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Other names for keys in {@link KeyBinding}s: a binding for an alias also binds the key it stands for. An alias stands
 * for one key name; it is not looked up again. Immutable.
 *
 * @param aliases key names by alias
 */
public record KeyAliasMap(Map<String, String> aliases) {
    public static final KeyAliasMap EMPTY = new KeyAliasMap(Map.of());

    /** {@code @opentui/core}'s aliases: {@code enter}, {@code esc}, and the {@code kp*} keypad keys. */
    public static final KeyAliasMap DEFAULT = new KeyAliasMap(Map.ofEntries(
            Map.entry("enter", "return"),
            Map.entry("esc", "escape"),
            Map.entry("kp0", "0"),
            Map.entry("kp1", "1"),
            Map.entry("kp2", "2"),
            Map.entry("kp3", "3"),
            Map.entry("kp4", "4"),
            Map.entry("kp5", "5"),
            Map.entry("kp6", "6"),
            Map.entry("kp7", "7"),
            Map.entry("kp8", "8"),
            Map.entry("kp9", "9"),
            Map.entry("kpdecimal", "."),
            Map.entry("kpdivide", "/"),
            Map.entry("kpmultiply", "*"),
            Map.entry("kpminus", "-"),
            Map.entry("kpplus", "+"),
            Map.entry("kpenter", "enter"),
            Map.entry("kpequal", "="),
            Map.entry("kpseparator", ","),
            Map.entry("kpleft", "left"),
            Map.entry("kpright", "right"),
            Map.entry("kpup", "up"),
            Map.entry("kpdown", "down"),
            Map.entry("kppageup", "pageup"),
            Map.entry("kppagedown", "pagedown"),
            Map.entry("kphome", "home"),
            Map.entry("kpend", "end"),
            Map.entry("kpinsert", "insert"),
            Map.entry("kpdelete", "delete")));

    public KeyAliasMap {
        aliases = Map.copyOf(aliases);
    }

    /** The default aliases with {@code custom} added; a custom alias replaces a default one of the same name. */
    public static KeyAliasMap withDefaults(Map<String, String> custom) {
        return DEFAULT.merge(custom);
    }

    /** These aliases with {@code custom} added, replacing those of the same name. */
    public KeyAliasMap merge(Map<String, String> custom) {
        if (custom.isEmpty()) {
            return this;
        }
        Map<String, String> merged = new HashMap<>(aliases);
        merged.putAll(custom);
        return new KeyAliasMap(merged);
    }

    /** These aliases with one more. */
    public KeyAliasMap with(String alias, String name) {
        return merge(Map.of(alias, name));
    }

    /** The key name {@code name} is an alias for, or {@code name} itself. */
    public String resolve(String name) {
        return aliases.getOrDefault(Objects.requireNonNull(name, "name"), name);
    }
}
