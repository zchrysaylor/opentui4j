package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.animation.Timeline;
import io.github.zchrysaylor.opentui4j.animation.TimelineEngine;
import io.github.zchrysaylor.opentui4j.animation.Tween;
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.console.ConsoleOptions;
import io.github.zchrysaylor.opentui4j.console.ConsolePosition;
import io.github.zchrysaylor.opentui4j.console.TerminalConsole;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Capabilities;
import io.github.zchrysaylor.opentui4j.nativeapi.CapabilityFlags;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Cell;
import io.github.zchrysaylor.opentui4j.nativeapi.Multiplexer;
import io.github.zchrysaylor.opentui4j.nativeapi.OutputTicket;
import io.github.zchrysaylor.opentui4j.nativeapi.PumpResult;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.post.Filter;
import io.github.zchrysaylor.opentui4j.post.PostEffects;
import io.github.zchrysaylor.opentui4j.post.PostFilters;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.split.ScrollbackSurface;
import io.github.zchrysaylor.opentui4j.split.SplitFooter;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import io.github.zchrysaylor.opentui4j.testing.CapturedFrame;
import io.github.zchrysaylor.opentui4j.testing.CapturedSpan;
import io.github.zchrysaylor.opentui4j.testing.TerminalCapabilitiesPresets;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import io.github.zchrysaylor.opentui4j.testing.TestRecorder;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The console overlay, post effects, timeline engine, scrollback surfaces, and testing harness. */
class SubsystemsAndTestingParityTest {
    private static final Color WHITE = Color.rgb(255, 255, 255);

    // ---- console -----------------------------------------------------------------------------------------------------

    @Nested
    class Console {

