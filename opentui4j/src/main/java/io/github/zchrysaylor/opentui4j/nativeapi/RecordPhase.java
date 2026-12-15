package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** A paint phase of one slot. Native code plays them around the node's own drawing, before its children. */
public enum RecordPhase {
    /** Before the node's native body. */
    BEFORE(OpenTuiConstants.OT_SCENE_RECORD_PHASE_BEFORE),
    /** Replaces the node's native body. */
    BODY(OpenTuiConstants.OT_SCENE_RECORD_PHASE_SELF),
    /** After the body and native cursor maintenance. */
    AFTER(OpenTuiConstants.OT_SCENE_RECORD_PHASE_AFTER);

    private final int raw;

    RecordPhase(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
