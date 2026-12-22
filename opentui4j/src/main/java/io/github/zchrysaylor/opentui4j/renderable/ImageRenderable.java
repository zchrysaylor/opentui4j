package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageCrop;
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
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * An image over a native image node: a decoded {@link ImageResource} drawn with the terminal's best protocol (Kitty,
 * Sixel, or half blocks) and scaled to the renderable by {@link #fit(ImageFit)}. Images this renderable decodes with
 * the {@code load} methods are its own and closed with it; one passed to {@link #image(ImageResource)} stays the
 * caller's.
 *
 * <p>{@link #loadFile} and {@link #loadBytes} load now and throw when they fail. {@link #loadFileAsync} and
 * {@link #loadBytesAsync} show the image later, keeping the current one until then, and report a failure to
 * {@link #onError}. Any newer source or {@link #clear()} cancels a load still on its way.
 */
public class ImageRenderable extends Renderable<ImageRenderable> {
    private ImageResource image;
    private boolean owned;
    private ImageDrawOptions options = ImageDrawOptions.DEFAULT;
    private ImageCrop crop;
    private Consumer<ImageResource> onLoad;
    private Consumer<Throwable> onError;
    private Throwable loadError;
    /** Counts sources, so that a load only delivers while its source is the latest. */
    private long sources;
    private CompletableFuture<byte[]> pending;

    public ImageRenderable(App app) {
        super(app, NodeKind.IMAGE);
    }

    private void apply() {
        node().setImage(image, options);
        requestRender();
    }

    /** Makes any load on its way stale. */
    private void newSource() {
        sources++;
        loadError = null;
        CompletableFuture<byte[]> superseded = pending;
        pending = null;
        if (superseded != null) {
            superseded.cancel(false);
        }
    }

    private void replace(ImageResource next, boolean own) {
        if (isDestroyed()) {
            if (own) {
                next.close();
            }
            throw new IllegalStateException("renderable is destroyed");
        }
        ImageResource previous = image;
        boolean previousOwned = owned;
        try {
            node().setImage(next, options);
        } catch (RuntimeException error) {
            if (own) {
                next.close();
            }
            throw error;
        }
        image = next;
        owned = own;
        requestRender();
        if (previous != null && previousOwned && previous != next) {
            previous.close();
        }
        if (next == null) {
            return;
        }
        if (crop != null) {
            try {
                checkCrop(crop);
            } catch (IllegalArgumentException outside) {
                report(outside);
            }
        }
        if (onLoad != null && image == next) {
            onLoad.accept(next);
        }
    }

    /** Shows an image the caller keeps owning, or none with {@code null}. */
    public ImageRenderable image(ImageResource image) {
        newSource();
        replace(image, false);
        return this;
    }

    public ImageResource image() {
        return image;
    }

    /** Alias for {@link #image(ImageResource)}. */
    public ImageRenderable source(ImageResource image) {
        return image(image);
    }

    /** Alias for {@link #loadFile(Path)}. */
    public ImageRenderable source(Path path) {
        return loadFile(path);
    }

    /** Alias for {@link #loadBytes(byte[])}. */
    public ImageRenderable source(byte[] encoded) {
        return loadBytes(encoded);
    }

    /** Decodes PNG, JPEG, WebP, or GIF bytes and shows them. */
    public ImageRenderable loadBytes(byte[] encoded) {
        Objects.requireNonNull(encoded, "encoded");
        newSource();
        replace(ImageResource.decode(app().context(), encoded), true);
        return this;
    }

    /** Wraps straight-alpha RGBA8 pixels, {@code width * height * 4} bytes, and shows them. */
    public ImageRenderable loadRgba(int width, int height, byte[] pixels) {
        Objects.requireNonNull(pixels, "pixels");
        newSource();
        replace(ImageResource.fromRgba(app().context(), width, height, pixels), true);
        return this;
    }

    public ImageRenderable loadFile(Path path) {
        Objects.requireNonNull(path, "path");
        return loadBytes(read(path));
    }

    private static byte[] read(Path path) {
        try {
            return Files.readAllBytes(path);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** Reads a file on a background thread, then decodes and shows it on the app's loop. */
    public ImageRenderable loadFileAsync(Path path) {
        Objects.requireNonNull(path, "path");
        return loadAsync(() -> read(path));
    }

    /**
     * Decodes and shows encoded bytes in a later turn of the app's loop. Native images belong to the loop's thread, so
     * decoding runs there. The bytes must not change until then.
     */
    public ImageRenderable loadBytesAsync(byte[] encoded) {
        Objects.requireNonNull(encoded, "encoded");
        return loadAsync(() -> encoded);
    }

    private ImageRenderable loadAsync(Supplier<byte[]> source) {
        if (isDestroyed()) {
            throw new IllegalStateException("renderable is destroyed");
        }
        newSource();
        long id = sources;
        pending = app().spawn(source, (cx, encoded) -> {
            if (!finishLoad(id)) {
                return;
            }
            try {
                ImageResource decoded = ImageResource.decode(app().context(), encoded);
                replace(decoded, true);
            } catch (RuntimeException error) {
                failLoad(error);
            }
        }, (cx, error) -> {
            if (finishLoad(id)) {
                failLoad(error);
            }
        });
        return this;
    }

    /** Ends load {@code id}; returns whether its source is still wanted. */
    private boolean finishLoad(long id) {
        if (id != sources || isDestroyed()) {
            return false;
        }
        pending = null;
        return true;
    }

    private void failLoad(Throwable error) {
        loadError = error;
        report(error);
        if (crop != null && image != null && !isDestroyed()) {
            try {
                checkCrop(crop);
            } catch (IllegalArgumentException outside) {
                crop = null;
                node().setCrop(null);
                requestRender();
                report(outside);
            }
        }
    }

    private void report(Throwable error) {
        if (onError != null) {
            onError.accept(error);
        }
    }

    /** Whether an asynchronous load is on its way. */
    public boolean isLoading() {
        return pending != null;
    }

    /** Why the latest asynchronous load failed, or {@code null}. */
    public Throwable loadError() {
        return loadError;
    }

    /** Runs {@code handler} after each image is shown, or stops with {@code null}. Replaces the previous handler. */
    public ImageRenderable onLoad(Consumer<ImageResource> handler) {
        onLoad = handler;
        return this;
    }

    /**
     * Runs {@code handler} when an asynchronous load fails, or when a new image does not contain the {@link #crop()}; or
     * stops with {@code null}. Replaces the previous handler.
     */
    public ImageRenderable onError(Consumer<Throwable> handler) {
        onError = handler;
        return this;
    }

    /** Shows nothing, closing an image this widget decoded. */
    public ImageRenderable clear() {
        return image(null);
    }

    public ImageRenderable fit(ImageFit fit) {
        options = new ImageDrawOptions(Objects.requireNonNull(fit, "fit"), options.protocol());
        apply();
        return this;
    }

    public ImageFit fit() {
        return options.fit();
    }

    /**
     * Shows only a region of the image, in source pixels, or all of it with {@code null}. The fit applies to the region.
     * The crop stays when the image changes; an image that does not contain it shows whole.
     *
     * @throws IllegalArgumentException if the region lies outside the loaded image; a loading one checks it later
     */
    public ImageRenderable crop(ImageCrop crop) {
        if (crop != null && image != null && !isLoading()) {
            checkCrop(crop);
        }
        node().setCrop(crop);
        this.crop = crop;
        requestRender();
        return this;
    }

    public ImageRenderable crop(int left, int top, int width, int height) {
        return crop(new ImageCrop(left, top, width, height));
    }

    /** The shown region, or {@code null} for the whole image. */
    public ImageCrop crop() {
        return crop;
    }

    private void checkCrop(ImageCrop crop) {
        ImageInfo info = image.info();
        crop.checkBounds(info.width(), info.height());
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
        newSource();
        onLoad = null;
        onError = null;
        ImageResource current = image;
        boolean currentOwned = owned;
        image = null;
        owned = false;
        try {
            if (!node().isClosed()) {
                node().setImage(null, options);
            }
        } finally {
            if (current != null && currentOwned) {
                current.close();
            }
        }
    }
}
