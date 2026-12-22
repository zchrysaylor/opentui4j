package io.github.zchrysaylor.opentui4j.split;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.layout.FlexDirection;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import java.util.Map;

/**
 * A live offscreen tree whose rendered rows go to a {@link SplitFooter}'s scrollback a slice at a time, as Core's
 * {@code ScrollbackSurface}. It suits content that grows, such as a streamed reply: change the tree, {@link #render()}
 * it, and commit the rows that are final. Use {@link Scrollback} for blocks written once.
 *
 * <pre>{@code
 * try (ScrollbackSurface surface = footer.createScrollbackSurface()) {
 *     surface.root().add(new TextRenderable(surface.app(), "one\ntwo"));
 *     surface.render();
 *     surface.commitRows(0, surface.height());
 * }
 * }</pre>
 *
 * <p>It owns a detached app on its own Session in the footer's Context: build renderables with {@link #app()} and add them
 * to {@link #root()}. The background is transparent. Use it on the UI thread. Closing it keeps the rows it committed.
 */
public final class ScrollbackSurface implements AutoCloseable {
    /** Measuring passes before a render keeps the last height, as in Core. */
    private static final int HEIGHT_PASSES = 4;

    /** What a render depends on: rows rendered under another geometry cannot be committed. */
    private record Geometry(TerminalSize terminal, WidthMethod widthMethod) {}

    private final SplitFooter footer;
    private final Session session;
    private final App app;
    private final BoxRenderable root;
    private boolean startOnNewLine;
    /** The rows of the last render, or {@code null} before the first and after a failed one. */
    private Buffer rendered;
    private Geometry geometry;
    private int width;
    private int height = 1;
    private boolean destroyed;

    ScrollbackSurface(SplitFooter footer, boolean startOnNewLine) {
        this.footer = footer;
        this.startOnNewLine = startOnNewLine;
        this.width = Math.max(1, footer.terminalSize().width());
        Session detached = Session.create(footer.session().context(), new SessionOptions(4096, 4, 8192, 0));
        try {
            detached.attachRenderer(width, 1, RemoteMode.REMOTE, Map.of());
            detached.syncDetached(footer.session());
            this.app = App.detached(detached, AppOptions.DEFAULT.withBackgroundColor(Color.TRANSPARENT));
        } catch (RuntimeException error) {
            detached.close();
            throw error;
        }
        this.session = detached;
        try {
            this.root = new BoxRenderable(app).absolute().left(0).top(0).width(width)
                    .flexDirection(FlexDirection.COLUMN);
            app.root().add(root);
        } catch (RuntimeException error) {
            app.close();
            throw error;
        }
    }

    /** The detached app to build this surface's renderables with. */
    public App app() {
        ensureOpen();
        return app;
    }

    /** The column that holds the surface's content, as wide as the terminal and as tall as its children. */
    public BoxRenderable root() {
        ensureOpen();
        return root;
    }

    /** The columns of the last render, or the terminal's before the first. */
    public int width() {
        return width;
    }

    /** The rows of the last render: the content's height, at least 1. */
    public int height() {
        return height;
    }

    /** Whether the surface was closed. */
    public boolean isDestroyed() {
        return destroyed;
    }

    /** Lays the content out at the terminal's width and paints all its rows for {@link #commitRows(int, int)}. */
    public void render() {
        ensureOpen();
        discardRendered();
        session.syncDetached(footer.session());
        // Read before painting: the draft keeps the Session busy until it is closed.
        Geometry current = currentGeometry();
        WidthMethod widthMethod = current.widthMethod();
        int columns = Math.max(1, current.terminal().width());
        root.width(columns);
        int rows = height;
        Draft draft = null;
        try {
            for (int pass = 0; ; pass++) {
                session.resize(columns, rows);
                draft = app.paint(true);
                int measured = Math.max(1, (int) Math.ceil(Math.max(0f, root.layout().height())));
                if (pass == HEIGHT_PASSES || measured == rows) {
                    break;
                }
                draft.close();
                draft = null;
                rows = measured;
            }
            Buffer buffer = Buffer.create(session.context(), columns, rows, widthMethod);
            try {
                draft.copyToBuffer(buffer);
            } catch (RuntimeException error) {
                buffer.close();
                throw error;
            }
            rendered = buffer;
        } finally {
            if (draft != null) {
                draft.close();
            }
        }
        geometry = current;
        width = columns;
        height = rows;
    }

    /** {@link #commitRows(int, int, boolean)} ending with a newline. */
    public void commitRows(int startRow, int endRowExclusive) {
        commitRows(startRow, endRowExclusive, true);
    }

    /**
     * Queues rows of the last {@link #render()} on the footer, which writes them above itself in the next frame. Rows may
     * be committed again or skipped; an empty range does nothing. Without {@code trailingNewline} the next write
     * continues the last row.
     *
     * @throws IndexOutOfBoundsException if the range is not within the rendered rows
     * @throws OpenTuiException if nothing was rendered, or the terminal changed size since
     */
    public void commitRows(int startRow, int endRowExclusive, boolean trailingNewline) {
        ensureOpen();
        if (rendered == null) {
            throw OpenTuiException.usage("commitRows needs render() first");
        }
        if (!currentGeometry().equals(geometry)) {
            throw OpenTuiException.usage("commitRows needs render() again after the terminal's geometry changed");
        }
        if (startRow < 0 || endRowExclusive < startRow || endRowExclusive > height) {
            throw new IndexOutOfBoundsException(
                    "rows " + startRow + " to " + endRowExclusive + " are not within the " + height + " rendered");
        }
        if (startRow == endRowExclusive) {
            return;
        }
        Buffer rows = Buffer.create(session.context(), width, endRowExclusive - startRow, geometry.widthMethod());
        try {
            rows.compose(rendered, 0, -startRow);
            footer.write(new SplitSnapshot(rows, width, startOnNewLine, trailingNewline));
        } catch (RuntimeException error) {
            rows.close();
            throw error;
        }
        // Later commits continue the surface's own rows.
        startOnNewLine = false;
    }

    private Geometry currentGeometry() {
        return new Geometry(footer.terminalSize(), footer.widthMethod());
    }

    private void discardRendered() {
        if (rendered != null) {
            rendered.close();
            rendered = null;
        }
    }

    private void ensureOpen() {
        if (destroyed) {
            throw OpenTuiException.usage("ScrollbackSurface is destroyed");
        }
    }

    /** Closes the detached app and its Session; the footer's Context stays open. Idempotent. */
    @Override
    public void close() {
        if (destroyed) {
            return;
        }
        destroyed = true;
        footer.surfaceClosed(this);
        try {
            discardRendered();
        } finally {
            app.close();
        }
    }

    /** Alias for {@link #close()}, matching {@code @opentui/core}. */
    public void destroy() {
        close();
    }
}
