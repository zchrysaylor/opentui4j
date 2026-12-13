package io.opentui.nativeapi;

import io.opentui.sys.OpenTuiConstants;

public enum SessionState {
    OPEN,
    CLOSING,
    CLOSED,
    FAILED,
    CANCELLED;

    static SessionState fromRaw(int raw) {
        if (raw == OpenTuiConstants.OT_SESSION_OPEN) return OPEN;
        if (raw == OpenTuiConstants.OT_SESSION_CLOSING) return CLOSING;
        if (raw == OpenTuiConstants.OT_SESSION_CLOSED_STATE) return CLOSED;
        if (raw == OpenTuiConstants.OT_SESSION_CANCELLED_STATE) return CANCELLED;
        return FAILED;
    }
}
