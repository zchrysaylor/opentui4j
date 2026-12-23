package io.github.zchrysaylor.opentui4j.host;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.Status;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.Expectations;
import io.github.zchrysaylor.opentui4j.input.InputItem;
import io.github.zchrysaylor.opentui4j.input.InputParser;
import io.github.zchrysaylor.opentui4j.input.TerminalReply;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.PumpResult;
import io.github.zchrysaylor.opentui4j.nativeapi.RenderOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionState;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalState;
import io.github.zchrysaylor.opentui4j.split.SplitFooter;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import io.github.zchrysaylor.opentui4j.term.Terminal;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Drives a native {@link Session} on the process's own terminal, as the Rust crate's {@code Host} does: raw mode,
 * terminal setup and restoration, output delivery, input parsing, capability replies, and resizes.
 *
 * <p>Single-threaded: use it from the thread that created it, except {@link #wake()}, which any thread may call.
 */
public final class Host implements AutoCloseable {
    private static final int PUMP_BUDGET = 64;
    private static final int FLUSH_STEPS_MAX = 1024;
    private static final int OUTPUT_BYTES_PER_DRAIN = 256 * 1024;
    private static final int READ_BYTES_MAX = 64 * 1024;
    /** Close timeouts a whole close or mode change may take, as Core caps its close. */
    private static final int CLOSE_CAP_TIMEOUTS = 10;

    private final Terminal terminal;
    private final Context context;
    private final Session session;
    private final boolean ownsSession;
    private final InputParser parser;
    private final List<InputItem> inputs = new ArrayList<>();
    private final byte[] readBuffer = new byte[READ_BYTES_MAX];
    private final long clockOrigin = System.nanoTime();
    private final long closeTimeoutNs;
    private final int renderCellsMax;
    /** The Session's split footer, with {@link HostOptions#splitFooter()}; else {@code null}. */
    private final SplitFooter split;

    /** The terminal size in cells; the renderer's is {@link #size()}. */
    private TerminalSize size;
    private TerminalSize pendingResize;
    private long pumpDeadlineNs;
    private boolean pumpAgain;
    private boolean outputBlocked;
    private boolean forceNextFrame = true;
    private boolean inputClosed;
    private long capabilityUntilNs;
    private boolean expectingReplies;
    private long bytesDelivered;
    private ThemeMode detectedThemeMode;
    private Consumer<byte[]> replyListener;
    private boolean closed;

    private Host(Terminal terminal, Session session, boolean ownsSession, TerminalSize size, HostOptions options,
            SplitFooter split) {
        this.terminal = terminal;
        this.session = session;
        this.context = session.context();
        this.ownsSession = ownsSession;
        this.parser = new InputParser(session);
        this.size = size;
        this.closeTimeoutNs = Math.max(1, options.closeTimeout().toNanos());
        this.renderCellsMax = options.context().renderCellsMax();
        this.split = split;
    }

    // ---- creation ----------------------------------------------------------------------------------------------------

    /**
     * Takes over the terminal: opens it in raw mode, creates a Context and Session with a renderer at its size, sets
     * the terminal up, and flushes the setup output. {@link #close()} restores it and releases the Session.
     */
    public static Host start(HostOptions options) {
        Objects.requireNonNull(options, "options");
        Session session = newSession(options, fit(Terminal.querySize(), options.context().renderCellsMax()));
        try {
            return attach(session, options, true);
        } catch (RuntimeException error) {
            Context context = session.context();
            session.close();
            context.close();
            throw error;
        }
    }

    public static Host start() {
        return start(HostOptions.DEFAULT);
    }

    /**
     * Creates a Context and Session with a renderer of {@code size} and the forwarded environment, without touching
     * the terminal. {@link #attach(Session, HostOptions, boolean)} takes over the terminal for it later.
     */
    public static Session newSession(HostOptions options, TerminalSize size) {
        Context context = Context.create(options.context());
        try {
            Session session = Session.create(context, options.session());
            TerminalSize renderer = rendererSize(size, options);
            session.attachRenderer(renderer.width(), renderer.height(), options.remote(),
                    forwardedEnvironment(options.forwardedEnvNames()));
            splitFooter(session, size, options);
            return session;
        } catch (RuntimeException error) {
            context.close();
            throw error;
        }
    }

    /** The forwarded variables that are set, in the order named. */
    public static Map<String, String> forwardedEnvironment(List<String> names) {
        Map<String, String> environment = new LinkedHashMap<>();
        Map<String, String> process = System.getenv();
        for (String name : names) {
            String value = process.get(name);
            if (value != null) {
                environment.put(name, value);
            }
        }
        return environment;
    }

    /** Whether the process's terminal is a tmux, GNU Screen, or Zellij pane. */
    public static boolean inMultiplexer() {
        for (String name : new String[] {"TMUX", "STY", "ZELLIJ"}) {
            String value = System.getenv(name);
            if (value != null && !value.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Takes over the terminal for a Session with an attached renderer: raw mode, a renderer resized to the terminal,
     * terminal setup, and input parsing. Restores the terminal if a step fails. With {@code ownsSession}, closing
     * the host also closes the Session and its Context.
     */
    public static Host attach(Session session, HostOptions options, boolean ownsSession) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(options, "options");
        Terminal terminal = Terminal.open();
        Host host = null;
        try {
            TerminalSize size = fit(terminal.size(), options.context().renderCellsMax());
            fitRenderer(session, size, options);
            SplitFooter split = splitFooter(session, size, options);
            host = new Host(terminal, session, ownsSession, size, options, split);
            TerminalOptions setup = options.terminal();
            if (split != null) {
                // The footer lives on the main screen, below the scrollback.
                setup = setup.withAlternateScreen(false);
            }
            if (inMultiplexer() && !setup.hostMultiplexer()) {
                setup = new TerminalOptions(setup.alternateScreen(), setup.mouse(), setup.clearOnClose(),
                        setup.kittyKeyboard(), true);
            }
            session.setupTerminal(setup);
            host.capabilityUntilNs = host.nowNs() + Math.max(0, options.capabilityWindow().toNanos());
            host.driveUntil(TerminalState.ACTIVE);
            if (split != null) {
                split.setupDone();
            }
            host.expectReplies(host.nowNs());
            host.flush();
            return host;
        } catch (RuntimeException error) {
            if (host != null) {
                try {
                    host.restore();
                } catch (RuntimeException suppressed) {
                    error.addSuppressed(suppressed);
                } finally {
                    host.parser.close();
                }
            } else {
                terminal.close();
            }
            throw error;
        }
    }

    /** The renderer size for a terminal of {@code size} cells: the footer's rows with a split footer. */
    private static TerminalSize rendererSize(TerminalSize size, HostOptions options) {
        return options.splitFooter() == null ? size : SplitFooter.rendererSizeFor(size, options.splitFooter());
    }

    /** The Session's split footer for a terminal of {@code size}, created when options ask for one and it has none. */
    private static SplitFooter splitFooter(Session session, TerminalSize size, HostOptions options) {
        if (options.splitFooter() == null) {
            return null;
        }
        var existing = SplitFooter.of(session);
        if (existing.isPresent()) {
            existing.get().attached(size);
            return existing.get();
        }
        return SplitFooter.create(session, size, options.splitFooter());
    }

    /** Resizes the renderer to fit a terminal of {@code size} unless it already has that size. */
    private static void fitRenderer(Session session, TerminalSize size, HostOptions options) {
        // A footer whose height changed since the Session was created keeps that height, as Core's renderer does.
        var footer = options.splitFooter() == null ? Optional.<SplitFooter>empty() : SplitFooter.of(session);
        TerminalSize target = footer.isPresent()
                ? SplitFooter.rendererSizeFor(size, footer.get().footerHeight())
                : rendererSize(size, options);
        var renderer = session.rendererState();
        if (renderer.width() != target.width() || renderer.height() != target.height()) {
            session.resize(target.width(), target.height());
        }
    }

    private static TerminalSize fit(TerminalSize size, int cellsMax) {
        int width = Math.max(1, size.width());
        int height = Math.max(1, size.height());
        if ((long) width * height > cellsMax) {
            height = Math.max(1, cellsMax / width);
            if ((long) width * height > cellsMax) {
                width = Math.max(1, cellsMax);
                height = 1;
            }
        }
        return new TerminalSize(width, height);
    }

    // ---- accessors ---------------------------------------------------------------------------------------------------

    public Context context() {
        return context;
    }

    public Session session() {
        return session;
    }

    public Terminal terminal() {
        return terminal;
    }

    /** The renderer size in cells: the terminal's, or with a split footer, the footer's rows. */
    public TerminalSize size() {
        return split == null ? size : split.rendererSize();
    }

    /** The terminal size in cells. */
    public TerminalSize terminalSize() {
        return size;
    }

    /** The split footer, when {@link HostOptions#splitFooter()} is set. */
    public Optional<SplitFooter> splitFooter() {
        return Optional.ofNullable(split);
    }

    /** Wakes a {@link #poll(long, List)} in progress, or the next one. Safe from any thread. */
    public void wake() {
        terminal.wake();
    }

    /** Whether the host needs a frame for its own work, such as a repaint after a capability reply or resize. */
    public boolean wantsFrame() {
        return forceNextFrame || (split != null && split.wantsFrame());
    }

    /** Makes the next presented frame repaint every cell. */
    public void forceRedraw() {
        forceNextFrame = true;
    }

    /** Whether the terminal stopped taking output; {@link #poll} also wakes once it takes more. */
    public boolean outputBlocked() {
        return outputBlocked;
    }

    /** The latest terminal color-scheme mode observed since the last call, or {@code null}. */
    public ThemeMode takeThemeMode() {
        ThemeMode mode = detectedThemeMode;
        detectedThemeMode = null;
        return mode;
    }

    /** Monotonic nanoseconds since the host started, never zero. */
    public long nowNs() {
        return Math.max(1, System.nanoTime() - clockOrigin);
    }

    // ---- frames ------------------------------------------------------------------------------------------------------

    /**
     * Whether a frame can be painted and presented now: the terminal is active, no resize is waiting, and the previous
     * frame's output has been delivered.
     */
    public boolean canRender() {
        if (closed || pendingResize != null || (split != null && split.frameDelayNs() > 0)) {
            return false;
        }
        return session.terminalState() == TerminalState.ACTIVE && !session.rendererState().framePending();
    }

    /** Commits a painted frame and starts delivering it without blocking. */
    public RenderOutcome present(Draft draft) {
        boolean force = forceNextFrame;
        forceNextFrame = false;
        RenderOutcome outcome;
        try {
            outcome = split != null ? split.present(draft, force) : draft.commit(force);
        } catch (RuntimeException error) {
            forceNextFrame |= force;
            throw error;
        }
        if (!outcome.accepted()) {
            forceNextFrame |= force;
        }
        flush();
        return outcome;
    }

    // ---- output ------------------------------------------------------------------------------------------------------

    /** Pumps native work and delivers output until it is idle, waiting on a deadline, or stdout is full. */
    private void flush() {
        pumpDeadlineNs = 0;
        pumpAgain = false;
        outputBlocked = false;
        for (int step = 0; step < FLUSH_STEPS_MAX; step++) {
            PumpResult result = session.pump(nowNs(), PUMP_BUDGET);
            switch (result.kind()) {
                case IDLE, CLOSED -> {
                    settleSplit();
                    return;
                }
                case AGAIN -> { }
                case WAIT_UNTIL -> {
                    pumpDeadlineNs = result.deadlineNs();
                    settleSplit();
                    return;
                }
                case OUTPUT_PENDING -> {
                    int written = session.drainStdout(OUTPUT_BYTES_PER_DRAIN);
                    if (written <= 0) {
                        outputBlocked = true;
                        return;
                    }
                    bytesDelivered += written;
                }
            }
        }
        pumpAgain = true;
    }

    /** Completes the scrollback snapshots of a presented split frame. */
    private void settleSplit() {
        if (split != null && session.sessionState() == SessionState.OPEN) {
            split.settle();
        }
    }

    /** Writes queued scrollback snapshots without a footer frame, before close, as Core does. */
    private void drainSplit() {
        if (split == null) {
            return;
        }
        Progress progress = new Progress();
        while (true) {
            flush();
            switch (split.drain()) {
                case DONE -> {
                    return;
                }
                case SUBMITTED -> {
                    continue;
                }
                case WAIT -> { }
            }
            if (progress.expired()) {
                throw OpenTuiException.usage("scrollback output did not drain");
            }
            waitForOutput(progress.untilNs());
        }
    }

    /** Tracks a bounded wait that only expires after {@code closeTimeout} without output, capped in all. */
    private final class Progress {
        private final long capNs;
        private long stallUntilNs;
        private long bytes;

        Progress() {
            long now = nowNs();
            capNs = now + saturatingMul(closeTimeoutNs, CLOSE_CAP_TIMEOUTS);
            stallUntilNs = now + closeTimeoutNs;
            bytes = bytesDelivered;
        }

        boolean expired() {
            long now = nowNs();
            if (bytesDelivered != bytes) {
                bytes = bytesDelivered;
                stallUntilNs = now + closeTimeoutNs;
            }
            return now >= stallUntilNs || now >= capNs;
        }

        void extend() {
            stallUntilNs = nowNs() + closeTimeoutNs;
        }

        long untilNs() {
            return Math.min(stallUntilNs, capNs);
        }
    }

    private static long saturatingMul(long value, int factor) {
        long result = value * factor;
        return value != 0 && result / factor != value ? Long.MAX_VALUE : result;
    }

    private void driveUntil(TerminalState state) {
        Progress progress = new Progress();
        while (true) {
            flush();
            TerminalState current = session.terminalState();
            if (current == state) {
                return;
            }
            if (current == TerminalState.FAILED || current == TerminalState.CANCELLED || progress.expired()) {
                throw OpenTuiException.usage("terminal did not finish its mode change (" + current + ")");
            }
            waitForOutput(progress.untilNs());
        }
    }

    private void waitForOutput(long untilNs) {
        long timeoutNs = Math.max(1_000_000L, untilNs - nowNs());
        if (outputBlocked) {
            terminal.poll(true, Math.max(1, timeoutNs / 1_000_000L));
        } else if (!pumpAgain) {
            try {
                Thread.sleep(Math.min(10, Math.max(1, timeoutNs / 1_000_000L)));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // ---- input -------------------------------------------------------------------------------------------------------

    /** Tells the parser what the host waits for: replies to setup's queries during the capability window. */
    private void expectReplies(long nowNs) {
        expectingReplies = nowNs < capabilityUntilNs;
        parser.setExpectations(expectingReplies ? Expectations.CURSOR_POSITION : Expectations.NONE, nowNs, inputs);
    }

    /** The earliest host deadline, in host nanoseconds, or 0 for none. */
    private long nextWakeupNs() {
        if (pumpAgain) {
            return nowNs();
        }
        long next = 0;
        long splitDelay = split == null ? 0 : split.frameDelayNs();
        long splitDeadline = splitDelay > 0 ? nowNs() + splitDelay : 0;
        for (long candidate : new long[] {parser.deadlineNs(), pumpDeadlineNs, expectingReplies ? capabilityUntilNs : 0,
                splitDeadline}) {
            if (candidate > 0 && (next == 0 || candidate < next)) {
                next = candidate;
            }
        }
        return next;
    }

    /**
     * Delivers output, then waits up to {@code timeoutMillis} (negative waits until something happens) for input, a
     * wakeup, a signal, or the host's own deadlines, and appends events in arrival order.
     */
    public void poll(long timeoutMillis, List<Event> events) {
        Objects.requireNonNull(events, "events");
        if (closed) {
            throw new IllegalStateException("host is closed");
        }
        boolean wasOutputBlocked = outputBlocked;
        flush();
        int reported = events.size();
        applyResize(events);
        long timeout = timeoutMillis;
        if (events.size() > reported || (wasOutputBlocked && !outputBlocked)) {
            timeout = 0;
        } else {
            long wakeup = nextWakeupNs();
            if (wakeup > 0) {
                long hostTimeout = Math.max(0, (wakeup - nowNs() + 999_999) / 1_000_000L);
                timeout = timeout < 0 ? hostTimeout : Math.min(timeout, hostTimeout);
            }
        }
        if (inputClosed && timeout < 0) {
            timeout = 50;
        }
        Terminal.PollResult ready = terminal.poll(outputBlocked, timeout);
        long now = nowNs();
        expectReplies(now);
        if (ready.stdinReadable() && !inputClosed) {
            readInput(now);
        }
        route(events);
        if (split != null) {
            split.expireSeed(expectingReplies);
        }
        if (ready.terminated()) {
            events.add(new Event.Terminate());
        }
        if (terminal.takeSuspended()) {
            events.add(new Event.Suspended());
        }
        if (ready.resized()) {
            checkSize();
        }
        flush();
        applyResize(events);
    }

    private void readInput(long now) {
        // Read what is waiting now; a full buffer may mean more follows.
        for (int round = 0; round < 16; round++) {
            int count = terminal.readNonBlocking(readBuffer);
            if (count < 0) {
                inputClosed = true;
                inputs.add(new InputItem.EventItem(new Event.Terminate()));
                return;
            }
            if (count == 0) {
                return;
            }
            parser.feed(readBuffer, 0, count, now, inputs);
            if (count < readBuffer.length) {
                return;
            }
        }
    }

    private void route(List<Event> events) {
        for (InputItem input : inputs) {
            switch (input) {
                case InputItem.EventItem(Event event) -> events.add(event);
                case InputItem.ReplyItem reply -> routeReply(reply.bytes());
            }
        }
        inputs.clear();
    }

    /** Also passes every terminal reply to {@code listener} during {@link #poll}, or stops with {@code null}. */
    public void onReply(Consumer<byte[]> listener) {
        replyListener = listener;
    }

    private void routeReply(byte[] reply) {
        if (replyListener != null) {
            replyListener.accept(reply);
        }
        Optional<Boolean> schemeLight = TerminalReply.parseColorSchemeNotice(reply);
        if (schemeLight.isPresent()) {
            detectedThemeMode = schemeLight.get() ? ThemeMode.LIGHT : ThemeMode.DARK;
            try {
                session.queryThemeColors();
            } catch (OpenTuiException ignored) {
                // Without an answer the app keeps its theme colors.
            }
            return;
        }
        Optional<Color> background = TerminalReply.parseBackgroundColor(reply);
        if (background.isPresent()) {
            detectedThemeMode = ThemeMode.fromBackground(background.get());
            return;
        }
        if (TerminalReply.isCapabilityResponse(reply) || (expectingReplies && TerminalReply.isCursorReport(reply))) {
            try {
                session.sendCapabilityResponse(reply);
                forceNextFrame = true;
            } catch (OpenTuiException ignored) {
                // A rejected reply is consumed without effect, as in Core.
                return;
            }
            if (split != null && TerminalReply.isCursorReport(reply)) {
                try {
                    split.cursorReported();
                } catch (OpenTuiException ignored) {
                    // The footer keeps its placement; the next sync settles it.
                }
            }
        }
    }

    private void checkSize() {
        TerminalSize now = fit(Terminal.querySize(), renderCellsMax);
        if (!now.equals(size) || pendingResize != null) {
            pendingResize = now;
        }
    }

    /** Applies a waiting resize once no frame is pending. */
    private void applyResize(List<Event> events) {
        TerminalSize footer = split == null ? null : split.takeResized();
        if (footer != null) {
            forceNextFrame = true;
            events.add(new Event.Resize(footer.width(), footer.height()));
        }
        TerminalSize next = pendingResize;
        if (next == null) {
            return;
        }
        TerminalSize renderer = next;
        try {
            if (split != null) {
                renderer = split.resize(next.width(), next.height());
                if (renderer == null) {
                    // Queued scrollback goes out at the old width first.
                    return;
                }
            } else {
                session.resize(next.width(), next.height());
            }
        } catch (OpenTuiException error) {
            if (error.status() == Status.OUTPUT_BUSY || error.status() == Status.FRAME_BUSY) {
                return;
            }
            throw error;
        }
        pendingResize = null;
        size = next;
        forceNextFrame = true;
        events.add(new Event.Resize(renderer.width(), renderer.height()));
    }

    // ---- suspend & release -------------------------------------------------------------------------------------------

    /**
     * Restores the terminal, stops the process group (as Ctrl+Z job control does), and sets the terminal up again once
     * continued with SIGCONT. Appends {@link Event.Resumed} to {@code events} so the app paints a fresh frame.
     */
    public void suspend(List<Event> events) {
        release(events, () -> {
            Terminal.stopProcess();
            return null;
        });
    }

    /**
     * Restores the terminal, runs {@code task} while another program owns the terminal (such as an external editor),
     * and sets the terminal up again when {@code task} returns. Appends {@link Event.Resumed} to {@code events}.
     */
    public <T> T release(List<Event> events, Supplier<T> task) {
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(task, "task");
        if (closed) {
            return task.get();
        }
        long suspended = nowNs();
        capabilityUntilNs = suspended;
        expectReplies(suspended);
        drainSplit();
        if (split != null) {
            split.suspended();
        }
        session.suspendTerminal();
        driveUntil(TerminalState.SUSPENDED);
        try {
            terminal.leaveRaw();
        } catch (RuntimeException ignored) {
            // As Core, restore errors do not block handing over the terminal.
        }
        OpenTuiSymbols.ot_terminal_flush_input();
        T output = null;
        RuntimeException taskFailure = null;
        try {
            output = task.get();
        } catch (RuntimeException error) {
            taskFailure = error;
        }
        try {
            terminal.enterRaw();
            checkSize();
            applyResize(events);
            if (split != null) {
                split.beforeResume();
            }
            session.resumeTerminal();
            driveUntil(TerminalState.ACTIVE);
            if (split != null) {
                split.resumed();
            }
            session.startKittyFileProbe();
            if (!inputClosed && terminal.poll(false, 0).stdinReadable()) {
                readInput(suspended);
            }
            parser.resume();
            route(events);
            forceNextFrame = true;
            events.add(new Event.Resumed());
        } catch (RuntimeException resumeFailure) {
            if (taskFailure != null) {
                taskFailure.addSuppressed(resumeFailure);
                throw taskFailure;
            }
            throw resumeFailure;
        }
        if (taskFailure != null) {
            throw taskFailure;
        }
        return output;
    }

    // ---- shutdown ----------------------------------------------------------------------------------------------------

    /**
     * Restores the terminal and closes the Session gracefully: {@code ot_session_close}, then pumping and delivering
     * output until the Session closes. A close that stalls drops its queued frames and still restores the terminal.
     * Idempotent.
     */
    public void shutdown() {
        if (closed) {
            return;
        }
        RuntimeException failure = null;
        try {
            restore();
        } catch (RuntimeException error) {
            failure = error;
        }
        closed = true;
        if (split != null && ownsSession) {
            split.release();
        }
        try {
            parser.close();
        } catch (RuntimeException error) {
            if (failure == null) {
                failure = error;
            } else {
                failure.addSuppressed(error);
            }
        }
        if (ownsSession) {
            try {
                session.close();
            } finally {
                context.close();
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    /** Closes the Session's output and the terminal; leaves the native objects to the owner. */
    private void restore() {
        try {
            if (split != null && !session.isClosed() && session.sessionState() == SessionState.OPEN
                    && session.terminalState() == TerminalState.ACTIVE) {
                // As Core's destroy: queued scrollback goes out first. A footer change waiting for it follows.
                // A failure here must not keep the terminal from being restored.
                try {
                    drainSplit();
                    split.applyPending();
                    flush();
                } catch (OpenTuiException error) {
                    System.err.println("opentui: split footer scrollback was not drained before close: " + error);
                }
            }
            if (!session.isClosed() && session.sessionState() == SessionState.OPEN) {
                session.closeSession();
            }
            if (!session.isClosed()) {
                Progress progress = new Progress();
                boolean late = false;
                while (true) {
                    flush();
                    if (session.sessionState() != SessionState.OPEN && session.sessionState() != SessionState.CLOSING) {
                        break;
                    }
                    if (progress.expired()) {
                        if (late) {
                            session.cancel();
                            throw OpenTuiException.usage("terminal restoration timed out");
                        }
                        // On a slow link the restoration waits behind every queued frame: drop them and restore.
                        late = true;
                        session.dropOutput();
                        progress.extend();
                    }
                    waitForOutput(progress.untilNs());
                }
            }
        } finally {
            terminal.close();
        }
    }

    /** {@link #shutdown()}. */
    @Override
    public void close() {
        shutdown();
    }

    public boolean isClosed() {
        return closed;
    }
}
