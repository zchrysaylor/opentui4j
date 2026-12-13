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
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A two-state checkbox, as tuiparts' {@code @tuiparts/core/checkbox}: {@link Root} toggles on press and
 * {@link Indicator} shows while checked. A Root works standalone or as one item of a {@link CheckboxGroup}, where the
 * group owns the checked values and arrows move focus between items.
 */
public final class Checkbox {
    private Checkbox() {}

    /** Observable checkbox state; {@code tabbable} tells whether Tab reaches it (always, outside a group). */
    public record CheckboxState(boolean checked, boolean disabled, boolean focused, boolean tabbable) {}

    /** Framework-neutral checked state owner, controlled or uncontrolled. */
    public static final class CheckboxStore extends Store<CheckboxState> {
        private boolean controlled;
        private BiConsumer<? super Boolean, ? super PressDetails> onCheckedChange;

        /** An uncontrolled store, unchecked. */
        public CheckboxStore() {
            this(false);
        }

        /** An uncontrolled store starting at {@code defaultChecked}. */
        public CheckboxStore(boolean defaultChecked) {
            super(new CheckboxState(defaultChecked, false, false, true));
        }

        /** A controlled store: requests call the handler, and only {@link #setChecked(Boolean)} changes the state. */
        public static CheckboxStore controlled(boolean checked) {
            CheckboxStore store = new CheckboxStore(checked);
            store.controlled = true;
            return store;
        }

        public boolean isControlled() {
            return controlled;
        }

        /** Requests the opposite checked state for one press. */
        public void requestToggle(PressDetails details) {
            CheckboxState s = state();
            if (s.disabled()) {
                return;
            }
            boolean next = !s.checked();
            if (!controlled) {
                update(new CheckboxState(next, s.disabled(), s.focused(), s.tabbable()));
            }
            if (onCheckedChange != null) {
                onCheckedChange.accept(next, details);
            }
        }

        /** Sets a controlled checked state; {@code null} releases control at the current state. */
        public void setChecked(Boolean checked) {
            if (checked == null) {
                controlled = false;
                return;
            }
            controlled = true;
            syncChecked(checked);
        }

        void syncChecked(boolean checked) {
            CheckboxState s = state();
            update(new CheckboxState(checked, s.disabled(), s.focused(), s.tabbable()));
        }

        public void setDisabled(boolean disabled) {
            CheckboxState s = state();
            update(new CheckboxState(s.checked(), disabled, !disabled && s.focused(), s.tabbable()));
        }

        public void setFocused(boolean focused) {
            CheckboxState s = state();
            if (s.disabled() && focused) {
                return;
            }
            update(new CheckboxState(s.checked(), s.disabled(), focused, s.tabbable()));
        }

        void setTabbable(boolean tabbable) {
            CheckboxState s = state();
            update(new CheckboxState(s.checked(), s.disabled(), s.focused(), tabbable));
        }

        public void setOnCheckedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            this.onCheckedChange = handler;
        }

