package io.github.zchrysaylor.opentui4j.plugin;

import io.github.zchrysaylor.opentui4j.app.App;
import java.util.Map;

/**
 * An extension that fills named slots of a host app. Register it with a {@link CorePluginRegistry}.
 *
 * @param <C> the host context type
 */
public interface Plugin<C> {

    /** A name unique in the registry. */
    String id();

    /** Where the plugin comes among the others in a slot: lower first, and in order of registration if equal. */
    default int order() {
        return 0;
    }

    /** Runs once at registration. A plugin whose setup throws is not registered. */
    default void setup(C ctx, App app) {}

    /** Runs once when the plugin is unregistered. */
    default void dispose() {}

    /** The slots the plugin fills, by name. Read once, after {@link #setup}. */
    default Map<String, SlotRenderer<C>> slots() {
        return Map.of();
    }
}
