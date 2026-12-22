package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorPosition;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageCrop;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageFit;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageProtocol;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageResource;
import io.github.zchrysaylor.opentui4j.nativeapi.VideoInfo;
import io.github.zchrysaylor.opentui4j.renderable.EmbeddedTerminalRenderable;
import io.github.zchrysaylor.opentui4j.renderable.EmbeddedTerminalRenderable.DataSource;
import io.github.zchrysaylor.opentui4j.renderable.EmbeddedTerminalRenderable.Screen;
import io.github.zchrysaylor.opentui4j.renderable.ImageRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.TimeToFirstDrawRenderable;
import io.github.zchrysaylor.opentui4j.renderable.VideoRenderable;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import io.github.zchrysaylor.opentui4j.theme.TerminalColors;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The embedded terminal, image, video, and time-to-first-draw renderables. */
class MediaAndTerminalRenderablesTest {
    private static final Color RED = Color.rgb(255, 0, 0);
    private static final Color BLUE = Color.rgb(0, 0, 255);

    /** OpenTUI's {@code single-frame-10us.mp4} test fixture. */
    private static final byte[] VIDEO = Base64.getMimeDecoder().decode("""
            AAAAIGZ0eXBpc29tAAACAGlzb21pc28yYXZjMW1wNDEAAALxbW9vdgAAAGxtdmhkAAAAAAAAAAAAAAAAAAAD6AAAAAEAAQAAAQAA
            AAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAA
            AkB0cmFrAAAAXHRraGQAAAADAAAAAAAAAAAAAAABAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAA
            AAAAAAAAAAAAAABAAAAAAEAAAABAAAAAAAAkZWR0cwAAABxlbHN0AAAAAAAAAAEAAAABAAAAAAABAAAAAAG4bWRpYQAAACBtZGhk
            AAAAAAAAAAAAAAAAAA9CQAAAAApVxAAAAAAALWhkbHIAAAAAAAAAAHZpZGUAAAAAAAAAAAAAAABWaWRlb0hhbmRsZXIAAAABY21p
            bmYAAAAUdm1oZAAAAAEAAAAAAAAAAAAAACRkaW5mAAAAHGRyZWYAAAAAAAAAAQAAAAx1cmwgAAAAAQAAASNzdGJsAAAAv3N0c2QA
            AAAAAAAAAQAAAK9hdmMxAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAEAAQABIAAAASAAAAAAAAAABDExhdmMgbGlieDI2NAAAAAAA
            AAAAAAAAAAAAAAAAAAAAGP//AAAANWF2Y0MBZAA0/+EAGGdkADSsTCIhNgIgAAADACAAYagB4wZCMAEABmjoQw8si/34+AAAAAAQ
            cGFzcAAAAAEAAAABAAAAFGJ0cnQAAAAAH4TZAB+E2QAAAAAYc3R0cwAAAAAAAAABAAAAAQAAAAoAAAAcc3RzYwAAAAAAAAABAAAA
            AQAAAAEAAAABAAAAFHN0c3oAAAAAAAAClQAAAAEAAAAUc3RjbwAAAAAAAAABAAADIQAAAD11ZHRhAAAANW1ldGEAAAAAAAAAIWhk
            bHIAAAAAAAAAAG1kaXJhcHBsAAAAAAAAAAAAAAAACGlsc3QAAAAIZnJlZQAAAp1tZGF0AAACcwYF//9v3EXpvebZSLeWLNgg2SPu
            73gyNjQgLSBjb3JlIDE2NCByMzEwOCAzMWUxOWY5IC0gSC4yNjQvTVBFRy00IEFWQyBjb2RlYyAtIENvcHlsZWZ0IDIwMDMtMjAy
            MyAtIGh0dHA6Ly93d3cudmlkZW9sYW4ub3JnL3gyNjQuaHRtbCAtIG9wdGlvbnM6IGNhYmFjPTEgcmVmPTE2IGRlYmxvY2s9MTow
            OjAgYW5hbHlzZT0weDM6MHgxMzMgbWU9dW1oIHN1Ym1lPTEwIHBzeT0xIHBzeV9yZD0xLjAwOjAuMDAgbWl4ZWRfcmVmPTEgbWVf
            cmFuZ2U9MjQgY2hyb21hX21lPTEgdHJlbGxpcz0yIDh4OGRjdD0xIGNxbT0wIGRlYWR6b25lPTIxLDExIGZhc3RfcHNraXA9MSBj
            aHJvbWFfcXBfb2Zmc2V0PS0yIHRocmVhZHM9MiBsb29rYWhlYWRfdGhyZWFkcz0xIHNsaWNlZF90aHJlYWRzPTAgbnI9MCBkZWNp
            bWF0ZT0xIGludGVybGFjZWQ9MCBibHVyYXlfY29tcGF0PTAgY29uc3RyYWluZWRfaW50cmE9MCBiZnJhbWVzPTAgd2VpZ2h0cD0y
            IGtleWludD0yNTAga2V5aW50X21pbj0yNSBzY2VuZWN1dD00MCBpbnRyYV9yZWZyZXNoPTAgcmNfbG9va2FoZWFkPTYwIHJjPWNy
            ZiBtYnRyZWU9MSBjcmY9MjMuMCBxY29tcD0wLjYwIHFwbWluPTAgcXBtYXg9NjkgcXBzdGVwPTQgaXBfcmF0aW89MS40MCBhcT0x
            OjEuMDAAgAAAABpliIIL//7yK+/iSXhJCHwt0dzkbiP5DrOpgQ==
            """);

