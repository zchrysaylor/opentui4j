package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageDrawOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageFit;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageProtocol;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageResource;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * An image over a native image node: a decoded {@link ImageResource} drawn with the terminal's best protocol (Kitty,
 * Sixel, or half blocks) and scaled to the renderable by {@link #fit(ImageFit)}. Images this renderable decodes with
 * {@link #loadBytes(byte[])} or {@link #loadFile(Path)} are its own and closed with it; one passed to
 * {@link #image(ImageResource)} stays the caller's.
 */
public class ImageRenderable extends Renderable<ImageRenderable> {
    private ImageResource image;
    private boolean owned;
    private ImageDrawOptions options = ImageDrawOptions.DEFAULT;

    public ImageRenderable(App app) {
        super(app, NodeKind.IMAGE);
    }

    private void apply() {
        node().setImage(image, options);
        requestRender();
    }

    private void replace(ImageResource next, boolean own) {
        ImageResource previous = image;
        boolean previousOwned = owned;
        image = next;
        owned = own;
        apply();
        if (previous != null && previousOwned && previous != next) {
            previous.close();
        }
    }

    /** Shows an image the caller keeps owning, or none with {@code null}. */
    public ImageRenderable image(ImageResource image) {
        replace(image, false);
        return this;
    }

    public ImageResource image() {
        return image;
    }

    /** Decodes PNG, JPEG, WebP, or GIF bytes and shows them. */
    public ImageRenderable loadBytes(byte[] encoded) {
        replace(ImageResource.decode(app().context(), Objects.requireNonNull(encoded, "encoded")), true);
        return this;
    }

    /** Wraps straight-alpha RGBA8 pixels, {@code width * height * 4} bytes, and shows them. */
    public ImageRenderable loadRgba(int width, int height, byte[] pixels) {
        replace(ImageResource.fromRgba(app().context(), width, height, pixels), true);
        return this;
    }

    public ImageRenderable loadFile(Path path) {
        try {
            return loadBytes(Files.readAllBytes(path));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** Shows nothing, closing an image this widget decoded. */
    public ImageRenderable clear() {
        replace(null, false);
        return this;
    }

    public ImageRenderable fit(ImageFit fit) {
        options = new ImageDrawOptions(Objects.requireNonNull(fit, "fit"), options.protocol());
        apply();
        return this;
    }

    public ImageFit fit() {
        return options.fit();
    }

    public ImageRenderable protocol(ImageProtocol protocol) {
        options = new ImageDrawOptions(options.fit(), Objects.requireNonNull(protocol, "protocol"));
        apply();
        return this;
    }

    public ImageProtocol protocol() {
        return options.protocol();
    }

    /** The image's pixel size, or {@code null} without an image. */
    public ImageInfo imageInfo() {
        return image == null ? null : image.info();
    }

    @Override
    protected void onDestroy() {
        if (!node().isClosed()) {
            node().setImage(null, options);
        }
        if (image != null && owned) {
            image.close();
        }
        image = null;
    }
}
