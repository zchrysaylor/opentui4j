package io.opentui.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * An ordered list of event handlers with ids. Emitting runs them in order, on a snapshot so a handler may add or
 * remove handlers, and stops once a handler calls {@link Cx#stopPropagation()}.
 *
 * @param <T> the event type
 */
public final class Handlers<T> {
    private record Entry<T>(HandlerId id, BiConsumer<Cx, T> handler) {}

    private final List<Entry<T>> entries = new ArrayList<>();

    /** Appends a handler. */
    public HandlerId add(BiConsumer<Cx, T> handler) {
        Objects.requireNonNull(handler, "handler");
        HandlerId id = HandlerId.next();
        entries.add(new Entry<>(id, handler));
        return id;
    }

    /** Inserts a handler before the others. */
    public HandlerId prepend(BiConsumer<Cx, T> handler) {
        Objects.requireNonNull(handler, "handler");
        HandlerId id = HandlerId.next();
        entries.addFirst(new Entry<>(id, handler));
        return id;
    }

    public boolean remove(HandlerId id) {
        return entries.removeIf(entry -> entry.id().equals(id));
    }

    public void clear() {
        entries.clear();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }

    /** Runs the handlers in order until one stops propagation. */
    public void emit(Cx cx, T event) {
        if (entries.isEmpty() || cx.isStopped()) {
            return;
        }
        for (Entry<T> entry : List.copyOf(entries)) {
            if (!entries.contains(entry)) {
                continue;
            }
            entry.handler().accept(cx, event);
            if (cx.isStopped()) {
                return;
            }
        }
    }
}
