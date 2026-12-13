package io.opentui.split;

import io.opentui.OpenTuiException;
import io.opentui.app.App;
import io.opentui.app.AppOptions;
import io.opentui.layout.FlexDirection;
import io.opentui.nativeapi.Buffer;
import io.opentui.nativeapi.Draft;
import io.opentui.nativeapi.RemoteMode;
import io.opentui.nativeapi.Session;
import io.opentui.nativeapi.SessionOptions;
import io.opentui.nativeapi.WidthMethod;
import io.opentui.style.Color;
import io.opentui.theme.Theme;
import io.opentui.widget.View;
import io.opentui.widget.Widget;
import java.util.Map;
import java.util.Objects;

/**
 * Paints widgets offscreen into {@link SplitSnapshot}s for a {@link SplitFooter}, as Core's {@code writeToScrollback}.
 *
 * <p>It owns a detached app on its own Session in the parent app's Context: build widgets with {@link #app()}, then
 * render them with {@link #snapshot(Widget, int)}. The detached Session takes the parent's detected terminal state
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

    /** A writer for {@code parent}'s scrollback. Widgets start with the parent's theme, on a transparent background. */
    public static Scrollback create(App parent) {
        return new Scrollback(parent.session(), parent.theme());
    }

    /** A writer for the scrollback of a Session driven without an {@link App}, such as a Host's. */
    public static Scrollback forSession(Session parent, Theme theme) {
        return new Scrollback(parent, Objects.requireNonNull(theme, "theme"));
    }

    /** The detached app to build snapshot widgets with. */
    public App app() {
        ensureOpen();
        return app;
    }

    /** Renders {@code widget} at the parent renderer's width, as tall as its content. */
    public SplitSnapshot snapshot(Widget<?> widget) {
        return snapshot(widget, 0);
    }

    /**
     * Renders {@code widget}, which must belong to {@link #app()}, into a snapshot {@code width} cells wide (zero or
     * less: the parent renderer's width) and as tall as its content. Full rows, on a new line, ending with a newline.
     */
    public SplitSnapshot snapshot(Widget<?> widget, int width) {
        return snapshot(widget, width, 0, true, true);
    }

    /**
     * Renders {@code widget} into a snapshot. {@code width} or {@code height} zero or less take the parent renderer's
     * width and the content's height.
     */
    public SplitSnapshot snapshot(Widget<?> widget, int width, int height, boolean startOnNewLine,
            boolean trailingNewline) {
        ensureOpen();
        Objects.requireNonNull(widget, "widget");
        if (widget.app() != app) {
            throw OpenTuiException.usage("scrollback widgets must be built with Scrollback.app()");
        }
        int columns = width > 0 ? width : Math.max(1, parent.rendererState().width());
        View holder = new View(app).absolute().left(0).top(0).width(columns).flexDirection(FlexDirection.COLUMN);
        app.root().add(holder);
        try {
            holder.add(widget);
            Buffer buffer = render(holder, columns, height);
            return new SplitSnapshot(buffer, columns, startOnNewLine, trailingNewline);
        } finally {
            holder.remove(widget);
            holder.destroy();
        }
    }

    /** Paints {@code holder} until its height settles, or at a fixed height, and copies it into a parent buffer. */
    private Buffer render(View holder, int width, int fixedHeight) {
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