        void requestToggleNotifyOnly(boolean requested, PressDetails details) {
            if (onCheckedChange != null) {
                onCheckedChange.accept(requested, details);
            }
        }
    }

    /** The focusable, press-toggled checkbox. */
    public static class Root extends Pressable<Root> implements RovingMember {
        private final CheckboxStore store;
        private final CheckboxGroup group;
        private final RovingItemSupport roving;
        private final String value;
        private boolean ownDisabled;

        /** A standalone, uncontrolled checkbox. */
        public Root(App app) {
            this(app, new CheckboxStore());
        }

        /** A standalone checkbox over an existing store. */
        public Root(App app, CheckboxStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            this.group = null;
            this.roving = null;
            this.value = null;
            this.ownDisabled = store.state().disabled();
            addCleanup(store.subscribe(state -> syncPressable()));
            syncPressable();
        }

        /** One item of {@code group}, checked while the group's value contains {@code value}. */
        public Root(App app, CheckboxGroup group, String value) {
            this(app, group, value, false);
        }

        public Root(App app, CheckboxGroup group, String value, boolean disabled) {
            super(app);
            this.group = Objects.requireNonNull(group, "group");
            this.value = Objects.requireNonNull(value, "value");
            this.ownDisabled = disabled;
            this.store = new CheckboxStore(group.store().isChecked(value));
            this.store.controlled = true;
            this.roving = new RovingItemSupport(this, group.collection(), value, disabled, () -> {
                store.setTabbable(rovingTabbable());
                syncPressable();
            });
            store.setTabbable(rovingTabbable());
            addCleanup(group.store().subscribe(state -> syncFromGroup()));
            addCleanup(store.subscribe(state -> syncPressable()));
            syncFromGroup();
        }

        private boolean rovingTabbable() {
            return roving != null && roving.isTabbable();
        }

        private void syncFromGroup() {
            store.syncChecked(group.store().isChecked(value));
            store.setDisabled(ownDisabled || group.store().state().disabled());
            syncPressable();
        }

        public CheckboxStore store() {
            return store;
        }

        public CheckboxState state() {
            return store.state();
        }

        /** The group this checkbox belongs to, or {@code null} when standalone. */
        public CheckboxGroup group() {
            return group;
        }

        /** The item value inside a group, or {@code null} when standalone. */
        public String value() {
            return value;
        }

        public boolean isChecked() {
            return store.state().checked();
        }

        /** Sets a controlled checked state when standalone; {@code null} releases control. */
        public Root checked(Boolean checked) {
            if (group != null) {
                throw new IllegalStateException("a grouped checkbox's checked state belongs to its group");
            }
            store.setChecked(checked);
            return this;
        }

        public Root disabled(boolean disabled) {
            ownDisabled = disabled;
            if (group != null) {
                roving.setDisabled(disabled);
                store.setDisabled(disabled || group.store().state().disabled());
            } else {
                store.setDisabled(disabled);
            }
            return this;
        }

        public boolean isDisabled() {
            return store.state().disabled();
        }

        /** Sets the checked-change handler, called with the requested state and the press. */
        public Root onCheckedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            store.setOnCheckedChange(handler);
            return this;
        }

        /** Subscribes to state changes for this widget's lifetime. */
        public Root onStateChange(Consumer<? super CheckboxState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }

        @Override
        public RovingCollection.ItemRegistration registration() {
            return roving == null ? null : roving.registration();
        }

        @Override
        protected void handlePress(PressDetails details) {
            if (group == null) {
                store.requestToggle(details);
                return;
            }
            boolean next = !group.store().isChecked(value);
            group.store().requestToggle(value, details);
            store.requestToggleNotifyOnly(next, details);
        }

        @Override
        protected boolean handleUnclaimedKey(Cx cx, KeyEvent key) {
            if (roving == null) {
                return false;
            }
            return roving.collection().directionFor(key).map(roving::navigate).orElse(false);
        }

        @Override
        protected boolean pressableDisabled() {
            return store.state().disabled();
        }

        @Override
        protected boolean pressableTabbable() {
            return roving == null || roving.isTabbable();
        }

        @Override
        protected void onFocusRequested() {
            if (roving != null) {
                roving.focusRequested();
            }
        }

        @Override
        protected void handleFocusChange(Cx cx, boolean focused) {
            super.handleFocusChange(cx, focused);
            if (roving != null) {
                roving.focusChanged(focused);
            }
            store.setFocused(focused && isFocused());
        }

        @Override
        protected void onVisibilityChanged(boolean visible, boolean hadFocus) {
            if (roving != null) {
                roving.visibilityChanged(hadFocus);
            }
        }

        @Override
        protected void onDestroy() {
            if (roving != null) {
                roving.destroyed();
            }
            super.onDestroy();
        }
    }

    /** Shown while its checkbox is checked; put the mark inside it. */
    public static class Indicator extends PartView {
        private final CheckboxStore store;

        public Indicator(App app, Root root) {
            this(app, root.store());
        }

        public Indicator(App app, CheckboxStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            addCleanup(store.subscribe(state -> visible(state.checked())));
            visible(store.state().checked());
        }

        public CheckboxState state() {
            return store.state();
        }
    }
}