    private static <T extends Renderable<?>> T mount(TestApp t, T renderable) {
        t.root().add(renderable);
        return renderable;
    }

    private static void await(TestApp t, BooleanSupplier done) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!done.getAsBoolean()) {
            assertTrue(System.nanoTime() < deadline, "timed out");
            Thread.sleep(2);
            t.advanceTime(Duration.ofMillis(20));
            t.render();
        }
    }

    // ---- embedded terminal ------------------------------------------------------------------------------------------

    @Nested
    class EmbeddedTerminals {
        /** The data handler's calls, as {@code SOURCE:bytes}. */
        private final List<String> data = new ArrayList<>();

        private EmbeddedTerminalRenderable terminal(TestApp t, int cols, int rows) {
            EmbeddedTerminalRenderable terminal = mount(t, new EmbeddedTerminalRenderable(t.app(), cols, rows));
            terminal.onData((bytes, source) -> data.add(source + ":" + new String(bytes, StandardCharsets.UTF_8)));
            t.render();
            return terminal;
        }

        @Test
        void composesOutputAndKeepsUnchangedRows() {
            try (TestApp t = TestApp.create(20, 3)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 20, 3);
                int[] changes = {0};
                terminal.onScreenChange(() -> changes[0]++);
                terminal.write("one \u001b[31mred\u001b[0m\r\n");
                terminal.write("two");
                assertEquals(2, changes[0]);
                Capture capture = t.render();
                assertEquals("one red", capture.row(0).stripTrailing(), "a write leaves other rows as they were");
                assertEquals("two", capture.row(1).stripTrailing());
                assertTrue(capture.cell(4, 0).fg().r() > capture.cell(4, 0).fg().g());

                Screen screen = terminal.screen();
                assertEquals("one red\ntwo", screen.text());
                assertEquals(List.of("one red", "two"), screen.lines());
                assertEquals(20, screen.columns());
                assertEquals(3, screen.rows());
                assertEquals(3, screen.cursor().x());
                assertEquals(1, screen.cursor().y());

                terminal.buffer().clear(RED);
                terminal.invalidate();
                assertEquals("one red\ntwo", terminal.screen().text());
                terminal.destroy();
                assertEquals("", terminal.write("late").screen().text());
            }
        }

        @Test
        void answersQueriesThroughOnData() {
            try (TestApp t = TestApp.create(20, 3)) {
                EmbeddedTerminalRenderable terminal = mount(t, new EmbeddedTerminalRenderable(t.app(), 20, 3));
                terminal.write("ab\u001b[6n");
                assertEquals("\u001b[1;3R", new String(terminal.drainResponses(), StandardCharsets.UTF_8));
                var id = terminal.addDataHandler((bytes, source) ->
                        data.add(source + ":" + new String(bytes, StandardCharsets.UTF_8)));
                terminal.write("\u001b[6n");
                assertEquals(List.of(DataSource.RESPONSE + ":\u001b[1;3R"), data);
                assertEquals(0, terminal.drainResponses().length);
                assertTrue(terminal.removeHandler(id));
                assertFalse(terminal.removeHandler(id));
            }
        }

        @Test
        void sendsKeysPastesAndFocus() {
            try (TestApp t = TestApp.create(20, 3)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 20, 3);
                assertTrue(terminal.isFocusable());
                terminal.focus();
                t.type("aB!\n\t\b\u001b");
                assertEquals("INPUT:a INPUT:B INPUT:! INPUT:\r INPUT:\t INPUT:\u007f INPUT:\u001b",
                        String.join(" ", data));
                data.clear();
                t.pressKey("ctrl+c");
                assertFalse(t.app().isQuitting(), "the program gets Ctrl+C");
                t.pressKey("up");
                t.pressKey("shift+tab");
                t.pressKey("f5");
                t.pressKey("alt+x");
                t.sendKey(KeyEvent.press(KeyCode.Special.LINE_FEED));
                t.sendKey(KeyEvent.character('\u4e16'));
                assertEquals("INPUT:\u0003 INPUT:\u001b[A INPUT:\u001b[Z INPUT:\u001b[15~ INPUT:\u001bx INPUT:\n INPUT:\u4e16",
                        String.join(" ", data));

                data.clear();
                KeyEvent release = KeyEvent.character('a').withKind(KeyEventKind.RELEASE);
                t.sendKey(release);
                t.paste("x");
                terminal.write("\u001b[?2004h\u001b[?1004h\u001b[=11u");
                t.sendKey(release);
                t.paste("x");
                terminal.blur();
                terminal.focus();
                assertEquals(List.of("INPUT:x", "INPUT:\u001b[97;1:3u", "INPUT:\u001b[200~x\u001b[201~",
                        "INPUT:\u001b[O", "INPUT:\u001b[I"), data);
            }
        }

        @Test
        void passesKeysOnWithoutADataHandler() {
            try (TestApp t = TestApp.create(20, 3)) {
                mount(t, new EmbeddedTerminalRenderable(t.app(), 20, 3)).focus();
                t.pressKey("ctrl+c");
                assertTrue(t.app().isQuitting());
            }
        }

        @Test
        void encodesTheMouseWhenTrackedAndElseScrolls() {
            try (TestApp t = TestApp.create(20, 4)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 10, 2).marginLeft(2).marginTop(1);
                terminal.write("0\r\n1\r\n2\r\n3\r\n4\r\n5");
                t.scroll(3, 1, -1);
                assertEquals(3, terminal.viewport().offset());
                assertEquals("1\n2", terminal.screen().text());
                t.scroll(3, 1, 1);
                assertTrue(terminal.viewport().atLive());
                terminal.scrollUp(2);
                assertEquals("2\n3", terminal.screen().text());
                terminal.scrollDown(1);
                assertEquals("3\n4", terminal.screen().text());
                terminal.scrollToBottom();
                assertEquals("4\n5", terminal.screen().text());
                assertEquals(List.of(), data);

                terminal.write("\u001b[?1002h\u001b[?1006h");
                t.mouseDown(4, 2);
                t.mouseDrag(5, 2);
                t.mouseUp(5, 2);
                t.scroll(4, 2, -1);
                assertEquals(List.of("INPUT:\u001b[<0;3;2M", "INPUT:\u001b[<32;4;2M", "INPUT:\u001b[<0;4;2m",
                        "INPUT:\u001b[<64;3;2M"), data);
                assertFalse(terminal.hasSelection(), "mouse tracking suppresses app-level text selection");
                assertTrue(terminal.isFocused());
                assertTrue(terminal.viewport().atLive());
            }
        }

        @Test
        void followsItsLayoutAndReportsSizes() {
            try (TestApp t = TestApp.create(30, 6)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 20, 3);
                List<String> sizes = new ArrayList<>();
                terminal.onTerminalResize((cols, rows) -> sizes.add(cols + "x" + rows));
                terminal.write("kept");
                terminal.size(12, 4);
                t.render();
                assertEquals("kept", terminal.screen().text());
                assertEquals("kept", t.row(0).stripTrailing());
                terminal.resizeTerminal(10, 2);
                t.render();
                terminal.autoResize(false).size(15, 5);
                t.render();
                assertEquals(List.of("12x4", "10x2"), sizes);
                assertEquals(10, terminal.cols());
                assertEquals(2, terminal.rows());
            }
        }

        @Test
        void takesDefaultColors() {
            try (TestApp t = TestApp.create(10, 2)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 10, 2);
                terminal.setDefaultColors(new Color[] {null, Color.rgb(1, 2, 3)}, RED, BLUE);
                terminal.write("a\u001b[31mb");
                Capture capture = t.render();
                assertEquals(RED, capture.cell(0, 0).fg());
                assertEquals(BLUE, capture.cell(0, 0).bg());
                assertEquals(BLUE, capture.cell(5, 1).bg());
                assertEquals(0x010203, capture.cell(1, 0).fg().rgbValue());

                terminal.background("#102030");
                assertEquals(0x102030, t.render().cell(5, 1).bg().rgbValue());
                terminal.background(Color.TRANSPARENT);
                assertEquals(BLUE, t.render().cell(5, 1).bg());

                terminal.setDefaultColors(new TerminalColors(List.of(), BLUE, RED, null, null, null, null, null, null,
                        null));
                assertEquals(BLUE, t.render().cell(0, 0).fg());
                assertEquals(RED, t.render().cell(0, 0).bg());

                assertFalse(terminal.isTransparentBackground());
                terminal.transparentBackground(true);
                assertTrue(terminal.isTransparentBackground());
                assertEquals(Color.Intent.DEFAULT, t.render().cell(5, 1).bg().intent());
                terminal.transparentBackground(false);
                assertEquals(RED, t.render().cell(5, 1).bg());
                assertThrows(IllegalArgumentException.class,
                        () -> terminal.setDefaultColors(new Color[257], null, null));
            }
        }

        @Test
        void selectsWithTheMouse() {
            try (TestApp t = TestApp.create(20, 3)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 20, 3);
                terminal.write("hello world\r\nsecond row");
                assertTrue(terminal.isSelectable());
                t.click(2, 0);
                assertFalse(terminal.hasSelection(), "a click selects nothing");
                t.drag(6, 0, 5, 1);
                assertTrue(terminal.hasSelection());
                assertEquals("world\nsecond", terminal.selectedText());
                assertEquals("world\nsecond", t.selectedText());
                t.drag(10, 0, 6, 0);
                assertEquals("world", terminal.selectedText(), "backwards");
                t.doubleClick(2, 0);
                assertEquals("hello", terminal.selectedText());
                t.tripleClick(2, 1);
                assertEquals("second row", terminal.selectedText());
                t.app().clearSelection();
                assertFalse(terminal.hasSelection());
                assertEquals("", terminal.selectedText());
                terminal.selectable(false);
                t.drag(0, 0, 4, 0);
                assertFalse(terminal.hasSelection());
            }
        }

        @Test
        void draggingPastAnEdgeScrollsAndSelectsTheHistory() {
            try (TestApp t = TestApp.create(10, 5)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 10, 3).marginTop(1);
                for (int i = 0; i < 20; i++) {
                    terminal.write((i == 0 ? "" : "\r\n") + "row" + i);
                }
                t.render();
                t.mouseDown(3, 2);
                t.mouseDrag(0, 0);
                assertEquals("row17\nrow1", terminal.selectedText());
                t.advanceTime(Duration.ofMillis(100));
                int offset = terminal.viewport().offset();
                assertTrue(offset >= 5 && offset <= 8, "72 rows a second, got " + offset);
                assertTrue(terminal.selectedText().startsWith("row" + (17 - offset)), terminal.selectedText());
                assertTrue(terminal.selectedText().endsWith("\nrow17\nrow1"), terminal.selectedText());

                t.advanceTime(Duration.ofSeconds(1));
                assertTrue(terminal.viewport().atTop());
                assertTrue(terminal.selectedText().startsWith("row0\n"));
                t.mouseDrag(9, 4);
                t.advanceTime(Duration.ofSeconds(1));
                assertTrue(terminal.viewport().atLive(), "and down again");
                assertEquals("18\nrow19", terminal.selectedText(), "the anchor stays on row18");
                t.mouseUp(9, 4);
                t.advanceTime(Duration.ofMillis(100));
                assertFalse(t.app().isLive(), "scrolling stopped");
            }
        }

        @Test
        void anAnchorScrolledAboveTheScreenKeepsItsText() {
            try (TestApp t = TestApp.create(10, 4)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 10, 2);
                for (int i = 0; i < 9; i++) {
                    terminal.write((i == 0 ? "" : "\r\n") + "row" + i);
                }
                terminal.scrollUp(7);
                t.mouseDown(0, 0);
                t.mouseDrag(9, 3);
                t.advanceTime(Duration.ofSeconds(1));
                t.mouseUp(9, 3);
                assertTrue(terminal.viewport().atLive());
                assertEquals("row0\nrow1\nrow2\nrow3\nrow4\nrow5\nrow6\nrow7\nrow8", terminal.selectedText());
            }
        }

        @Test
        void showsTheCursorWhileFocusedWithoutRepainting() {
            try (TestApp t = TestApp.create(10, 4)) {
                EmbeddedTerminalRenderable terminal = terminal(t, 10, 2);
                terminal.focus();
                terminal.write("\u001b[5 qhi");
                terminal.marginTop(1);
                t.render();
                t.render();
                assertFalse(t.app().needsRender(), "a settled cursor asks for no more frames");
                assertEquals(new CursorPosition(3, 2, true), t.app().session().cursorState());
                terminal.destroy();
                assertNull(t.app().focused());
                t.render();
                assertFalse(t.app().session().cursorState().visible());
            }
        }
    }

    // ---- images -----------------------------------------------------------------------------------------------------

    @Nested
    class Images {
        /** An image whose left half is red and right half blue. */
        private byte[] png(int width, int height) {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setRGB(x, y, x < width / 2 ? 0xff0000 : 0x0000ff);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try {
                assertTrue(ImageIO.write(image, "png", out));
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
            return out.toByteArray();
        }

        private Color color(TestApp t, int x, int y) {
            var cell = t.render().cell(x, y);
            return cell.fg().isTransparent() || cell.symbol().isBlank() ? cell.bg() : cell.fg();
        }

        @Test
        void fitsAndCrops() {
            try (TestApp t = TestApp.create(8, 4)) {
                ImageRenderable image = mount(t, new ImageRenderable(t.app()).size(8, 4)
                        .protocol(ImageProtocol.BLOCKS));
                assertEquals(ImageFit.FIT, image.fit());
                image.crop(100, 100, 1, 1);
                image.crop(null);
                assertNull(image.crop());
                image.fit(ImageFit.FILL).source(png(8, 8));
                assertTrue(color(t, 1, 1).r() > 200);
                assertTrue(color(t, 6, 1).b() > 200);
                image.crop(4, 0, 4, 8);
                assertEquals(new ImageCrop(4, 0, 4, 8), image.crop());
                assertTrue(color(t, 1, 1).b() > 200, "only the blue half shows");
                assertThrows(IllegalArgumentException.class, () -> image.crop(4, 0, 5, 8));
                assertThrows(IllegalArgumentException.class, () -> image.crop(0, 0, 0, 1));
                assertEquals(new ImageCrop(4, 0, 4, 8), image.crop());

                List<Throwable> errors = new ArrayList<>();
                image.onError(errors::add).loadBytes(png(4, 4));
                assertEquals(1, errors.size(), "the crop lies outside the new image");
                assertTrue(color(t, 1, 1).r() > 200, "which shows whole");
                image.crop(null).fit(ImageFit.FIT);
                t.render();
            }
        }

        @Test
        void loadsBytesInTheBackground() throws Exception {
            try (TestApp t = TestApp.create(4, 2)) {
                List<ImageResource> loaded = new ArrayList<>();
                List<Throwable> errors = new ArrayList<>();
                ImageRenderable image = mount(t, new ImageRenderable(t.app()).size(4, 2))
                        .onLoad(loaded::add).onError(errors::add);
                image.loadBytesAsync(png(4, 2));
                assertTrue(image.isLoading());
                assertNull(image.image());
                await(t, () -> !image.isLoading());
                assertEquals(1, loaded.size());
                assertSame(image.image(), loaded.getFirst());
                assertEquals(4, image.imageInfo().width());

                image.loadBytesAsync(new byte[] {1, 2, 3});
                await(t, () -> !image.isLoading());
                assertEquals(1, errors.size());
                assertSame(errors.getFirst(), image.loadError());
                assertSame(loaded.getFirst(), image.image(), "a failure keeps the image");
            }
        }

        @Test
        void loadsFilesInTheBackground(@TempDir Path directory) throws Exception {
            Path file = Files.write(directory.resolve("image.png"), png(6, 2));
            try (TestApp t = TestApp.create(4, 2)) {
                List<Throwable> errors = new ArrayList<>();
                ImageRenderable image = mount(t, new ImageRenderable(t.app()).size(4, 2)).onError(errors::add);
                image.loadFileAsync(file);
                await(t, () -> image.image() != null);
                assertEquals(6, image.imageInfo().width());
                image.loadFileAsync(directory.resolve("missing.png"));
                await(t, () -> !image.isLoading());
                assertTrue(errors.getFirst() instanceof UncheckedIOException, errors.toString());
                image.source(file);
                assertNull(image.loadError());
                assertThrows(UncheckedIOException.class, () -> image.source(directory.resolve("missing.png")));
            }
        }

        @Test
        void staleLoadsNeverReplaceNewerSources() throws Exception {
            try (TestApp t = TestApp.create(4, 2)) {
                List<Integer> widths = new ArrayList<>();
                ImageRenderable image = mount(t, new ImageRenderable(t.app()).size(4, 2))
                        .onLoad(loaded -> widths.add(loaded.info().width()))
                        .onError(error -> widths.add(-1));
                image.loadBytesAsync(png(10, 2)).loadBytesAsync(new byte[1]).loadBytesAsync(png(12, 2));
                await(t, () -> !image.isLoading());
                image.loadBytesAsync(png(14, 2)).loadBytes(png(16, 2));
                assertFalse(image.isLoading());
                image.loadBytesAsync(png(18, 2)).clear();
                Thread.sleep(50);
                t.runPending();
                assertNull(image.image());
                assertEquals(List.of(12, 16), widths);
                image.loadBytesAsync(png(20, 2)).destroy();
                Thread.sleep(50);
                t.runPending();
                assertEquals(List.of(12, 16), widths);
            }
        }
    }

    // ---- video ------------------------------------------------------------------------------------------------------

    @Nested
    class Videos {
        @TempDir
        private Path directory;
        private final List<String> events = new ArrayList<>();

        private Path file() throws IOException {
            return Files.write(directory.resolve("video.mp4"), VIDEO);
        }

        private VideoRenderable video(TestApp t) {
            return mount(t, new VideoRenderable(t.app()).size(4, 2).audio(false))
                    .onReady(info -> events.add("ready"))
                    .onPlay(() -> events.add("play"))
                    .onPause(() -> events.add("pause"))
                    .onSeek(time -> events.add("seek"))
                    .onEnd(() -> events.add("end"))
                    .onError(error -> events.add("error"));
        }

        @Test
        void opensControlsAndCloses() throws Exception {
            try (TestApp t = TestApp.create(4, 2)) {
                VideoRenderable video = video(t);
                assertNull(video.metadata());
                assertNull(video.state());
                assertEquals(0, video.duration());
                video.source(file());
                assertEquals(file().toString(), video.source());
                assertEquals(List.of(), events, "reported after the current event");
                t.render();
                assertEquals(List.of("ready"), events);
                VideoInfo info = video.metadata();
                assertTrue(info.width() > 0 && info.height() > 0);
                assertEquals(10e-6, video.duration(), 1e-9);
                assertFalse(video.isPlaying());

                events.clear();
                video.loop(true).muted(true).volume(0.5f).avSyncOffsetMs(-20).maxFps(60).fit(ImageFit.COVER)
                        .crop(0, 0, 2, 2);
                assertTrue(video.isLoop() && video.isMuted());
                assertEquals(0.5f, video.volume());
                assertEquals(60, video.maxFps());
                assertEquals(new ImageCrop(0, 0, 2, 2), video.crop());
                assertThrows(IllegalArgumentException.class, () -> video.crop(0, 0, info.width() + 1, 1));
                assertThrows(IllegalArgumentException.class, () -> video.volume(-1));
                assertThrows(IllegalArgumentException.class, () -> video.volume(Float.NaN));
                assertThrows(IllegalArgumentException.class, () -> video.avSyncOffsetMs(60_001));
                assertThrows(IllegalArgumentException.class, () -> video.maxFps(0));
                assertThrows(IllegalArgumentException.class, () -> video.maxFps(121));
                assertThrows(IllegalArgumentException.class, () -> video.seek(Double.NaN));

                video.play();
                video.play();
                assertTrue(video.isPlaying(), "loops");
                assertTrue(t.app().isLive());
                video.pause();
                video.pause();
                assertFalse(video.isPlaying());
                assertFalse(t.app().isLive());
                video.seek(0);
                assertEquals(List.of("play", "pause", "seek"), events);
                assertEquals("", video.lastError());

                video.play();
                assertTrue(video.isPlaying());
                video.source("");
                assertFalse(video.isPlaying(), "closing a playing video clears playRequested");
                assertNull(video.source());
                assertNull(video.metadata());
                video.crop(null);
            }
        }

        @Test
        void playsToTheEnd() throws Exception {
            try (TestApp t = TestApp.create(4, 2)) {
                VideoRenderable video = video(t).autoplay(true).source(file());
                await(t, () -> events.contains("end"));
                assertEquals(List.of("ready", "play", "end"), events);
                assertTrue(video.isEnded());
                assertFalse(video.isPlaying());
                assertFalse(t.app().isLive());
                t.advanceTime(Duration.ofSeconds(1));
                assertEquals(3, events.size(), "the end is reported once");
            }
        }

        @Test
        void playWaitsForASource() throws Exception {
            try (TestApp t = TestApp.create(4, 2)) {
                VideoRenderable video = video(t).loop(true).play();
                assertTrue(video.isPlaying());
                video.source(file());
                t.render();
                assertEquals(List.of("ready", "play"), events);
                List<Double> times = new ArrayList<>();
                video.onTimeUpdate(times::add);
                t.advanceTime(Duration.ofSeconds(1));
                assertTrue(times.size() >= 29 && times.size() <= 31, "30 a second, got " + times.size());
                video.audio(true).audio(false);
                t.render();
                assertEquals(List.of("ready", "play", "ready", "play"), events, "reopened, and playing on");
                video.destroy();
                assertFalse(t.app().isLive());
                assertFalse(video.isPlaying());
                assertNull(video.state());
                times.clear();
                t.advanceTime(Duration.ofSeconds(1));
                assertEquals(List.of(), times);
            }
        }

        @Test
        void reportsFailures() throws Exception {
            try (TestApp t = TestApp.create(4, 2)) {
                List<Throwable> errors = new ArrayList<>();
                VideoRenderable video = video(t).onError(errors::add).crop(100_000, 0, 1, 1);
                video.source(directory.resolve("missing.mp4"));
                assertFalse(video.lastError().isEmpty());
                t.render();
                assertEquals(1, errors.size());
                assertEquals(video.lastError(), errors.getFirst().getMessage());
                assertNull(video.metadata());
                video.play();
                t.render();
                assertEquals(2, errors.size(), "play tries again");
                assertEquals(List.of(), events);

                video.source(file());
                t.render();
                assertEquals(3, errors.size(), "the crop lies outside the video");
                assertNotNull(video.metadata());
            }
        }
    }

    // ---- time to first draw -----------------------------------------------------------------------------------------

    @Test
    void recordsTheTimeToFirstDraw() {
        try (TestApp t = TestApp.create(40, 2)) {
            TimeToFirstDrawRenderable time = mount(t, new TimeToFirstDrawRenderable(t.app()));
            assertNull(time.runtimeMs());
            Capture capture = t.render();
            Double first = time.runtimeMs();
            assertNotNull(first);
            assertTrue(first > 0);
            String text = capture.row(0).strip();
            assertTrue(text.matches("Time to first draw: \\d+\\.\\d{2}ms"), text);
            assertEquals((40 - text.length()) / 2, capture.row(0).indexOf(text));
            assertEquals(Color.hex(0xaaaaaa), capture.cell(capture.row(0).indexOf(text), 0).fg());

            time.label("Ready").precision(0).fg("#ff0000");
            capture = t.render();
            assertEquals(first, time.runtimeMs(), "later paints keep the time");
            text = capture.row(0).strip();
            assertTrue(text.matches("Ready: \\d+ms"), text);
            assertEquals(RED, capture.cell(capture.row(0).indexOf(text), 0).fg());
            assertEquals(0, time.precision(-3).precision());

            time.reset();
            assertNull(time.runtimeMs());
            t.render();
            assertTrue(time.runtimeMs() > first);
        }
    }
}
