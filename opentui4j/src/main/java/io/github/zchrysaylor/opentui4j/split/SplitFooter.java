package io.github.zchrysaylor.opentui4j.split;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.Status;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.RenderOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A footer kept at the bottom of the main screen, with scrollback written above it, as Core's renderer in
 * {@code screenMode: "split-footer"}.
 *
 * <p>The renderer covers only the footer's rows. {@link #write(SplitSnapshot)} queues rows for the scrollback; the
 * next frame appends them above the footer and repaints the footer in one write, so the footer does not flicker. A
 * {@link io.github.zchrysaylor.opentui4j.host.Host} started with {@link io.github.zchrysaylor.opentui4j.host.HostOptions#withSplitFooter(Integer)} creates one
 * and drives it; {@link #of(Session)} and {@code App.splitFooter()} find it. Use it on the UI thread.
 *
 * <p>The methods under "Host driving" are for the host loop ({@link #present}, {@link #settle}, {@link #drain}, and
 * so on); with a {@link io.github.zchrysaylor.opentui4j.host.Host} applications never call them.
 */
public final class SplitFooter {
    /** Snapshots one frame appends at most, as in Core. */
    private static final int COMMITS_PER_FRAME = 8;
    /** Bytes of Session output one snapshot cell may take, as Core counts them. */
    private static final long BYTES_PER_CELL = 24;
    /** How long the first frame waits for the cursor report that places the footer, as in Core. */
    private static final long SEED_WAIT_NS = 120_000_000L;

    /** Footers by Session. Entries of closed Sessions are pruned; {@link #release()} removes one at once. */
    private static final Map<Session, SplitFooter> FOOTERS = new IdentityHashMap<>();

    /** What one {@link #drain()} step did. */
    public enum Drain {
        /** Nothing is queued. */
        DONE,
        /** Output must drain first. */
        WAIT,
        /** Snapshots went out. */
        SUBMITTED
    }

    private record Queued(SplitSnapshot snapshot, long cells, int[] rowWidths) {}

    /** {@code height} zero means the main screen. */
    private record Mode(int height) {
        static final Mode MAIN = new Mode(0);

        boolean main() {
            return height == 0;
        }
    }

    private record Transition(int mode, int sourceTop, int sourceHeight, int targetTop, int targetHeight,
            int scrollRows) {}

    private static final class Replay {
        final boolean clearSavedLines;
        int remaining;

        Replay(boolean clearSavedLines, int remaining) {
            this.clearSavedLines = clearSavedLines;
            this.remaining = remaining;
        }
    }

    private final Session session;
    private int terminalWidth;
    private int terminalHeight;
    /** The requested footer height. */
    private int footerHeight;
    /** The rows the footer gets: at most the terminal's height, and 0 once left. */
    private int splitHeight;
    private int renderOffset;
    private final ArrayDeque<Queued> queue = new ArrayDeque<>();
    /** The column where the last appended row ended. */
    private int tailColumn;
    /** Snapshots an accepted split frame took, waiting for its presentation; -1 for none. */
    private int accepted = -1;
    private int commitLimit = COMMITS_PER_FRAME;
    private final long maxCells;
    private Transition transition;
    private Mode pendingMode;
    private Replay replay;
    private boolean seedPending;
    /** {@link System#nanoTime()} until which the first frame waits for the seed, or 0. */
    private long seedUntilNs;
    /** The terminal is set up and not suspended. */
    private boolean writable;
    private boolean force;
    /** The renderer size changed outside a terminal resize. */
    private TerminalSize resized;
    /** Open surfaces, which close with the footer. */
    private final Set<ScrollbackSurface> surfaces = new LinkedHashSet<>();

    private SplitFooter(Session session, TerminalSize terminal, int footerHeight) {
        this.session = session;
        this.terminalWidth = terminal.width();
        this.terminalHeight = terminal.height();
        this.footerHeight = Math.max(1, footerHeight);
        this.splitHeight = Math.min(this.footerHeight, terminalHeight);
        this.maxCells = session.writeLimit() / BYTES_PER_CELL;
    }

    /**
     * A footer of {@code footerHeight} rows on a {@code terminal} of that size, for a Session whose renderer is
     * already {@link #rendererSizeFor} it. {@link io.github.zchrysaylor.opentui4j.host.Host} calls this; find footers with
     * {@link #of(Session)}.
     */
    public static SplitFooter create(Session session, TerminalSize terminal, int footerHeight) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(terminal, "terminal");
        SplitFooter footer = new SplitFooter(session, terminal, footerHeight);
        synchronized (FOOTERS) {
            prune();
            FOOTERS.put(session, footer);
        }
        return footer;
    }

    /** The footer of a Session started with a split footer. */
    public static Optional<SplitFooter> of(Session session) {
        synchronized (FOOTERS) {
            prune();
            return Optional.ofNullable(FOOTERS.get(session));
        }
    }

    private static void prune() {
        FOOTERS.keySet().removeIf(Session::isClosed);
    }

    /** The renderer size for a footer of {@code footerHeight} rows on a terminal of {@code terminal} cells. */
    public static TerminalSize rendererSizeFor(TerminalSize terminal, int footerHeight) {
        return new TerminalSize(terminal.width(), Math.min(Math.max(1, footerHeight), terminal.height()));
    }

    public Session session() {
        return session;
    }

    public TerminalSize terminalSize() {
        return new TerminalSize(terminalWidth, terminalHeight);
    }

    /** The terminal's width and the footer's rows, or the whole terminal once {@link #leave() left}. */
    public TerminalSize rendererSize() {
        return new TerminalSize(terminalWidth, splitHeight == 0 ? terminalHeight : splitHeight);
    }

    /** The requested footer height, including a change that waits for queued snapshots. */
    public int footerHeight() {
        return pendingMode != null && !pendingMode.main() ? pendingMode.height() : footerHeight;
    }

    /** Whether the footer is still split from the scrollback: {@link #leave()} has not taken effect. */
    public boolean isSplit() {
        return splitHeight > 0;
    }

    /** Snapshots waiting for a frame. */
    public int queuedCount() {
        return queue.size();
    }

    /** The column where the scrollback's last row ends once every queued snapshot is written, as Core's. */
    public int tailColumn() {
        int width = Math.max(1, terminalWidth);
        int skipped = replay == null ? 0 : replay.remaining;
        int tail = replay != null ? 0 : tailColumn;
        int index = 0;
        for (Queued queued : queue) {
            if (index++ >= skipped) {
                tail = tailAfter(queued, tail, width);
            }
        }
        return tail;
    }

    // ---- writing -----------------------------------------------------------------------------------------------------

    /**
     * Queues rows to append above the footer and takes ownership of {@code snapshot}, closing it once written. The
     * next frame writes them. Fails, queueing nothing, for a snapshot from another Context or larger than one frame
     * of Session output.
     */
    public void write(SplitSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (splitHeight == 0) {
            throw OpenTuiException.usage("the split footer was left; scrollback writes need a split footer");
        }
        if (snapshot.isClosed()) {
            throw OpenTuiException.usage("the scrollback snapshot is closed");
        }
        if (snapshot.buffer().context() != session.context()) {
            throw OpenTuiException.usage("a scrollback snapshot must belong to the footer's Context");
        }
        long cells = (long) snapshot.width() * snapshot.height();
        if (cells > maxCells) {
            throw OpenTuiException.usage("scrollback snapshot exceeds the Session output capacity");
        }
        queue.addLast(new Queued(snapshot, cells, snapshot.buffer().rowWidths(snapshot.rowColumns())));
    }

    /**
     * Queues plain text as scrollback rows: each line of {@code text}, wrapped at the terminal width, in the default
     * colors.
     */
    public void writeLine(String text) {
        Objects.requireNonNull(text, "text");
        int width = Math.max(1, terminalWidth);
        WidthMethod method = widthMethod();
        List<String> rows = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            wrap(line, width, method, rows);
        }
        Buffer buffer = Buffer.create(session.context(), width, Math.max(1, rows.size()), method);
        try {
            for (int y = 0; y < rows.size(); y++) {
                buffer.drawText(rows.get(y), 0, y, null, null, Attributes.NONE);
            }
            write(SplitSnapshot.of(buffer));
        } catch (RuntimeException error) {
            buffer.close();
            throw error;
        }
    }

    /** {@link #createScrollbackSurface(boolean)} starting on a new line. */
    public ScrollbackSurface createScrollbackSurface() {
        return createScrollbackSurface(true);
    }

    /**
     * An offscreen tree whose rendered rows can be committed to the scrollback a few at a time, for content that grows,
     * such as a streamed reply. {@code startOnNewLine} puts its first committed row on a new line when the scrollback's
     * last row did not end with one. Close it when done; {@link #release()} closes those left open.
     */
    public ScrollbackSurface createScrollbackSurface(boolean startOnNewLine) {
        if (splitHeight == 0) {
            throw OpenTuiException.usage("the split footer was left; a scrollback surface needs a split footer");
        }
        ScrollbackSurface surface = new ScrollbackSurface(this, startOnNewLine);
        surfaces.add(surface);
        return surface;
    }

    void surfaceClosed(ScrollbackSurface surface) {
        surfaces.remove(surface);
    }

    WidthMethod widthMethod() {
        try {
            WidthMethod method = session.capabilities().widthMethod();
            return method == null ? WidthMethod.UNICODE : method;
        } catch (RuntimeException error) {
            return WidthMethod.UNICODE;
        }
    }

    private void wrap(String line, int width, WidthMethod method, List<String> out) {
        if (line.isEmpty()) {
            out.add("");
            return;
        }
        StringBuilder row = new StringBuilder();
        int columns = 0;
        for (int i = 0; i < line.length(); ) {
            int codePoint = line.codePointAt(i);
            String glyph = Character.toString(codePoint);
            i += Character.charCount(codePoint);
            int cells = codePoint < 0x80 ? (codePoint >= 0x20 ? 1 : 0) : session.context().textWidth(glyph, method);
            if (columns + cells > width && columns > 0) {
                out.add(row.toString());
                row.setLength(0);
                columns = 0;
            }
            row.append(glyph);
            columns += cells;
        }
        out.add(row.toString());
    }

    /**
     * Changes the footer height. The renderer takes the new size once queued snapshots are written; a resize event
     * then reports it.
     */
    public void setFooterHeight(int height) {
        int rows = Math.max(1, height);
        if (footerHeight() == rows) {
            return;
        }
        if (splitHeight == 0) {
            footerHeight = rows;
            return;
        }
        requestMode(new Mode(rows));
    }

    /**
     * Leaves split-footer mode for the main screen, clearing the footer's rows. It waits for queued snapshots. Call it
     * before quitting to leave the cursor below the scrollback.
     */
    public void leave() {
        requestMode(Mode.MAIN);
    }

    /** Clears the screen and the terminal's saved lines, then starts the scrollback again at the top. */
    public void clearScrollback() {
        resetForReplay(true);
    }

    /**
     * Clears the screen, and with {@code clearSavedLines} the terminal's scrollback, then starts the scrollback again
     * at the top, as Core's {@code resetSplitFooterForReplay}. Snapshots queued before go out first.
     */
    public void resetForReplay(boolean clearSavedLines) {
        if (splitHeight == 0) {
            throw OpenTuiException.usage("resetForReplay needs a split footer");
        }
        if (!writable) {
            throw OpenTuiException.usage("resetForReplay needs an active terminal");
        }
        replay = new Replay(clearSavedLines, queue.size());
        if (queue.isEmpty()) {
            applyReplay();
        }
    }

    // ---- Host driving ------------------------------------------------------------------------------------------------

    /** Host driving: the Session is attached to a terminal of {@code terminal} cells; the renderer already fits. */
    public void attached(TerminalSize terminal) {
        terminalWidth = terminal.width();
        terminalHeight = terminal.height();
        if (splitHeight > 0) {
            splitHeight = Math.min(footerHeight, terminalHeight);
        }
    }

    /** Host driving: setup finished; wait a moment for the cursor report that says where the footer starts. */
    public void setupDone() {
        writable = true;
        seedPending = true;
        seedUntilNs = nonZero(System.nanoTime() + SEED_WAIT_NS);
    }

    /** Host driving: native code took a cursor report; during setup the scrollback starts at the cursor's row. */
    public void cursorReported() {
        if (!seedPending || splitHeight == 0) {
            return;
        }
        reset(seedRows());
        clearTransition();
        endSeed();
    }

    /** Host driving: retire the first frame's wait after polling. */
    public void expireSeed(boolean expectingReplies) {
        seedPending &= expectingReplies;
        if (!expectingReplies || !seedBlocks()) {
            seedUntilNs = 0;
        }
    }

    /** Host driving: nanoseconds until frames may paint, while the seed wait lasts; 0 for none. */
    public long frameDelayNs() {
        if (splitHeight == 0 || seedUntilNs == 0) {
            return 0;
        }
        return Math.max(0, seedUntilNs - System.nanoTime());
    }

    /** Host driving: whether a frame should be painted: snapshots wait, or a replay or mode change does. */
    public boolean wantsFrame() {
        return !queue.isEmpty() || replay != null || pendingMode != null;
    }

    /** Host driving: the renderer size if it changed outside a terminal resize, once; else {@code null}. */
    public TerminalSize takeResized() {
        TerminalSize size = resized;
        resized = null;
        return size;
    }

    /** Presents a footer frame with the queued snapshots that fit it. Consumes the draft unless it throws. */
    public RenderOutcome present(Draft draft, boolean force) {
        Objects.requireNonNull(draft, "draft");
        // Take the footer's own request even when the host forces the frame anyway.
        boolean forced = force || this.force;
        this.force = false;
        if (splitHeight == 0) {
            return draft.commit(forced);
        }
        int count = replay != null && replay.remaining == 0 ? 0
                : batch(replay == null ? Integer.MAX_VALUE : replay.remaining);
        RenderOutcome outcome;
        try {
            outcome = session.renderSplit(draft, head(count), pinnedRenderOffset(), forced);
        } catch (RuntimeException error) {
            this.force |= forced;
            throw error;
        }
        if (outcome.accepted()) {
            accepted = count;
        } else {
            this.force |= forced;
        }
        if (outcome == RenderOutcome.FAILED) {
            dropped(count);
        }
        return outcome;
    }

    /** Host driving: completes the snapshots of a presented frame, then applies a change that waited for them. */
    public void settle() {
        if (session.rendererState().framePending()) {
            return;
        }
        completeAccepted();
        applyPending();
    }

    /** Host driving: one step of writing queued snapshots without a footer frame, for suspension and close. */
    public Drain drain() {
        if (session.rendererState().framePending()) {
            return Drain.WAIT;
        }
        completeAccepted();
        if (!tryApplyReplay()) {
            return Drain.WAIT;
        }
        if (queue.isEmpty() || splitHeight == 0) {
            return Drain.DONE;
        }
        int count = batch(replay == null ? Integer.MAX_VALUE : replay.remaining);
        RenderOutcome outcome = session.renderSplit(null, head(count), pinnedRenderOffset(), false);
        return switch (outcome) {
            case FAILED -> {
                if (!dropped(count)) {
                    throw OpenTuiException.usage("native split output frame failed");
                }
                yield Drain.SUBMITTED;
            }
            case SKIPPED -> Drain.WAIT;
            case PRESENTED, PENDING -> {
                accepted = count;
                yield Drain.SUBMITTED;
            }
        };
    }

    /** Host driving: applies a mode change that waited, once nothing is queued. */
    public void applyPending() {
        if (!tryApplyReplay()) {
            return;
        }
        if (!queue.isEmpty() || accepted >= 0 || pendingMode == null) {
            return;
        }
        try {
            applyMode(pendingMode);
            pendingMode = null;
        } catch (OpenTuiException error) {
            if (error.status() != Status.OUTPUT_BUSY && error.status() != Status.FRAME_BUSY) {
                throw error;
            }
        }
    }

    /**
     * Host driving: the terminal changed size. Returns the new renderer size, or {@code null} while queued snapshots
     * must go first.
     */
    public TerminalSize resize(int width, int height) {
        if (width == terminalWidth && height == terminalHeight) {
            return rendererSize();
        }
        if (writable && !seedBlocks() && !queue.isEmpty()) {
            return null;
        }
        int previousWidth = terminalWidth;
        int previousHeight = terminalHeight;
        int visiblePrevious = transition == null ? splitHeight : transition.sourceHeight();
        int nextSplit = splitHeight == 0 ? 0 : Math.min(footerHeight, height);
        int renderHeight = nextSplit == 0 ? height : nextSplit;
        int clearStart = 0;
        if (writable && splitHeight > 0) {
            if (width < previousWidth && visiblePrevious > 0) {
                clearStart = Math.min(renderOffset + 1, Math.max(1, previousHeight - visiblePrevious * 2));
            }
            if (transition != null) {
                clearStart = clearStart == 0 ? transition.sourceTop() : Math.min(clearStart, transition.sourceTop());
            }
        }
        if (clearStart == 0) {
            session.resize(width, renderHeight);
        } else {
            session.setScreen(false, width, renderHeight, ascii("\u001b[" + clearStart + ";1H\u001b[J"));
        }
        terminalWidth = width;
        terminalHeight = height;
        splitHeight = nextSplit;
        clearTransition();
        if (nextSplit > 0) {
            force = true;
            sync();
        }
        return rendererSize();
    }

    /** Host driving: the terminal was suspended. */
    public void suspended() {
        writable = false;
        endSeed();
    }

    /** Host driving: before resuming, since native resume needs no deferred transition. */
    public void beforeResume() {
        if (transition != null) {
            session.splitControl(SplitControl.CLEAR_TRANSITION);
        }
    }

    /** Host driving: the terminal resumed. */
    public void resumed() {
        writable = true;
        if (transition != null) {
            setTransitionControl(transition);
        }
        if (splitHeight > 0) {
            sync();
        }
        force = true;
    }

    /**
     * Host driving: the host is done with the footer; its surfaces and queued snapshots are closed and the registry
     * forgets it.
     */
    public void release() {
        Throwable failure = null;
        try {
            for (ScrollbackSurface surface : List.copyOf(surfaces)) {
                try {
                    surface.close();
                } catch (Throwable error) {
                    if (failure == null) {
                        failure = error;
                    } else {
                        failure.addSuppressed(error);
                    }
                }
            }
            for (Queued queued : queue) {
                try {
                    queued.snapshot().close();
                } catch (Throwable error) {
                    if (failure == null) {
                        failure = error;
                    } else {
                        failure.addSuppressed(error);
                    }
                }
            }
        } finally {
            queue.clear();
            synchronized (FOOTERS) {
                FOOTERS.remove(session, this);
            }
        }
        if (failure instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (failure instanceof Error error) {
            throw error;
        }
    }

    // ---- state machine -----------------------------------------------------------------------------------------------

    private static long nonZero(long value) {
        return value == 0 ? 1 : value;
    }

    private boolean seedBlocks() {
        return seedUntilNs != 0 && System.nanoTime() - seedUntilNs < 0;
    }

    private int pinnedRenderOffset() {
        return splitHeight == 0 ? 0 : Math.max(0, terminalHeight - splitHeight);
    }

    private int seedRows() {
        int row = Math.max(1, session.cursorState().y());
        return Math.min(row, Math.max(1, terminalHeight));
    }

    private void reset(int seedRows) {
        renderOffset = session.splitControl(SplitControl.RESET, seedRows, pinnedRenderOffset());
        tailColumn = 0;
    }

    private void sync() {
        renderOffset = session.splitControl(SplitControl.SYNC, pinnedRenderOffset());
    }

    private int outputOffset(int surfaceOffset) {
        return session.splitControl(SplitControl.OUTPUT_OFFSET, surfaceOffset);
    }

    private void setRenderOffset(int offset) {
        session.splitControl(SplitControl.RENDER_OFFSET, offset);
        renderOffset = offset;
    }

    private void clearTransition() {
        if (transition != null) {
            transition = null;
            session.splitControl(SplitControl.CLEAR_TRANSITION);
        }
    }

    private void setTransitionControl(Transition t) {
        session.splitControl(SplitControl.TRANSITION, t.mode(), t.sourceTop(), t.sourceHeight(), t.targetTop(),
                t.targetHeight(), t.scrollRows());
    }

    private void setTransition(Transition t) {
        setTransitionControl(t);
        transition = t;
    }

    private List<SplitSnapshot> head(int count) {
        List<SplitSnapshot> snapshots = new ArrayList<>(count);
        for (Queued queued : queue) {
            if (snapshots.size() == count) {
                break;
            }
            snapshots.add(queued.snapshot());
        }
        return snapshots;
    }

    /** The head snapshots, at most {@code limit} and this frame's commit limit, that fit one frame of output. */
    private int batch(int limit) {
        int max = Math.min(Math.min(limit, commitLimit), queue.size());
        long cells = 0;
        int count = 0;
        for (Queued queued : queue) {
            if (count >= max) {
                break;
            }
            cells += queued.cells();
            if (cells > maxCells) {
                break;
            }
            count++;
        }
        return count;
    }

    /** Completes the snapshots of the frame accepted last, if any. */
    private void completeAccepted() {
        if (accepted >= 0) {
            int count = accepted;
            accepted = -1;
            complete(count);
        }
    }

    /** Counts {@code count} snapshots out of those a replay waits for. */
    private void replayed(int count) {
        if (replay != null) {
            replay.remaining = Math.max(0, replay.remaining - count);
        }
    }

    private void endSeed() {
        seedPending = false;
        seedUntilNs = 0;
    }

    private void complete(int count) {
        sync();
        int width = Math.max(1, terminalWidth);
        for (int i = 0; i < count && !queue.isEmpty(); i++) {
            Queued queued = queue.pollFirst();
            tailColumn = tailAfter(queued, tailColumn, width);
            queued.snapshot().close();
        }
        replayed(count);
        commitLimit = COMMITS_PER_FRAME;
        transition = null;
    }

    /**
     * After a failed frame: whether it was dropped for its size. A batch then goes again one snapshot at a time, and a
     * single snapshot is dropped, as in Core.
     */
    private boolean dropped(int count) {
        if (session.rendererState().droppedFrameBytes() == 0) {
            return false;
        }
        if (count > 1) {
            commitLimit = 1;
        } else if (count == 1) {
            Queued queued = queue.pollFirst();
            if (queued != null) {
                queued.snapshot().close();
            }
            replayed(1);
        }
        return true;
    }

    private void requestMode(Mode mode) {
        pendingMode = mode;
        applyPending();
    }

    /** Applies a replay whose earlier snapshots are out; false while output pushes back. */
    private boolean tryApplyReplay() {
        if (replay == null || replay.remaining != 0) {
            return true;
        }
        try {
            applyReplay();
        } catch (OpenTuiException error) {
            if (error.status() == Status.OUTPUT_BACKPRESSURE) {
                return false;
            }
            throw error;
        }
        return true;
    }

    private void applyReplay() {
        if (replay == null) {
            return;
        }
        String bytes = "\u001b[r\u001b[0m\u001b[H\u001b[2J" + (replay.clearSavedLines ? "\u001b[3J" : "") + "\u001b[H";
        session.write(ascii(bytes));
        endSeed();
        clearTransition();
        reset(0);
        replay = null;
        force = true;
    }

    /** Core's {@code applyScreenMode} from split-footer, to another footer height or to the main screen. */
    private void applyMode(Mode mode) {
        if (splitHeight == 0) {
            if (!mode.main()) {
                footerHeight = mode.height();
            }
            return;
        }
        int nextFooterHeight = mode.main() ? footerHeight : mode.height();
        int previousSplit = splitHeight;
        int nextSplit = mode.main() ? 0 : Math.min(mode.height(), terminalHeight);
        if (!mode.main() && previousSplit == nextSplit) {
            footerHeight = nextFooterHeight;
            return;
        }
        boolean leaving = nextSplit == 0;
        boolean defer = writable && !leaving;
        boolean seedBlocks = seedBlocks();
        Transition current = transition;
        int sourceTop = current == null ? renderOffset + 1 : current.sourceTop();
        int sourceHeight = current == null ? previousSplit : current.sourceHeight();
        int sourceSurface = Math.max(0, sourceTop - 1);
        int sourceOutput = outputOffset(sourceSurface);
        int nextPinned = terminalHeight - nextSplit;
        int nextOutput = leaving ? nextPinned : outputOffset(nextPinned);
        boolean returning = current != null && nextSplit == sourceHeight;
        boolean viewportReturn = returning && current.mode() == SplitControl.MODE_VIEWPORT_SCROLL
                && current.scrollRows() > 0;
        boolean shrinking = nextSplit > 0 && nextSplit < sourceHeight;
        boolean growing = nextSplit > sourceHeight && sourceHeight > 0;
        int nextSurface;
        if (leaving) {
            nextSurface = 0;
        } else if (viewportReturn) {
            nextSurface = Math.max(0, current.targetTop() - 1);
        } else if (returning || (shrinking && sourceSurface > 0)) {
            nextSurface = sourceSurface;
        } else if (shrinking) {
            nextSurface = nextOutput;
        } else if (growing) {
            nextSurface = Math.max(nextOutput, Math.min(sourceSurface, nextPinned));
        } else {
            nextSurface = nextPinned;
        }
        int targetTop = nextSurface + 1;
        int scrollRows;
        if (viewportReturn) {
            scrollRows = current.scrollRows();
        } else if (nextSplit > 0 && !returning) {
            scrollRows = Math.max(0, sourceOutput - nextOutput);
        } else {
            scrollRows = 0;
        }
        int transitionMode = (!shrinking || viewportReturn) && scrollRows > 0 ? SplitControl.MODE_VIEWPORT_SCROLL
                : SplitControl.MODE_CLEAR_STALE_ROWS;
        String output = writable && leaving ? "\u001b[" + sourceTop + ";1H\u001b[J" : "";
        int renderHeight = leaving ? terminalHeight : nextSplit;
        session.setScreen(false, terminalWidth, renderHeight, ascii(output));
        footerHeight = nextFooterHeight;
        splitHeight = nextSplit;
        resized = new TerminalSize(terminalWidth, renderHeight);
        if (leaving) {
            clearTransition();
            setRenderOffset(0);
            reset(0);
            setRenderOffset(0);
            return;
        }
        setRenderOffset(nextSurface);
        if (defer) {
            if (seedBlocks) {
                clearTransition();
            } else {
                setTransition(new Transition(transitionMode, sourceTop, sourceHeight, targetTop, nextSplit,
                        scrollRows));
            }
            force = true;
        } else {
            clearTransition();
        }
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    /** The tail column after appending {@code queued}, Core's {@code getSplitTailColumnAfterCommit}. */
    private static int tailAfter(Queued queued, int tail, int width) {
        int column = queued.snapshot().startOnNewLine() && tail > 0 ? 0 : tail;
        int[] widths = queued.rowWidths();
        for (int i = 0; i < widths.length; i++) {
            column = advance(column, widths[i], width);
            if (i < widths.length - 1 || queued.snapshot().trailingNewline()) {
                column = 0;
            }
        }
        return column;
    }

    /** Core's {@code advanceSplitTailColumn}: where a row of {@code columns} cells written at {@code tail} ends. */
    static int advance(int tail, int columns, int width) {
        int remaining = columns;
        while (remaining > 0) {
            if (tail >= width) {
                tail = 0;
            }
            int step = Math.min(remaining, width - tail);
            tail += step;
            remaining -= step;
            if (remaining > 0 && tail >= width) {
                tail = 0;
            }
        }
        return tail;
    }

    @Override
    public String toString() {
        return "SplitFooter[terminal=" + terminalWidth + "x" + terminalHeight + ", footerHeight=" + footerHeight
                + ", queued=" + queue.size() + "]";
    }
}
