package io.opentui.nativeapi;

import io.opentui.sys.OpenTuiConstants;

/** Whether the renderer may trust the local terminal environment. */
public enum RemoteMode {
    /** Detect remote sessions, such as SSH, and take only forwarded hints for them. */
    AUTO(OpenTuiConstants.OT_SESSION_REMOTE_AUTO),
    LOCAL(OpenTuiConstants.OT_SESSION_REMOTE_LOCAL),
    REMOTE(OpenTuiConstants.OT_SESSION_REMOTE_REMOTE);

    private final int raw;

    RemoteMode(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
