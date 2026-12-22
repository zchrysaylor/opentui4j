package io.github.zchrysaylor.opentui4j.plugin;

import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.plugin.CorePluginRegistry.ResolvedSlot;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A box that shows what plugins render for a named slot, and follows the registry as plugins come and go. The slot
 * destroys what it shows when it is no longer needed, except the content of {@link SlotRenderer#isManaged() managed}
 * renderers.
 *
 * <pre>{@code
 * new SlotRenderable<>(registry, "statusbar", SlotRenderable.Options.<Host>defaults()
 *         .mode(SlotMode.REPLACE)
 *         .fallback(() -> new TextRenderable(app, "no plugins")));
 * }</pre>
 *
 * <p>Destroying an ancestor destroys everything inside it, managed content too. A plugin that wants to keep its
 * renderable must have the slot itself destroyed first, or be unregistered.
 *
 * @param <C> the host context type
 */
public class SlotRenderable<C> extends BoxRenderable {

    /**
     * A slot's configuration. Immutable.
     *
     * @param mode how plugins and the fallback combine
     * @param props what the host passes to each {@link SlotRenderer}
     * @param fallback builds the fallback content, once, when it is first needed
     * @param errorPlaceholder builds what to show for a plugin that failed to render, or {@code null} to show nothing;
     *     it may return {@code null} for nothing too
     */
    public record Options<C>(SlotMode mode, Map<String, Object> props, Supplier<List<Renderable<?>>> fallback,
            BiFunction<PluginErrorEvent, C, Renderable<?>> errorPlaceholder) {
        public Options {
            Objects.requireNonNull(mode, "mode");
            props = copy(props);
            Objects.requireNonNull(fallback, "fallback");
        }

        /** {@link SlotMode#APPEND} without props, fallback, or placeholder. */
        public static <C> Options<C> defaults() {
            return new Options<>(SlotMode.APPEND, Map.of(), List::of, null);
        }

        public Options<C> mode(SlotMode mode) {
            return new Options<>(mode, props, fallback, errorPlaceholder);
        }

        public Options<C> props(Map<String, Object> props) {
            return new Options<>(mode, props, fallback, errorPlaceholder);
        }

        /** Uses one renderable that {@code fallback} builds when it is first needed. */
        public Options<C> fallback(Supplier<? extends Renderable<?>> fallback) {
            Objects.requireNonNull(fallback, "fallback");
            return new Options<>(mode, props, () -> List.of(fallback.get()), errorPlaceholder);
        }

        /** Uses renderables that exist already. The slot destroys them with itself once it has shown them. */
        public Options<C> fallback(Renderable<?>... fallback) {
            List<Renderable<?>> nodes = List.copyOf(Arrays.asList(fallback));
            return new Options<>(mode, props, () -> nodes, errorPlaceholder);
        }

        public Options<C> errorPlaceholder(BiFunction<PluginErrorEvent, C, Renderable<?>> errorPlaceholder) {
            return new Options<>(mode, props, fallback, errorPlaceholder);
        }

        private static Map<String, Object> copy(Map<String, Object> props) {
            // Unlike Map.copyOf, allows null values.
            return Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(props, "props")));
        }
    }

    /**
     * What a plugin shows.
     *
     * @param node the plugin's renderable or its error placeholder, or {@code null} for nothing
     * @param managed whether the plugin owns {@code node}
     * @param props the props it was rendered with, or {@code null} if it must be rendered again
     */
    private record Content<C>(Renderable<?> node, boolean managed, SlotRenderer<C> renderer, Map<String, Object> props) {
        Content<C> withoutNode() {
            return new Content<>(null, managed, renderer, null);
        }
    }

    private final CorePluginRegistry<C> registry;
    private final String slotName;
    private final Supplier<List<Renderable<?>>> fallback;
    private final BiFunction<PluginErrorEvent, C, Renderable<?>> errorPlaceholder;
    private final Map<String, Content<C>> contents = new LinkedHashMap<>();
    private SlotMode mode;
    private Map<String, Object> props;
    /** The plugins whose {@link SlotRenderer#onActivate} ran last, rather than their {@code onDeactivate}. */
    private final Set<String> activeIds = new HashSet<>();
    private List<Renderable<?>> fallbackNodes;
    private List<Renderable<?>> mounted = List.of();
    private HandlerId registryListener;
    private boolean disposed;
    private boolean refreshing;
    private boolean refreshAgain;

    public SlotRenderable(CorePluginRegistry<C> registry, String slotName) {
        this(registry, slotName, Options.defaults());
    }

    public SlotRenderable(CorePluginRegistry<C> registry, String slotName, Options<C> options) {
        super(registry.app());
        this.registry = registry;
        this.slotName = Objects.requireNonNull(slotName, "slotName");
        this.mode = options.mode();
        this.props = options.props();
        this.fallback = options.fallback();
        this.errorPlaceholder = options.errorPlaceholder();
        this.registryListener = registry.addChangeListener(this::refresh);
        try {
            refresh();
        } catch (RuntimeException | Error error) {
            destroy();
            throw error;
        }
    }

    public String slotName() {
        return slotName;
    }

    public SlotMode mode() {
        return mode;
    }

    public SlotRenderable<C> mode(SlotMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        refresh();
        return this;
    }

    public Map<String, Object> props() {
        return props;
    }

    /** Replaces the props and renders every active plugin again. */
    public SlotRenderable<C> props(Map<String, Object> props) {
        this.props = Options.copy(props);
        refresh();
        return this;
    }

    /** Brings the content in line with the registry. Changes to the registry, the mode, and the props do this already. */
    public void refresh() {
        if (disposed || app().isClosed()) {
            return;
        }
        // A plugin may change the registry, the mode, or the props while it renders.
        refreshAgain = true;
        if (refreshing) {
            return;
        }
        refreshing = true;
        try {
            while (refreshAgain && !disposed) {
                refreshAgain = false;
                refreshOnce();
            }
        } finally {
            refreshing = false;
        }
    }

    private void refreshOnce() {
        List<ResolvedSlot<C>> registered = registry.resolve(slotName);
        List<ResolvedSlot<C>> active = mode == SlotMode.SINGLE_WINNER && !registered.isEmpty()
                ? registered.subList(0, 1)
                : registered;
        dropInactive(active, registered);
        if (disposed) {
            return;
        }
        for (ResolvedSlot<C> entry : active) {
            render(entry);
            if (disposed) {
                return;
            }
            if (activeIds.add(entry.pluginId())) {
                callHook(entry.pluginId(), PluginErrorPhase.SETUP, entry.renderer()::onActivate);
                if (disposed) {
                    return;
                }
            }
        }

        List<Renderable<?>> desired = new ArrayList<>();
        for (ResolvedSlot<C> entry : active) {
            Content<C> content = contents.get(entry.pluginId());
            if (content != null && content.node() != null) {
                desired.add(content.node());
            }
        }
        if (mode == SlotMode.APPEND || desired.isEmpty()) {
            desired.addAll(0, fallbackNodes());
        }
        if (!disposed) {
            mount(desired);
        }
    }

    /** Renders a plugin unless it shows content for the current props already. */
    private void render(ResolvedSlot<C> entry) {
        String pluginId = entry.pluginId();
        Content<C> previous = contents.get(pluginId);
        if (previous != null && previous.props() == props) {
            return;
        }
        Map<String, Object> renderedProps = props;
        Content<C> next;
        try {
            Renderable<?> node = entry.renderer().render(registry.context(), renderedProps);
            checkNode(node, pluginId);
            next = new Content<>(node, entry.renderer().isManaged(), entry.renderer(), renderedProps);
        } catch (RuntimeException | LinkageError error) {
            PluginErrorEvent event = report(pluginId, PluginErrorPhase.RENDER, error);
            next = new Content<>(placeholder(event), false, entry.renderer(), renderedProps);
        }
        if (previous != null && previous.node() != next.node()) {
            release(previous);
        }
        if (disposed) {
            // The plugin destroyed the slot while it rendered.
            release(next);
            return;
        }
        contents.put(pluginId, next);
    }

    private Renderable<?> placeholder(PluginErrorEvent event) {
        if (errorPlaceholder == null) {
            return null;
        }
        try {
            Renderable<?> node = errorPlaceholder.apply(event, registry.context());
            if (node != null) {
                checkNode(node, event.pluginId());
            }
            return node;
        } catch (RuntimeException | LinkageError error) {
            report(event.pluginId(), PluginErrorPhase.ERROR_PLACEHOLDER, error);
            return null;
        }
    }

    /** Checks that the slot can show {@code node} for {@code pluginId}, or for the fallback with {@code null}. */
    private void checkNode(Renderable<?> node, String pluginId) {
        String problem = null;
        if (node == null) {
            problem = "returned no renderable";
        } else if (node.isDestroyed()) {
            problem = "returned a destroyed renderable";
        } else if (node.app() != app()) {
            problem = "returned a renderable of another app";
        } else if (isWithin(node)) {
            problem = "returned the slot itself or a renderable around it";
        } else if (node.parent() != null && node.parent() != this) {
            problem = "returned a renderable that has another parent";
        } else if (isShownByAnother(node, pluginId)) {
            problem = "returned a renderable that the slot already shows for another plugin";
        }
        if (problem != null) {
            String who = pluginId == null ? "the fallback" : "plugin \"" + pluginId + "\"";
            throw new IllegalStateException(who + " of slot \"" + slotName + "\" " + problem);
        }
    }

    private boolean isShownByAnother(Renderable<?> node, String pluginId) {
        for (Map.Entry<String, Content<C>> entry : contents.entrySet()) {
            if (!entry.getKey().equals(pluginId) && entry.getValue().node() == node) {
                return true;
            }
        }
        return pluginId != null && fallbackNodes != null && fallbackNodes.contains(node);
    }

    private void dropInactive(List<ResolvedSlot<C>> active, List<ResolvedSlot<C>> registered) {
        for (String pluginId : List.copyOf(contents.keySet())) {
            if (disposed) {
                return;
            }
            Content<C> content = contents.get(pluginId);
            if (content == null || has(active, pluginId, content)) {
                continue;
            }
            if (activeIds.remove(pluginId)) {
                callHook(pluginId, PluginErrorPhase.DISPOSE, content.renderer()::onDeactivate);
                if (disposed) {
                    return;
                }
            }
            release(content);
            if (disposed) {
                return;
            }
            if (has(registered, pluginId, content)) {
                // Kept so that the plugin's onDispose still runs.
                contents.put(pluginId, content.withoutNode());
            } else {
                contents.remove(pluginId);
                callHook(pluginId, PluginErrorPhase.DISPOSE, content.renderer()::onDispose);
            }
        }
    }

    private static <C> boolean has(List<ResolvedSlot<C>> slots, String pluginId, Content<C> content) {
        for (ResolvedSlot<C> slot : slots) {
            if (slot.pluginId().equals(pluginId) && slot.renderer() == content.renderer()) {
                return true;
            }
        }
        return false;
    }

    /** Takes content out of the slot and destroys it unless the plugin owns it. */
    private void release(Content<C> content) {
        if (content.node() == null) {
            return;
        }
        remove(content.node());
        if (!content.managed()) {
            content.node().destroy();
        }
    }

    private List<Renderable<?>> fallbackNodes() {
        if (fallbackNodes == null) {
            List<Renderable<?>> nodes = List.copyOf(fallback.get());
            for (Renderable<?> node : nodes) {
                checkNode(node, null);
            }
            fallbackNodes = nodes;
        }
        return fallbackNodes;
    }

    private void mount(List<Renderable<?>> desired) {
        for (Renderable<?> node : mounted) {
            if (!desired.contains(node)) {
                remove(node);
            }
        }
        int index = 0;
        for (Renderable<?> node : desired) {
            if (index >= children().size() || children().get(index) != node) {
                insert(index, node);
            }
            index++;
        }
        mounted = List.copyOf(desired);
    }

    private void callHook(String pluginId, PluginErrorPhase phase, Consumer<C> hook) {
        try {
            hook.accept(registry.context());
        } catch (RuntimeException | LinkageError error) {
            report(pluginId, phase, error);
        }
    }

    private PluginErrorEvent report(String pluginId, PluginErrorPhase phase, Throwable error) {
        return registry.reportError(pluginId, slotName, phase, PluginErrorEvent.SOURCE_CORE, error);
    }

    /** Destroys the slot and its content, but only detaches managed content. */
    @Override
    public void destroy() {
        disposeContents();
        super.destroy();
    }

    @Override
    protected void onDestroy() {
        disposeContents();
        super.onDestroy();
    }

    private void disposeContents() {
        if (disposed) {
            return;
        }
        disposed = true;
        registry.removeChangeListener(registryListener);
        List<Map.Entry<String, Content<C>>> entries = List.copyOf(contents.entrySet());
        Set<String> active = Set.copyOf(activeIds);
        contents.clear();
        activeIds.clear();
        for (Map.Entry<String, Content<C>> entry : entries) {
            String pluginId = entry.getKey();
            Content<C> content = entry.getValue();
            if (active.contains(pluginId)) {
                callHook(pluginId, PluginErrorPhase.DISPOSE, content.renderer()::onDeactivate);
            }
            callHook(pluginId, PluginErrorPhase.DISPOSE, content.renderer()::onDispose);
            release(content);
        }
        if (fallbackNodes != null) {
            fallbackNodes.forEach(Renderable::destroy);
            fallbackNodes = null;
        }
        mounted = List.of();
    }
}
