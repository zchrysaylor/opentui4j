package io.github.zchrysaylor.opentui4j.term;

import java.io.ByteArrayOutputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Redirects OS standard error (file descriptor 2, backing both {@link System#err} and native stderr) into a pipe while
 * a terminal app runs, delivering complete lines to a callback and keeping up to 1 MiB so {@link #stop()} can restore
 * the real stderr and return everything written meanwhile.
 */
public final class StderrCapture implements AutoCloseable {
    /** Maximum captured bytes kept for replay after {@link #stop()}. */
    public static final int KEEP_MAX = 1 << 20;

    private static final AtomicInteger SAVED_STDERR = new AtomicInteger(-1);

    private final Posix posix;
    private final Object lock = new Object();
    private final ByteArrayOutputStream kept = new ByteArrayOutputStream();
    private final Thread shutdownHook;
    private final Thread reader;
    private int readFd;
    private boolean stopped;

    private StderrCapture(Posix posix, int readFd, Consumer<String> onLine) {
        this.posix = posix;
        this.readFd = readFd;
        this.shutdownHook = new Thread(StderrCapture::restoreStderr, "opentui4j-stderr-restore");
        Runtime.getRuntime().addShutdownHook(shutdownHook);
        this.reader = Thread.ofPlatform().daemon().name("opentui-stderr").start(() -> runReader(onLine));
    }

    /**
     * Starts capturing process stderr, invoking {@code onLine} on a background thread for each line written while
     * capture is active.
     */
    public static StderrCapture start(Consumer<String> onLine) {
        Objects.requireNonNull(onLine, "onLine");
        Posix posix = Posix.get();
        if (SAVED_STDERR.get() >= 0) {
            throw new IllegalStateException("stderr capture is already active");
        }
        Posix.Result savedResult = posix.fcntl(Posix.STDERR, posix.fDupfdCloexec, 3);
        if (savedResult.failed()) {
            throw Posix.error("fcntl(F_DUPFD_CLOEXEC)", savedResult.errno());
        }
        int saved = (int) savedResult.value();
        int[] pipe;
        try {
            pipe = posix.pipe();
        } catch (RuntimeException error) {
            posix.close(saved);
            throw error;
        }
        int readFd = pipe[0];
        int writeFd = pipe[1];
        // Writers to stderr block as they would on a terminal; only the reading end stays non-blocking.
        Posix.Result blocking = posix.setBlocking(writeFd);
        Posix.Result duped = blocking.failed() ? blocking : posix.dup2(writeFd, Posix.STDERR);
        posix.close(writeFd);
        if (duped.failed()) {
            posix.close(readFd);
            posix.close(saved);
            throw Posix.error(blocking.failed() ? "fcntl(F_SETFL)" : "dup2", duped.errno());
        }
        if (!SAVED_STDERR.compareAndSet(-1, saved)) {
            posix.dup2(saved, Posix.STDERR);
            posix.close(saved);
            posix.close(readFd);
            throw new IllegalStateException("stderr capture is already active");
        }
        return new StderrCapture(posix, readFd, onLine);
    }

    /** Restores a redirected stderr file descriptor. Safe to call multiple times or from a shutdown hook. */
    public static void restoreStderr() {
        int saved = SAVED_STDERR.getAndSet(-1);
        if (saved >= 0) {
            Posix posix = Posix.get();
            posix.dup2(saved, Posix.STDERR);
            posix.close(saved);
        }
    }

    /**
     * Restores the real stderr, drains any unread bytes still buffered in the pipe without passing them to the line
     * callback, and returns everything captured (up to {@link #KEEP_MAX} bytes). Idempotent.
     */
    public byte[] stop() {
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook);
        } catch (IllegalStateException ignored) {
            // JVM is shutting down.
        }
        System.err.flush();
        restoreStderr();
        byte[] result;
        synchronized (lock) {
            stopped = true;
            if (readFd >= 0) {
                byte[] buf = new byte[4096];
                while (true) {
                    int n = readNow(readFd, buf);
                    if (n <= 0) {
                        break;
                    }
                    keep(buf, n);
                }
            }
            result = kept.toByteArray();
            kept.reset();
        }
        try {
            reader.join(50);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        return result;
    }

    @Override
    public void close() {
        stop();
    }

    private void keep(byte[] buf, int length) {
        int room = KEEP_MAX - kept.size();
        if (room > 0) {
            kept.write(buf, 0, Math.min(length, room));
        }
    }

    private boolean isStopped() {
        synchronized (lock) {
            return stopped;
        }
    }

    private void runReader(Consumer<String> onLine) {
        byte[] buf = new byte[4096];
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        try {
            while (true) {
                int fd;
                synchronized (lock) {
                    fd = readFd;
                }
                if (fd < 0) {
                    break;
                }
                int[] ready = posix.wait(new int[] {fd}, new boolean[] {true}, new boolean[] {false}, 250);
                if ((ready[0] & Posix.POLLIN) == 0 && !isStopped()) {
                    continue;
                }
                int count;
                synchronized (lock) {
                    if (readFd < 0) {
                        break;
                    }
                    count = readNow(readFd, buf);
                    if (count == 0) {
                        break;
                    }
                    if (count < 0) {
                        continue;
                    }
                    if (stopped) {
                        // Drop late writes from child processes that inherited the pipe so they cannot block.
                        continue;
                    }
                    keep(buf, count);
                }
                for (int i = 0; i < count; i++) {
                    byte b = buf[i];
                    if (b == '\n') {
                        byte[] raw = line.toByteArray();
                        line.reset();
                        int len = raw.length > 0 && raw[raw.length - 1] == '\r' ? raw.length - 1 : raw.length;
                        if (!isStopped()) {
                            onLine.accept(new String(raw, 0, len, StandardCharsets.UTF_8));
                        }
                    } else if (line.size() < KEEP_MAX) {
                        line.write(b);
                    }
                }
            }
            if (line.size() > 0 && !isStopped()) {
                onLine.accept(line.toString(StandardCharsets.UTF_8));
            }
        } finally {
            synchronized (lock) {
                if (readFd >= 0) {
                    posix.close(readFd);
                    readFd = -1;
                }
            }
        }
    }

    /** Non-blocking read from {@code fd}: >0 bytes, 0 on EOF, -1 on EAGAIN/EINTR/error. */
    private int readNow(int fd, byte[] buf) {
        try (Arena call = Arena.ofConfined()) {
            MemorySegment nativeBuf = call.allocate(buf.length);
            Posix.Result result = posix.read(fd, nativeBuf, buf.length);
            if (result.failed()) {
                return -1;
            }
            int count = (int) result.value();
            if (count > 0) {
                MemorySegment.copy(nativeBuf, ValueLayout.JAVA_BYTE, 0, buf, 0, count);
            }
            return count;
        }
    }
}
