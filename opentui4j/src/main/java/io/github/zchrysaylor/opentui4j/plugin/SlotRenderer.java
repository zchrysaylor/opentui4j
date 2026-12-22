package io.github.zchrysaylor.opentui4j.plugin;

import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.util.Map;

/**
 * Builds a plugin's content for a slot. A lambda is enough for content the slot owns and destroys. A plugin that keeps
 * its renderable overrides {@link #isManaged()} and may follow the slot with the other callbacks.
 *
 * @param <C> the host context type
 */
@FunctionalInterface
public interface SlotRenderer<C> {

    /** A renderable without a parent. Runs again when the slot's {@code props} change. */
    Renderable<?> render(C ctx, Map<String, Object> props);

    /** Whether the plugin owns what it renders: the slot then only detaches it, and never destroys it. */
    default boolean isManaged() {
        return false;
    }

    /** The slot starts to show the plugin. */
    default void onActivate(C ctx) {}

    /** The slot stops showing the plugin, which may still be registered. */
    default void onDeactivate(C ctx) {}

    /** The slot is destroyed or the plugin was unregistered. */
    default void onDispose(C ctx) {}
}
