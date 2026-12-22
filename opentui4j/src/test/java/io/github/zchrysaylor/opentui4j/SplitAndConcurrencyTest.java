package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppProxy;
import io.github.zchrysaylor.opentui4j.host.HostOptions;
import io.github.zchrysaylor.opentui4j.input.InputItem;
import io.github.zchrysaylor.opentui4j.input.InputParser;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.Node;
import io.github.zchrysaylor.opentui4j.nativeapi.OutputTicket;
import io.github.zchrysaylor.opentui4j.nativeapi.PumpResult;
import io.github.zchrysaylor.opentui4j.nativeapi.RenderOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.split.Scrollback;
import io.github.zchrysaylor.opentui4j.split.SplitControl;
import io.github.zchrysaylor.opentui4j.split.SplitFooter;
import io.github.zchrysaylor.opentui4j.split.SplitSnapshot;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SplitAndConcurrencyTest {

    /** Runs {@code action} on another thread and returns what it threw, or {@code null}. */
    private static Throwable onAnotherThread(Runnable action) throws InterruptedException {
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        Thread worker = Thread.ofPlatform().name("opentui-test-worker").start(() -> {
            try {
                action.run();
            } catch (Throwable error) {
                thrown.set(error);
            }
        });
        worker.join(5_000);
        return thrown.get();
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > until) {
                throw new AssertionError("condition not met within 5s");
            }
            Thread.sleep(1);
        }
    }

    /** Pumps a headless Session and returns the output it delivered. */
    private static String drainOutput(Session session) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] scratch = new byte[64 * 1024];
        for (int step = 0; step < 4096; step++) {
            PumpResult result = session.pump(System.nanoTime(), Session.DEFAULT_PUMP_BUDGET);
            switch (result.kind()) {
                case OUTPUT_PENDING -> {
                    OutputTicket ticket = session.copyOutput(scratch);
                    if (ticket != null) {
                        out.write(scratch, 0, ticket.length());
                        session.completeOutput(ticket, true);
                    }
                }
                case AGAIN -> { }
                default -> {
                    return out.toString(StandardCharsets.UTF_8);
                }
            }
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    // ---- thread confinement -------------------------------------------------------------------------------------------

    @Nested
    class ThreadConfinement {

        @Test
        void contextSessionAndNodeRejectOtherThreads() throws Exception {
            try (TestApp test = TestApp.create(10, 2)) {
                Context context = test.app().context();
                Session session = test.app().session();
                TextRenderable text = new TextRenderable(test.app(), "node");
                test.root().add(text);
                test.render();
                Node node = text.node();

                Throwable fromContext = onAnotherThread(context::lastError);
                WrongThreadException error = assertInstanceOf(WrongThreadException.class, fromContext);
                assertTrue(error.getMessage().contains(Thread.currentThread().getName()), error.getMessage());
                assertTrue(error.getMessage().contains("opentui-test-worker"), error.getMessage());

                assertInstanceOf(WrongThreadException.class, onAnotherThread(session::writeLimit));
                assertInstanceOf(WrongThreadException.class, onAnotherThread(node::layout));
                assertInstanceOf(WrongThreadException.class, onAnotherThread(context::close));
                assertFalse(context.isClosed(), "a rejected close leaves the Context open");
                assertSame(Thread.currentThread(), context.ownerThread());

                // The owner thread still works.
                assertTrue(node.layout().intWidth() > 0);
                assertTrue(session.writeLimit() > 0);
            }
        }

        @Test
        void inputParserIsConfinedAndClosesIdempotently() throws Exception {
            InputParser parser = InputParser.standalone();
            List<InputItem> out = new ArrayList<>();
            parser.feed("a".getBytes(StandardCharsets.UTF_8), 1, out);
            assertEquals(1, out.size());

            Throwable thrown = onAnotherThread(() -> parser.feed(new byte[] {'b'}, 2, new ArrayList<>()));
            assertInstanceOf(WrongThreadException.class, thrown);

            parser.close();
            parser.close();
            assertTrue(parser.isClosed());
            assertThrows(OpenTuiException.class, () -> parser.feed(new byte[] {'c'}, 3, out));
            assertThrows(OpenTuiException.class, () -> parser.expire(4, out));
        }

        @Test
        void widgetsUsedFromAWorkerThreadFail() throws Exception {
            try (TestApp test = TestApp.create(20, 2)) {
                TextRenderable text = new TextRenderable(test.app(), "ui");
                test.root().add(text);
                test.render();
                assertInstanceOf(WrongThreadException.class, onAnotherThread(() -> text.node().markDirty()));
            }
        }
    }

    // ---- proxy and spawn ----------------------------------------------------------------------------------------------

    @Nested
    class ProxyAndSpawn {

        @Test
        void theProxyQueueIsBounded() {
            // AppProxyCapacityTest covers the queue itself; this checks an app's proxy at full capacity and its loop.
            try (TestApp test = TestApp.create(10, 1)) {
                AppProxy proxy = test.app().proxy();
                for (int i = 0; i < AppProxy.PROXY_CAPACITY; i++) {
                    assertTrue(proxy.post(() -> { }));
                }
                assertFalse(proxy.post(() -> { }), "a full queue rejects");
                test.runPending();
                assertEquals(0, proxy.pendingCount());
            }
        }

        @Test
        void spawnDeliversTheResultOnTheUiThread() throws Exception {
            try (TestApp test = TestApp.create(20, 2)) {
                App app = test.app();
                TextRenderable status = new TextRenderable(app, "waiting");
                test.root().add(status);
                assertEquals("waiting", test.row(0).stripTrailing());

                Thread ui = Thread.currentThread();
                AtomicReference<Thread> worker = new AtomicReference<>();
                AtomicReference<Thread> callback = new AtomicReference<>();
                CompletableFuture<String> future = app.spawn(() -> {
                    worker.set(Thread.currentThread());
                    return "loaded";
                }, (cx, value) -> {
                    callback.set(Thread.currentThread());
                    status.text(value);
                });
                await(() -> app.proxy().hasPending());
                assertFalse(future.isDone(), "the future completes after the UI callback");
                assertEquals("loaded", test.row(0).stripTrailing());
                assertEquals("loaded", future.get(5, TimeUnit.SECONDS));
                assertTrue(worker.get().isVirtual(), "background work runs on a virtual thread");
                assertSame(ui, callback.get(), "the callback runs on the UI thread");
            }
        }

        @Test
        void spawnDeliversErrorsAndRunnables() throws Exception {
            try (TestApp test = TestApp.create(20, 2)) {
                App app = test.app();
                List<Throwable> errors = new ArrayList<>();
                CompletableFuture<String> failing = app.spawn(() -> {
                    throw new IllegalStateException("boom");
                }, (cx, value) -> { }, (cx, error) -> errors.add(error));
                await(() -> app.proxy().hasPending());
                test.runPending();
                assertEquals(1, errors.size());
                assertEquals("boom", errors.getFirst().getMessage());
                ExecutionException failed = assertThrows(ExecutionException.class,
                        () -> failing.get(5, TimeUnit.SECONDS));
                assertInstanceOf(IllegalStateException.class, failed.getCause());

                TextRenderable done = new TextRenderable(app, "-");
                test.root().add(done);
                CompletableFuture<Void> runnable = app.spawn(() -> { }, cx -> done.text("done"));
                await(() -> app.proxy().hasPending());
                assertEquals("done", test.row(0).stripTrailing());
                runnable.get(5, TimeUnit.SECONDS);

                CompletableFuture<Integer> viaCx = new CompletableFuture<>();
                app.proxy().post(cx -> cx.spawn(() -> 41 + 1, (inner, value) -> viaCx.complete(value)));
                await(() -> {
                    test.runPending();
                    return viaCx.isDone();
                });
                assertEquals(42, viaCx.get(5, TimeUnit.SECONDS));
            }
        }

        @Test
        void closingTheAppDropsPendingCallbacks() throws Exception {
            App app = App.headless(10, 1);
            CountDownLatch release = new CountDownLatch(1);
            List<String> delivered = new ArrayList<>();
            CompletableFuture<String> future = app.spawn(() -> {
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
                return "late";
            }, (cx, value) -> delivered.add(value));
            app.close();
            release.countDown();
            await(future::isDone);
            assertTrue(future.isCancelled());
            assertThrows(CancellationException.class, future::join);
            assertTrue(delivered.isEmpty());
            assertThrows(IllegalStateException.class, () -> app.spawn(() -> "x", (cx, v) -> { }));
        }
    }

    // ---- split footer -------------------------------------------------------------------------------------------------

    @Nested
    class Split {

        @Test
        void hostOptionsCarryTheFooterRows() {
            assertEquals(null, HostOptions.DEFAULT.splitFooter());
            HostOptions options = HostOptions.DEFAULT.withSplitFooter(3).withAlternateScreen(true);
            assertEquals(3, options.splitFooter());
            assertEquals(null, options.withSplitFooter(null).splitFooter());
            assertThrows(IllegalArgumentException.class, () -> HostOptions.DEFAULT.withSplitFooter(0));
            assertEquals(new TerminalSize(80, 3), SplitFooter.rendererSizeFor(new TerminalSize(80, 24), 3));
            assertEquals(new TerminalSize(80, 2), SplitFooter.rendererSizeFor(new TerminalSize(80, 2), 3));
        }

        @Test
        void scrollbackRendersWidgetsIntoSnapshots() {
            try (TestApp test = TestApp.create(30, 3); Scrollback scrollback = Scrollback.create(test.app())) {
                TextRenderable line = new TextRenderable(scrollback.app(), "hello scrollback");
                try (SplitSnapshot snapshot = scrollback.snapshot(line, 30)) {
                    assertEquals(30, snapshot.width());
                    assertEquals(1, snapshot.height());
                    assertTrue(snapshot.trailingNewline());
                    assertSame(test.app().context(), snapshot.buffer().context());
                    assertEquals("hello scrollback", snapshot.buffer().capture().row(0).stripTrailing());
                    assertEquals(16, snapshot.buffer().rowWidths(30)[0], "unwritten trailing cells are trimmed");
                }
                TextRenderable block = new TextRenderable(scrollback.app(), "one\ntwo\nthree");
                try (SplitSnapshot snapshot = scrollback.snapshot(block)) {
                    assertEquals(30, snapshot.width(), "the parent renderer's width by default");
                    assertEquals(3, snapshot.height(), "as tall as the content");
                    assertEquals("one\ntwo\nthree", snapshot.buffer().capture().text());
                }
                TextRenderable foreign = new TextRenderable(test.app(), "wrong app");
                assertThrows(OpenTuiException.class, () -> scrollback.snapshot(foreign, 10));
            }
        }

        @Test
        void draftsCopyIntoBuffers() {
            try (TestApp test = TestApp.create(12, 2)) {
                test.root().add(new TextRenderable(test.app(), "copied"));
                Buffer buffer = Buffer.create(test.app().context(), 12, 2, WidthMethod.UNICODE);
                try (Draft draft = test.app().paint()) {
                    draft.copyToBuffer(buffer);
                    assertTrue(draft.isLive(), "copying does not present");
                }
                assertEquals("copied", buffer.capture().row(0).stripTrailing());
                buffer.close();
            }
        }

        @Test
        void sessionRendersSplitSnapshotsAndControls() {
            try (TestApp test = TestApp.create(30, 3); Scrollback scrollback = Scrollback.create(test.app())) {
                Session session = test.app().session();
                assertTrue(session.splitControl(SplitControl.RESET, 1, 7) >= 0);
                assertTrue(session.splitControl(SplitControl.SYNC, 7) >= 0);
                assertThrows(OpenTuiException.class, () -> session.splitControl(SplitControl.SYNC, 1, 2, 3, 4, 5, 6, 7));

                try (SplitSnapshot snapshot = scrollback.snapshot(new TextRenderable(scrollback.app(), "above the footer"))) {
                    RenderOutcome outcome = session.renderSplit(null, List.of(snapshot), 7, false);
                    assertTrue(outcome.accepted(), outcome.toString());
                    assertTrue(drainOutput(session).contains("above the footer"));

                    Draft draft = test.app().paint();
                    RenderOutcome framed = session.renderSplit(draft, List.of(), 7, true);
                    assertFalse(draft.isLive(), "a returned outcome consumes the draft");
                    assertNotNull(framed);
                    drainOutput(session);
                }
                session.setScreen(false, 30, 3, "\u001b[J".getBytes(StandardCharsets.US_ASCII));
                assertEquals(30, session.rendererState().width());
            }
        }

        @Test
        void splitFooterQueuesAndPresentsScrollback() {
            try (TestApp test = TestApp.create(40, 3); Scrollback scrollback = Scrollback.create(test.app())) {
                App app = test.app();
                Session session = app.session();
                app.root().add(new TextRenderable(app, "footer"));
                SplitFooter footer = SplitFooter.create(session, new TerminalSize(40, 10), 3);
                assertSame(footer, SplitFooter.of(session).orElseThrow());
                assertSame(footer, app.splitFooter().orElseThrow());
                assertEquals(new TerminalSize(40, 3), footer.rendererSize());
                assertEquals(3, footer.footerHeight());
                assertTrue(footer.isSplit());

                SplitSnapshot first = scrollback.snapshot(new TextRenderable(scrollback.app(), "first entry"), 40);
                footer.write(first);
                footer.writeLine("second entry");
                assertEquals(2, footer.queuedCount());
                assertTrue(footer.wantsFrame());
                assertEquals(0, footer.tailColumn(), "rows end with newlines");

                RenderOutcome outcome = footer.present(app.paint(), false);
                assertTrue(outcome.accepted(), outcome.toString());
                String output = drainOutput(session);
                assertTrue(output.contains("first entry"), output);
                assertTrue(output.contains("second entry"), output);
                assertTrue(output.contains("footer"), output);
                footer.settle();
                assertEquals(0, footer.queuedCount());
                assertTrue(first.isClosed(), "written snapshots are closed");
                assertEquals(SplitFooter.Drain.DONE, footer.drain());

                footer.setFooterHeight(5);
                assertEquals(5, footer.footerHeight());
                footer.settle();
                TerminalSize resized = footer.takeResized();
                assertEquals(new TerminalSize(40, 5), resized);
                assertEquals(5, session.rendererState().height());

                footer.writeLine("queued then drained");
                assertEquals(SplitFooter.Drain.SUBMITTED, footer.drain());
                assertTrue(drainOutput(session).contains("queued then drained"));
                assertEquals(SplitFooter.Drain.DONE, footer.drain());

                footer.leave();
                assertFalse(footer.isSplit());
                assertEquals(new TerminalSize(40, 10), footer.rendererSize());
                assertThrows(OpenTuiException.class, () -> footer.writeLine("after leaving"));
                footer.release();
                assertTrue(SplitFooter.of(session).isEmpty());
            }
        }

        @Test
        void splitFooterRejectsForeignSnapshots() {
            try (TestApp test = TestApp.create(20, 2); TestApp other = TestApp.create(20, 2)) {
                SplitFooter footer = SplitFooter.create(test.app().session(), new TerminalSize(20, 8), 2);
                Buffer foreign = Buffer.create(other.app().context(), 20, 1, WidthMethod.UNICODE);
                try (SplitSnapshot snapshot = SplitSnapshot.of(foreign)) {
                    assertThrows(OpenTuiException.class, () -> footer.write(snapshot));
                }
                footer.release();
            }
        }
    }
}
