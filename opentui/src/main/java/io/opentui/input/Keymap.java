package io.opentui.input;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Maps shortcuts to actions. Binding a shortcut again replaces its action; each shortcut has at most one action, and
 * an action may have several shortcuts. Not thread-safe.
 *
 * @param <A> the action type
 */
public final class Keymap<A> {
    private final Map<Shortcut, A> entries = new LinkedHashMap<>();

    public Keymap() {}

    /** A copy of another keymap. */
    public Keymap(Keymap<A> other) {
        entries.putAll(other.entries);
    }

    /**
     * Binds a shortcut name, such as {@code "ctrl+s"}, and returns this keymap.
     *
     * @throws IllegalArgumentException for an unknown shortcut name
     */
    public Keymap<A> bind(String shortcut, A action) {
        return bind(Shortcut.of(shortcut), action);
    }

    public Keymap<A> bind(Shortcut shortcut, A action) {
        put(shortcut, action);
        return this;
    }

    public Keymap<A> bind(KeyCode code, A action) {
        return bind(new Shortcut(code), action);
    }

    /** Binds a shortcut and returns the action it had. */
    public Optional<A> put(Shortcut shortcut, A action) {
        Objects.requireNonNull(shortcut, "shortcut");
        Objects.requireNonNull(action, "action");
        return Optional.ofNullable(entries.put(shortcut, action));
    }

    /** Removes a shortcut's binding and returns this keymap. */
    public Keymap<A> unbind(String shortcut) {
        return unbind(Shortcut.of(shortcut));
    }

    public Keymap<A> unbind(Shortcut shortcut) {
        remove(shortcut);
        return this;
    }

    /** Removes a shortcut's binding and returns the action it had. */
    public Optional<A> remove(Shortcut shortcut) {
        return Optional.ofNullable(entries.remove(shortcut));
    }

    /** Removes every shortcut bound to an action. */
    public Keymap<A> unbindAction(A action) {
        entries.values().removeIf(bound -> bound.equals(action));
        return this;
    }

    /** The action for a key press or repeat; releases resolve to nothing. */
    public Optional<A> resolve(KeyEvent key) {
        if (key.isRelease()) {
            return Optional.empty();
        }
        A exact = entries.get(Shortcut.of(key));
        if (exact != null) {
            return Optional.of(exact);
        }
        for (Map.Entry<Shortcut, A> entry : entries.entrySet()) {
            if (entry.getKey().matches(key)) {
                return Optional.of(entry.getValue());
            }
        }
        return Optional.empty();
    }

    /** The action bound to exactly this shortcut. */
    public Optional<A> lookup(Shortcut shortcut) {
        return Optional.ofNullable(entries.get(shortcut));
    }

    public Optional<A> lookup(String shortcut) {
        return lookup(Shortcut.of(shortcut));
    }

    /** The shortcuts bound to an action, in binding order. */
    public List<Shortcut> shortcuts(A action) {
        List<Shortcut> result = new ArrayList<>();
        entries.forEach((shortcut, bound) -> {
            if (bound.equals(action)) {
                result.add(shortcut);
            }
        });
        return Collections.unmodifiableList(result);
    }

    /** Every binding, in binding order. */
    public Map<Shortcut, A> bindings() {
        return Collections.unmodifiableMap(entries);
    }

    public int size() {
        return entries.size();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public void clear() {
        entries.clear();
    }

    @Override
    public String toString() {
        return "Keymap" + entries;
    }
}
