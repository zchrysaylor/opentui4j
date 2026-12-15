package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.function.BiConsumer;

/**
 * Controlled or uncontrolled ownership of one on/off state, shared by {@link Checkbox.CheckboxStore} and
 * {@link Toggle.ToggleStore}. Subclasses map their state record to and from the four flags.
 *
 * @param <S> the state record type
 */
abstract class BinaryStore<S> extends Store<S> {
    private boolean controlled;
    private BiConsumer<? super Boolean, ? super PressDetails> onChange;

    BinaryStore(S initial) {
        super(initial);
    }

    abstract boolean on(S state);

    abstract boolean disabled(S state);

    abstract boolean focused(S state);

    abstract boolean tabbable(S state);

    abstract S with(boolean on, boolean disabled, boolean focused, boolean tabbable);

    final boolean controlled() {
        return controlled;
    }

    final void setControlled(boolean controlled) {
        this.controlled = controlled;
    }

    final boolean isDisabledNow() {
        return disabled(state());
    }

    /** Requests the opposite state for one press. */
    public void requestToggle(PressDetails details) {
        S s = state();
        if (disabled(s)) {
            return;
        }
        boolean next = !on(s);
        if (!controlled) {
            syncOn(next);
        }
        notifyOnly(next, details);
    }

    /** Sets a controlled state; {@code null} or {@link #release()} releases control at the current state. */
    final void setControlledOn(Boolean on) {
        if (on == null) {
            release();
            return;
        }
        controlled = true;
        syncOn(on);
    }

    /** Releases controlled ownership so the store manages its own state again. */
    public void release() {
        controlled = false;
    }

    final void syncOn(boolean on) {
        S s = state();
        update(with(on, disabled(s), focused(s), tabbable(s)));
    }

    public void setDisabled(boolean disabled) {
        S s = state();
        update(with(on(s), disabled, !disabled && focused(s), tabbable(s)));
    }

    public void setFocused(boolean focused) {
        S s = state();
        if (disabled(s) && focused) {
            return;
        }
        update(with(on(s), disabled(s), focused, tabbable(s)));
    }

    final void setTabbable(boolean tabbable) {
        S s = state();
        update(with(on(s), disabled(s), focused(s), tabbable));
    }

    final void setOnChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
        this.onChange = handler;
    }

    /** Calls the change handler with {@code requested} without changing the state. */
    final void notifyOnly(boolean requested, PressDetails details) {
        if (onChange != null) {
            onChange.accept(requested, details);
        }
    }
}
