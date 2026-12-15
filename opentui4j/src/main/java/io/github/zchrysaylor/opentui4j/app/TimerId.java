package io.github.zchrysaylor.opentui4j.app;

import java.util.concurrent.atomic.AtomicLong;

/** Identifies a timer, for {@link App#cancelTimer(TimerId)}. Unique within the process. */
public record TimerId(long value) {
    private static final AtomicLong NEXT = new AtomicLong(1);

    /** A new, never used id. */
    public static TimerId next() {
        return new TimerId(NEXT.getAndIncrement());
    }
}
