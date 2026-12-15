package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** A mouse pointer shape, named after the CSS cursor values. Any {@code OT_MOUSE_POINTER_*} value is allowed. */
public record MousePointer(int raw) {
    public static final MousePointer AUTO = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_AUTO);
    public static final MousePointer DEFAULT = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_DEFAULT);
    public static final MousePointer NONE = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_NONE);
    public static final MousePointer POINTER = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_POINTER);
    public static final MousePointer TEXT = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_TEXT);
    public static final MousePointer CROSSHAIR = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_CROSSHAIR);
    public static final MousePointer MOVE = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_MOVE);
    public static final MousePointer WAIT = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_WAIT);
    public static final MousePointer PROGRESS = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_PROGRESS);
    public static final MousePointer HELP = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_HELP);
    public static final MousePointer NOT_ALLOWED = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_NOT_ALLOWED);
    public static final MousePointer GRAB = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_GRAB);
    public static final MousePointer GRABBING = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_GRABBING);
    public static final MousePointer EW_RESIZE = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_EW_RESIZE);
    public static final MousePointer NS_RESIZE = new MousePointer(OpenTuiConstants.OT_MOUSE_POINTER_NS_RESIZE);
}
