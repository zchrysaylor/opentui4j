package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** How an image fills its node. */
public enum ImageFit {
    /** Scale to fit inside, keeping the aspect ratio. */
    CONTAIN(OpenTuiConstants.OT_IMAGE_FIT),
    /** Scale to cover the node, keeping the aspect ratio and cropping. */
    COVER(OpenTuiConstants.OT_IMAGE_COVER),
    /** Stretch to the node. */
    FILL(OpenTuiConstants.OT_IMAGE_FILL);

    private final int raw;

    ImageFit(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
