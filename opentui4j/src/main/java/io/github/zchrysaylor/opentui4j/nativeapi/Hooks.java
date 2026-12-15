package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Frame hooks a node registers with {@link Node#setHooks(Hooks)}. */
public record Hooks(int bits) {
    public static final Hooks NONE = new Hooks(0);
    /** An update request each frame, before layout settles. */
    public static final Hooks UPDATE = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_UPDATE);
    /** A request when the node's size changes. */
    public static final Hooks RESIZE = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_RESIZE);
    /** Root only: a request after each actual layout solve. */
    public static final Hooks LAYOUT_CHANGED = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_LAYOUT_CHANGED);
    public static final Hooks RENDER_BEFORE = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_RENDER_BEFORE);
    public static final Hooks RENDER_AFTER = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_RENDER_AFTER);
    /** Replace the node's native body with recorded drawing. */
    public static final Hooks RENDER_SELF = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_RENDER_SELF);
    public static final Hooks IDLE_UPDATE = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_IDLE_UPDATE);
    /** Scroll nodes only: a request when the scroll state changed since the last one. */
    public static final Hooks SCROLL = new Hooks(OpenTuiConstants.OT_SCENE_HOOK_SCROLL);

    public Hooks or(Hooks other) {
        return new Hooks(bits | other.bits);
    }

    public boolean contains(Hooks other) {
        return (bits & other.bits) == other.bits;
    }

    public boolean isEmpty() {
        return bits == 0;
    }
}
