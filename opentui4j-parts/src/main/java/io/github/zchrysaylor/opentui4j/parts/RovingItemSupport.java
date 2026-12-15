package io.github.zchrysaylor.opentui4j.parts;

import java.util.Objects;

/**
 * Wires one {@link Pressable} into a {@link RovingCollection}: availability follows the renderable's visibility, the
 * tab stop drives its focusability, and focus changes mark it active. Pressable subclasses forward their hooks here.
 */
public final class RovingItemSupport {
    private final Pressable<?> renderable;
    private final RovingCollection.ItemRegistration registration;
    private boolean tabbable;

    public RovingItemSupport(Pressable<?> renderable, RovingCollection collection, String value, boolean disabled,
            Runnable onTabbableChange) {
        this.renderable = Objects.requireNonNull(renderable, "renderable");
        Objects.requireNonNull(onTabbableChange, "onTabbableChange");
        this.registration = collection.register(value, disabled, new RovingCollection.Item() {
            @Override
            public void focus() {
                renderable.focus();
            }

            @Override
            public boolean isAvailable() {
                return !renderable.isDestroyed() && renderable.isShown();
            }

            @Override
            public void tabbableChanged(boolean value) {
                tabbable = value;
                if (!renderable.isDestroyed() && !renderable.app().isClosed()) {
                    onTabbableChange.run();
                }
            }
        });
    }

    public RovingCollection.ItemRegistration registration() {
        return registration;
    }

    public RovingCollection collection() {
        return registration.collection();
    }

    /** Whether the item currently holds the collection's tab stop. */
    public boolean isTabbable() {
        return tabbable;
    }

    /** Forward from {@link Pressable#onFocusRequested()}. */
    public void focusRequested() {
        registration.setActive(true);
    }

    /** Forward from {@code handleFocusChange}. */
    public void focusChanged(boolean focused) {
        if (focused) {
            registration.setActive(true);
        } else if (!renderable.isFocused()) {
            registration.setActive(false);
        }
    }

    /** Forward from {@link Pressable#onVisibilityChanged(boolean, boolean)}. */
    public void visibilityChanged(boolean hadFocus) {
        registration.refreshAvailability(hadFocus);
    }

    /** Updates the item's own disabled flag, moving focus to the fallback if it held it. */
    public void setDisabled(boolean disabled) {
        registration.setDisabled(disabled, renderable.isFocused());
    }

    /** Moves focus along the collection. */
    public boolean navigate(RovingCollection.Direction direction) {
        return registration.collection().navigate(registration, direction).isPresent();
    }

    /** Forward from {@code onDestroy}. */
    public void destroyed() {
        registration.unregister();
    }
}
