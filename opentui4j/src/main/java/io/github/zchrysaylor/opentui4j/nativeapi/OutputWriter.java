package io.github.zchrysaylor.opentui4j.nativeapi;

import java.io.IOException;

/**
 * Receives queued Session output for {@link Session#drainOutput(OutputWriter, int)}. The bytes are only valid during
 * the call. Return how many bytes were delivered; returning 0 signals backpressure. An exception stops the
 * transport and is rethrown from {@code drainOutput} once native code has returned.
 */
@FunctionalInterface
public interface OutputWriter {
    int write(byte[] bytes, int offset, int length) throws IOException;
}
