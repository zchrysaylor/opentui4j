package io.github.zchrysaylor.opentui4j.term;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.util.Locale;

/**
 * POSIX libc calls through the FFM API, for macOS (arm64, x64) and Linux (x64, arm64).
 *
 * <p>Calls that report failures through {@code errno} capture it; each wrapper returns the raw result and, on
 * failure, the errno through {@link Result}. {@code ioctl} and {@code fcntl} are variadic, which matters on macOS
 * arm64, where variadic arguments go on the stack.
 */
final class Posix {
    /** A result and, when it is negative, the errno. */
    record Result(long value, int errno) {
        boolean failed() {
            return value < 0;
        }
    }

    enum Platform { DARWIN, LINUX }

    static final int STDIN = 0;
    static final int STDOUT = 1;
    static final int STDERR = 2;
    static final int TCSANOW = 0;
    static final int F_SETFD = 2;
    static final int F_GETFL = 3;
    static final int F_SETFL = 4;
    static final int FD_CLOEXEC = 1;
    static final short POLLIN = 0x0001;
    static final short POLLOUT = 0x0004;
    static final int EINTR = 4;
    /** Descriptors select can watch on macOS. */
    static final int FD_SETSIZE = 1024;
    /**
     * Bounds Darwin {@code select()} waits on writable descriptors: XNU PTY {@code select(writefds)} does not wake
     * after partial drains that leave more than {@code t_lowat} bytes queued, even when {@code write()} would succeed.
     */
    static final long DARWIN_WRITE_WAIT_CAP_MS = 10L;

    final Platform platform;
    final long tiocgwinsz;
    final int termiosSize;
    final long lflagOffset;
    final boolean lflagIs64;
    final long pendin;
    final int oNonblock;
    final int eagain;
    final int fDupfdCloexec;
    final int sigstop;

    private final StructLayout captureLayout;
    private final long errnoOffset;
    private final MemorySegment discardCapture;

    /** Reusable native call scratch (errno capture, select/poll arrays, timeval, winsize) owned by an event-loop arena. */
    final class CallScratch {
        final MemorySegment capture;
        final MemorySegment readSet;
        final MemorySegment writeSet;
        final MemorySegment timeval;
        final MemorySegment pollFds;
        final MemorySegment winsize;
        final int[] ready3 = new int[3];

        CallScratch(Arena owner) {
            this.capture = owner.allocate(captureLayout);
            this.readSet = owner.allocate(FD_SETSIZE / 8, 4);
            this.writeSet = owner.allocate(FD_SETSIZE / 8, 4);
            this.timeval = owner.allocate(16, 8);
            this.pollFds = owner.allocate(8L * 8, 8);
            this.winsize = owner.allocate(8, 8);
        }
    }

    CallScratch newCallScratch(Arena owner) {
        return new CallScratch(owner);
    }

    private final MethodHandle isatty;
    private final MethodHandle ioctl;
    private final MethodHandle tcgetattr;
    private final MethodHandle tcsetattr;
    private final MethodHandle cfmakeraw;
    private final MethodHandle fcntlGet;
    private final MethodHandle fcntlSet;
    private final MethodHandle read;
    private final MethodHandle write;
    private final MethodHandle pipe;
    private final MethodHandle dup2;
    private final MethodHandle kill;
    private final MethodHandle close;
    private final MethodHandle poll;
    private final MethodHandle select;

    private static final class Holder {
        static final Posix INSTANCE;
        static final Throwable FAILURE;

        static {
            Posix instance = null;
            Throwable failure = null;
            try {
                instance = new Posix();
            } catch (Throwable error) {
                failure = error;
            }
            INSTANCE = instance;
            FAILURE = failure;
        }
    }

    /** Whether libc is reachable on this platform. */
    static boolean available() {
        return Holder.INSTANCE != null;
    }

    static Posix get() {
        if (Holder.INSTANCE == null) {
            UnsupportedOperationException error =
                    new UnsupportedOperationException("POSIX terminal backend is unavailable on " + System.getProperty("os.name"));
            if (Holder.FAILURE != null) {
                error.initCause(Holder.FAILURE);
            }
            throw error;
        }
        return Holder.INSTANCE;
    }

