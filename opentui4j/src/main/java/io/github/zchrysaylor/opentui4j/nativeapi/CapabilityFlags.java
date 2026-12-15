package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Terminal features detected from the environment and capability replies. */
public record CapabilityFlags(int bits) {
    public static final CapabilityFlags KITTY_KEYBOARD = new CapabilityFlags(OpenTuiConstants.OT_CAP_KITTY_KEYBOARD);
    public static final CapabilityFlags KITTY_GRAPHICS = new CapabilityFlags(OpenTuiConstants.OT_CAP_KITTY_GRAPHICS);
    public static final CapabilityFlags RGB = new CapabilityFlags(OpenTuiConstants.OT_CAP_RGB);
    public static final CapabilityFlags ANSI256 = new CapabilityFlags(OpenTuiConstants.OT_CAP_ANSI256);
    public static final CapabilityFlags SGR_PIXELS = new CapabilityFlags(OpenTuiConstants.OT_CAP_SGR_PIXELS);
    public static final CapabilityFlags COLOR_SCHEME_UPDATES =
            new CapabilityFlags(OpenTuiConstants.OT_CAP_COLOR_SCHEME_UPDATES);
    public static final CapabilityFlags EXPLICIT_WIDTH = new CapabilityFlags(OpenTuiConstants.OT_CAP_EXPLICIT_WIDTH);
    public static final CapabilityFlags SCALED_TEXT = new CapabilityFlags(OpenTuiConstants.OT_CAP_SCALED_TEXT);
    public static final CapabilityFlags SIXEL = new CapabilityFlags(OpenTuiConstants.OT_CAP_SIXEL);
    public static final CapabilityFlags FOCUS_TRACKING = new CapabilityFlags(OpenTuiConstants.OT_CAP_FOCUS_TRACKING);
    public static final CapabilityFlags SYNC = new CapabilityFlags(OpenTuiConstants.OT_CAP_SYNC);
    public static final CapabilityFlags BRACKETED_PASTE = new CapabilityFlags(OpenTuiConstants.OT_CAP_BRACKETED_PASTE);
    public static final CapabilityFlags HYPERLINKS = new CapabilityFlags(OpenTuiConstants.OT_CAP_HYPERLINKS);
    public static final CapabilityFlags OSC52 = new CapabilityFlags(OpenTuiConstants.OT_CAP_OSC52);
    public static final CapabilityFlags NOTIFICATIONS = new CapabilityFlags(OpenTuiConstants.OT_CAP_NOTIFICATIONS);
    public static final CapabilityFlags EXPLICIT_CURSOR_POSITIONING =
            new CapabilityFlags(OpenTuiConstants.OT_CAP_EXPLICIT_CURSOR_POSITIONING);
    public static final CapabilityFlags REMOTE = new CapabilityFlags(OpenTuiConstants.OT_CAP_REMOTE);
    public static final CapabilityFlags PROGRAM_STATUS = new CapabilityFlags(OpenTuiConstants.OT_CAP_PROGRAM_STATUS);

    public boolean contains(CapabilityFlags other) {
        return (bits & other.bits) == other.bits;
    }
}
