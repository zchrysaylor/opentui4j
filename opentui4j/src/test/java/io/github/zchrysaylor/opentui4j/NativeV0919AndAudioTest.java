package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.audio.AudioEngine;
import io.github.zchrysaylor.opentui4j.audio.AudioEngine.SoundId;
import io.github.zchrysaylor.opentui4j.audio.AudioEngine.VoiceId;
import io.github.zchrysaylor.opentui4j.audio.IcyStreamDemuxer;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.nativeapi.BoxSides;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.ContextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.EmbeddedTerminal;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageCrop;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageDrawOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageFit;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageProtocol;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageResource;
import io.github.zchrysaylor.opentui4j.nativeapi.MutableGrid;
import io.github.zchrysaylor.opentui4j.nativeapi.Node;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.OutputTicket;
import io.github.zchrysaylor.opentui4j.nativeapi.Paint;
import io.github.zchrysaylor.opentui4j.nativeapi.ProgramResume;
import io.github.zchrysaylor.opentui4j.nativeapi.ProgramStatus;
import io.github.zchrysaylor.opentui4j.nativeapi.PumpResult;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalKey;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalMouse;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalState;
import io.github.zchrysaylor.opentui4j.nativeapi.VideoInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.VideoState;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** OpenTUI v0.9.19 additions to the native layer, and the audio package. */
class NativeV0919AndAudioTest {
    private static final int OUTPUT_BYTES = OpenTuiConstants.OT_SESSION_CONTROL_PACKET_BYTES;
    private static final Color BLACK = Color.rgb(0, 0, 0);
    private static final Color RED = Color.rgb(255, 0, 0);
    private static final Color GREEN = Color.rgb(0, 255, 0);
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

    private Context context;

    @BeforeEach
    void openContext() {
        context = Context.create(new ContextOptions(64, 4096));
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    private Session session(int width, int height) {
        Session session = Session.create(context,
                new SessionOptions(OUTPUT_BYTES, 2, 2L * OUTPUT_BYTES, OUTPUT_BYTES));
        session.attachRenderer(width, height, RemoteMode.REMOTE,
                Map.of("TERM", "xterm-kitty", "COLORTERM", "truecolor"));
        return session;
    }

    private static String pumpUntilQuiet(Session session) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        long now = 0;
        byte[] chunk = new byte[OUTPUT_BYTES];
        for (int i = 0; i < 4096; i++) {
            PumpResult result = session.pump(now);
            switch (result.kind()) {
                case IDLE, CLOSED -> {
                    return output.toString(StandardCharsets.UTF_8);
                }
                case AGAIN -> { }
                case WAIT_UNTIL -> now = result.deadlineNs();
                case OUTPUT_PENDING -> {
                    OutputTicket ticket = session.copyOutput(chunk);
                    assertNotNull(ticket, "pending output");
                    output.write(chunk, 0, ticket.length());
                    session.completeOutput(ticket, true);
                }
            }
        }
        throw new AssertionError("pump exceeded its work bound");
    }

    private static Capture capture(Session session) {
        try (Draft draft = session.paint(BLACK, true, 0)) {
            return draft.capture();
        }
    }

    /** Paints and presents a frame, repainting every cell, and returns its output. */
    private static String present(Session session) {
        session.paint(BLACK, true, 0).commit(true);
        return pumpUntilQuiet(session);
    }

    private static Node child(Session session, NodeKind kind, int width, int height) {
        Node root = Node.create(session, NodeKind.ROOT, 1);
        Node node = Node.create(session, kind, 2);
        node.insertInto(root, 0);
        node.setLayout(LayoutProperty.width(width), LayoutProperty.height(height));
        return node;
    }

    // ---- box sides --------------------------------------------------------------------------------------------------

