package io.github.zchrysaylor.opentui4j.split;

/**
 * The commands of {@link io.github.zchrysaylor.opentui4j.nativeapi.Session#splitControl(int, int...)} ({@code ot_split_control}), each
 * returning a row offset.
 */
public final class SplitControl {
    /** Forgets the scrollback and starts again {@code seedRows} down, pinned at an offset; returns the render offset. */
    public static final int RESET = 0;
    /** Settles scrollback bookkeeping against a footer pinned at an offset; returns the render offset. */
    public static final int SYNC = 1;
    /** The output offset that matches a surface offset. */
    public static final int OUTPUT_OFFSET = 2;
    /** Moves the surface; returns zero. */
    public static final int RENDER_OFFSET = 3;
    /**
     * Defers a footer move to the next split frame: mode, source top, source height, target top, target height,
     * scroll rows. Until then, ordinary frames, setup, and resume are busy.
     */
    public static final int TRANSITION = 4;
    /** Drops a deferred transition. */
    public static final int CLEAR_TRANSITION = 5;

    /** Transition mode: scroll the viewport up by the transition's scroll rows. */
    public static final int MODE_VIEWPORT_SCROLL = 1;
    /** Transition mode: clear the rows the old surface covered and the new one does not. */
    public static final int MODE_CLEAR_STALE_ROWS = 2;

    private SplitControl() {}
}
