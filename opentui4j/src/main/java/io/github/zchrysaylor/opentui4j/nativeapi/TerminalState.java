package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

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
        return switch (raw) {
            case OpenTuiConstants.OT_TERMINAL_UNINITIALIZED -> UNINITIALIZED;
            case OpenTuiConstants.OT_TERMINAL_SETTING_UP -> SETTING_UP;
            case OpenTuiConstants.OT_TERMINAL_ACTIVE -> ACTIVE;
            case OpenTuiConstants.OT_TERMINAL_SUSPENDING -> SUSPENDING;
            case OpenTuiConstants.OT_TERMINAL_SUSPENDED -> SUSPENDED;
            case OpenTuiConstants.OT_TERMINAL_RESUMING -> RESUMING;
            case OpenTuiConstants.OT_TERMINAL_CLOSING -> CLOSING;
            case OpenTuiConstants.OT_TERMINAL_RESTORED -> RESTORED;
            case OpenTuiConstants.OT_TERMINAL_CANCELLED -> CANCELLED;
            default -> FAILED;
        };
    }
}
