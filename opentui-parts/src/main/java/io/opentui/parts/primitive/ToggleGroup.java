package io.opentui.parts.primitive;

import io.opentui.app.App;
import io.opentui.parts.Orientation;
import io.opentui.parts.PressDetails;
import io.opentui.parts.RovingCollection;
import io.opentui.parts.RovingGroupView;
import io.opentui.parts.Store;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A group of {@link Toggle} items, as tuiparts' {@code @tuiparts/core/toggle-group}. In single mode at most one value
 * is pressed and pressing it again releases it; in multiple mode presses accumulate. Tab reaches one item, and the
 * arrows along the orientation, Home, and End move focus, wrapping unless {@link #loopFocus(boolean)} turns it off.
 */
public class ToggleGroup extends RovingGroupView {

    /** Observable group state; {@code value} lists the pressed item values. */
    public record ToggleGroupState(List<String> value, boolean multiple, boolean disabled, Orientation orientation) {
        public ToggleGroupState {
            value = List.copyOf(value);
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** Framework-neutral pressed-values owner, controlled or uncontrolled. */
    public static final class ToggleGroupStore extends Store<ToggleGroupState> {
        private final RovingCollection collection;
        private boolean controlled;
        private BiConsumer<? super List<String>, ? super PressDetails> onValueChange;

        public ToggleGroupStore() {
            this(List.of(), false, Orientation.HORIZONTAL);
        }

        public ToggleGroupStore(List<String> defaultValue, boolean multiple, Orientation orientation) {
            super(new ToggleGroupState(normalize(defaultValue, multiple), multiple, false, orientation));
            this.collection = new RovingCollection("ToggleGroup", orientation);
        }

        public static ToggleGroupStore controlled(List<String> value, boolean multiple, Orientation orientation) {
            ToggleGroupStore store = new ToggleGroupStore(value, multiple, orientation);
            store.controlled = true;
            return store;
        }

        private static List<String> normalize(List<String> value, boolean multiple) {
            if (!multiple && value.size() > 1) {
                return List.of(value.getFirst());
            }
            return value;
        }

        public RovingCollection collection() {
            return collection;
        }

        public boolean isPressed(String value) {
            return state().value().contains(value);
        }

        /** Requests toggling one item, honoring single or multiple mode. */
        public void requestToggle(String value, PressDetails details) {
            ToggleGroupState s = state();
            if (s.disabled()) {
                return;
            }
            List<String> next;
            if (s.multiple()) {
                next = new ArrayList<>(s.value());
                if (!next.remove(value)) {
                    next.add(value);
                }
            } else {
                next = s.value().contains(value) ? List.of() : List.of(value);
            }
            List<String> copy = List.copyOf(next);
            if (!controlled) {
                update(new ToggleGroupState(copy, s.multiple(), s.disabled(), s.orientation()));
            }
            if (onValueChange != null) {
                onValueChange.accept(copy, details);
            }
        }

        /** Sets a controlled value; {@code null} releases control. */
        public void setValue(List<String> value) {
            if (value == null) {
                controlled = false;
                return;
            }
            controlled = true;
            ToggleGroupState s = state();
            update(new ToggleGroupState(normalize(value, s.multiple()), s.multiple(), s.disabled(), s.orientation()));
        }

        public void setMultiple(boolean multiple) {
            ToggleGroupState s = state();
            update(new ToggleGroupState(normalize(s.value(), multiple), multiple, s.disabled(), s.orientation()));
        }

        public void setDisabled(boolean disabled) {
            ToggleGroupState s = state();
            collection.setDisabled(disabled);
            update(new ToggleGroupState(s.value(), s.multiple(), disabled, s.orientation()));
        }

        public void setOrientation(Orientation orientation) {
            ToggleGroupState s = state();
            collection.setOrientation(orientation);
            update(new ToggleGroupState(s.value(), s.multiple(), s.disabled(), orientation));
        }

        public void setOnValueChange(BiConsumer<? super List<String>, ? super PressDetails> handler) {
            this.onValueChange = handler;
        }
    }

    private final ToggleGroupStore store;

    public ToggleGroup(App app) {
        this(app, new ToggleGroupStore());
    }

    public ToggleGroup(App app, List<String> defaultValue, boolean multiple, Orientation orientation) {
        this(app, new ToggleGroupStore(defaultValue, multiple, orientation));
    }

    public ToggleGroup(App app, ToggleGroupStore store) {
        super(app, store.collection());
        this.store = store;
        if (store.state().orientation() == Orientation.HORIZONTAL) {
            row();
        } else {
            column();
        }
    }

    public ToggleGroupStore store() {
        return store;
    }

    public ToggleGroupState state() {
        return store.state();
    }

    public List<String> value() {
        return store.state().value();
    }

    /** Adds a new toggle item for {@code value} and returns it. */
    public Toggle item(String value) {
        Toggle toggle = new Toggle(app(), this, value);
        add(toggle);
        return toggle;
    }

    public ToggleGroup disabled(boolean disabled) {
        store.setDisabled(disabled);
        return this;
    }

    public ToggleGroup loopFocus(boolean loop) {
        collection().setLoopFocus(loop);
        return this;
    }

    public ToggleGroup onValueChange(BiConsumer<? super List<String>, ? super PressDetails> handler) {
        store.setOnValueChange(handler);
        return this;
    }

    public ToggleGroup onStateChange(Consumer<? super ToggleGroupState> listener) {
        addCleanup(store.subscribe(listener));
        return this;
    }
}
