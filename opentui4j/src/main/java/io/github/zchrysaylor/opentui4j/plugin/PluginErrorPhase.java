package io.github.zchrysaylor.opentui4j.plugin;

/** What a plugin was doing when it failed. */
public enum PluginErrorPhase {
    /** Its setup, or a slot's activation. */
    SETUP,
    /** Rendering a slot. */
    RENDER,
    /** Its disposal, or a slot's deactivation or disposal. */
    DISPOSE,
    /** Building the placeholder for a failed render. */
    ERROR_PLACEHOLDER
}
