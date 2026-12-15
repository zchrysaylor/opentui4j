package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** How a terminal shows an image. */
public enum ImageProtocol {
    /** The best protocol the terminal supports. */
    AUTO(OpenTuiConstants.OT_IMAGE_PROTOCOL_AUTO),
    KITTY(OpenTuiConstants.OT_IMAGE_PROTOCOL_KITTY),
    SIXEL(OpenTuiConstants.OT_IMAGE_PROTOCOL_SIXEL),
    /** Unicode half blocks: works everywhere at low resolution. */
    BLOCKS(OpenTuiConstants.OT_IMAGE_PROTOCOL_BLOCKS);

    private final int raw;

    ImageProtocol(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    static ImageProtocol fromRaw(int raw) {
        for (ImageProtocol protocol : values()) {
            if (protocol.raw == raw) {
                return protocol;
            }
        }
        return AUTO;
    }
}
