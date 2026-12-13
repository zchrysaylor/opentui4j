package io.opentui.nativeapi;

/** Which clipboard a clipboard operation addresses. */
public enum ClipboardSelection {
    CLIPBOARD,
    /** The X11/Wayland primary selection. */
    PRIMARY;

    int raw() {
        return ordinal();
    }
}
