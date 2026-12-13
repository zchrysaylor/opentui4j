package io.opentui.parts.primitive;

import io.opentui.app.App;
import io.opentui.parts.Orientation;
import io.opentui.parts.PressDetails;
import io.opentui.parts.RovingCollection;
import io.opentui.parts.RovingGroupView;
import io.opentui.parts.Store;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A single-selection group of {@link Radio.Root} items, as tuiparts' {@code @tuiparts/core/radio-group}. Tab reaches
 * the checked item (or the first enabled one); every arrow key, Home, and End move focus and select, skipping disabled
 * and hidden items.
 */
public class RadioGroup extends RovingGroupView {

    /** Observable group state; {@code value} is the checked item's value, or {@code null}. */
    public record RadioGroupState(String value, boolean disabled, Orientation orientation) {
        public RadioGroupState {
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** Framework-neutral single-selection owner, controlled or uncontrolled. */
    public static final class RadioGroupStore extends Store<RadioGroupState> {
        private final RovingCollection collection;
        private boolean controlled;
        private BiConsumer<? super String, ? super PressDetails> onValueChange;

        public RadioGroupStore() {
            this(null, Orientation.VERTICAL);
        }

        public RadioGroupStore(String defaultValue, Orientation orientation) {
            super(new RadioGroupState(defaultValue, false, orientation));
            this.collection = new RovingCollection("RadioGroup", orientation);
            collection.setPreferredTabStop(enabled -> enabled.stream()
                    .filter(item -> item.value().equals(state().value())).findFirst().orElse(null));
            // The checked item is the preferred tab stop, so a selection change moves it.
            subscribe(state -> collection.refresh());
        }

        public static RadioGroupStore controlled(String value, Orientation orientation) {
            RadioGroupStore store = new RadioGroupStore(value, orientation);
            store.controlled = true;
            return store;
        }

        public RovingCollection collection() {
            return collection;
        }

        public boolean isChecked(String value) {
            return value.equals(state().value());
        }

        /** Requests selecting {@code value}; re-selecting the checked value does nothing. */
        public void requestValue(String value, PressDetails details) {
            RadioGroupState s = state();
            if (s.disabled() || Objects.equals(value, s.value())) {
                return;
            }
            if (!controlled) {
                update(new RadioGroupState(value, s.disabled(), s.orientation()));
            }
            if (onValueChange != null) {
                onValueChange.accept(value, details);
            }
        }

        /** Sets a controlled value; call {@link #release()} to return to uncontrolled ownership. */
        public void setValue(String value) {
            controlled = true;
            RadioGroupState s = state();
            update(new RadioGroupState(value, s.disabled(), s.orientation()));
        }

        /** Releases control at the current value. */
        public void release() {
            controlled = false;
        }

        public void setDisabled(boolean disabled) {
            RadioGroupState s = state();
            collection.setDisabled(disabled);
            update(new RadioGroupState(s.value(), disabled, s.orientation()));
        }

        public void setOrientation(Orientation orientation) {
            RadioGroupState s = state();
            collection.setOrientation(orientation);
            update(new RadioGroupState(s.value(), s.disabled(), orientation));
        }

        public void setOnValueChange(BiConsumer<? super String, ? super PressDetails> handler) {
            this.onValueChange = handler;
        }
    }

    private final RadioGroupStore store;

    public RadioGroup(App app) {
        this(app, new RadioGroupStore());
    }

    public RadioGroup(App app, String defaultValue, Orientation orientation) {
        this(app, new RadioGroupStore(defaultValue, orientation));
    }

    public RadioGroup(App app, RadioGroupStore store) {
        super(app, store.collection());
        this.store = store;
        if (store.state().orientation() == Orientation.HORIZONTAL) {
            row();
        } else {
            column();
        }
    }

    public RadioGroupStore store() {
        return store;
    }

    public RadioGroupState state() {
        return store.state();
    }

    /** The checked value, or {@code null}. */
    public String value() {
        return store.state().value();
    }

    /** Adds a new radio item for {@code value} and returns it. */
    public Radio.Root item(String value) {
        Radio.Root radio = new Radio.Root(app(), this, value);
        add(radio);
        return radio;
    }

    public RadioGroup disabled(boolean disabled) {
        store.setDisabled(disabled);
        return this;
    }

    public RadioGroup loopFocus(boolean loop) {
        collection().setLoopFocus(loop);
        return this;
    }

    public RadioGroup onValueChange(BiConsumer<? super String, ? super PressDetails> handler) {
        store.setOnValueChange(handler);
        return this;
    }

    public RadioGroup onStateChange(Consumer<? super RadioGroupState> listener) {
        addCleanup(store.subscribe(listener));
        return this;
    }
}
