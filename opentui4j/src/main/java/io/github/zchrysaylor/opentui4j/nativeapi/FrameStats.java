package io.github.zchrysaylor.opentui4j.nativeapi;

import java.util.OptionalDouble;

/** Renderer timing statistics, in milliseconds. */
public record FrameStats(double lastFrameTime, double averageFrameTime, OptionalDouble renderTime,
        OptionalDouble stdoutWriteTime, long frameCount, int cellsUpdated, int averageCellsUpdated) {}
