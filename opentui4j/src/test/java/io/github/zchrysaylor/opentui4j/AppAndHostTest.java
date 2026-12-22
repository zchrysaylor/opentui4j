package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Tick;
import io.github.zchrysaylor.opentui4j.app.TimerId;
import io.github.zchrysaylor.opentui4j.host.HostOptions;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.Expectations;
import io.github.zchrysaylor.opentui4j.input.InputItem;
import io.github.zchrysaylor.opentui4j.input.InputParser;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.input.TerminalReply;
import io.github.zchrysaylor.opentui4j.layout.Display;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.ClipboardOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.KittyKeyboard;
import io.github.zchrysaylor.opentui4j.nativeapi.MeasureCallback;
import io.github.zchrysaylor.opentui4j.nativeapi.MouseTracking;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.renderable.FrameBufferRenderable;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextareaRenderable;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AppAndHostTest {

    // ---- input parser --------------------------------------------------------------------------------------------

    @Nested
    class Parser {
        private static final long MS = 1_000_000L;

        private InputParser parser;

        @BeforeEach
        void openParser() {
            parser = InputParser.standalone();
        }

        @AfterEach
        void closeParser() {
            parser.close();
        }

        private List<InputItem> feed(String input, long nowNs) {
            List<InputItem> out = new ArrayList<>();
            parser.feed(input.getBytes(StandardCharsets.UTF_8), nowNs, out);
            return out;
        }

        private static Event event(InputItem item) {
            return assertInstanceOf(InputItem.EventItem.class, item).event();
        }

        private static KeyEvent key(InputItem item) {
            return assertInstanceOf(Event.Key.class, event(item), "not a key").key();
        }

        private static MouseEvent mouse(InputItem item) {
            return assertInstanceOf(Event.Mouse.class, event(item), "not a mouse event").mouse();
        }

        @Test
        void plainCharactersAndArrowKeys() {
            List<InputItem> out = feed("aB\u001b[A\u001b[D\u001bOB", 1);
            assertEquals(5, out.size(), out.toString());
            assertEquals(new KeyCode.Char('a'), key(out.get(0)).code());
            assertEquals("a", key(out.get(0)).text());
            assertEquals(new KeyCode.Char('B'), key(out.get(1)).code());
            assertEquals(KeyCode.Special.UP, key(out.get(2)).code());
            assertEquals(KeyCode.Special.LEFT, key(out.get(3)).code());
            assertEquals(KeyCode.Special.DOWN, key(out.get(4)).code());
            assertEquals(0, parser.deadlineNs());
        }

        @Test
        void controlKeysTabEnterAndModifiedArrows() {
            List<InputItem> out = feed("\u0003\t\u001b[Z\r\u007f\u001b[1;5C", 1);
            assertEquals(6, out.size(), out.toString());
            KeyEvent ctrlC = key(out.get(0));
            assertTrue(ctrlC.matches("ctrl+c"), ctrlC.toString());
            assertEquals("", ctrlC.text());
            assertEquals(KeyCode.Special.TAB, key(out.get(1)).code());
            assertEquals(KeyCode.Special.BACK_TAB, key(out.get(2)).code());
            assertTrue(key(out.get(2)).matches("shift+tab"));
            assertEquals(KeyCode.Special.ENTER, key(out.get(3)).code());
            assertEquals(KeyCode.Special.BACKSPACE, key(out.get(4)).code());
            KeyEvent ctrlRight = key(out.get(5));
            assertEquals(KeyCode.Special.RIGHT, ctrlRight.code());
            assertTrue(ctrlRight.modifiers().hasCtrl());
        }

        @Test
        void kittyKeyboardSequences() {
            List<InputItem> out = new ArrayList<>();
            parser.setExpectations(Expectations.KITTY_KEYBOARD, 1, out);
            // 'a' with Ctrl, Escape, a release of 'x' with event types, and F5 as Kitty reports it.
            out.addAll(feed("\u001b[97;5u\u001b[27u\u001b[120;1:3u\u001b[15~", 2));
            assertEquals(4, out.size(), out.toString());
            KeyEvent ctrlA = key(out.get(0));
            assertTrue(ctrlA.matches("ctrl+a"), ctrlA.toString());
            assertTrue(ctrlA.kitty());
            assertEquals(KeyCode.Special.ESCAPE, key(out.get(1)).code());
            KeyEvent release = key(out.get(2));
            assertEquals(new KeyCode.Char('x'), release.code());
            assertEquals(KeyEventKind.RELEASE, release.kind());
            assertEquals(new KeyCode.Function(5), key(out.get(3)).code());
        }

        @Test
        void sgrMousePressReleaseMotionAndScroll() {
            List<InputItem> out = feed(
                    "\u001b[<0;10;5M\u001b[<0;10;5m\u001b[<32;12;6M\u001b[<64;3;4M\u001b[<65;3;4M\u001b[<2;1;1M",
                    1);
            assertEquals(6, out.size(), out.toString());
            MouseEvent down = mouse(out.get(0));
            assertEquals(MouseEventKind.DOWN, down.kind());
            assertEquals(MouseButton.LEFT, down.button());
            assertEquals(9, down.x());
            assertEquals(4, down.y());
            MouseEvent up = mouse(out.get(1));
            assertEquals(MouseEventKind.UP, up.kind());
            assertEquals(MouseButton.LEFT, up.button());
            MouseEvent drag = mouse(out.get(2));
            assertEquals(MouseEventKind.DRAG, drag.kind());
            assertEquals(11, drag.x());
            assertEquals(5, drag.y());
            assertEquals(MouseEventKind.SCROLL_UP, mouse(out.get(3)).kind());
            assertEquals(-1, mouse(out.get(3)).scrollDeltaY());
            assertEquals(MouseEventKind.SCROLL_DOWN, mouse(out.get(4)).kind());
            assertEquals(MouseButton.NONE, mouse(out.get(4)).button());
            MouseEvent right = mouse(out.get(5));
            assertEquals(MouseButton.RIGHT, right.button());
            assertEquals(0, right.x());
        }

        @Test
        void bracketedPasteAcrossFragments() {
            List<InputItem> out = new ArrayList<>(feed("\u001b[200~hello ", 1));
            assertTrue(out.isEmpty(), out.toString());
            out.addAll(feed("wörld\n\u001b[A", 2));
            out.addAll(feed("\u001b[201~x", 3));
            assertEquals(2, out.size(), out.toString());
            assertEquals(new InputItem.EventItem(new Event.Paste("hello wörld\n\u001b[A")), out.get(0));
            assertEquals(new KeyCode.Char('x'), key(out.get(1)).code());
        }

        @Test
        void largePasteIsReassembled() {
            String body = "0123456789".repeat(5000);
            List<InputItem> out = feed("\u001b[200~" + body + "\u001b[201~", 1);
            assertEquals(List.of(new InputItem.EventItem(new Event.Paste(body))), out);
        }

        @Test
        void focusInAndOut() {
            List<InputItem> out = feed("\u001b[I\u001b[O", 1);
            assertEquals(List.of(new InputItem.EventItem(new Event.Focus(true)),
                    new InputItem.EventItem(new Event.Focus(false))), out);
        }

        @Test
        void loneEscapeWaitsForItsTimeout() {
            long start = 1_000 * MS;
            List<InputItem> out = feed("\u001b", start);
            assertTrue(out.isEmpty(), out.toString());
            long deadline = parser.deadlineNs();
            assertTrue(deadline > start, "a lone Escape waits: " + deadline);
            assertEquals(start + InputParser.ESCAPE_TIMEOUT_NS, deadline);
            parser.expire(start + 1, out);
            assertTrue(out.isEmpty(), "not due yet");
            parser.expire(deadline, out);
            assertEquals(1, out.size(), out.toString());
            assertEquals(KeyCode.Special.ESCAPE, key(out.get(0)).code());
            assertEquals(0, parser.deadlineNs());
        }

        @Test
        void escapeFollowedQuicklyIsAltKey() {
            List<InputItem> out = feed("\u001b", MS);
            out.addAll(feed("x", 2 * MS));
            assertEquals(1, out.size(), out.toString());
            KeyEvent altX = key(out.get(0));
            assertTrue(altX.matches("alt+x"), altX.toString());
        }

        @Test
        void repliesAreReported() {
            List<InputItem> out = new ArrayList<>();
            parser.setExpectations(Expectations.REPLIES, 1, out);
            out.addAll(feed("\u001b[?62;22c", 2));
            assertEquals(1, out.size(), out.toString());
            InputItem.ReplyItem reply = assertInstanceOf(InputItem.ReplyItem.class, out.get(0));
            assertTrue(TerminalReply.isDeviceAttributes(reply.bytes()));
            assertTrue(TerminalReply.isCapabilityResponse(reply.bytes()));
        }

        @Test
        void bomIsDroppedFromPaste() {
            assertEquals("hi", InputParser.decodePaste(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 'h', 'i'}));
        }
    }

    // ---- options ------------------------------------------------------------------------------------------------

    @Test
    void hostAndAppOptionDefaults() {
        HostOptions host = HostOptions.DEFAULT;
        assertTrue(host.terminal().alternateScreen());
        assertEquals(MouseTracking.BUTTONS, host.terminal().mouse());
        assertEquals(KittyKeyboard.DISAMBIGUATE.or(KittyKeyboard.ALTERNATE_KEYS), host.terminal().kittyKeyboard());
        assertEquals(Duration.ofMillis(250), host.capabilityWindow());
        assertEquals(Duration.ofSeconds(1), host.closeTimeout());
        assertTrue(host.forwardedEnvNames().containsAll(List.of("TERM", "COLORTERM", "TMUX", "STY", "ZELLIJ")));
        assertEquals(Duration.ofSeconds(2), host.withCloseTimeout(Duration.ofSeconds(2)).closeTimeout());

        AppOptions app = AppOptions.DEFAULT;
        assertEquals(60, app.maxFps());
        assertTrue(app.exitOnCtrlC() && app.focusOnClick() && app.copyOnSelect());
        assertFalse(app.tabFocus(), "Core leaves Tab to the app");
        assertEquals(Theme.core(), app.theme());
        assertEquals("x", app.withTitle("x").title());
        assertTrue(app.withTabFocus(true).tabFocus());
        AppOptions themed = AppOptions.themed();
        assertTrue(themed.tabFocus());
        assertEquals(Theme.dark(), themed.theme());
        assertThrows(IllegalArgumentException.class, () -> app.withMaxFps(0));
    }

    // ---- layout and rendering ---------------------------------------------------------------------------------------

    @Test
    void textRendersAtTheTopLeft() {
        try (TestApp test = TestApp.create(20, 3)) {
            test.root().add(new TextRenderable(test.app(), "hello world"));
            assertEquals("hello world\n\n", test.screenText());
        }
    }

    @Test
    void rowAndColumnLayoutWithPaddingAndGap() {
        try (TestApp test = TestApp.create(20, 6)) {
            App app = test.app();
            BoxRenderable row = new BoxRenderable(app).row().gap(2).padding(1);
            row.add(new TextRenderable(app, "ab"), new TextRenderable(app, "cd"));
            BoxRenderable column = new BoxRenderable(app).column().padding(0, 1);
            column.add(new TextRenderable(app, "x"), new TextRenderable(app, "y"));
            test.root().add(row, column);
            String[] lines = test.screenText().split("\n", -1);
            assertEquals("", lines[0]);
            assertEquals(" ab  cd", lines[1]);
            assertEquals("", lines[2]);
            assertEquals(" x", lines[3]);
            assertEquals(" y", lines[4]);
        }
    }

    @Test
    void bordersAndTitles() {
        try (TestApp test = TestApp.create(12, 4)) {
            App app = test.app();
            BoxRenderable box = new BoxRenderable(app).width(10).height(3).border(BorderStyle.SINGLE).title("Hi");
            box.add(new TextRenderable(app, "in"));
            test.root().add(box);
            String[] lines = test.screenText().split("\n", -1);
            assertEquals("┌─Hi─────┐", lines[0]);
            assertEquals("│in      │", lines[1]);
            assertEquals("└────────┘", lines[2]);
            Rect bounds = box.bounds();
            assertEquals(10, bounds.intWidth());
            assertEquals(3, bounds.intHeight());
        }
    }

    @Test
    void spansAndTextUpdates() {
        try (TestApp test = TestApp.create(20, 2)) {
            TextRenderable text = new TextRenderable(test.app(), List.of(Span.plain("one "), Span.of("two", Color.RED)));
            test.root().add(text);
            assertEquals("one two", test.render().row(0).stripTrailing());
            assertEquals("one two", text.content());
            assertEquals(Color.RED, test.render().cell(4, 0).fg());
            text.text("changed");
            assertEquals("changed", test.render().row(0).stripTrailing());
            assertEquals(7, text.textInfo().widthMax());
        }
    }

    @Test
    void hiddenWidgetsLeaveLayoutAndComeBack() {
        try (TestApp test = TestApp.create(10, 3)) {
            App app = test.app();
            TextRenderable first = new TextRenderable(app, "first");
            TextRenderable second = new TextRenderable(app, "second");
            test.root().add(first, second);
            first.visible(false);
            assertEquals("second", test.render().row(0).stripTrailing());
            first.visible(true);
            assertEquals("first", test.render().row(0).stripTrailing());
            assertEquals("second", test.render().row(1).stripTrailing());
        }
    }

    @Test
    void resizeReflowsAndNotifies() {
        try (TestApp test = TestApp.create(10, 2)) {
            AtomicInteger seen = new AtomicInteger();
            test.app().onResize((cx, w, h) -> seen.set(w * 100 + h));
            test.root().add(new TextRenderable(test.app(), "abc"));
            test.render();
            test.resize(30, 5);
            assertEquals(3005, seen.get());
            Capture capture = test.render();
            assertEquals(30, capture.width());
            assertEquals(5, capture.height());
        }
    }

    // ---- focus ------------------------------------------------------------------------------------------------------

    private static BoxRenderable focusBox(App app, String label) {
        BoxRenderable box = new BoxRenderable(app).height(1).focusable(true).id(label);
        box.add(new TextRenderable(app, label));
        return box;
    }

    @Test
    void tabAndShiftTabCycleFocus() {
        try (TestApp test = TestApp.create(10, 5, AppOptions.themed())) {
            App app = test.app();
            BoxRenderable a = focusBox(app, "a");
            BoxRenderable b = focusBox(app, "b");
            BoxRenderable hidden = focusBox(app, "h").visible(false);
            BoxRenderable c = focusBox(app, "c");
            test.root().add(a, b, hidden, c);
            List<String> events = new ArrayList<>();
            for (BoxRenderable box : List.of(a, b, c)) {
                box.onFocus((cx, focused) -> events.add(box.id() + (focused ? "+" : "-")));
            }
            test.pressKey("tab");
            assertSame(a, app.focused());
            test.pressKey("tab");
            assertSame(b, app.focused());
            test.pressKey("tab");
            assertSame(c, app.focused(), "hidden widgets are skipped");
            test.pressKey("tab");
            assertSame(a, app.focused(), "focus wraps");
            test.pressKey("shift+tab");
            assertSame(c, app.focused());
            assertEquals(List.of("a+", "a-", "b+", "b-", "c+", "c-", "a+", "a-", "c+"), events);
            assertTrue(c.isFocused());
        }
    }

    @Test
    void clickFocusesTheNearestFocusableAncestor() {
        try (TestApp test = TestApp.create(10, 4)) {
            App app = test.app();
            BoxRenderable first = focusBox(app, "one");
            BoxRenderable second = new BoxRenderable(app).height(2).focusable(true);
            TextRenderable label = new TextRenderable(app, "two");
            second.add(label);
            test.root().add(first, second);
            test.render();
            assertSame(label, app.renderableAt(0, 1));
            test.click(0, 1);
            assertSame(second, app.focused());
            test.click(1, 0);
            assertSame(first, app.focused());
        }
    }

    @Test
    void focusOnClickCanBeTurnedOff() {
        try (TestApp test = TestApp.create(10, 2, AppOptions.DEFAULT.withFocusOnClick(false))) {
            BoxRenderable box = focusBox(test.app(), "x");
            test.root().add(box);
            test.click(0, 0);
            assertNull(test.app().focused());
        }
    }

    @Test
    void hidingTheFocusedWidgetBlursIt() {
        try (TestApp test = TestApp.create(10, 2)) {
            BoxRenderable box = focusBox(test.app(), "x");
            test.root().add(box);
            box.focus();
            assertTrue(box.isFocused());
            box.visible(false);
            assertNull(test.app().focused());
            assertFalse(box.isVisible());
        }
    }

    @Test
    void removingAndDestroyingClearFocus() {
        try (TestApp test = TestApp.create(10, 2)) {
            BoxRenderable parent = new BoxRenderable(test.app());
            BoxRenderable box = focusBox(test.app(), "x");
            parent.add(box);
            test.root().add(parent);
            box.focus();
            test.root().remove(parent);
            assertNull(test.app().focused());
            assertFalse(box.isAttached());
            test.root().add(parent);
            assertTrue(box.isAttached());
            box.focus();
            box.destroy();
            assertTrue(box.isDestroyed());
            assertNull(test.app().focused());
            assertTrue(parent.children().isEmpty());
        }
    }

    // ---- key dispatch -----------------------------------------------------------------------------------------------

    @Test
    void keysBubbleFromTheFocusedWidgetAndStop() {
        try (TestApp test = TestApp.create(10, 2)) {
            App app = test.app();
            BoxRenderable outer = new BoxRenderable(app);
            BoxRenderable inner = focusBox(app, "in");
            outer.add(inner);
            test.root().add(outer);
            List<String> order = new ArrayList<>();
            app.onKeyCapture((cx, key) -> order.add("capture"));
            inner.onKey((cx, key) -> order.add("inner"));
            outer.onKey((cx, key) -> {
                order.add("outer");
                if (key.matches("s")) {
                    cx.stopPropagation();
                }
            });
            test.root().onKey((cx, key) -> order.add("root"));
            app.onKey((cx, key) -> order.add("app"));
            inner.focus();
            test.pressKey("x");
            assertEquals(List.of("capture", "inner", "outer", "root", "app"), order);
            order.clear();
            test.pressKey("s");
            assertEquals(List.of("capture", "inner", "outer"), order);
        }
    }

    @Test
    void prependListenersRunFirstAndCanSwallowKeys() {
        try (TestApp test = TestApp.create(10, 3, AppOptions.defaults().withTabFocus(true))) {
            App app = test.app();
            BoxRenderable a = focusBox(app, "a");
            BoxRenderable b = focusBox(app, "b");
            test.root().add(a, b);
            a.focus();
            List<String> order = new ArrayList<>();
            app.onKeyPrepend((cx, key) -> order.add("first"));
            HandlerId trap = app.onKeyPrepend((cx, key) -> {
                order.add("dialog");
                if (key.matches("tab") || key.matches("escape")) {
                    cx.stopPropagation();
                }
            });
            a.onKey((cx, key) -> order.add("widget"));
            test.pressKey("tab");
            assertEquals(List.of("dialog"), order, "the newest prepend listener runs first and swallows Tab");
            assertSame(a, app.focused());
            order.clear();
            test.pressKey("q");
            assertEquals(List.of("dialog", "first", "widget"), order);
            assertTrue(app.removeHandler(trap));
            test.pressKey("tab");
            assertSame(b, app.focused());
        }
    }

    @Test
    void ctrlCQuitsUnlessPrevented() {
        try (TestApp test = TestApp.create(10, 2)) {
            HandlerId guard = test.app().onKey((cx, key) -> cx.preventDefault());
            test.pressKey("ctrl+c");
            assertFalse(test.app().isQuitting());
            test.app().removeHandler(guard);
            test.pressKey("ctrl+c");
            assertTrue(test.app().isQuitting());
        }
        try (TestApp test = TestApp.create(10, 2, AppOptions.DEFAULT.withExitOnCtrlC(false))) {
            test.pressKey("ctrl+c");
            assertFalse(test.app().isQuitting());
        }
    }

    /** A renderable with built-in key and paste behavior, as a subclass writes it. */
    static final class Counter extends BoxRenderable {
        int count;
        String pasted = "";
        boolean focusedNow;

        Counter(App app) {
            super(app);
            focusable(true);
            height(1);
        }

        @Override
        protected boolean handleKey(io.github.zchrysaylor.opentui4j.app.Cx cx, KeyEvent key) {
            if (key.matches("+")) {
                count++;
                return true;
            }
            return false;
        }

        @Override
        protected boolean handlePaste(io.github.zchrysaylor.opentui4j.app.Cx cx, String text) {
            pasted += text;
            return true;
        }

        @Override
        protected void handleFocusChange(io.github.zchrysaylor.opentui4j.app.Cx cx, boolean focused) {
            focusedNow = focused;
        }
    }

    @Test
    void builtInBehaviorHandlesKeysUnlessPrevented() {
        try (TestApp test = TestApp.create(10, 2)) {
            Counter counter = new Counter(test.app());
            test.root().add(counter);
            List<String> app = new ArrayList<>();
            test.app().onKey((cx, key) -> app.add(key.keyName()));
            counter.focus();
            assertTrue(counter.focusedNow);
            test.type("+");
            assertEquals(1, counter.count);
            assertTrue(app.isEmpty(), "handled keys stop");
            counter.onKey((cx, key) -> cx.preventDefault());
            test.type("+");
            assertEquals(1, counter.count, "preventDefault skips built-in behavior");
            assertEquals(List.of("+"), app);
            test.paste("clip");
            assertEquals("clip", counter.pasted);
            counter.blur();
            assertFalse(counter.focusedNow);
        }
    }

    @Test
    void pasteBubblesToAppHandlers() {
        try (TestApp test = TestApp.create(10, 2)) {
            List<String> pastes = new ArrayList<>();
            test.app().onPaste((cx, text) -> pastes.add(text));
            test.paste("abc");
            assertEquals(List.of("abc"), pastes);
        }
    }

    // ---- mouse dispatch ---------------------------------------------------------------------------------------------

    @Test
    void mouseEventsBubbleHoverAndCapture() {
        try (TestApp test = TestApp.create(20, 4)) {
            App app = test.app();
            BoxRenderable left = new BoxRenderable(app).width(10).height(2);
            TextRenderable label = new TextRenderable(app, "label");
            left.add(label);
            BoxRenderable right = new BoxRenderable(app).width(10).height(2);
            BoxRenderable row = new BoxRenderable(app).row();
            row.add(left, right);
            test.root().add(row);
            List<String> events = new ArrayList<>();
            label.onMouse((cx, event) -> events.add("label:" + event.kind()));
            left.onMouse((cx, event) -> events.add("left:" + event.kind()));
            right.onMouse((cx, event) -> events.add("right:" + event.kind()));
            left.onHover((cx, hovered) -> events.add("hover-left:" + hovered));
            right.onHover((cx, hovered) -> events.add("hover-right:" + hovered));
            test.mouseMove(1, 0);
            assertEquals(List.of("hover-left:true", "label:MOVE", "left:MOVE"), events);
            events.clear();
            test.mouseDown(1, 0);
            test.mouseDrag(12, 0);
            test.mouseUp(12, 0);
            assertEquals(List.of("label:DOWN", "left:DOWN", "hover-left:false", "hover-right:true",
                    "label:DRAG", "left:DRAG", "label:UP", "left:UP",
                    "label:DRAG_END", "left:DRAG_END", "right:DROP"), events,
                    "a drag stays with the pressed renderable and emits DRAG_END / DROP on release");
            assertNull(app.mouseCapture());
            events.clear();
            label.onMouse((cx, event) -> cx.stopPropagation());
            test.click(0, 0);
            assertEquals(List.of("hover-right:false", "hover-left:true", "label:DOWN", "label:UP"), events);
        }
    }

    @Test
    void scrollGoesToTheWidgetUnderThePointer() {
        try (TestApp test = TestApp.create(10, 3)) {
            BoxRenderable box = new BoxRenderable(test.app()).height(2);
            box.add(new TextRenderable(test.app(), "scroll me"));
            test.root().add(box);
            AtomicInteger delta = new AtomicInteger();
            box.onMouse((cx, event) -> delta.addAndGet(event.scrollDeltaY()));
            test.scroll(1, 0, 3);
            test.scroll(1, 1, -1);
            assertEquals(2, delta.get());
        }
    }

    // ---- timers, ticks, proxy -----------------------------------------------------------------------------------------

    @Test
    void timersFireAsTheManualClockAdvances() {
        try (TestApp test = TestApp.create(10, 2)) {
            App app = test.app();
            List<String> fired = new ArrayList<>();
            app.setTimeout(Duration.ofMillis(100), cx -> fired.add("timeout@" + app.nowNs() / 1_000_000));
            TimerId interval = app.setInterval(Duration.ofMillis(30), cx -> fired.add("tick"));
            TimerId cancelled = app.setTimeout(Duration.ofMillis(10), cx -> fired.add("never"));
            assertTrue(app.cancelTimer(cancelled));
            test.advanceTime(Duration.ofMillis(29));
            assertTrue(fired.isEmpty());
            test.advanceTime(Duration.ofMillis(71));
            assertEquals(List.of("tick", "tick", "tick", "timeout@100"), fired);
            app.cancelTimer(interval);
            test.advanceTime(Duration.ofSeconds(1));
            assertEquals(4, fired.size());
        }
    }

    @Test
    void timerCallbacksCanChangeWidgets() {
        try (TestApp test = TestApp.create(10, 2)) {
            TextRenderable text = new TextRenderable(test.app(), "before");
            test.root().add(text);
            test.render();
            test.app().setTimeout(Duration.ofMillis(5), cx -> {
                text.text("after");
                cx.requestRender();
            });
            test.advanceTime(Duration.ofMillis(5));
            assertTrue(test.app().needsRender());
            assertEquals("after", test.render().row(0).stripTrailing());
        }
    }

    @Test
    void ticksRunBeforeFrames() {
        try (TestApp test = TestApp.create(10, 2)) {
            List<Tick> ticks = new ArrayList<>();
            HandlerId id = test.app().onTick((cx, tick) -> ticks.add(tick));
            test.render();
            test.advanceTime(Duration.ofMillis(16));
            test.render();
            assertEquals(2, ticks.size());
            assertEquals(1, ticks.get(0).frame());
            assertEquals(16.0, ticks.get(1).deltaMs(), 0.001);
            assertEquals(16.0, ticks.get(1).elapsedMs(), 0.001);
            assertTrue(test.app().needsRender(), "ticking apps paint continuously");
            test.app().removeHandler(id);
            test.render();
            assertEquals(2, ticks.size());
        }
    }

    @Test
    void proxyPostsFromAnotherThread() throws Exception {
        try (TestApp test = TestApp.create(20, 2)) {
            TextRenderable status = new TextRenderable(test.app(), "waiting");
            test.root().add(status);
            Thread worker = Thread.ofPlatform().start(() -> {
                test.app().proxy().post(() -> status.text("loaded"));
                test.app().proxy().post(cx -> cx.requestRender());
            });
            worker.join(5_000);
            test.runPending();
            assertEquals("loaded", test.render().row(0).stripTrailing());
        }
    }

    @Test
    void headlessRunLoopEndsWhenAProxyTaskQuits() throws Exception {
        App app = App.headless(20, 2);
        TextRenderable text = new TextRenderable(app, "running");
        app.root().add(text);
        CountDownLatch painted = new CountDownLatch(1);
        AtomicInteger frames = new AtomicInteger();
        app.onTick((cx, tick) -> {
            frames.incrementAndGet();
            painted.countDown();
        });
        Thread driver = Thread.ofPlatform().start(() -> {
            try {
                painted.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            app.proxy().post(cx -> cx.quit());
        });
        app.run();
        driver.join(5_000);
        assertTrue(frames.get() >= 1);
        assertTrue(app.isClosed());
        assertFalse(app.proxy().post(() -> { }), "posts after close are dropped");
    }

    // ---- custom painting ----------------------------------------------------------------------------------------------

    @Test
    void customWidgetPaintsInLocalCoordinates() {
        try (TestApp test = TestApp.create(12, 4)) {
            App app = test.app();
            List<String> sizes = new ArrayList<>();
            CustomRenderable custom = new CustomRenderable(app, painter -> {
                sizes.add(painter.width() + "x" + painter.height());
                painter.clear(Color.BLUE);
                painter.drawText("hey", 1, 1, Color.WHITE);
                painter.fillRect(0, 0, 1, 1, Color.RED);
            }).width(5).height(3).margin(io.github.zchrysaylor.opentui4j.layout.Edge.LEFT, 2);
            test.root().add(custom);
            Capture capture = test.render();
            assertEquals(List.of("5x3"), sizes);
            assertEquals("   hey", capture.row(1).stripTrailing());
            assertEquals(Color.BLUE, capture.cell(3, 0).bg());
            assertEquals(Color.RED, capture.cell(2, 0).bg());
            assertEquals(Color.WHITE, capture.cell(3, 1).fg());
            assertSame(custom, app.renderableAt(4, 2));
        }
    }

    @Test
    void customWidgetCanMeasureItself() {
        try (TestApp test = TestApp.create(20, 3)) {
            CustomRenderable custom = new CustomRenderable(test.app(), painter -> painter.drawText("#".repeat(painter.width()), 0, 0,
                    Color.WHITE)).onMeasure((w, wm, h, hm) -> new MeasureCallback.Size(4, 1))
                    .alignSelf(io.github.zchrysaylor.opentui4j.layout.Align.START);
            test.root().add(custom);
            assertEquals("####", test.render().row(0).stripTrailing());
        }
    }

    @Test
    void frameBufferShowsItsCells() {
        try (TestApp test = TestApp.create(10, 3)) {
            FrameBufferRenderable buffer = new FrameBufferRenderable(test.app(), 6, 2);
            buffer.clear(Color.BLACK).drawText("fb", 1, 0, Color.GREEN, Color.BLACK, null).setCell(5, 1, '*',
                    Color.YELLOW, Color.BLACK);
            test.root().add(buffer);
            Capture capture = test.render();
            assertEquals(" fb", capture.row(0).stripTrailing());
            assertEquals("     *", capture.row(1).stripTrailing());
            assertEquals(Color.GREEN, capture.cell(1, 0).fg());
            assertEquals(6, buffer.buffer().width());
            buffer.resize(8, 2);
            test.render();
            assertEquals(8, buffer.bufferWidth());
        }
    }

    @Test
    void filtersTransformPresentedColors() {
        try (TestApp test = TestApp.create(4, 1)) {
            test.root().add(new BoxRenderable(test.app()).width(4).height(1).bg(Color.rgb(200, 0, 0)));
            Color before = test.render().cell(0, 0).bg();
            ColorMatrix grayscale = ColorMatrix.grayscale();
            test.app().addFilter(grayscale);
            Color after = test.render().cell(0, 0).bg();
            assertEquals(after.r(), after.g(), "grayscale makes channels equal: " + after);
            assertTrue(test.app().removeFilter(grayscale));
            assertEquals(before, test.render().cell(0, 0).bg());
        }
    }

    // ---- lifecycle ----------------------------------------------------------------------------------------------------

    @Test
    void closeIsIdempotentAndDestroysWidgets() {
        TestApp test = TestApp.create(10, 2);
        BoxRenderable orphan = new BoxRenderable(test.app());
        TextRenderable attached = new TextRenderable(test.app(), "x");
        test.root().add(attached);
        test.render();
        test.close();
        test.close();
        assertTrue(test.app().isClosed());
        assertTrue(orphan.isDestroyed());
        assertTrue(attached.isDestroyed());
        assertThrows(IllegalStateException.class, () -> new BoxRenderable(test.app()));
    }

    @Test
    void widgetsRejectCycles() {
        try (TestApp test = TestApp.create(10, 2)) {
            BoxRenderable parent = new BoxRenderable(test.app());
            BoxRenderable child = new BoxRenderable(test.app());
            parent.add(child);
            assertThrows(IllegalArgumentException.class, () -> child.add(parent));
            assertThrows(IllegalArgumentException.class, () -> parent.add(parent));
            BoxRenderable other = new BoxRenderable(test.app());
            other.add(child);
            assertSame(other, child.parent());
            assertTrue(parent.children().isEmpty());
            Renderable<?> again = parent.insert(0, child);
            assertSame(parent, again);
            assertEquals(List.of(child), parent.children());
        }
    }

    // ---- lightTheme & OSC color replies -------------------------------------------------------------------------------

    @Test
    void parsesOsc10AndOsc11ThemeColorReplies() {
        assertEquals(Optional.of(Color.rgb(255, 128, 0)),
                TerminalReply.parseBackgroundColor("\u001b]11;rgb:ffff/8080/0000\u001b\\".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.of(Color.rgb(255, 128, 0)),
                TerminalReply.parseForegroundColor("\u001b]10;rgb:f/80/000\u0007".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.of(Color.hex(0x1a2b3c)),
                TerminalReply.parseBackgroundColor("\u001b]11;#1A2b3c\u0007".getBytes(StandardCharsets.US_ASCII)));
        for (String invalid : List.of(
                "\u001b]11;rgb:ffff/ffff\u0007",
                "\u001b]11;rgb:fffff/0/0\u0007",
                "\u001b]11;rgb:1/2/3/4\u0007",
                "\u001b]12;rgb:0/0/0\u0007",
                "\u001b]11;#12345\u0007",
                "\u001b]11;rgb:0/0/0")) {
            assertEquals(Optional.empty(),
                    TerminalReply.parseBackgroundColor(invalid.getBytes(StandardCharsets.US_ASCII)), invalid);
        }
    }

    @Test
    void lightThemeSwitchesOnThemeModeWithoutClobberingManualTheme() {
        Theme dark = Theme.dark();
        Theme light = Theme.light();
        try (TestApp test = TestApp.create(10, 2, AppOptions.DEFAULT.withTheme(dark).withLightTheme(light))) {
            App app = test.app();
            assertSame(dark, app.theme());
            assertTrue(app.detectedThemeMode().isEmpty());
            assertEquals(dark.background(), test.render().cell(0, 0).bg());

            app.applyThemeMode(ThemeMode.LIGHT);
            assertSame(light, app.theme());
            assertEquals(Optional.of(ThemeMode.LIGHT), app.detectedThemeMode());
            assertEquals(light.background(), test.render().cell(0, 0).bg());

            app.applyThemeMode(ThemeMode.DARK);
            assertSame(dark, app.theme());
            assertEquals(Optional.of(ThemeMode.DARK), app.detectedThemeMode());

            // An explicit setTheme() is preserved when a later terminal notice arrives.
            Theme custom = dark.withBackground(Color.BLUE);
            app.setTheme(custom);
            app.applyThemeMode(ThemeMode.LIGHT);
            assertSame(custom, app.theme());
        }

        // Without lightTheme configured, applyThemeMode records detection but keeps theme().
        try (TestApp test = TestApp.create(10, 2, AppOptions.DEFAULT.withTheme(dark).withLightTheme(null))) {
            test.app().applyThemeMode(ThemeMode.LIGHT);
            assertSame(dark, test.app().theme());
            assertEquals(Optional.of(ThemeMode.LIGHT), test.app().detectedThemeMode());
        }
    }

    // ---- mouse selection & copyOnSelect -------------------------------------------------------------------------------

    @Test
    void copyOnSelectCopiesDraggedTextAndRespectsOptionAndPreventDefault() {
        // Default copyOnSelect = true: drag selects and copies.
        try (TestApp test = TestApp.create(20, 3)) {
            TextRenderable text = new TextRenderable(test.app(), "hello world");
            test.root().add(text);
            List<String> events = new ArrayList<>();
            test.app().onSelection((cx, s) -> events.add(s));

            // Plain single click selects nothing and copies nothing.
            test.click(1, 0);
            assertNull(test.selectedText());
            assertNull(test.lastCopiedText());
            assertTrue(events.isEmpty());

            // Dragging across "hello" (cells 0..4 inclusive) selects it, emits onSelection, and copies it.
            test.mouseDown(0, 0);
            test.mouseDrag(4, 0);
            test.mouseUp(4, 0);
            assertEquals("hello", test.selectedText());
            assertEquals("hello", test.lastCopiedText());
            assertEquals(List.of("hello"), events);

            test.app().clearSelection();
            assertNull(test.selectedText());

            // Double-click selects and copies a word.
            test.doubleClick(7, 0);
            assertEquals("world", test.selectedText());
            assertEquals("world", test.lastCopiedText());
        }

        // copyOnSelect = false: still selects and notifies, but does not copy.
        try (TestApp test = TestApp.create(20, 3, AppOptions.DEFAULT.withCopyOnSelect(false))) {
            test.root().add(new TextRenderable(test.app(), "hello world"));
            List<String> events = new ArrayList<>();
            test.app().onSelection((cx, s) -> events.add(s));
            test.mouseDown(0, 0);
            test.mouseDrag(4, 0);
            test.mouseUp(4, 0);
            assertEquals("hello", test.selectedText());
            assertEquals(List.of("hello"), events);
            assertNull(test.lastCopiedText());
        }

        // preventDefault() inside onSelection suppresses copying.
        try (TestApp test = TestApp.create(20, 3)) {
            test.root().add(new TextRenderable(test.app(), "hello world"));
            test.app().onSelection((cx, s) -> cx.preventDefault());
            test.mouseDown(0, 0);
            test.mouseDrag(4, 0);
            test.mouseUp(4, 0);
            assertEquals("hello", test.selectedText());
            assertNull(test.lastCopiedText());
        }

        // selectable(false) opts out of mouse selection.
        try (TestApp test = TestApp.create(20, 3)) {
            test.root().add(new TextRenderable(test.app(), "hello world").selectable(false));
            test.mouseDown(0, 0);
            test.mouseDrag(4, 0);
            test.mouseUp(4, 0);
            assertNull(test.selectedText());
            assertNull(test.lastCopiedText());
        }
    }

    @Test
    void copyOnSelectWorksForInputAndCodeWidgets() {
        try (TestApp test = TestApp.create(24, 4)) {
            InputRenderable input = new InputRenderable(test.app()).width(20).value("alpha beta");
            test.root().add(input);
            test.mouseDown(0, 0);
            test.mouseDrag(4, 0);
            test.mouseUp(4, 0);
            assertEquals("alpha", input.selectedText());
            assertEquals("alpha", test.lastCopiedText());
        }

        try (TestApp test = TestApp.create(24, 4, AppOptions.DEFAULT.withCopyOnSelect(false))) {
            InputRenderable input = new InputRenderable(test.app()).width(20).value("alpha beta");
            test.root().add(input);
            test.mouseDown(0, 0);
            test.mouseDrag(4, 0);
            test.mouseUp(4, 0);
            assertEquals("alpha", input.selectedText());
            assertNull(test.lastCopiedText());
        }

        try (TestApp test = TestApp.create(24, 4)) {
            CodeRenderable code = new CodeRenderable(test.app(), "int x = 42;", "java").width(24).height(3);
            test.root().add(code);
            test.mouseDown(0, 0);
            test.mouseDrag(2, 0);
            test.mouseUp(2, 0);
            assertEquals("int", test.selectedText());
            assertEquals("int", test.lastCopiedText());
        }
    }

    // ---- suspend / releaseTerminal / readClipboard --------------------------------------------------------------------

    @Test
    void suspendOnCtrlZAndReleaseTerminalWork() {
        assertTrue(AppOptions.DEFAULT.suspendOnCtrlZ());
        assertFalse(AppOptions.DEFAULT.captureStderr());
        AppOptions compat = new AppOptions(HostOptions.DEFAULT, Theme.dark(), null, 60, true, true, true, true, "t");
        assertTrue(compat.suspendOnCtrlZ());
        assertFalse(compat.captureStderr());

        // Default suspendOnCtrlZ = true: unhandled Ctrl+Z requests suspend.
        try (TestApp test = TestApp.create(12, 3)) {
            assertFalse(test.app().isSuspending());
            test.pressKey("ctrl+z");
            assertTrue(test.app().isSuspending());
        }

        // Handler calling preventDefault() stops Ctrl+Z from suspending.
        try (TestApp test = TestApp.create(12, 3)) {
            test.app().onKey((cx, key) -> {
                if (key.matches("ctrl+z")) {
                    cx.preventDefault();
                }
            });
            test.pressKey("ctrl+z");
            assertFalse(test.app().isSuspending());
        }

        // suspendOnCtrlZ = false disables the default Ctrl+Z shortcut.
        try (TestApp test = TestApp.create(12, 3, AppOptions.DEFAULT.withSuspendOnCtrlZ(false))) {
            test.pressKey("ctrl+z");
            assertFalse(test.app().isSuspending());
            // Event.Suspended still triggers suspend; Event.Resumed requests a repaint.
            test.app().dispatch(new Event.Suspended());
            assertTrue(test.app().isSuspending());
            test.render();
            assertFalse(test.app().needsRender());
            test.app().dispatch(new Event.Resumed());
            assertTrue(test.app().needsRender());
        }

        // In headless mode, releaseTerminal defers the task without touching a terminal.
        try (TestApp test = TestApp.create(12, 3)) {
            List<String> ran = new ArrayList<>();
            test.app().onKey((cx, key) -> cx.releaseTerminal(inner -> ran.add("released")));
            test.pressKey("a");
            assertEquals(List.of("released"), ran);
        }
    }

    @Test
    void readClipboardAndPasteFromClipboardReportUnsupportedWhenHeadless() {
        try (TestApp test = TestApp.create(20, 3)) {
            App app = test.app();
            assertThrows(IllegalArgumentException.class, () -> app.readClipboardAs(List.of(), (cx, o) -> {}));

            List<ClipboardOutcome> outcomes = new ArrayList<>();
            List<String> texts = new ArrayList<>();
            app.onKey((cx, key) -> {
                app.readClipboardAs(List.of("text/plain"), (c, o) -> outcomes.add(o));
                app.readClipboard((c, t) -> texts.add(t == null ? "<null>" : t));
                app.pasteFromClipboard();
            });
            test.pressKey("r");
            assertEquals(1, outcomes.size());
            assertInstanceOf(ClipboardOutcome.Unsupported.class, outcomes.get(0));
            assertEquals(List.of("<null>"), texts);
        }
    }

    // ---- hooks, paste capture, focus change, layout change, cursor hiding, flexGrow, mouse target ------------------

    @Test
    void renderableOnResizeEnablesResizeHookAndFires() {
        try (TestApp test = TestApp.create(20, 5)) {
            List<String> sizes = new ArrayList<>();
            List<String> fixedSizes = new ArrayList<>();
            BoxRenderable box = new BoxRenderable(test.app()).widthPercent(100).heightPercent(100);
            BoxRenderable fixed = new BoxRenderable(test.app()).absolute().size(5, 2)
                    .onResize((cx, w, h) -> fixedSizes.add(w + "x" + h));
            HandlerId id = box.addResizeHandler((cx, w, h) -> sizes.add(w + "x" + h));
            assertTrue(box.hooks().contains(Hooks.RESIZE));
            assertTrue(fixed.hooks().contains(Hooks.RESIZE));
            test.root().add(box, fixed);
            test.render();
            test.resize(30, 8);
            test.render();
            assertEquals(List.of("20x5", "30x8"), sizes);
            assertEquals(List.of("5x2"), fixedSizes, "fixed-size box does not refire on screen resize");
            assertTrue(box.removeHandler(id));
            assertFalse(box.hooks().contains(Hooks.RESIZE), "removing last resize handler clears Hooks.RESIZE");
            test.resize(15, 4);
            test.render();
            assertEquals(List.of("20x5", "30x8"), sizes);
        }
    }

    @Test
    void pastePrependAndCaptureInterceptBeforeFocusedEditor() {
        try (TestApp test = TestApp.create(20, 2)) {
            App app = test.app();
            InputRenderable input = new InputRenderable(app).width(20);
            test.root().add(input);
            input.focus();

            List<String> order = new ArrayList<>();
            app.onPasteCapture((cx, text) -> order.add("capture:" + text));
            HandlerId firstPrepend = app.onPastePrepend((cx, text) -> order.add("prepend1:" + text));
            HandlerId secondPrepend = app.onPastePrepend((cx, text) -> {
                order.add("prepend2:" + text);
                cx.stopPropagation();
            });
            app.onPaste((cx, text) -> order.add("app:" + text));

            test.paste("blocked");
            assertEquals(List.of("prepend2:blocked"), order, "newest prepend runs first and can stop propagation");
            assertEquals("", input.value(), "stopped paste does not reach focused editor");

            order.clear();
            assertTrue(app.removeHandler(secondPrepend));
            HandlerId preventOnly = app.onPastePrepend((cx, text) -> {
                order.add("prevent:" + text);
                cx.preventDefault();
            });
            test.paste("prevented");
            assertEquals(List.of("prevent:prevented", "prepend1:prevented", "capture:prevented", "app:prevented"),
                    order, "preventDefault without stopPropagation still bubbles to app handlers");
            assertEquals("", input.value(), "preventDefault suppresses editor built-in paste");

            order.clear();
            assertTrue(app.removeHandler(preventOnly));
            assertTrue(app.removeHandler(firstPrepend));
            test.paste("allowed");
            assertEquals(List.of("capture:allowed"), order);
            assertEquals("allowed", input.value());
        }
    }

    @Test
    void globalFocusChangeNotifiesPreviousAndCurrent() {
        try (TestApp test = TestApp.create(20, 4)) {
            App app = test.app();
            BoxRenderable a = focusBox(app, "a");
            BoxRenderable b = focusBox(app, "b");
            test.root().add(a, b);
            List<String> transitions = new ArrayList<>();
            HandlerId id = app.onFocusChange((cx, prev, curr) -> transitions.add(
                    (prev == null ? "null" : prev.id()) + "->" + (curr == null ? "null" : curr.id())));

            a.focus();
            b.focus();
            b.visible(false);
            assertEquals(List.of("null->a", "a->b", "b->null"), transitions);

            assertTrue(app.removeHandler(id));
            a.focus();
            assertEquals(3, transitions.size());
        }
    }

    @Test
    void onLayoutChangeRunsAfterSolveBeforePaintAndClearsHookOnRemove() {
        try (TestApp test = TestApp.create(20, 4)) {
            App app = test.app();
            List<String> layouts = new ArrayList<>();
            BoxRenderable box = new BoxRenderable(app).widthPercent(100).height(2).opacity(0f);
            box.add(new TextRenderable(app, "revealed"));
            test.root().add(box);
            HandlerId id = app.onLayoutChange((cx, w, h) -> {
                int solvedWidth = box.layout(Observation.YOGA).intWidth();
                layouts.add(w + "x" + h + ":" + solvedWidth);
                if (solvedWidth > 0) {
                    box.opacity(1f);
                }
            });
            assertTrue(app.root().hooks().contains(Hooks.LAYOUT_CHANGED));

            Capture first = test.render();
            assertFalse(layouts.isEmpty());
            assertEquals("20x4:20", layouts.getFirst());
            assertEquals(1f, box.paint().opacity());
            assertTrue(first.text().contains("revealed"), first.text());

            test.resize(30, 6);
            test.render();
            assertTrue(layouts.contains("30x6:30"), layouts.toString());

            assertTrue(app.removeHandler(id));
            assertFalse(app.root().hooks().contains(Hooks.LAYOUT_CHANGED));
        }
    }

    @Test
    void cursorHiddenSuppressesAndRestoresFocusedEditorCursor() {
        try (TestApp test = TestApp.create(20, 3)) {
            App app = test.app();
            InputRenderable first = new InputRenderable(app).width(20).value("abc");
            TextareaRenderable second = new TextareaRenderable(app, "xyz").size(20, 2);
            test.root().add(first, second);

            first.focus();
            test.render();
            assertTrue(app.session().cursorState().visible());

            app.setCursorHidden(true);
            assertTrue(app.isCursorHidden());
            test.render();
            assertFalse(app.session().cursorState().visible(), "overlay suppresses focused input caret");
            assertTrue(first.isFocused(), "hiding cursor preserves focus");

            // Switching focus to another editor while cursorHidden stays hidden.
            second.focus();
            test.render();
            assertFalse(app.session().cursorState().visible());

            app.setCursorHidden(false);
            assertFalse(app.isCursorHidden());
            test.render();
            assertTrue(app.session().cursorState().visible(), "caret returns when overlay closes");
        }
    }

    @Test
    void flexGrowPreservesFlexBasisAndMouseCxExposesTargetAcrossBubble() {
        try (TestApp test = TestApp.create(20, 6)) {
            App app = test.app();
            BoxRenderable a = new BoxRenderable(app).basis(4).flexGrow(1).height(1);
            BoxRenderable b = new BoxRenderable(app).width(6).height(1);
            BoxRenderable row = new BoxRenderable(app).row().width(20).add(a, b);
            TextRenderable label = new TextRenderable(app, "hit").id("hit-label");
            b.add(label);
            test.root().add(row);
            test.render();
            assertEquals(14, a.width());
            assertEquals(6, b.width());
            assertSame(label, test.root().getRenderable("hit-label"));

            List<Renderable<?>> ancestorTargets = new ArrayList<>();
            List<Renderable<?>> appTargets = new ArrayList<>();
            List<Renderable<?>> nonMouseTargets = new ArrayList<>();
            b.onMouseDown((cx, ev) -> ancestorTargets.add(cx.target()));
            app.onMouse((cx, ev) -> {
                if (ev.kind() == MouseEventKind.DOWN) {
                    appTargets.add(cx.target());
                }
            });
            app.onKey((cx, k) -> nonMouseTargets.add(cx.target()));
            app.onPaste((cx, p) -> nonMouseTargets.add(cx.target()));

            test.click(15, 0);
            assertEquals(List.of(label), ancestorTargets, "cx.target() stays on hit leaf while bubbling");
            assertEquals(List.of(label), appTargets);

            test.pressKey("a");
            test.paste("p");
            assertEquals(2, nonMouseTargets.size());
            assertNull(nonMouseTargets.get(0));
            assertNull(nonMouseTargets.get(1));
        }
    }

    @Test
    void clickingOutsideSelectableClearsSelectionUnlessPrevented() {
        try (TestApp test = TestApp.create(20, 4)) {
            TextRenderable text = new TextRenderable(test.app(), "hello world");
            BoxRenderable blank = new BoxRenderable(test.app()).width(20).height(2);
            test.root().column().add(text, blank);

            test.drag(0, 0, 4, 0);
            assertEquals("hello", test.selectedText());

            // Clicking non-selectable area clears selection.
            test.click(5, 2);
            assertNull(test.selectedText());

            // If a handler calls preventDefault(), selection stays.
            test.drag(0, 0, 4, 0);
            assertEquals("hello", test.selectedText());
            blank.onMouseDown((cx, ev) -> cx.preventDefault());
            test.click(5, 2);
            assertEquals("hello", test.selectedText());
        }
    }

    @Test
    void displayNoneRestoresWithDisplayFlexAndFocusBounceDoesNotOverflow() {
        try (TestApp test = TestApp.create(20, 4)) {
            App app = test.app();
            BoxRenderable a = focusBox(app, "a").size(10, 1);
            BoxRenderable b = focusBox(app, "b").size(10, 1);
            test.root().add(a, b);
            test.render();
            assertEquals(10, a.width());

            a.display(Display.NONE);
            assertFalse(a.isVisible());
            a.display(Display.FLEX);
            assertTrue(a.isVisible());
            test.render();
            assertEquals(10, a.width());

            // Mutual focus bouncing inside onFocusChange must stay iterative and bounded without StackOverflowError.
            int[] bounces = {0};
            app.onFocusChange((cx, prev, curr) -> {
                if (bounces[0]++ < 20 && curr != null) {
                    app.focus(curr == a ? b : a);
                }
            });
            a.focus();
            assertEquals(21, bounces[0]);
        }
    }

    @Test
    void liveModeIdleThemeModeKeyKindsAndTreeHelpers() {
        try (TestApp test = TestApp.create(20, 4)) {
            App app = test.app();
            test.render();
            assertFalse(app.needsRender());
            assertTrue(app.idle().isDone());

            app.requestLive();
            assertTrue(app.isLive());
            assertTrue(app.needsRender());
            var idleFuture = app.idle();
            assertFalse(idleFuture.isDone());
            app.dropLive();
            test.render();
            assertTrue(idleFuture.isDone());

            List<ThemeMode> modes = new ArrayList<>();
            app.onThemeModeChange((cx, mode) -> modes.add(mode));
            app.applyThemeMode(ThemeMode.LIGHT);
            app.applyThemeMode(ThemeMode.LIGHT);
            app.applyThemeMode(ThemeMode.DARK);
            assertEquals(List.of(ThemeMode.LIGHT, ThemeMode.DARK), modes);

            List<String> keyKinds = new ArrayList<>();
            app.onKeyPress((cx, k) -> keyKinds.add("press"));
            app.onKeyRelease((cx, k) -> keyKinds.add("release"));
            test.sendKey(KeyEvent.press(new KeyCode.Char('x')));
            test.sendKey(new KeyEvent(new KeyCode.Char('x'), KeyEventKind.RELEASE, Modifiers.NONE, "", false, false));
            assertEquals(List.of("press", "release"), keyKinds);

            BoxRenderable first = new BoxRenderable(app).id("first");
            BoxRenderable third = new BoxRenderable(app).id("third");
            BoxRenderable second = new BoxRenderable(app).id("second");
            test.root().add(first, third).insertBefore(second, third);
            assertEquals(List.of(first, second, third), test.root().children());
        }
    }
}
