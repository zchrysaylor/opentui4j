package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.RovingCollection;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.Objects;

/**
 * The press-toggled root shared by {@link Checkbox.Root} and {@link Toggle}: standalone it toggles its own
 * {@link BinaryStore}; joined to a group it mirrors the group's value and disabled flag and requests changes from it.
 *
 * @param <SELF> the concrete type, returned by the fluent setters
 * @param <S> the state record type
 */
abstract class BinaryRoot<SELF extends BinaryRoot<SELF, S>, S> extends RovingPressable<SELF> {
    private final BinaryStore<S> store;
    private boolean grouped;
    private boolean ownDisabled;

    BinaryRoot(App app, BinaryStore<S> store) {
        super(app);
        this.store = Objects.requireNonNull(store, "store");
    }

    /** Whether the group's value contains this item. Called only once joined to a group. */
    abstract boolean groupHas();

    /** Whether the whole group is disabled. Called only once joined to a group. */
    abstract boolean groupDisabled();

    /** Requests toggling this item in the group. Called only once joined to a group. */
    abstract void requestGroupToggle(PressDetails details);

    /** Finishes a standalone root: focusability follows the store. */
    final void initStandalone() {
        addCleanup(store.subscribe(state -> syncPressable()));
        syncPressable();
    }

    /** Finishes a grouped root; call once the subclass's group fields are assigned. */
    final void joinGroup(RovingCollection collection, Store<?> groupStore, String value, boolean disabled) {
        grouped = true;
        ownDisabled = disabled;
        joinRoving(collection, value, disabled, () -> {
            store.setTabbable(rovingTabbable());
            syncPressable();
        });
        store.setTabbable(rovingTabbable());
        addCleanup(groupStore.subscribe(state -> syncFromGroup()));
        addCleanup(store.subscribe(state -> syncPressable()));
        syncFromGroup();
    }

    private void syncFromGroup() {
        store.syncOn(groupHas());
        store.setDisabled(ownDisabled || groupDisabled());
        syncPressable();
    }

    /** Applies the root's own disabled flag, combined with the group's when grouped. */
    final void setOwnDisabled(boolean disabled) {
        if (grouped) {
            ownDisabled = disabled;
            setRovingDisabled(disabled);
            store.setDisabled(disabled || groupDisabled());
        } else {
            store.setDisabled(disabled);
        }
    }

    @Override
    protected void handlePress(PressDetails details) {
        if (!grouped) {
            store.requestToggle(details);
            return;
        }
        boolean next = !groupHas();
        requestGroupToggle(details);
        store.notifyOnly(next, details);
    }

    @Override
    protected boolean pressableDisabled() {
        return store.isDisabledNow();
    }

    @Override
    protected boolean pressableTabbable() {
        return !grouped || rovingTabbable();
    }

    @Override
    void onFocusedStateChanged(boolean focused) {
        store.setFocused(focused);
    }
}
