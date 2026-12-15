package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.RovingCollection;
import io.github.zchrysaylor.opentui4j.parts.RovingGroupBox;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Stacked disclosures, as tuiparts' {@code @tuiparts/core/accordion}: {@link Root} owns which {@link Item} values are
 * open (one at a time, or several in multiple mode); each item's {@link Trigger} toggles it and its {@link Panel} is
 * visible while it is open. Up, Down, Home, and End move focus between the enabled triggers.
 */
public final class Accordion {
    private Accordion() {}

    /** Observable accordion state; {@code value} lists the open item values. */
    public record AccordionState(List<String> value, boolean multiple, boolean disabled) {
        public AccordionState {
            value = List.copyOf(value);
        }
    }

    /** Framework-neutral open-items owner, controlled or uncontrolled. */
    public static final class AccordionStore extends Store<AccordionState> {
        private final RovingCollection collection = new RovingCollection("Accordion", Orientation.VERTICAL);
        private boolean controlled;
        private BiConsumer<? super List<String>, ? super PressDetails> onValueChange;

        public AccordionStore() {
            this(List.of(), false);
        }

        public AccordionStore(List<String> defaultValue, boolean multiple) {
            super(new AccordionState(GroupSupport.normalize(defaultValue, multiple), multiple, false));
        }

        public static AccordionStore controlled(List<String> value, boolean multiple) {
            AccordionStore store = new AccordionStore(value, multiple);
            store.controlled = true;
            return store;
        }

        public RovingCollection collection() {
            return collection;
        }

        public boolean isOpen(String value) {
            return state().value().contains(value);
        }

        /** Requests toggling one item: in single mode opening it closes the others. */
        public void requestToggle(String value, PressDetails details) {
            AccordionState s = state();
            if (s.disabled()) {
                return;
            }
            List<String> copy = GroupSupport.toggle(s.value(), value, s.multiple());
            if (!controlled) {
                update(new AccordionState(copy, s.multiple(), s.disabled()));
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
            AccordionState s = state();
            update(new AccordionState(GroupSupport.normalize(value, s.multiple()), s.multiple(), s.disabled()));
        }

        /** Releases controlled ownership so the store manages its own open items again. */
        public void release() {
            controlled = false;
        }

        public void setMultiple(boolean multiple) {
            AccordionState s = state();
            update(new AccordionState(GroupSupport.normalize(s.value(), multiple), multiple, s.disabled()));
        }

        public void setDisabled(boolean disabled) {
            AccordionState s = state();
            collection.setDisabled(disabled);
            update(new AccordionState(s.value(), s.multiple(), disabled));
        }

        public void setOnValueChange(BiConsumer<? super List<String>, ? super PressDetails> handler) {
            this.onValueChange = handler;
        }
    }

    /** The accordion's ownership boundary and trigger collection. */
    public static class Root extends RovingGroupBox<Root> {
        private final AccordionStore store;

        public Root(App app) {
            this(app, new AccordionStore());
        }

        public Root(App app, List<String> defaultValue, boolean multiple) {
            this(app, new AccordionStore(defaultValue, multiple));
        }

        public Root(App app, AccordionStore store) {
            super(app, store.collection());
            this.store = store;
            column();
        }

        public AccordionStore store() {
            return store;
        }

        public AccordionState state() {
            return store.state();
        }

        public List<String> value() {
            return store.state().value();
        }

        public Root disabled(boolean disabled) {
            store.setDisabled(disabled);
            return this;
        }

        public Root loopFocus(boolean loop) {
            collection().setLoopFocus(loop);
            return this;
        }

        public Root onValueChange(BiConsumer<? super List<String>, ? super PressDetails> handler) {
            store.setOnValueChange(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super AccordionState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }

    /** One section: holds its value and disabled flag for its trigger and panel. */
    public static class Item extends PartBox<Item> {
        private final Root root;
        private final String value;
        private boolean disabled;
        private Trigger trigger;

        public Item(App app, Root root, String value) {
            this(app, root, value, false);
        }

        public Item(App app, Root root, String value, boolean disabled) {
            super(app);
            this.root = Objects.requireNonNull(root, "root");
            this.value = Objects.requireNonNull(value, "value");
            this.disabled = disabled;
            column();
        }

        public Root root() {
            return root;
        }

        public String value() {
            return value;
        }

        public boolean isOpen() {
            return root.store().isOpen(value);
        }

        public boolean isDisabled() {
            return disabled || root.store().state().disabled();
        }

        public Item disabled(boolean disabled) {
            this.disabled = disabled;
            if (trigger != null) {
                trigger.ownDisabledChanged();
            }
            return this;
        }

        /** The item's trigger, once created. */
        public Trigger trigger() {
            return trigger;
        }
    }

    /** Toggles its item; a roving member of the accordion's trigger collection. */
    public static class Trigger extends RovingPressable<Trigger> {
        private final Item item;
        private boolean focusedState;

        public Trigger(App app, Item item) {
            super(app);
            this.item = Objects.requireNonNull(item, "item");
            if (item.trigger != null) {
                throw new IllegalStateException("Accordion.Item may contain only one Trigger");
            }
            item.trigger = this;
            joinRoving(item.root.collection(), item.value, item.disabled, this::syncPressable);
            addCleanup(item.root.store().subscribe(state -> syncPressable()));
            syncPressable();
        }

        void ownDisabledChanged() {
            setRovingDisabled(item.disabled);
            syncPressable();
        }

        public Item item() {
            return item;
        }

        public boolean isOpen() {
            return item.isOpen();
        }

        /** Whether this trigger has focus, as its handlers last saw. */
        public boolean isFocusedState() {
            return focusedState;
        }

        @Override
        protected void handlePress(PressDetails details) {
            item.root.store().requestToggle(item.value, details);
        }

        @Override
        protected boolean pressableDisabled() {
            return item.isDisabled();
        }

        @Override
        void onFocusedStateChanged(boolean focused) {
            focusedState = focused;
        }

        @Override
        protected void onDestroy() {
            if (item.trigger == this) {
                item.trigger = null;
            }
            super.onDestroy();
        }
    }

    /** Visible while its item is open. */
    public static class Panel extends PartBox<Panel> {
        private final Item item;

        public Panel(App app, Item item) {
            super(app);
            this.item = Objects.requireNonNull(item, "item");
            addCleanup(item.root.store().subscribe(state -> visible(item.isOpen())));
            visible(item.isOpen());
        }

        public Item item() {
            return item;
        }
    }
}
