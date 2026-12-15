package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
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
    public static final class CheckboxStore extends BinaryStore<CheckboxState> {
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
            store.setControlled(true);
            return store;
        }

        public boolean isControlled() {
            return controlled();
        }

        /** Sets a controlled checked state; {@code null} releases control at the current state. */
        public void setChecked(Boolean checked) {
            setControlledOn(checked);
        }

        public void setOnCheckedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            setOnChange(handler);
        }

        @Override
        boolean on(CheckboxState state) {
            return state.checked();
        }

        @Override
        boolean disabled(CheckboxState state) {
            return state.disabled();
        }

        @Override
        boolean focused(CheckboxState state) {
            return state.focused();
        }

        @Override
        boolean tabbable(CheckboxState state) {
            return state.tabbable();
        }

        @Override
        CheckboxState with(boolean on, boolean disabled, boolean focused, boolean tabbable) {
            return new CheckboxState(on, disabled, focused, tabbable);
        }
    }

    /** The focusable, press-toggled checkbox. */
    public static class Root extends BinaryRoot<Root, CheckboxState> {
        private final CheckboxStore store;
        private final CheckboxGroup group;
        private final String value;

        /** A standalone, uncontrolled checkbox. */
        public Root(App app) {
            this(app, new CheckboxStore());
        }

        /** A standalone checkbox over an existing store. */
        public Root(App app, CheckboxStore store) {
            super(app, store);
            this.store = store;
            this.group = null;
            this.value = null;
            initStandalone();
        }

        /** One item of {@code group}, checked while the group's value contains {@code value}. */
        public Root(App app, CheckboxGroup group, String value) {
            this(app, group, value, false);
        }

        public Root(App app, CheckboxGroup group, String value, boolean disabled) {
            this(app, groupedStore(group, value), group, value, disabled);
        }

        private Root(App app, CheckboxStore store, CheckboxGroup group, String value, boolean disabled) {
            super(app, store);
            this.store = store;
            this.group = group;
            this.value = value;
            joinGroup(group.collection(), group.store(), value, disabled);
        }

        private static CheckboxStore groupedStore(CheckboxGroup group, String value) {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(value, "value");
            return CheckboxStore.controlled(group.store().isChecked(value));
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
            setOwnDisabled(disabled);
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
        boolean groupHas() {
            return group.store().isChecked(value);
        }

        @Override
        boolean groupDisabled() {
            return group.store().state().disabled();
        }

        @Override
        void requestGroupToggle(PressDetails details) {
            group.store().requestToggle(value, details);
        }
    }

    /** Shown while its checkbox is checked; put the mark inside it. */
    public static class Indicator extends PartBox<Indicator> {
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
