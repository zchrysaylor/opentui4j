package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Pressable;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A press-activated button, as tuiparts' {@code ButtonRenderable}: Space, Enter, a primary click, or {@link #press()}
 * call its press handler unless disabled. Add a label or other content as children.
 */
public class Button extends Pressable<Button> {

    /** Observable button state. */
    public record ButtonState(boolean disabled, boolean focused, boolean pressed) {}

    /** Framework-neutral button state and press owner. */
    public static final class ButtonStore extends Store<ButtonState> {
        private Consumer<? super PressDetails> onPress;

        public ButtonStore() {
            this(false);
        }

        public ButtonStore(boolean disabled) {
            super(new ButtonState(disabled, false, false));
        }

        /** Delivers one press to the handler unless disabled. */
        public void requestPress(PressDetails details) {
            Objects.requireNonNull(details, "details");
            if (state().disabled()) {
                return;
            }
            if (onPress != null) {
                onPress.accept(details);
            }
        }

        public void setDisabled(boolean disabled) {
            ButtonState s = state();
            update(disabled ? new ButtonState(true, false, false) : new ButtonState(false, s.focused(), s.pressed()));
        }

        public void setFocused(boolean focused) {
            ButtonState s = state();
            if (s.disabled() && focused) {
                return;
            }
            update(new ButtonState(s.disabled(), focused, focused && s.pressed()));
        }

        public void setPressed(boolean pressed) {
            ButtonState s = state();
            if (s.disabled() && pressed) {
                return;
            }
            update(new ButtonState(s.disabled(), s.focused(), pressed));
        }

        public void setOnPress(Consumer<? super PressDetails> handler) {
            this.onPress = handler;
        }
    }

    private final ButtonStore store;

    public Button(App app) {
        this(app, new ButtonStore());
    }

    /** A button over an existing store, for imperative composition. */
    public Button(App app, ButtonStore store) {
        super(app);
        this.store = Objects.requireNonNull(store, "store");
        addCleanup(store.subscribe(state -> syncPressable()));
        syncPressable();
    }

    public ButtonStore store() {
        return store;
    }

    public ButtonState state() {
        return store.state();
    }

    /** Sets the press handler, replacing any earlier one. */
    public Button onPress(Consumer<? super PressDetails> handler) {
        store.setOnPress(handler);
        return this;
    }

    public Button disabled(boolean disabled) {
        store.setDisabled(disabled);
        return this;
    }

    public boolean isDisabled() {
        return store.state().disabled();
    }

    /** Subscribes to state changes for this button's lifetime. */
    public Button onStateChange(Consumer<? super ButtonState> listener) {
        addCleanup(store.subscribe(listener));
        return this;
    }

    @Override
    protected void handlePress(PressDetails details) {
        store.requestPress(details);
    }

    @Override
    protected boolean pressableDisabled() {
        return store.state().disabled();
    }

    @Override
    protected void onPointerPressedChanged(boolean pressed) {
        store.setPressed(pressed);
    }

    @Override
    protected void handleFocusChange(Cx cx, boolean focused) {
        super.handleFocusChange(cx, focused);
        store.setFocused(focused && isFocused());
    }
}
