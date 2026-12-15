package io.github.zchrysaylor.opentui4j.app;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Consumer;

/**
 * A thread-safe handle to an {@link App}: background threads (HTTP, database, CLI workers) post work that runs on the
 * app's single event loop thread, where renderables may be changed safely. Posting wakes the loop.
 *
 * <p>The queue is bounded ({@link #PROXY_CAPACITY} by default), so a runaway producer cannot exhaust memory while the
 * loop is busy: a post to a full queue is rejected and returns {@code false}, and the caller decides whether to retry,
 * coalesce, or drop.
 */
public final class AppProxy {
    /** How many posted actions wait at most. */
    public static final int PROXY_CAPACITY = 1024;

    private final Object lock = new Object();
    private final ArrayBlockingQueue<Consumer<Cx>> queue;
    private volatile Runnable waker;
    private volatile boolean closed;

    AppProxy() {
        this(PROXY_CAPACITY);
    }

    AppProxy(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("proxy capacity must be positive");
        }
        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    /**
     * Runs {@code action} on the event loop. Returns {@code false}, dropping it, once the app has closed or while the
     * queue is full.
     */
    public boolean post(Runnable action) {
        Objects.requireNonNull(action, "action");
        return post(cx -> action.run());
    }

    /**
     * Runs {@code action} with an event context on the event loop. Returns {@code false}, dropping it, once the app has
     * closed or while the queue is full. Only an accepted post wakes the loop.
     */
    public boolean post(Consumer<Cx> action) {
        Objects.requireNonNull(action, "action");
        Runnable wake;
        synchronized (lock) {
            if (closed || !queue.offer(action)) {
                return false;
            }
            wake = waker;
        }
        if (wake != null) {
            wake.run();
        }
        return true;
    }

    /** Whether the app has closed, so posts are dropped. */
    public boolean isClosed() {
        return closed;
    }

    /** Whether work is waiting. */
    public boolean hasPending() {
        return !queue.isEmpty();
    }

    /** How many posted actions can wait at once. */
    public int capacity() {
        return queue.size() + queue.remainingCapacity();
    }

    /** How many posted actions wait now. */
    public int pendingCount() {
        return queue.size();
    }

    void setWaker(Runnable waker) {
        synchronized (lock) {
            this.waker = closed ? null : waker;
        }
    }

    Consumer<Cx> poll() {
        synchronized (lock) {
            return queue.poll();
        }
    }

    void close() {
        synchronized (lock) {
            closed = true;
            waker = null;
            queue.clear();
        }
    }
}
