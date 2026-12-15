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
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.util.Map;
import java.util.Objects;

/**
 * Paints renderables offscreen into {@link SplitSnapshot}s for a {@link SplitFooter}, as Core's {@code writeToScrollback}.
 *
 * <p>It owns a detached app on its own Session in the parent app's Context: build renderables with {@link #app()}, then
 * render them with {@link #snapshot(Renderable, int)}. The detached Session takes the parent's detected terminal state
 * before each paint, so text measures as it does in the footer. Its background is transparent. Like everything in a
 * Context, use it on the UI thread; {@link #close()} releases the detached app and Session.
 */
public final class Scrollback implements AutoCloseable {
    /** Measuring passes before a snapshot keeps the last height, as in Core. */
    private static final int HEIGHT_PASSES = 4;

    private final Session parent;
    private final Session session;
    private final App app;
    private boolean closed;

    private Scrollback(Session parent, Theme theme) {
        this.parent = Objects.requireNonNull(parent, "parent");
        Session detached = Session.create(parent.context(), new SessionOptions(4096, 4, 8192, 0));
        try {
            detached.attachRenderer(Math.max(1, parent.rendererState().width()), 1, RemoteMode.REMOTE, Map.of());
            detached.syncDetached(parent);
            this.app = App.detached(detached, AppOptions.DEFAULT.withTheme(theme.withBackground(Color.TRANSPARENT)));
        } catch (RuntimeException error) {
            detached.close();
            throw error;
        }
        this.session = detached;
    }

    /** A writer for {@code parent}'s scrollback. Renderables start with the parent's theme, on a transparent background. */
    public static Scrollback create(App parent) {
        return new Scrollback(parent.session(), parent.theme());
    }

    /** A writer for the scrollback of a Session driven without an {@link App}, such as a Host's. */
    public static Scrollback forSession(Session parent, Theme theme) {
        return new Scrollback(parent, Objects.requireNonNull(theme, "theme"));
    }

    /** The detached app to build snapshot renderables with. */
    public App app() {
        ensureOpen();
        return app;
    }

    /** Renders {@code renderable} at the parent renderer's width, as tall as its content. */
    public SplitSnapshot snapshot(Renderable<?> renderable) {
        return snapshot(renderable, 0);
    }

    /**
     * Renders {@code renderable}, which must belong to {@link #app()}, into a snapshot {@code width} cells wide (zero or
     * less: the parent renderer's width) and as tall as its content. Full rows, on a new line, ending with a newline.
     */
    public SplitSnapshot snapshot(Renderable<?> renderable, int width) {
        return snapshot(renderable, width, 0, true, true);
    }

    /**
     * Renders {@code renderable} into a snapshot. {@code width} or {@code height} zero or less take the parent renderer's
     * width and the content's height.
     */
    public SplitSnapshot snapshot(Renderable<?> renderable, int width, int height, boolean startOnNewLine,
            boolean trailingNewline) {
        ensureOpen();
        Objects.requireNonNull(renderable, "renderable");
        if (renderable.app() != app) {
            throw OpenTuiException.usage("scrollback renderables must be built with Scrollback.app()");
        }
        Renderable<?> previousParent = renderable.parent();
        int previousIndex = previousParent == null ? -1 : previousParent.children().indexOf(renderable);
        int columns = width > 0 ? width : Math.max(1, parent.rendererState().width());
        BoxRenderable holder = new BoxRenderable(app).absolute().left(0).top(0).width(columns)
                .flexDirection(FlexDirection.COLUMN);
        app.root().add(holder);
        try {
            holder.add(renderable);
            Buffer buffer = render(holder, columns, height);
            return new SplitSnapshot(buffer, columns, startOnNewLine, trailingNewline);
        } finally {
            holder.remove(renderable);
            if (previousParent != null && !previousParent.isDestroyed()) {
                int index = Math.clamp(previousIndex, 0, previousParent.children().size());
                previousParent.insert(index, renderable);
            }
            holder.destroy();
        }
    }

    /** Paints {@code holder} until its height settles, or at a fixed height, and copies it into a parent buffer. */
    private Buffer render(BoxRenderable holder, int width, int fixedHeight) {
        session.syncDetached(parent);
        // Read before painting: the draft keeps the Session busy until it is closed.
        WidthMethod widthMethod = app.widthMethod();
        int rows = Math.max(1, fixedHeight);
        Draft draft = null;
        for (int pass = 0; ; pass++) {
            session.resize(width, rows);
            draft = app.paint(true);
            int measured = Math.max(1, (int) Math.max(0f, holder.layout().height()));
            if (fixedHeight > 0 || pass == HEIGHT_PASSES || measured == rows) {
                break;
            }
            draft.close();
            rows = measured;
        }
        try (Draft painted = draft) {
            Buffer buffer = Buffer.create(parent.context(), width, rows, widthMethod);
            try {
                painted.copyToBuffer(buffer);
            } catch (RuntimeException error) {
                buffer.close();
                throw error;
            }
            return buffer;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw OpenTuiException.usage("Scrollback is closed");
        }
    }

    public boolean isClosed() {
        return closed;
    }

    /** Closes the detached app and its Session; the parent's Context stays open. Idempotent. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        app.close();
    }
}
