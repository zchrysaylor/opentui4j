package io.github.zchrysaylor.opentui4j.app;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.animation.Timeline;
import io.github.zchrysaylor.opentui4j.animation.TimelineEngine;
import io.github.zchrysaylor.opentui4j.console.ConsoleOptions;
import io.github.zchrysaylor.opentui4j.console.TerminalConsole;
import io.github.zchrysaylor.opentui4j.host.Host;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Capabilities;
import io.github.zchrysaylor.opentui4j.nativeapi.CapabilityFlags;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.ClipboardOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.ClipboardSelection;
import io.github.zchrysaylor.opentui4j.nativeapi.ClipboardService;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.Corner;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorUpdate;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.FrameOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.HostRequest;
import io.github.zchrysaylor.opentui4j.nativeapi.MousePointer;
import io.github.zchrysaylor.opentui4j.nativeapi.MouseTracking;
import io.github.zchrysaylor.opentui4j.nativeapi.Multiplexer;
import io.github.zchrysaylor.opentui4j.nativeapi.OutputTicket;
import io.github.zchrysaylor.opentui4j.nativeapi.PaintSlot;
import io.github.zchrysaylor.opentui4j.nativeapi.ProgramResume;
import io.github.zchrysaylor.opentui4j.nativeapi.ProgramStatus;
import io.github.zchrysaylor.opentui4j.nativeapi.PumpResult;
import io.github.zchrysaylor.opentui4j.nativeapi.RecordPhase;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.RenderOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.post.Filter;
import io.github.zchrysaylor.opentui4j.split.SplitFooter;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.term.StderrCapture;
import io.github.zchrysaylor.opentui4j.term.Terminal;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.theme.TerminalColors;
import io.github.zchrysaylor.opentui4j.theme.TerminalPalette;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Painter;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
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
 * An OpenTUI application: a native Session with a retained renderable tree under {@link #root()}, focus, hover, and
 * pointer capture, event dispatch, timers, ticks, post-processing filters, and the event loop.
 *
 * <p>{@link #create(AppOptions)} makes an app for the process's terminal, which {@link #run()} takes over.
 * {@link #headless(int, int, AppOptions)} makes one without a terminal, driven by {@link #dispatch(Event)} and
 * {@link #renderCapture()}, with a manual clock that {@link #advanceTime(Duration)} moves: tests run the same engine.
 *
 * <p>An app and its renderables belong to the thread that created it. Other threads use {@link #proxy()}.
 */
public final class App implements AutoCloseable {

    /** Called when the screen or a renderable changes size. */
    @FunctionalInterface
    public interface ResizeHandler {
        void onResize(Cx cx, int width, int height);
    }

    /** Called when the root layout solves during a frame. */
    @FunctionalInterface
    public interface LayoutChangeHandler {
        void onLayoutChange(Cx cx, int width, int height);
    }

    /** Called when keyboard focus moves between renderables (either may be {@code null}). */
    @FunctionalInterface
    public interface FocusChangeHandler {
        void onFocusChange(Cx cx, Renderable<?> previous, Renderable<?> current);
    }

    private static final int TURN_WORK_MAX = 4096;
    private static final long MILLI = 1_000_000L;
    private static final long SECOND = 1_000_000_000L;
    private static final long CLICK_REPEAT_NS = 500 * MILLI;
    private static final Duration COLOR_QUERY_WAIT = Duration.ofMillis(250);
    private static final Duration PALETTE_TIMEOUT = Duration.ofSeconds(5);
    /** Silence after which a terminal is taken to have answered every color query it will. */
    private static final Duration PALETTE_IDLE = Duration.ofMillis(300);
    private static final String RESUME_TOKEN_VARIABLE = "OSC7577_TOKEN";
    private static final Duration CLIPBOARD_TIMEOUT = Duration.ofSeconds(1);
    private static final int CLIPBOARD_READ_BYTES_MAX = 8 * 1024 * 1024;

    private record PendingClipboard(ClipboardService.Operation op, BiConsumer<Cx, ClipboardOutcome> onDone) {}

    private record FinishedClipboard(BiConsumer<Cx, ClipboardOutcome> onDone, ClipboardOutcome outcome) {}

    private static final class TextSelection {
        final Renderable<?> anchor;
        final int anchorOffsetX;
        final int anchorOffsetY;
        final int anchorScreenX;
        final int anchorScreenY;
        int focusX;
        int focusY;
        final SelectionUnit unit;
        boolean dragging;
        boolean start;
        final List<Renderable<?>> containers = new ArrayList<>();
        List<Renderable<?>> touched = List.of();

        TextSelection(Renderable<?> anchor, int anchorX, int anchorY, SelectionUnit unit, Renderable<?> container) {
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

    /** The {@link #onAnimationTick} subscribers of one rate. Tick {@code n} is due at {@code n / fps} seconds. */
    private static final class AnimationBucket {
        final int fps;
        final List<AnimationSubscriber> subscribers = new ArrayList<>();
        TimerId timer;

        AnimationBucket(int fps) {
            this.fps = fps;
        }

        /** The last tick due by {@code now}. */
        long tickAt(long now) {
            return now / SECOND * fps + now % SECOND * fps / SECOND;
        }

        long dueNs(long tick) {
            return tick / fps * SECOND + Math.ceilDiv(tick % fps * SECOND, (long) fps);
        }
    }

    private static final class AnimationSubscriber {
        final AnimationTickCallback callback;
        long nextTick;
        long lastNs;
        boolean active = true;

        AnimationSubscriber(AnimationTickCallback callback, long nextTick, long lastNs) {
            this.callback = callback;
            this.nextTick = nextTick;
            this.lastNs = lastNs;
        }
    }

    private record AnimationTick(AnimationSubscriber subscriber, double deltaMs, int ticks) {}

    /** One round of terminal color queries, shared by the {@link #getPalette} calls made while it runs. */
    private static final class PaletteQuery {
        final TerminalPalette replies;
        final CompletableFuture<TerminalColors> future = new CompletableFuture<>();
        boolean cacheable = true;
        TimerId timeout;
        TimerId idle;

        PaletteQuery(TerminalPalette replies) {
            this.replies = replies;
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
    /** The app's own colors, or {@code null} for the theme's. */
    private Color backgroundColor;
    private Color selectionBg;
    private Color selectionFg;
    private final BoxRenderable root;

    private final Map<Integer, Renderable<?>> registry = new HashMap<>();
    private final Map<Class<?>, Object> attachments = new HashMap<>();
    private int nextNum = 1;
    private Renderable<?> focused;
    private List<Renderable<?>> hovered = List.of();
    private Renderable<?> mouseCapture;
    private boolean mouseDragged;
    private TextSelection selection;
    private long lastClickNs = Long.MIN_VALUE;
    private int lastClickX;
    private int lastClickY;
    private int lastClickRenderable;
    private int lastClickCount;

    private ClipboardService clipboardService;
    private boolean clipboardUnavailable;
    private final List<PendingClipboard> clipboardOps = new ArrayList<>();
    private int activeClipboardCopies;
    private String pendingTerminalCopy;
    private String lastCopiedText;

    private final KeyInput keyInput = new KeyInput();
    private final Handlers<KeyEvent> keyCapture = new Handlers<>();
    private final Handlers<KeyEvent> keyHandlers = new Handlers<>();
    private final Handlers<MouseEvent> mouseHandlers = new Handlers<>();
    private final Handlers<String> pasteCapture = new Handlers<>();
    private final Handlers<String> pasteHandlers = new Handlers<>();
    private final Handlers<Renderable<?>[]> focusChangeHandlers = new Handlers<>();
    private final Handlers<String> selectionHandlers = new Handlers<>();
    private final Handlers<String> stderrHandlers = new Handlers<>();
    private final Handlers<int[]> resizeHandlers = new Handlers<>();
    private final Handlers<int[]> layoutChangeHandlers = new Handlers<>();
    private final Handlers<Boolean> terminalFocusHandlers = new Handlers<>();
    private final Handlers<ThemeMode> themeModeHandlers = new Handlers<>();
    private final Handlers<Tick> tickHandlers = new Handlers<>();

    /** Armed timers in the order they were set, which breaks ties between equal deadlines. */
    private final List<Timer> timers = new ArrayList<>();
    private final ArrayDeque<Consumer<Cx>> deferred = new ArrayDeque<>();
    private final AppProxy proxy = new AppProxy();
    private final Set<CompletableFuture<?>> pendingSpawns = ConcurrentHashMap.newKeySet();
    /** Runs {@link #spawn} tasks, one virtual thread each; created on first use, shut down by {@link #close()}. */
    private ExecutorService spawner;
    private final Map<Filter, Long> filters = new LinkedHashMap<>();
    private final List<CompletableFuture<Void>> idleWaiters = new ArrayList<>();
    private final Map<Integer, AnimationBucket> animationBuckets = new HashMap<>();
    private final Map<HandlerId, Consumer<Cx>> animationFrames = new LinkedHashMap<>();
    private final Set<Renderable<?>> lifecyclePasses = new LinkedHashSet<>();

    private boolean debugOverlay;
    private Corner debugOverlayCorner = Corner.BOTTOM_RIGHT;
    private boolean gatherStats;
    private final ArrayDeque<Double> frameTimes = new ArrayDeque<>();
    private long statsFrameCount;
    private int fps;
    private int fpsFrames;
    private long fpsWindowNs = -1;

    private String programResumeToken = "";
    /** The last report, sent again whenever the terminal becomes active. */
    private ProgramResume programResume;
    private TerminalColors paletteCache;
    private PaletteQuery paletteQuery;

    private final long startNs = System.nanoTime();
    private boolean manualClock;
    private long manualNowNs;
    private long realOffsetNs;

    private int width;
    private int height;
    private int maxFps;
    private int liveRequests;
    private boolean dirty = true;
    private boolean quit;
    private boolean suspendRequested;
    private final ArrayDeque<Consumer<Cx>> pendingReleases = new ArrayDeque<>();
    private boolean running;
    private boolean closed;
    private boolean cursorHidden;
    private CursorUpdate explicitCursor;
    private boolean inFrame;
    private boolean draining;
    private int destroyDepth;
    private int dispatchDepth;
    private long frameNumber;
    private long tickFrame;
    private long firstTickNs = -1;
    private long lastTickNs;
    private long lastFrameNs = -1;
    private double frameDeltaMs;
    private String title;
    private Capture lastCapture;

    private App(AppOptions options, Session session, boolean headless, boolean ownsContext, ThemeMode detectedMode) {
        this.options = Objects.requireNonNull(options, "options");
        this.maxFps = Math.max(1, options.maxFps());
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
        this.backgroundColor = options.backgroundColor();
        this.selectionBg = options.selectionBg();
        this.selectionFg = options.selectionFg();
        this.gatherStats = options.gatherStats();
        if (!headless) {
            this.programResumeToken = Objects.requireNonNullElse(System.getenv(RESUME_TOKEN_VARIABLE), "");
        }
        syncSelectionColors();
        var renderer = session.rendererState();
        this.width = renderer.width();
        this.height = renderer.height();
        this.root = BoxRenderable.createRoot(this);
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
     * manual clock starting at {@code 1 ns}. Frames are painted with {@link #renderCapture()}; input comes from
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
     * offscreen, as {@link io.github.zchrysaylor.opentui4j.split.Scrollback} does. It has a manual clock. Closing it closes the Session but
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
     * {@link AppOptions#theme()}, and notifies {@link #onThemeModeChange(BiConsumer)} listeners.
     */
    public void applyThemeMode(ThemeMode mode) {
        Objects.requireNonNull(mode, "mode");
        boolean modeChanged = this.detectedThemeMode != mode;
        if (modeChanged && detectedThemeMode != null) {
            clearPaletteCache();
        }
        this.detectedThemeMode = mode;
        if (options.lightTheme() != null && (theme == options.theme() || theme == options.lightTheme())) {
            Theme next = mode == ThemeMode.LIGHT ? options.lightTheme() : options.theme();
            if (next != theme) {
                this.theme = next;
                syncSelectionColors();
                requestRender();
            }
        }
        if (modeChanged && !themeModeHandlers.isEmpty()) {
            themeModeHandlers.emit(new Cx(this), mode);
        }
    }

    private void syncSelectionColors() {
        if (!context.isClosed()) {
            context.setSelectionColors(new SelectionColors(selectionFg(), selectionBg()));
        }
    }

    /** The screen's background: the color set with {@link #setBackgroundColor(Color)}, else the theme's. */
    public Color backgroundColor() {
        return backgroundColor != null ? backgroundColor : theme.background();
    }

    /** Sets the screen's background, or takes the theme's with {@code null}. */
    public void setBackgroundColor(Color color) {
        backgroundColor = color;
        requestRender();
    }

    /** As {@link #setBackgroundColor(Color)}, with a color {@link Color#parse(String)} reads. */
    public void setBackgroundColor(String color) {
        setBackgroundColor(color == null ? null : Color.parse(color));
    }

    // ---- subsystems -------------------------------------------------------------------------------------------------

    /** This app's console overlay, made on first use; as {@link TerminalConsole#of(App)}. */
    public TerminalConsole console() {
        return TerminalConsole.of(this);
    }

    /** This app's console overlay, made with {@code options} on first use; a console that exists keeps its own. */
    public TerminalConsole console(ConsoleOptions options) {
        return TerminalConsole.of(this, options);
    }

    /** The engine that drives this app's timelines; as {@link TimelineEngine#of(App)}. */
    public TimelineEngine timelineEngine() {
        return TimelineEngine.of(this);
    }

    /** A new timeline this app's engine drives: autoplaying, not looping, at the default frame rate. */
    public Timeline createTimeline() {
        return TimelineEngine.of(this).createTimeline();
    }

    /** A new timeline this app's engine drives. */
    public Timeline createTimeline(boolean autoplay, boolean loop, double frameRate) {
        return TimelineEngine.of(this).createTimeline(autoplay, loop, frameRate);
    }

    /** The background of selected text in renderables that set none of their own. */
    public Color selectionBg() {
        return selectionBg != null ? selectionBg : theme.selection();
    }

    /** The color of selected text in renderables that set none of their own. */
    public Color selectionFg() {
        return selectionFg != null ? selectionFg : theme.selectionForeground();
    }

    /** Sets the app-wide selection colors; {@code null} takes the theme's. */
    public void setSelectionColors(Color bg, Color fg) {
        selectionBg = bg;
        selectionFg = fg;
        syncSelectionColors();
        requestRender();
    }

    public Context context() {
        return context;
    }

    public Session session() {
        return session;
    }

    /**
     * The split footer of an app whose {@link io.github.zchrysaylor.opentui4j.host.HostOptions#splitFooter()} is set: write scrollback above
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
    public BoxRenderable root() {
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

    /** Detected terminal capabilities from the native session. */
    public Capabilities capabilities() {
        return session.capabilities();
    }

    /** Queries the terminal's pixel resolution asynchronously (response updates native capabilities). */
    public void queryPixelResolution() {
        if (!session.isClosed()) {
            session.queryPixelResolution();
        }
    }

    /** Queries the terminal's theme/palette colors asynchronously. */
    public void queryThemeColors() {
        if (!session.isClosed()) {
            session.queryThemeColors();
        }
    }

    // ---- terminal palette --------------------------------------------------------------------------------------------

    /** {@link #getPalette(Duration)} waiting at most 5 seconds. */
    public CompletableFuture<TerminalColors> getPalette() {
        return getPalette(PALETTE_TIMEOUT);
    }

    /**
     * Asks the terminal for its 256 palette colors and its special colors. The future completes on the loop thread, so
     * the loop must not wait for it: once every color was reported, no more replies come, or {@code timeout} passes.
     * Colors the terminal did not report are {@code null}. A successful result is cached.
     *
     * <p>A headless app reports no colors. The future fails if the app is closed or its terminal is not running.
     */
    public CompletableFuture<TerminalColors> getPalette(Duration timeout) {
        Objects.requireNonNull(timeout, "timeout");
        if (paletteCache != null) {
            return CompletableFuture.completedFuture(paletteCache);
        }
        if (closed || (host == null && !headless)) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("palette detection needs a running terminal"));
        }
        if (headless) {
            return CompletableFuture.completedFuture(TerminalColors.EMPTY);
        }
        if (paletteQuery == null) {
            try {
                paletteQuery = startPaletteQuery(timeout);
            } catch (OpenTuiException error) {
                return CompletableFuture.failedFuture(error);
            }
        }
        // A copy, so that a caller cannot complete or cancel the query for the others.
        return paletteQuery.future.copy();
    }

    private PaletteQuery startPaletteQuery(Duration timeout) {
        Capabilities capabilities = session.capabilities();
        String name = Objects.requireNonNullElse(capabilities.terminalName(), "").toLowerCase(Locale.ROOT);
        String version = Objects.requireNonNullElse(capabilities.terminalVersion(), "");
        boolean namedTmux = name.contains("tmux");
        boolean tmux = namedTmux || capabilities.multiplexer() == Multiplexer.TMUX;
        boolean legacyTmux = namedTmux && isLegacyTmuxVersion(version);
        session.paletteQuery(TerminalPalette.paletteQuery(TerminalColors.PALETTE_SIZE, legacyTmux));
        session.paletteQuery(TerminalPalette.specialQuery(tmux));
        PaletteQuery query = new PaletteQuery(new TerminalPalette(TerminalColors.PALETTE_SIZE, tmux));
        query.timeout = setTimeout(timeout, cx -> finishPalette(query));
        query.idle = setTimeout(PALETTE_IDLE, cx -> finishPalette(query));
        return query;
    }

    /** Returns whether {@code version} parses as a numeric {@code major.minor} tmux version earlier than 3.6. */
    static boolean isLegacyTmuxVersion(String version) {
        if (version == null || version.isEmpty()) {
            return false;
        }
        int i = 0;
        while (i < version.length() && !Character.isDigit(version.charAt(i))) {
            i++;
        }
        int majorStart = i;
        while (i < version.length() && Character.isDigit(version.charAt(i))) {
            i++;
        }
        if (i == majorStart) {
            return false;
        }
        int major = Integer.parseInt(version, majorStart, i, 10);
        int minor = 0;
        if (i < version.length() && version.charAt(i) == '.') {
            int minorStart = ++i;
            while (i < version.length() && Character.isDigit(version.charAt(i))) {
                i++;
            }
            if (i > minorStart) {
                minor = Integer.parseInt(version, minorStart, i, 10);
            }
        }
        return major < 3 || (major == 3 && minor < 6);
    }

    /** Runs while the host polls, so it only records the reply and leaves completion to the loop. */
    private void terminalReply(byte[] reply) {
        PaletteQuery query = paletteQuery;
        if (query == null || !query.replies.accept(reply)) {
            return;
        }
        cancelTimer(query.idle);
        if (query.replies.isComplete()) {
            defer(cx -> finishPalette(query));
        } else {
            query.idle = setTimeout(PALETTE_IDLE, cx -> finishPalette(query));
        }
    }

    private void finishPalette(PaletteQuery query) {
        if (paletteQuery != query) {
            return;
        }
        paletteQuery = null;
        cancelTimer(query.timeout);
        cancelTimer(query.idle);
        TerminalColors colors = query.replies.colors();
        if (query.cacheable && !colors.isEmpty()) {
            paletteCache = colors;
        }
        query.future.complete(colors);
    }

    /** Makes the next {@link #getPalette()} ask the terminal again. */
    public void clearPaletteCache() {
        paletteCache = null;
        if (paletteQuery != null) {
            paletteQuery.cacheable = false;
        }
    }

    // ---- terminal reports --------------------------------------------------------------------------------------------

    public boolean triggerNotification(String message) {
        return triggerNotification(message, null);
    }

    /**
     * Shows a desktop notification through the terminal; {@code title} may be {@code null}. Returns {@code false} if the
     * terminal does not support it or is not active.
     */
    public boolean triggerNotification(String message, String title) {
        Objects.requireNonNull(message, "message");
        if (closed || session.isClosed()) {
            return false;
        }
        try {
            return session.notify(message, title);
        } catch (OpenTuiException error) {
            if (error.rawCode() == OpenTuiConstants.OT_INVALID_PHASE) {
                return false;
            }
            throw error;
        }
    }

    /**
     * Reports the program's status to the terminal (OSC 7501), which ignores it without support. Returns {@code false}
     * while the terminal is not active; an invalid report throws.
     */
    public boolean setProgramStatus(ProgramStatus status) {
        Objects.requireNonNull(status, "status");
        return !closed && !session.isClosed() && session.setProgramStatus(status);
    }

    /**
     * Sets the token {@link #setProgramResume} needs, in place of the {@code OSC7577_TOKEN} environment variable the app
     * read when it was created. An empty token changes nothing.
     */
    public void setProgramResumeToken(String token) {
        if (!token.isEmpty()) {
            programResumeToken = token;
        }
    }

    /**
     * Reports the command that brings this program back after the terminal restarts (OSC 7577). The app sends the report
     * again whenever the terminal becomes active. Returns {@code false} if it was not sent now: there is no token (and
     * then the report is not kept either), or the terminal is not active. An invalid report clears the kept one and throws.
     */
    public boolean setProgramResume(ProgramResume resume) {
        Objects.requireNonNull(resume, "resume");
        if (!canReportResume()) {
            return false;
        }
        try {
            boolean sent = sendProgramResume(resume);
            programResume = resume;
            return sent;
        } catch (RuntimeException error) {
            clearProgramResume();
            throw error;
        }
    }

    /** Clears the terminal's record and the kept report. Returns {@code false} as {@link #setProgramResume} does. */
    public boolean clearProgramResume() {
        programResume = null;
        return canReportResume() && session.clearProgramResume(programResumeToken, ProcessHandle.current().pid(),
                epochSeconds());
    }

    private boolean canReportResume() {
        return !programResumeToken.isEmpty() && !closed && !session.isClosed();
    }

    private boolean sendProgramResume(ProgramResume resume) {
        return session.setProgramResume(resume, programResumeToken, ProcessHandle.current().pid(), epochSeconds());
    }

    private static long epochSeconds() {
        return System.currentTimeMillis() / 1000;
    }

    /** After the terminal was set up or resumed. */
    private void terminalActivated() {
        if (programResume != null && canReportResume()) {
            sendProgramResume(programResume);
        }
    }

    // ---- stats and debug overlay -------------------------------------------------------------------------------------

    public void toggleDebugOverlay() {
        configureDebugOverlay(!debugOverlay, debugOverlayCorner);
    }

    /** Shows native frame statistics in a corner of the screen, or hides them. */
    public void configureDebugOverlay(boolean enabled, Corner corner) {
        checkOpen();
        session.setDebugOverlay(enabled, Objects.requireNonNull(corner, "corner"));
        debugOverlay = enabled;
        debugOverlayCorner = corner;
        requestRender();
    }

    public boolean isDebugOverlayEnabled() {
        return debugOverlay;
    }

    public RendererStats getStats() {
        checkOpen();
        return RendererStats.of(fps, statsFrameCount, List.copyOf(frameTimes), session.stats());
    }

    /** Forgets the gathered frame times and restarts {@link RendererStats#frameCount()} and FPS counters at 0. */
    public void resetStats() {
        frameTimes.clear();
        statsFrameCount = 0;
        fps = 0;
        fpsFrames = 0;
        fpsWindowNs = -1;
    }

    /** Whether to keep the time each frame takes, for {@link #getStats()}. Turning it off forgets them. */
    public void setGatherStats(boolean enabled) {
        gatherStats = enabled;
        if (!enabled) {
            frameTimes.clear();
        }
    }

    private void frameDone(long startedNs) {
        double frameMs = (System.nanoTime() - startedNs) / (double) MILLI;
        statsFrameCount++;
        long now = nowNs();
        if (fpsWindowNs < 0) {
            fpsWindowNs = now;
        }
        fpsFrames++;
        long elapsed = now - fpsWindowNs;
        if (elapsed >= SECOND) {
            fps = (int) Math.round(fpsFrames * (double) SECOND / elapsed);
            fpsFrames = 0;
            fpsWindowNs = now;
        }
        if (gatherStats) {
            frameTimes.addLast(frameMs);
            if (frameTimes.size() > options.maxStatSamples()) {
                frameTimes.removeFirst();
            }
        }
        if (debugOverlay && !session.isClosed()) {
            session.updateStats(frameMs, fps, 0);
        }
    }

    /** Switches terminal mouse tracking mode at runtime. */
    public void setMouseTracking(MouseTracking mode) {
        Objects.requireNonNull(mode, "mode");
        if (!session.isClosed()) {
            session.setMouseTracking(mode);
        }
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

    /**
     * Returns the per-app attachment for {@code key}, creating it once with {@code factory} if absent.
     * Any {@link AutoCloseable} attachment is closed when the app closes.
     */
    @SuppressWarnings("unchecked")
    public <T> T attachment(Class<T> key, Function<App, T> factory) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(factory, "factory");
        return (T) attachments.computeIfAbsent(key, ignored -> Objects.requireNonNull(factory.apply(this), "attachment"));
    }

    /** Returns the per-app attachment for {@code key} if present, without creating one. */
    @SuppressWarnings("unchecked")
    public <T> Optional<T> findAttachment(Class<T> key) {
        Objects.requireNonNull(key, "key");
        return Optional.ofNullable((T) attachments.get(key));
    }

    /** Removes the per-app attachment for {@code key}, returning the previous value or {@code null}. */
    @SuppressWarnings("unchecked")
    public <T> T removeAttachment(Class<T> key) {
        Objects.requireNonNull(key, "key");
        return (T) attachments.remove(key);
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
        pendingSpawns.add(future);
        future.whenComplete((ignored, error) -> pendingSpawns.remove(future));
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

    /**
     * Suppresses or restores the terminal cursor across the app (including any focused {@code EditBufferRenderable}),
     * useful while a modal or full-screen overlay covers an active editor without blurring it.
     */
    public void setCursorHidden(boolean hidden) {
        if (this.cursorHidden == hidden) {
            return;
        }
        this.cursorHidden = hidden;
        if (focused != null && !focused.isDestroyed()) {
            focused.syncCursor();
        }
        if (hidden) {
            applyCursorUpdate(CursorUpdate.at(0, 0, false));
        } else if (explicitCursor != null) {
            applyCursorUpdate(explicitCursor);
        }
        requestRender();
    }

    /** Whether app-wide cursor hiding is active. */
    public boolean isCursorHidden() {
        return cursorHidden;
    }

    /** Positions the terminal cursor using 1-based cell coordinates (native code clamps values below 1 to 1). */
    public void setCursorPosition(int x, int y, boolean visible) {
        CursorUpdate update = CursorUpdate.at(x, y, visible);
        explicitCursor = mergeExplicitCursor(update);
        if (!cursorHidden) {
            applyCursorUpdate(update);
        }
        requestRender();
    }

    /** Sets the terminal cursor shape and blink state. */
    public void setCursorStyle(CursorStyle style, boolean blinking) {
        Objects.requireNonNull(style, "style");
        CursorUpdate update = CursorUpdate.NONE.withStyle(style).withBlinking(blinking);
        explicitCursor = mergeExplicitCursor(update);
        if (!cursorHidden) {
            applyCursorUpdate(update);
        }
        requestRender();
    }

    /** Sets the terminal cursor color. */
    public void setCursorColor(Color color) {
        Objects.requireNonNull(color, "color");
        CursorUpdate update = CursorUpdate.NONE.withColor(color);
        explicitCursor = mergeExplicitCursor(update);
        if (!cursorHidden) {
            applyCursorUpdate(update);
        }
        requestRender();
    }

    /** Sets the terminal mouse pointer shape. */
    public void setMousePointer(MousePointer pointer) {
        Objects.requireNonNull(pointer, "pointer");
        CursorUpdate update = CursorUpdate.NONE.withMousePointer(pointer);
        explicitCursor = mergeExplicitCursor(update);
        applyCursorUpdate(update);
        requestRender();
    }

    private CursorUpdate mergeExplicitCursor(CursorUpdate patch) {
        if (explicitCursor == null) {
            return patch;
        }
        return new CursorUpdate(
                patch.position() != null ? patch.position() : explicitCursor.position(),
                patch.style() != null ? patch.style() : explicitCursor.style(),
                patch.blinking() != null ? patch.blinking() : explicitCursor.blinking(),
                patch.color() != null ? patch.color() : explicitCursor.color(),
                patch.mousePointer() != null ? patch.mousePointer() : explicitCursor.mousePointer());
    }

    private void applyCursorUpdate(CursorUpdate update) {
        if (session.isClosed()) {
            return;
        }
        if (inFrame) {
            defer(cx -> {
                if (!closed && !session.isClosed()) {
                    session.setCursor(update);
                }
            });
        } else {
            session.setCursor(update);
        }
    }

    // ---- renderable registry (used by renderables) -------------------------------------------------------------------

    /** A new node number for a renderable. Used by {@link Renderable}'s constructor. */
    public int allocateNum() {
        checkOpen();
        return nextNum++;
    }

    /** Makes a renderable findable by its node number for hit tests. Used by {@link Renderable}'s constructor. */
    public void register(Renderable<?> renderable) {
        if (renderable.app() != this) {
            throw new IllegalArgumentException("the renderable belongs to another app");
        }
        registry.put(renderable.num(), renderable);
    }

    /** Forgets a destroyed renderable. */
    public void unregister(Renderable<?> renderable) {
        registry.remove(renderable.num(), renderable);
        lifecyclePasses.remove(renderable);
        hovered = hovered.stream().filter(w -> w != renderable).toList();
        if (mouseCapture == renderable) {
            mouseCapture = null;
        }
        if (focused == renderable) {
            focused = null;
        }
        selectionSubtreeRemoved(renderable);
    }

    /** The live renderable with node number {@code num}, or {@code null}. */
    public Renderable<?> lookup(int num) {
        return num == 0 ? null : registry.get(num);
    }

    /** Marks the start of a renderable subtree teardown so deferred focus handlers wait until destruction completes. */
    public void beginDestroy() {
        destroyDepth++;
    }

    /** Balances {@link #beginDestroy()} and flushes queued focus/deferred notifications at the outermost level. */
    public void endDestroy() {
        if (destroyDepth > 0) {
            destroyDepth--;
        }
        if (destroyDepth == 0 && dispatchDepth == 0 && !inFrame && !draining && !closed) {
            drainDeferred();
        }
    }

    /** Clears focus, pointer capture, and hover that a removed or hidden subtree held. */
    public void subtreeRemoved(Renderable<?> subtree) {
        if (focused != null && focused.isWithin(subtree)) {
            setFocus(null);
        }
        if (mouseCapture != null && mouseCapture.isWithin(subtree)) {
            mouseCapture = null;
            mouseDragged = false;
        }
        hovered = hovered.stream().filter(renderable -> !renderable.isWithin(subtree)).toList();
        selectionSubtreeRemoved(subtree);
    }

    // ---- control -----------------------------------------------------------------------------------------------------

    /** Asks for a frame. */
    public void requestRender() {
        dirty = true;
    }

    /**
     * Requests continuous rendering at up to {@link #maxFps()} until paired with {@link #dropLive()}, mirroring
     * {@code @opentui/core}'s {@code requestLive()} / {@code dropLive()}.
     */
    public void requestLive() {
        liveRequests++;
        requestRender();
    }

    /** Releases one {@link #requestLive()} hold. */
    public void dropLive() {
        if (liveRequests > 0) {
            liveRequests--;
        }
    }

    /** Whether at least one {@link #requestLive()} hold is active. */
    public boolean isLive() {
        return liveRequests > 0;
    }

    /** Current frame-rate cap in frames per second. */
    public int maxFps() {
        return maxFps;
    }

    /** Updates the frame-rate cap at runtime (clamped to at least 1). */
    public void setMaxFps(int fps) {
        this.maxFps = Math.max(1, fps);
    }

    /** Whether the app wants a frame: something changed, live mode is active, a tick handler is registered, or a filter animates. */
    public boolean needsRender() {
        return dirty || liveRequests > 0 || !tickHandlers.isEmpty() || filters.keySet().stream().anyMatch(Filter::animated);
    }

    /**
     * Returns a future that completes once no frame is pending (immediately if idle, otherwise after the next
     * completed frame), mirroring {@code @opentui/core}'s {@code renderer.idle()}.
     */
    public CompletableFuture<Void> idle() {
        if (closed || (!needsRender() && !inFrame)) {
            return CompletableFuture.completedFuture(null);
        }
        CompletableFuture<Void> waiter = new CompletableFuture<>();
        idleWaiters.add(waiter);
        return waiter;
    }

    private void notifyIdleIfReady() {
        if (idleWaiters.isEmpty() || needsRender()) {
            return;
        }
        List<CompletableFuture<Void>> ready = List.copyOf(idleWaiters);
        idleWaiters.clear();
        for (CompletableFuture<Void> waiter : ready) {
            waiter.complete(null);
        }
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
     * headless apps and tests), defers {@code task} with the terminal untouched. Multiple calls queue in order.
     */
    public void releaseTerminal(Consumer<Cx> task) {
        Objects.requireNonNull(task, "task");
        if (host == null) {
            defer(task);
            return;
        }
        pendingReleases.addLast(task);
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

    // ---- animation ---------------------------------------------------------------------------------------------------

    /**
     * Calls {@code callback} {@code fps} times a second on a clock all subscribers share: ticks are due at multiples of
     * {@code 1 / fps} seconds, so subscribers of one rate tick together. A stalled loop makes one call that covers all the
     * ticks it missed. The app stays live ({@link #isLive()}) while there is a subscriber.
     *
     * @return unsubscribes; safe to run more than once
     */
    public Runnable onAnimationTick(int fps, AnimationTickCallback callback) {
        Objects.requireNonNull(callback, "callback");
        if (fps <= 0) {
            throw new IllegalArgumentException("fps must be positive: " + fps);
        }
        checkOpen();
        if (animationBuckets.isEmpty()) {
            requestLive();
        }
        AnimationBucket bucket = animationBuckets.computeIfAbsent(fps, AnimationBucket::new);
        long now = nowNs();
        // A tick closer than half an interval would come too soon after the subscription: start with the one after.
        long first = bucket.tickAt(now + SECOND / 2 / fps) + 1;
        AnimationSubscriber subscriber = new AnimationSubscriber(callback, first, now);
        bucket.subscribers.add(subscriber);
        scheduleAnimation(bucket);
        return () -> unsubscribeAnimation(bucket, subscriber);
    }

    private void unsubscribeAnimation(AnimationBucket bucket, AnimationSubscriber subscriber) {
        if (!subscriber.active) {
            return;
        }
        subscriber.active = false;
        bucket.subscribers.remove(subscriber);
        if (!bucket.subscribers.isEmpty()) {
            return;
        }
        cancelTimer(bucket.timer);
        if (animationBuckets.remove(bucket.fps, bucket) && animationBuckets.isEmpty()) {
            dropLive();
        }
    }

    private void scheduleAnimation(AnimationBucket bucket) {
        if (bucket.timer != null) {
            cancelTimer(bucket.timer);
        }
        long tick = Long.MAX_VALUE;
        for (AnimationSubscriber subscriber : bucket.subscribers) {
            tick = Math.min(tick, subscriber.nextTick);
        }
        bucket.timer = armTimer(bucket.dueNs(tick), 0, cx -> tickAnimation(cx, bucket));
    }

    private void tickAnimation(Cx cx, AnimationBucket bucket) {
        long now = nowNs();
        long tick = bucket.tickAt(now);
        List<AnimationTick> due = new ArrayList<>();
        for (AnimationSubscriber subscriber : bucket.subscribers) {
            if (subscriber.nextTick <= tick) {
                due.add(new AnimationTick(subscriber, (now - subscriber.lastNs) / (double) MILLI,
                        (int) Math.min(Integer.MAX_VALUE, tick + 1 - subscriber.nextTick)));
                subscriber.nextTick = tick + 1;
                subscriber.lastNs = now;
            }
        }
        // Before the callbacks, so that one that throws does not stop the clock.
        scheduleAnimation(bucket);
        for (AnimationTick entry : due) {
            if (closed) {
                break;
            }
            if (entry.subscriber().active) {
                entry.subscriber().callback.onTick(cx, entry.deltaMs(), entry.ticks(), now / (double) MILLI);
            }
        }
    }

    /** Runs {@code callback} once, at the start of the next frame, and keeps the app live until then. */
    public HandlerId requestAnimationFrame(Consumer<Cx> callback) {
        Objects.requireNonNull(callback, "callback");
        checkOpen();
        HandlerId id = HandlerId.next();
        animationFrames.put(id, callback);
        requestLive();
        return id;
    }

    /** Returns whether {@code id} was waiting for a frame. */
    public boolean cancelAnimationFrame(HandlerId id) {
        if (animationFrames.remove(id) == null) {
            return false;
        }
        dropLive();
        return true;
    }

    private void runAnimationFrames() {
        // Callbacks requested by these wait for the next frame.
        for (HandlerId id : List.copyOf(animationFrames.keySet())) {
            Consumer<Cx> callback = animationFrames.remove(id);
            if (callback == null) {
                continue;
            }
            dropLive();
            dispatchDepth++;
            try {
                callback.accept(new Cx(this));
            } finally {
                dispatchDepth--;
            }
        }
    }

    // ---- lifecycle passes --------------------------------------------------------------------------------------------

    /**
     * Runs {@link Renderable#dispatchLifecyclePass(Cx)} on {@code renderable} in every frame before layout, until
     * {@link #unregisterLifecyclePass(Renderable)} or its destruction. For renderables.
     */
    public void registerLifecyclePass(Renderable<?> renderable) {
        if (renderable.app() != this) {
            throw new IllegalArgumentException("the renderable belongs to another app");
        }
        if (!renderable.isDestroyed()) {
            lifecyclePasses.add(renderable);
        }
    }

    public void unregisterLifecyclePass(Renderable<?> renderable) {
        lifecyclePasses.remove(renderable);
    }

    private void runLifecyclePasses() {
        Set<Renderable<?>> done = new HashSet<>();
        // A pass may register others, which run in this frame too.
        while (!done.containsAll(lifecyclePasses)) {
            for (Renderable<?> renderable : List.copyOf(lifecyclePasses)) {
                if (lifecyclePasses.contains(renderable) && done.add(renderable)) {
                    dispatchDepth++;
                    try {
                        renderable.dispatchLifecyclePass(new Cx(this));
                    } finally {
                        dispatchDepth--;
                    }
                }
            }
        }
    }

    // ---- handlers ----------------------------------------------------------------------------------------------------

    /**
     * Key and paste listeners that run before the focused renderable, as {@code @opentui/core}'s {@code keyInput}. They
     * run after {@link #onKeyCapture} and {@link #onPasteCapture} handlers.
     */
    public KeyInput keyInput() {
        return keyInput;
    }

    /**
     * Runs for keys no focused renderable stopped, before the default Tab and Ctrl+C handling.
     *
     * <p>For listeners that run <em>before</em> the focused renderable, as {@code @opentui/core}'s
     * {@code renderer.keyInput} does, use {@link #keyInput()}. {@code onKey} receives press, repeat, and (when Kitty release reporting is
     * active) release events; use {@link #onKeyPress(BiConsumer)} / {@link #onKeyRelease(BiConsumer)} or
     * {@link KeyEvent#matches(String)} to filter by kind.
     */
    public HandlerId onKey(BiConsumer<Cx, KeyEvent> handler) {
        return keyHandlers.add(handler);
    }

    /** Runs for non-release key events (press and repeat) no focused renderable stopped. */
    public HandlerId onKeyPress(BiConsumer<Cx, KeyEvent> handler) {
        Objects.requireNonNull(handler, "handler");
        return keyHandlers.add((cx, key) -> {
            if (key.kind() != KeyEventKind.RELEASE) {
                handler.accept(cx, key);
            }
        });
    }

    /** Runs for key release events no focused renderable stopped (when Kitty release reporting is enabled). */
    public HandlerId onKeyRelease(BiConsumer<Cx, KeyEvent> handler) {
        Objects.requireNonNull(handler, "handler");
        return keyHandlers.add((cx, key) -> {
            if (key.kind() == KeyEventKind.RELEASE) {
                handler.accept(cx, key);
            }
        });
    }

    /**
     * Runs before any renderable sees a key, newest first, as a dialog's Escape and Tab interception needs. Stopping
     * propagation keeps the key from renderables and the defaults.
     */
    public HandlerId onKeyPrepend(BiConsumer<Cx, KeyEvent> handler) {
        return keyCapture.prepend(handler);
    }

    /**
     * Runs before any renderable and any {@link #keyInput()} listener sees a key, in registration order. Preventing the
     * default keeps the key from renderables and the app's default keys.
     */
    public HandlerId onKeyCapture(BiConsumer<Cx, KeyEvent> handler) {
        return keyCapture.add(handler);
    }

    /** Runs for mouse events no renderable stopped. */
    public HandlerId onMouse(BiConsumer<Cx, MouseEvent> handler) {
        return mouseHandlers.add(handler);
    }

    /** Runs for pastes no focused renderable stopped. */
    public HandlerId onPaste(BiConsumer<Cx, String> handler) {
        return pasteHandlers.add(handler);
    }

    /**
     * Runs before any renderable sees a paste event, newest first. Stopping propagation keeps the paste from focused
     * renderables and {@link #onPaste} handlers.
     */
    public HandlerId onPastePrepend(BiConsumer<Cx, String> handler) {
        return pasteCapture.prepend(handler);
    }

    /** Runs before any renderable sees a paste event, in registration order. */
    public HandlerId onPasteCapture(BiConsumer<Cx, String> handler) {
        return pasteCapture.add(handler);
    }

    /** Runs whenever keyboard focus moves between renderables (either {@code previous} or {@code current} may be {@code null}). */
    public HandlerId onFocusChange(FocusChangeHandler handler) {
        Objects.requireNonNull(handler, "handler");
        return focusChangeHandlers.add((cx, pair) -> handler.onFocusChange(cx, pair[0], pair[1]));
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

    /**
     * Runs during a frame right after the root's Yoga layout solves, before per-node refresh and painting; enables
     * {@link io.github.zchrysaylor.opentui4j.nativeapi.Hooks#LAYOUT_CHANGED} on the root node (and disables it automatically when the last
     * handler is removed).
     *
     * <p>Inside this callback, default {@link Renderable#layout()} ({@code Observation.PUBLIC}) still holds the
     * previous frame's geometry; use {@link Renderable#layout(io.github.zchrysaylor.opentui4j.nativeapi.Observation)} with
     * {@code Observation.PAINT} or {@code Observation.YOGA} to read the newly solved geometry immediately. Mutating
     * layout inside the callback triggers another solve round (bounded by {@code FrameOptions.maxLayoutRounds}).
     */
    public HandlerId onLayoutChange(LayoutChangeHandler handler) {
        Objects.requireNonNull(handler, "handler");
        root.enableLayoutChangedHook();
        return layoutChangeHandlers.add((cx, size) -> handler.onLayoutChange(cx, size[0], size[1]));
    }

    /** Runs when the terminal window gains ({@code true}) or loses focus. */
    public HandlerId onTerminalFocus(BiConsumer<Cx, Boolean> handler) {
        return terminalFocusHandlers.add(handler);
    }

    /** Runs when the terminal's detected dark/light color scheme changes via {@link #applyThemeMode(ThemeMode)}. */
    public HandlerId onThemeModeChange(BiConsumer<Cx, ThemeMode> handler) {
        return themeModeHandlers.add(handler);
    }

    /** Runs before every frame; while any is registered, the app paints continuously at up to its frame rate. */
    public HandlerId onTick(BiConsumer<Cx, Tick> handler) {
        HandlerId id = tickHandlers.add(handler);
        requestRender();
        return id;
    }

    public boolean removeHandler(HandlerId id) {
        // Ids are unique across lists, so at most one list holds it.
        if (layoutChangeHandlers.remove(id)) {
            if (layoutChangeHandlers.isEmpty() && !root.isDestroyed()) {
                root.disableLayoutChangedHook();
            }
            return true;
        }
        for (Handlers<?> handlers : allHandlers()) {
            if (handlers.remove(id)) {
                return true;
            }
        }
        return false;
    }

    private List<Handlers<?>> allHandlers() {
        return List.of(keyInput.keys, keyInput.pastes, keyCapture, keyHandlers, mouseHandlers, pasteCapture, pasteHandlers, focusChangeHandlers,
                selectionHandlers, stderrHandlers, resizeHandlers, layoutChangeHandlers, terminalFocusHandlers,
                themeModeHandlers, tickHandlers);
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
            dispatchDepth++;
            try {
                done.onDone().accept(new Cx(this), done.outcome());
            } finally {
                dispatchDepth--;
            }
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
        for (Renderable<?> renderable : selection.touched) {
            if (renderable.isDestroyed()) {
                continue;
            }
            String text = renderable.selectedText();
            if (text == null || text.isEmpty()) {
                continue;
            }
            Rect rect = renderable.layout();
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

    /** Resets multi-click streak tracking without clearing an active selection (used by headless test clicks). */
    public void resetClickStreak() {
        lastClickCount = 0;
        lastClickNs = Long.MIN_VALUE;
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
            for (Renderable<?> renderable : current.touched) {
                if (!renderable.isDestroyed()) {
                    renderable.dispatchClearSelection();
                }
            }
            requestRender();
        }
    }

    private void selectionSubtreeRemoved(Renderable<?> subtree) {
        if (selection == null) {
            return;
        }
        if (selection.anchor.isDestroyed() || selection.anchor.isWithin(subtree)) {
            clearSelection();
            return;
        }
        List<Renderable<?>> kept = new ArrayList<>(selection.touched.size());
        for (Renderable<?> renderable : selection.touched) {
            if (renderable.isDestroyed() || renderable.isWithin(subtree)) {
                if (!renderable.isDestroyed()) {
                    renderable.dispatchClearSelection();
                }
            } else {
                kept.add(renderable);
            }
        }
        selection.touched = kept;
        selection.containers.removeIf(c -> c.isDestroyed() || c.isWithin(subtree));
    }

    private boolean selectionMouse(MouseEvent event, Renderable<?> hit) {
        if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT) {
            boolean ctrl = event.modifiers().contains(Modifiers.CTRL);
            if (selection != null) {
                selection.dragging = ctrl;
            }
            if (ctrl && !isSelecting()) {
                return false;
            }
            if (!ctrl) {
                Renderable<?> selectable = findSelectable(hit);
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

    private void finishSelectionDrag(MouseEvent event, Renderable<?> hit) {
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

    private static Renderable<?> findSelectable(Renderable<?> hit) {
        for (Renderable<?> current = hit; current != null; current = current.parent()) {
            if (current.isSelectable()) {
                return current;
            }
        }
        return null;
    }

    private SelectionUnit clickUnit(Renderable<?> renderable, int x, int y) {
        long now = nowNs();
        int count = lastClickCount > 0 && lastClickRenderable == renderable.num()
                && now - lastClickNs <= CLICK_REPEAT_NS
                && Math.abs(lastClickX - x) <= 1 && Math.abs(lastClickY - y) <= 1
                ? Math.min(3, lastClickCount + 1)
                : 1;
        lastClickNs = now;
        lastClickX = x;
        lastClickY = y;
        lastClickRenderable = renderable.num();
        lastClickCount = count;
        return switch (count) {
            case 1 -> SelectionUnit.CELL;
            case 2 -> SelectionUnit.WORD;
            default -> SelectionUnit.LINE;
        };
    }

    private void startSelection(Renderable<?> renderable, int x, int y, SelectionUnit unit) {
        clearSelectionState();
        Renderable<?> container = renderable.parent() != null ? renderable.parent() : root;
        selection = new TextSelection(renderable, x, y, unit, container);
        notifySelection();
    }

    private void updateSelection(Renderable<?> hit, int x, int y) {
        if (selection == null) {
            return;
        }
        selection.start = false;
        selection.focusX = x;
        selection.focusY = y;
        if (!selection.containers.isEmpty()) {
            Renderable<?> top = selection.containers.get(selection.containers.size() - 1);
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
        Renderable<?> container = selection.containers.isEmpty()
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
        List<Renderable<?>> touched = new ArrayList<>();
        visitSelectable(container, ax, ay, fx, fy, extend, selection.unit, left, top, right, bottom, touched);
        for (Renderable<?> previous : selection.touched) {
            if (!previous.isDestroyed() && !touched.contains(previous)) {
                previous.dispatchClearSelection();
            }
        }
        selection.touched = touched;
        requestRender();
    }

    private static void visitSelectable(Renderable<?> container, int ax, int ay, int fx, int fy, boolean extend,
            SelectionUnit unit, int left, int top, int right, int bottom, List<Renderable<?>> touched) {
        for (Renderable<?> child : container.children()) {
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
        return armTimer(nowNs() + Math.max(0, delay.toNanos()), intervalNs, callback);
    }

    private TimerId armTimer(long dueNs, long intervalNs, Consumer<Cx> callback) {
        TimerId id = TimerId.next();
        timers.add(new Timer(id, dueNs, intervalNs, callback));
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
            dispatchDepth++;
            try {
                timer.callback.accept(new Cx(this));
            } finally {
                dispatchDepth--;
            }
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

    /** Runs deferred tasks, including ones they defer. Re-entrant calls return immediately so the outer drain continues in order. */
    public void drainDeferred() {
        if (draining) {
            return;
        }
        draining = true;
        try {
            for (int round = 0; round < TURN_WORK_MAX && !deferred.isEmpty(); round++) {
                deferred.poll().accept(new Cx(this));
            }
        } finally {
            draining = false;
        }
    }

    /** Runs work posted through {@link #proxy()}. */
    public void drainProxy() {
        for (int round = 0; round < TURN_WORK_MAX; round++) {
            Consumer<Cx> action = proxy.poll();
            if (action == null) {
                break;
            }
            dispatchDepth++;
            try {
                action.accept(new Cx(this));
            } finally {
                dispatchDepth--;
            }
            drainDeferred();
        }
    }

    // ---- focus -------------------------------------------------------------------------------------------------------

    /**
     * Focuses {@code renderable} if it is focusable, attached, visible, and live; {@code null} blurs.
     * Focus notifications ({@link Renderable#onFocus} and {@link #onFocusChange}) run in FIFO order after the current
     * event or frame; if focus changes multiple times in one turn, {@link #focused()} already reflects the latest
     * focus target when earlier notifications run.
     */
    public void focus(Renderable<?> renderable) {
        if (renderable == null) {
            blur();
            return;
        }
        if (renderable.app() != this || renderable.isDestroyed() || !renderable.isFocusable()
                || !renderable.isAttached() || !renderable.isShown()) {
            return;
        }
        setFocus(renderable);
    }

    /** Removes keyboard focus from every renderable. */
    public void blur() {
        setFocus(null);
    }

    public Renderable<?> focused() {
        return focused;
    }

    /** Moves focus to the next focusable, visible renderable in tree order, wrapping around. */
    public void focusNext() {
        stepFocus(true);
    }

    public void focusPrevious() {
        stepFocus(false);
    }

    private void stepFocus(boolean forward) {
        List<Renderable<?>> order = focusOrder();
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

    /** The focusable, visible renderables under the root, in tree order. */
    public List<Renderable<?>> focusOrder() {
        List<Renderable<?>> order = new ArrayList<>();
        visitFocus(root, order);
        return order;
    }

    private static void visitFocus(Renderable<?> renderable, List<Renderable<?>> order) {
        if (!renderable.isVisible() || renderable.isDestroyed()) {
            return;
        }
        if (renderable.isFocusable()) {
            order.add(renderable);
        }
        for (Renderable<?> child : renderable.children()) {
            visitFocus(child, order);
        }
    }

    private void setFocus(Renderable<?> next) {
        Renderable<?> previous = focused;
        if (previous == next) {
            return;
        }
        if (previous != null && !previous.isDestroyed() && !previous.node().isClosed()) {
            previous.node().setFocus(false);
        }
        focused = next;
        if (next != null) {
            next.node().setFocus(true);
            if (cursorHidden) {
                next.syncCursor();
            }
        }
        requestRender();
        // Notify after the current event, so a focus handler never runs inside another renderable's handler; each
        // gets its own event flow.
        defer(cx -> {
            if (previous != null && !previous.isDestroyed()) {
                previous.dispatchFocus(new Cx(this), false);
            }
            if (next != null && !next.isDestroyed()) {
                next.dispatchFocus(new Cx(this), true);
            }
            if (!focusChangeHandlers.isEmpty()) {
                focusChangeHandlers.emit(new Cx(this), new Renderable<?>[] {previous, next});
            }
        });
        if (dispatchDepth == 0 && !inFrame && !draining && destroyDepth == 0 && !closed) {
            drainDeferred();
        }
    }

    // ---- hit testing and hover ---------------------------------------------------------------------------------------

    /** The renderable presented at a cell in the last completed frame, or {@code null}. */
    public Renderable<?> renderableAt(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return null;
        }
        Renderable<?> renderable = lookup(session.hitTest(x, y));
        return renderable == null || renderable.isDestroyed() ? null : renderable;
    }

    /** The hyperlink id presented at a cell in the last completed frame, or 0. */
    public int getLinkIdAt(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? 0 : session.getLinkId(x, y);
    }

    /** The URL of the hyperlink presented at a cell in the last completed frame. */
    public Optional<String> getLinkAt(int x, int y) {
        return context.getLinkUrl(getLinkIdAt(x, y));
    }

    /** The hovered renderables, innermost first. */
    public List<Renderable<?>> hovered() {
        return hovered;
    }

    /** The renderable that holds the pointer while a button pressed on it is down, or {@code null}. */
    public Renderable<?> mouseCapture() {
        return mouseCapture;
    }

    /** The renderable and its ancestors, nearest first. */
    private static List<Renderable<?>> path(Renderable<?> renderable) {
        List<Renderable<?>> path = new ArrayList<>();
        for (Renderable<?> current = renderable; current != null; current = current.parent()) {
            path.add(current);
        }
        return path;
    }

    private void updateHover(Renderable<?> target) {
        List<Renderable<?>> next = target == null ? List.of() : path(target);
        List<Renderable<?>> previous = hovered;
        hovered = List.copyOf(next);
        // Enter and leave do not bubble: each renderable's notification has its own event flow.
        for (Renderable<?> renderable : previous) {
            if (!next.contains(renderable) && !renderable.isDestroyed()) {
                renderable.dispatchHover(new Cx(this), false);
            }
        }
        for (Renderable<?> renderable : next.reversed()) {
            if (!previous.contains(renderable)) {
                renderable.dispatchHover(new Cx(this), true);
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
        keyInput.keys.emit(cx, key);
        if (!cx.isStopped() && !cx.isDefaultPrevented()) {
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
        pasteCapture.emit(cx, text);
        keyInput.pastes.emit(cx, text);
        if (!cx.isStopped() && !cx.isDefaultPrevented()) {
            bubble(focused, cx, (renderable, c) -> renderable.dispatchPaste(c, text));
        }
        if (!cx.isStopped()) {
            pasteHandlers.emit(cx, text);
        }
    }

    /**
     * Runs {@code step} on {@code from} and its ancestors, nearest first, until one stops propagation. Returns whether
     * propagation stopped; with no {@code from}, whether it already had.
     */
    private static boolean bubble(Renderable<?> from, Cx cx, BiConsumer<Renderable<?>, Cx> step) {
        if (from != null) {
            for (Renderable<?> renderable : path(from)) {
                step.accept(renderable, cx);
                if (cx.isStopped()) {
                    return true;
                }
            }
        }
        return cx.isStopped();
    }

    private void dispatchMouse(MouseEvent event) {
        Renderable<?> hit = renderableAt(event.x(), event.y());
        Renderable<?> captured = mouseCapture != null && !mouseCapture.isDestroyed() ? mouseCapture : null;
        boolean scroll = event.isScroll();
        boolean selectionHandled = selectionMouse(event, hit);
        Renderable<?> target = scroll ? (hit != null ? hit : focused) : switch (event.kind()) {
            case DRAG, UP -> captured != null ? captured : hit;
            default -> hit;
        };
        if (!scroll) {
            updateHover(hit);
        }
        if (event.kind() == MouseEventKind.DOWN) {
            mouseCapture = target;
            mouseDragged = false;
        } else if (event.kind() == MouseEventKind.DRAG && captured != null) {
            mouseDragged = true;
        }
        Cx cx = new Cx(this, target);
        if (!bubble(target, cx, (renderable, c) -> renderable.dispatchMouse(c, event))) {
            mouseHandlers.emit(cx, event);
        }
        if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT && !cx.isDefaultPrevented()) {
            if (!event.modifiers().contains(Modifiers.CTRL) && !selectionHandled && selection != null) {
                clearSelection();
            }
            if (options.focusOnClick() && target != null && target.isAttached()) {
                // Handlers may have detached the target; only a renderable still in the tree takes focus.
                for (Renderable<?> renderable : path(target)) {
                    if (renderable.isFocusable() && renderable.isShown()) {
                        setFocus(renderable);
                        break;
                    }
                }
            }
        }
        if (event.kind() == MouseEventKind.UP) {
            boolean wasDragged = mouseDragged && captured != null;
            mouseCapture = null;
            mouseDragged = false;
            finishSelectionDrag(event, hit);
            if (wasDragged) {
                if (!captured.isDestroyed()) {
                    MouseEvent dragEnd = new MouseEvent(MouseEventKind.DRAG_END, event.button(), event.x(), event.y(),
                            event.modifiers());
                    Cx endCx = new Cx(this, captured);
                    if (!bubble(captured, endCx, (r, c) -> r.dispatchMouse(c, dragEnd))) {
                        mouseHandlers.emit(endCx, dragEnd);
                    }
                }
                if (hit != null && !hit.isDestroyed()) {
                    MouseEvent drop = new MouseEvent(MouseEventKind.DROP, event.button(), event.x(), event.y(),
                            event.modifiers());
                    Cx dropCx = new Cx(this, hit);
                    if (!bubble(hit, dropCx, (r, c) -> r.dispatchMouse(c, drop))) {
                        mouseHandlers.emit(dropCx, drop);
                    }
                }
            }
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

    /** Removes every post-processing filter. */
    public void clearFilters() {
        if (!filters.isEmpty()) {
            filters.clear();
            requestRender();
        }
    }

    public List<Filter> filters() {
        return List.copyOf(filters.keySet());
    }

    private void postProcess(Draft draft) {
        if (filters.isEmpty()) {
            return;
        }
        draft.withNextBuffer(this::applyFilters);
    }

    private void applyFilters(Filter.Surface surface) {
        long now = nowNs();
        for (Filter filter : List.copyOf(filters.keySet())) {
            if (closed) {
                break;
            }
            Long last = filters.get(filter);
            if (last == null) {
                continue;
            }
            double elapsedMs = 0;
            if (filter.animated()) {
                elapsedMs = last < 0 ? 0 : (now - last) / (double) MILLI;
                filters.put(filter, now);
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
        dispatchDepth++;
        try {
            tickHandlers.emit(new Cx(this), new Tick(tickFrame, delta, (now - firstTickNs) / (double) MILLI));
        } finally {
            dispatchDepth--;
        }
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
        runAnimationFrames();
        drainDeferred();
        runLifecyclePasses();
        dirty = false;
        frameNumber++;
        long now = nowNs();
        frameDeltaMs = lastFrameNs < 0 ? 0 : (now - lastFrameNs) / (double) MILLI;
        lastFrameNs = now;
        FrameOptions frameOptions = FrameOptions.DEFAULT.withBackground(backgroundColor())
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
            case HostRequest.Update update -> withRenderable(update.num(), r -> r.dispatchUpdate(new Cx(this), frameDeltaMs));
            case HostRequest.Resize resize -> withRenderable(resize.num(),
                    r -> r.dispatchResize(new Cx(this), resize.width(), resize.height()));
            case HostRequest.LayoutChanged changed -> {
                if (!layoutChangeHandlers.isEmpty()) {
                    layoutChangeHandlers.emit(new Cx(this), new int[] {changed.width(), changed.height()});
                }
            }
            case HostRequest.Scroll scroll -> withRenderable(scroll.num(), r -> r.dispatchScroll(new Cx(this)));
            case HostRequest.Record record -> {
                for (PaintSlot slot : record.slots()) {
                    for (RecordPhase phase : RecordPhase.values()) {
                        if (slot.hooks().contains(paintHook(phase))) {
                            // Each phase looks the renderable up again: an earlier one may have destroyed it.
                            withRenderable(slot.num(), r -> r.dispatchPaint(
                                    new Painter(record.recorder(), slot, phase, context, method)));
                        }
                    }
                }
            }
        }
    }

    private static Hooks paintHook(RecordPhase phase) {
        return switch (phase) {
            case BEFORE -> Hooks.RENDER_BEFORE;
            case BODY -> Hooks.RENDER_SELF;
            case AFTER -> Hooks.RENDER_AFTER;
        };
    }

    /** Runs {@code action} on the live renderable numbered {@code num}, if there is one. */
    private void withRenderable(int num, Consumer<Renderable<?>> action) {
        Renderable<?> renderable = lookup(num);
        if (renderable != null) {
            action.accept(renderable);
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
        long started = System.nanoTime();
        RenderOutcome outcome = markSkipped(host.present(paint()));
        frameDone(started);
        drainDeferred();
        notifyIdleIfReady();
        return outcome.accepted();
    }

    /** A skipped frame painted nothing: keep wanting one. Returns {@code outcome}. */
    private RenderOutcome markSkipped(RenderOutcome outcome) {
        if (outcome == RenderOutcome.SKIPPED) {
            dirty = true;
        }
        return outcome;
    }

    private final Map<HandlerId, Consumer<Capture>> captureListeners = new LinkedHashMap<>();

    /** Subscribes to every headless frame capture right after it is presented. */
    public HandlerId onCapture(Consumer<Capture> listener) {
        Objects.requireNonNull(listener, "listener");
        HandlerId id = HandlerId.next();
        captureListeners.put(id, listener);
        return id;
    }

    /** Removes a capture listener added with {@link #onCapture(Consumer)}. */
    public boolean removeCaptureListener(HandlerId id) {
        return id != null && captureListeners.remove(id) != null;
    }

    /**
     * Paints and presents a headless frame now, completing its output, and returns the presented cells. Hit tests
     * see the frame immediately after.
     */
    public Capture renderCapture() {
        if (!headless) {
            throw new IllegalStateException("renderCapture is for headless apps; use renderFrame");
        }
        long started = System.nanoTime();
        markSkipped(paint().commit(false));
        completeHeadlessOutput();
        frameDone(started);
        lastCapture = session.capturePresented();
        if (!captureListeners.isEmpty()) {
            for (Consumer<Capture> listener : List.copyOf(captureListeners.values())) {
                if (closed) {
                    break;
                }
                listener.accept(lastCapture);
            }
        }
        drainDeferred();
        notifyIdleIfReady();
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
        running = true;
        try {
            if (headless) {
                runHeadless();
            } else {
                runInteractive();
            }
        } finally {
            running = false;
            close();
        }
    }

    private long frameIntervalNs() {
        return 1_000_000_000L / Math.max(1, maxFps);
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
            host.onReply(this::terminalReply);
            width = host.size().width();
            height = host.size().height();
            if (title != null) {
                session.setTitle(title);
            }
            terminalActivated();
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
        long lastFrame = Long.MIN_VALUE;
        List<Event> events = new ArrayList<>();
        while (true) {
            for (int i = 0; i < events.size(); i++) {
                if (quit || suspendRequested || !pendingReleases.isEmpty()) {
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
                terminalActivated();
                continue;
            }
            if (!pendingReleases.isEmpty()) {
                Consumer<Cx> task = pendingReleases.pollFirst();
                host.release(events, () -> {
                    task.accept(new Cx(this));
                    return null;
                });
                terminalActivated();
                drainDeferred();
                continue;
            }
            long interval = frameIntervalNs();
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
        long lastFrame = Long.MIN_VALUE;
        try {
            while (true) {
                drainProxy();
                fireTimers();
                drainDeferred();
                if (quit) {
                    return;
                }
                long interval = frameIntervalNs();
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

    /**
     * Tears down renderables and handlers, then closes the host, Session, and Context. Idempotent.
     * If called from inside a handler while {@link #run()} is executing, signals {@link #quit()} so teardown runs
     * cleanly once the loop exits.
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        if (running) {
            quit();
            return;
        }
        closed = true;
        quit = true;
        proxy.close();
        if (spawner != null) {
            spawner.shutdownNow();
            spawner = null;
        }
        for (CompletableFuture<?> future : List.copyOf(pendingSpawns)) {
            future.cancel(false);
        }
        pendingSpawns.clear();
        for (CompletableFuture<Void> waiter : List.copyOf(idleWaiters)) {
            waiter.complete(null);
        }
        idleWaiters.clear();
        for (Object attachment : List.copyOf(attachments.values())) {
            if (attachment instanceof AutoCloseable closeable) {
                try {
                    closeable.close();
                } catch (Exception ignored) {
                }
            }
        }
        attachments.clear();
        focused = null;
        mouseCapture = null;
        mouseDragged = false;
        hovered = List.of();
        selection = null;
        pendingReleases.clear();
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
        if (paletteQuery != null) {
            paletteQuery.future.cancel(false);
            paletteQuery = null;
        }
        animationFrames.clear();
        filters.clear();
        for (Handlers<?> handlers : allHandlers()) {
            handlers.clear();
        }
        RuntimeException failure = null;
        try {
            if (!session.isClosed()) {
                root.destroy();
                for (Renderable<?> renderable : List.copyOf(registry.values())) {
                    renderable.destroy();
                }
            }
        } catch (RuntimeException error) {
            failure = error;
        }
        animationBuckets.clear();
        lifecyclePasses.clear();
        liveRequests = 0;
        timers.clear();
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