    private Posix() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac") || os.contains("darwin")) {
            platform = Platform.DARWIN;
            tiocgwinsz = 0x40087468L;
            // tcflag_t c_iflag, c_oflag, c_cflag, c_lflag (u64 each); cc_t c_cc[20]; pad 4; speed_t c_ispeed, c_ospeed.
            termiosSize = 72;
            lflagOffset = 24;
            lflagIs64 = true;
            pendin = 0x20000000L;
            oNonblock = 0x0004;
            eagain = 35;
            fDupfdCloexec = 67;
            sigstop = 17;
        } else if (os.contains("linux")) {
            platform = Platform.LINUX;
            tiocgwinsz = 0x5413L;
            // tcflag_t c_iflag, c_oflag, c_cflag, c_lflag (u32 each); cc_t c_line; cc_t c_cc[32]; pad 3;
            // speed_t c_ispeed, c_ospeed (u32 each).
            termiosSize = 60;
            lflagOffset = 12;
            lflagIs64 = false;
            pendin = 0x4000L;
            oNonblock = 0x800;
            eagain = 11;
            fDupfdCloexec = 1030;
            sigstop = 19;
        } else {
            throw new UnsupportedOperationException("unsupported OS: " + os);
        }

        Linker linker = Linker.nativeLinker();
        SymbolLookup libc = linker.defaultLookup();
        captureLayout = Linker.Option.captureStateLayout();
        errnoOffset = captureLayout.byteOffset(MemoryLayout.PathElement.groupElement("errno"));
        discardCapture = Arena.global().allocate(captureLayout);
        Linker.Option errno = Linker.Option.captureCallState("errno");
        Linker.Option variadic = Linker.Option.firstVariadicArg(2);

        isatty = handle(linker, libc, "isatty", FunctionDescriptor.of(JAVA_INT, JAVA_INT));
        ioctl = handle(linker, libc, "ioctl", FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_LONG, ADDRESS), errno, variadic);
        tcgetattr = handle(linker, libc, "tcgetattr", FunctionDescriptor.of(JAVA_INT, JAVA_INT, ADDRESS), errno);
        tcsetattr = handle(linker, libc, "tcsetattr", FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS), errno);
        cfmakeraw = handle(linker, libc, "cfmakeraw", FunctionDescriptor.ofVoid(ADDRESS));
        fcntlGet = handle(linker, libc, "fcntl", FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT), errno, variadic);
        fcntlSet = handle(linker, libc, "fcntl", FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT), errno, variadic);
        read = handle(linker, libc, "read", FunctionDescriptor.of(JAVA_LONG, JAVA_INT, ADDRESS, JAVA_LONG), errno);
        write = handle(linker, libc, "write", FunctionDescriptor.of(JAVA_LONG, JAVA_INT, ADDRESS, JAVA_LONG), errno);
        pipe = handle(linker, libc, "pipe", FunctionDescriptor.of(JAVA_INT, ADDRESS), errno);
        dup2 = handle(linker, libc, "dup2", FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT), errno);
        kill = handle(linker, libc, "kill", FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT), errno);
        close = handle(linker, libc, "close", FunctionDescriptor.of(JAVA_INT, JAVA_INT));
        if (platform == Platform.DARWIN) {
            // macOS poll() does not work on terminal devices; select() does.
            select = handle(linker, libc, "select",
                    FunctionDescriptor.of(JAVA_INT, JAVA_INT, ADDRESS, ADDRESS, ADDRESS, ADDRESS), errno);
            poll = null;
        } else {
            poll = handle(linker, libc, "poll", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_LONG, JAVA_INT), errno);
            select = null;
        }
    }

    private static MethodHandle handle(
            Linker linker, SymbolLookup lookup, String name, FunctionDescriptor descriptor, Linker.Option... options) {
        MemorySegment symbol = lookup.find(name).orElseThrow(() -> new UnsatisfiedLinkError("libc symbol not found: " + name));
        return linker.downcallHandle(symbol, descriptor, options);
    }

    private static RuntimeException rethrow(Throwable error) {
        if (error instanceof RuntimeException runtime) {
            return runtime;
        }
        if (error instanceof Error fatal) {
            throw fatal;
        }
        return new IllegalStateException(error);
    }

    private MemorySegment capture(Arena arena) {
        return arena.allocate(captureLayout);
    }

    private Result result(long value, MemorySegment capture) {
        return new Result(value, value < 0 ? capture.get(JAVA_INT, errnoOffset) : 0);
    }

    /** A downcall that takes the errno capture segment as its first argument. */
    @FunctionalInterface
    private interface CaptureCall {
        long call(MemorySegment capture) throws Throwable;
    }

    /** Runs {@code call} using a caller-owned reusable {@code capture} segment. */
    private Result captured(MemorySegment capture, CaptureCall call) {
        try {
            return result(call.call(capture), capture);
        } catch (Throwable error) {
            throw rethrow(error);
        }
    }

    /** Runs {@code call} with a fresh errno capture segment and returns its result with the captured errno. */
    private Result captured(CaptureCall call) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment capture = capture(arena);
            return result(call.call(capture), capture);
        } catch (Throwable error) {
            throw rethrow(error);
        }
    }

    static UncheckedIOException error(String call, int errno) {
        return new UncheckedIOException(new IOException(call + " failed (errno " + errno + ")"));
    }

    boolean isatty(int fd) {
        try {
            return (int) isatty.invokeExact(fd) != 0;
        } catch (Throwable error) {
            throw rethrow(error);
        }
    }

    Result ioctl(int fd, long request, MemorySegment argument) {
        return captured(capture -> (int) ioctl.invokeExact(capture, fd, request, argument));
    }

    /** {@code {width, height}} from {@code TIOCGWINSZ}, or null when the descriptor reports no size. */
    int[] windowSize(int fd) {
        try (Arena arena = Arena.ofConfined()) {
            // struct winsize { unsigned short ws_row, ws_col, ws_xpixel, ws_ypixel; }
            MemorySegment size = arena.allocate(8, 8);
            if (ioctl(fd, tiocgwinsz, size).failed()) {
                return null;
            }
            int rows = size.get(JAVA_SHORT, 0) & 0xffff;
            int columns = size.get(JAVA_SHORT, 2) & 0xffff;
            return new int[] {columns, rows};
        }
    }

    Result tcgetattr(int fd, MemorySegment termios) {
        return captured(capture -> (int) tcgetattr.invokeExact(capture, fd, termios));
    }

    Result tcsetattr(int fd, int action, MemorySegment termios) {
        return captured(capture -> (int) tcsetattr.invokeExact(capture, fd, action, termios));
    }

    void cfmakeraw(MemorySegment termios) {
        try {
            cfmakeraw.invokeExact(termios);
        } catch (Throwable error) {
            throw rethrow(error);
        }
    }

    long lflag(MemorySegment termios) {
        return lflagIs64 ? termios.get(JAVA_LONG, lflagOffset) : termios.get(JAVA_INT, lflagOffset) & 0xffffffffL;
    }

    void setLflag(MemorySegment termios, long value) {
        if (lflagIs64) {
            termios.set(JAVA_LONG, lflagOffset, value);
        } else {
            termios.set(JAVA_INT, lflagOffset, (int) value);
        }
    }

    Result fcntl(int fd, int command) {
        return captured(capture -> (int) fcntlGet.invokeExact(capture, fd, command));
    }

    Result fcntl(int fd, int command, int argument) {
        return captured(capture -> (int) fcntlSet.invokeExact(capture, fd, command, argument));
    }

    Result read(int fd, MemorySegment buffer, long length) {
        return captured(capture -> (long) read.invokeExact(capture, fd, buffer, length));
    }

    Result read(CallScratch scratch, int fd, MemorySegment buffer, long length) {
        return captured(scratch.capture, capture -> (long) read.invokeExact(capture, fd, buffer, length));
    }

    Result write(int fd, MemorySegment buffer, long length) {
        return captured(capture -> (long) write.invokeExact(capture, fd, buffer, length));
    }

    Result write(CallScratch scratch, int fd, MemorySegment buffer, long length) {
        return captured(scratch.capture, capture -> (long) write.invokeExact(capture, fd, buffer, length));
    }

    /** Best-effort non-allocating write (e.g. wakeup pipe from any thread or signal handler); ignores result and errno. */
    void writeDiscard(int fd, MemorySegment buffer, long length) {
        try {
            long ignored = (long) write.invokeExact(discardCapture, fd, buffer, length);
        } catch (Throwable error) {
            throw rethrow(error);
        }
    }

    Result dup2(int oldFd, int newFd) {
        return captured(capture -> (int) dup2.invokeExact(capture, oldFd, newFd));
    }

    Result kill(int pid, int signal) {
        return captured(capture -> (int) kill.invokeExact(capture, pid, signal));
    }

    Result setBlocking(int fd) {
        Result flags = fcntl(fd, F_GETFL);
        return flags.failed() ? flags : fcntl(fd, F_SETFL, (int) flags.value() & ~oNonblock);
    }

    /** A new pipe {@code {read, write}}, both ends non-blocking and close-on-exec. */
    int[] pipe() {
        int[] fds;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment pair = arena.allocate(JAVA_INT, 2);
            Result result = captured(capture -> (int) pipe.invokeExact(capture, pair));
            if (result.failed()) {
                throw error("pipe", result.errno());
            }
            fds = new int[] {pair.getAtIndex(JAVA_INT, 0), pair.getAtIndex(JAVA_INT, 1)};
        }
        for (int fd : fds) {
            Result flags = fcntl(fd, F_GETFL);
            Result nonblock = flags.failed() ? flags : fcntl(fd, F_SETFL, (int) flags.value() | oNonblock);
            Result cloexec = fcntl(fd, F_SETFD, FD_CLOEXEC);
            if (nonblock.failed() || cloexec.failed()) {
                close(fds[0]);
                close(fds[1]);
                throw error("fcntl", nonblock.failed() ? nonblock.errno() : cloexec.errno());
            }
        }
        return fds;
    }

    void close(int fd) {
        if (fd < 0) {
            return;
        }
        try {
            // A failed close leaves nothing to retry: the descriptor is released either way.
            int ignored = (int) close.invokeExact(fd);
        } catch (Throwable error) {
            throw rethrow(error);
        }
    }

    /**
     * Waits until a descriptor is ready. Each entry of {@code fds} is watched for reading in {@code read} and for
     * writing in {@code write}; a negative descriptor is ignored. Returns the ready events per descriptor as
     * {@link #POLLIN}/{@link #POLLOUT} bits. A wait interrupted by a signal reports nothing ready.
     *
     * @param timeoutMillis negative waits forever
     */
    int[] wait(int[] fds, boolean[] readable, boolean[] writable, long timeoutMillis) {
        return wait(null, fds, readable, writable, timeoutMillis);
    }

    int[] wait(CallScratch scratch, int[] fds, boolean[] readable, boolean[] writable, long timeoutMillis) {
        boolean selectable = platform == Platform.DARWIN;
        for (int fd : fds) {
            if (fd >= FD_SETSIZE) {
                selectable = false;
            }
        }
        return selectable
                ? select(scratch, fds, readable, writable, timeoutMillis)
                : poll(scratch, fds, readable, writable, timeoutMillis);
    }

    private int[] poll(CallScratch scratch, int[] fds, boolean[] readable, boolean[] writable, long timeoutMillis) {
        int[] ready = scratch != null && fds.length == 3 ? zeroReady(scratch.ready3) : new int[fds.length];
        if (poll == null) {
            throw new UnsupportedOperationException("poll is not bound on this platform");
        }
        if (scratch != null && fds.length <= 8) {
            return pollWith(scratch.pollFds, scratch.capture, ready, fds, readable, writable, timeoutMillis);
        }
        try (Arena arena = Arena.ofConfined()) {
            return pollWith(arena.allocate(8L * fds.length, 8), capture(arena), ready, fds, readable, writable,
                    timeoutMillis);
        }
    }

    private int[] pollWith(MemorySegment array, MemorySegment captureSeg, int[] ready, int[] fds, boolean[] readable,
            boolean[] writable, long timeoutMillis) {
        // struct pollfd { int fd; short events; short revents; }
        for (int index = 0; index < fds.length; index++) {
            short events = (short) ((readable[index] ? POLLIN : 0) | (writable[index] ? POLLOUT : 0));
            array.set(JAVA_INT, 8L * index, fds[index] >= 0 && events != 0 ? fds[index] : -1);
            array.set(JAVA_SHORT, 8L * index + 4, events);
            array.set(JAVA_SHORT, 8L * index + 6, (short) 0);
        }
        int timeout = timeoutMillis < 0 ? -1 : (int) Math.min(timeoutMillis, Integer.MAX_VALUE);
        Result result = captured(captureSeg, capture -> (int) poll.invokeExact(capture, array, (long) fds.length, timeout));
        if (result.failed()) {
            if (result.errno() == EINTR) {
                return ready;
            }
            throw error("poll", result.errno());
        }
        for (int index = 0; index < fds.length; index++) {
            ready[index] = array.get(JAVA_SHORT, 8L * index + 6);
        }
        return ready;
    }

    private int[] select(CallScratch scratch, int[] fds, boolean[] readable, boolean[] writable, long timeoutMillis) {
        int[] ready = scratch != null && fds.length == 3 ? zeroReady(scratch.ready3) : new int[fds.length];
        if (scratch != null) {
            scratch.readSet.fill((byte) 0);
            scratch.writeSet.fill((byte) 0);
            return selectWith(scratch.readSet, scratch.writeSet, scratch.timeval, scratch.capture, ready, fds, readable,
                    writable, timeoutMillis);
        }
        try (Arena arena = Arena.ofConfined()) {
            // Darwin fd_set: int32_t fds_bits[FD_SETSIZE / 32], 128 bytes; bit fd % 32 of word fd / 32.
            return selectWith(arena.allocate(FD_SETSIZE / 8, 4), arena.allocate(FD_SETSIZE / 8, 4),
                    arena.allocate(16, 8), capture(arena), ready, fds, readable, writable, timeoutMillis);
        }
    }

    private int[] selectWith(MemorySegment readSet, MemorySegment writeSet, MemorySegment timeBuf,
            MemorySegment captureSeg, int[] ready, int[] fds, boolean[] readable, boolean[] writable,
            long timeoutMillis) {
        int count = 0;
        boolean watchingWrite = false;
        for (int index = 0; index < fds.length; index++) {
            int fd = fds[index];
            if (fd < 0) {
                continue;
            }
            if (readable[index]) {
                setBit(readSet, fd);
            }
            if (writable[index]) {
                setBit(writeSet, fd);
                watchingWrite = true;
            }
            if (readable[index] || writable[index]) {
                count = Math.max(count, fd + 1);
            }
        }
        long effectiveTimeout = timeoutMillis;
        if (watchingWrite && (effectiveTimeout < 0 || effectiveTimeout > DARWIN_WRITE_WAIT_CAP_MS)) {
            effectiveTimeout = DARWIN_WRITE_WAIT_CAP_MS;
        }
        MemorySegment time = effectiveTimeout >= 0 ? writeTimeval(timeBuf, effectiveTimeout) : MemorySegment.NULL;
        int width = count;
        Result result = captured(captureSeg,
                capture -> (int) select.invokeExact(capture, width, readSet, writeSet, MemorySegment.NULL, time));
        if (result.failed()) {
            if (result.errno() == EINTR) {
                return ready;
            }
            throw error("select", result.errno());
        }
        for (int index = 0; index < fds.length; index++) {
            int fd = fds[index];
            if (fd < 0) {
                continue;
            }
            if (readable[index] && isBitSet(readSet, fd)) {
                ready[index] |= POLLIN;
            }
            if (writable[index] && isBitSet(writeSet, fd)) {
                ready[index] |= POLLOUT;
            }
        }
        return ready;
    }

    private static int[] zeroReady(int[] ready) {
        ready[0] = 0;
        ready[1] = 0;
        ready[2] = 0;
        return ready;
    }

    /** Writes a {@code struct timeval} for {@code timeoutMillis}; macOS rejects timeouts beyond 10^8 seconds. */
    private static MemorySegment writeTimeval(MemorySegment time, long timeoutMillis) {
        // struct timeval { time_t tv_sec (i64); suseconds_t tv_usec (i32); pad 4; }
        long millis = Math.min(timeoutMillis, 100_000_000L * 1000L);
        time.set(JAVA_LONG, 0, millis / 1000);
        time.set(JAVA_INT, 8, (int) (millis % 1000) * 1000);
        time.set(JAVA_INT, 12, 0);
        return time;
    }

    private static void setBit(MemorySegment set, int fd) {
        long offset = 4L * (fd / 32);
        set.set(JAVA_INT, offset, set.get(JAVA_INT, offset) | (1 << (fd % 32)));
    }

    private static boolean isBitSet(MemorySegment set, int fd) {
        return (set.get(JAVA_INT, 4L * (fd / 32)) & (1 << (fd % 32))) != 0;
    }
}
