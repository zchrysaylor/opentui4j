package io.opentui.term;

import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.EnumSet;
import java.util.Objects;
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
            EnumSet.of(SignalKind.WINCH, SignalKind.INT, SignalKind.TERM, SignalKind.HUP, SignalKind.CONT);

    private final Posix posix;
    private final Arena arena = Arena.ofShared();
    private final MemorySegment saved;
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
    private TerminalSize lastSize;

    private Terminal(Posix posix, boolean watchSignals) {
        this.posix = posix;
        saved = arena.allocate(Math.max(posix.termiosSize, 128), 8);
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
            throw new UncheckedIOException(new java.io.IOException("standard input and output must be a terminal"));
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
            Posix.Result result;
            do {
                result = posix.tcsetattr(Posix.STDIN, Posix.TCSANOW, settings);
            } while (result.failed() && result.errno() == Posix.EINTR);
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
        Posix.Result result;
        do {
            result = posix.tcsetattr(Posix.STDIN, Posix.TCSANOW, saved);
        } while (result.failed() && result.errno() == Posix.EINTR);
        restoreFlags();
        if (result.failed()) {
            throw Posix.error("tcsetattr", result.errno());
        }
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
        try (Arena call = Arena.ofConfined()) {
            MemorySegment buffer = call.allocate(buf.length);
            Posix.Result result = posix.read(Posix.STDIN, buffer, buf.length);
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
            MemorySegment.copy(buffer, ValueLayout.JAVA_BYTE, 0, buf, 0, count);
            return count;
        }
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
        try (Arena call = Arena.ofConfined()) {
            MemorySegment buffer = call.allocate(length);
            MemorySegment.copy(buf, offset, buffer, ValueLayout.JAVA_BYTE, 0, length);
            Posix.Result result = posix.write(Posix.STDOUT, buffer, length);
            if (result.failed()) {
                if (result.errno() == posix.eagain || result.errno() == Posix.EINTR) {
                    return 0;
                }
                throw Posix.error("write", result.errno());
            }
            return (int) result.value();
        }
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
        try (Arena call = Arena.ofConfined()) {
            MemorySegment one = call.allocate(1);
            one.set(ValueLayout.JAVA_BYTE, 0, (byte) 1);
            // A full pipe already holds a pending wakeup.
            posix.write(wakeWrite, one, 1);
        }
    }

    /**
     * Waits for input, a wakeup, a signal, or (when {@code watchWritable}) room in output.
     *
     * @param timeoutMillis negative waits until something happens
     */
    public PollResult poll(boolean watchWritable, long timeoutMillis) {
        ensureOpen();
        int[] ready = posix.wait(
                new int[] {Posix.STDIN, wakeRead, watchWritable ? Posix.STDOUT : -1},
                new boolean[] {true, true, false},
                new boolean[] {false, false, watchWritable},
                timeoutMillis);
        if ((ready[1] & Posix.POLLIN) != 0) {
            drainWake();
        }
        boolean woken = wakeRequested.getAndSet(false);
        int bits = pollSignals.getAndSet(0);
        boolean terminated = (bits & ((1 << SignalKind.INT.ordinal()) | (1 << SignalKind.TERM.ordinal())
                | (1 << SignalKind.HUP.ordinal()))) != 0;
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
        try (Arena call = Arena.ofConfined()) {
            MemorySegment buffer = call.allocate(64);
            while (posix.read(wakeRead, buffer, 64).value() > 0) {
                // Wakeups coalesce: one byte or many mean the same.
            }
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
