package io.github.zchrysaylor.opentui4j.parts;

import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The roving-tab-stop collection engine shared by the group primitives, as tuiparts' {@code RovingCollectionStore}.
 *
 * <p>It owns item registration, availability, ordering, and the single tab stop: exactly one available, enabled item
 * is tabbable at a time (the focused item, else the subclass-preferred one, else the retained one, else the first),
 * so Tab enters and leaves the group in one step while arrows move inside it. Selection state stays with the owning
 * store.
 *
 * <p>When the focused item is hidden, disabled, or removed, focus falls back to the nearest available item after it,
 * else before it.
 */
public final class RovingCollection {

    /** A navigation request. */
    public enum Direction {
        FIRST,
        LAST,
        NEXT,
        PREVIOUS
    }

    /** The renderable side of one registered item. */
    public interface Item {
        /** Moves keyboard focus to the item; it must make itself focusable first. */
        void focus();

        /** Whether the item is rendered and can take focus, such as shown and not destroyed. */
        default boolean isAvailable() {
            return true;
        }

        /** Called when the item gains or loses the tab stop. */
        default void tabbableChanged(boolean tabbable) {}
    }

    private final String label;
    private final List<ItemRegistration> items = new ArrayList<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private Orientation orientation;
    private boolean loopFocus = true;
    private boolean disabled;
    private boolean collectionAvailable = true;
    private Supplier<List<ItemRegistration>> orderResolver;
    private Function<List<ItemRegistration>, ItemRegistration> preferredTabStop = enabled -> null;
    private ItemRegistration active;
    private ItemRegistration tabStop;
    private int nextOrder;

    public RovingCollection(String label, Orientation orientation) {
        this.label = Objects.requireNonNull(label, "label");
        this.orientation = Objects.requireNonNull(orientation, "orientation");
    }

    public RovingCollection(Orientation orientation) {
        this("Collection", orientation);
    }

    // ---- configuration ---------------------------------------------------------------------------------------------

    public Orientation orientation() {
        return orientation;
    }

    public void setOrientation(Orientation orientation) {
        this.orientation = Objects.requireNonNull(orientation, "orientation");
    }

    /** Whether NEXT past the last item wraps to the first, and PREVIOUS before the first wraps to the last. */
    public boolean loopFocus() {
        return loopFocus;
    }

    public void setLoopFocus(boolean loopFocus) {
        this.loopFocus = loopFocus;
    }

    public boolean isDisabled() {
        return disabled;
    }

    /** Disables the whole collection: no item is available or tabbable. */
    public void setDisabled(boolean disabled) {
        if (this.disabled == disabled) {
            return;
        }
        if (disabled) {
            active = null;
        }
        this.disabled = disabled;
        reconcile();
        notifyListeners();
    }

    /** Marks whether the rendered collection as a whole is available (mounted and shown). */
    public void setCollectionAvailable(boolean available) {
        if (collectionAvailable == available) {
            return;
        }
        collectionAvailable = available;
        if (!available) {
            active = null;
        }
        reconcile();
        notifyListeners();
    }

    /** Supplies the live rendered order; without one, registration order is used. */
    public void setOrderResolver(Supplier<List<ItemRegistration>> resolver) {
        this.orderResolver = resolver;
    }

    /** Chooses the tab stop preferred after the focused item, such as the selected item; may return null. */
    public void setPreferredTabStop(Function<List<ItemRegistration>, ItemRegistration> preferred) {
        this.preferredTabStop = Objects.requireNonNull(preferred, "preferred");
        reconcile();
    }

    /** Subscribes to tab-stop, active-item, and membership changes; the returned action unsubscribes. */
    public Runnable subscribe(Runnable listener) {
        Objects.requireNonNull(listener, "listener");
        Runnable entry = listener::run;
        listeners.add(entry);
        return () -> listeners.remove(entry);
    }

    // ---- registration ----------------------------------------------------------------------------------------------

