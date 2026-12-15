package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * Output queue limits for a {@link Session}. Native code allocates every chunk when the Session is created.
 *
 * @param chunkSize bytes per queue chunk
 * @param spanCapacity queued plus copied-but-uncompleted spans
 * @param maxBytes total chunk storage, a multiple of {@code chunkSize}
 * @param controlCapacity bytes reserved for terminal control packets; terminal setup needs at least
 *     {@link OpenTuiConstants#OT_SESSION_CONTROL_PACKET_BYTES}
 */
public record SessionOptions(int chunkSize, int spanCapacity, long maxBytes, int controlCapacity) {
    /** Limits for an interactive terminal: 4 MiB in 64 KiB chunks, one reserved for control packets. */
    public static final SessionOptions DEFAULT =
            new SessionOptions(64 * 1024, 64, 4L * 1024 * 1024, OpenTuiConstants.OT_SESSION_CONTROL_PACKET_BYTES);
}