    @Test
    void boxSidesOverrideEachSidesStyleAndColor() {
        Session session = session(6, 3);
        Node box = child(session, NodeKind.BOX, 6, 3);
        Color white = Color.rgb(255, 255, 255);
        box.setPaint(Paint.DEFAULT.withBorder(Sides.ALL).withBorderColor(white));

        box.setBoxSides(BoxSides.NONE.withTopStyle(BorderStyle.HEAVY).withLeftStyle(BorderStyle.DOUBLE)
                .withTopColor(RED).withRightColor(GREEN).withBottomColor(BLUE));
        Capture capture = capture(session);
        assertEquals("━", capture.cell(2, 0).symbol());
        assertEquals("│", capture.cell(5, 1).symbol());
        assertEquals("─", capture.cell(2, 2).symbol());
        assertEquals("║", capture.cell(0, 1).symbol());
        assertEquals(RED, capture.cell(2, 0).fg());
        assertEquals(GREEN, capture.cell(5, 1).fg());
        assertEquals(BLUE, capture.cell(2, 2).fg());
        assertEquals(white, capture.cell(0, 1).fg());

        box.setBoxSides(BoxSides.NONE.withRightStyle(BorderStyle.HEAVY).withBottomStyle(BorderStyle.DOUBLE)
                .withLeftColor(RED));
        capture = capture(session);
        assertEquals("─", capture.cell(2, 0).symbol());
        assertEquals("┃", capture.cell(5, 1).symbol());
        assertEquals("═", capture.cell(2, 2).symbol());
        assertEquals(RED, capture.cell(0, 1).fg());

        box.setBoxSides(BoxSides.NONE);
        capture = capture(session);
        assertEquals("┌────┐\n│    │\n└────┘", capture.text());
        assertEquals(white, capture.cell(0, 1).fg());
    }

    @Test
    void boxSidesKnowWhetherTheyAreEmpty() {
        assertTrue(BoxSides.NONE.isEmpty());
        assertFalse(BoxSides.NONE.withLeftColor(RED).isEmpty());
        assertFalse(BoxSides.NONE.withBottomStyle(BorderStyle.SINGLE).isEmpty());
        assertTrue(BoxSides.NONE.withLeftColor(RED).withLeftColor(null).isEmpty());
    }

    // ---- images and video -------------------------------------------------------------------------------------------

