package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;

/** A flexbox container with an optional border, background, and titles, over a native box node. */
public class BoxRenderable extends AbstractBoxRenderable<BoxRenderable> {

    public BoxRenderable(App app) {
        super(app, NodeKind.BOX);
    }

    /** For subclasses over another container kind. */
    protected BoxRenderable(App app, NodeKind kind) {
        super(app, kind);
    }

    /** The scene root of {@code app}. Only the app creates it, once. */
    public static BoxRenderable createRoot(App app) {
        if (app.root() != null) {
            throw new IllegalStateException("the app already has a root");
        }
        return new BoxRenderable(app, NodeKind.ROOT);
    }

    /** Enables {@link Hooks#LAYOUT_CHANGED} on the app's root container. Used by {@link App#onLayoutChange}. */
    public final void enableLayoutChangedHook() {
        if (this != app().root()) {
            throw new IllegalStateException("only the app root accepts LAYOUT_CHANGED");
        }
        addHooks(Hooks.LAYOUT_CHANGED);
    }

    /** Disables {@link Hooks#LAYOUT_CHANGED} on the app's root container once no layout listeners remain. */
    public final void disableLayoutChangedHook() {
        if (this != app().root()) {
            throw new IllegalStateException("only the app root accepts LAYOUT_CHANGED");
        }
        removeHooks(Hooks.LAYOUT_CHANGED);
    }
}
