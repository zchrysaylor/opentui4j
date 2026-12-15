package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Pressable;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A disclosure, as tuiparts' {@code @tuiparts/core/collapsible}: {@link Trigger} toggles {@link Panel}, which is
 * visible exactly while the collapsible is open.
 */
public final class Collapsible {
    private Collapsible() {}

    /** Observable collapsible state. */
    public record CollapsibleState(boolean open, boolean disabled) {}

    /** Framework-neutral open state owner, controlled or uncontrolled. */
    public static final class CollapsibleStore extends Store<CollapsibleState> {
        private boolean controlled;
        private BiConsumer<? super Boolean, ? super PressDetails> onOpenChange;

        public CollapsibleStore() {
            this(false);
        }

        public CollapsibleStore(boolean defaultOpen) {
            super(new CollapsibleState(defaultOpen, false));
        }

        public static CollapsibleStore controlled(boolean open) {
            CollapsibleStore store = new CollapsibleStore(open);
            store.controlled = true;
            return store;
        }

        public void requestToggle(PressDetails details) {
            requestOpen(!state().open(), details);
        }

        public void requestOpen(boolean open, PressDetails details) {
            CollapsibleState s = state();
            if (s.disabled() || s.open() == open) {
                return;
            }
            if (!controlled) {
                update(new CollapsibleState(open, s.disabled()));
            }
            if (onOpenChange != null) {
                onOpenChange.accept(open, details);
            }
        }

        /** Sets a controlled open state; {@code null} or {@link #release()} releases control. */
        public void setOpen(Boolean open) {
            if (open == null) {
                release();
                return;
            }
            controlled = true;
            update(new CollapsibleState(open, state().disabled()));
        }

        /** Releases controlled ownership so the store manages its own open state again. */
        public void release() {
            controlled = false;
        }

        public void setDisabled(boolean disabled) {
            update(new CollapsibleState(state().open(), disabled));
        }

        public void setOnOpenChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            this.onOpenChange = handler;
        }
    }

    /** The ownership boundary: it holds the store its trigger and panel share. */
    public static class Root extends PartBox<Root> {
        private final CollapsibleStore store;

        public Root(App app) {
            this(app, new CollapsibleStore());
        }

        public Root(App app, boolean defaultOpen) {
            this(app, new CollapsibleStore(defaultOpen));
        }

        public Root(App app, CollapsibleStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            column();
        }

        public CollapsibleStore store() {
            return store;
        }

        public CollapsibleState state() {
            return store.state();
        }

        public boolean isOpen() {
            return store.state().open();
        }

        public Root disabled(boolean disabled) {
            store.setDisabled(disabled);
            return this;
        }

        public Root onOpenChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            store.setOnOpenChange(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super CollapsibleState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }

    /** Toggles the collapsible on press. */
    public static class Trigger extends Pressable<Trigger> {
        private final CollapsibleStore store;
        private boolean focusedState;

        public Trigger(App app, Root root) {
            this(app, root.store());
        }

        public Trigger(App app, CollapsibleStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            addCleanup(store.subscribe(state -> syncPressable()));
            syncPressable();
        }

        public CollapsibleState state() {
            return store.state();
        }

        public boolean isFocusedState() {
            return focusedState;
        }

        @Override
        protected void handlePress(PressDetails details) {
            store.requestToggle(details);
        }

        @Override
        protected boolean pressableDisabled() {
            return store.state().disabled();
        }

        @Override
        protected void handleFocusChange(Cx cx, boolean focused) {
            super.handleFocusChange(cx, focused);
            focusedState = focused && isFocused();
        }
    }

    /** Visible exactly while the collapsible is open. */
    public static class Panel extends PartBox<Panel> {
        private final CollapsibleStore store;

        public Panel(App app, Root root) {
            this(app, root.store());
        }

        public Panel(App app, CollapsibleStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            addCleanup(store.subscribe(state -> visible(state.open())));
            visible(store.state().open());
        }

        public CollapsibleState state() {
            return store.state();
        }
    }
}
