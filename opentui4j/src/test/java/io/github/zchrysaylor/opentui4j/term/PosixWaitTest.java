package io.github.zchrysaylor.opentui4j.term;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PosixWaitTest {

    @Test
    void darwinWriteWaitCapsUnboundedAndLongTimeoutsOnFullPipe() {
        if (!Posix.available() || Posix.get().platform != Posix.Platform.DARWIN) {
            return;
        }
        Posix posix = Posix.get();
        int[] pipe = posix.pipe();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment chunk = arena.allocate(4096);
            chunk.fill((byte) 'x');
            // Fill the non-blocking pipe until write() hits EAGAIN so the write end is not writable.
            boolean full = false;
            for (int i = 0; i < 256; i++) {
                Posix.Result written = posix.write(pipe[1], chunk, chunk.byteSize());
                if (written.failed() && written.errno() == posix.eagain) {
                    full = true;
                    break;
                }
                assertTrue(written.value() > 0, "unexpected write failure: " + written);
            }
            assertTrue(full, "pipe write end should fill and return EAGAIN");

            int[] fds = {pipe[1]};
            boolean[] readable = {false};
            boolean[] writable = {true};

            long t0 = System.nanoTime();
            int[] unbounded = posix.wait(fds, readable, writable, -1L);
            long unboundedMs = (System.nanoTime() - t0) / 1_000_000L;
            assertEquals(0, unbounded[0], "full pipe should time out instead of reporting writable");
            assertTrue(unboundedMs < 500, "unbounded Darwin write wait should cap promptly, took " + unboundedMs + "ms");

            long t1 = System.nanoTime();
            int[] longWait = posix.wait(fds, readable, writable, 5_000L);
            long longWaitMs = (System.nanoTime() - t1) / 1_000_000L;
            assertEquals(0, longWait[0], "full pipe should time out instead of reporting writable");
            assertTrue(longWaitMs < 500, "long Darwin write wait should cap promptly, took " + longWaitMs + "ms");
        } finally {
            posix.close(pipe[0]);
            posix.close(pipe[1]);
        }
    }

    @Test
    void readOnlyUnboundedWaitBlocksUntilWoken() throws Exception {
        if (!Posix.available()) {
            return;
        }
        Posix posix = Posix.get();
        int[] pipe = posix.pipe();
        CountDownLatch started = new CountDownLatch(1);
        Thread waker = new Thread(() -> {
            try {
                started.await(5, TimeUnit.SECONDS);
                Thread.sleep(80);
                try (Arena arena = Arena.ofConfined()) {
                    MemorySegment one = arena.allocate(1);
                    one.set(ValueLayout.JAVA_BYTE, 0, (byte) 1);
                    posix.write(pipe[1], one, 1);
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }, "posix-wait-waker");
        waker.start();
        try {
            long t0 = System.nanoTime();
            started.countDown();
            int[] ready = posix.wait(new int[] {pipe[0]}, new boolean[] {true}, new boolean[] {false}, -1L);
            long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
            assertTrue((ready[0] & Posix.POLLIN) != 0, "expected POLLIN wakeup, got " + ready[0]);
            assertTrue(elapsedMs >= 50, "read-only unbounded wait must not wake prematurely, took " + elapsedMs + "ms");
            assertTrue(elapsedMs < 2_000, "read-only wait should wake promptly after write, took " + elapsedMs + "ms");
        } finally {
            waker.join(2_000);
            posix.close(pipe[0]);
            posix.close(pipe[1]);
        }
    }
}
