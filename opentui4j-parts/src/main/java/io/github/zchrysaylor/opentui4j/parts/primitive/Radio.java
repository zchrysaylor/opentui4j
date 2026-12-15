package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.RovingCollection;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * One radio item of a {@link RadioGroup}, as tuiparts' {@code @tuiparts/core/radio}: {@link Root} selects its value
 * on press, and arrows move focus and selection together; {@link Indicator} shows while it is checked.
 */
public final class Radio {
    private Radio() {}

    /** Observable radio item state. */
    public record RadioState(boolean checked, boolean disabled, boolean focused, boolean tabbable) {}

    /** The derived per-item state of one radio. */
    public static final class RadioStore extends Store<RadioState> {
        RadioStore(RadioState initial) {
            super(initial);
        }

        void set(RadioState next) {
            update(next);
        }
    }

    /** The focusable radio item. */
    public static class Root extends RovingPressable<Root> {
        private final RadioGroup group;
        private final String value;
        private final RadioStore store;
        private boolean ownDisabled;
        private boolean focusedState;

        public Root(App app, RadioGroup group, String value) {
            this(app, group, value, false);
        }

        public Root(App app, RadioGroup group, String value, boolean disabled) {
            super(app);
            this.group = Objects.requireNonNull(group, "group");
            this.value = Objects.requireNonNull(value, "value");
            this.ownDisabled = disabled;
            this.store = new RadioStore(new RadioState(group.store().isChecked(value), disabled, false, false));
            joinRoving(group.collection(), value, disabled, this::publish);
            addCleanup(group.store().subscribe(state -> publish()));
            publish();
        }

        private void publish() {
            boolean disabled = ownDisabled || group.store().state().disabled();
            store.set(new RadioState(group.store().isChecked(value), disabled, !disabled && focusedState,
                    rovingTabbable()));
            syncPressable();
        }

        public RadioStore store() {
            return store;
        }

        public RadioState state() {
            return store.state();
        }

        public RadioGroup group() {
            return group;
        }

        public String value() {
            return value;
        }

        public boolean isChecked() {
            return store.state().checked();
        }

        public Root disabled(boolean disabled) {
            ownDisabled = disabled;
            setRovingDisabled(disabled);
            publish();
            return this;
        }

        public Root onStateChange(Consumer<? super RadioState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }

        @Override
        protected void handlePress(PressDetails details) {
            group.store().requestValue(value, details);
        }

        @Override
        Optional<RovingCollection.Direction> navigationDirection(RovingCollection collection, KeyEvent key) {
            return RovingCollection.anyArrowDirection(key);
        }

        @Override
        void onNavigated(RovingCollection.ItemRegistration target) {
            group.store().requestValue(target.value(), PressDetails.KEYBOARD);
        }

        @Override
        protected boolean pressableDisabled() {
            return ownDisabled || group.store().state().disabled();
        }

        @Override
        void onFocusedStateChanged(boolean focused) {
            focusedState = focused;
            publish();
        }
    }

    /** Shown while its radio is checked; put the mark inside it. */
    public static class Indicator extends PartBox<Indicator> {
        private final RadioStore store;

        public Indicator(App app, Root root) {
            super(app);
            this.store = root.store();
            addCleanup(store.subscribe(state -> visible(state.checked())));
            visible(store.state().checked());
        }

        public RadioState state() {
            return store.state();
        }
    }
}
