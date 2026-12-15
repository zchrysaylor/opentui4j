package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

public enum SessionState {
    OPEN,
    CLOSING,
    CLOSED,
    FAILED,
    CANCELLED;

    static SessionState fromRaw(int raw) {
        return switch (raw) {
            case OpenTuiConstants.OT_SESSION_OPEN -> OPEN;
            case OpenTuiConstants.OT_SESSION_CLOSING -> CLOSING;
            case OpenTuiConstants.OT_SESSION_CLOSED_STATE -> CLOSED;
            case OpenTuiConstants.OT_SESSION_CANCELLED_STATE -> CANCELLED;
            default -> FAILED;
        };
    }
}
