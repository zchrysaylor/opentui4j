package io.github.zchrysaylor.opentui4j;

import static io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants.*;
import static org.junit.jupiter.api.Assertions.*;

import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.Expectations;
import io.github.zchrysaylor.opentui4j.input.InputItem;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import io.github.zchrysaylor.opentui4j.input.Keymap;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.input.Shortcut;
import io.github.zchrysaylor.opentui4j.input.TerminalReply;
import io.github.zchrysaylor.opentui4j.term.SignalKind;
import io.github.zchrysaylor.opentui4j.term.StderrCapture;
import io.github.zchrysaylor.opentui4j.term.Terminal;
import io.github.zchrysaylor.opentui4j.term.TerminalSize;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class InputAndTermTest {

    private static byte[] b(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static KeyEvent key(KeyCode code, Modifiers modifiers) {
        return KeyEvent.press(code, modifiers);
    }

    // ---- Modifiers ----

    @Test
    void modifiersCombineAndIgnoreLocks() {
        Modifiers ctrlShift = Modifiers.CTRL.or(Modifiers.SHIFT);
        assertEquals(OT_INPUT_MOD_CTRL | OT_INPUT_MOD_SHIFT, ctrlShift.bits());
        assertTrue(ctrlShift.contains(Modifiers.CTRL));
        assertTrue(ctrlShift.hasShift() && ctrlShift.hasCtrl());
        assertFalse(ctrlShift.hasAlt() || ctrlShift.hasSuper() || ctrlShift.hasMeta());
        assertEquals(Modifiers.CTRL, Modifiers.CTRL.or(Modifiers.CAPS_LOCK, Modifiers.NUM_LOCK).withoutLocks());
        assertEquals("shift+ctrl", ctrlShift.toString());
        assertEquals("NONE", Modifiers.NONE.toString());
        assertEquals(Modifiers.fromBits(OT_INPUT_MOD_ALT), Modifiers.ALT);
        assertTrue(Modifiers.NONE.isEmpty());
    }

    @Test
    void expectationsAreBitFlags() {
        Expectations both = Expectations.REPLIES.or(Expectations.SENTINEL);
        assertEquals(OT_INPUT_EXPECT_REPLIES | OT_INPUT_EXPECT_SENTINEL, both.bits());
        assertTrue(both.contains(Expectations.REPLIES));
        assertFalse(both.contains(Expectations.KITTY_KEYBOARD));
        assertEquals(OT_INPUT_EXPECT_ESCAPE_PREFIX, Expectations.ESCAPE_PREFIX.bits());
        assertEquals(OT_INPUT_EXPECT_CURSOR_POSITION, Expectations.CURSOR_POSITION.bits());
        assertTrue(Expectations.NONE.isEmpty());
    }

    // ---- KeyCode ----

    @Test
    void nativeCodesMapToKeys() {
        assertEquals(KeyCode.Special.ESCAPE, KeyCode.fromNativeCode(OT_INPUT_KEY_ESCAPE));
        assertEquals(KeyCode.Special.ENTER, KeyCode.fromNativeCode(OT_INPUT_KEY_ENTER));
        assertEquals(KeyCode.Special.ENTER, KeyCode.fromNativeCode(OT_INPUT_KEY_KP_ENTER));
        assertEquals(KeyCode.Special.TAB, KeyCode.fromNativeCode(OT_INPUT_KEY_TAB));
        assertEquals(KeyCode.Special.BACKSPACE, KeyCode.fromNativeCode(OT_INPUT_KEY_BACKSPACE));
        assertEquals(KeyCode.Special.INSERT, KeyCode.fromNativeCode(OT_INPUT_KEY_INSERT));
        assertEquals(KeyCode.Special.DELETE, KeyCode.fromNativeCode(OT_INPUT_KEY_DELETE));
        assertEquals(KeyCode.Special.LEFT, KeyCode.fromNativeCode(OT_INPUT_KEY_LEFT));
        assertEquals(KeyCode.Special.RIGHT, KeyCode.fromNativeCode(OT_INPUT_KEY_RIGHT));
        assertEquals(KeyCode.Special.UP, KeyCode.fromNativeCode(OT_INPUT_KEY_UP));
        assertEquals(KeyCode.Special.DOWN, KeyCode.fromNativeCode(OT_INPUT_KEY_DOWN));
        assertEquals(KeyCode.Special.PAGE_UP, KeyCode.fromNativeCode(OT_INPUT_KEY_PAGE_UP));
        assertEquals(KeyCode.Special.PAGE_DOWN, KeyCode.fromNativeCode(OT_INPUT_KEY_PAGE_DOWN));
        assertEquals(KeyCode.Special.HOME, KeyCode.fromNativeCode(OT_INPUT_KEY_HOME));
        assertEquals(KeyCode.Special.END, KeyCode.fromNativeCode(OT_INPUT_KEY_END));
        assertEquals(KeyCode.Special.CAPS_LOCK, KeyCode.fromNativeCode(OT_INPUT_KEY_CAPS_LOCK));
        assertEquals(KeyCode.Special.SCROLL_LOCK, KeyCode.fromNativeCode(OT_INPUT_KEY_SCROLL_LOCK));
        assertEquals(KeyCode.Special.NUM_LOCK, KeyCode.fromNativeCode(OT_INPUT_KEY_NUM_LOCK));
        assertEquals(KeyCode.Special.PRINT_SCREEN, KeyCode.fromNativeCode(OT_INPUT_KEY_PRINT_SCREEN));
        assertEquals(KeyCode.Special.PAUSE, KeyCode.fromNativeCode(OT_INPUT_KEY_PAUSE));
        assertEquals(KeyCode.Special.MENU, KeyCode.fromNativeCode(OT_INPUT_KEY_MENU));
        assertEquals(new KeyCode.Function(1), KeyCode.fromNativeCode(OT_INPUT_KEY_F1));
        assertEquals(new KeyCode.Function(12), KeyCode.fromNativeCode(OT_INPUT_KEY_F1 + 11));
        assertEquals(new KeyCode.Function(35), KeyCode.fromNativeCode(OT_INPUT_KEY_F35));
        assertEquals(new KeyCode.Char('0'), KeyCode.fromNativeCode(OT_INPUT_KEY_KP_0));
        assertEquals(new KeyCode.Char('9'), KeyCode.fromNativeCode(OT_INPUT_KEY_KP_9));
        assertEquals(new KeyCode.Char('+'), KeyCode.fromNativeCode(OT_INPUT_KEY_KP_ADD));
        assertEquals(KeyCode.Special.LEFT, KeyCode.fromNativeCode(OT_INPUT_KEY_KP_LEFT));
        assertEquals(KeyCode.Special.DELETE, KeyCode.fromNativeCode(OT_INPUT_KEY_KP_DELETE));
        assertEquals(KeyCode.Special.KEYPAD_BEGIN, KeyCode.fromNativeCode(OT_INPUT_KEY_KP_BEGIN));
        assertEquals(KeyCode.Special.MEDIA_PLAY, KeyCode.fromNativeCode(OT_INPUT_KEY_MEDIA_PLAY));
        assertEquals(KeyCode.Special.MUTE_VOLUME, KeyCode.fromNativeCode(OT_INPUT_KEY_MUTE_VOLUME));
        assertEquals(KeyCode.Special.LEFT_SHIFT, KeyCode.fromNativeCode(OT_INPUT_KEY_LEFT_SHIFT));
        assertEquals(KeyCode.Special.RIGHT_META, KeyCode.fromNativeCode(OT_INPUT_KEY_RIGHT_META));
        assertEquals(KeyCode.Special.ISO_LEVEL5_SHIFT, KeyCode.fromNativeCode(OT_INPUT_KEY_ISO_LEVEL5_SHIFT));
        assertEquals(new KeyCode.Char('a'), KeyCode.fromNativeCode('a'));
        assertEquals(new KeyCode.Char(0x1F600), KeyCode.fromNativeCode(0x1F600));
    }

    @Test
    void keyNamesAreCanonical() {
        assertEquals("return", KeyCode.Special.ENTER.keyName());
        assertEquals("escape", KeyCode.Special.ESCAPE.keyName());
        assertEquals("pageup", KeyCode.Special.PAGE_UP.keyName());
        assertEquals("f7", new KeyCode.Function(7).keyName());
        assertEquals("space", new KeyCode.Char(' ').keyName());
        assertEquals("a", new KeyCode.Char('A').keyName());
        assertEquals("é", new KeyCode.Char('é').asString());
        assertEquals("up", KeyEvent.press(KeyCode.Special.UP).keyName());
        assertThrows(IllegalArgumentException.class, () -> new KeyCode.Function(36));
    }

    // ---- Shortcuts and matching ----

    @Test
    void shortcutsMatchCodesAndModifiers() {
        assertTrue(KeyEvent.character('q').matches("q"));
        assertFalse(KeyEvent.character('q', Modifiers.CTRL).matches("q"));
        assertTrue(KeyEvent.character('c', Modifiers.CTRL).matches("ctrl+c"));
        assertTrue(KeyEvent.character('c', Modifiers.CTRL.or(Modifiers.CAPS_LOCK)).matches("Ctrl+c"));
        assertTrue(KeyEvent.character('A', Modifiers.SHIFT).matches("A"));
        assertTrue(KeyEvent.character('A', Modifiers.SHIFT).matches("shift+a"));
        assertTrue(KeyEvent.character('A').matches("A"));
        assertFalse(KeyEvent.character('a').matches("A"));
        assertTrue(key(KeyCode.Special.TAB, Modifiers.SHIFT).matches("shift+tab"));
        assertTrue(key(KeyCode.Special.BACK_TAB, Modifiers.SHIFT).matches("shift+tab"));
        assertFalse(key(KeyCode.Special.TAB, Modifiers.NONE).matches("shift+tab"));
        assertTrue(key(KeyCode.Special.ENTER, Modifiers.ALT).matches("alt+enter"));
        assertTrue(key(KeyCode.Special.ENTER, Modifiers.NONE).matches("return"));
        assertTrue(KeyEvent.character(' ', Modifiers.CTRL).matches("ctrl+space"));
        assertTrue(KeyEvent.character(' ').matches("space"));
        assertTrue(KeyEvent.character('+', Modifiers.CTRL).matches("ctrl++"));
        assertTrue(key(new KeyCode.Function(5), Modifiers.NONE).matches("F5"));
        assertTrue(key(new KeyCode.Function(35), Modifiers.NONE).matches("f35"));
        assertTrue(key(KeyCode.Special.UP, Modifiers.NONE).matches("up"));
        assertTrue(key(KeyCode.Special.ESCAPE, Modifiers.NONE).matches("escape"));
        assertTrue(key(KeyCode.Special.ESCAPE, Modifiers.NONE).matches("esc"));
        assertTrue(key(KeyCode.Special.ENTER, Modifiers.NONE).matches(KeyCode.Special.ENTER));
        assertTrue(KeyEvent.character('p', Modifiers.CTRL.or(Modifiers.SHIFT)).matches("ctrl+shift+p"));
        assertTrue(KeyEvent.character('s', Modifiers.CTRL).matches(Shortcut.of("ctrl+s")));
        for (String invalid : new String[] {"", "ctrl+", "hyperspace+x", "f36", "ctrl+nope"}) {
            assertThrows(IllegalArgumentException.class, () -> KeyEvent.character('x', Modifiers.CTRL).matches(invalid),
                    invalid);
            assertEquals(Optional.empty(), Shortcut.parse(invalid), invalid);
        }
        KeyEvent release = KeyEvent.character('q').withKind(KeyEventKind.RELEASE);
        assertTrue(release.isRelease());
        assertFalse(release.matches("q"));
        assertTrue(KeyEvent.character('q').withKind(KeyEventKind.REPEAT).matches("q"));
    }

    @Test
    void shortcutsNormalizeShiftAndTab() {
        assertEquals(Shortcut.of("shift+a"), Shortcut.of("A"));
        assertEquals(Shortcut.of("ctrl+shift+a"), Shortcut.of("ctrl+A"));
        assertNotEquals(Shortcut.of("ctrl+a"), Shortcut.of("ctrl+A"));
        assertEquals(Shortcut.of("shift+tab"), Shortcut.of("backtab"));
        assertEquals(Shortcut.of("Ctrl+Enter"), Shortcut.of("ctrl+return"));
        assertEquals("ctrl+shift+a", Shortcut.of("ctrl+A").toString());
        assertEquals("alt+return", Shortcut.of("alt+enter").toString());
        assertEquals("shift+tab", Shortcut.of("shift+tab").toString());
        assertEquals("ctrl+space", Shortcut.of("ctrl+space").toString());
        assertEquals(new KeyCode.Function(1), Shortcut.of("f1").code());
        assertEquals(KeyCode.Special.LEFT_SHIFT, Shortcut.of("key" + OT_INPUT_KEY_LEFT_SHIFT).code());
        assertEquals(Modifiers.SUPER.or(Modifiers.ALT), Shortcut.of("cmd+option+x").modifiers());
        KeyEvent fromShortcut = KeyEvent.fromShortcut("shift+a");
        assertEquals(new KeyCode.Char('A'), fromShortcut.code());
        assertTrue(fromShortcut.modifiers().hasShift());
    }

    // ---- Keymap ----

    enum Action { QUIT, SAVE, NEXT, PREVIOUS, HELP }

    @Test
    void keymapBindsAndResolves() {
        Keymap<Action> keymap = new Keymap<Action>()
                .bind("q", Action.QUIT)
                .bind("ctrl+c", Action.QUIT)
                .bind("ctrl+s", Action.SAVE)
                .bind("tab", Action.NEXT)
                .bind("shift+tab", Action.PREVIOUS)
                .bind(Shortcut.of("f1"), Action.HELP);
        assertEquals(6, keymap.size());
        assertEquals(Optional.of(Action.QUIT), keymap.resolve(KeyEvent.character('q')));
        assertEquals(Optional.of(Action.QUIT), keymap.resolve(KeyEvent.character('c', Modifiers.CTRL)));
        assertEquals(Optional.of(Action.SAVE), keymap.resolve(KeyEvent.character('s', Modifiers.CTRL)));
        assertEquals(Optional.of(Action.NEXT), keymap.resolve(KeyEvent.press(KeyCode.Special.TAB)));
        assertEquals(Optional.of(Action.PREVIOUS),
                keymap.resolve(KeyEvent.press(KeyCode.Special.TAB, Modifiers.SHIFT)));
        assertEquals(Optional.of(Action.HELP), keymap.resolve(KeyEvent.press(new KeyCode.Function(1))));
        assertEquals(Optional.empty(), keymap.resolve(KeyEvent.character('x')));
        assertEquals(Optional.empty(), keymap.resolve(KeyEvent.character('q').withKind(KeyEventKind.RELEASE)));
        assertEquals(2, keymap.shortcuts(Action.QUIT).size());

        keymap.bind("q", Action.HELP);
        assertEquals(Optional.of(Action.HELP), keymap.resolve(KeyEvent.character('q')));
        keymap.unbind("q");
        assertEquals(Optional.empty(), keymap.resolve(KeyEvent.character('q')));
        keymap.unbindAction(Action.QUIT);
        assertEquals(Optional.empty(), keymap.resolve(KeyEvent.character('c', Modifiers.CTRL)));
        assertThrows(IllegalArgumentException.class, () -> keymap.bind("ctrl+nope", Action.SAVE));
    }

    // ---- Events ----

    @Test
    void eventsAndMouse() {
        MouseEvent scroll = new MouseEvent(MouseEventKind.fromNative(OT_INPUT_MOUSE_SCROLL, 1), MouseButton.NONE, 3, 4);
        assertTrue(scroll.isScroll());
        assertEquals(1, scroll.scrollDeltaY());
        assertEquals(0, scroll.scrollDeltaX());
        assertEquals(-1, new MouseEvent(MouseEventKind.SCROLL_LEFT, MouseButton.NONE, 0, 0).scrollDeltaX());
        assertEquals(MouseEventKind.DOWN, MouseEventKind.fromNative(OT_INPUT_MOUSE_DOWN, 0));
        assertEquals(MouseEventKind.MOVE, MouseEventKind.fromNative(OT_INPUT_MOUSE_MOVE, 0));
        assertEquals(MouseButton.RIGHT, MouseButton.fromNative(2));
        assertEquals(MouseButton.NONE, MouseButton.fromNative(OT_INPUT_MOUSE_BUTTON_NONE));
        assertEquals(KeyEventKind.RELEASE, KeyEventKind.fromNative(OT_INPUT_KEY_RELEASE));

        Event event = new Event.Key(KeyEvent.character('a'));
        String described = switch (event) {
            case Event.Key(KeyEvent k) -> "key " + k.keyName();
            case Event.Mouse m -> "mouse";
            case Event.Paste(String text) -> "paste " + text;
            case Event.Focus(boolean focused) -> "focus " + focused;
            case Event.Resize(int width, int height) -> "resize";
            case Event.Terminate t -> "terminate";
            case Event.Suspended s -> "suspended";
            case Event.Resumed r -> "resumed";
        };
        assertEquals("key a", described);
        assertEquals("a", KeyEvent.character('a').text());
        assertEquals("", KeyEvent.character('a', Modifiers.CTRL).text());

        InputItem reply = new InputItem.ReplyItem(b("\u001b[?62;c"));
        assertEquals(reply, new InputItem.ReplyItem(b("\u001b[?62;c")));
        assertTrue(reply.toString().contains("\\e[?62;c"));
    }

    // ---- TerminalReply ----

    @Test
    void recognizesCapabilityReplies() {
        for (String reply : new String[] {
            "\u001b[?1016;1;2$y", "\u001bP1+r4d73=1b5d35323b\u001b\\", "\u001bP1+R4D73\u001b\\", "\u001b_Gi=31;OK\u001b\\",
            "\u001b[?31;2u", "\u001b[?c", "\u001b]99;i=opentui-notifications:p=?;a=focus\u0007",
            "\u001b]1337;Capabilities=T3Lr\u001b\\", "\u001b[?2026;2$y", "\u001b[2;2R", "\u001b[2;3R",
            "\u001bP>|kitty(0.40.1)\u001b\\", "\u001bP0+r\u001b\\", "\u001bP1+r524742=382F382F38\u001b\\",
            "\u001bP1+r5463\u001b\\", "\u001b[?62;22c", "\u001b[?0u", "\u001b]7501;?\u001b\\",
            "\u001b]7501; ? : states=idle\u001b\\",
        }) {
            assertTrue(TerminalReply.isCapabilityResponse(b(reply)), reply);
        }
        for (String reply : new String[] {
            "\u001b[1;1R", "\u001b[12;40R", "\u001b[?2026;2$", "\u001b[?u", "\u001b[?1;2;3u", "\u001b[>41;1;0c",
            "\u001b[?xc", "\u001b]11;rgb:0000/0000/0000\u001b\\", "\u001bP>|unterminated", "\u001bP1+r4d74\u001b\\",
            "\u001bP0+r546374\u001b\\", "\u001b]99;p=?:i=opentui-notifications\u0007", "\u001b[4;600;800t", "a",
            "\u001b", "\u001b[A", "\u001b[<0;10;10M", "\u001b]7501;state=idle\u001b\\", "\u001b]75010;?\u001b\\",
        }) {
            assertFalse(TerminalReply.isCapabilityResponse(b(reply)), reply);
        }
    }

    @Test
    void cursorReportsAndColorSchemes() {
        assertTrue(TerminalReply.isCursorReport(b("\u001b[12;40R")));
        assertTrue(TerminalReply.isCursorReport(b("\u001b[1;1R")));
        for (String reply : new String[] {"\u001b[12R", "\u001b[;40R", "\u001b[12;R", "\u001b[12;40", "\u001b[?12;40R"}) {
            assertFalse(TerminalReply.isCursorReport(b(reply)), reply);
        }
        assertTrue(TerminalReply.isColorSchemeNotice(b("\u001b[?997;2n")));
        assertFalse(TerminalReply.isColorSchemeNotice(b("\u001b[?997;3n")));
        assertEquals(Optional.of(true), TerminalReply.parseColorSchemeNotice(b("\u001b[?997;2n")));
        assertEquals(Optional.of(false), TerminalReply.parseColorSchemeNotice(b("\u001b[?997;1n")));
        assertEquals(Optional.empty(), TerminalReply.parseColorSchemeNotice(b("\u001b[?997n")));
        assertTrue(TerminalReply.isDeviceAttributes(b("\u001b[?62;22c")));
        assertFalse(TerminalReply.isDeviceAttributes(b("\u001b[>1;2c")));
    }

    @Test
    void pixelResolutionNeedsTwoPositiveNumbers() {
        assertArrayEquals(new int[] {800, 480}, TerminalReply.parsePixelResolution(b("\u001b[4;480;800t")));
        assertArrayEquals(new int[] {1, Integer.MAX_VALUE},
                TerminalReply.parsePixelResolution(b("\u001b[4;2147483647;1t")));
        assertArrayEquals(new int[] {0, 0}, TerminalReply.parsePixelResolution(b("\u001b[4;0;0t")));
        assertArrayEquals(new int[] {0, 0}, TerminalReply.parsePixelResolution(b("\u001b[4;0;800t")));
        assertArrayEquals(new int[] {0, 0}, TerminalReply.parsePixelResolution(b("\u001b[4;2240852502;2147483648t")));
        assertArrayEquals(new int[] {0, 0}, TerminalReply.parsePixelResolution(b("\u001b[4;99999999999;800t")));
        for (String reply : new String[] {
            "\u001b[4;+480;+800t", "\u001b[4;480;800", "\u001b[4;480t", "\u001b[4;480;800;1t", "\u001b[4;a;bt",
            "\u001b[4;;800t", "\u001b[3;480;800t",
        }) {
            assertNull(TerminalReply.parsePixelResolution(b(reply)), reply);
        }
    }

    // ---- Terminal ----

    @Test
    void terminalQueriesWorkWithoutATty() {
        TerminalSize size = Terminal.querySize();
        assertTrue(size.width() > 0 && size.height() > 0, size.toString());
        boolean interactive = Terminal.isInteractive();
        if (!Terminal.isSupported()) {
            assertFalse(interactive);
            assertEquals(TerminalSize.DEFAULT, size);
        }
        // Gradle test workers have no terminal on standard input; opening must fail cleanly instead of hanging.
        if (Terminal.isSupported() && !interactive) {
            assertThrows(RuntimeException.class, Terminal::open);
        }
        assertTrue(SignalKind.TERM.isTermination());
        assertFalse(SignalKind.WINCH.isTermination());
        assertEquals("WINCH", SignalKind.WINCH.signalName());
    }

    @Test
    void stderrCaptureRedirectsDrainsWithoutLossAndRestores() throws Exception {
        if (!Terminal.isSupported()) {
            return;
        }
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BlockingQueue<String> lines = new LinkedBlockingQueue<>();
        AtomicBoolean first = new AtomicBoolean(true);

        StderrCapture capture = StderrCapture.start(line -> {
            if (first.compareAndSet(true, false)) {
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
            lines.add(line);
        });
        String kept;
        // Write straight to OS fd 2 (FileDescriptor.err), because Maven Surefire replaces System.err with its own stream.
        FileOutputStream rawStderr = new FileOutputStream(FileDescriptor.err);
        try {
            // Concurrent second capture is rejected.
            assertThrows(IllegalStateException.class, () -> StderrCapture.start(s -> {}));

            rawStderr.write("capture-first\n".getBytes(StandardCharsets.UTF_8));
            rawStderr.flush();
            assertTrue(entered.await(5, TimeUnit.SECONDS), "reader saw the first line");

            // Written while reader is busy; stop() must drain it into kept bytes without invoking onLine.
            rawStderr.write("capture-second\r\n".getBytes(StandardCharsets.UTF_8));
            rawStderr.flush();
            kept = new String(capture.stop(), StandardCharsets.UTF_8);
            // stop() is idempotent.
            assertEquals(0, capture.stop().length);
        } finally {
            release.countDown();
            capture.close();
        }
        assertTrue(kept.contains("capture-first"), kept);
        assertTrue(kept.contains("capture-second"), kept);
        assertEquals("capture-first", lines.poll(5, TimeUnit.SECONDS));
        assertNull(lines.poll(100, TimeUnit.MILLISECONDS));

        // After restoration, a subsequent capture starts and captures normally.
        BlockingQueue<String> secondLines = new LinkedBlockingQueue<>();
        try (StderrCapture again = StderrCapture.start(secondLines::add)) {
            rawStderr.write("after-restore\n".getBytes(StandardCharsets.UTF_8));
            rawStderr.flush();
            assertEquals("after-restore", secondLines.poll(5, TimeUnit.SECONDS));
            assertTrue(new String(again.stop(), StandardCharsets.UTF_8).contains("after-restore"));
        }
    }
}
