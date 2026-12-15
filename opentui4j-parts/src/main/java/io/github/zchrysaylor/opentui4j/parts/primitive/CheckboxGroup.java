package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.RovingCollection;
import io.github.zchrysaylor.opentui4j.parts.RovingGroupBox;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A multi-selection group of {@link Checkbox.Root} items, as tuiparts' {@code @tuiparts/core/checkbox-group}: the
 * group owns the checked values, Tab reaches one item, and the arrows along the orientation, Home, and End move focus
 * between enabled, shown items. Space or Enter toggles the focused item.
 */
public class CheckboxGroup extends RovingGroupBox<CheckboxGroup> {

    /** Observable group state; {@code value} lists the checked item values in check order. */
    public record CheckboxGroupState(List<String> value, boolean disabled, Orientation orientation) {
        public CheckboxGroupState {
            value = List.copyOf(value);
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** Framework-neutral multi-selection owner, controlled or uncontrolled. */
    public static final class CheckboxGroupStore extends Store<CheckboxGroupState> {
        private final RovingCollection collection;
        private boolean controlled;
        private BiConsumer<? super List<String>, ? super PressDetails> onValueChange;

        public CheckboxGroupStore() {
            this(List.of(), Orientation.VERTICAL);
        }

        /** An uncontrolled store starting at {@code defaultValue}. */
        public CheckboxGroupStore(List<String> defaultValue, Orientation orientation) {
            super(new CheckboxGroupState(defaultValue, false, orientation));
            this.collection = new RovingCollection("CheckboxGroup", orientation);
        }

        public static CheckboxGroupStore controlled(List<String> value, Orientation orientation) {
            CheckboxGroupStore store = new CheckboxGroupStore(value, orientation);
            store.controlled = true;
            return store;
        }

        /** The roving collection of this group's items. */
        public RovingCollection collection() {
            return collection;
        }

        public boolean isChecked(String value) {
            return state().value().contains(value);
        }

        /** Requests toggling one item's membership. */
        public void requestToggle(String value, PressDetails details) {
            CheckboxGroupState s = state();
            if (s.disabled()) {
                return;
            }
            request(GroupSupport.toggle(s.value(), value, true), details);
        }

        /** Requests a whole new value. */
        public void requestValue(List<String> value, PressDetails details) {
            if (!state().disabled()) {
                request(value, details);
            }
        }

        private void request(List<String> next, PressDetails details) {
            List<String> copy = List.copyOf(next);
            if (!controlled) {
                CheckboxGroupState s = state();
                update(new CheckboxGroupState(copy, s.disabled(), s.orientation()));
            }
            if (onValueChange != null) {
                onValueChange.accept(copy, details);
            }
        }

        /** Sets a controlled value; {@code null} or {@link #release()} releases control. */
        public void setValue(List<String> value) {
            if (value == null) {
                release();
                return;
            }
            controlled = true;
            CheckboxGroupState s = state();
            update(new CheckboxGroupState(value, s.disabled(), s.orientation()));
        }

        /** Releases controlled ownership so the store manages its own checked values again. */
        public void release() {
            controlled = false;
        }

        public void setDisabled(boolean disabled) {
            CheckboxGroupState s = state();
            collection.setDisabled(disabled);
            update(new CheckboxGroupState(s.value(), disabled, s.orientation()));
        }

        public void setOrientation(Orientation orientation) {
            CheckboxGroupState s = state();
            collection.setOrientation(orientation);
            update(new CheckboxGroupState(s.value(), s.disabled(), orientation));
        }

        public void setOnValueChange(BiConsumer<? super List<String>, ? super PressDetails> handler) {
            this.onValueChange = handler;
        }
    }

    private final CheckboxGroupStore store;

    public CheckboxGroup(App app) {
        this(app, new CheckboxGroupStore());
    }

    public CheckboxGroup(App app, List<String> defaultValue, Orientation orientation) {
        this(app, new CheckboxGroupStore(defaultValue, orientation));
    }

    public CheckboxGroup(App app, CheckboxGroupStore store) {
        super(app, store.collection());
        this.store = store;
        GroupSupport.applyOrientation(this, store.state().orientation(), false);
    }

    public CheckboxGroupStore store() {
        return store;
    }

    public CheckboxGroupState state() {
        return store.state();
    }

    /** The checked values. */
    public List<String> value() {
        return store.state().value();
    }

    /** Adds a new checkbox item for {@code value} and returns it. */
    public Checkbox.Root item(String value) {
        Checkbox.Root root = new Checkbox.Root(app(), this, value);
        add(root);
        return root;
    }

    public CheckboxGroup disabled(boolean disabled) {
        store.setDisabled(disabled);
        return this;
    }

    public CheckboxGroup loopFocus(boolean loop) {
        collection().setLoopFocus(loop);
        return this;
    }

    /** Sets the value-change handler, called with the requested values and the press. */
    public CheckboxGroup onValueChange(BiConsumer<? super List<String>, ? super PressDetails> handler) {
        store.setOnValueChange(handler);
        return this;
    }

    public CheckboxGroup onStateChange(Consumer<? super CheckboxGroupState> listener) {
        addCleanup(store.subscribe(listener));
        return this;
    }
}