    @Test
    void imageCropValidatesItsRegion() {
        ImageCrop crop = new ImageCrop(2, 3, 4, 5);
        assertEquals(crop, crop.checkBounds(6, 8));
        assertThrows(IllegalArgumentException.class, () -> crop.checkBounds(5, 8));
        assertThrows(IllegalArgumentException.class, () -> crop.checkBounds(6, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ImageCrop(Integer.MAX_VALUE, 0, 1, 1).checkBounds(Integer.MAX_VALUE, 1));
        assertThrows(IllegalArgumentException.class, () -> new ImageCrop(-1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ImageCrop(0, -1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ImageCrop(0, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new ImageCrop(0, 0, 1, 0));
    }

    @Test
    void imageNodesShowOnlyTheirCrop() {
        assertEquals(ImageFit.FIT, ImageDrawOptions.DEFAULT.fit());
        assertEquals(ImageFit.FIT, new ImageDrawOptions(null, null).fit());
        assertEquals(OpenTuiConstants.OT_IMAGE_FIT, ImageFit.FIT.raw());

        Session session = session(2, 1);
        Node node = child(session, NodeKind.IMAGE, 2, 1);
        // The left half is red and the right half blue.
        byte[] pixels = new byte[4 * 2 * 4];
        for (int i = 0; i < 8; i++) {
            pixels[i * 4 + (i % 4 < 2 ? 0 : 2)] = (byte) 255;
            pixels[i * 4 + 3] = (byte) 255;
        }
        try (ImageResource image = ImageResource.fromRgba(context, 4, 2, pixels);
                Buffer backing = Buffer.create(context, 2, 1, WidthMethod.UNICODE)) {
            ImageDrawOptions options = new ImageDrawOptions(ImageFit.FILL, ImageProtocol.BLOCKS);
            node.setImage(image, options);
            String red = "2;255;0;0m";
            String blue = "2;0;0;255m";
            String whole = present(session);
            assertTrue(whole.contains(red) && whole.contains(blue), whole);
            node.setCrop(new ImageCrop(2, 0, 2, 2));
            String right = present(session);
            assertTrue(!right.contains(red) && right.contains(blue), right);
            node.setCrop(null);
            whole = present(session);
            assertTrue(whole.contains(red) && whole.contains(blue), whole);
            node.setImage(image, options, backing);
            whole = present(session);
            assertTrue(whole.contains(red) && whole.contains(blue), whole);
            node.setImage(null, options);
        }
    }

    @Test
    void videoRecordsConvertUnitsAndFlags() {
        VideoInfo info = new VideoInfo(2_500_000, 160, 90, 30_000, 1001, true);
        assertEquals(2.5, info.durationSeconds());
        assertEquals(29.97, info.fps(), 0.001);
        assertEquals(0, new VideoInfo(0, 1, 1, 0, 0, false).fps());

        VideoState none = new VideoState(1_500_000, 0, 0, 0);
        assertEquals(1.5, none.currentTimeSeconds());
        assertFalse(none.isPlaying() || none.isEnded() || none.isBuffering() || none.hasAudioClock()
                || none.hasFrame() || none.hasError());
        assertTrue(new VideoState(0, 0, OpenTuiConstants.OT_VIDEO_PLAYING, 0).isPlaying());
        assertTrue(new VideoState(0, 0, OpenTuiConstants.OT_VIDEO_ENDED, 0).isEnded());
        assertTrue(new VideoState(0, 0, OpenTuiConstants.OT_VIDEO_BUFFERING, 0).isBuffering());
        assertTrue(new VideoState(0, 0, OpenTuiConstants.OT_VIDEO_AUDIO, 0).hasAudioClock());
        assertTrue(new VideoState(0, 0, OpenTuiConstants.OT_VIDEO_HAS_FRAME, 0).hasFrame());
        assertTrue(new VideoState(0, 0, OpenTuiConstants.OT_VIDEO_ERROR, 0).hasError());
    }

    @Test
    void videoNodesOpenControlAndCloseAPlayer(@TempDir Path directory) throws IOException {
        Path file = Files.write(directory.resolve("vidéo.mp4"), VIDEO);
        Session session = session(4, 2);
        Node node = child(session, NodeKind.VIDEO, 4, 2);
        node.setVideo(ImageFit.COVER, null);
        node.setVideo(null, null);
        node.setCrop(new ImageCrop(0, 0, 2, 2));

        VideoInfo info = node.videoOpen(file.toString(), false);
        assertTrue(info.width() > 0 && info.height() > 0, info.toString());
        assertEquals(10, info.durationUs());
        assertFalse(info.hasAudio());
        assertEquals("", node.videoError());
        node.videoSetLoop(true);
        node.videoSetLoop(false);
        node.videoSetMuted(true);
        node.videoSetVolume(0.5f);
        node.videoSetAvSyncOffset(-20_000);
        node.videoSetMaxFps(60);
        assertThrows(OpenTuiException.class, () -> node.videoSetMaxFps(0));
        assertThrows(OpenTuiException.class, () -> node.videoSetAvSyncOffset(61_000_000));
        assertFalse(node.videoState().isPlaying());
        node.videoSeek(0);
        node.videoPlay();
        node.videoPause();
        VideoState state = node.videoState();
        assertFalse(state.isPlaying());
        assertFalse(state.hasError(), state.toString());

        node.videoClose();
        node.videoClose();
        assertEquals(Status.INVALID_PHASE, assertThrows(OpenTuiException.class, node::videoState).status());
        assertNull(node.videoOpen("", true));
        assertNull(node.videoOpen(null, false));

        OpenTuiException missing = assertThrows(OpenTuiException.class,
                () -> node.videoOpen(directory.resolve("missing.mp4").toString(), false));
        assertEquals(OpenTuiConstants.OT_VIDEO_FAILED, missing.rawCode());
        assertFalse(node.videoError().isEmpty());
    }

    // ---- embedded terminal ------------------------------------------------------------------------------------------

    @Test
    void embeddedTerminalsTakeDefaultColors() {
        try (EmbeddedTerminal terminal = EmbeddedTerminal.create(context, 10, 1, 0);
                Buffer buffer = Buffer.create(context, 10, 1, WidthMethod.UNICODE)) {
            // OSC queries report the colors the program sees.
            terminal.setDefaultColors(new Color[] {null, Color.rgb(1, 2, 3)}, Color.rgb(0x12, 0x34, 0x56), BLUE);
            terminal.write("\u001b]10;?\u001b\\\u001b]11;?\u001b\\\u001b]4;1;?\u001b\\");
            String replies = new String(terminal.drainResponses(), StandardCharsets.UTF_8);
            assertTrue(replies.contains("10;rgb:1212/3434/5656"), replies);
            assertTrue(replies.contains("11;rgb:0000/0000/ffff"), replies);
            assertTrue(replies.contains("4;1;rgb:0101/0202/0303"), replies);

            terminal.setDefaultColors(null, Color.DEFAULT_FG, null);
            terminal.write("\u001b]4;1;?\u001b\\");
            replies = new String(terminal.drainResponses(), StandardCharsets.UTF_8);
            assertFalse(replies.contains("0101/0202/0303"), replies);
            assertThrows(IllegalArgumentException.class,
                    () -> terminal.setDefaultColors(new Color[257], null, null));

            terminal.setTransparentBackground(true);
            terminal.invalidate();
            terminal.compose(buffer, 0, 0);
        }
    }

    @Test
    void embeddedTerminalSelectionsReachTheScrollback() {
        try (EmbeddedTerminal terminal = EmbeddedTerminal.create(context, 10, 2, 100_000)) {
            terminal.write("one\r\ntwo\r\nthree\r\nfour");
            terminal.setSelection(0, 0, 9, 0);
            assertEquals("three", terminal.selectedText().stripTrailing());
            terminal.setSelection(0, -1, 9, 0);
            assertEquals("two\nthree", terminal.selectedText().stripTrailing());
            terminal.setSelection(0, -100, 9, 0);
            assertEquals("one\ntwo\nthree", terminal.selectedText().stripTrailing());
            terminal.clearSelection();
            assertEquals("", terminal.selectedText());
        }
    }

    @Test
    void embeddedTerminalsEncodeKeysAndMice() {
        try (EmbeddedTerminal terminal = EmbeddedTerminal.create(context, 10, 2, 0)) {
            assertEquals("\u001b[A", utf8(terminal.encodeKey(TerminalKey.press("ArrowUp", 0))));
            terminal.write("\u001b[?1h");
            assertEquals("\u001bOA", utf8(terminal.encodeKey(TerminalKey.press("ArrowUp", 0))));
            assertEquals("A", utf8(terminal.encodeKey(new TerminalKey(TerminalKey.Action.PRESS, "KeyA",
                    OpenTuiConstants.OT_EMBEDDED_TERMINAL_MOD_SHIFT, OpenTuiConstants.OT_EMBEDDED_TERMINAL_MOD_SHIFT,
                    "A", 'a', false))));
            assertEquals("", utf8(terminal.encodeKey(
                    new TerminalKey(TerminalKey.Action.RELEASE, "KeyA", 0, 0, "a", 'a', false))));

            TerminalMouse press = new TerminalMouse(TerminalMouse.Action.PRESS,
                    OpenTuiConstants.OT_EMBEDDED_TERMINAL_BUTTON_LEFT, 0, true, 2, 1);
            assertEquals("", utf8(terminal.encodeMouse(press)), "mouse reporting is off");
            terminal.write("\u001b[?1003h\u001b[?1006h");
            assertEquals("\u001b[<0;3;2M", utf8(terminal.encodeMouse(press)));
            TerminalMouse motion = new TerminalMouse(TerminalMouse.Action.MOTION,
                    OpenTuiConstants.OT_EMBEDDED_TERMINAL_BUTTON_NONE, 0, false, 4, 1);
            assertEquals("\u001b[<35;5;2M", utf8(terminal.encodeMouse(motion)));
        }
    }

    private static String utf8(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    // ---- links ------------------------------------------------------------------------------------------------------

    @Test
    void presentedLinksResolveToTheirUrls() {
        Session session = session(10, 1);
        child(session, NodeKind.TEXT, 10, 1).setSpans(Span.plain("go "), Span.plain("here").link("https://x.test"));
        session.paint(BLACK, true, 0).commit(true);
        pumpUntilQuiet(session);
        int id = session.getLinkId(3, 0);
        assertNotEquals(0, id);
        assertEquals(Optional.of("https://x.test"), context.getLinkUrl(id));
        assertEquals(Optional.of("https://x.test"), session.getLinkAt(6, 0));
        assertEquals(0, session.getLinkId(0, 0));
        assertEquals(0, session.getLinkId(-1, 99));
        assertEquals(Optional.empty(), session.getLinkAt(0, 0));
        assertEquals(Optional.empty(), context.getLinkUrl(0));
        assertEquals(Optional.empty(), context.getLinkUrl(0xabcdef));
        context.close();
        assertThrows(OpenTuiException.class, () -> context.getLinkUrl(0));
    }

    // ---- program status and resume ----------------------------------------------------------------------------------

    @Test
    void programStatusWritesOsc7501() {
        Session session = session(8, 1);
        assertFalse(session.setProgramStatus(ProgramStatus.idle()), "the terminal is not active yet");
        session.setupTerminal(TerminalOptions.DEFAULT);
        pumpUntilQuiet(session);
        assertEquals(TerminalState.ACTIVE, session.terminalState());

        assertEquals("state=blocked:id=eu-west:kind=permission:progress=10:app=deploy:title=5LiW55WM"
                        + ":msg=QXBwcm92ZSBkZXBsb3kgdG8gZXUtd2VzdCAocHJvZHVjdGlvbik/",
                statusReport(session, ProgramStatus
                        .blocked(ProgramStatus.Kind.PERMISSION, "Approve deploy to eu-west (production)?")
                        .withProgress(10).withId("eu-west").withApp("deploy").withTitle("世界")));
        assertEquals("state=working:id=build", statusReport(session, ProgramStatus.working(null).withId("build")));
        assertEquals("state=working:progress=0:msg=YWI=", statusReport(session, ProgramStatus.working("ab", 0)));
        assertEquals("state=idle", statusReport(session, ProgramStatus.idle()));
        assertEquals("state=done", statusReport(session, ProgramStatus.done(null)));
        assertEquals("state=error", statusReport(session, ProgramStatus.error(null)));
        assertEquals("state=clear:id=a/b", statusReport(session, ProgramStatus.clear("a/b")));
        assertEquals("state=clear", statusReport(session, ProgramStatus.clear()));

        // Nothing drains here, so the queue fills up.
        int accepted = 0;
        while (accepted < 100 && session.setProgramStatus(ProgramStatus.idle())) {
            accepted++;
        }
        assertTrue(accepted < 100, "a full queue refuses reports");
        assertEquals(osc("7501;state=idle").repeat(accepted), pumpUntilQuiet(session));

        assertThrows(OpenTuiException.class, () -> session.setProgramStatus(ProgramStatus.idle().withId("a b")));
        assertEquals("", pumpUntilQuiet(session));
    }

    /** The body of the one OSC 7501 report {@code status} writes. */
    private static String statusReport(Session session, ProgramStatus status) {
        assertTrue(session.setProgramStatus(status));
        String output = pumpUntilQuiet(session);
        String prefix = "\u001b]7501;";
        assertTrue(output.startsWith(prefix) && output.endsWith("\u001b\\"), output);
        return output.substring(prefix.length(), output.length() - 2);
    }

    private static String osc(String body) {
        return "\u001b]" + body + "\u001b\\";
    }

    @Test
    void programStatusRejectsFieldsItsStateDoesNotTake() {
        assertThrows(IllegalArgumentException.class, () -> ProgramStatus.idle().withProgress(1));
        assertThrows(IllegalArgumentException.class, () -> ProgramStatus.working("", 101));
        assertThrows(IllegalArgumentException.class, () -> ProgramStatus.working("", -1));
        assertThrows(IllegalArgumentException.class, () -> ProgramStatus.clear(""));
        assertThrows(IllegalArgumentException.class, () -> ProgramStatus.clear().withMessage("x"));
        assertThrows(IllegalArgumentException.class, () -> new ProgramStatus(ProgramStatus.State.WORKING,
                ProgramStatus.Kind.AUTH, null, null, null, null, null));
    }

    @Test
    void programResumeWritesOsc7577WithItsMac() throws NoSuchAlgorithmException {
        Session session = session(8, 1);
        ProgramResume resume = ProgramResume.of("nvim", "-S", "世界");
        assertFalse(session.setProgramResume(resume, "token", 42, 1000), "the terminal is not active yet");
        session.setupTerminal(TerminalOptions.DEFAULT);
        pumpUntilQuiet(session);

        assertTrue(session.setProgramResume(resume, "token", 42, 1000));
        assertEquals(resumeReport("pid=42:time=1000:argv=bnZpbQ==,LVM=,5LiW55WM"), pumpUntilQuiet(session));
        // Native code takes only a cwd that is absolute on its platform.
        if (!System.getProperty("os.name").startsWith("Windows")) {
            assertTrue(session.setProgramResume(ProgramResume.of(List.of("nvim")).withCwd("/home/me"), "token",
                    0xFFFF_FFFFL, 5_000_000_000L));
            assertEquals(resumeReport("pid=4294967295:time=5000000000:argv=bnZpbQ==:cwd=L2hvbWUvbWU="),
                    pumpUntilQuiet(session));
        }
        assertTrue(session.clearProgramResume("token", 42, 1000));
        assertEquals(resumeReport("pid=42:time=1000:clear=1"), pumpUntilQuiet(session));

        assertThrows(OpenTuiException.class,
                () -> session.setProgramResume(ProgramResume.of("./run.sh"), "token", 42, 1000));
        assertThrows(OpenTuiException.class, () -> session.clearProgramResume("", 42, 1000));
        assertThrows(IllegalArgumentException.class, () -> session.clearProgramResume("token", 1L << 32, 1000));
        assertThrows(IllegalArgumentException.class, () -> session.clearProgramResume("token", 42, 0));
        assertThrows(IllegalArgumentException.class, ProgramResume::of);
        assertThrows(IllegalArgumentException.class,
                () -> ProgramResume.of(java.util.Collections.nCopies(65, "a")));
    }

    private static String resumeReport(String body) throws NoSuchAlgorithmException {
        byte[] mac = MessageDigest.getInstance("SHA-256")
                .digest((body + ":token").getBytes(StandardCharsets.UTF_8));
        return osc("7577;" + body + ":mac=" + HexFormat.of().formatHex(mac));
    }

    // ---- direct cell access -----------------------------------------------------------------------------------------

    @Test
    void draftsLendTheirCells() {
        Session session = session(10, 1);
        child(session, NodeKind.TEXT, 10, 1).setSpans(Span.of("ab", RED), Span.plain("L").link("https://x.test"),
                Span.plain("世👩‍👧"));
        MutableGrid[] escaped = new MutableGrid[1];
        try (Draft draft = session.paint(BLACK, true, 0)) {
            draft.withNextBuffer(grid -> {
                escaped[0] = grid;
                assertEquals(10, grid.width());
                assertEquals(1, grid.height());
                assertEquals('a', grid.codePoint(0, 0));
                assertEquals(RED, grid.fg(0, 0));
                assertEquals(BLACK, grid.bg(0, 0));
                assertEquals(Attributes.NONE, grid.attributes(0, 0));
                grid.setCodePoint(0, 0, 'Z');
                grid.setFg(0, 0, GREEN);
                grid.setBg(0, 0, BLUE);
                grid.setAttributes(0, 0, Attributes.BOLD);
                assertEquals('Z', grid.codePoint(0, 0));
                grid.setAttributes(2, 0, Attributes.UNDERLINE);

                assertEquals(MutableGrid.NOT_A_CODE_POINT, grid.codePoint(4, 0));
                assertEquals(MutableGrid.NOT_A_CODE_POINT, grid.codePoint(5, 0));
                grid.setCodePoint(5, 0, 'x');
                assertEquals('x', grid.codePoint(5, 0));

                assertThrows(IndexOutOfBoundsException.class, () -> grid.fg(10, 0));
                assertThrows(IndexOutOfBoundsException.class, () -> grid.setCodePoint(0, 1, 'a'));
                assertThrows(IndexOutOfBoundsException.class, () -> grid.bg(-1, 0));
                assertThrows(IllegalArgumentException.class, () -> grid.setCodePoint(0, 0, 0x1b));
                assertThrows(IllegalArgumentException.class, () -> grid.setCodePoint(0, 0, 0xD800));
                assertThrows(IllegalArgumentException.class, () -> grid.setCodePoint(0, 0, 0x110000));
            });
            assertThrows(IllegalStateException.class, () -> escaped[0].codePoint(0, 0));
            assertThrows(IllegalStateException.class, () -> escaped[0].colorMatrix(ColorMatrix.INVERT));
            assertThrows(IllegalStateException.class,
                    () -> escaped[0].colorMatrixWeighted(ColorMatrix.INVERT, (x, y) -> 1f));

            Capture capture = draft.capture();
            assertEquals("Z", capture.cell(0, 0).symbol());
            assertEquals(GREEN, capture.cell(0, 0).fg());
            assertEquals(BLUE, capture.cell(0, 0).bg());
            assertEquals(Attributes.BOLD, capture.cell(0, 0).attributes());
            assertEquals(Attributes.UNDERLINE, capture.cell(2, 0).attributes());
            assertEquals(Optional.of("https://x.test"), context.getLinkUrl(capture.cell(2, 0).linkId()));
            assertEquals("世", capture.cell(3, 0).symbol());
            assertEquals("x", capture.cell(5, 0).symbol());

            // The lease is released even when the action throws, so the draft still commits.
            assertThrows(ArithmeticException.class, () -> draft.withNextBuffer(grid -> {
                throw new ArithmeticException();
            }));
            draft.commit(true);
            assertThrows(OpenTuiException.class, () -> draft.withNextBuffer(grid -> { }));
        }
        assertTrue(pumpUntilQuiet(session).contains("Z"));
    }

    @Test
    void gridsApplyColorMatrices() {
        Session session = session(3, 1);
        child(session, NodeKind.TEXT, 3, 1).setSpans(Span.of("abc", RED));
        try (Draft draft = session.paint(BLACK, true, 0)) {
            draft.withNextBuffer(grid -> {
                grid.colorMatrixWeighted(ColorMatrix.INVERT, (x, y) -> x == 1 ? 1 : 0);
                assertEquals(RED, grid.fg(0, 0));
                assertEquals(Color.rgb(0, 255, 255), grid.fg(1, 0));
                grid.colorMatrixWeighted(ColorMatrix.INVERT, (x, y) -> 0);
                grid.colorMatrix(ColorMatrix.INVERT);
                assertEquals(Color.rgb(0, 255, 255), grid.fg(0, 0));
                assertEquals(RED, grid.fg(1, 0));
            });
        }
        try (Buffer buffer = Buffer.create(context, 3, 1, WidthMethod.UNICODE)) {
            buffer.clear(BLACK);
            buffer.drawText("a世", 0, 0, RED, null, Attributes.NONE);
            buffer.withCells(grid -> {
                assertEquals('a', grid.codePoint(0, 0));
                grid.setCodePoint(0, 0, 'b');
                grid.setCodePoint(1, 0, 'c');
                grid.colorMatrix(ColorMatrix.INVERT);
                assertEquals(Color.rgb(255, 255, 255), grid.bg(2, 0));
            });
            assertEquals("bc", buffer.capture().text());
        }
    }

    // ---- audio ------------------------------------------------------------------------------------------------------

    /** A mono 16-bit 48 kHz WAV file holding {@code frames} samples of half amplitude. */
    private static byte[] wav(int frames) {
        ByteBuffer wav = ByteBuffer.allocate(44 + frames * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + frames * 2);
        wav.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(48_000).putInt(96_000).putShort((short) 2)
                .putShort((short) 16);
        wav.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(frames * 2);
        for (int i = 0; i < frames; i++) {
            wav.putShort((short) 16384);
        }
        return wav.array();
    }

    private static float mixedPeak(AudioEngine engine) {
        // Enough frames to pass any volume ramp.
        float[] out = new float[2048];
        engine.mix(out, 1024, 2);
        engine.mix(out, 1024, 2);
        float peak = 0;
        for (float sample : out) {
            peak = Math.max(peak, Math.abs(sample));
        }
        return peak;
    }

    @Test
    void audioEnginesMixLoadedSoundsWithoutADevice(@TempDir Path directory) throws IOException {
        try (AudioEngine engine = AudioEngine.create(context)) {
            assertEquals(0, mixedPeak(engine), "a stopped engine is silent");
            SoundId sound = engine.load(wav(48_000));
            assertNotEquals(0, sound.value());
            SoundId fromFile = engine.loadFile(Files.write(directory.resolve("tone.wav"), wav(100)));
            assertNotEquals(sound, fromFile);
            assertThrows(IOException.class, () -> engine.loadFile(directory.resolve("missing.wav")));
            assertEquals(OpenTuiConstants.OT_AUDIO_DECODE_FAILED,
                    assertThrows(OpenTuiException.class, () -> engine.load(new byte[] {1, 2, 3})).rawCode());
            assertThrows(OpenTuiException.class, () -> engine.load(new byte[0]));

            engine.startNoDevice();
            assertEquals(0, mixedPeak(engine), "nothing plays yet");
            VoiceId voice = engine.play(sound);
            float full = mixedPeak(engine);
            assertTrue(full > 0.1f, "peak " + full);
            engine.setVolume(0.5f);
            assertEquals(full / 2, mixedPeak(engine), 0.02f);
            engine.setVolume(1);
            engine.stopVoice(voice);
            assertEquals(0, mixedPeak(engine), 1e-3f);
            assertEquals(Status.STALE_HANDLE,
                    assertThrows(OpenTuiException.class, () -> engine.stopVoice(voice)).status());

            VoiceId quiet = engine.play(sound, 0.25f);
            assertNotEquals(voice, quiet);
            assertEquals(full / 4, mixedPeak(engine), 0.02f);
            float[] mono = new float[8];
            mono[7] = 9;
            engine.mix(mono, 7, 1);
            assertTrue(mono[0] > 0);
            assertEquals(9, mono[7], "samples past the requested frames stay");

            assertThrows(OpenTuiException.class, () -> engine.setVolume(5));
            assertThrows(OpenTuiException.class, () -> engine.play(new SoundId(0)));
            assertThrows(IndexOutOfBoundsException.class, () -> engine.mix(new float[3], 2, 2));
            assertThrows(IllegalArgumentException.class, () -> engine.mix(new float[3], 1, 3));
            engine.stop();
            assertEquals(0, mixedPeak(engine));
        }
    }

    @Test
    void closedAudioEnginesRejectUse() {
        AudioEngine engine = AudioEngine.create(context);
        engine.close();
        engine.close();
        assertTrue(engine.isClosed());
        assertThrows(OpenTuiException.class, engine::start);
        AudioEngine orphan = AudioEngine.create(context);
        context.close();
        assertTrue(orphan.isClosed());
        assertThrows(OpenTuiException.class, orphan::stop);
        orphan.close();
    }

    // ---- ICY --------------------------------------------------------------------------------------------------------

    private static byte[] block(String metadata) {
        byte[] text = metadata.getBytes(StandardCharsets.ISO_8859_1);
        int units = (text.length + 15) / 16;
        byte[] block = new byte[1 + units * 16];
        block[0] = (byte) units;
        System.arraycopy(text, 0, block, 1, text.length);
        return block;
    }

    private static byte[] stream(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) {
            out.writeBytes(part);
        }
        return out.toByteArray();
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    void icyStreamsSplitAudioFromMetadataAtAnyChunkSize() {
        byte[] body = stream(ascii("abcd"), block("StreamTitle='It's caf\u00e9';StreamUrl='';"), ascii("efgh"),
                new byte[1], ascii("ijkl"), block("StreamTitle='It's caf\u00e9';StreamUrl='';"), ascii("mnop"),
                block("StreamTitle='Next';"), ascii("qr"));
        for (int size = 1; size <= body.length; size++) {
            IcyStreamDemuxer demuxer = new IcyStreamDemuxer(4, null, Map.of("ICY-Name", "Radio"));
            assertEquals(Map.of("icy-name", "Radio"), demuxer.initialMetadata().headers());
            assertEquals(Map.of(), demuxer.initialMetadata().fields());
            ByteArrayOutputStream audio = new ByteArrayOutputStream();
            List<Map<String, String>> fields = new ArrayList<>();
            List<Integer> positions = new ArrayList<>();
            for (int offset = 0; offset < body.length; offset += size) {
                byte[] chunk = Arrays.copyOfRange(body, offset, Math.min(body.length, offset + size));
                for (IcyStreamDemuxer.Output output : demuxer.push(chunk)) {
                    switch (output) {
                        case IcyStreamDemuxer.Audio(byte[] data) -> audio.writeBytes(data);
                        case IcyStreamDemuxer.Metadata metadata -> {
                            assertEquals(Map.of("icy-name", "Radio"), metadata.headers());
                            fields.add(metadata.fields());
                            positions.add(audio.size());
                        }
                    }
                }
            }
            demuxer.flush();
            assertEquals("abcdefghijklmnopqr", utf8(audio.toByteArray()), "chunk size " + size);
            assertEquals(List.of(Map.of("StreamTitle", "It's caf\u00e9", "StreamUrl", ""),
                    Map.of("StreamTitle", "Next")), fields, "unchanged fields are not repeated");
            assertEquals(List.of(4, 16), positions);
        }
    }

    @Test
    void icyStreamsHandleEncodingsMalformedBlocksAndTruncation() {
        IcyStreamDemuxer utf8 = new IcyStreamDemuxer(1, "utf-8", Map.of());
        byte[] title = "StreamTitle='\u4e16';".getBytes(StandardCharsets.UTF_8);
        byte[] padded = new byte[33];
        padded[0] = 2;
        System.arraycopy(title, 0, padded, 1, title.length);
        assertEquals(new IcyStreamDemuxer.Metadata(Map.of(), Map.of("StreamTitle", "\u4e16")),
                utf8.push(stream(ascii("a"), padded)).get(1));

        // Latin-1 decodes as windows-1252, as web text decoders do.
        IcyStreamDemuxer latin = new IcyStreamDemuxer(1);
        assertEquals(new IcyStreamDemuxer.Metadata(Map.of(), Map.of("t", "\u2019")),
                latin.push(stream(ascii("a"), block("t='\u0092';"))).get(1));

        IcyStreamDemuxer malformed = new IcyStreamDemuxer(1);
        assertEquals(1, malformed.push(stream(ascii("a"), block("no fields"))).size());
        assertEquals(1, malformed.push(stream(ascii("a"), block("open='value"))).size());
        assertEquals(1, malformed.push(stream(ascii("a"), block("a;b='value';"))).size());

        IcyStreamDemuxer truncated = new IcyStreamDemuxer(2);
        truncated.push(ascii("a"));
        truncated.flush();
        truncated.push(ascii("b"));
        assertThrows(IllegalStateException.class, truncated::flush);
        truncated.push(new byte[] {1, 'x'});
        assertThrows(IllegalStateException.class, truncated::flush);

        IcyStreamDemuxer plain = new IcyStreamDemuxer(0);
        byte[] bytes = {1, 2, 3};
        assertArrayEquals(bytes, ((IcyStreamDemuxer.Audio) plain.push(bytes).getFirst()).data());
        assertEquals(List.of(), plain.push(new byte[0]));
        plain.flush();

        assertThrows(IllegalArgumentException.class, () -> new IcyStreamDemuxer(-1));
        assertThrows(IllegalArgumentException.class, () -> new IcyStreamDemuxer(1, "no such charset", Map.of()));
    }
}
