package io.github.zchrysaylor.opentui4j.app;

import java.util.concurrent.atomic.AtomicLong;

/** Identifies a registered event handler, for {@link App#removeHandler(HandlerId)}. Unique within the process. */
public record HandlerId(long value) {
    private static final AtomicLong NEXT = new AtomicLong(1);

    /** A new, never used id. */
    public static HandlerId next() {
        return new HandlerId(NEXT.getAndIncrement());
    }
}
