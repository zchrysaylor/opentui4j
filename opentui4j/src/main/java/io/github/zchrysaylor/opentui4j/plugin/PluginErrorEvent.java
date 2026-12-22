package io.github.zchrysaylor.opentui4j.plugin;

import java.util.Objects;

/**
 * A plugin failure, which the registry reports instead of throwing.
 *
 * @param slot the slot the plugin was filling, or {@code null}
 * @param source who caught the error: {@link #SOURCE_REGISTRY}, {@link #SOURCE_CORE}, or a host's own name
 * @param timestampMs milliseconds since the epoch
 */
public record PluginErrorEvent(String pluginId, String slot, PluginErrorPhase phase, String source, Throwable error,
        long timestampMs) {
    public static final String SOURCE_REGISTRY = "registry";
    /** The source of errors {@link SlotRenderable} caught. */
    public static final String SOURCE_CORE = "core";

    public PluginErrorEvent {
        Objects.requireNonNull(pluginId, "pluginId");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(error, "error");
    }
}
