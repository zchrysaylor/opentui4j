package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * A video node's playback state.
 *
 * @param currentTimeUs the media clock in microseconds
 * @param framePtsUs the shown frame's timestamp in microseconds
 * @param flags {@code OT_VIDEO_*} state bits
 * @param qualityTier 0 decodes at full size; each higher tier decodes smaller to keep up
 */
public record VideoState(long currentTimeUs, long framePtsUs, int flags, int qualityTier) {
    public boolean isPlaying() {
        return has(OpenTuiConstants.OT_VIDEO_PLAYING);
    }

    public boolean isEnded() {
        return has(OpenTuiConstants.OT_VIDEO_ENDED);
    }

    /** Playing, but waiting for queued audio. */
    public boolean isBuffering() {
        return has(OpenTuiConstants.OT_VIDEO_BUFFERING);
    }

    /** Whether audio output drives the media clock; otherwise playback follows the wall clock. */
    public boolean hasAudioClock() {
        return has(OpenTuiConstants.OT_VIDEO_AUDIO);
    }

    public boolean hasFrame() {
        return has(OpenTuiConstants.OT_VIDEO_HAS_FRAME);
    }

    /** Whether playback failed; {@link Node#videoError()} has the detail. */
    public boolean hasError() {
        return has(OpenTuiConstants.OT_VIDEO_ERROR);
    }

    public double currentTimeSeconds() {
        return currentTimeUs / 1e6;
    }

    private boolean has(int flag) {
        return (flags & flag) != 0;
    }
}
