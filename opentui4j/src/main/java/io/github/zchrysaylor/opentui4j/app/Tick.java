package io.github.zchrysaylor.opentui4j.app;

/**
 * One frame's timing for {@link App#onTick} handlers.
 *
 * @param frame the frame number, from 1
 * @param deltaMs milliseconds since the previous tick, 0 for the first
 * @param elapsedMs milliseconds since the first tick
 */
public record Tick(long frame, double deltaMs, double elapsedMs) {}
