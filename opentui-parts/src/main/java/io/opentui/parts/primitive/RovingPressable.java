package io.opentui.parts.primitive;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.input.KeyEvent;
import io.opentui.parts.Pressable;
import io.opentui.parts.RovingCollection;
import io.opentui.parts.RovingItemSupport;
import io.opentui.parts.RovingMember;
import java.util.Optional;

/**
 * A {@link Pressable} that may join a {@link RovingCollection}: it owns the (nullable, for standalone items)
 * {@link RovingItemSupport} and forwards the focus, visibility, destroy, and arrow-key hooks to it.
 *
 * @param <SELF> the concrete type, returned by the fluent setters
 */
abstract class RovingPressable<SELF extends RovingPressable<SELF>> extends Pressable<SELF> implements RovingMember {
    private RovingItemSupport roving;

    RovingPressable(App app) {
        super(app);
    }

    /**
     * Registers this item in {@code collection}; call once from the subclass constructor. The registration may report
     * the tab stop synchronously, before this method returns.
     */
    final void joinRoving(RovingCollection collection, String value, boolean disabled, Runnable onTabbableChange) {
        roving = new RovingItemSupport(this, collection, value, disabled, onTabbableChange);
    }

    /** Updates the item's own disabled flag in its collection; does nothing when standalone. */
    final void setRovingDisabled(boolean disabled) {
        if (roving != null) {
            roving.setDisabled(disabled);
        }
    }

    /** Whether the item belongs to a collection and holds its tab stop. */
    final boolean rovingTabbable() {
        return roving != null && roving.isTabbable();
    }

    /** The arrow-key direction {@code key} moves in, if any; by default the collection's orientation decides. */
    Optional<RovingCollection.Direction> navigationDirection(RovingCollection collection, KeyEvent key) {
        return collection.directionFor(key);
    }

    /** Runs after arrow navigation moved focus to {@code target}. */
    void onNavigated(RovingCollection.ItemRegistration target) {}

    /** Receives whether the widget is focused, after each focus change. */
    void onFocusedStateChanged(boolean focused) {}

    @Override
    public RovingCollection.ItemRegistration registration() {
        return roving == null ? null : roving.registration();
    }

    @Override
    protected boolean pressableTabbable() {
        return rovingTabbable();
    }

    @Override
    protected boolean handleUnclaimedKey(Cx cx, KeyEvent key) {
        if (roving == null) {
            return false;
        }
        return navigationDirection(roving.collection(), key).map(direction -> {
            Optional<RovingCollection.ItemRegistration> target =
                    roving.collection().navigate(roving.registration(), direction);
            target.ifPresent(this::onNavigated);
            return target.isPresent();
        }).orElse(false);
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
        onFocusedStateChanged(focused && isFocused());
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