    /** Registers one item; values must be unique among registered items. */
    public ItemRegistration register(String value, boolean disabled, Item item) {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(item, "item");
        assertUnique(value, null);
        ItemRegistration registration = new ItemRegistration(value, disabled, item, nextOrder++);
        items.add(registration);
        reconcile();
        notifyListeners();
        return registration;
    }

    /** The registered items in rendered order. */
    public List<ItemRegistration> orderedItems() {
        List<ItemRegistration> registered = List.copyOf(items);
        if (orderResolver == null) {
            return registered;
        }
        Set<ItemRegistration> seen = new LinkedHashSet<>(registered.size() * 2);
        for (ItemRegistration item : orderResolver.get()) {
            if (item != null && item.registered) {
                seen.add(item);
            }
        }
        // Registered items the resolver does not reach (such as detached ones) keep registration order at the end.
        seen.addAll(registered);
        List<ItemRegistration> resolved = new ArrayList<>(seen);
        if (resolved.size() == registered.size()) {
            for (int i = 0; i < resolved.size(); i++) {
                resolved.get(i).order = i;
            }
        }
        return resolved;
    }

    /** The item that currently holds focus, if any. */
    public Optional<ItemRegistration> active() {
        return Optional.ofNullable(active);
    }

    /** The single tabbable item, if any. */
    public Optional<ItemRegistration> tabStop() {
        return Optional.ofNullable(tabStop);
    }

    /** The registered item with {@code value}. */
    public Optional<ItemRegistration> find(String value) {
        return items.stream().filter(item -> item.value.equals(value)).findFirst();
    }

    // ---- navigation ------------------------------------------------------------------------------------------------

    /**
     * The direction an unmodified key requests along this collection's orientation: Left/Right when horizontal,
     * Up/Down when vertical, and Home/End either way. Empty for other keys.
     */
    public Optional<Direction> directionFor(KeyEvent key) {
        return directionFor(key, orientation);
    }

    /** As {@link #directionFor(KeyEvent)}, for either orientation's arrows: radio groups accept every arrow. */
    public static Optional<Direction> anyArrowDirection(KeyEvent key) {
        if (key.code() == KeyCode.Special.LEFT || key.code() == KeyCode.Special.UP) {
            return Optional.of(Direction.PREVIOUS);
        }
        if (key.code() == KeyCode.Special.RIGHT || key.code() == KeyCode.Special.DOWN) {
            return Optional.of(Direction.NEXT);
        }
        return homeEnd(key);
    }

    public static Optional<Direction> directionFor(KeyEvent key, Orientation orientation) {
        KeyCode code = key.code();
        if (orientation == Orientation.HORIZONTAL) {
            if (code == KeyCode.Special.LEFT) {
                return Optional.of(Direction.PREVIOUS);
            }
            if (code == KeyCode.Special.RIGHT) {
                return Optional.of(Direction.NEXT);
            }
        } else {
            if (code == KeyCode.Special.UP) {
                return Optional.of(Direction.PREVIOUS);
            }
            if (code == KeyCode.Special.DOWN) {
                return Optional.of(Direction.NEXT);
            }
        }
        return homeEnd(key);
    }

    private static Optional<Direction> homeEnd(KeyEvent key) {
        if (key.code() == KeyCode.Special.HOME) {
            return Optional.of(Direction.FIRST);
        }
        if (key.code() == KeyCode.Special.END) {
            return Optional.of(Direction.LAST);
        }
        return Optional.empty();
    }

    /** The next eligible roving-focus target from {@code from} in {@code direction}. */
    public Optional<ItemRegistration> navigationTarget(ItemRegistration from, Direction direction) {
        List<ItemRegistration> candidates = orderedItems().stream().filter(this::isItemAvailable).toList();
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        int current = candidates.indexOf(from);
        int last = candidates.size() - 1;
        int target;
        switch (direction) {
            case FIRST -> target = 0;
            case LAST -> target = last;
            case PREVIOUS -> {
                if (current <= 0 && !loopFocus) {
                    return Optional.empty();
                }
                target = current <= 0 ? last : current - 1;
            }
            case NEXT -> {
                if (current == last && !loopFocus) {
                    return Optional.empty();
                }
                target = current < 0 || current == last ? 0 : current + 1;
            }
            default -> throw new IllegalStateException();
        }
        return Optional.of(candidates.get(target));
    }

