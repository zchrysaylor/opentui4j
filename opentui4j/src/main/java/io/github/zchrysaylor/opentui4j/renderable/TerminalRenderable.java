package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.EmbeddedTerminal;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalCursor;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalViewport;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * A terminal emulator screen: program output written with {@link #write(byte[])} is interpreted by a native
 * {@link EmbeddedTerminal} (colors, cursor movement, scrollback) and composed into a {@link Buffer} the renderable shows.
 * With {@link #autoResize(boolean)}, on by default, the emulated screen follows the renderable's laid-out size; the wheel
 * scrolls the scrollback.
 *
 * <p>Connecting a process is the application's part: feed its output to {@link #write}, and send
 * {@link #drainResponses()} and encoded input back to it.
 */
public class TerminalRenderable extends Renderable<TerminalRenderable> {
    private final EmbeddedTerminal terminal;
    private final Buffer buffer;
    private boolean autoResize = true;
    private Color background = Color.TRANSPARENT;

    public TerminalRenderable(App app) {
        this(app, 80, 24);
    }

    public TerminalRenderable(App app, int cols, int rows) {
        super(app, NodeKind.CUSTOM);
        int c = Math.max(1, cols);
        int r = Math.max(1, rows);
        terminal = EmbeddedTerminal.create(app.context(), c, r, 10_000_000);
        Buffer created;
        try {
            created = Buffer.withAlpha(app.context(), c, r, app.widthMethod());
        } catch (RuntimeException error) {
            terminal.close();
            throw error;
        }
        buffer = created;
        width(c);
        height(r);
        addHooks(Hooks.RESIZE);
        node().setSurface(buffer);
        compose();
    }

    /** The emulator. Call {@link #refresh()} after changing it directly. */
    public EmbeddedTerminal terminal() {
        return terminal;
    }

    public Buffer buffer() {
        return buffer;
    }

    /** Recomposes the emulated screen into the buffer. */
    public TerminalRenderable refresh() {
        compose();
        return this;
    }

    private void compose() {
        buffer.clear(background);
        terminal.compose(buffer, 0, 0);
        requestRender();
    }

    /** Feeds program output. */
    public TerminalRenderable write(byte[] bytes) {
        terminal.write(Objects.requireNonNull(bytes, "bytes"));
        compose();
        return this;
    }

    public TerminalRenderable write(String text) {
        return write(text.getBytes(StandardCharsets.UTF_8));
    }

    /** The replies the program's queries produced, to send back to the program. */
    public byte[] drainResponses() {
        return terminal.drainResponses();
    }

    /** Resizes the emulated screen and the widget to {@code cols} by {@code rows}. */
    public TerminalRenderable resizeTerminal(int cols, int rows) {
        int c = Math.max(1, cols);
        int r = Math.max(1, rows);
        terminal.resize(c, r);
        FrameBufferRenderable.resizeIfNeeded(buffer, c, r);
        width(c);
        height(r);
        compose();
        return this;
    }

    public int cols() {
        return buffer.width();
    }

    public int rows() {
        return buffer.height();
    }

    /** Whether the emulated screen follows the widget's laid-out size. */
    public TerminalRenderable autoResize(boolean autoResize) {
        this.autoResize = autoResize;
        return this;
    }

    /** The color behind cells the program leaves at its default background; transparent by default. */
    public TerminalRenderable background(Color color) {
        background = Objects.requireNonNull(color, "color");
        compose();
        return this;
    }

    /** Scrolls toward older output. */
    public TerminalRenderable scrollUp(int rows) {
        terminal.scroll(-Math.max(0, rows));
        compose();
        return this;
    }

    /** Scrolls toward the live screen. */
    public TerminalRenderable scrollDown(int rows) {
        terminal.scroll(Math.max(0, rows));
        compose();
        return this;
    }

    public TerminalRenderable scrollToBottom() {
        terminal.scrollToBottom();
        compose();
        return this;
    }

    public TerminalCursor cursor() {
        return terminal.cursor();
    }

    public TerminalViewport viewport() {
        return terminal.viewport();
    }

    /** Encodes a paste the way the program asked for, such as bracketed paste. */
    public byte[] encodePaste(String text) {
        return terminal.encodePaste(text.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected void handleResize(Cx cx, int width, int height) {
        if (autoResize && width > 0 && height > 0 && FrameBufferRenderable.resizeIfNeeded(buffer, width, height)) {
            terminal.resize(width, height);
            compose();
        }
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        int dy = event.scrollDeltaY();
        if (dy == 0) {
            return false;
        }
        TerminalViewport before = terminal.viewport();
        terminal.scroll(dy * ScrollBoxRenderable.WHEEL_ROWS);
        compose();
        return !terminal.viewport().equals(before);
    }

    @Override
    protected void onDestroy() {
        node().setSurface(null);
        buffer.close();
        terminal.close();
    }
}
