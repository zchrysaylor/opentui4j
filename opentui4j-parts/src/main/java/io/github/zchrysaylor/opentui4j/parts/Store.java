package io.github.zchrysaylor.opentui4j.parts;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A framework-neutral observable holder of one immutable state record: the base of every primitive's {@code *Store}.
 *
 * <p>{@link #update(Object)} publishes a new snapshot only when it differs ({@link Object#equals}) from the current
 * one. Listeners run in subscription order; a listener added or removed while notifying takes effect from the next
 * notification.
 *
 * @param <S> the state record type
 */
public abstract class Store<S> {
    private S state;
    private final List<Consumer<? super S>> listeners = new ArrayList<>();

    protected Store(S initial) {
        this.state = Objects.requireNonNull(initial, "initial");
    }

    /** The current immutable snapshot. */
    public final S state() {
        return state;
    }

    /** Subscribes to state changes; the returned action unsubscribes and is idempotent. */
    public final Runnable subscribe(Consumer<? super S> listener) {
        Objects.requireNonNull(listener, "listener");
        // Wrap so the same listener may subscribe twice and each handle removes only its own entry.
        Consumer<? super S> entry = listener::accept;
        listeners.add(entry);
        return () -> listeners.remove(entry);
    }

    /** Publishes {@code next} if it differs from the current state; returns whether it did. */
    protected final boolean update(S next) {
        Objects.requireNonNull(next, "next");
        if (next.equals(state)) {
            return false;
        }
        state = next;
        notifyListeners();
        return true;
    }

    /** Notifies listeners with the current state although it did not change. */
    protected final void touch() {
        notifyListeners();
    }

    private void notifyListeners() {
        S snapshot = state;
        for (Consumer<? super S> listener : List.copyOf(listeners)) {
            if (listeners.contains(listener)) {
                listener.accept(snapshot);
            }
        }
    }

    /** Drops every listener. */
    protected final void clearListeners() {
        listeners.clear();
    }
}
