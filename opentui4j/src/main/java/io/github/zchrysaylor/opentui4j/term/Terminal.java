package io.github.zchrysaylor.opentui4j.term;

import io.github.zchrysaylor.opentui4j.input.Expectations;
import io.github.zchrysaylor.opentui4j.input.InputItem;
import io.github.zchrysaylor.opentui4j.input.InputParser;
import io.github.zchrysaylor.opentui4j.input.TerminalReply;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The operating system terminal on macOS and Linux: raw mode through termios, non-blocking reads and writes on the
 * standard descriptors, a wakeup pipe, and one wait on all of them. Uses the FFM API to call libc directly; needs
 * {@code --enable-native-access}.
 *
 * <p>{@link #open()} saves the terminal's settings and enters raw mode; {@link #close()}, or a JVM shutdown hook if the
 * program never closes it, puts them back. {@link #wake()} may be called from any thread. Other methods belong to the
 * thread that runs the event loop.
 *
 * <p>Window size changes and termination requests (SIGWINCH, SIGINT, SIGTERM, SIGHUP, SIGCONT) are watched through
 * {@code sun.misc.Signal} where the JVM allows it; they wake {@link #poll(boolean, long)}. Where it does not, a resize
 * is found by comparing the size on each poll, so a short poll timeout still notices it.
 */
public final class Terminal implements AutoCloseable {

    /**
     * What a {@link Terminal#poll(boolean, long)} found.
     *
     * @param stdinReadable input is waiting, or input reached end of file
     * @param stdoutWritable output can take more bytes (only when asked to watch it)
     * @param woken {@link Terminal#wake()} was called since the last poll
     * @param resized the window changed size, or the process continued after a stop, since the last poll
     * @param terminated SIGINT, SIGTERM, or SIGHUP arrived since the last poll
     */
    public record PollResult(
            boolean stdinReadable, boolean stdoutWritable, boolean woken, boolean resized, boolean terminated) {
        /** Whether nothing happened: the wait timed out. */
        public boolean timedOut() {
            return !stdinReadable && !stdoutWritable && !woken && !resized && !terminated;
        }
    }

    private static final Set<SignalKind> DEFAULT_SIGNALS =
            EnumSet.of(SignalKind.WINCH, SignalKind.INT, SignalKind.TERM, SignalKind.HUP, SignalKind.TSTP, SignalKind.CONT);
    /** The {@link SignalKind#isTermination() termination} signals as {@code 1 << ordinal} bits. */
    private static final int TERMINATION_BITS = terminationBits();
    private static final int TSTP_BIT = 1 << SignalKind.TSTP.ordinal();
    private static final int IO_SCRATCH_BYTES = 64 * 1024;
    private static final MemorySegment WAKE_BYTE = initWakeByte();

    private static MemorySegment initWakeByte() {
        MemorySegment one = Arena.global().allocate(1);
        one.set(ValueLayout.JAVA_BYTE, 0, (byte) 1);
        return one;
    }

    private final Posix posix;
    private final Arena arena = Arena.ofShared();
    private final MemorySegment saved;
    private final Posix.CallScratch callScratch;
    private final MemorySegment ioScratch;
    private final MemorySegment wakeDrainScratch;
    private final int[] pollFds = new int[3];
    private final boolean[] pollReadable = {true, true, false};
    private final boolean[] pollWritable = new boolean[3];
    private final int stdinFlags;
    private final int stdoutFlags;
    private final int wakeRead;
    private final int wakeWrite;
    private final Thread shutdownHook;
    private final SignalWatcher signals;
    /** Signals since the last poll, as {@code 1 << ordinal}; and since the last {@link #takeSignals()}. */
    private final AtomicInteger pollSignals = new AtomicInteger();
    private final AtomicInteger takenSignals = new AtomicInteger();
    /** Whether {@link #wake()} ran since the last poll, apart from signals that also write to the pipe. */
    private final AtomicBoolean wakeRequested = new AtomicBoolean();

    private volatile boolean raw;
    private volatile boolean closed;
    private boolean tstpPending;
    private TerminalSize lastSize;

    private Terminal(Posix posix, boolean watchSignals) {
        this.posix = posix;
        saved = arena.allocate(Math.max(posix.termiosSize, 128), 8);
        callScratch = posix.newCallScratch(arena);
        ioScratch = arena.allocate(IO_SCRATCH_BYTES, 8);
        wakeDrainScratch = arena.allocate(64, 8);
        Posix.Result got = posix.tcgetattr(Posix.STDIN, saved);
        if (got.failed()) {
            arena.close();
            throw Posix.error("tcgetattr", got.errno());
        }
        // PENDIN is not a mode: macOS sets it when a restore turns canonical mode back on, until input is flushed or
        // read. Saved, every later restore would set it again.
        posix.setLflag(saved, posix.lflag(saved) & ~posix.pendin);
        stdinFlags = flags(posix, Posix.STDIN);
        stdoutFlags = flags(posix, Posix.STDOUT);
        int[] pipe;
        try {
            pipe = posix.pipe();
        } catch (RuntimeException error) {
            arena.close();
            throw error;
        }
        wakeRead = pipe[0];
        wakeWrite = pipe[1];
        lastSize = querySize();
        shutdownHook = new Thread(this::restoreQuietly, "opentui4j-terminal-restore");
        Runtime.getRuntime().addShutdownHook(shutdownHook);
        signals = SignalWatcher.install(watchSignals ? DEFAULT_SIGNALS : Set.of(), this::onSignal);
    }

    private static int terminationBits() {
        int bits = 0;
        for (SignalKind kind : SignalKind.values()) {
            if (kind.isTermination()) {
                bits |= 1 << kind.ordinal();
            }
        }
        return bits;
    }

    private static int flags(Posix posix, int fd) {
        Posix.Result result = posix.fcntl(fd, Posix.F_GETFL);
        return result.failed() ? -1 : (int) result.value();
    }

    /** Whether the POSIX backend works here: macOS or Linux with libc reachable. */
    public static boolean isSupported() {
        return Posix.available();
    }

    /** Whether standard input and output are both terminals. False where the backend is unsupported. */
    public static boolean isInteractive() {
        if (!Posix.available()) {
            return false;
        }
        Posix posix = Posix.get();
        return posix.isatty(Posix.STDIN) && posix.isatty(Posix.STDOUT);
    }

    /**
     * The terminal size from standard output, then standard input, then standard error; {@link TerminalSize#DEFAULT}
     * (80x24) when none is a terminal. A reported dimension of zero becomes the default for it.
     */
    public static TerminalSize querySize() {
        if (!Posix.available()) {
            return TerminalSize.DEFAULT;
        }
        Posix posix = Posix.get();
        for (int fd : new int[] {Posix.STDOUT, Posix.STDIN, Posix.STDERR}) {
            int[] size = posix.windowSize(fd);
            if (size != null) {
                return new TerminalSize(size[0] == 0 ? 80 : size[0], size[1] == 0 ? 24 : size[1]);
            }
        }
        return TerminalSize.DEFAULT;
    }

    /**
     * Asks the terminal for its default background color (OSC 11) and waits up to {@code timeout} for the answer.
     *
     * <p>Sends a primary device attributes query after OSC 11 so the wait ends after one round trip even when the
     * terminal does not answer OSC 11. Returns empty when stdin/stdout is not a terminal or no color is reported.
     * Call before {@link io.github.zchrysaylor.opentui4j.app.App#run()}: enters raw mode briefly and discards other input during the probe.
     */
    public static Optional<Color> queryBackgroundColor(Duration timeout) {
        Objects.requireNonNull(timeout, "timeout");
        if (!isInteractive()) {
            return Optional.empty();
        }
        long timeoutNs = Math.max(0, timeout.toNanos());
        if (timeoutNs == 0) {
            return Optional.empty();
        }
        try (Terminal terminal = open(false); InputParser parser = InputParser.standalone()) {
            List<InputItem> items = new ArrayList<>();
            long start = System.nanoTime();
            long deadline = start + timeoutNs;
            parser.setExpectations(Expectations.REPLIES, 1L, items);
            byte[] query = "\u001b]11;?\u0007\u001b[c".getBytes(StandardCharsets.US_ASCII);
            terminal.writeAll(query, timeoutNs);
            byte[] buf = new byte[4096];
            Color background = null;
            while (true) {
                long remainingNs = deadline - System.nanoTime();
                if (remainingNs <= 0) {
                    return Optional.ofNullable(background);
                }
                long waitMs = Math.max(1, (remainingNs + 999_999L) / 1_000_000L);
                PollResult ready = terminal.poll(false, waitMs);
                if (!ready.stdinReadable()) {
                    continue;
                }
                int count = terminal.readNonBlocking(buf);
                if (count < 0) {
                    return Optional.ofNullable(background);
                }
                if (count == 0) {
                    continue;
                }
                long nowNs = Math.max(1L, System.nanoTime() - start);
                parser.feed(buf, 0, count, nowNs, items);
                for (InputItem item : items) {
                    if (item instanceof InputItem.ReplyItem reply) {
                        byte[] bytes = reply.bytes();
                        if (TerminalReply.isDeviceAttributes(bytes)) {
                            return Optional.ofNullable(background);
                        }
                        Optional<Color> parsed = TerminalReply.parseBackgroundColor(bytes);
                        if (parsed.isPresent()) {
                            background = parsed.get();
                        }
                    }
                }
                items.clear();
            }
        } catch (RuntimeException ignored) {
            return Optional.empty();
        }
    }

    /** Queries the terminal's default background color and classifies it as {@link ThemeMode#LIGHT} or {@link ThemeMode#DARK}. */
    public static Optional<ThemeMode> queryThemeMode(Duration timeout) {
        return queryBackgroundColor(timeout).map(ThemeMode::fromBackground);
    }

    /** Opens the terminal in raw mode, watching signals. See {@link #open(boolean)}. */
    public static Terminal open() {
        return open(true);
    }

    /**
     * Saves the terminal's settings, enters raw mode, and makes standard input and output non-blocking.
     *
     * @param watchSignals whether to take over SIGWINCH, SIGINT, SIGTERM, SIGHUP, and SIGCONT. With it, a termination
     *     signal no longer ends the JVM on its own: the event loop sees {@link PollResult#terminated()} and should
     *     exit.
     * @throws UnsupportedOperationException where the backend is unsupported
     * @throws UncheckedIOException when standard input or output is not a terminal, or a call fails
     */
    public static Terminal open(boolean watchSignals) {
        Posix posix = Posix.get();
        if (!posix.isatty(Posix.STDIN) || !posix.isatty(Posix.STDOUT)) {
            throw new UncheckedIOException(new IOException("standard input and output must be a terminal"));
        }
        Terminal terminal = new Terminal(posix, watchSignals);
        try {
            terminal.enterRaw();
        } catch (RuntimeException error) {
            terminal.close();
            throw error;
        }
        return terminal;
    }

    private void onSignal(SignalKind kind) {
        int bit = 1 << kind.ordinal();
        pollSignals.getAndUpdate(bits -> bits | bit);
        takenSignals.getAndUpdate(bits -> bits | bit);
        signalPipe();
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("terminal is closed");
        }
    }

    /** Enters raw mode from the saved settings and makes standard input and output non-blocking. */
    public synchronized void enterRaw() {
        ensureOpen();
        try (Arena call = Arena.ofConfined()) {
            MemorySegment settings = call.allocate(saved.byteSize(), 8);
            settings.copyFrom(saved);
            posix.cfmakeraw(settings);
            Posix.Result result = setAttr(settings);
            if (result.failed()) {
                throw Posix.error("tcsetattr", result.errno());
            }
        }
        raw = true;
        if (stdoutFlags >= 0 && posix.fcntl(Posix.STDOUT, Posix.F_SETFL, stdoutFlags | posix.oNonblock).failed()) {
            throw Posix.error("fcntl(stdout, F_SETFL)", 0);
        }
        if (stdinFlags >= 0) {
            posix.fcntl(Posix.STDIN, Posix.F_SETFL, stdinFlags | posix.oNonblock);
        }
    }

    /** Restores the saved settings and descriptor flags. */
    public synchronized void leaveRaw() {
        if (closed) {
            return;
        }
        raw = false;
        Posix.Result result = setAttr(saved);
        restoreFlags();
        if (result.failed()) {
            throw Posix.error("tcsetattr", result.errno());
        }
    }

    /** Applies {@code settings} to standard input now, retrying when a signal interrupts the call. */
    private Posix.Result setAttr(MemorySegment settings) {
        Posix.Result result;
        do {
            result = posix.tcsetattr(Posix.STDIN, Posix.TCSANOW, settings);
        } while (result.failed() && result.errno() == Posix.EINTR);
        return result;
    }

    private void restoreFlags() {
        if (stdinFlags >= 0) {
            posix.fcntl(Posix.STDIN, Posix.F_SETFL, stdinFlags);
        }
        if (stdoutFlags >= 0) {
            posix.fcntl(Posix.STDOUT, Posix.F_SETFL, stdoutFlags);
        }
    }

    public boolean isRaw() {
        return raw;
    }

    /** The last size this terminal saw, refreshed by {@link #poll(boolean, long)} when the window changes. */
    public synchronized TerminalSize size() {
        return lastSize;
    }

    /** The signals this terminal watches through the JVM; empty where it falls back to polling. */
    public Set<SignalKind> watchedSignals() {
        return signals.installed();
    }

    /** The signals that arrived since the last call, independent of {@link #poll(boolean, long)}. */
    public Set<SignalKind> takeSignals() {
        return decode(takenSignals.getAndSet(0));
    }

    /** Whether {@link SignalKind#TSTP} arrived since the last call. */
    public boolean takeSuspended() {
        boolean suspended = tstpPending;
        tstpPending = false;
        return suspended;
    }

    /**
     * Stops the current process group (as Ctrl+Z job control does), returning once the shell resumes it with SIGCONT.
     */
    public static void stopProcess() {
        Posix posix = Posix.get();
        Posix.Result result = posix.kill(0, posix.sigstop);
        if (result.failed()) {
            throw Posix.error("kill", result.errno());
        }
    }

    private static Set<SignalKind> decode(int bits) {
        EnumSet<SignalKind> result = EnumSet.noneOf(SignalKind.class);
        for (SignalKind kind : SignalKind.values()) {
            if ((bits & (1 << kind.ordinal())) != 0) {
                result.add(kind);
            }
        }
        return result;
    }

    /**
     * Reads what input is waiting, without blocking.
     *
     * @return the bytes read, 0 when nothing is waiting, or -1 at end of file
     */
    public int readNonBlocking(byte[] buf) {
        Objects.requireNonNull(buf, "buf");
        ensureOpen();
        if (buf.length == 0) {
            return 0;
        }
        if (buf.length <= IO_SCRATCH_BYTES) {
            return readInto(ioScratch, buf);
        }
        try (Arena call = Arena.ofConfined()) {
            return readInto(call.allocate(buf.length), buf);
        }
    }

    private int readInto(MemorySegment buffer, byte[] dest) {
        Posix.Result result = posix.read(callScratch, Posix.STDIN, buffer, dest.length);
        if (result.failed()) {
            if (result.errno() == posix.eagain || result.errno() == Posix.EINTR) {
                return 0;
            }
            throw Posix.error("read", result.errno());
        }
        if (result.value() == 0) {
            return -1;
        }
        int count = (int) result.value();
        MemorySegment.copy(buffer, ValueLayout.JAVA_BYTE, 0, dest, 0, count);
        return count;
    }

    /**
     * Writes what output can take now, without blocking.
     *
     * @return the bytes written, 0 when output is full
     */
    public int writeNonBlocking(byte[] buf, int offset, int length) {
        Objects.checkFromIndexSize(offset, length, buf.length);
        ensureOpen();
        if (length == 0) {
            return 0;
        }
        if (length <= IO_SCRATCH_BYTES) {
            return writeFrom(ioScratch, buf, offset, length);
        }
        try (Arena call = Arena.ofConfined()) {
            return writeFrom(call.allocate(length), buf, offset, length);
        }
    }

    private int writeFrom(MemorySegment buffer, byte[] src, int offset, int length) {
        MemorySegment.copy(src, offset, buffer, ValueLayout.JAVA_BYTE, 0, length);
        Posix.Result result = posix.write(callScratch, Posix.STDOUT, buffer, length);
        if (result.failed()) {
            if (result.errno() == posix.eagain || result.errno() == Posix.EINTR) {
                return 0;
            }
            throw Posix.error("write", result.errno());
        }
        return (int) result.value();
    }

    /**
     * Writes every byte, waiting for output to drain when it is full.
     *
     * @param timeoutNanos how long to wait in all; negative waits as long as it takes
     * @throws UncheckedIOException wrapping an {@link InterruptedIOException} when the time runs out
     */
    public void writeAll(byte[] bytes, long timeoutNanos) {
        Objects.requireNonNull(bytes, "bytes");
        long deadline = timeoutNanos < 0 ? Long.MAX_VALUE : System.nanoTime() + timeoutNanos;
        int offset = 0;
        while (offset < bytes.length) {
            int written = writeNonBlocking(bytes, offset, bytes.length - offset);
            if (written > 0) {
                offset += written;
                continue;
            }
            long waitMillis;
            if (timeoutNanos < 0) {
                waitMillis = -1;
            } else {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    InterruptedIOException timeout = new InterruptedIOException("terminal write timed out");
                    timeout.bytesTransferred = offset;
                    throw new UncheckedIOException(timeout);
                }
                waitMillis = Math.max(1, (left + 999_999) / 1_000_000);
            }
            posix.wait(new int[] {Posix.STDOUT}, new boolean[] {false}, new boolean[] {true}, waitMillis);
        }
    }

    /** Wakes a {@link #poll(boolean, long)} in progress, or the next one. Safe from any thread and signal handlers. */
    public void wake() {
        wakeRequested.set(true);
        signalPipe();
    }

    private void signalPipe() {
        if (closed) {
            return;
        }
        // A full pipe already holds a pending wakeup.
        posix.writeDiscard(wakeWrite, WAKE_BYTE, 1);
    }

    /**
     * Waits for input, a wakeup, a signal, or (when {@code watchWritable}) room in output.
     *
     * @param timeoutMillis negative waits until something happens
     */
    public PollResult poll(boolean watchWritable, long timeoutMillis) {
        ensureOpen();
        pollFds[0] = Posix.STDIN;
        pollFds[1] = wakeRead;
        pollFds[2] = watchWritable ? Posix.STDOUT : -1;
        pollWritable[2] = watchWritable;
        int[] ready = posix.wait(callScratch, pollFds, pollReadable, pollWritable, timeoutMillis);
        if ((ready[1] & Posix.POLLIN) != 0) {
            drainWake();
        }
        boolean woken = wakeRequested.getAndSet(false);
        int bits = pollSignals.getAndSet(0);
        if ((bits & TSTP_BIT) != 0) {
            tstpPending = true;
        }
        boolean terminated = (bits & TERMINATION_BITS) != 0;
        boolean resized = (bits & ((1 << SignalKind.WINCH.ordinal()) | (1 << SignalKind.CONT.ordinal()))) != 0;
        if (resized || !signals.watches(SignalKind.WINCH)) {
            TerminalSize now = querySize();
            synchronized (this) {
                if (!now.equals(lastSize)) {
                    lastSize = now;
                    resized = true;
                }
            }
        }
        return new PollResult(
                (ready[0] & ~Posix.POLLOUT) != 0, (ready[2] & Posix.POLLOUT) != 0, woken, resized, terminated);
    }

    private void drainWake() {
        while (posix.read(callScratch, wakeRead, wakeDrainScratch, 64).value() > 0) {
            // Wakeups coalesce: one byte or many mean the same.
        }
    }

    private synchronized void restoreQuietly() {
        if (closed) {
            return;
        }
        try {
            posix.tcsetattr(Posix.STDIN, Posix.TCSANOW, saved);
            restoreFlags();
        } catch (RuntimeException ignored) {
            // The process is ending: nothing to report to.
        }
        raw = false;
    }

    /** Restores the terminal, closes the wakeup pipe, and puts back the previous signal handlers. Idempotent. */
    @Override
    public void close() {
        synchronized (this) {
            if (closed) {
                return;
            }
            try {
                leaveRaw();
            } catch (RuntimeException ignored) {
                // Restoring is best effort; the descriptors may already be gone.
            }
            closed = true;
        }
        signals.close();
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook);
        } catch (IllegalStateException shuttingDown) {
            // The hook is running or has run.
        }
        posix.close(wakeRead);
        posix.close(wakeWrite);
        arena.close();
    }
}
