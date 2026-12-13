package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.nativeapi.Buffer;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Attributes;
import io.opentui.style.BorderStyle;
import io.opentui.style.Color;
import io.opentui.style.Sides;
import io.opentui.style.Style;

/**
 * A widget showing an offscreen native {@link Buffer} of cells that the app draws into directly. The buffer follows
 * the widget's laid-out size.
 */
public class FrameBuffer extends Widget<FrameBuffer> {
    private final Buffer buffer;

    public FrameBuffer(App app, int width, int height) {
        this(app, width, height, false);
    }

    /** With {@code alpha}, the buffer's translucent cells blend over what is below. */
    public FrameBuffer(App app, int width, int height, boolean alpha) {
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

    /** The buffer the widget shows. */
    public Buffer buffer() {
        return buffer;
    }

    public int bufferWidth() {
        return buffer.width();
    }

    public int bufferHeight() {
        return buffer.height();
    }

    /** Resizes the widget and its buffer. */
    public FrameBuffer resize(int width, int height) {
        int cellsX = Math.max(1, width);
        int cellsY = Math.max(1, height);
        if (buffer.width() != cellsX || buffer.height() != cellsY) {
            buffer.resize(cellsX, cellsY);
        }
        width(width);
        height(height);
        return this;
    }

    public FrameBuffer clear(Color background) {
        buffer.clear(background);
        requestRender();
        return this;
    }

    public FrameBuffer setCell(int x, int y, int codePoint, Color fg, Color bg, Attributes attributes) {
        buffer.setCell(x, y, codePoint, fg, bg, attributes == null ? Attributes.NONE : attributes);
        requestRender();
        return this;
    }

    public FrameBuffer setCell(int x, int y, int codePoint, Color fg, Color bg) {
        return setCell(x, y, codePoint, fg, bg, Attributes.NONE);
    }

    public FrameBuffer fillRect(int x, int y, int width, int height, Color background) {
        buffer.fillRect(x, y, width, height, background);
        requestRender();
        return this;
    }

    public FrameBuffer drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        buffer.drawText(text, x, y, fg, bg, attributes == null ? Attributes.NONE : attributes);
        requestRender();
        return this;
    }

    public FrameBuffer drawText(String text, int x, int y, Style style) {
        buffer.drawText(text, x, y, style);
        requestRender();
        return this;
    }

    public FrameBuffer drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill) {
        buffer.drawBox(x, y, width, height, sides, style, borderColor, background, fill, "", io.opentui.style.Alignment.LEFT);
        requestRender();
        return this;
    }

    @Override
    protected void handleResize(Cx cx, int width, int height) {
        if (width > 0 && height > 0 && (buffer.width() != width || buffer.height() != height)) {
            buffer.resize(width, height);
        }
    }

    @Override
    protected void onDestroy() {
        node().setSurface(null);
        buffer.close();
    }
}
