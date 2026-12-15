package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A two-state toggle button, as tuiparts' {@code @tuiparts/core/toggle}. Standalone it owns its pressed state; inside
 * a {@link ToggleGroup} the group owns which values are pressed and the arrows along its orientation move focus.
 */
public class Toggle extends BinaryRoot<Toggle, Toggle.ToggleState> {

    /** Observable toggle state; {@code tabbable} tells whether Tab reaches it (always, outside a group). */
    public record ToggleState(boolean pressed, boolean disabled, boolean focused, boolean tabbable) {}

    /** Framework-neutral pressed state owner, controlled or uncontrolled. */
    public static final class ToggleStore extends BinaryStore<ToggleState> {
        public ToggleStore() {
            this(false);
        }

        public ToggleStore(boolean defaultPressed) {
            super(new ToggleState(defaultPressed, false, false, true));
        }

        public static ToggleStore controlled(boolean pressed) {
            ToggleStore store = new ToggleStore(pressed);
            store.setControlled(true);
            return store;
        }

        /** Sets a controlled pressed state; {@code null} releases control. */
        public void setPressed(Boolean pressed) {
            setControlledOn(pressed);
        }

        public void setOnPressedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            setOnChange(handler);
        }

        @Override
        boolean on(ToggleState state) {
            return state.pressed();
        }

        @Override
        boolean disabled(ToggleState state) {
            return state.disabled();
        }

        @Override
        boolean focused(ToggleState state) {
            return state.focused();
        }

        @Override
        boolean tabbable(ToggleState state) {
            return state.tabbable();
        }

        @Override
        ToggleState with(boolean on, boolean disabled, boolean focused, boolean tabbable) {
            return new ToggleState(on, disabled, focused, tabbable);
        }
    }

    private final ToggleStore store;
    private final ToggleGroup group;
    private final String value;

    /** A standalone, uncontrolled toggle. */
    public Toggle(App app) {
        this(app, new ToggleStore());
    }

    public Toggle(App app, ToggleStore store) {
        super(app, store);
        this.store = store;
        this.group = null;
        this.value = null;
        initStandalone();
    }

    /** One item of {@code group}, pressed while the group's value contains {@code value}. */
    public Toggle(App app, ToggleGroup group, String value) {
        this(app, group, value, false);
    }

    public Toggle(App app, ToggleGroup group, String value, boolean disabled) {
        this(app, groupedStore(group, value), group, value, disabled);
    }

    private Toggle(App app, ToggleStore store, ToggleGroup group, String value, boolean disabled) {
        super(app, store);
        this.store = store;
        this.group = group;
        this.value = value;
        joinGroup(group.collection(), group.store(), value, disabled);
    }

    private static ToggleStore groupedStore(ToggleGroup group, String value) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(value, "value");
        return ToggleStore.controlled(group.store().isPressed(value));
    }

    public ToggleStore store() {
        return store;
    }

    public ToggleState state() {
        return store.state();
    }

    public ToggleGroup group() {
        return group;
    }

    public String value() {
        return value;
    }

    /** Whether the toggle is on; named for the state, not the pointer ({@link #isPressed()}). */
    public boolean isOn() {
        return store.state().pressed();
    }

    /** Sets a controlled state when standalone; {@code null} releases control. */
    public Toggle pressed(Boolean pressed) {
        if (group != null) {
            throw new IllegalStateException("a grouped toggle's state belongs to its group");
        }
        store.setPressed(pressed);
        return this;
    }

    public Toggle disabled(boolean disabled) {
        setOwnDisabled(disabled);
        return this;
    }

    public Toggle onPressedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
        store.setOnPressedChange(handler);
        return this;
    }

    public Toggle onStateChange(Consumer<? super ToggleState> listener) {
        addCleanup(store.subscribe(listener));
        return this;
    }

    @Override
    boolean groupHas() {
        return group.store().isPressed(value);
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
