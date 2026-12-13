package io.opentui.app;

import io.opentui.host.Host;
import io.opentui.input.Event;
import io.opentui.input.KeyEvent;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.input.MouseEventKind;
import io.opentui.nativeapi.Capture;
import io.opentui.nativeapi.Context;
import io.opentui.nativeapi.Draft;
import io.opentui.nativeapi.FrameOptions;
import io.opentui.nativeapi.HostRequest;
import io.opentui.nativeapi.OutputTicket;
import io.opentui.nativeapi.PaintSlot;
import io.opentui.nativeapi.PumpResult;
import io.opentui.nativeapi.RemoteMode;
import io.opentui.nativeapi.RenderOutcome;
import io.opentui.nativeapi.Session;
import io.opentui.nativeapi.WidthMethod;
import io.opentui.post.ColorMatrix;
import io.opentui.post.Filter;
import io.opentui.split.SplitFooter;
import io.opentui.term.Terminal;
import io.opentui.term.TerminalSize;
import io.opentui.theme.Theme;
import io.opentui.widget.Painter;
import io.opentui.widget.View;
import io.opentui.widget.Widget;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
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

    private static final class Timer {
        final TimerId id;
        final long intervalNs;
        final Consumer<Cx> callback;
        final long sequence;
        long dueNs;

        Timer(TimerId id, long dueNs, long intervalNs, Consumer<Cx> callback, long sequence) {
            this.id = id;
            this.dueNs = dueNs;
            this.intervalNs = intervalNs;
            this.callback = callback;
            this.sequence = sequence;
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
    private final View root;

    private final Map<Integer, Widget<?>> registry = new HashMap<>();
    private int nextNum = 1;
    private Widget<?> focused;
    private List<Widget<?>> hovered = List.of();
    private Widget<?> mouseCapture;

    private final Handlers<KeyEvent> keyCapture = new Handlers<>();
    private final Handlers<KeyEvent> keyHandlers = new Handlers<>();
    private final Handlers<MouseEvent> mouseHandlers = new Handlers<>();
    private final Handlers<String> pasteHandlers = new Handlers<>();
    private final Handlers<int[]> resizeHandlers = new Handlers<>();
    private final Handlers<Boolean> terminalFocusHandlers = new Handlers<>();
    private final Handlers<Tick> tickHandlers = new Handlers<>();
    private final Map<HandlerId, Handlers<?>> handlerOwners = new HashMap<>();

    private final List<Timer> timers = new ArrayList<>();
    private long timerSequence;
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
    private boolean closed;
    private boolean inFrame;
    private int dispatchDepth;
    private long frameNumber;
    private long tickFrame;
    private long firstTickNs = -1;
    private long lastTickNs;
    private String title;
    private Capture lastCapture;

    private App(AppOptions options, Session session, boolean headless) {
        this(options, session, headless, true);
    }

    private App(AppOptions options, Session session, boolean headless, boolean ownsContext) {
        this.options = Objects.requireNonNull(options, "options");
        this.session = session;
        this.context = session.context();
        this.headless = headless;
        this.ownsContext = ownsContext;
        this.manualClock = headless;
        this.manualNowNs = 1;
        this.theme = options.theme();
        this.title = options.title();
        var renderer = session.rendererState();
        this.width = renderer.width();
        this.height = renderer.height();
        this.root = View.createRoot(this);
    }

    // ---- creation ----------------------------------------------------------------------------------------------------

    /** An app for the process's terminal at its current size. {@link #run()} takes the terminal over. */
    public static App create(AppOptions options) {
        Objects.requireNonNull(options, "options");
        TerminalSize size = Terminal.querySize();
        Session session = Host.newSession(options.host(), size);
        try {
            return new App(options, session, false);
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
            return new App(options, session, true);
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
        return new App(Objects.requireNonNull(options, "options"), session, true, false);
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
        requestRender();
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
        if (hovered.stream().anyMatch(widget -> widget.isWithin(subtree))) {
            hovered = hovered.stream().filter(widget -> !widget.isWithin(subtree)).toList();
        }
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

    private <T> HandlerId track(Handlers<T> handlers, HandlerId id) {
        handlerOwners.put(id, handlers);
        return id;
    }

    /** Runs for keys no focused widget stopped, before the default Tab and Ctrl+C handling. */
    public HandlerId onKey(BiConsumer<Cx, KeyEvent> handler) {
        return track(keyHandlers, keyHandlers.add(handler));
    }

    /**
     * Runs before any widget sees a key, newest first, as a dialog's Escape and Tab interception needs. Stopping
     * propagation keeps the key from widgets and the defaults.
     */
    public HandlerId onKeyPrepend(BiConsumer<Cx, KeyEvent> handler) {
        return track(keyCapture, keyCapture.prepend(handler));
    }

    /** Runs before any widget sees a key, in registration order. */
    public HandlerId onKeyCapture(BiConsumer<Cx, KeyEvent> handler) {
        return track(keyCapture, keyCapture.add(handler));
    }

    /** Runs for mouse events no widget stopped. */
    public HandlerId onMouse(BiConsumer<Cx, MouseEvent> handler) {
        return track(mouseHandlers, mouseHandlers.add(handler));
    }

    /** Runs for pastes no focused widget stopped. */
    public HandlerId onPaste(BiConsumer<Cx, String> handler) {
        return track(pasteHandlers, pasteHandlers.add(handler));
    }

    public HandlerId onResize(ResizeHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return track(resizeHandlers, resizeHandlers.add((cx, size) -> handler.onResize(cx, size[0], size[1])));
    }

    /** Runs when the terminal window gains ({@code true}) or loses focus. */
    public HandlerId onTerminalFocus(BiConsumer<Cx, Boolean> handler) {
        return track(terminalFocusHandlers, terminalFocusHandlers.add(handler));
    }

    /** Runs before every frame; while any is registered, the app paints continuously at up to its frame rate. */
    public HandlerId onTick(BiConsumer<Cx, Tick> handler) {
        HandlerId id = track(tickHandlers, tickHandlers.add(handler));
        requestRender();
        return id;
    }

    public boolean removeHandler(HandlerId id) {
        Handlers<?> owner = handlerOwners.remove(id);
        return owner != null && owner.remove(id);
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
        timers.add(new Timer(id, due, intervalNs, callback, timerSequence++));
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
            if (timer.dueNs <= now && (best == null || timer.dueNs < best.dueNs
                    || (timer.dueNs == best.dueNs && timer.sequence < best.sequence))) {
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
                case Event.Suspended() -> { }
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
        if (!cx.isStopped() && focused != null) {
            for (Widget<?> widget : path(focused)) {
                widget.dispatchKey(cx, key);
                if (cx.isStopped()) {
                    break;
                }
            }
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
        }
    }

    private void dispatchPaste(String text) {
        Cx cx = new Cx(this);
        if (focused != null) {
            for (Widget<?> widget : path(focused)) {
                widget.dispatchPaste(cx, text);
                if (cx.isStopped()) {
                    return;
                }
            }
        }
        pasteHandlers.emit(cx, text);
    }

    private void dispatchMouse(MouseEvent event) {
        Widget<?> hit = widgetAt(event.x(), event.y());
        Widget<?> captured = mouseCapture != null && !mouseCapture.isDestroyed() ? mouseCapture : null;
        boolean scroll = event.isScroll();
        Widget<?> target = switch (event.kind()) {
            case DRAG, UP -> captured != null ? captured : hit;
            case SCROLL_UP, SCROLL_DOWN, SCROLL_LEFT, SCROLL_RIGHT -> hit != null ? hit : focused;
            default -> hit;
        };
        if (!scroll && captured == null) {
            updateHover(hit);
        }
        if (event.kind() == MouseEventKind.DOWN) {
            mouseCapture = target;
        }
        Cx cx = new Cx(this);
        if (target != null) {
            for (Widget<?> widget : path(target)) {
                widget.dispatchMouse(cx, event);
                if (cx.isStopped()) {
                    break;
                }
            }
        }
        if (!cx.isStopped()) {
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
                    draft.colorMatrix(matrix, java.util.Arrays.copyOf(mask, count));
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
            case HostRequest.Update update -> {
                Widget<?> widget = lookup(update.num());
                if (widget != null) {
                    widget.dispatchUpdate(new Cx(this));
                }
            }
            case HostRequest.Resize resize -> {
                Widget<?> widget = lookup(resize.num());
                if (widget != null) {
                    widget.dispatchResize(new Cx(this), resize.width(), resize.height());
                }
            }
            case HostRequest.LayoutChanged changed -> { }
            case HostRequest.Scroll scroll -> {
                Widget<?> widget = lookup(scroll.num());
                if (widget != null) {
                    widget.dispatchScroll(new Cx(this));
                }
            }
            case HostRequest.Record record -> {
                for (PaintSlot slot : record.slots()) {
                    Widget<?> widget = lookup(slot.num());
                    if (widget != null) {
                        widget.dispatchPaint(new Painter(record.recorder(), slot, widget.hooks(), context, method));
                    }
                }
            }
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
        RenderOutcome outcome = host.present(paint());
        if (outcome == RenderOutcome.SKIPPED) {
            dirty = true;
        }
        drainDeferred();
        return outcome.accepted();
    }

    /**
     * Paints and presents a headless frame now, completing its output, and returns the presented cells. Hit tests
     * see the frame immediately after.
     */
    public Capture renderCapture() {
        if (!headless) {
            throw new IllegalStateException("renderCapture is for headless apps; use renderFrame");
        }
        Draft draft = paint();
        RenderOutcome outcome = draft.commit(false);
        if (outcome == RenderOutcome.SKIPPED) {
            dirty = true;
        }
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
            Host closing = host;
            host = null;
            closing.shutdown();
        }
    }

    private void eventLoop() {
        long interval = frameIntervalNs();
        long lastFrame = Long.MIN_VALUE;
        List<Event> events = new ArrayList<>();
        while (true) {
            for (Event event : List.copyOf(events)) {
                if (quit) {
                    break;
                }
                dispatch(event);
            }
            events.clear();
            drainProxy();
            fireTimers();
            drainDeferred();
            if (quit) {
                return;
            }
            long now = nowNs();
            boolean wants = needsRender() || host.wantsFrame();
            long earliest = lastFrame == Long.MIN_VALUE ? now : lastFrame + interval;
            if (wants && now >= earliest && host.canRender()) {
                RenderOutcome outcome = host.present(paint());
                if (outcome == RenderOutcome.SKIPPED) {
                    dirty = true;
                }
                lastFrame = now;
                drainDeferred();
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
            long timeoutMillis = deadline == 0 ? -1 : Math.max(0, (deadline - nowNs() + MILLI - 1) / MILLI);
            if (proxy.hasPending()) {
                timeoutMillis = 0;
            }
            host.poll(timeoutMillis, events);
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
        timers.clear();
        deferred.clear();
        filters.clear();
        for (Handlers<?> handlers : List.of(keyCapture, keyHandlers, mouseHandlers, pasteHandlers, resizeHandlers,
                terminalFocusHandlers, tickHandlers)) {
            handlers.clear();
        }
        handlerOwners.clear();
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
            if (host != null) {
                Host closing = host;
                host = null;
                closing.shutdown();
            }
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
