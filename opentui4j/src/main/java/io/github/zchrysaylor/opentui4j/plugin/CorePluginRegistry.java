package io.github.zchrysaylor.opentui4j.plugin;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The plugins of an app and the slots they fill. A plugin's exceptions do not reach the host; they become {@link
 * PluginErrorEvent}s. Belongs to the app's event loop thread.
 *
 * @param <C> the host context type, passed to every plugin
 */
public final class CorePluginRegistry<C> implements AutoCloseable {
    private static final int DEFAULT_MAX_ERRORS = 100;

    /** A plugin's renderer for one slot. */
    public record ResolvedSlot<C>(String pluginId, SlotRenderer<C> renderer) {}

    private static final class Entry<C> {
        final String id;
        final Plugin<C> plugin;
        final Map<String, SlotRenderer<C>> slots;
        /** Replaces the plugin's own order. */
        Integer order;

        Entry(String id, Plugin<C> plugin, Map<String, SlotRenderer<C>> slots) {
            this.id = id;
            this.plugin = plugin;
            this.slots = slots;
        }

        int order() {
            return order != null ? order : plugin.order();
        }
    }

    private final App app;
    private final C context;
    /** By id, in order of registration. */
    private final Map<String, Entry<C>> plugins = new LinkedHashMap<>();
    private final Map<HandlerId, Runnable> changeListeners = new LinkedHashMap<>();
    private final Map<HandlerId, Consumer<PluginErrorEvent>> errorListeners = new LinkedHashMap<>();
    private final Deque<PluginErrorEvent> errors = new ArrayDeque<>();
    private int maxErrors = DEFAULT_MAX_ERRORS;
    private int batchDepth;
    private boolean changedInBatch;

    /** A registry apart from the app's own. The caller closes it. */
    public CorePluginRegistry(App app, C context) {
        this.app = Objects.requireNonNull(app, "app");
        this.context = Objects.requireNonNull(context, "context");
    }

    /**
     * The app's own registry, created on the first call and closed with the app.
     *
     * @throws IllegalStateException if the app's registry has another context object
     */
    @SuppressWarnings("unchecked")
    public static <C> CorePluginRegistry<C> of(App app, C context) {
        CorePluginRegistry<?> registry =
                app.attachment(CorePluginRegistry.class, owner -> new CorePluginRegistry<>(owner, context));
        if (registry.context != context) {
            throw new IllegalStateException("the app's plugin registry has another context; pass the same object");
        }
        return (CorePluginRegistry<C>) registry;
    }

    public App app() {
        return app;
    }

    public C context() {
        return context;
    }

    // ---- plugins ----------------------------------------------------------------------------------------------------

    /**
     * Sets a plugin up and adds it. If its setup fails, reports the error and does not add it.
     *
     * @return unregisters the plugin; does nothing if it is not registered any more
     * @throws IllegalArgumentException if a plugin with the same id is registered
     */
    public Runnable register(Plugin<C> plugin) {
        String id = Objects.requireNonNull(plugin.id(), "plugin id");
        checkUnused(id);
        Entry<C> entry;
        try {
            plugin.setup(context, app);
            entry = new Entry<>(id, plugin, Map.copyOf(plugin.slots()));
        } catch (RuntimeException | LinkageError error) {
            reportError(id, null, PluginErrorPhase.SETUP, PluginErrorEvent.SOURCE_REGISTRY, error);
            return () -> {};
        }
        // The setup may have registered plugins itself.
        checkUnused(id);
        plugins.put(id, entry);
        changed();
        return () -> {
            if (plugins.get(id) == entry) {
                unregister(id);
            }
        };
    }

    private void checkUnused(String id) {
        if (plugins.containsKey(id)) {
            throw new IllegalArgumentException("a plugin with id \"" + id + "\" is already registered");
        }
    }

    /** Removes and disposes a plugin. Returns whether there was one. */
    public boolean unregister(String id) {
        Entry<C> entry = plugins.remove(id);
        if (entry == null) {
            return false;
        }
        dispose(entry);
        changed();
        return true;
    }

    private void dispose(Entry<C> entry) {
        try {
            entry.plugin.dispose();
        } catch (RuntimeException | LinkageError error) {
            reportError(entry.id, null, PluginErrorPhase.DISPOSE, PluginErrorEvent.SOURCE_REGISTRY, error);
        }
    }

