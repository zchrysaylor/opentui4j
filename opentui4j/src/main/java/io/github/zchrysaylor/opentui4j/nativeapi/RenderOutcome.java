package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** The result of submitting a frame. Every outcome consumes the draft. */
public enum RenderOutcome {
    /** Accepted, and presentation is already complete. */
    PRESENTED,
    /** Accepted; presentation completes when its output is delivered. */
    PENDING,
    /** Output pressure: nothing was accepted. Paint again after queued output drains. */
    SKIPPED,
    /** The frame did not fit the empty queue, or encoding failed. Nothing was accepted. */
    FAILED;

    static RenderOutcome fromRaw(int raw) {
        return switch (raw) {
            case OpenTuiConstants.OT_RENDER_PRESENTED -> PRESENTED;
            case OpenTuiConstants.OT_RENDER_PENDING -> PENDING;
            case OpenTuiConstants.OT_RENDER_SKIPPED -> SKIPPED;
            case OpenTuiConstants.OT_RENDER_FAILED -> FAILED;
            default -> throw OpenTuiException.usage("native renderer returned an unknown render outcome " + raw);
        };
    }

    /** Whether native code accepted the frame's output. */
    public boolean accepted() {
        return this == PRESENTED || this == PENDING;
    }
}
