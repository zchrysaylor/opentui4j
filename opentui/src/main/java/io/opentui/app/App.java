package io.opentui.app;

import io.opentui.host.Host;
import io.opentui.input.Event;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.input.MouseEventKind;
import io.opentui.layout.Rect;
import io.opentui.nativeapi.CapabilityFlags;
import io.opentui.nativeapi.Capture;
import io.opentui.nativeapi.ClipboardOutcome;
import io.opentui.nativeapi.ClipboardSelection;
import io.opentui.nativeapi.ClipboardService;
import io.opentui.nativeapi.Context;
import io.opentui.nativeapi.Draft;
import io.opentui.nativeapi.FrameOptions;
import io.opentui.nativeapi.HostRequest;
import io.opentui.nativeapi.OutputTicket;
import io.opentui.nativeapi.PaintSlot;
import io.opentui.nativeapi.PumpResult;
import io.opentui.nativeapi.RemoteMode;
import io.opentui.nativeapi.RenderOutcome;
import io.opentui.nativeapi.SelectionColors;
import io.opentui.nativeapi.SelectionUnit;
import io.opentui.nativeapi.Session;
import io.opentui.nativeapi.WidthMethod;
import io.opentui.post.ColorMatrix;
import io.opentui.post.Filter;
import io.opentui.split.SplitFooter;
import io.opentui.term.StderrCapture;
import io.opentui.term.Terminal;
import io.opentui.term.TerminalSize;
import io.opentui.theme.Theme;
import io.opentui.theme.ThemeMode;
import io.opentui.widget.Painter;
import io.opentui.widget.View;
import io.opentui.widget.Widget;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * An OpenTUI application: a native Session with a retained widget tree under {@link #root()}, focus, hover, and
 * pointer capture, event dispatch, timers, ticks, post-processing filters, and the event loop.
 *
 * <p>{@link #create(AppOptions)} makes an app for the process's terminal, which {@link #run()} takes over.
 * {@link #headless(int, int, AppOptions)} makes one without a terminal, driven by {@link #dispatch(Event)} and
 * {@link #renderCapture()}, with a manual clock that {@link #advanceTime(Duration)} moves: tests run the same engine.
 *
 * <p>An app and its widgets belong to the thread that created it. Other threads use {@link #proxy()}.
 */
public final class App implements AutoCloseable {

    /** Called when the screen changes size. */
    @FunctionalInterface
    public interface ResizeHandler {
        void onResize(Cx cx, int width, int height);
    }

    private static final int TURN_WORK_MAX = 4096;
    private static final long MILLI = 1_000_000L;
    private static final long CLICK_REPEAT_NS = 500 * MILLI;
    private static final Duration COLOR_QUERY_WAIT = Duration.ofMillis(250);
    private static final Duration CLIPBOARD_TIMEOUT = Duration.ofSeconds(1);
    private static final int CLIPBOARD_READ_BYTES_MAX = 8 * 1024 * 1024;

    private record PendingClipboard(ClipboardService.Operation op, BiConsumer<Cx, ClipboardOutcome> onDone) {}

    private record FinishedClipboard(BiConsumer<Cx, ClipboardOutcome> onDone, ClipboardOutcome outcome) {}

    private static final class TextSelection {
        final Widget<?> anchor;
        final int anchorOffsetX;
        final int anchorOffsetY;
        final int anchorScreenX;
        final int anchorScreenY;
        int focusX;
        int focusY;
        final SelectionUnit unit;
        boolean dragging;
        boolean start;
        final List<Widget<?>> containers = new ArrayList<>();
        List<Widget<?>> touched = List.of();

        TextSelection(Widget<?> anchor, int anchorX, int anchorY, SelectionUnit unit, Widget<?> container) {
            this.anchor = anchor;
            Rect rect = anchor.layout();
            this.anchorOffsetX = anchorX - rect.x();
            this.anchorOffsetY = anchorY - rect.y();
            this.anchorScreenX = anchorX;
            this.anchorScreenY = anchorY;
            this.focusX = anchorX;
            this.focusY = anchorY;
            this.unit = unit;
            this.dragging = true;
            this.start = true;
            if (container != null) {
                containers.add(container);
            }
        }

        int anchorX() {
            return anchor.isDestroyed() ? anchorScreenX : anchor.layout().x() + anchorOffsetX;
        }

        int anchorY() {
            return anchor.isDestroyed() ? anchorScreenY : anchor.layout().y() + anchorOffsetY;
        }
    }

    private record SelectedPiece(int y, int x, String text) {}

    private static final class Timer {
        final TimerId id;
        final long intervalNs;
        final Consumer<Cx> callback;
        long dueNs;

        Timer(TimerId id, long dueNs, long intervalNs, Consumer<Cx> callback) {
            this.id = id;
            this.dueNs = dueNs;
            this.intervalNs = intervalNs;
            this.callback = callback;
        }
    }

    private final AppOptions options;
    private final Context context;
    private final Session session;
    private final boolean headless;
    /** Whether {@link #close()} closes the Context: not for a {@link #detached} app in another app's Context. */
    private final boolean ownsContext;
    private Host host;
    private Theme theme;
    private ThemeMode detectedThemeMode;
    private final View root;

    private final Map<Integer, Widget<?>> registry = new HashMap<>();
    private int nextNum = 1;
    private Widget<?> focused;
    private List<Widget<?>> hovered = List.of();
    private Widget<?> mouseCapture;
    private TextSelection selection;
    private long lastClickNs = Long.MIN_VALUE;
    private int lastClickX;
    private int lastClickY;
    private int lastClickWidget;
    private int lastClickCount;

    private ClipboardService clipboardService;
    private boolean clipboardUnavailable;
    private final List<PendingClipboard> clipboardOps = new ArrayList<>();
    private int activeClipboardCopies;
    private String pendingTerminalCopy;
    private String lastCopiedText;

    private final Handlers<KeyEvent> keyCapture = new Handlers<>();
    private final Handlers<KeyEvent> keyHandlers = new Handlers<>();
    private final Handlers<MouseEvent> mouseHandlers = new Handlers<>();
    private final Handlers<String> pasteHandlers = new Handlers<>();
    private final Handlers<String> selectionHandlers = new Handlers<>();
    private final Handlers<String> stderrHandlers = new Handlers<>();
    private final Handlers<int[]> resizeHandlers = new Handlers<>();
    private final Handlers<Boolean> terminalFocusHandlers = new Handlers<>();
    private final Handlers<Tick> tickHandlers = new Handlers<>();

    /** Armed timers in the order they were set, which breaks ties between equal deadlines. */
    private final List<Timer> timers = new ArrayList<>();
    private final ArrayDeque<Consumer<Cx>> deferred = new ArrayDeque<>();
    private final AppProxy proxy = new AppProxy();
    /** Runs {@link #spawn} tasks, one virtual thread each; created on first use, shut down by {@link #close()}. */
    private ExecutorService spawner;
    private final Map<Filter, Long> filters = new LinkedHashMap<>();

    private final long startNs = System.nanoTime();
    private boolean manualClock;
    private long manualNowNs;
    private long realOffsetNs;

    private int width;
    private int height;
    private boolean dirty = true;
    private boolean quit;
    private boolean suspendRequested;
    private Consumer<Cx> pendingRelease;
    private boolean closed;
    private boolean inFrame;
    private int dispatchDepth;
    private long frameNumber;
    private long tickFrame;
    private long firstTickNs = -1;
    private long lastTickNs;
    private String title;
    private Capture lastCapture;

    private App(AppOptions options, Session session, boolean headless, boolean ownsContext, ThemeMode detectedMode) {
        this.options = Objects.requireNonNull(options, "options");
        this.session = session;
        this.context = session.context();
        this.headless = headless;
        this.ownsContext = ownsContext;
        this.manualClock = headless;
        this.manualNowNs = 1;
        this.detectedThemeMode = detectedMode;
        this.theme = detectedMode == ThemeMode.LIGHT && options.lightTheme() != null
                ? options.lightTheme()
                : options.theme();
        this.title = options.title();
        syncSelectionColors();
        var renderer = session.rendererState();
        this.width = renderer.width();
        this.height = renderer.height();
        this.root = View.createRoot(this);
    }

    // ---- creation ----------------------------------------------------------------------------------------------------

    /**
     * An app for the process's terminal at its current size. {@link #run()} takes the terminal over.
     *
     * <p>When {@link AppOptions#lightTheme()} is set, briefly queries the terminal's background color (OSC 11) before
     * creating widgets so the light theme is chosen up front on light terminals.
     */
    public static App create(AppOptions options) {
        Objects.requireNonNull(options, "options");
        ThemeMode mode = options.lightTheme() != null
                ? Terminal.queryThemeMode(COLOR_QUERY_WAIT).orElse(null)
                : null;
        TerminalSize size = Terminal.querySize();
        Session session = Host.newSession(options.host(), size);
        try {
            return new App(options, session, false, true, mode);
        } catch (RuntimeException error) {
            closeSession(session);
            throw error;
        }
    }

    public static App create() {
        return create(AppOptions.DEFAULT);
    }

    /**
     * An app without a terminal, with a screen of {@code width} by {@code height} cells (zero counts as one) and a
     * manual clock starting at zero. Frames are painted with {@link #renderCapture()}; input comes from
     * {@link #dispatch(Event)}.
     */
    public static App headless(int width, int height, AppOptions options) {
        Objects.requireNonNull(options, "options");
        Context context = Context.create(options.host().context());
        Session session;
        try {
            session = Session.create(context, options.host().session());
            Map<String, String> environment = new LinkedHashMap<>();
            environment.put("TERM", "xterm-256color");
            environment.put("COLORTERM", "truecolor");
            session.attachRenderer(Math.max(1, width), Math.max(1, height), RemoteMode.REMOTE, environment);
        } catch (RuntimeException error) {
            context.close();
            throw error;
        }
        try {
            return new App(options, session, true, true, null);
        } catch (RuntimeException error) {
            closeSession(session);
            throw error;
        }
    }

    public static App headless(int width, int height) {
        return headless(width, height, AppOptions.DEFAULT);
    }

    /**
     * An app that never runs on a Session with an attached renderer in an existing Context, for painting widgets
     * offscreen, as {@link io.opentui.split.Scrollback} does. It has a manual clock. Closing it closes the Session but
     * not the Context.
     */
    public static App detached(Session session, AppOptions options) {
        Objects.requireNonNull(session, "session");
        return new App(Objects.requireNonNull(options, "options"), session, true, false, null);
    }

    private static void closeSession(Session session) {
        Context context = session.context();
        try {
            session.close();
        } finally {
            context.close();
        }
    }

    // ---- accessors ---------------------------------------------------------------------------------------------------

    public AppOptions options() {
        return options;
    }

    public Theme theme() {
        return theme;
    }

    /** Changes the theme for widgets created from now on and the frame background. */
    public void setTheme(Theme theme) {
        this.theme = Objects.requireNonNull(theme, "theme");
        syncSelectionColors();
        requestRender();
    }

    /** The terminal's detected dark/light mode, if one was observed at startup or during the run. */
    public Optional<ThemeMode> detectedThemeMode() {
        return Optional.ofNullable(detectedThemeMode);
    }

    /**
     * Applies a detected terminal color-scheme mode: when {@link AppOptions#lightTheme()} is configured and no custom
     * theme was set via {@link #setTheme(Theme)}, switches between {@link AppOptions#lightTheme()} and
     * {@link AppOptions#theme()}.
     */
    public void applyThemeMode(ThemeMode mode) {
        Objects.requireNonNull(mode, "mode");
        this.detectedThemeMode = mode;
        if (options.lightTheme() != null && (theme == options.theme() || theme == options.lightTheme())) {
            Theme next = mode == ThemeMode.LIGHT ? options.lightTheme() : options.theme();
            if (next != theme) {
                this.theme = next;
                syncSelectionColors();
                requestRender();
            }
        }
    }

    private void syncSelectionColors() {
        if (!context.isClosed()) {
            context.setSelectionColors(new SelectionColors(theme.selectionForeground(), theme.selection()));
        }
    }

    public Context context() {
        return context;
    }

    public Session session() {
        return session;
    }

    /**
     * The split footer of an app whose {@link io.opentui.host.HostOptions#splitFooter()} is set: write scrollback above
     * it, change its height, or leave it.
     */
    public Optional<SplitFooter> splitFooter() {
        return SplitFooter.of(session);
    }

    /** The terminal host while {@link #run()} runs an interactive app, else {@code null}. */
    public Host host() {
        return host;
    }

    public boolean isHeadless() {
        return headless;
    }

    /** The root container, which fills the screen. */
    public View root() {
        return root;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public TerminalSize size() {
        return new TerminalSize(width, height);
    }

    /** How the terminal measures character widths, as native code detected it. */
    public WidthMethod widthMethod() {
        try {
            WidthMethod method = session.capabilities().widthMethod();
            return method == null ? WidthMethod.UNICODE : method;
        } catch (RuntimeException error) {
            return WidthMethod.UNICODE;
        }
    }

    /** Frames painted so far. */
    public long frameNumber() {
        return frameNumber;
    }

    /** The app clock in nanoseconds: manual for headless apps until {@link #run()}, otherwise monotonic. */
    public long nowNs() {
        return manualClock ? manualNowNs : realOffsetNs + (System.nanoTime() - startNs);
    }

    /** A thread-safe handle other threads use to run work on this app's loop. */
    public AppProxy proxy() {
        return proxy;
    }

    // ---- background work ---------------------------------------------------------------------------------------------

    /**
     * Runs {@code backgroundTask} on a new virtual thread, then {@code onSuccess} with its result on this app's loop
     * thread, where widgets may change. A failure of the task completes the returned future exceptionally without a
     * loop callback. The future completes after the callback has run, with the task's result.
     *
     * <p>Results go through {@link #proxy()}: while its queue is full the virtual thread waits for room. Once the app
     * closes, the callback is dropped and the future is cancelled; closing also interrupts running tasks.
     */
    public <T> CompletableFuture<T> spawn(Supplier<T> backgroundTask, BiConsumer<Cx, T> onSuccess) {
        return spawn(backgroundTask, onSuccess, null);
    }

    /**
     * As {@link #spawn(Supplier, BiConsumer)}, and on failure runs {@code onError} with the task's exception on the
     * loop thread before the future completes exceptionally with it.
     */
    public <T> CompletableFuture<T> spawn(Supplier<T> backgroundTask, BiConsumer<Cx, T> onSuccess,
            BiConsumer<Cx, Throwable> onError) {
        Objects.requireNonNull(backgroundTask, "backgroundTask");
        Objects.requireNonNull(onSuccess, "onSuccess");
        checkOpen();
        CompletableFuture<T> future = new CompletableFuture<>();
        try {
            spawner().execute(() -> runSpawned(backgroundTask, onSuccess, onError, future));
        } catch (RejectedExecutionException closing) {
            future.cancel(false);
        }
        return future;
    }

    /** Runs {@code backgroundTask} on a new virtual thread, then {@code onDone} on the loop thread when it succeeds. */
    public CompletableFuture<Void> spawn(Runnable backgroundTask, Consumer<Cx> onDone) {
        Objects.requireNonNull(backgroundTask, "backgroundTask");
        Objects.requireNonNull(onDone, "onDone");
        return spawn(() -> {
            backgroundTask.run();
            return null;
        }, (cx, ignored) -> onDone.accept(cx));
    }

    private ExecutorService spawner() {
        if (spawner == null) {
            spawner = Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("opentui4j-spawn-", 0).factory());
        }
        return spawner;
    }

    private <T> void runSpawned(Supplier<T> task, BiConsumer<Cx, T> onSuccess, BiConsumer<Cx, Throwable> onError,
            CompletableFuture<T> future) {
        T value = null;
        Throwable failure = null;
        try {
            value = task.get();
        } catch (Throwable error) {
            failure = error;
        }
        if (proxy.isClosed()) {
            // The app closed meanwhile: there is no loop to deliver to.
            future.cancel(false);
            return;
        }
        Consumer<Cx> delivery;
        if (failure == null) {
            T result = value;
            delivery = cx -> {
                try {
                    onSuccess.accept(cx, result);
                } catch (RuntimeException | Error error) {
                    future.completeExceptionally(error);
                    throw error;
                }
                future.complete(result);
            };
        } else if (onError != null) {
            Throwable error = failure;
            delivery = cx -> {
                try {
                    onError.accept(cx, error);
                } finally {
                    future.completeExceptionally(error);
                }
            };
        } else {
            future.completeExceptionally(failure);
            return;
        }
        // A full queue is backpressure, not a reason to lose a result: wait for room until the app closes.
        long parkNs = 50_000L;
        while (!proxy.post(delivery)) {
            if (proxy.isClosed()) {
                future.cancel(false);
                return;
            }
            LockSupport.parkNanos(parkNs);
            parkNs = Math.min(parkNs * 2, 10_000_000L);
        }
    }

    public String title() {
        return title;
    }

    /** Sets the window title, now if the terminal is active, otherwise when {@link #run()} starts. */
    public void setTitle(String title) {
        this.title = title;
        if (host != null && title != null) {
            session.setTitle(title);
        }
    }

    // ---- widget registry (used by widgets) -----------------------------------------------------------------------------

    /** A new node number for a widget. Used by {@link Widget}'s constructor. */
    public int allocateNum() {
        checkOpen();
        return nextNum++;
    }

    /** Makes a widget findable by its node number for hit tests. Used by {@link Widget}'s constructor. */
    public void register(Widget<?> widget) {
        if (widget.app() != this) {
            throw new IllegalArgumentException("the widget belongs to another app");
        }
        registry.put(widget.num(), widget);
    }

    /** Forgets a destroyed widget. */
    public void unregister(Widget<?> widget) {
        registry.remove(widget.num(), widget);
        hovered = hovered.stream().filter(w -> w != widget).toList();
        if (mouseCapture == widget) {
            mouseCapture = null;
        }
        if (focused == widget) {
            focused = null;
        }
        selectionSubtreeRemoved(widget);
    }

    /** The live widget with node number {@code num}, or {@code null}. */
    public Widget<?> lookup(int num) {
        return num == 0 ? null : registry.get(num);
    }

    /** Clears focus, pointer capture, and hover that a removed or hidden subtree held. */
    public void subtreeRemoved(Widget<?> subtree) {
        if (focused != null && focused.isWithin(subtree)) {
            setFocus(null);
        }
        if (mouseCapture != null && mouseCapture.isWithin(subtree)) {
            mouseCapture = null;
        }
        hovered = hovered.stream().filter(widget -> !widget.isWithin(subtree)).toList();
        selectionSubtreeRemoved(subtree);
    }

    // ---- control -----------------------------------------------------------------------------------------------------

    /** Asks for a frame. */
    public void requestRender() {
        dirty = true;
    }

    /** Whether the app wants a frame: something changed, a tick handler is registered, or a filter animates. */
    public boolean needsRender() {
        return dirty || !tickHandlers.isEmpty() || filters.keySet().stream().anyMatch(Filter::animated);
    }

    /** Ends the event loop after the current turn. */
    public void quit() {
        quit = true;
        if (host != null) {
            host.wake();
        }
    }

    public boolean isQuitting() {
        return quit;
    }

    /**
     * Restores the terminal and stops the process group (as Ctrl+Z job control does) after the current turn, then
     * resumes the terminal once the shell continues the process with SIGCONT.
     */
    public void suspend() {
        suspendRequested = true;
        if (host != null) {
            host.wake();
        }
    }

    /** Whether a suspend request is queued for the end of the current turn. */
    public boolean isSuspending() {
        return suspendRequested;
    }

    /**
     * Restores the terminal after the current turn, runs {@code task} while another program owns it (such as an
     * external editor), and sets the terminal up again when {@code task} returns. Without a running terminal (as in
     * headless apps and tests), defers {@code task} with the terminal untouched. A second call before the first runs
     * replaces it.
     */
    public void releaseTerminal(Consumer<Cx> task) {
        Objects.requireNonNull(task, "task");
        if (host == null) {
            defer(task);
            return;
        }
        pendingRelease = task;
        host.wake();
    }

    public boolean isClosed() {
        return closed;
    }

    /** Runs {@code task} after the current event or frame, on the loop thread. */
    public void defer(Consumer<Cx> task) {
        deferred.add(Objects.requireNonNull(task, "task"));
    }

    private void checkOpen() {
        if (closed) {
            throw new IllegalStateException("the app is closed");
        }
    }

    // ---- handlers ----------------------------------------------------------------------------------------------------

    /** Runs for keys no focused widget stopped, before the default Tab and Ctrl+C handling. */
    public HandlerId onKey(BiConsumer<Cx, KeyEvent> handler) {
        return keyHandlers.add(handler);
    }

    /**
     * Runs before any widget sees a key, newest first, as a dialog's Escape and Tab interception needs. Stopping
     * propagation keeps the key from widgets and the defaults.
     */
    public HandlerId onKeyPrepend(BiConsumer<Cx, KeyEvent> handler) {
        return keyCapture.prepend(handler);
    }

    /** Runs before any widget sees a key, in registration order. */
    public HandlerId onKeyCapture(BiConsumer<Cx, KeyEvent> handler) {
        return keyCapture.add(handler);
    }

    /** Runs for mouse events no widget stopped. */
    public HandlerId onMouse(BiConsumer<Cx, MouseEvent> handler) {
        return mouseHandlers.add(handler);
    }

    /** Runs for pastes no focused widget stopped. */
    public HandlerId onPaste(BiConsumer<Cx, String> handler) {
        return pasteHandlers.add(handler);
    }

    /**
     * Runs when a mouse text selection finishes with non-empty text. With {@link AppOptions#copyOnSelect()}, the text
     * is copied to the clipboard afterwards unless a handler calls {@link Cx#preventDefault()}.
     */
    public HandlerId onSelection(BiConsumer<Cx, String> handler) {
        return selectionHandlers.add(handler);
    }

    /**
     * Runs on the loop thread for each line written to process stderr while {@link #run()} runs with
     * {@link AppOptions#captureStderr()} enabled.
     */
    public HandlerId onStderr(BiConsumer<Cx, String> handler) {
        return stderrHandlers.add(handler);
    }

    public HandlerId onResize(ResizeHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return resizeHandlers.add((cx, size) -> handler.onResize(cx, size[0], size[1]));
    }

    /** Runs when the terminal window gains ({@code true}) or loses focus. */
    public HandlerId onTerminalFocus(BiConsumer<Cx, Boolean> handler) {
        return terminalFocusHandlers.add(handler);
    }

    /** Runs before every frame; while any is registered, the app paints continuously at up to its frame rate. */
    public HandlerId onTick(BiConsumer<Cx, Tick> handler) {
        HandlerId id = tickHandlers.add(handler);
        requestRender();
        return id;
    }

    public boolean removeHandler(HandlerId id) {
        // Ids are unique across lists, so at most one list holds it.
        for (Handlers<?> handlers : allHandlers()) {
            if (handlers.remove(id)) {
                return true;
            }
        }
        return false;
    }

    private List<Handlers<?>> allHandlers() {
        return List.of(keyCapture, keyHandlers, mouseHandlers, pasteHandlers, selectionHandlers, stderrHandlers,
                resizeHandlers, terminalFocusHandlers, tickHandlers);
    }

    // ---- clipboard & selection ---------------------------------------------------------------------------------------

    private boolean isRemoteSession() {
        try {
            return session.capabilities().flags().contains(CapabilityFlags.REMOTE);
        } catch (RuntimeException ignored) {
            return true;
        }
    }

    /**
     * Copies {@code text} to the clipboard through every available destination: in headless apps records it for
     * {@link #lastCopiedText()}; on a running local terminal writes via the host {@link ClipboardService} and then
     * OSC 52; on remote terminals writes via OSC 52. Returns {@code false} for empty text or without a running host.
     */
    public boolean copyToClipboard(String text) {
        if (closed || text == null || text.isEmpty()) {
            return false;
        }
        if (headless) {
            lastCopiedText = text;
            return true;
        }
        if (host == null) {
            return false;
        }
        if (isRemoteSession()) {
            return copyToTerminal(text);
        }
        boolean started = startClipboard(
                service -> service.writeText(text, ClipboardSelection.CLIPBOARD, CLIPBOARD_TIMEOUT),
                (cx, outcome) -> {
                    if (activeClipboardCopies > 0 && --activeClipboardCopies == 0 && pendingTerminalCopy != null) {
                        String latest = pendingTerminalCopy;
                        pendingTerminalCopy = null;
                        copyToTerminal(latest);
                    }
                });
        if (started) {
            activeClipboardCopies++;
            pendingTerminalCopy = text;
            lastCopiedText = text;
            return true;
        }
        return copyToTerminal(text);
    }

    /**
     * Reads the system clipboard as the first available of {@code mimeTypes} (e.g. {@code List.of("image/png",
     * "text/plain")}), then invokes {@code handler} on the UI thread with the {@link ClipboardOutcome}.
     *
     * <p>Delivers {@link ClipboardOutcome.Unsupported} in headless apps, without a running local terminal, or over
     * remote sessions. Waits at most 1 second and reads at most 8 MiB.
     */
    public void readClipboardAs(List<String> mimeTypes, BiConsumer<Cx, ClipboardOutcome> handler) {
        Objects.requireNonNull(mimeTypes, "mimeTypes");
        Objects.requireNonNull(handler, "handler");
        if (mimeTypes.isEmpty()) {
            throw new IllegalArgumentException("a clipboard read needs at least one MIME type");
        }
        List<String> types = List.copyOf(mimeTypes);
        boolean local = !closed && !headless && host != null && !isRemoteSession();
        boolean started = local && startClipboard(
                service -> service.read(types, ClipboardSelection.CLIPBOARD, CLIPBOARD_READ_BYTES_MAX,
                        CLIPBOARD_TIMEOUT),
                handler);
        if (!started) {
            defer(cx -> handler.accept(cx, new ClipboardOutcome.Unsupported()));
        }
    }

    /**
     * Reads UTF-8 text from the system clipboard, invoking {@code handler} on the UI thread with the text, or
     * {@code null} when the clipboard is empty, holds no text, or cannot be read.
     */
    public void readClipboard(BiConsumer<Cx, String> handler) {
        Objects.requireNonNull(handler, "handler");
        readClipboardAs(List.of("text/plain"), (cx, outcome) -> {
            String text = null;
            if (outcome instanceof ClipboardOutcome.Read read && read.data().length > 0) {
                String decoded = new String(read.data(), StandardCharsets.UTF_8);
                if (!decoded.isEmpty()) {
                    text = decoded;
                }
            }
            handler.accept(cx, text);
        });
    }

    /** Reads text from the system clipboard and dispatches it as a paste event to the focused widget. */
    public void pasteFromClipboard() {
        readClipboard((cx, text) -> {
            if (text != null) {
                dispatch(new Event.Paste(text));
            }
        });
    }

    /** The most recent text copied by {@link #copyToClipboard(String)}, or {@code null}. */
    public String lastCopiedText() {
        return lastCopiedText;
    }

    private boolean startClipboard(Function<ClipboardService, ClipboardService.Operation> start,
            BiConsumer<Cx, ClipboardOutcome> onDone) {
        if (clipboardService == null && !clipboardUnavailable) {
            try {
                clipboardService = ClipboardService.create(context);
            } catch (RuntimeException ignored) {
                clipboardUnavailable = true;
            }
        }
        if (clipboardService == null) {
            return false;
        }
        try {
            clipboardOps.add(new PendingClipboard(start.apply(clipboardService), onDone));
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private boolean copyToTerminal(String text) {
        try {
            boolean ok = session.setClipboard(ClipboardSelection.CLIPBOARD, text.getBytes(StandardCharsets.UTF_8));
            if (ok) {
                lastCopiedText = text;
            }
            return ok;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private void drainClipboard() {
        if (clipboardService == null) {
            return;
        }
        clipboardService.drain();
        if (clipboardOps.isEmpty()) {
            return;
        }
        List<PendingClipboard> pending = new ArrayList<>(clipboardOps);
        clipboardOps.clear();
        List<FinishedClipboard> finished = new ArrayList<>();
        for (PendingClipboard entry : pending) {
            ClipboardOutcome outcome = clipboardService.poll(entry.op());
            if (outcome != null) {
                finished.add(new FinishedClipboard(entry.onDone(), outcome));
            } else {
                clipboardOps.add(entry);
            }
        }
        for (FinishedClipboard done : finished) {
            done.onDone().accept(new Cx(this), done.outcome());
        }
        if (!finished.isEmpty()) {
            drainDeferred();
        }
    }

    private long clipboardPollIntervalNs() {
        if (!clipboardOps.isEmpty()) {
            return MILLI;
        }
        if (clipboardService != null && clipboardService.needsDrain()) {
            return 8 * MILLI;
        }
        return 0;
    }

    /**
     * Completes a finished mouse selection: notifies {@link #onSelection(BiConsumer)} handlers, then copies to the
     * clipboard when {@link AppOptions#copyOnSelect()} is enabled and default behavior was not prevented.
     */
    public void finishSelection(String text) {
        if (closed || text == null || text.isEmpty()) {
            return;
        }
        Cx cx = new Cx(this);
        selectionHandlers.emit(cx, text);
        if (options.copyOnSelect() && !cx.isDefaultPrevented()) {
            copyToClipboard(text);
        }
    }

    /** Whether a mouse text selection drag is in progress. */
    public boolean isSelecting() {
        return selection != null && selection.dragging;
    }

    /** The text selected across selectable widgets in reading order, or {@code null} when none. */
    public String selectedText() {
        if (selection == null) {
            return null;
        }
        List<SelectedPiece> pieces = new ArrayList<>();
        for (Widget<?> widget : selection.touched) {
            if (widget.isDestroyed()) {
                continue;
            }
            String text = widget.selectedText();
            if (text == null || text.isEmpty()) {
                continue;
            }
            Rect rect = widget.layout();
            String[] lines = text.split("\n", -1);
            for (int row = 0; row < lines.length; row++) {
                pieces.add(new SelectedPiece(rect.y() + row, rect.x(), lines[row]));
            }
        }
        if (pieces.isEmpty()) {
            return null;
        }
        pieces.sort(Comparator.comparingInt(SelectedPiece::y).thenComparingInt(SelectedPiece::x));
        StringBuilder out = new StringBuilder();
        int currentRow = pieces.get(0).y();
        for (int i = 0; i < pieces.size(); i++) {
            SelectedPiece piece = pieces.get(i);
            if (i > 0 && piece.y() != currentRow) {
                out.append('\n');
                currentRow = piece.y();
            }
            out.append(piece.text());
        }
        return out.isEmpty() ? null : out.toString();
    }

    /** Clears the active mouse text selection, if any. */
    public void clearSelection() {
        lastClickCount = 0;
        clearSelectionState();
    }

    private void clearSelectionState() {
        TextSelection current = selection;
        selection = null;
        if (current != null) {
            for (Widget<?> widget : current.touched) {
                if (!widget.isDestroyed()) {
                    widget.dispatchClearSelection();
                }
            }
            requestRender();
        }
    }

    private void selectionSubtreeRemoved(Widget<?> subtree) {
        if (selection == null) {
            return;
        }
        if (selection.anchor.isDestroyed() || selection.anchor.isWithin(subtree)) {
            clearSelection();
            return;
        }
        List<Widget<?>> kept = new ArrayList<>(selection.touched.size());
        for (Widget<?> widget : selection.touched) {
            if (widget.isDestroyed() || widget.isWithin(subtree)) {
                if (!widget.isDestroyed()) {
                    widget.dispatchClearSelection();
                }
            } else {
                kept.add(widget);
            }
        }
        selection.touched = kept;
        selection.containers.removeIf(c -> c.isDestroyed() || c.isWithin(subtree));
    }

    private boolean selectionMouse(MouseEvent event, Widget<?> hit) {
        if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT) {
            boolean ctrl = event.modifiers().contains(Modifiers.CTRL);
            if (selection != null) {
                selection.dragging = ctrl;
            }
            if (ctrl && !isSelecting()) {
                return false;
            }
            if (!ctrl) {
                Widget<?> selectable = findSelectable(hit);
                if (selectable == null) {
                    return false;
                }
                SelectionUnit unit = clickUnit(selectable, event.x(), event.y());
                startSelection(selectable, event.x(), event.y(), unit);
                return true;
            }
            updateSelection(hit, event.x(), event.y());
            return true;
        }
        if (event.kind() == MouseEventKind.DRAG && event.button() == MouseButton.LEFT && isSelecting()) {
            updateSelection(hit, event.x(), event.y());
            return true;
        }
        return false;
    }

    private void finishSelectionDrag(MouseEvent event, Widget<?> hit) {
        if (event.kind() != MouseEventKind.UP || event.button() != MouseButton.LEFT || !isSelecting()) {
            return;
        }
        updateSelection(hit, event.x(), event.y());
        if (selection != null) {
            selection.dragging = false;
        }
        String text = selectedText();
        if (text != null && !text.isEmpty()) {
            finishSelection(text);
        }
    }

    private static Widget<?> findSelectable(Widget<?> hit) {
        for (Widget<?> current = hit; current != null; current = current.parent()) {
            if (current.isSelectable()) {
                return current;
            }
        }
        return null;
    }

    private SelectionUnit clickUnit(Widget<?> widget, int x, int y) {
        long now = nowNs();
        int count = lastClickCount > 0 && lastClickWidget == widget.num()
                && now - lastClickNs <= CLICK_REPEAT_NS
                && Math.abs(lastClickX - x) <= 1 && Math.abs(lastClickY - y) <= 1
                ? Math.min(3, lastClickCount + 1)
                : 1;
        lastClickNs = now;
        lastClickX = x;
        lastClickY = y;
        lastClickWidget = widget.num();
        lastClickCount = count;
        return switch (count) {
            case 1 -> SelectionUnit.CELL;
            case 2 -> SelectionUnit.WORD;
            default -> SelectionUnit.LINE;
        };
    }

    private void startSelection(Widget<?> widget, int x, int y, SelectionUnit unit) {
        clearSelectionState();
        Widget<?> container = widget.parent() != null ? widget.parent() : root;
        selection = new TextSelection(widget, x, y, unit, container);
        notifySelection();
    }

    private void updateSelection(Widget<?> hit, int x, int y) {
        if (selection == null) {
            return;
        }
        selection.start = false;
        selection.focusX = x;
        selection.focusY = y;
        if (!selection.containers.isEmpty()) {
            Widget<?> top = selection.containers.get(selection.containers.size() - 1);
            if (hit != null && !top.isDestroyed() && hit.isWithin(top)) {
                int index = selection.containers.indexOf(hit);
                if (index < 0 && hit.parent() != null) {
                    index = selection.containers.indexOf(hit.parent());
                }
                if (index >= 0 && index + 1 < selection.containers.size()) {
                    selection.containers.subList(index + 1, selection.containers.size()).clear();
                }
            } else if (!top.isDestroyed() && top.parent() != null) {
                selection.containers.add(top.parent());
            }
        }
        notifySelection();
    }

    private void notifySelection() {
        if (selection == null) {
            return;
        }
        Widget<?> container = selection.containers.isEmpty()
                ? root
                : selection.containers.get(selection.containers.size() - 1);
        if (container.isDestroyed()) {
            container = root;
        }
        int ax = selection.anchorX();
        int ay = selection.anchorY();
        int fx = selection.focusX;
        int fy = selection.focusY;
        int left = Math.min(ax, fx);
        int top = Math.min(ay, fy);
        int right = Math.max(ax, fx);
        int bottom = Math.max(ay, fy);
        boolean extend = !selection.start;
        List<Widget<?>> touched = new ArrayList<>();
        visitSelectable(container, ax, ay, fx, fy, extend, selection.unit, left, top, right, bottom, touched);
        for (Widget<?> previous : selection.touched) {
            if (!previous.isDestroyed() && !touched.contains(previous)) {
                previous.dispatchClearSelection();
            }
        }
        selection.touched = touched;
        requestRender();
    }

    private static void visitSelectable(Widget<?> container, int ax, int ay, int fx, int fy, boolean extend,
            SelectionUnit unit, int left, int top, int right, int bottom, List<Widget<?>> touched) {
        for (Widget<?> child : container.children()) {
            if (!child.isVisible() || child.isDestroyed()) {
                continue;
            }
            if (child.isSelectable() && overlaps(child.layout(), left, top, right, bottom)) {
                child.dispatchSelect(ax, ay, fx, fy, extend, unit);
                touched.add(child);
            }
            visitSelectable(child, ax, ay, fx, fy, extend, unit, left, top, right, bottom, touched);
        }
    }

    private static boolean overlaps(Rect rect, int left, int top, int right, int bottom) {
        int w = rect.intWidth();
        int h = rect.intHeight();
        return w > 0 && h > 0
                && rect.x() <= right && rect.x() + w > left
                && rect.y() <= bottom && rect.y() + h > top;
    }

    // ---- timers ------------------------------------------------------------------------------------------------------

    /** Runs {@code callback} once after {@code delay} on the loop. */
    public TimerId setTimeout(Duration delay, Consumer<Cx> callback) {
        return addTimer(delay, 0, callback);
    }

    /** Runs {@code callback} every {@code interval} (at least a millisecond) on the loop until cancelled. */
    public TimerId setInterval(Duration interval, Consumer<Cx> callback) {
        long nanos = Math.max(MILLI, interval.toNanos());
        return addTimer(Duration.ofNanos(nanos), nanos, callback);
    }

    private TimerId addTimer(Duration delay, long intervalNs, Consumer<Cx> callback) {
        Objects.requireNonNull(delay, "delay");
        Objects.requireNonNull(callback, "callback");
        TimerId id = TimerId.next();
        long due = nowNs() + Math.max(0, delay.toNanos());
        timers.add(new Timer(id, due, intervalNs, callback));
        if (host != null) {
            host.wake();
        }
        return id;
    }

    public boolean cancelTimer(TimerId id) {
        return timers.removeIf(timer -> timer.id.equals(id));
    }

    /** The earliest timer deadline in app nanoseconds, or 0 when no timer is armed. */
    public long nextTimerNs() {
        long next = 0;
        for (Timer timer : timers) {
            if (next == 0 || timer.dueNs < next) {
                next = timer.dueNs;
            }
        }
        return next;
    }

    private Timer earliestDue(long now) {
        Timer best = null;
        for (Timer timer : timers) {
            // Strictly earlier only: among equal deadlines the timer set first wins.
            if (timer.dueNs <= now && (best == null || timer.dueNs < best.dueNs)) {
                best = timer;
            }
        }
        return best;
    }

    /** Runs the timers due by now. */
    public void fireTimers() {
        long now = nowNs();
        for (int round = 0; round < TURN_WORK_MAX; round++) {
            Timer timer = earliestDue(now);
            if (timer == null) {
                return;
            }
            if (timer.intervalNs > 0) {
                timer.dueNs += timer.intervalNs;
                if (!manualClock && timer.dueNs <= now) {
                    timer.dueNs = now + timer.intervalNs;
                }
            } else {
                timers.remove(timer);
            }
            timer.callback.accept(new Cx(this));
            drainDeferred();
        }
    }

    /**
     * Moves a manual clock forward by {@code by}, firing every timer that comes due on the way at its own time, in
     * order. Only for headless apps that are not running.
     */
    public void advanceTime(Duration by) {
        if (!manualClock) {
            throw new IllegalStateException("the app's clock is not manual");
        }
        long target = manualNowNs + Math.max(0, by.toNanos());
        for (int round = 0; round < TURN_WORK_MAX * 16; round++) {
            long next = Long.MAX_VALUE;
            for (Timer timer : timers) {
                next = Math.min(next, timer.dueNs);
            }
            if (next > target) {
                break;
            }
            manualNowNs = Math.max(manualNowNs, next);
            fireTimers();
        }
        manualNowNs = target;
        fireTimers();
    }

    // ---- deferred work and proxy -------------------------------------------------------------------------------------

    /** Runs deferred tasks, including ones they defer. */
    public void drainDeferred() {
        for (int round = 0; round < TURN_WORK_MAX && !deferred.isEmpty(); round++) {
            deferred.poll().accept(new Cx(this));
        }
    }

    /** Runs work posted through {@link #proxy()}. */
    public void drainProxy() {
        for (int round = 0; round < TURN_WORK_MAX; round++) {
            Consumer<Cx> action = proxy.poll();
            if (action == null) {
                break;
            }
            action.accept(new Cx(this));
            drainDeferred();
        }
    }

    // ---- focus -------------------------------------------------------------------------------------------------------

    /** Focuses {@code widget} if it is focusable and live; {@code null} blurs. */
    public void focus(Widget<?> widget) {
        if (widget == null) {
            blur();
            return;
        }
        if (widget.app() != this || widget.isDestroyed() || !widget.isFocusable()) {
            return;
        }
        setFocus(widget);
    }

    /** Removes keyboard focus from every widget. */
    public void blur() {
        setFocus(null);
    }

    public Widget<?> focused() {
        return focused;
    }

    /** Moves focus to the next focusable, visible widget in tree order, wrapping around. */
    public void focusNext() {
        stepFocus(true);
    }

    public void focusPrevious() {
        stepFocus(false);
    }

    private void stepFocus(boolean forward) {
        List<Widget<?>> order = focusOrder();
        if (order.isEmpty()) {
            return;
        }
        int position = focused == null ? -1 : order.indexOf(focused);
        int next;
        if (position < 0) {
            next = forward ? 0 : order.size() - 1;
        } else {
            next = forward ? (position + 1) % order.size() : (position + order.size() - 1) % order.size();
        }
        setFocus(order.get(next));
    }

    /** The focusable, visible widgets under the root, in tree order. */
    public List<Widget<?>> focusOrder() {
        List<Widget<?>> order = new ArrayList<>();
        visitFocus(root, order);
        return order;
    }

    private static void visitFocus(Widget<?> widget, List<Widget<?>> order) {
        if (!widget.isVisible() || widget.isDestroyed()) {
            return;
        }
        if (widget.isFocusable()) {
            order.add(widget);
        }
        for (Widget<?> child : widget.children()) {
            visitFocus(child, order);
        }
    }

    private void setFocus(Widget<?> next) {
        Widget<?> previous = focused;
        if (previous == next) {
            return;
        }
        if (previous != null && !previous.isDestroyed() && !previous.node().isClosed()) {
            previous.node().setFocus(false);
        }
        focused = next;
        if (next != null) {
            next.node().setFocus(true);
        }
        requestRender();
        // Notify after the current event, so a focus handler never runs inside another widget's handler; each widget
        // gets its own event flow.
        defer(cx -> {
            if (previous != null && !previous.isDestroyed()) {
                previous.dispatchFocus(new Cx(this), false);
            }
            if (next != null && !next.isDestroyed()) {
                next.dispatchFocus(new Cx(this), true);
            }
        });
        if (dispatchDepth == 0 && !inFrame && !closed) {
            drainDeferred();
        }
    }

    // ---- hit testing and hover ---------------------------------------------------------------------------------------

    /** The widget presented at a cell in the last completed frame, or {@code null}. */
    public Widget<?> widgetAt(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return null;
        }
        Widget<?> widget = lookup(session.hitTest(x, y));
        return widget == null || widget.isDestroyed() ? null : widget;
    }

    /** The hovered widgets, innermost first. */
    public List<Widget<?>> hovered() {
        return hovered;
    }

    /** The widget that holds the pointer while a button pressed on it is down, or {@code null}. */
    public Widget<?> mouseCapture() {
        return mouseCapture;
    }

    /** The widget and its ancestors, nearest first. */
    private static List<Widget<?>> path(Widget<?> widget) {
        List<Widget<?>> path = new ArrayList<>();
        for (Widget<?> current = widget; current != null; current = current.parent()) {
            path.add(current);
        }
        return path;
    }

    private void updateHover(Widget<?> target) {
        List<Widget<?>> next = target == null ? List.of() : path(target);
        List<Widget<?>> previous = hovered;
        hovered = List.copyOf(next);
        // Enter and leave do not bubble: each widget's notification has its own event flow.
        for (Widget<?> widget : previous) {
            if (!next.contains(widget) && !widget.isDestroyed()) {
                widget.dispatchHover(new Cx(this), false);
            }
        }
        for (Widget<?> widget : next.reversed()) {
            if (!previous.contains(widget)) {
                widget.dispatchHover(new Cx(this), true);
            }
        }
    }

    // ---- dispatch ----------------------------------------------------------------------------------------------------

    /** Handles one input or host event, then runs the tasks it deferred. */
    public void dispatch(Event event) {
        Objects.requireNonNull(event, "event");
        checkOpen();
        dispatchDepth++;
        try {
            switch (event) {
                case Event.Key(KeyEvent key) -> dispatchKey(key);
                case Event.Mouse(MouseEvent mouse) -> dispatchMouse(mouse);
                case Event.Paste(String text) -> dispatchPaste(text);
                case Event.Focus(boolean terminalFocused) -> terminalFocusHandlers.emit(new Cx(this), terminalFocused);
                case Event.Resize(int w, int h) -> {
                    width = w;
                    height = h;
                    requestRender();
                    resizeHandlers.emit(new Cx(this), new int[] {w, h});
                }
                case Event.Terminate() -> quit();
                case Event.Suspended() -> suspend();
                case Event.Resumed() -> requestRender();
            }
        } finally {
            dispatchDepth--;
        }
        if (dispatchDepth == 0) {
            drainDeferred();
        }
    }

    private void dispatchKey(KeyEvent key) {
        Cx cx = new Cx(this);
        keyCapture.emit(cx, key);
        if (!cx.isStopped()) {
            bubble(focused, cx, (widget, c) -> widget.dispatchKey(c, key));
        }
        if (!cx.isStopped()) {
            keyHandlers.emit(cx, key);
        }
        if (!cx.isStopped() && !cx.isDefaultPrevented()) {
            defaultKey(key);
        }
    }

    private void defaultKey(KeyEvent key) {
        if (options.tabFocus() && key.matches("tab") && !key.modifiers().hasShift()) {
            focusNext();
        } else if (options.tabFocus() && key.matches("shift+tab")) {
            focusPrevious();
        } else if (options.exitOnCtrlC() && key.matches("ctrl+c")) {
            quit();
        } else if (options.suspendOnCtrlZ() && key.matches("ctrl+z")) {
            suspend();
        }
    }

    private void dispatchPaste(String text) {
        Cx cx = new Cx(this);
        if (!bubble(focused, cx, (widget, c) -> widget.dispatchPaste(c, text))) {
            pasteHandlers.emit(cx, text);
        }
    }

    /**
     * Runs {@code step} on {@code from} and its ancestors, nearest first, until one stops propagation. Returns whether
     * propagation stopped; with no {@code from}, whether it already had.
     */
    private static boolean bubble(Widget<?> from, Cx cx, BiConsumer<Widget<?>, Cx> step) {
        if (from != null) {
            for (Widget<?> widget : path(from)) {
                step.accept(widget, cx);
                if (cx.isStopped()) {
                    return true;
                }
            }
        }
        return cx.isStopped();
    }

    private void dispatchMouse(MouseEvent event) {
        Widget<?> hit = widgetAt(event.x(), event.y());
        Widget<?> captured = mouseCapture != null && !mouseCapture.isDestroyed() ? mouseCapture : null;
        boolean scroll = event.isScroll();
        selectionMouse(event, hit);
        Widget<?> target = scroll ? (hit != null ? hit : focused) : switch (event.kind()) {
            case DRAG, UP -> captured != null ? captured : hit;
            default -> hit;
        };
        if (!scroll && captured == null) {
            updateHover(hit);
        }
        if (event.kind() == MouseEventKind.DOWN) {
            mouseCapture = target;
        }
        Cx cx = new Cx(this);
        if (!bubble(target, cx, (widget, c) -> widget.dispatchMouse(c, event))) {
            mouseHandlers.emit(cx, event);
        }
        if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT && !cx.isDefaultPrevented()
                && options.focusOnClick() && target != null && target.isAttached()) {
            // Handlers may have detached the target; only a widget still in the tree takes focus.
            for (Widget<?> widget : path(target)) {
                if (widget.isFocusable() && widget.isShown()) {
                    setFocus(widget);
                    break;
                }
            }
        }
        if (event.kind() == MouseEventKind.UP) {
            mouseCapture = null;
            finishSelectionDrag(event, hit);
            updateHover(hit);
        }
    }

    // ---- filters -----------------------------------------------------------------------------------------------------

    /** Adds a post-processing filter, applied to every frame after native painting. */
    public void addFilter(Filter filter) {
        filters.putIfAbsent(Objects.requireNonNull(filter, "filter"), -1L);
        requestRender();
    }

    public boolean removeFilter(Filter filter) {
        boolean removed = filters.remove(filter) != null;
        if (removed) {
            requestRender();
        }
        return removed;
    }

    public List<Filter> filters() {
        return List.copyOf(filters.keySet());
    }

    private void postProcess(Draft draft) {
        if (filters.isEmpty()) {
            return;
        }
        Filter.Surface surface = new Filter.Surface() {
            @Override
            public int width() {
                return width;
            }

            @Override
            public int height() {
                return height;
            }

            @Override
            public void colorMatrix(ColorMatrix matrix) {
                draft.colorMatrix(matrix, null);
            }

            @Override
            public void colorMatrixWeighted(ColorMatrix matrix, Filter.CellWeight weight) {
                float[] mask = new float[width * height * 3];
                int count = 0;
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        float value = weight.weight(x, y);
                        if (value > 0) {
                            mask[count++] = x;
                            mask[count++] = y;
                            mask[count++] = Math.min(1f, value);
                        }
                    }
                }
                if (count > 0) {
                    draft.colorMatrix(matrix, Arrays.copyOf(mask, count));
                }
            }
        };
        long now = nowNs();
        for (Map.Entry<Filter, Long> entry : filters.entrySet()) {
            Filter filter = entry.getKey();
            double elapsedMs = 0;
            if (filter.animated()) {
                long last = entry.getValue();
                elapsedMs = last < 0 ? 0 : (now - last) / (double) MILLI;
                entry.setValue(now);
            }
            filter.apply(surface, elapsedMs);
        }
    }

    // ---- frames ------------------------------------------------------------------------------------------------------

    private void runTicks() {
        if (tickHandlers.isEmpty()) {
            firstTickNs = -1;
            return;
        }
        long now = nowNs();
        double delta;
        if (firstTickNs < 0) {
            firstTickNs = now;
            delta = 0;
        } else {
            delta = (now - lastTickNs) / (double) MILLI;
        }
        lastTickNs = now;
        tickFrame++;
        tickHandlers.emit(new Cx(this), new Tick(tickFrame, delta, (now - firstTickNs) / (double) MILLI));
    }

    /**
     * Paints a frame without presenting it: runs posted work, due timers, ticks, and deferred tasks, then steps the
     * native frame, answering its hook requests, and applies the filters. The caller commits or cancels the draft.
     */
    public Draft paint() {
        return paint(false);
    }

    /**
     * As {@link #paint()}; with {@code preserveUnwritten}, cells nothing paints stay empty, for offscreen snapshots
     * whose trailing empty cells are not written.
     */
    public Draft paint(boolean preserveUnwritten) {
        checkOpen();
        drainProxy();
        fireTimers();
        runTicks();
        drainDeferred();
        dirty = false;
        frameNumber++;
        FrameOptions frameOptions = FrameOptions.DEFAULT.withBackground(theme.background())
                .withPreserveUnwritten(preserveUnwritten);
        WidthMethod method = widthMethod();
        Draft draft;
        inFrame = true;
        try {
            draft = session.frame(frameOptions, request -> hostRequest(request, method));
        } finally {
            inFrame = false;
        }
        try {
            postProcess(draft);
        } catch (RuntimeException error) {
            draft.cancel();
            throw error;
        }
        return draft;
    }

    private void hostRequest(HostRequest request, WidthMethod method) {
        switch (request) {
            case HostRequest.Update update -> withWidget(update.num(), widget -> widget.dispatchUpdate(new Cx(this)));
            case HostRequest.Resize resize -> withWidget(resize.num(),
                    widget -> widget.dispatchResize(new Cx(this), resize.width(), resize.height()));
            case HostRequest.LayoutChanged changed -> { }
            case HostRequest.Scroll scroll -> withWidget(scroll.num(), widget -> widget.dispatchScroll(new Cx(this)));
            case HostRequest.Record record -> {
                for (PaintSlot slot : record.slots()) {
                    withWidget(slot.num(), widget -> widget.dispatchPaint(
                            new Painter(record.recorder(), slot, widget.hooks(), context, method)));
                }
            }
        }
    }

    /** Runs {@code action} on the live widget numbered {@code num}, if there is one. */
    private void withWidget(int num, Consumer<Widget<?>> action) {
        Widget<?> widget = lookup(num);
        if (widget != null) {
            action.accept(widget);
        }
    }

    /**
     * Paints and presents a frame. Interactive apps present through the host when it can render; headless apps
     * commit and complete the output so hit tests see the frame. Returns whether a frame was presented.
     */
    public boolean renderFrame() {
        if (headless) {
            renderCapture();
            return true;
        }
        if (host == null || !host.canRender()) {
            return false;
        }
        RenderOutcome outcome = markSkipped(host.present(paint()));
        drainDeferred();
        return outcome.accepted();
    }

    /** A skipped frame painted nothing: keep wanting one. Returns {@code outcome}. */
    private RenderOutcome markSkipped(RenderOutcome outcome) {
        if (outcome == RenderOutcome.SKIPPED) {
            dirty = true;
        }
        return outcome;
    }

    /**
     * Paints and presents a headless frame now, completing its output, and returns the presented cells. Hit tests
     * see the frame immediately after.
     */
    public Capture renderCapture() {
        if (!headless) {
            throw new IllegalStateException("renderCapture is for headless apps; use renderFrame");
        }
        markSkipped(paint().commit(false));
        completeHeadlessOutput();
        lastCapture = session.capturePresented();
        drainDeferred();
        return lastCapture;
    }

    /** The cells of the last headless frame, or {@code null} before the first. */
    public Capture lastCapture() {
        return lastCapture;
    }

    private void completeHeadlessOutput() {
        byte[] scratch = new byte[64 * 1024];
        for (int step = 0; step < TURN_WORK_MAX; step++) {
            PumpResult result = session.pump(Math.max(1, nowNs()), Session.DEFAULT_PUMP_BUDGET);
            switch (result.kind()) {
                case OUTPUT_PENDING -> {
                    OutputTicket ticket = session.copyOutput(scratch);
                    if (ticket != null) {
                        session.completeOutput(ticket, true);
                    }
                }
                case AGAIN -> { }
                default -> {
                    return;
                }
            }
        }
    }

    /** Resizes a headless app's screen, as a window resize does: resize handlers run and the next frame relayouts. */
    public void resize(int width, int height) {
        if (!headless) {
            throw new IllegalStateException("only headless apps resize on request");
        }
        int w = Math.max(1, width);
        int h = Math.max(1, height);
        session.resize(w, h);
        dispatch(new Event.Resize(w, h));
    }

    // ---- running -----------------------------------------------------------------------------------------------------

    /**
     * Runs the event loop until {@link #quit()} or a terminating signal, painting at up to
     * {@link AppOptions#maxFps()}. An interactive app takes over the terminal and restores it in every case; a
     * headless one runs on the real clock with proxy wakeups as its only input. Closes the app when it returns.
     */
    public void run() {
        checkOpen();
        try {
            if (headless) {
                runHeadless();
            } else {
                runInteractive();
            }
        } finally {
            close();
        }
    }

    private long frameIntervalNs() {
        return 1_000_000_000L / Math.max(1, options.maxFps());
    }

    private void runInteractive() {
        host = Host.attach(session, options.host(), false);
        StderrCapture stderr = null;
        if (options.captureStderr() && Terminal.isSupported()) {
            try {
                stderr = StderrCapture.start(line -> proxy.post(cx -> stderrHandlers.emit(cx, line)));
            } catch (RuntimeException ignored) {
                // Continue without stderr capture if redirection fails.
            }
        }
        byte[] capturedStderr = null;
        try {
            proxy.setWaker(host::wake);
            width = host.size().width();
            height = host.size().height();
            if (title != null) {
                session.setTitle(title);
            }
            requestRender();
            eventLoop();
        } finally {
            proxy.close();
            shutdownHost();
            if (stderr != null) {
                capturedStderr = stderr.stop();
            }
            if (capturedStderr != null && capturedStderr.length > 0) {
                System.err.write(capturedStderr, 0, capturedStderr.length);
                System.err.flush();
            }
        }
    }

    private void eventLoop() {
        long interval = frameIntervalNs();
        long lastFrame = Long.MIN_VALUE;
        List<Event> events = new ArrayList<>();
        while (true) {
            for (int i = 0; i < events.size(); i++) {
                if (quit || suspendRequested || pendingRelease != null) {
                    break;
                }
                dispatch(events.get(i));
            }
            events.clear();
            drainProxy();
            drainClipboard();
            fireTimers();
            drainDeferred();
            if (quit) {
                return;
            }
            if (suspendRequested) {
                suspendRequested = false;
                host.suspend(events);
                continue;
            }
            if (pendingRelease != null) {
                Consumer<Cx> task = pendingRelease;
                pendingRelease = null;
                host.release(events, () -> {
                    task.accept(new Cx(this));
                    return null;
                });
                drainDeferred();
                continue;
            }
            long now = nowNs();
            boolean wants = needsRender() || host.wantsFrame();
            long earliest = lastFrame == Long.MIN_VALUE ? now : lastFrame + interval;
            if (wants && now >= earliest && host.canRender()) {
                renderFrame();
                lastFrame = now;
                if (quit) {
                    return;
                }
                wants = needsRender() || host.wantsFrame();
                earliest = lastFrame + interval;
            }
            long deadline = nextTimerNs();
            if (wants) {
                long retry = now < earliest ? earliest : host.outputBlocked() ? 0 : now + 2 * MILLI;
                if (retry > 0) {
                    deadline = deadline == 0 ? retry : Math.min(deadline, retry);
                }
            }
            long clipInterval = clipboardPollIntervalNs();
            if (clipInterval > 0) {
                long clipRetry = now + clipInterval;
                deadline = deadline == 0 ? clipRetry : Math.min(deadline, clipRetry);
            }
            long timeoutMillis = deadline == 0 ? -1 : Math.max(0, (deadline - nowNs() + MILLI - 1) / MILLI);
            if (proxy.hasPending()) {
                timeoutMillis = 0;
            }
            host.poll(timeoutMillis, events);
            ThemeMode mode = host.takeThemeMode();
            if (mode != null) {
                applyThemeMode(mode);
            }
        }
    }

    private void runHeadless() {
        // The real clock continues from the manual one.
        realOffsetNs = manualNowNs - (System.nanoTime() - startNs);
        manualClock = false;
        Semaphore wake = new Semaphore(0);
        proxy.setWaker(wake::release);
        requestRender();
        long interval = frameIntervalNs();
        long lastFrame = Long.MIN_VALUE;
        try {
            while (true) {
                drainProxy();
                fireTimers();
                drainDeferred();
                if (quit) {
                    return;
                }
                long now = nowNs();
                long deadline = nextTimerNs();
                if (needsRender()) {
                    long earliest = lastFrame == Long.MIN_VALUE ? now : lastFrame + interval;
                    if (now >= earliest) {
                        renderCapture();
                        lastFrame = now;
                        if (quit) {
                            return;
                        }
                        deadline = nextTimerNs();
                    }
                    if (needsRender()) {
                        long retry = Math.max(now, lastFrame + interval);
                        deadline = deadline == 0 ? retry : Math.min(deadline, retry);
                    }
                }
                long waitNs = deadline == 0 ? Long.MAX_VALUE : Math.max(0, deadline - nowNs());
                try {
                    if (wake.tryAcquire(Math.min(waitNs, TimeUnit.SECONDS.toNanos(3600)), TimeUnit.NANOSECONDS)) {
                        wake.drainPermits();
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        } finally {
            proxy.close();
        }
    }

    // ---- teardown ----------------------------------------------------------------------------------------------------

    /** Detaches the host, if any, before shutting it down, so nothing reaches it while it closes. */
    private void shutdownHost() {
        if (host != null) {
            Host closing = host;
            host = null;
            closing.shutdown();
        }
    }

    /** Tears down widgets and handlers, then closes the host, Session, and Context. Idempotent. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        quit = true;
        proxy.close();
        if (spawner != null) {
            spawner.shutdownNow();
            spawner = null;
        }
        focused = null;
        mouseCapture = null;
        hovered = List.of();
        selection = null;
        if (activeClipboardCopies > 0 && pendingTerminalCopy != null && host != null && !session.isClosed()) {
            copyToTerminal(pendingTerminalCopy);
        }
        activeClipboardCopies = 0;
        pendingTerminalCopy = null;
        if (clipboardService != null) {
            List<PendingClipboard> pending = new ArrayList<>(clipboardOps);
            clipboardOps.clear();
            for (PendingClipboard entry : pending) {
                clipboardService.cancel(entry.op());
                entry.onDone().accept(new Cx(this), new ClipboardOutcome.Cancelled());
            }
            if (!ownsContext) {
                clipboardService.close();
            }
            clipboardService = null;
        } else {
            clipboardOps.clear();
        }
        timers.clear();
        filters.clear();
        for (Handlers<?> handlers : allHandlers()) {
            handlers.clear();
        }
        RuntimeException failure = null;
        try {
            if (!session.isClosed()) {
                root.destroy();
                for (Widget<?> widget : List.copyOf(registry.values())) {
                    widget.destroy();
                }
            }
        } catch (RuntimeException error) {
            failure = error;
        }
        registry.clear();
        deferred.clear();
        try {
            shutdownHost();
        } catch (RuntimeException error) {
            if (failure == null) {
                failure = error;
            } else {
                failure.addSuppressed(error);
            }
        }
        SplitFooter.of(session).ifPresent(SplitFooter::release);
        try {
            session.close();
        } finally {
            if (ownsContext) {
                context.close();
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