    /** Uses {@code order} in place of the plugin's own {@link Plugin#order()}. Returns whether the plugin is registered. */
    public boolean updateOrder(String id, int order) {
        Entry<C> entry = plugins.get(id);
        if (entry == null) {
            return false;
        }
        if (entry.order() != order) {
            entry.order = order;
            changed();
        }
        return true;
    }

    /** Removes and disposes every plugin. */
    public void clear() {
        if (plugins.isEmpty()) {
            return;
        }
        List<Entry<C>> removed = List.copyOf(plugins.values());
        plugins.clear();
        removed.forEach(this::dispose);
        changed();
    }

    /** Alias for {@link #clear()}. */
    @Override
    public void close() {
        clear();
    }

    /** The ids of the registered plugins, in their order in a slot. */
    public List<String> pluginIds() {
        return sorted().stream().map(entry -> entry.id).toList();
    }

    /** The renderers for a slot, in order. */
    public List<ResolvedSlot<C>> resolve(String slot) {
        List<ResolvedSlot<C>> resolved = new ArrayList<>();
        for (Entry<C> entry : sorted()) {
            SlotRenderer<C> renderer = entry.slots.get(slot);
            if (renderer != null) {
                resolved.add(new ResolvedSlot<>(entry.id, renderer));
            }
        }
        return List.copyOf(resolved);
    }

    private List<Entry<C>> sorted() {
        // Stable, so equal orders stay in order of registration.
        return plugins.values().stream().sorted(Comparator.comparingInt(Entry::order)).toList();
    }

    // ---- changes ----------------------------------------------------------------------------------------------------

    /** Runs {@code listener} after plugins were registered, unregistered, or reordered. */
    public HandlerId addChangeListener(Runnable listener) {
        Objects.requireNonNull(listener, "listener");
        HandlerId id = HandlerId.next();
        changeListeners.put(id, listener);
        return id;
    }

    public boolean removeChangeListener(HandlerId id) {
        return changeListeners.remove(id) != null;
    }

    /** Runs {@code changes}, then notifies the change listeners at most once. */
    public void batch(Runnable changes) {
        batchDepth++;
        try {
            changes.run();
        } finally {
            batchDepth--;
            if (batchDepth == 0 && changedInBatch) {
                changedInBatch = false;
                changed();
            }
        }
    }

    private void changed() {
        if (batchDepth > 0) {
            changedInBatch = true;
            return;
        }
        for (HandlerId id : List.copyOf(changeListeners.keySet())) {
            Runnable listener = changeListeners.get(id);
            if (listener == null) {
                continue;
            }
            try {
                listener.run();
            } catch (RuntimeException error) {
                System.err.println("opentui: a plugin registry listener failed: " + error);
            }
        }
    }

    // ---- errors -----------------------------------------------------------------------------------------------------

    /** Runs {@code listener} for every plugin error from now on. */
    public HandlerId addErrorListener(Consumer<PluginErrorEvent> listener) {
        Objects.requireNonNull(listener, "listener");
        HandlerId id = HandlerId.next();
        errorListeners.put(id, listener);
        return id;
    }

    public boolean removeErrorListener(HandlerId id) {
        return errorListeners.remove(id) != null;
    }

    /** The most recent errors, oldest first. */
    public List<PluginErrorEvent> errors() {
        return List.copyOf(errors);
    }

    public void clearErrors() {
        errors.clear();
    }

    /** Keeps at most {@code count} errors for {@link #errors()}; 100 by default. */
    public CorePluginRegistry<C> maxErrors(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("negative error count: " + count);
        }
        maxErrors = count;
        trimErrors();
        return this;
    }

    private void trimErrors() {
        while (errors.size() > maxErrors) {
            errors.removeFirst();
        }
    }

    /** Records an error and tells the error listeners. For hosts that call plugins themselves. */
    public PluginErrorEvent reportError(String pluginId, String slot, PluginErrorPhase phase, String source,
            Throwable error) {
        PluginErrorEvent event =
                new PluginErrorEvent(pluginId, slot, phase, source, error, System.currentTimeMillis());
        errors.addLast(event);
        trimErrors();
        for (Consumer<PluginErrorEvent> listener : List.copyOf(errorListeners.values())) {
            try {
                listener.accept(event);
            } catch (RuntimeException failure) {
                System.err.println("opentui: a plugin error listener failed: " + failure);
            }
        }
        return event;
    }
}
