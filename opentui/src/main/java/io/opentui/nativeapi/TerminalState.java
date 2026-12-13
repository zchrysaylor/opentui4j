package io.opentui.nativeapi;

import io.opentui.sys.OpenTuiConstants;

public enum TerminalState {
    UNINITIALIZED,
    SETTING_UP,
    ACTIVE,
    SUSPENDING,
    SUSPENDED,
    RESUMING,
    CLOSING,
    RESTORED,
    FAILED,
    CANCELLED;

    static TerminalState fromRaw(int raw) {
        if (raw == OpenTuiConstants.OT_TERMINAL_UNINITIALIZED) return UNINITIALIZED;
        if (raw == OpenTuiConstants.OT_TERMINAL_SETTING_UP) return SETTING_UP;
        if (raw == OpenTuiConstants.OT_TERMINAL_ACTIVE) return ACTIVE;
        if (raw == OpenTuiConstants.OT_TERMINAL_SUSPENDING) return SUSPENDING;
        if (raw == OpenTuiConstants.OT_TERMINAL_SUSPENDED) return SUSPENDED;
        if (raw == OpenTuiConstants.OT_TERMINAL_RESUMING) return RESUMING;
        if (raw == OpenTuiConstants.OT_TERMINAL_CLOSING) return CLOSING;
        if (raw == OpenTuiConstants.OT_TERMINAL_RESTORED) return RESTORED;
        if (raw == OpenTuiConstants.OT_TERMINAL_CANCELLED) return CANCELLED;
        return FAILED;
    }
}
