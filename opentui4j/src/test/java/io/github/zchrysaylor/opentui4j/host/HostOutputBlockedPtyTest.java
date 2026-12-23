package io.github.zchrysaylor.opentui4j.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.term.Terminal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HostOutputBlockedPtyTest {

    private static boolean hasPython3() {
        try {
            Process p = new ProcessBuilder("python3", "-c", "import pty, termios").start();
            return p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException | InterruptedException ignored) {
            return false;
        }
    }

    private static String javaBin() {
        return ProcessHandle.current().info().command()
                .orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    }

    @Test
    void pollWithInfiniteTimeoutReturnsImmediatelyWhenLeadingFlushUnblocksOutput(@TempDir Path tempDir)
            throws Exception {
        if (!Terminal.isSupported() || !hasPython3()) {
            return;
        }
        Path stateFile = tempDir.resolve("state.txt");
        Path resultFile = tempDir.resolve("result.txt");
        String script = """
                import os, sys, pty, fcntl, struct, termios, select, subprocess, time

                state_file, result_file, java_bin, cp, main_cls = sys.argv[1:6]
                master, slave = pty.openpty()
                fcntl.ioctl(slave, termios.TIOCSWINSZ, struct.pack("HHHH", 24, 80, 0, 0))
                env = os.environ.copy()
                env["TERM"] = "xterm-256color"
                env["COLORTERM"] = "truecolor"

                proc = subprocess.Popen(
                    [java_bin, "--enable-native-access=ALL-UNNAMED", "-cp", cp, main_cls,
                     "host-unblock", state_file, result_file],
                    stdin=slave, stdout=slave, stderr=subprocess.PIPE,
                    env=env, close_fds=True
                )
                os.close(slave)

                start = time.monotonic()
                # Phase 1: drain setup output until child signals READY.
                while proc.poll() is None and not (os.path.exists(state_file) and "READY" in open(state_file).read()):
                    r, _, _ = select.select([master], [], [], 0.02)
                    if r:
                        try:
                            os.read(master, 4096)
                        except OSError:
                            break
                    if time.monotonic() - start > 5.0:
                        proc.kill()
                        sys.exit(2)

                # Phase 2: pause draining so child's writes fill the PTY buffer and set outputBlocked=true.
                while proc.poll() is None and "BLOCKED" not in open(state_file).read():
                    time.sleep(0.005)
                    if time.monotonic() - start > 5.0:
                        proc.kill()
                        sys.exit(3)

                # Phase 3: drain everything continuously while child sleeps briefly and then enters host.poll(-1).
                # Do NOT send any stdin input: host.poll(-1) must return on its own once leading flush() clears outputBlocked.
                while proc.poll() is None:
                    r, _, _ = select.select([master], [], [], 0.05)
                    if r:
                        try:
                            os.read(master, 4096)
                        except OSError:
                            break
                    if time.monotonic() - start > 5.0:
                        proc.kill()
                        sys.stderr.write("HUNG in host.poll(-1) after leading flush unblocked output\\n")
                        sys.exit(4)

                os.close(master)
                err = proc.stderr.read().decode("utf-8", errors="replace")
                if err:
                    sys.stderr.write(err)
                sys.exit(proc.returncode or 0)
                """;

        Process driver = new ProcessBuilder(
                "python3", "-c", script,
                stateFile.toString(),
                resultFile.toString(),
                javaBin(),
                System.getProperty("java.class.path"),
                PtyChild.class.getName()
        ).redirectErrorStream(true).start();

        String output = new String(driver.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(driver.waitFor(10, TimeUnit.SECONDS), "PTY driver timed out: " + output);
        assertEquals(0, driver.exitValue(), "PTY child failed or hung: " + output);

        String result = Files.readString(resultFile, StandardCharsets.UTF_8).trim();
        assertTrue(result.startsWith("OK "), "unexpected result: " + result + " / " + output);
        long pollMs = Long.parseLong(result.split(" ")[1]);
        assertTrue(pollMs < 500, "host.poll(-1) should return promptly when leading flush unblocks, took " + pollMs + "ms");
    }

    @Test
    void liveAppAnimationDoesNotFreezeUnderBurstyPtyDraining(@TempDir Path tempDir) throws Exception {
        if (!Terminal.isSupported() || !hasPython3()) {
            return;
        }
        Path resultFile = tempDir.resolve("app-result.txt");
        String script = """
                import os, sys, pty, fcntl, struct, termios, select, subprocess, time

                result_file, java_bin, cp, main_cls = sys.argv[1:5]
                master, slave = pty.openpty()
                fcntl.ioctl(slave, termios.TIOCSWINSZ, struct.pack("HHHH", 24, 80, 0, 0))
                env = os.environ.copy()
                env["TERM"] = "xterm-256color"
                env["COLORTERM"] = "truecolor"

                proc = subprocess.Popen(
                    [java_bin, "--enable-native-access=ALL-UNNAMED", "-cp", cp, main_cls,
                     "app-live", result_file, "60"],
                    stdin=slave, stdout=slave, stderr=subprocess.PIPE,
                    env=env, close_fds=True
                )
                os.close(slave)

                start = time.monotonic()
                last_activity = start
                while proc.poll() is None:
                    r, _, _ = select.select([master], [], [], 0.05)
                    if r:
                        try:
                            for _ in range(8):
                                r2, _, _ = select.select([master], [], [], 0.0005)
                                if not r2:
                                    break
                                chunk = os.read(master, 4096)
                                if not chunk:
                                    break
                                last_activity = time.monotonic()
                        except OSError:
                            break
                    # Pause slightly past a 60 FPS frame interval to exercise the outputBlocked->unblocked window.
                    time.sleep(0.017)
                    if time.monotonic() - last_activity > 1.5:
                        proc.kill()
                        sys.stderr.write("APP FROZE during live animation\\n")
                        sys.exit(5)
                    if time.monotonic() - start > 10.0:
                        proc.kill()
                        sys.stderr.write("APP TIMED OUT\\n")
                        sys.exit(6)

                os.close(master)
                err = proc.stderr.read().decode("utf-8", errors="replace")
                if err:
                    sys.stderr.write(err)
                sys.exit(proc.returncode or 0)
                """;

        Process driver = new ProcessBuilder(
                "python3", "-c", script,
                resultFile.toString(),
                javaBin(),
                System.getProperty("java.class.path"),
                PtyChild.class.getName()
        ).redirectErrorStream(true).start();

        String output = new String(driver.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(driver.waitFor(15, TimeUnit.SECONDS), "PTY driver timed out: " + output);
        assertEquals(0, driver.exitValue(), "live App animation froze or failed: " + output);
        assertEquals("DONE 60", Files.readString(resultFile, StandardCharsets.UTF_8).trim());
    }

    /** Child entry point launched by the PTY driver above. */
    public static final class PtyChild {
        public static void main(String[] args) throws Exception {
            switch (args[0]) {
                case "host-unblock" -> runHostUnblock(Path.of(args[1]), Path.of(args[2]));
                case "app-live" -> runAppLive(Path.of(args[1]), Integer.parseInt(args[2]));
                default -> throw new IllegalArgumentException("unknown mode: " + args[0]);
            }
        }

        private static void runHostUnblock(Path stateFile, Path resultFile) throws Exception {
            try (Host host = Host.start(HostOptions.DEFAULT.withCapabilityWindow(Duration.ZERO))) {
                List<Event> events = new ArrayList<>();
                // Expire any initial capability-reply expectation immediately.
                host.poll(0, events);
                Files.writeString(stateFile, "READY\n", StandardCharsets.UTF_8);
                // Give the driver a moment to see READY and stop reading the PTY master.
                Thread.sleep(50);

                byte[] chunk = new byte[512];
                Arrays.fill(chunk, (byte) 'A');
                for (int i = 0; i < 512 && !host.outputBlocked(); i++) {
                    host.session().write(chunk);
                    host.poll(0, events);
                }
                if (!host.outputBlocked()) {
                    Files.writeString(resultFile, "FAIL never blocked\n", StandardCharsets.UTF_8);
                    System.exit(10);
                }
                Files.writeString(stateFile, "READY\nBLOCKED\n", StandardCharsets.UTF_8);
                // Wait for the PTY master to drain the kernel buffer before entering poll(-1).
                Thread.sleep(60);

                events.clear();
                long t0 = System.nanoTime();
                host.poll(-1, events);
                long pollMs = (System.nanoTime() - t0) / 1_000_000L;
                if (host.outputBlocked()) {
                    Files.writeString(resultFile, "FAIL still blocked after " + pollMs + "ms\n", StandardCharsets.UTF_8);
                    System.exit(11);
                }
                Files.writeString(resultFile, "OK " + pollMs + "\n", StandardCharsets.UTF_8);
            }
        }

        private static void runAppLive(Path resultFile, int targetFrames) throws Exception {
            AtomicInteger frames = new AtomicInteger();
            App app = App.create(AppOptions.DEFAULT.withMaxFps(60));
            CustomRenderable canvas = new CustomRenderable(app, painter -> {
                int f = frames.incrementAndGet();
                int w = Math.min(40, Math.max(1, painter.width()));
                int h = Math.min(4, Math.max(1, painter.height()));
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int r = (x * 7 + f * 13) & 0xff;
                        int g = (y * 31 + f * 9) & 0xff;
                        int b = ((x + y) * 11 + f * 5) & 0xff;
                        painter.drawCell(x, y, '#',
                                Style.of(Color.rgb(r, g, b), Color.rgb(255 - r, 255 - g, 255 - b)));
                    }
                }
                if (f >= targetFrames) {
                    app.quit();
                }
            });
            canvas.widthPercent(100).heightPercent(100).live(true);
            app.root().add(canvas);
            app.run();
            Files.writeString(resultFile, "DONE " + frames.get() + "\n", StandardCharsets.UTF_8);
        }
    }
}