    /** Moves focus from {@code from} in {@code direction}; returns the focused target, if any. */
    public Optional<ItemRegistration> navigate(ItemRegistration from, Direction direction) {
        Optional<ItemRegistration> target = navigationTarget(from, direction);
        target.ifPresent(ItemRegistration::focus);
        return target;
    }

    /** The nearest available item after {@code from}, else before it. */
    public Optional<ItemRegistration> fallbackTarget(ItemRegistration from) {
        List<ItemRegistration> ordered = orderedItems();
        int index = ordered.indexOf(from);
        if (index < 0) {
            return ordered.stream().filter(item -> item.order > from.order && isItemAvailable(item)).findFirst()
                    .or(() -> ordered.reversed().stream()
                            .filter(item -> item.order < from.order && isItemAvailable(item)).findFirst());
        }
        for (int next = index + 1; next < ordered.size(); next++) {
            if (isItemAvailable(ordered.get(next))) {
                return Optional.of(ordered.get(next));
            }
        }
        for (int previous = index - 1; previous >= 0; previous--) {
            if (isItemAvailable(ordered.get(previous))) {
                return Optional.of(ordered.get(previous));
            }
        }
        return Optional.empty();
    }

    /** Focuses the current tab stop when it is available. */
    public boolean focusTabStop() {
        reconcile();
        if (tabStop == null || !isItemAvailable(tabStop)) {
            return false;
        }
        tabStop.focus();
        return true;
    }

    /** Reconciles availability and order, as after a re-render: a hidden focused item hands focus to its fallback. */
    public void refresh() {
        ItemRegistration fallback = null;
        if (active != null && !isItemAvailable(active)) {
            fallback = fallbackTarget(active).orElse(null);
            active = null;
        }
        ItemRegistration before = tabStop;
        reconcile();
        if (before != tabStop || fallback != null) {
            notifyListeners();
        }
        if (fallback != null) {
            fallback.focus();
        }
    }

    // ---- internals -------------------------------------------------------------------------------------------------

    /** Whether an item can take focus now. */
    public boolean isItemAvailable(ItemRegistration item) {
        return item.registered && !disabled && collectionAvailable && !item.disabled && item.item.isAvailable();
    }

    private void reconcile() {
        ItemRegistration next = null;
        if (!disabled && collectionAvailable) {
            List<ItemRegistration> enabled = orderedItems().stream()
                    .filter(item -> !item.disabled && item.item.isAvailable()).toList();
            if (active != null && enabled.contains(active)) {
                next = active;
            } else {
                ItemRegistration preferred = preferredTabStop.apply(enabled);
                if (preferred != null && enabled.contains(preferred)) {
                    next = preferred;
                } else if (tabStop != null && enabled.contains(tabStop)) {
                    next = tabStop;
                } else if (!enabled.isEmpty()) {
                    next = enabled.getFirst();
                }
            }
        }
        tabStop = next;
        // Grant the new tab stop before revoking the others, so focus never falls through a gap.
        for (ItemRegistration item : List.copyOf(items)) {
            if (item == tabStop) {
                item.applyTabbable(true);
            }
        }
        for (ItemRegistration item : List.copyOf(items)) {
            if (item != tabStop) {
                item.applyTabbable(false);
            }
        }
    }

    private void assertUnique(String value, ItemRegistration excluded) {
        for (ItemRegistration item : items) {
            if (item != excluded && item.value.equals(value)) {
                throw new IllegalArgumentException(label + " item value \"" + value + "\" is already registered");
            }
        }
    }

    private void notifyListeners() {
        for (Runnable listener : List.copyOf(listeners)) {
            if (listeners.contains(listener)) {
                listener.run();
            }
        }
    }

