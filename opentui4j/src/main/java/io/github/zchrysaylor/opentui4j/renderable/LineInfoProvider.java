package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.HandlerId;
import java.util.Arrays;
import java.util.Objects;

/** A renderable that shows lines of text and reports their layout, such as for a line number gutter beside it. */
public interface LineInfoProvider {

    LineInfo lineInfo();

    /**
     * The logical lines of at most {@code lineCount} visual lines from {@code startLine}. Providers with many lines
     * should override this to read only that range.
     */
    default int[] getLineSources(int startLine, int lineCount) {
        int[] sources = lineInfo().lineSources();
        int from = Math.clamp(startLine, 0, sources.length);
        int to = Math.clamp((long) startLine + Math.max(0, lineCount), from, sources.length);
        return Arrays.copyOfRange(sources, from, to);
    }

    /** The number of logical lines. */
    int lineCount();

    /** The number of visual lines, after wrapping. */
    int virtualLineCount();

    /** The first visible visual line. */
    int scrollY();

    /**
     * Runs {@code listener} when the line layout, line count, or scroll offset changes. A provider that does not override
     * this never calls it, so its observers must read {@link #lineInfo()} each frame.
     */
    default HandlerId addLineInfoChangeListener(Runnable listener) {
        Objects.requireNonNull(listener, "listener");
        return HandlerId.next();
    }

    /** Removes a listener. Returns whether there was one. */
    default boolean removeLineInfoChangeListener(HandlerId id) {
        return false;
    }
}
