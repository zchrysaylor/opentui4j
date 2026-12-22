package io.github.zchrysaylor.opentui4j.app;

/** Runs at a subscriber's rate on the app's shared animation clock; see {@link App#onAnimationTick}. */
@FunctionalInterface
public interface AnimationTickCallback {
    /**
     * @param deltaMs milliseconds since this subscriber's previous tick, or since it subscribed
     * @param ticks how many ticks this call covers: 1 unless the loop stalled
     * @param timeMs the app clock in milliseconds
     */
    void onTick(Cx cx, double deltaMs, int ticks, double timeMs);
}
