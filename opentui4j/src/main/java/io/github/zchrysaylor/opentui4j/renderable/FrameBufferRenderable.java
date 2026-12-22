package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Style;
import java.util.Objects;

/**
 * A renderable showing an offscreen native {@link Buffer} of cells that the app draws into directly. The buffer follows
 * the renderable's laid-out size.
 */
public class FrameBufferRenderable extends Renderable<FrameBufferRenderable> {
    private final Buffer buffer;

    public FrameBufferRenderable(App app, int width, int height) {
        this(app, width, height, false);
    }

    /** With {@code alpha}, the buffer's translucent cells blend over what is below. */
    public FrameBufferRenderable(App app, int width, int height, boolean alpha) {
        super(app, NodeKind.CUSTOM);
        int cellsX = Math.max(1, width);
        int cellsY = Math.max(1, height);
        buffer = alpha
                ? Buffer.withAlpha(app.context(), cellsX, cellsY, app.widthMethod())
                : Buffer.create(app.context(), cellsX, cellsY, app.widthMethod());
        width(width);
        height(height);
        addHooks(Hooks.RESIZE);
        node().setSurface(buffer);
    }

    /** The buffer the renderable shows. */
    public Buffer buffer() {
        return buffer;
    }

    public int bufferWidth() {
        return buffer.width();
    }

    public int bufferHeight() {
        return buffer.height();
    }

    /** Resizes the renderable and its buffer. */
    public FrameBufferRenderable resize(int width, int height) {
        resizeIfNeeded(buffer, Math.max(1, width), Math.max(1, height));
        width(width);
        height(height);
        return this;
    }

    public FrameBufferRenderable clear(Color background) {
        buffer.clear(background);
        return rendered();
    }

    public FrameBufferRenderable setCell(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes) {
        buffer.setCell(x, y, codePoint, fg, bg, Objects.requireNonNullElse(attributes, Attributes.NONE));
        return rendered();
    }

    public FrameBufferRenderable setCell(int x, int y, int codePoint, Color fg, Color bg) {
        return setCell(x, y, codePoint, fg, bg, Attributes.NONE);
    }

    public FrameBufferRenderable fillRect(int x, int y, int width, int height, Color background) {
        buffer.fillRect(x, y, width, height, background);
        return rendered();
    }

    public FrameBufferRenderable drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        buffer.drawText(text, x, y, fg, bg, Objects.requireNonNullElse(attributes, Attributes.NONE));
        return rendered();
    }

    public FrameBufferRenderable drawText(String text, int x, int y, Style style) {
        buffer.drawText(text, x, y, style);
        return rendered();
    }

    public FrameBufferRenderable drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill) {
        buffer.drawBox(x, y, width, height, sides, style, borderColor, background, fill, "", Alignment.LEFT);
        return rendered();
    }

    @Override
    protected void handleResize(Cx cx, int width, int height) {
        if (width > 0 && height > 0) {
            resizeIfNeeded(buffer, width, height);
        }
    }

    /** Resizes {@code buffer} to {@code width} by {@code height} unless it has that size; returns whether it did. */
    static boolean resizeIfNeeded(Buffer buffer, int width, int height) {
        if (buffer.width() == width && buffer.height() == height) {
            return false;
        }
        buffer.resize(width, height);
        return true;
    }

    @Override
    boolean ownsNativeSurface() {
        return true;
    }

    @Override
    protected void onDestroy() {
        if (!node().isClosed()) {
            node().setSurface(null);
        }
        buffer.close();
    }
}
