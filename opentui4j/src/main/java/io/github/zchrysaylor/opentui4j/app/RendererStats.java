package io.github.zchrysaylor.opentui4j.app;

import io.github.zchrysaylor.opentui4j.nativeapi.FrameStats;
import java.util.List;

/**
 * Frame timing from {@link App#getStats()}. The frame times are empty, and their average, minimum, and maximum 0, unless
 * the app gathers stats ({@link App#setGatherStats(boolean)}).
 *
 * @param fps frames painted per second, over the last full second
 * @param frameCount frames painted since the app started or {@link App#resetStats()}
 * @param frameTimes milliseconds each recent frame took, oldest first, at most {@link AppOptions#maxStatSamples()}
 * @param nativeStats the native renderer's own statistics
 */
public record RendererStats(int fps, long frameCount, List<Double> frameTimes, double averageFrameTimeMs,
        double minFrameTimeMs, double maxFrameTimeMs, FrameStats nativeStats) {
    public RendererStats {
        frameTimes = List.copyOf(frameTimes);
    }

    static RendererStats of(int fps, long frameCount, List<Double> frameTimes, FrameStats nativeStats) {
        var summary = frameTimes.stream().mapToDouble(Double::doubleValue).summaryStatistics();
        boolean any = summary.getCount() > 0;
        return new RendererStats(fps, frameCount, frameTimes, summary.getAverage(), any ? summary.getMin() : 0,
                any ? summary.getMax() : 0, nativeStats);
    }
}
