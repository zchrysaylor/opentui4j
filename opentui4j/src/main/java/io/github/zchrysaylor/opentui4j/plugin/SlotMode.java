package io.github.zchrysaylor.opentui4j.plugin;

/** How a {@link SlotRenderable} combines its fallback content and the plugins that fill its slot. */
public enum SlotMode {
    /** The fallback content, then every plugin. */
    APPEND,
    /** Every plugin; the fallback content only while no plugin shows anything. */
    REPLACE,
    /** The first plugin in order; the fallback content only while it shows nothing. */
    SINGLE_WINNER
}
