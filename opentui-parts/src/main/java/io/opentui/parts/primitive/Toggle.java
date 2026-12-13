package io.opentui.parts.primitive;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.input.KeyEvent;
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
 * A two-state toggle button, as tuiparts' {@code @tuiparts/core/toggle}. Standalone it owns its pressed state; inside
 * a {@link ToggleGroup} the group owns which values are pressed and the arrows along its orientation move focus.
 */
public class Toggle extends Pressable<Toggle> implements RovingMember {

    /** Observable toggle state; {@code tabbable} tells whether Tab reaches it (always, outside a group). */
    public record ToggleState(boolean pressed, boolean disabled, boolean focused, boolean tabbable) {}

    /** Framework-neutral pressed state owner, controlled or uncontrolled. */
    public static final class ToggleStore extends Store<ToggleState> {
        private boolean controlled;
        private BiConsumer<? super Boolean, ? super PressDetails> onPressedChange;

        public ToggleStore() {
            this(false);
        }

        public ToggleStore(boolean defaultPressed) {
            super(new ToggleState(defaultPressed, false, false, true));
        }

        public static ToggleStore controlled(boolean pressed) {
            ToggleStore store = new ToggleStore(pressed);
            store.controlled = true;
            return store;
        }

        public void requestToggle(PressDetails details) {
            ToggleState s = state();
            if (s.disabled()) {
                return;
            }
            boolean next = !s.pressed();
            if (!controlled) {
                syncPressed(next);
            }
            notifyOnly(next, details);
        }

        void notifyOnly(boolean requested, PressDetails details) {
            if (onPressedChange != null) {
                onPressedChange.accept(requested, details);
            }
        }

        /** Sets a controlled pressed state; {@code null} releases control. */
        public void setPressed(Boolean pressed) {
            if (pressed == null) {
                controlled = false;
                return;
            }
            controlled = true;
            syncPressed(pressed);
        }

        void syncPressed(boolean pressed) {
            ToggleState s = state();
            update(new ToggleState(pressed, s.disabled(), s.focused(), s.tabbable()));
        }

        public void setDisabled(boolean disabled) {
            ToggleState s = state();
            update(new ToggleState(s.pressed(), disabled, !disabled && s.focused(), s.tabbable()));
        }

        public void setFocused(boolean focused) {
            ToggleState s = state();
            if (s.disabled() && focused) {
                return;
            }
            update(new ToggleState(s.pressed(), s.disabled(), focused, s.tabbable()));
        }

        void setTabbable(boolean tabbable) {
            ToggleState s = state();
            update(new ToggleState(s.pressed(), s.disabled(), s.focused(), tabbable));
        }

        public void setOnPressedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            this.onPressedChange = handler;
        }
    }

    private final ToggleStore store;
    private final ToggleGroup group;
    private final RovingItemSupport roving;
    private final String value;
    private boolean ownDisabled;

    /** A standalone, uncontrolled toggle. */
    public Toggle(App app) {
        this(app, new ToggleStore());
    }

    public Toggle(App app, ToggleStore store) {
        super(app);
        this.store = Objects.requireNonNull(store, "store");
        this.group = null;
        this.roving = null;
        this.value = null;
        addCleanup(store.subscribe(state -> syncPressable()));
        syncPressable();
    }

    /** One item of {@code group}, pressed while the group's value contains {@code value}. */
    public Toggle(App app, ToggleGroup group, String value) {
        this(app, group, value, false);
    }

    public Toggle(App app, ToggleGroup group, String value, boolean disabled) {
        super(app);
        this.group = Objects.requireNonNull(group, "group");
        this.value = Objects.requireNonNull(value, "value");
        this.ownDisabled = disabled;
        this.store = new ToggleStore(group.store().isPressed(value));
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
        store.syncPressed(group.store().isPressed(value));
        store.setDisabled(ownDisabled || group.store().state().disabled());
        syncPressable();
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
        ownDisabled = disabled;
        if (group != null) {
            roving.setDisabled(disabled);
            store.setDisabled(disabled || group.store().state().disabled());
        } else {
            store.setDisabled(disabled);
        }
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
    public RovingCollection.ItemRegistration registration() {
        return roving == null ? null : roving.registration();
    }

    @Override
    protected void handlePress(PressDetails details) {
        if (group == null) {
            store.requestToggle(details);
            return;
        }
        boolean next = !group.store().isPressed(value);
        group.store().requestToggle(value, details);
        store.notifyOnly(next, details);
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
