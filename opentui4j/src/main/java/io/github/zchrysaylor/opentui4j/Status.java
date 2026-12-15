package io.github.zchrysaylor.opentui4j;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * A native {@code ot_status} code. {@link #UNKNOWN} stands for any code this binding does not name, such as one from
 * a newer native library; {@link OpenTuiException#rawCode()} keeps the actual value.
 */
public enum Status {
    OK(OpenTuiConstants.OT_OK, "ok"),
    INVALID_ARGUMENT(OpenTuiConstants.OT_INVALID_ARGUMENT, "invalid argument"),
    UNSUPPORTED_VERSION(OpenTuiConstants.OT_UNSUPPORTED_VERSION, "unsupported ABI version"),
    OUT_OF_MEMORY(OpenTuiConstants.OT_OUT_OF_MEMORY, "out of memory"),
    WRONG_THREAD(OpenTuiConstants.OT_WRONG_THREAD, "called from a thread that does not own the context"),
    INTERNAL_ERROR(OpenTuiConstants.OT_INTERNAL_ERROR, "internal error"),
    CONTEXT_BUSY(OpenTuiConstants.OT_CONTEXT_BUSY, "context busy"),
    WRONG_CONTEXT(OpenTuiConstants.OT_WRONG_CONTEXT, "handle belongs to another context"),
    WRONG_KIND(OpenTuiConstants.OT_WRONG_KIND, "handle names another kind of resource"),
    STALE_HANDLE(OpenTuiConstants.OT_STALE_HANDLE, "stale handle"),
    WRONG_SESSION(OpenTuiConstants.OT_WRONG_SESSION, "handle belongs to another session"),
    OUTPUT_BACKPRESSURE(OpenTuiConstants.OT_OUTPUT_BACKPRESSURE, "output queue full"),
    SESSION_CLOSED(OpenTuiConstants.OT_SESSION_CLOSED, "session closed"),
    OUTPUT_BUSY(OpenTuiConstants.OT_OUTPUT_BUSY, "output busy"),
    STALE_OUTPUT(OpenTuiConstants.OT_STALE_OUTPUT, "stale output ticket"),
    OUTPUT_FAILED(OpenTuiConstants.OT_OUTPUT_FAILED, "output transport failed"),
    OBJECT_LIMIT(OpenTuiConstants.OT_OBJECT_LIMIT, "object limit reached"),
    RENDERER_ATTACHED(OpenTuiConstants.OT_RENDERER_ATTACHED, "renderer already attached"),
    RENDERER_NOT_ATTACHED(OpenTuiConstants.OT_RENDERER_NOT_ATTACHED, "renderer not attached"),
    INVALID_PHASE(OpenTuiConstants.OT_INVALID_PHASE, "invalid terminal phase"),
    CONTROL_PACKET_LIMIT(OpenTuiConstants.OT_CONTROL_PACKET_LIMIT, "control packet limit reached"),
    LEASE_LIMIT(OpenTuiConstants.OT_LEASE_LIMIT, "lease limit reached"),
    LEASE_BYTES_LIMIT(OpenTuiConstants.OT_LEASE_BYTES_LIMIT, "leased storage limit reached"),
    STALE_LEASE(OpenTuiConstants.OT_STALE_LEASE, "stale lease"),
    UNSUPPORTED_RESOURCE(OpenTuiConstants.OT_UNSUPPORTED_RESOURCE, "unsupported resource"),
    STALE_FRAME(OpenTuiConstants.OT_STALE_FRAME, "stale frame"),
    LAYOUT_LIMIT(OpenTuiConstants.OT_LAYOUT_LIMIT, "layout limit reached"),
    FRAME_BUSY(OpenTuiConstants.OT_FRAME_BUSY, "frame busy"),
    FRAME_REQUEST_LIMIT(OpenTuiConstants.OT_FRAME_REQUEST_LIMIT, "frame request limit reached"),
    IMAGE_UNSUPPORTED_FORMAT(OpenTuiConstants.OT_IMAGE_UNSUPPORTED_FORMAT, "unsupported image format"),
    IMAGE_UNSUPPORTED_COLOR_SPACE(OpenTuiConstants.OT_IMAGE_UNSUPPORTED_COLOR_SPACE, "unsupported image color space"),
    IMAGE_MALFORMED_DATA(OpenTuiConstants.OT_IMAGE_MALFORMED_DATA, "malformed image data"),
    IMAGE_DIMENSION_LIMIT(OpenTuiConstants.OT_IMAGE_DIMENSION_LIMIT, "image dimensions exceed the limit"),
    IMAGE_MEMORY_LIMIT(OpenTuiConstants.OT_IMAGE_MEMORY_LIMIT, "image memory limit reached"),
    IMAGE_OUTPUT_TOO_SMALL(OpenTuiConstants.OT_IMAGE_OUTPUT_TOO_SMALL, "image output buffer too small"),
    IMAGE_UNSUPPORTED_FEATURE(OpenTuiConstants.OT_IMAGE_UNSUPPORTED_FEATURE, "unsupported image feature"),
    IMAGE_BUSY(OpenTuiConstants.OT_IMAGE_BUSY, "image busy"),
    VIDEO_FAILED(OpenTuiConstants.OT_VIDEO_FAILED, "video failed"),
    AUDIO_DECODE_FAILED(OpenTuiConstants.OT_AUDIO_DECODE_FAILED, "audio decoding failed"),
    AUDIO_DEVICE_FAILED(OpenTuiConstants.OT_AUDIO_DEVICE_FAILED, "audio device failed"),
    /** A code this binding does not name. Its {@link #code()} is {@link Integer#MIN_VALUE}. */
    UNKNOWN(Integer.MIN_VALUE, "unknown status");

    private static final Status[] VALUES = values();

    private final int code;
    private final String description;

    Status(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /** The native {@code ot_status} value, or {@link Integer#MIN_VALUE} for {@link #UNKNOWN}. */
    public int code() {
        return code;
    }

    /** A short human-readable description, matching the Rust binding's. */
    public String description() {
        return description;
    }

    public boolean isOk() {
        return this == OK;
    }

    /** The status named by {@code code}, or {@link #UNKNOWN}. */
    public static Status fromCode(int code) {
        for (Status status : VALUES) {
            if (status.code == code) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
