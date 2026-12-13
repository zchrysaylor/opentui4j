package io.opentui.parts.primitive;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.input.KeyEvent;
import io.opentui.parts.PartView;
import io.opentui.parts.PressDetails;
import io.opentui.parts.Pressable;
import io.opentui.parts.RovingCollection;
import io.opentui.parts.RovingItemSupport;
import io.opentui.parts.RovingMember;
import io.opentui.parts.Store;
import java.util.Objects;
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
    public static class Root extends Pressable<Root> implements RovingMember {
        private final RadioGroup group;
        private final String value;
        private final RovingItemSupport roving;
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
            this.roving = new RovingItemSupport(this, group.collection(), value, disabled, this::publish);
            addCleanup(group.store().subscribe(state -> publish()));
            publish();
        }

        private void publish() {
            if (store == null) {
                return;
            }
            boolean disabled = ownDisabled || group.store().state().disabled();
            store.set(new RadioState(group.store().isChecked(value), disabled, !disabled && focusedState,
                    roving != null && roving.isTabbable()));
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
            roving.setDisabled(disabled);
            publish();
            return this;
        }

        public Root onStateChange(Consumer<? super RadioState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }

        @Override
        public RovingCollection.ItemRegistration registration() {
            return roving.registration();
        }

        @Override
        protected void handlePress(PressDetails details) {
            group.store().requestValue(value, details);
        }

        @Override
        protected boolean handleUnclaimedKey(Cx cx, KeyEvent key) {
            return RovingCollection.anyArrowDirection(key)
                    .map(direction -> {
                        var target = roving.collection().navigate(roving.registration(), direction);
                        target.ifPresent(item -> group.store().requestValue(item.value(), PressDetails.KEYBOARD));
                        return target.isPresent();
                    })
                    .orElse(false);
        }

        @Override
        protected boolean pressableDisabled() {
            return ownDisabled || group.store().state().disabled();
        }

        @Override
        protected boolean pressableTabbable() {
            return roving != null && roving.isTabbable();
        }

        @Override
        protected void onFocusRequested() {
            roving.focusRequested();
        }

        @Override
        protected void handleFocusChange(Cx cx, boolean focused) {
            super.handleFocusChange(cx, focused);
            roving.focusChanged(focused);
            focusedState = focused && isFocused();
            publish();
        }

        @Override
        protected void onVisibilityChanged(boolean visible, boolean hadFocus) {
            roving.visibilityChanged(hadFocus);
        }

        @Override
        protected void onDestroy() {
            roving.destroyed();
            super.onDestroy();
        }
    }

    /** Shown while its radio is checked; put the mark inside it. */
    public static class Indicator extends PartView {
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
