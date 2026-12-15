package io.github.zchrysaylor.opentui4j.parts.theme;

import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * A reactive theme store, as tuiparts' {@code createThemeStore}: it resolves
 * {@code base ⊕ active.tokens ⊕ active[mode] ⊕ override} eagerly into one immutable snapshot that stays the same
 * object until the next change, and notifies subscribers after each change.
 *
 * <p>In {@link ThemeModeSetting#SYSTEM} mode the store uses the mode last reported to
 * {@link #setDetectedMode(ThemeMode)}, dark until one is.
 */
public final class ThemeStore {
    private final Tokens base;
    private final Map<String, ThemeDefinition> themes = new LinkedHashMap<>();
    private final List<Consumer<? super Tokens>> listeners = new ArrayList<>();
    private String active;
    private ThemeModeSetting mode;
    private ThemeModeSetting detected;
    private UnaryOperator<Tokens> overrides;
    private Tokens snapshot;

    /** A store over {@code base} with no registered themes, in system mode. */
    public ThemeStore(Tokens base) {
        this(base, Map.of(), "", ThemeModeSetting.SYSTEM);
    }

    public ThemeStore(Tokens base, Map<String, ThemeDefinition> themes, String active, ThemeModeSetting mode) {
        this.base = Objects.requireNonNull(base, "base");
        this.themes.putAll(themes);
        this.active = Objects.requireNonNullElse(active, "");
        this.mode = Objects.requireNonNull(mode, "mode");
        resolve();
    }

    /** The resolved tokens. */
    public Tokens get() {
        return snapshot;
    }

    /** The base tokens every theme layers over. */
    public Tokens base() {
        return base;
    }

    /** Subscribes to changes; the listener receives the new snapshot. The returned action unsubscribes. */
    public Runnable subscribe(Consumer<? super Tokens> listener) {
        Objects.requireNonNull(listener, "listener");
        Consumer<? super Tokens> entry = listener::accept;
        listeners.add(entry);
        return () -> listeners.remove(entry);
    }

    /** Activates a registered theme; returns {@code false} for an unknown name. */
    public boolean setActive(String name) {
        if (!themes.containsKey(name)) {
            return false;
        }
        if (!name.equals(active)) {
            active = name;
            changed();
        }
        return true;
    }

    /** The active theme's name, empty when none is. */
    public String activeName() {
        return active;
    }

    public void setMode(ThemeModeSetting next) {
        Objects.requireNonNull(next, "mode");
        if (next == mode) {
            return;
        }
        ThemeModeSetting before = resolvedMode();
        mode = next;
        if (resolvedMode() != before) {
            changed();
        }
    }

    /** The mode setting as last set. */
    public ThemeModeSetting mode() {
        return mode;
    }

    /** The mode in effect: {@link ThemeModeSetting#DARK} or {@link ThemeModeSetting#LIGHT}. */
    public ThemeModeSetting resolvedMode() {
        if (mode != ThemeModeSetting.SYSTEM) {
            return mode;
        }
        return detected == null ? ThemeModeSetting.DARK : detected;
    }

    /** Reports the terminal's mode, which {@link ThemeModeSetting#SYSTEM} follows. */
    public void setDetectedMode(ThemeMode terminalMode) {
        ThemeModeSetting next = ThemeModeSetting.of(Objects.requireNonNull(terminalMode, "terminalMode"));
        if (next == detected) {
            return;
        }
        ThemeModeSetting before = resolvedMode();
        detected = next;
        if (mode == ThemeModeSetting.SYSTEM && resolvedMode() != before) {
            changed();
        }
    }

    /** Applies a final override layer over the active theme; {@code null} clears it. */
    public void override(UnaryOperator<Tokens> tokens) {
        overrides = tokens;
        changed();
    }

    /** Registers or replaces a named theme; re-resolves when it is the active one. */
    public void register(String name, ThemeDefinition definition) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(definition, "definition");
        themes.put(name, definition);
        if (name.equals(active)) {
            changed();
        }
    }

    /** The registered theme names, in registration order. */
    public Set<String> registeredThemes() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(themes.keySet()));
    }

    /** The definition registered under {@code name}, or {@code null}. */
    public ThemeDefinition definition(String name) {
        return themes.get(name);
    }

    private void resolve() {
        ThemeDefinition definition = themes.get(active);
        Tokens tokens = definition == null ? base : definition.resolve(base, resolvedMode());
        if (overrides != null) {
            tokens = overrides.apply(tokens);
        }
        snapshot = Objects.requireNonNull(tokens, "a theme layer returned null");
    }

    private void changed() {
        resolve();
        Tokens current = snapshot;
        for (Consumer<? super Tokens> listener : List.copyOf(listeners)) {
            if (listeners.contains(listener)) {
                listener.accept(current);
            }
        }
    }
}
