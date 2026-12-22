package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * An opened video's metadata.
 *
 * @param durationUs the length in microseconds, or 0 when unknown
 * @param fpsNum the source frame rate's numerator, or 0 when unknown
 * @param hasAudio whether the file has an audio track, even when it was opened without audio
 */
public record VideoInfo(long durationUs, int width, int height, int fpsNum, int fpsDen, boolean hasAudio) {
    /** The source frame rate, or 0 when unknown. */
    public double fps() {
        return fpsNum == 0 || fpsDen == 0 ? 0 : (double) Integer.toUnsignedLong(fpsNum) / Integer.toUnsignedLong(fpsDen);
    }

    /** The length in seconds, or 0 when unknown. */
    public double durationSeconds() {
        return durationUs / 1e6;
    }
}