        @Test
        void storesEntriesWhileHidden() {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app());
                assertSame(console, TerminalConsole.of(test.app()));
                console.log("a");
                console.info("b");
                console.warn("c");
                console.error("d");
                console.debug("e");
                assertEquals(List.of("a", "b", "c", "d", "e"),
                        console.entries().stream().map(TerminalConsole.LogEntry::message).toList());
                assertEquals(List.of(TerminalConsole.LogLevel.values()),
                        console.entries().stream().map(TerminalConsole.LogEntry::level).toList());
                assertFalse(console.isVisible());
                assertEquals("", test.screenText().strip());
            }
        }

        @Test
        void paintsOverTheAppAndToggles() {
            try (TestApp test = TestApp.create(40, 10)) {
                test.root().add(new TextRenderable(test.app(), "app text"));
                TerminalConsole console = TerminalConsole.of(test.app());
                console.warn("low disk");
                console.toggle();
                assertTrue(console.isVisible());
                Capture shown = test.render();
                assertEquals("app text", shown.row(0).stripTrailing());
                // 30% of 10 rows: a title bar and two rows.
                assertTrue(shown.row(7).contains("Console"), shown.text());
                assertTrue(shown.row(7).contains("[Copy]"), shown.text());
                assertTrue(shown.row(8).contains("[WARN] low disk"), shown.text());
                Cell letter = shown.cell(shown.row(8).indexOf("low"), 8);
                assertEquals(0xFFFF00, letter.fg().rgbValue());

                console.toggle();
                assertFalse(console.isVisible());
                assertEquals("app text", test.screenText().strip());
            }
        }

        @Test
        void messagesHideTheTextBelow() {
            try (TestApp test = TestApp.create(40, 4)) {
                test.root().add(new TextRenderable(test.app(), ("X".repeat(40) + "\n").repeat(3) + "X".repeat(40)));
                TerminalConsole console = TerminalConsole.of(test.app(), ConsoleOptions.DEFAULT.withSizePercent(100));
                console.info("two words");
                console.show();
                assertFalse(test.screenText().contains("X"), test.screenText());
                assertTrue(test.row(1).contains("[INFO] two words"), test.screenText());
            }
        }

        @Test
        void movesAndResizes() {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app(),
                        ConsoleOptions.DEFAULT.withPosition(ConsolePosition.TOP).withSizePercent(50).withTitle("Logs"));
                console.show();
                assertTrue(test.row(0).contains("Logs"));
                assertEquals(5, console.bounds().intHeight());

                console.position(ConsolePosition.RIGHT);
                assertEquals(20, console.bounds().x());
                assertEquals(10, console.bounds().intHeight());
                assertTrue(test.row(0).substring(20).contains("Logs"));

                console.position(ConsolePosition.BOTTOM);
                test.pressKey("-");
                assertEquals(45, console.sizePercent());
                test.type("+");
                assertEquals(50, console.sizePercent());
                console.sizePercent(500);
                assertEquals(100, console.sizePercent());
                console.sizePercent(50);

                test.resize(30, 20);
                assertEquals(10, console.bounds().y());
                assertTrue(test.row(10).contains("Logs"), test.screenText());
                assertEquals(ConsolePosition.LEFT, ConsolePosition.BOTTOM.next());
                assertEquals(ConsolePosition.RIGHT, ConsolePosition.BOTTOM.previous());
            }
        }

        @Test
        void scrollsAndFollowsTheEnd() {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app(), ConsoleOptions.DEFAULT.withSizePercent(50));
                for (int i = 0; i < 20; i++) {
                    console.log("entry " + i + ".");
                }
                console.show();
                // Rows 6 to 9 show entries.
                assertTrue(test.row(9).contains("entry 19."));
                assertTrue(test.row(6).contains("entry 16."));

                console.scrollUp(3);
                assertTrue(test.row(9).contains("entry 16."), test.screenText());
                console.log("entry 20.");
                assertTrue(test.row(9).contains("entry 16."), "a scrolled console stays");
                console.scrollDown(100);
                assertTrue(test.row(9).contains("entry 20."));
                console.log("entry 21.");
                assertTrue(test.row(9).contains("entry 21."), "at the end it follows");

                test.pressKey("pageup");
                assertTrue(test.row(9).contains("entry 17."), test.screenText());
                test.pressKey("up");
                assertTrue(test.row(9).contains("entry 16."));
                test.pressKey("down");
                assertTrue(test.row(9).contains("entry 17."));
                test.scroll(5, 8, -1);
                assertTrue(test.row(9).contains("entry 16."));
                console.scrollToTop();
                assertTrue(test.row(6).contains("entry 0."));
                console.scrollToBottom();
                assertTrue(test.row(9).contains("entry 21."));

                test.pressKey("ctrl+l");
                assertTrue(console.entries().isEmpty());
                assertFalse(test.screenText().contains("entry"));
            }
        }

        @Test
        void wrapsAndEscapesMessages() {
            try (TestApp test = TestApp.create(30, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app(), ConsoleOptions.DEFAULT.withSizePercent(100));
                console.log("first\nsecond \u001b[31m");
                console.log("漢".repeat(12));
                console.show();
                Capture shown = test.render();
                assertTrue(shown.row(1).endsWith("first") || shown.row(1).stripTrailing().endsWith("first"));
                assertEquals("   second \\x1b[31m", shown.row(2).stripTrailing());
                // The prefix "[HH:mm:ss] [LOG] " takes 17 of 29 cells, so six wide characters fit and six wrap.
                assertTrue(shown.row(3).stripTrailing().endsWith("漢".repeat(6)), shown.text());
                assertEquals("   " + "漢".repeat(6), shown.row(4).stripTrailing());
            }
        }

        @Test
        void dropsOldEntries() {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app(), ConsoleOptions.DEFAULT.withMaxStoredLogs(3));
                console.show();
                test.render();
                for (int i = 0; i < 5; i++) {
                    console.log("n" + i);
                    test.render();
                }
                assertEquals(List.of("n2", "n3", "n4"),
                        console.entries().stream().map(TerminalConsole.LogEntry::message).toList());
                assertTrue(test.row(9).contains("n4"));
                console.scrollToTop();
                assertTrue(test.row(8).contains("n2"), test.screenText());
            }
        }

        @Test
        void keysActOnlyWhileShown() {
            try (TestApp test = TestApp.create(40, 10)) {
                List<String> appKeys = new ArrayList<>();
                test.app().onKey((cx, key) -> appKeys.add(key.keyName()));
                TerminalConsole console = TerminalConsole.of(test.app());
                test.pressKey("escape");
                console.show();
                test.pressKey("escape");
                assertFalse(console.isVisible());
                assertEquals(List.of("escape"), appKeys, "the console takes its keys");
                console.show();
                test.type("x");
                assertEquals(List.of("escape", "x"), appKeys, "others pass");

                console.keyBindings(List.of(KeyBinding.unbind("escape"),
                        KeyBinding.of("q", TerminalConsole.Action.CLOSE)));
                test.pressKey("escape");
                assertTrue(console.isVisible());
                test.type("q");
                assertFalse(console.isVisible());
            }
        }

        @Test
        void copiesLogs() {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app());
                assertFalse(console.copyLogs());
                console.info("one");
                console.error("two");
                assertTrue(console.copyLogs());
                assertTrue(test.lastCopiedText().matches(
                        "\\[\\d\\d:\\d\\d:\\d\\d] \\[INFO] one\n\\[\\d\\d:\\d\\d:\\d\\d] \\[ERROR] two"),
                        test.lastCopiedText());
                console.log("three");
                console.show();
                test.click(test.row(7).indexOf("[Copy]"), 7);
                assertTrue(test.lastCopiedText().endsWith("three"));
            }
        }

        @Test
        void takesTheMouseFromWhatItCovers() {
            try (TestApp test = TestApp.create(20, 10)) {
                List<MouseEventKind> events = new ArrayList<>();
                test.root().add(new CustomRenderable(test.app()).size(20, 10)
                        .onMouse((cx, event) -> events.add(event.kind())));
                TerminalConsole console = TerminalConsole.of(test.app());
                console.show();
                test.click(2, 9);
                assertTrue(events.isEmpty());
                console.hide();
                test.click(2, 9);
                assertEquals(List.of(MouseEventKind.DOWN, MouseEventKind.UP), events);
            }
        }

        @Test
        void logsFromOtherThreads() throws InterruptedException {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app());
                Thread worker = Thread.ofVirtual().start(() -> console.info("from a worker"));
                worker.join(5_000);
                assertTrue(console.entries().isEmpty());
                test.runPending();
                assertEquals("from a worker", console.entries().getFirst().message());
            }
        }

        @Test
        void debugModeShowsTheCaller() {
            try (TestApp test = TestApp.create(80, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app(),
                        ConsoleOptions.DEFAULT.withStartInDebugMode(true));
                console.debug("where");
                String source = console.entries().getFirst().source();
                assertTrue(source.startsWith("SubsystemsAndTestingParityTest.java:"), source);
                console.show();
                assertTrue(test.row(8).contains("[" + source + "] where"), test.screenText());
                console.debugMode(false);
                assertFalse(test.screenText().contains(source));
            }
        }

        /**
         * Only an interactive {@link App#run()} captures stderr, so this emits a captured line the way the app does: to
         * its stderr handlers on the UI thread.
         */
        @Test
        @SuppressWarnings("unchecked")
        void forwardsCapturedStderr() throws ReflectiveOperationException {
            try (TestApp test = TestApp.create(40, 10)) {
                App app = test.app();
                TerminalConsole console = TerminalConsole.of(app);
                Field field = App.class.getDeclaredField("stderrHandlers");
                field.setAccessible(true);
                Constructor<Cx> cx = Cx.class.getDeclaredConstructor(App.class);
                cx.setAccessible(true);
                ((Handlers<String>) field.get(app)).emit(cx.newInstance(app), "library noise");
                TerminalConsole.LogEntry entry = console.entries().getFirst();
                assertEquals(TerminalConsole.LogLevel.ERROR, entry.level());
                assertEquals("library noise", entry.message());
                console.close();
                ((Handlers<String>) field.get(app)).emit(cx.newInstance(app), "after closing");
                assertTrue(TerminalConsole.of(app).entries().isEmpty(), "a closed console stops listening");
            }
        }

        @Test
        void closesAndSurvivesAClearedRoot() {
            try (TestApp test = TestApp.create(40, 10)) {
                TerminalConsole console = TerminalConsole.of(test.app());
                test.root().clearChildren();
                console.show();
                assertTrue(test.row(7).contains("Console"));
                console.close();
                console.close();
                assertEquals("", test.screenText().strip());
                assertThrows(IllegalStateException.class, console::show);
                console.log("dropped");
                assertTrue(console.entries().isEmpty());
                assertNotEquals(console, TerminalConsole.of(test.app()));
            }
        }

        @Test
        void validatesOptions() {
            assertEquals(30, ConsoleOptions.DEFAULT.sizePercent());
            assertEquals(1000, ConsoleOptions.DEFAULT.maxStoredLogs());
            assertEquals(ConsolePosition.BOTTOM, ConsoleOptions.DEFAULT.position());
            assertEquals(WHITE, ConsoleOptions.DEFAULT.withColorInfo(WHITE).colorInfo());
            assertThrows(IllegalArgumentException.class, () -> ConsoleOptions.DEFAULT.withSizePercent(0));
            assertThrows(IllegalArgumentException.class, () -> ConsoleOptions.DEFAULT.withMaxStoredLogs(0));
        }
    }

    // ---- post filters and effects ------------------------------------------------------------------------------------

    @Nested
    class PostProcessing {
        private static final int COLS = 24;
        private static final int ROWS = 10;
        private static final Color TEXT = Color.rgb(200, 120, 40);
        private static final Color FILL = Color.rgb(40, 80, 160);

        /** A filled screen with text on every row. */
        private static TestApp scene() {
            TestApp test = TestApp.create(COLS, ROWS);
            test.root().add(new CustomRenderable(test.app(), painter -> {
                painter.clear(FILL);
                for (int y = 0; y < painter.height(); y++) {
                    painter.drawText("row " + y, 2, y, TEXT);
                }
            }).size(COLS, ROWS));
            return test;
        }

        private static Capture filtered(Filter filter, int... frameGapsMs) {
            try (TestApp test = scene()) {
                test.app().addFilter(filter);
                Capture capture = test.render();
                for (int gap : frameGapsMs) {
                    test.advanceTime(Duration.ofMillis(gap));
                    capture = test.render();
                }
                return capture;
            }
        }

        private static Capture plain() {
            try (TestApp test = scene()) {
                return test.render();
            }
        }

        private static int brightness(Color color) {
            return color.r() + color.g() + color.b();
        }

        @Test
        void scanlinesDimSomeBackgrounds() {
            Capture out = filtered(PostFilters.scanlines(0.5f, 3));
            assertEquals(Color.rgb(20, 40, 80).rgbValue(), out.cell(0, 0).bg().rgbValue());
            assertEquals(FILL.rgbValue(), out.cell(0, 1).bg().rgbValue());
            assertEquals(FILL.rgbValue(), out.cell(0, 2).bg().rgbValue());
            assertEquals(Color.rgb(20, 40, 80).rgbValue(), out.cell(0, 3).bg().rgbValue());
            assertEquals(TEXT.rgbValue(), out.cell(2, 0).fg().rgbValue(), "text keeps its color");
            assertEquals(plain(), filtered(PostFilters.scanlines(0.5f, 0)));
        }

        @Test
        void invertGainBrightnessAndSaturation() {
            assertEquals(Color.rgb(215, 175, 95).rgbValue(), filtered(PostFilters.invert(1f)).cell(0, 0).bg().rgbValue());
            assertEquals(Color.rgb(80, 160, 255).rgbValue(), filtered(PostFilters.gain(2f)).cell(0, 0).bg().rgbValue());
            assertEquals(Color.rgb(91, 131, 211).rgbValue(),
                    filtered(PostFilters.brightness(0.2f)).cell(0, 0).bg().rgbValue());
            Color gray = filtered(PostFilters.saturation(0f)).cell(0, 0).bg();
            assertEquals(gray.r(), gray.g());
            assertEquals(gray.g(), gray.b());
            Capture plain = plain();
            assertEquals(plain, filtered(PostFilters.invert(0f)));
            assertEquals(plain, filtered(PostFilters.gain(1f)));
            assertEquals(plain, filtered(PostFilters.brightness(0f)));
            assertEquals(plain, filtered(PostFilters.saturation(1f)));
        }

        @Test
        void noiseBrightensAndDims() {
            Filter noise = PostFilters.noise(0.5f, new Random(1));
            assertTrue(noise.animated());
            Capture out = filtered(noise);
            int brighter = 0;
            int darker = 0;
            for (Cell cell : out.cells()) {
                int change = brightness(cell.bg()) - brightness(FILL);
                assertTrue(Math.abs(change) <= brightness(FILL) / 2 + 2, "at most half: " + change);
                brighter += change > 0 ? 1 : 0;
                darker += change < 0 ? 1 : 0;
            }
            assertTrue(brighter > COLS && darker > COLS, brighter + " brighter, " + darker + " darker");
        }

        @Test
        void chromaticAberrationSplitsChannels() {
            Capture plain = plain();
            Capture out = filtered(PostFilters.chromaticAberration(3));
            boolean changed = false;
            for (int y = 0; y < ROWS; y++) {
                for (int x = 0; x < COLS; x++) {
                    assertEquals(plain.cell(x, y).fg().g(), out.cell(x, y).fg().g(), "green stays");
                    assertEquals(plain.cell(x, y).bg(), out.cell(x, y).bg());
                    changed |= plain.cell(x, y).fg().rgbValue() != out.cell(x, y).fg().rgbValue();
                }
            }
            assertTrue(changed);
            assertEquals(plain, filtered(PostFilters.chromaticAberration(0)));
        }

        @Test
        void asciiArtFollowsTheBackground() {
            Capture out = filtered(PostFilters.asciiArt("ab#", Color.rgb(0, 255, 0), Color.rgb(9, 9, 9)));
            // The fill's luminance is about 0.30, in the first third.
            assertEquals("a".repeat(COLS), out.row(4));
            assertEquals(Color.rgb(0, 255, 0).rgbValue(), out.cell(3, 3).fg().rgbValue());
            assertEquals(Color.rgb(9, 9, 9).rgbValue(), out.cell(3, 3).bg().rgbValue());
            assertNotEquals(plain().text(), filtered(PostFilters.asciiArt()).text());
            assertThrows(IllegalArgumentException.class, () -> PostFilters.asciiArt("", WHITE, WHITE));
        }

        @Test
        void bloomLightsNeighbors() {
            try (TestApp test = TestApp.create(11, 7)) {
                Color dark = Color.rgb(10, 10, 10);
                test.root().add(new CustomRenderable(test.app(), painter -> {
                    painter.clear(dark);
                    painter.drawText(".".repeat(painter.width()), 0, 3, dark);
                    painter.fillRect(5, 3, 1, 1, WHITE);
                }).size(11, 7));
                PostFilters.BloomEffect bloom = new PostFilters.BloomEffect().threshold(0.9f).strength(0.5f).radius(2);
                test.app().addFilter(bloom);
                Capture out = test.render();
                // Cells nothing drew text in may have white text colors, so check a row whose own colors are dark.
                assertTrue(brightness(out.cell(6, 3).bg()) > brightness(dark));
                assertTrue(brightness(out.cell(6, 3).bg()) >= brightness(out.cell(7, 3).bg()));
                assertEquals(0.9f, bloom.threshold());
                assertEquals(0f, bloom.strength(-1f).strength());
                assertEquals(dark.rgbValue(), test.render().cell(6, 3).bg().rgbValue(), "no strength, no bloom");
            }
        }

        @Test
        void vignetteDarkensCorners() {
            PostEffects.VignetteEffect vignette = new PostEffects.VignetteEffect(0.8f);
            assertFalse(vignette.animated());
            Capture out = filtered(vignette);
            assertEquals(brightness(FILL), brightness(out.cell(COLS / 2, ROWS / 2).bg()));
            assertTrue(brightness(out.cell(0, 0).bg()) < brightness(FILL) / 3);
            // The same instance follows a new size and strength.
            try (TestApp test = scene()) {
                test.app().addFilter(vignette);
                test.resize(12, 6);
                assertTrue(brightness(test.render().cell(0, 0).bg()) < brightness(FILL) / 3);
                vignette.strength(0f);
                assertEquals(FILL.rgbValue(), test.render().cell(0, 0).bg().rgbValue());
            }
        }

        @Test
        void vignetteKeepsComplexGlyphsInOneStyle() {
            try (TestApp test = TestApp.create(COLS, 3)) {
                test.root().add(new CustomRenderable(test.app(), painter -> {
                    painter.clear(FILL);
                    painter.drawText("പരിശോധിക്കൽ|", 2, 1, TEXT);
                }).size(COLS, 3));
                test.app().addFilter(new PostEffects.VignetteEffect(0.8f));
                CapturedFrame frame = test.captureSpans();
                CapturedSpan first = frame.lines().get(1).spans().stream()
                        .filter(span -> span.text().codePoints().anyMatch(c -> c > 0x7f)).findFirst().orElseThrow();
                assertTrue(first.text().codePointCount(0, first.text().length()) > 2, first.text());
            }
        }

        @Test
        void distortionMovesAndRecolorsRows() {
            Capture plain = plain();
            PostEffects.DistortionEffect flip = new PostEffects.DistortionEffect(new Random(3))
                    .glitchChancePerSecond(1000).glitchDuration(1, 1).colorGlitchChance(0).shiftFlipRatio(0);
            assertTrue(flip.animated());
            Capture flipped = filtered(flip, 100);
            boolean mirrored = false;
            for (int y = 0; y < ROWS; y++) {
                mirrored |= flipped.row(y).equals(new StringBuilder(plain.row(y)).reverse().toString());
            }
            assertTrue(mirrored, flipped.text());

            PostEffects.DistortionEffect shift = new PostEffects.DistortionEffect(new Random(5))
                    .glitchChancePerSecond(1000).glitchDuration(1, 1).colorGlitchChance(0).shiftFlipRatio(1);
            assertNotEquals(plain.text(), filtered(shift, 100).text());

            PostEffects.DistortionEffect color = new PostEffects.DistortionEffect(new Random(7))
                    .glitchChancePerSecond(1000).glitchDuration(1, 1).colorGlitchChance(1);
            Capture recolored = filtered(color, 100);
            assertEquals(plain.text(), recolored.text());
            assertNotEquals(plain, recolored);

            // The burst ends, and no chance means no other.
            Capture ended = filtered(new PostEffects.DistortionEffect().glitchChancePerSecond(0), 100, 2000);
            assertEquals(plain, ended);
        }

        @Test
        void distortionKeepsWideGlyphs() {
            try (TestApp test = TestApp.create(12, 1)) {
                test.root().add(new TextRenderable(test.app(), "ab漢字cd"));
                test.app().addFilter(new PostEffects.DistortionEffect(new Random(3)).glitchChancePerSecond(1000)
                        .glitchDuration(1, 1).colorGlitchChance(0).shiftFlipRatio(0));
                test.render();
                test.advanceTime(Duration.ofMillis(100));
                assertEquals("ab漢字cd", test.screenText());
            }
        }

        @Test
        void cloudsDarkenBackgroundsAndMove() {
            PostEffects.CloudsEffect clouds =
                    new PostEffects.CloudsEffect(0.3f, 0.001f, 1f, 1f, new Random(1));
            assertTrue(clouds.animated());
            Capture first = filtered(clouds);
            boolean darker = false;
            for (Cell cell : first.cells()) {
                assertTrue(brightness(cell.bg()) <= brightness(FILL));
                darker |= brightness(cell.bg()) < brightness(FILL);
            }
            assertTrue(darker);
            assertEquals(TEXT.rgbValue(), first.cell(2, 0).fg().rgbValue());
            assertNotEquals(first, filtered(clouds, 1000));
            assertEquals(0.001f, clouds.scale(-1f).scale());
        }

        @Test
        void flamesBurnFromTheBottom() {
            PostEffects.FlamesEffect flames = new PostEffects.FlamesEffect(0.2f, 0.002f, 1f, new Random(1));
            Capture first = filtered(flames);
            int top = 0;
            int bottom = 0;
            for (int x = 0; x < COLS; x++) {
                top += first.cell(x, 0).bg().r();
                bottom += first.cell(x, ROWS - 1).bg().r();
            }
            assertTrue(bottom > top, bottom + " below, " + top + " above");
            assertTrue(bottom > COLS * FILL.r());
            assertNotEquals(first, filtered(flames, 1000));
        }

        @Test
        void crtBarRollsDown() {
            PostEffects.CRTRollingBarEffect bar = new PostEffects.CRTRollingBarEffect(2f, 0.3f, 1f, 0f);
            assertTrue(bar.animated());
            assertTrue(brightness(filtered(bar).cell(0, 0).bg()) > brightness(FILL));
            Capture later = filtered(bar, 1000, 1000);
            assertEquals(brightness(FILL), brightness(later.cell(0, 0).bg()));
            assertTrue(brightness(later.cell(0, 4).bg()) > brightness(FILL), "four rows after two seconds");
            assertEquals(0.5f, bar.height(9f).height());
        }

        @Test
        void allEffectsChainOnADefaultScreen() {
            try (TestApp test = TestApp.create(30, 8)) {
                test.root().add(new TextRenderable(test.app(), "wide 漢字 and 👩‍👩‍👧 family"));
                List<Filter> filters = List.of(PostFilters.scanlines(), PostFilters.invert(0.5f), PostFilters.noise(0.2f),
                        PostFilters.chromaticAberration(2), new PostFilters.BloomEffect(),
                        new PostEffects.VignetteEffect(), new PostEffects.DistortionEffect().glitchChancePerSecond(50),
                        new PostEffects.CloudsEffect(), new PostEffects.FlamesEffect(),
                        new PostEffects.CRTRollingBarEffect(), PostFilters.asciiArt());
                filters.forEach(test.app()::addFilter);
                for (int frame = 0; frame < 30; frame++) {
                    test.advanceTime(Duration.ofMillis(33));
                    test.render();
                }
                filters.forEach(test.app()::removeFilter);
                assertTrue(test.row(0).contains("漢字"), "nothing sticks to later frames");
            }
        }
    }

    // ---- timelines ---------------------------------------------------------------------------------------------------

    @Nested
    class Timelines {

        @Test
        void nestedTimelinesPlayAtTheirPosition() {
            List<String> events = new ArrayList<>();
            double[] value = {-1};
            Timeline child = new Timeline().add(new Tween(0, 100).durationMs(100).onUpdate(v -> value[0] = v))
                    .call(50, () -> events.add("child half")).onComplete(() -> events.add("child done"));
            Timeline parent = new Timeline().add(200, child).call(100, () -> events.add("parent"))
                    .onComplete(() -> events.add("parent done"));
            assertSame(parent, child.parent());
            assertEquals(300, parent.durationMs());

            parent.play();
            parent.update(150);
            assertEquals(-1, value[0]);
            assertFalse(child.isPlaying());
            parent.update(75);
            assertEquals(25, value[0], 1e-9);
            assertTrue(child.isPlaying());
            parent.update(50);
            assertEquals(75, value[0], 1e-9);
            parent.update(1000);
            assertEquals(100, value[0], 1e-9);
            assertEquals(List.of("parent", "child half", "child done", "parent done"), events);
            assertTrue(child.isFinished());

            parent.restart();
            assertFalse(child.isFinished());
            parent.update(210);
            assertEquals(10, value[0], 1e-9);
        }

        @Test
        void manySmallUpdatesFinishNestedTimelines() {
            int[] done = {0};
            Timeline inner = new Timeline().add(new Tween(0, 1).durationMs(33.3)).onComplete(() -> done[0]++);
            Timeline middle = new Timeline().add(0.7, inner).onComplete(() -> done[0]++);
            Timeline outer = new Timeline().add(0.1, middle).onComplete(() -> done[0]++).play();
            for (int i = 0; i < 342; i++) {
                outer.update(0.1);
            }
            assertEquals(3, done[0]);
        }

        @Test
        void seekReachesNestedTimelines() {
            double[] value = {0};
            Timeline inner = new Timeline().add(new Tween(0, 100).durationMs(100).onUpdate(v -> value[0] = v));
            Timeline middle = new Timeline().add(50, inner);
            Timeline outer = new Timeline().add(100, middle);
            assertEquals(250, outer.durationMs());
            outer.seek(190);
            assertEquals(40, value[0], 1e-9);
            assertFalse(inner.isPlaying());
            outer.play();
            assertTrue(inner.isPlaying());
            outer.update(10);
            assertEquals(50, value[0], 1e-9);
            outer.seek(120);
            assertFalse(inner.isPlaying());
            outer.update(40);
            assertEquals(10, value[0], 1e-9);
            outer.seek(1e9);
            assertTrue(outer.isFinished() && middle.isFinished() && inner.isFinished());
            assertEquals(100, value[0], 1e-9);
        }

        @Test
        void loopsWithNestedTimelines() {
            int[] runs = {0};
            Timeline child = new Timeline().add(new Tween(0, 1).durationMs(50)).onComplete(() -> runs[0]++);
            Timeline parent = new Timeline().add(50, child).loop(true).play();
            for (int i = 0; i < 25; i++) {
                parent.update(10);
            }
            assertEquals(2, runs[0]);
            assertEquals(50, parent.currentTimeMs(), 1e-6);

            double[] value = {0};
            Timeline looping = new Timeline().loop(true)
                    .add(new Tween(0, 100).durationMs(100).onUpdate(v -> value[0] = v));
            Timeline endless = new Timeline().add(100, looping).play();
            assertEquals(Double.POSITIVE_INFINITY, endless.durationMs());
            endless.update(100);
            endless.update(730);
            assertEquals(30, value[0], 1e-6);
            endless.seek(1240);
            assertEquals(40, value[0], 1e-6);
        }

        @Test
        void pausesNestedTimelines() {
            List<String> events = new ArrayList<>();
            Timeline child = new Timeline().add(new Tween(0, 1).durationMs(100)).onPause(() -> events.add("child"));
            Timeline parent = new Timeline().add(child).onPause(() -> events.add("parent"));
            parent.pause();
            assertTrue(events.isEmpty(), "it was not playing");
            parent.play().update(10);
            parent.pause();
            assertEquals(List.of("child", "parent"), events);
            assertFalse(child.isPlaying());
            parent.update(50);
            parent.play().update(10);
            assertEquals(20, child.currentTimeMs(), 1e-9);
        }

        @Test
        void rejectsWrongNestingAndRates() {
            Timeline child = new Timeline();
            Timeline parent = new Timeline().add(child);
            assertThrows(IllegalStateException.class, () -> new Timeline().add(child));
            assertThrows(IllegalStateException.class, () -> parent.add(parent));
            assertThrows(IllegalStateException.class, () -> child.add(parent));
            assertEquals(60, parent.frameRate());
            assertThrows(IllegalArgumentException.class, () -> parent.frameRate(0));
            assertThrows(IllegalArgumentException.class, () -> parent.frameRate(Double.NaN));
        }

        @Test
        void engineDrivesTimelinesAndSleeps() {
            try (TestApp test = TestApp.create(20, 2)) {
                TimelineEngine engine = TimelineEngine.of(test.app());
                assertSame(engine, TimelineEngine.of(test.app()));
                test.render();
                double[] value = {0};
                boolean[] done = {false};
                Timeline timeline = engine.createTimeline();
                assertTrue(timeline.isPlaying());
                assertFalse(engine.isRunning(), "an empty timeline needs no ticks");
                test.advanceTime(Duration.ofSeconds(1));
                assertFalse(timeline.isFinished());

                timeline.add(new Tween(0, 100).durationMs(500).onUpdate(v -> value[0] = v))
                        .onComplete(() -> done[0] = true);
                assertTrue(engine.isRunning());
                assertTrue(test.app().isLive());
                test.advanceTime(Duration.ofMillis(250));
                assertEquals(50, value[0], 4);
                test.advanceTime(Duration.ofMillis(300));
                assertEquals(100, value[0]);
                assertTrue(done[0]);
                assertFalse(engine.isRunning());
                assertFalse(test.app().isLive(), "the app can sleep");

                timeline.play();
                assertTrue(engine.isRunning());
                timeline.pause();
                assertFalse(engine.isRunning());
            }
        }

        @Test
        void engineKeepsEachFrameRate() {
            try (TestApp test = TestApp.create(20, 2)) {
                TimelineEngine engine = TimelineEngine.of(test.app());
                int[] slowUpdates = {0};
                int[] unevenUpdates = {0};
                int[] fastUpdates = {0};
                Timeline slow = engine.createTimeline(true, false, 10)
                        .add(new Tween(0, 1).forever().onUpdate(v -> slowUpdates[0]++));
                assertEquals(10, slow.frameRate());
                Timeline uneven = engine.createTimeline(true, false, 40)
                        .add(new Tween(0, 1).forever().onUpdate(v -> unevenUpdates[0]++));
                Timeline fast = engine.createTimeline(true, false, 1000)
                        .add(new Tween(0, 1).forever().onUpdate(v -> fastUpdates[0]++));
                test.advanceTime(Duration.ofSeconds(2));
                assertEquals(20, slowUpdates[0], 1);
                assertEquals(80, unevenUpdates[0], 2);
                assertEquals(120, fastUpdates[0], 2, "at most the app's maxFps");
                for (Timeline timeline : List.of(slow, uneven, fast)) {
                    assertEquals(2000, timeline.currentTimeMs(), 101, "no time is lost");
                }
            }
        }

        @Test
        void engineRegistersAndLeavesNestedTimelinesToTheirParents() {
            try (TestApp test = TestApp.create(20, 2); TestApp other = TestApp.create(20, 2)) {
                TimelineEngine engine = TimelineEngine.of(test.app());
                Timeline waiting = new Timeline().add(new Tween(0, 1).durationMs(1000));
                engine.register(waiting);
                engine.register(waiting);
                assertEquals(List.of(waiting), engine.timelines());
                assertFalse(waiting.isPlaying(), "autoplay is off by default");
                Timeline auto = new Timeline().add(new Tween(0, 1).durationMs(1000)).autoplay(true);
                engine.register(auto);
                assertTrue(auto.isPlaying());
                assertThrows(IllegalStateException.class, () -> TimelineEngine.of(other.app()).register(auto));

                Timeline child = engine.createTimeline().add(new Tween(0, 1).durationMs(400));
                Timeline parent = engine.createTimeline().add(100, child);
                test.advanceTime(Duration.ofMillis(300));
                assertEquals(parent.currentTimeMs() - 100, child.currentTimeMs(), 1e-6);

                assertTrue(engine.unregister(auto));
                assertFalse(engine.unregister(auto));
                double before = auto.currentTimeMs();
                test.advanceTime(Duration.ofMillis(100));
                assertEquals(before, auto.currentTimeMs());
                engine.clear();
                assertFalse(engine.isRunning());
                assertFalse(test.app().isLive());
                TimelineEngine.of(other.app()).register(auto);
            }
        }
    }

    // ---- scrollback surface ------------------------------------------------------------------------------------------

    @Nested
    class Surface {

        private static String drain(Session session) {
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

        private static String present(TestApp test, SplitFooter footer) {
            assertTrue(footer.present(test.app().paint(), false).accepted());
            String output = drain(test.app().session());
            footer.settle();
            return output;
        }

        @Test
        void commitsRowsAsTheyGrow() {
            try (TestApp test = TestApp.create(30, 3)) {
                SplitFooter footer = SplitFooter.create(test.app().session(), new TerminalSize(30, 12), 3);
                ScrollbackSurface surface = footer.createScrollbackSurface();
                assertSame(test.app().context(), surface.app().context());
                assertEquals(30, surface.width());
                assertThrows(OpenTuiException.class, () -> surface.commitRows(0, 1), "nothing rendered");

                TextRenderable text = new TextRenderable(surface.app(), "alpha\nbravo");
                surface.root().add(text);
                surface.render();
                assertEquals(2, surface.height());
                surface.commitRows(0, 1);
                assertEquals(1, footer.queuedCount());
                String output = present(test, footer);
                assertTrue(output.contains("alpha"), output);
                assertFalse(output.contains("bravo"), output);
                assertEquals(0, footer.queuedCount());

                text.text("alpha\nbravo\ncharlie 漢\ndelta");
                surface.render();
                assertEquals(4, surface.height());
                surface.commitRows(1, 3);
                surface.commitRows(3, 4, false);
                assertEquals(5, footer.tailColumn(), "the last row stays open");
                output = present(test, footer);
                assertFalse(output.contains("alpha"), output);
                assertTrue(output.contains("bravo") && output.contains("charlie 漢") && output.contains("delta"), output);

                surface.commitRows(2, 2);
                assertEquals(0, footer.queuedCount(), "an empty range writes nothing");
                assertThrows(IndexOutOfBoundsException.class, () -> surface.commitRows(-1, 1));
                assertThrows(IndexOutOfBoundsException.class, () -> surface.commitRows(2, 1));
                assertThrows(IndexOutOfBoundsException.class, () -> surface.commitRows(0, 5));

                surface.close();
                surface.destroy();
                assertTrue(surface.isDestroyed());
                assertThrows(OpenTuiException.class, surface::render);
                assertThrows(OpenTuiException.class, () -> surface.commitRows(0, 1));
                assertFalse(test.app().context().isClosed());
                footer.release();
            }
        }

        @Test
        void startsOnANewLineOnlyWhenAsked() {
            try (TestApp test = TestApp.create(30, 3)) {
                SplitFooter footer = SplitFooter.create(test.app().session(), new TerminalSize(30, 12), 3);
                for (boolean newLine : new boolean[] {true, false}) {
                    int tail = footer.tailColumn();
                    try (ScrollbackSurface surface = footer.createScrollbackSurface(newLine)) {
                        surface.root().add(new TextRenderable(surface.app(), "12345"));
                        surface.render();
                        surface.commitRows(0, 1, false);
                        assertEquals(newLine ? 5 : tail + 5, footer.tailColumn());
                        surface.commitRows(0, 1, false);
                        assertEquals(newLine ? 10 : tail + 10, footer.tailColumn(), "later commits continue the row");
                    }
                }
                footer.release();
            }
        }

        @Test
        void needsANewRenderAfterAResizeAndClosesWithTheFooter() {
            try (TestApp test = TestApp.create(30, 3)) {
                SplitFooter footer = SplitFooter.create(test.app().session(), new TerminalSize(30, 12), 3);
                ScrollbackSurface surface = footer.createScrollbackSurface();
                surface.root().add(new TextRenderable(surface.app(), "word ".repeat(8).strip()));
                surface.render();
                assertEquals(2, surface.height());
                assertEquals(new TerminalSize(10, 3), footer.resize(10, 12));
                assertThrows(OpenTuiException.class, () -> surface.commitRows(0, 1));
                surface.render();
                assertEquals(10, surface.width());
                assertEquals(4, surface.height());
                surface.commitRows(0, 4);
                assertEquals(1, footer.queuedCount());

                footer.release();
                assertTrue(surface.isDestroyed());

                SplitFooter left = SplitFooter.create(test.app().session(), new TerminalSize(10, 12), 3);
                left.leave();
                assertThrows(OpenTuiException.class, left::createScrollbackSurface);
                left.release();
            }
        }

        @Test
        void closingTheAppClosesOpenSurfaces() {
            ScrollbackSurface surface;
            try (TestApp test = TestApp.create(30, 3)) {
                SplitFooter footer = SplitFooter.create(test.app().session(), new TerminalSize(30, 12), 3);
                surface = footer.createScrollbackSurface();
                surface.render();
            }
            assertTrue(surface.isDestroyed());
        }
    }

    // ---- testing harness ---------------------------------------------------------------------------------------------

    @Nested
    class Harness {

        @Test
        void capturesSpans() {
            try (TestApp test = TestApp.create(12, 2)) {
                Color red = Color.rgb(255, 0, 0);
                Color blue = Color.rgb(0, 0, 255);
                test.root().add(new CustomRenderable(test.app(), painter -> {
                    painter.clear(blue);
                    painter.drawText("ab", 0, 0, red);
                    painter.drawText("漢c", 2, 0, red, null, Attributes.BOLD);
                }).size(12, 1));
                CapturedFrame frame = test.captureSpans();
                assertEquals(12, frame.cols());
                assertEquals(2, frame.rows());
                assertEquals(2, frame.lines().size());
                List<CapturedSpan> spans = frame.lines().getFirst().spans();
                assertEquals(new CapturedSpan("ab", red, blue, Attributes.NONE, 2), spans.get(0));
                assertEquals(new CapturedSpan("漢c", red, blue, Attributes.BOLD, 3), spans.get(1));
                assertEquals(12, spans.stream().mapToInt(CapturedSpan::width).sum());
                assertTrue(frame.lines().getFirst().text().startsWith("ab漢c"));
                assertEquals(test.screenText(), frame.text());
            }
        }

        @Test
        void capturesTheCursor() {
            try (TestApp test = TestApp.create(12, 4)) {
                test.app().setCursorPosition(3, 2, true);
                CapturedFrame frame = test.captureSpans();
                assertArrayEquals(new int[] {test.app().session().cursorState().x(),
                        test.app().session().cursorState().y()}, new int[] {frame.cursorX(), frame.cursorY()});
            }
        }

        @Test
        void recordsEveryFrameWhileStarted() {
            try (TestApp test = TestApp.create(10, 1)) {
                TextRenderable text = new TextRenderable(test.app(), "0");
                test.root().add(text);
                TestRecorder recorder = new TestRecorder(test);
                test.render();
                assertTrue(recorder.frames().isEmpty());

                recorder.start();
                assertTrue(recorder.isRecording());
                for (int i = 1; i <= 3; i++) {
                    test.advanceTime(Duration.ofMillis(100));
                    text.text(Integer.toString(i));
                    test.render();
                }
                assertEquals(List.of("1", "2", "3"),
                        recorder.frames().stream().map(TestRecorder.RecordedFrame::text).toList());
                assertEquals(List.of(100L, 200L, 300L),
                        recorder.frames().stream().map(TestRecorder.RecordedFrame::timestampMs).toList());
                assertEquals("3", recorder.frames().getLast().spans().text());

                recorder.record();
                assertEquals(4, recorder.frames().size(), "a manual frame counts once");
                recorder.stop();
                text.text("4");
                test.render();
                assertEquals(4, recorder.frames().size());
                assertEquals("4", recorder.record().text());
                recorder.clear();
                assertTrue(recorder.frames().isEmpty());
                assertTrue(test.app().filters().isEmpty());
            }
        }

        @Test
        void clicksAndDragsWithAnyButton() {
            try (TestApp test = TestApp.create(10, 4)) {
                List<String> events = new ArrayList<>();
                test.root().add(new CustomRenderable(test.app()).size(10, 4).onMouse((cx, event) ->
                        events.add(event.kind() + " " + event.button() + (event.modifiers().hasCtrl() ? " ctrl" : ""))));
                test.click(1, 1, MouseButton.RIGHT);
                assertEquals(List.of("DOWN RIGHT", "UP RIGHT"), events);
                events.clear();
                test.click(1, 1, MouseButton.MIDDLE, Modifiers.CTRL);
                assertEquals(List.of("DOWN MIDDLE ctrl", "UP MIDDLE ctrl"), events);
                events.clear();
                test.mouseDown(1, 1, MouseButton.BACK, Modifiers.NONE);
                test.mouseUp(1, 1, MouseButton.BACK, Modifiers.NONE);
                assertEquals(List.of("DOWN BACK", "UP BACK"), events);
                events.clear();
                test.drag(1, 1, 5, 2, MouseButton.RIGHT);
                assertTrue(events.containsAll(List.of("DOWN RIGHT", "DRAG RIGHT", "UP RIGHT")), events.toString());
                events.clear();
                test.click(1, 1);
                assertEquals(List.of("DOWN LEFT", "UP LEFT"), events);
            }
        }

        private static Capabilities detect(TestApp test, Map<String, String> environment) {
            try (Session session = Session.create(test.app().context(), new SessionOptions(4096, 4, 8192, 0))) {
                session.attachRenderer(10, 2, RemoteMode.LOCAL, environment);
                return session.capabilities();
            }
        }

        @Test
        void presetsAreDetected() {
            try (TestApp test = TestApp.create(10, 2)) {
                assertEquals("kitty", detect(test, TerminalCapabilitiesPresets.KITTY).terminalName());
                assertEquals("ghostty", detect(test, TerminalCapabilitiesPresets.GHOSTTY).terminalName());
                assertEquals("iTerm.app", detect(test, TerminalCapabilitiesPresets.ITERM2).terminalName());
                assertEquals("WezTerm", detect(test, TerminalCapabilitiesPresets.WEZTERM).terminalName());
                assertEquals("Alacritty", detect(test, TerminalCapabilitiesPresets.ALACRITTY).terminalName());
                assertEquals(Multiplexer.TMUX, detect(test, TerminalCapabilitiesPresets.TMUX).multiplexer());
                for (Map<String, String> preset : List.of(TerminalCapabilitiesPresets.KITTY,
                        TerminalCapabilitiesPresets.GHOSTTY, TerminalCapabilitiesPresets.ITERM2,
                        TerminalCapabilitiesPresets.WEZTERM, TerminalCapabilitiesPresets.ALACRITTY,
                        TerminalCapabilitiesPresets.TMUX)) {
                    assertTrue(detect(test, preset).flags().contains(CapabilityFlags.RGB), preset.toString());
                }
                CapabilityFlags xterm = detect(test, TerminalCapabilitiesPresets.XTERM_256COLOR).flags();
                assertTrue(xterm.contains(CapabilityFlags.ANSI256));
                assertFalse(xterm.contains(CapabilityFlags.RGB));
                assertFalse(detect(test, TerminalCapabilitiesPresets.BASIC).flags().contains(CapabilityFlags.ANSI256));

                Map<String, String> changed = TerminalCapabilitiesPresets.with(TerminalCapabilitiesPresets.BASIC,
                        Map.of("COLORTERM", "truecolor"));
                assertTrue(detect(test, changed).flags().contains(CapabilityFlags.RGB));
                assertNull(TerminalCapabilitiesPresets.BASIC.get("COLORTERM"));
            }
        }

        @Test
        void reviewRegressionsAreFixed() {
            try (TestApp test = TestApp.create(30, 10)) {
                // TestRecorder captures frames rendered inside dispatch() without polluting app.filters().
                TextRenderable label = new TextRenderable(test.app(), "a");
                test.root().add(label);
                try (TestRecorder recorder = new TestRecorder(test)) {
                    recorder.start();
                    assertTrue(test.app().filters().isEmpty());
                    test.app().onKey((cx, key) -> {
                        label.text("b");
                        test.render();
                        label.text("c");
                        test.render();
                    });
                    test.type("x");
                    assertTrue(recorder.frames().size() >= 2, "both re-entrant frames captured");
                    assertEquals("b", recorder.frames().get(recorder.frames().size() - 2).text().strip());
                    assertEquals("c", recorder.frames().getLast().text().strip());
                }

                // TerminalConsole.show() re-attaches overlay after root.clearChildren() while visible.
                TerminalConsole console = TerminalConsole.of(test.app());
                console.log("hello");
                console.show();
                test.root().clearChildren();
                console.show();
                assertTrue(test.screenText().contains("hello"), test.screenText());

                // Timeline.seek(+Infinity) on infinite looping timeline rejects instead of producing NaN.
                Timeline child = new Timeline().loop(true).add(0, Tween.of(0, 1).durationMs(100));
                Timeline parent = new Timeline().add(0, child);
                assertThrows(IllegalArgumentException.class, () -> parent.seek(Double.POSITIVE_INFINITY));

                // Re-entrant pause() in callback halts advanceTo().
                int[] secondCalls = {0};
                Timeline pausing = new Timeline().play();
                pausing.call(10, pausing::pause);
                pausing.call(20, () -> secondCalls[0]++);
                pausing.update(50);
                assertFalse(pausing.isPlaying());
                assertEquals(0, secondCalls[0]);
            }
        }
    }
}