    /** One registered collection member. */
    public final class ItemRegistration {
        private String value;
        private boolean disabled;
        private final Item item;
        private int order;
        private boolean registered = true;
        private Boolean tabbable;

        private ItemRegistration(String value, boolean disabled, Item item, int order) {
            this.value = value;
            this.disabled = disabled;
            this.item = item;
            this.order = order;
        }

        public String value() {
            return value;
        }

        public boolean isDisabled() {
            return disabled;
        }

        public boolean isRegistered() {
            return registered;
        }

        public boolean isTabStop() {
            return tabStop == this;
        }

        public boolean isActive() {
            return active == this;
        }

        /** Whether the item can take focus now. */
        public boolean isAvailable() {
            return isItemAvailable(this);
        }

        /** The collection this item belongs to. */
        public RovingCollection collection() {
            return RovingCollection.this;
        }

        /** Focuses the item through its renderable. */
        public void focus() {
            if (isItemAvailable(this)) {
                item.focus();
            }
        }

        /** Marks the item as the focused one, or releases it. */
        public void setActive(boolean value) {
            if (!registered) {
                return;
            }
            if (value && !isItemAvailable(this)) {
                return;
            }
            ItemRegistration before = active;
            ItemRegistration beforeStop = tabStop;
            if (value) {
                active = this;
            } else if (active == this) {
                active = null;
            }
            reconcile();
            if (before != active || beforeStop != tabStop) {
                notifyListeners();
            }
        }

        public void setDisabled(boolean value) {
            setDisabled(value, active == this);
        }

        /** Updates disabled state; when it held focus, focus moves to the fallback item. */
        public void setDisabled(boolean value, boolean hadFocus) {
            if (!registered || disabled == value) {
                return;
            }
            ItemRegistration fallback = value && (hadFocus || active == this) ? fallbackTarget(this).orElse(null) : null;
            disabled = value;
            if (value && active == this) {
                active = null;
            }
            reconcile();
            notifyListeners();
            if (fallback != null) {
                fallback.focus();
            }
        }

        public void setValue(String next) {
            Objects.requireNonNull(next, "value");
            if (!registered || value.equals(next)) {
                return;
            }
            assertUnique(next, this);
            value = next;
            reconcile();
            notifyListeners();
        }

        /** Re-reads availability; a focused item that became unavailable hands focus to its fallback. */
        public void refreshAvailability() {
            refreshAvailability(active == this);
        }

        public void refreshAvailability(boolean hadFocus) {
            if (!registered) {
                return;
            }
            boolean lost = (hadFocus || active == this) && !isItemAvailable(this);
            ItemRegistration fallback = lost ? fallbackTarget(this).orElse(null) : null;
            if (lost && active == this) {
                active = null;
            }
            ItemRegistration beforeStop = tabStop;
            reconcile();
            if (lost || beforeStop != tabStop) {
                notifyListeners();
            }
            if (fallback != null) {
                fallback.focus();
            }
        }

        /** Removes the item; when it held focus, focus moves to the fallback item. */
        public void unregister() {
            unregister(active == this);
        }

        public void unregister(boolean hadFocus) {
            if (!registered) {
                return;
            }
            ItemRegistration fallback = hadFocus || active == this ? fallbackTarget(this).orElse(null) : null;
            if (active == this) {
                active = null;
            }
            registered = false;
            items.remove(this);
            if (tabStop == this) {
                tabStop = null;
            }
            reconcile();
            notifyListeners();
            if (fallback != null) {
                fallback.focus();
            }
        }

        private void applyTabbable(boolean value) {
            if (tabbable != null && tabbable == value) {
                return;
            }
            tabbable = value;
            item.tabbableChanged(value);
        }

        @Override
        public String toString() {
            return "ItemRegistration[" + value + (isTabStop() ? ", tabStop" : "") + (isActive() ? ", active" : "")
                    + "]";
        }
    }
}
