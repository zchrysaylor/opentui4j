package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Renderer dimensions and presentation counters.
 *
 * @param frameCount completed presentations, not queued frames
 * @param imageUploadsPending presented images whose upload a later frame still sends
 * @param droppedFrames frames whose output exceeded the write limit
 * @param droppedFrameBytes the size of the last dropped frame, or 0
 */
public record RendererState(int width, int height, long frameCount, boolean framePending, int imageUploadsPending,
        int droppedFrames, int droppedFrameBytes) {}
