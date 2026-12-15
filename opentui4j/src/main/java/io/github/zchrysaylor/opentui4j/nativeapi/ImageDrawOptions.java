package io.github.zchrysaylor.opentui4j.nativeapi;

import java.util.Objects;

/** How an image node shows its image. */
public record ImageDrawOptions(ImageFit fit, ImageProtocol protocol) {
    public static final ImageDrawOptions DEFAULT = new ImageDrawOptions(ImageFit.CONTAIN, ImageProtocol.AUTO);

    public ImageDrawOptions {
        fit = Objects.requireNonNullElse(fit, ImageFit.CONTAIN);
        protocol = Objects.requireNonNullElse(protocol, ImageProtocol.AUTO);
    }
}
