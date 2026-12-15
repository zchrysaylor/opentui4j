package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.RovingCollection;
import io.github.zchrysaylor.opentui4j.parts.RovingGroupBox;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Tabbed panels, as tuiparts' {@code @tuiparts/core/tabs}: {@link Root} owns the selected value; {@link Tab} items in
 * a {@link List} form a roving collection along the orientation (wrapping unless loop focus is off), and only the
 * selected {@link Panel} is visible. In {@link ActivationMode#AUTOMATIC} mode arrow navigation selects the tab it
 * focuses; in {@link ActivationMode#MANUAL} mode only Enter, Space, or a click selects.
 */
public final class Tabs {
    private Tabs() {}

    /** When moving focus selects a tab. */
    public enum ActivationMode {
        AUTOMATIC,
        MANUAL
    }

    /** Observable tabs state; {@code value} is the selected tab, or {@code null}. */
    public record TabsState(String value, ActivationMode activationMode, Orientation orientation, boolean disabled) {
        public TabsState {
            Objects.requireNonNull(activationMode, "activationMode");
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** Observable state of one tab. */
    public record TabState(boolean selected, boolean disabled, boolean focused, boolean tabbable) {}

    /** The derived per-tab state of one tab. */
    public static final class TabStore extends Store<TabState> {
        TabStore(TabState initial) {
            super(initial);
        }

        void set(TabState next) {
            update(next);
        }
    }

    /** Framework-neutral selection owner, controlled or uncontrolled. */
    public static final class TabsStore extends Store<TabsState> {
        private final RovingCollection collection;
        private boolean controlled;
        private BiConsumer<? super String, ? super PressDetails> onValueChange;

        public TabsStore() {
            this(null, ActivationMode.AUTOMATIC, Orientation.HORIZONTAL);
        }

        public TabsStore(String defaultValue, ActivationMode activationMode, Orientation orientation) {
            super(new TabsState(defaultValue, activationMode, orientation, false));
            collection = new RovingCollection("Tabs", orientation);
            GroupSupport.preferValue(collection, this, TabsState::value);
        }

        public static TabsStore controlled(String value, ActivationMode activationMode, Orientation orientation) {
            TabsStore store = new TabsStore(value, activationMode, orientation);
            store.controlled = true;
            return store;
        }

        public RovingCollection collection() {
            return collection;
        }

        public boolean isSelected(String value) {
            return value.equals(state().value());
        }

        public void requestValue(String value, PressDetails details) {
            TabsState s = state();
            if (s.disabled() || Objects.equals(value, s.value())) {
                return;
            }
            if (!controlled) {
                update(new TabsState(value, s.activationMode(), s.orientation(), s.disabled()));
            }
            if (onValueChange != null) {
                onValueChange.accept(value, details);
            }
        }

        /** Selects the first tab to register when nothing is selected yet. */
        void initialize(String value) {
            TabsState s = state();
            if (s.value() == null && !controlled) {
                update(new TabsState(value, s.activationMode(), s.orientation(), s.disabled()));
            }
        }

        /** Sets a controlled value; {@link #release()} returns to uncontrolled ownership. */
        public void setValue(String value) {
            controlled = true;
            TabsState s = state();
            update(new TabsState(value, s.activationMode(), s.orientation(), s.disabled()));
        }

        public void release() {
            controlled = false;
        }

        public void setActivationMode(ActivationMode mode) {
            TabsState s = state();
            update(new TabsState(s.value(), mode, s.orientation(), s.disabled()));
        }

        public void setOrientation(Orientation orientation) {
            TabsState s = state();
            collection.setOrientation(orientation);
            update(new TabsState(s.value(), s.activationMode(), orientation, s.disabled()));
        }

        public void setDisabled(boolean disabled) {
            TabsState s = state();
            collection.setDisabled(disabled);
            update(new TabsState(s.value(), s.activationMode(), s.orientation(), disabled));
        }

        public void setOnValueChange(BiConsumer<? super String, ? super PressDetails> handler) {
            this.onValueChange = handler;
        }
    }

    /** The ownership boundary; it owns the tab collection. */
    public static class Root extends RovingGroupBox<Root> {
        private final TabsStore store;

        public Root(App app) {
            this(app, new TabsStore());
        }

        public Root(App app, String defaultValue, ActivationMode activationMode) {
            this(app, new TabsStore(defaultValue, activationMode, Orientation.HORIZONTAL));
        }

        public Root(App app, String defaultValue, ActivationMode activationMode, Orientation orientation) {
            this(app, new TabsStore(defaultValue, activationMode, orientation));
        }

        public Root(App app, TabsStore store) {
            super(app, store.collection());
            this.store = store;
            GroupSupport.applyOrientation(this, store.state().orientation(), true);
            addCleanup(store.subscribe(state -> {
                if (!isDestroyed()) {
                    GroupSupport.applyOrientation(this, state.orientation(), true);
                }
            }));
        }

        public TabsStore store() {
            return store;
        }

        public TabsState state() {
            return store.state();
        }

        public String value() {
            return store.state().value();
        }

        public Root loopFocus(boolean loop) {
            collection().setLoopFocus(loop);
            return this;
        }

        public Root disabled(boolean disabled) {
            store.setDisabled(disabled);
            return this;
        }

        public Root onValueChange(BiConsumer<? super String, ? super PressDetails> handler) {
            store.setOnValueChange(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super TabsState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }

    /**
     * Lays out the tabs along the orientation.
     *
     * <p>Note: this nested class name mirrors {@code @tuiparts/core/tabs}'s {@code Tabs.List} and shadows
     * {@link java.util.List} if imported directly; reference it qualified as {@code Tabs.List}.
     */
    public static class List extends PartBox<List> {
        private final Root root;

        public List(App app, Root root) {
            super(app);
            this.root = Objects.requireNonNull(root, "root");
            GroupSupport.applyOrientation(this, root.state().orientation(), false);
            addCleanup(root.store().subscribe(state -> {
                if (!isDestroyed()) {
                    GroupSupport.applyOrientation(this, state.orientation(), false);
                }
            }));
        }

        public Root root() {
            return root;
        }
    }

    /** One tab: selects its value on press, and in automatic mode when navigated to. */
    public static class Tab extends RovingPressable<Tab> {
        private final Root root;
        private final String value;
        private final TabStore tabStore;
        private boolean ownDisabled;
        private boolean focusedState;

        public Tab(App app, Root root, String value) {
            this(app, root, value, false);
        }

        public Tab(App app, Root root, String value, boolean disabled) {
            super(app);
            this.root = Objects.requireNonNull(root, "root");
            this.value = Objects.requireNonNull(value, "value");
            this.ownDisabled = disabled;
            this.tabStore = new TabStore(new TabState(false, disabled, false, false));
            joinRoving(root.collection(), value, disabled, this::publish);
            if (!disabled) {
                root.store().initialize(value);
            }
            addCleanup(root.store().subscribe(state -> publish()));
            publish();
        }

        private void publish() {
            boolean disabled = ownDisabled || root.store().state().disabled();
            TabState next = new TabState(root.store().isSelected(value), disabled, !disabled && focusedState,
                    rovingTabbable());
            tabStore.set(next);
            syncPressable();
        }

        public Root root() {
            return root;
        }

        public String value() {
            return value;
        }

        public TabState state() {
            return tabStore.state();
        }

        public boolean isSelected() {
            return root.store().isSelected(value);
        }

        public Tab disabled(boolean disabled) {
            ownDisabled = disabled;
            setRovingDisabled(disabled);
            publish();
            return this;
        }

        public Tab onStateChange(Consumer<? super TabState> listener) {
            addCleanup(tabStore.subscribe(listener));
            return this;
        }

        @Override
        protected void handlePress(PressDetails details) {
            root.store().requestValue(value, details);
        }

        @Override
        void onNavigated(RovingCollection.ItemRegistration target) {
            if (root.store().state().activationMode() == ActivationMode.AUTOMATIC) {
                root.store().requestValue(target.value(), PressDetails.KEYBOARD);
            }
        }

        @Override
        protected boolean pressableDisabled() {
            return ownDisabled || root.store().state().disabled();
        }

        @Override
        void onFocusedStateChanged(boolean focused) {
            focusedState = focused;
            publish();
        }
    }

    /** Visible exactly while its value is selected. */
    public static class Panel extends PartBox<Panel> {
        private final Root root;
        private final String value;

        public Panel(App app, Root root, String value) {
            super(app);
            this.root = Objects.requireNonNull(root, "root");
            this.value = Objects.requireNonNull(value, "value");
            addCleanup(root.store().subscribe(state -> visible(root.store().isSelected(value))));
            visible(root.store().isSelected(value));
        }

        public String value() {
            return value;
        }

        public Root root() {
            return root;
        }
    }
}
