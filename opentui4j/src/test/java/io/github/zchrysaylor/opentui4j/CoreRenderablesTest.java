package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorPosition;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorPosition;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageFit;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollState;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.BuiltinSyntaxHighlighter;
import io.github.zchrysaylor.opentui4j.renderable.CodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable.DiffView;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable;
import io.github.zchrysaylor.opentui4j.renderable.EmbeddedTerminalRenderable;
import io.github.zchrysaylor.opentui4j.renderable.EmbeddedTerminalRenderable.DataSource;
import io.github.zchrysaylor.opentui4j.renderable.ImageRenderable;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable.LineSign;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.ScrollBoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SelectOption;
import io.github.zchrysaylor.opentui4j.renderable.SelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SliderRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SyntaxHighlighter.Highlight;
import io.github.zchrysaylor.opentui4j.renderable.TabSelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextareaRenderable;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CoreRenderablesTest {

    /** The palette these tests check widget styling against: {@link AppOptions#themed()}'s. */
    private static final Theme THEME = Theme.dark();

    /** A headless app with {@link AppOptions#themed()}: the dark theme, and Tab moving focus. */
    private static TestApp themed(int width, int height) {
        return TestApp.create(width, height, AppOptions.themed());
    }

    private static String screenRow(TestApp t, int y) {
        return t.row(y).stripTrailing();
    }

    /** Adds {@code renderable} to the test app's root. */
    private static <R extends Renderable<R>> R mount(TestApp t, R renderable) {
        t.root().add(renderable);
        return renderable;
    }

    /** Adds {@code renderable} to the test app's root and focuses it. */
    private static <R extends Renderable<R>> R focused(TestApp t, R renderable) {
        return mount(t, renderable).focus();
    }

    // ---- InputRenderable --------------------------------------------------------------------------------------------

    @Nested
    class Inputs {
        @Test
        void typesAndEditsWithReadlineKeys() {
            try (TestApp t = themed(30, 3)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(30));
                t.type("hello world");
                assertEquals("hello world", input.value());
                t.pressKey("backspace");
                assertEquals("hello worl", input.value());
                t.pressKey("left");
                t.pressKey("left");
                t.type("X");
                assertEquals("hello woXrl", input.value());
                t.pressKey("ctrl+a");
                t.type(">");
                assertEquals(">hello woXrl", input.value());
                t.pressKey("ctrl+e");
                t.type("!");
                assertEquals(">hello woXrl!", input.value());
                t.pressKey("home");
                t.pressKey("delete");
                assertEquals("hello woXrl!", input.value());
                t.pressKey("end");
                t.pressKey("ctrl+w");
                assertEquals("hello ", input.value());
                t.type("there");
                t.pressKey("alt+backspace");
                assertEquals("hello ", input.value());
                t.type("big world");
                // Ctrl+Left jumps a word back; Ctrl+K deletes to the end.
                t.pressKey("ctrl+left");
                t.pressKey("ctrl+k");
                assertEquals("hello big ", input.value());
                t.pressKey("ctrl+u");
                assertEquals("", input.value());
            }
        }

        @Test
        void wordNavigationAndCursorColumn() {
            try (TestApp t = themed(30, 1)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(30).value("one two three"));
                assertEquals(13, input.cursorCol());
                t.pressKey("alt+left");
                assertEquals(8, input.cursorCol());
                t.pressKey("ctrl+left");
                assertEquals(4, input.cursorCol());
                t.pressKey("ctrl+right");
                assertTrue(input.cursorCol() > 4, "moved right by a word: " + input.cursorCol());
                t.pressKey("home");
                assertEquals(0, input.cursorCol());
                t.pressKey("right");
                assertEquals(1, input.cursorCol());
            }
        }

        @Test
        void undoRedo() {
            try (TestApp t = themed(20, 1)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(20));
                t.type("abc");
                t.pressKey("ctrl+z");
                assertNotEquals("abc", input.value());
                t.pressKey("ctrl+shift+z");
                assertEquals("abc", input.value());
                t.pressKey("ctrl+z");
                t.pressKey("ctrl+y");
                assertEquals("abc", input.value());
            }
        }

        @Test
        void maxLengthAndPasteStripLineBreaks() {
            try (TestApp t = themed(20, 1)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(20).maxLength(8));
                List<String> changes = new ArrayList<>();
                input.onInput((cx, value) -> changes.add(value));
                t.paste("ab\r\ncd\nef\u001b[31mgh");
                assertEquals("abcdefgh", input.value());
                t.type("ij");
                assertEquals("abcdefgh", input.value());
                assertEquals(List.of("abcdefgh"), changes);
                input.maxLength(4);
                assertEquals("abcd", input.value());
                input.maxLength(0).value("line one\nline two");
                assertEquals("line oneline two", input.value());
            }
        }

        @Test
        void enterSubmitsAndDisabledIgnoresInput() {
            try (TestApp t = themed(20, 1)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(20));
                List<String> submitted = new ArrayList<>();
                input.onSubmit((cx, value) -> submitted.add(value));
                t.type("ship it\n");
                assertEquals(List.of("ship it"), submitted);
                assertEquals("ship it", input.value());
                input.disabled(true);
                assertTrue(input.isDisabled());
                t.type("x");
                t.paste("y");
                t.pressKey("backspace");
                t.pressKey("enter");
                assertEquals("ship it", input.value());
                assertEquals(1, submitted.size());
                input.disabled(false);
                t.type("!");
                assertEquals("ship it!", input.value());
            }
        }

        @Test
        void rendersTextPlaceholderAndCursor() {
            try (TestApp t = themed(20, 2)) {
                InputRenderable input = mount(t, new InputRenderable(t.app()).width(20).placeholder("Your name"));
                assertEquals("Your name", screenRow(t, 0));
                Capture capture = t.render();
                assertEquals(THEME.muted(), capture.cell(0, 0).fg());
                assertEquals(THEME.input(), capture.cell(15, 0).bg());
                input.focus();
                t.type("Ada");
                capture = t.render();
                assertEquals("Ada", capture.row(0).stripTrailing());
                assertEquals(THEME.inputFocused(), capture.cell(10, 0).bg());
                CursorPosition cursor = t.app().session().cursorState();
                assertTrue(cursor.visible());
                assertEquals(4, cursor.x(), "one-based column after the caret");
                assertEquals(1, cursor.y());
                t.pressKey("home");
                t.render();
                assertEquals(1, t.app().session().cursorState().x());
                input.blur();
                t.render();
                assertFalse(t.app().session().cursorState().visible());
            }
        }

        @Test
        void clickPositionsTheCursorAndFocuses() {
            try (TestApp t = themed(20, 2)) {
                InputRenderable input = mount(t, new InputRenderable(t.app()).width(20).value("abcdef"));
                t.render();
                t.click(2, 0);
                assertTrue(input.isFocused());
                assertEquals(2, input.cursorCol());
                t.type("Z");
                assertEquals("abZcdef", input.value());
            }
        }

        @Test
        void editBufferRenderableIsPublicAndNotifiesCursorChanges() {
            try (TestApp t = themed(20, 4)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(20).value("abcd"));
                assertTrue(input instanceof EditBufferRenderable<?>);
                List<Integer> cols = new ArrayList<>();
                input.onCursorChange((cx, pos) -> cols.add(pos.logicalCol()));
                t.pressKey("left");
                t.pressKey("home");
                t.pressKey("end");
                t.type("e");
                t.paste("f");
                input.cursorOffset(1);
                t.runPending();
                assertEquals(List.of(3, 0, 4, 5, 6, 1), cols);
                assertEquals(1, input.cursorPosition().logicalCol());
            }
        }
    }

    // ---- TextareaRenderable -----------------------------------------------------------------------------------------

    @Nested
    class Textareas {
        @Test
        void typesLinesAndMovesBetweenThem() {
            try (TestApp t = themed(20, 5)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app()).size(20, 5));
                t.type("one\ntwo\nthree");
                assertEquals("one\ntwo\nthree", area.text());
                assertEquals(3, area.lineCount());
                assertEquals(2, area.cursorRow());
                t.pressKey("up");
                assertEquals(1, area.cursorRow());
                t.type("X");
                assertEquals("one\ntwoX\nthree", area.text());
                t.pressKey("up");
                t.pressKey("home");
                assertEquals(0, area.cursorRow());
                assertEquals(0, area.cursorCol());
                t.pressKey("down");
                t.pressKey("down");
                t.pressKey("end");
                assertEquals(2, area.cursorRow());
                assertEquals(5, area.cursorCol());
                t.pressKey("ctrl+home");
                assertEquals(0, area.cursorRow());
                t.pressKey("ctrl+end");
                assertEquals(2, area.cursorRow());
                String screen = t.screenText();
                assertTrue(screen.startsWith("one\ntwoX\nthree"), screen);
            }
        }

        @Test
        void undoRedoPasteAndSelection() {
            try (TestApp t = themed(20, 5)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "start").size(20, 5));
                List<String> changes = new ArrayList<>();
                area.onInput((cx, text) -> changes.add(text));
                t.paste("\nalpha\nbeta");
                assertEquals("start\nalpha\nbeta", area.text());
                assertEquals(3, area.lineCount());
                t.pressKey("ctrl+z");
                assertEquals("start", area.text());
                t.pressKey("ctrl+y");
                assertEquals("start\nalpha\nbeta", area.text());
                t.pressKey("shift+left");
                t.pressKey("shift+left");
                assertEquals("ta", area.selectedText());
                t.type("x");
                assertEquals("start\nalpha\nbex", area.text());
                t.pressKey("super+a");
                assertEquals("start\nalpha\nbex", area.selectedText(), "super+a selects all, as in @opentui/core");
                t.pressKey("backspace");
                assertEquals("", area.text());
                assertFalse(changes.isEmpty());
                assertEquals("", changes.getLast());
            }
        }

        @Test
        void submitTabsReadOnlyAndWheel() {
            try (TestApp t = themed(20, 3)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app()).size(20, 3));
                List<String> submitted = new ArrayList<>();
                area.onSubmit((cx, text) -> submitted.add(text));
                t.type("a\tb");
                assertEquals("a\tb", area.text());
                t.sendKey(KeyEvent.press(KeyCode.Special.ENTER, Modifiers.CTRL));
                t.sendKey(KeyEvent.press(KeyCode.Special.ENTER, Modifiers.ALT));
                assertEquals(List.of("a\tb", "a\tb"), submitted);
                area.submitOnEnter(true);
                t.pressKey("enter");
                assertEquals(3, submitted.size());
                area.submitOnEnter(false).readOnly(true);
                t.type("zzz");
                assertEquals("a\tb", area.text());
                area.readOnly(false).text("1\n2\n3\n4\n5\n6\n7\n8");
                t.render();
                assertEquals("6", screenRow(t, 0), "the view follows the cursor at the end");
                area.cursor(0, 0);
                t.render();
                assertEquals("1", screenRow(t, 0));
                t.scroll(1, 1, 3);
                assertEquals("4", screenRow(t, 0));
                t.scroll(1, 1, -2);
                assertEquals("2", screenRow(t, 0));
            }
        }

        @Test
        void pageKeysMoveByAView() {
            try (TestApp t = themed(20, 4)) {
                StringBuilder text = new StringBuilder();
                for (int i = 0; i < 20; i++) {
                    text.append("row ").append(i).append(i < 19 ? "\n" : "");
                }
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), text.toString()).size(20, 4));
                assertTrue(area instanceof EditBufferRenderable<?>);
                List<EditorPosition> positions = new ArrayList<>();
                area.onCursorChange((cx, pos) -> positions.add(pos));
                t.render();
                t.pressKey("ctrl+home");
                t.pressKey("pagedown");
                assertEquals(3, area.cursorRow());
                t.pressKey("pagedown");
                assertEquals(6, area.cursorRow());
                t.pressKey("pageup");
                assertEquals(3, area.cursorRow());
                assertFalse(positions.isEmpty());
                assertEquals(3, positions.getLast().logicalRow());
                t.render();
                assertTrue(t.app().session().cursorState().visible());
            }
        }
    }

    // ---- SliderRenderable -------------------------------------------------------------------------------------------

    @Nested
    class Sliders {
        @Test
        void keyboardSteps() {
            try (TestApp t = themed(11, 3)) {
                SliderRenderable slider = mount(t, new SliderRenderable(t.app()).width(11));
                List<Double> changes = new ArrayList<>();
                slider.onChange((cx, v) -> changes.add(v));
                slider.focus();
                t.pressKey("right");
                assertEquals(1, slider.value());
                t.pressKey("shift+right");
                assertEquals(11, slider.value());
                t.pressKey("pagedown");
                assertEquals(21, slider.value());
                t.pressKey("left");
                assertEquals(20, slider.value());
                t.pressKey("up");
                assertEquals(20, slider.value(), "a horizontal slider ignores Up");
                t.pressKey("end");
                assertEquals(100, slider.value());
                t.pressKey("right");
                assertEquals(100, slider.value());
                t.pressKey("home");
                assertEquals(0, slider.value());
                assertEquals(List.of(1.0, 11.0, 21.0, 20.0, 100.0, 0.0), changes);
            }
        }

        @Test
        void mouseClickAndDragCapture() {
            try (TestApp t = themed(11, 3)) {
                SliderRenderable slider = mount(t, new SliderRenderable(t.app()).width(11));
                List<Double> changes = new ArrayList<>();
                slider.onChange((cx, v) -> changes.add(v));
                t.render();
                t.mouseDown(5, 0);
                assertEquals(50, slider.value(), 0.001);
                assertTrue(slider.isFocused());
                t.mouseDrag(10, 0);
                assertEquals(100, slider.value(), 0.001);
                assertEquals(slider, t.app().mouseCapture());
                t.mouseDrag(30, 2);
                assertEquals(100, slider.value(), 0.001, "dragging past the end clamps");
                t.mouseUp(0, 2);
                assertEquals(0, slider.value(), 0.001);
                assertEquals(List.of(50.0, 100.0, 0.0), changes);
                slider.disabled(true);
                t.click(5, 0);
                assertEquals(0, slider.value());
            }
        }

        @Test
        void verticalOrientationAndRendering() {
            try (TestApp t = themed(4, 11)) {
                SliderRenderable slider = focused(t, new SliderRenderable(t.app())
                        .orientation(SliderRenderable.Orientation.VERTICAL).height(11)
                        .min(0).max(10).step(2).largeStep(5).viewportSize(2).value(0));
                t.pressKey("down");
                assertEquals(2, slider.value());
                t.pressKey("right");
                assertEquals(2, slider.value(), "a vertical slider ignores Right");
                t.pressKey("shift+down");
                assertEquals(7, slider.value());
                t.render();
                t.click(0, 10);
                assertEquals(10, slider.value(), 0.001);
                Capture capture = t.render();
                // The thumb sits at the bottom end and paints in the theme's thumb color.
                boolean thumbAtBottom = !capture.cell(0, 10).symbol().isBlank()
                        || THEME.thumb().equals(capture.cell(0, 10).bg());
                assertTrue(thumbAtBottom, capture.toString());
                assertTrue(capture.cell(0, 0).symbol().isBlank(), capture.toString());
            }
        }

        @Test
        void horizontalRenderingTracksTheValue() {
            try (TestApp t = themed(10, 1)) {
                SliderRenderable slider = mount(t, new SliderRenderable(t.app()).width(10).viewportSize(10));
                String atStart = t.row(0);
                assertFalse(atStart.substring(0, 1).isBlank(), "[" + atStart + "]");
                slider.value(100);
                String atEnd = t.row(0);
                assertFalse(atEnd.substring(9, 10).isBlank(), "[" + atEnd + "]");
                assertTrue(atEnd.substring(0, 1).isBlank(), "[" + atEnd + "]");
            }
        }
    }

    // ---- ScrollBoxRenderable ----------------------------------------------------------------------------------------

    @Nested
    class ScrollBoxes {
        private ScrollBoxRenderable lines(TestApp t, int count) {
            ScrollBoxRenderable box = mount(t, new ScrollBoxRenderable(t.app()).size(20, 4));
            for (int i = 0; i < count; i++) {
                box.add(new TextRenderable(t.app(), "line " + i));
            }
            return box;
        }

        @Test
        void programScrolling() {
            try (TestApp t = themed(20, 4)) {
                ScrollBoxRenderable box = lines(t, 10);
                List<Double> reported = new ArrayList<>();
                box.onScroll((cx, state) -> reported.add(state.offsetY()));
                assertEquals("line 0", screenRow(t, 0).substring(0, 6));
                assertEquals(10, box.content().children().size());
                box.scrollTo(0, 3);
                assertTrue(t.screenText().startsWith("line 3"));
                assertEquals(3, box.scrollTop());
                box.scrollBy(0, 2);
                assertTrue(t.screenText().startsWith("line 5"));
                box.scrollToBottom();
                String bottom = t.screenText();
                assertTrue(bottom.startsWith("line 6") && bottom.contains("line 9"), bottom);
                ScrollState state = box.scrollState();
                assertEquals(6, state.maxY());
                box.scrollToTop();
                assertTrue(t.screenText().startsWith("line 0"));
                box.scrollTo(0, 100);
                assertEquals(6, box.scrollTop(), "clamped to the content");
                t.runPending();
                assertEquals(List.of(3.0, 5.0, 6.0, 0.0, 6.0), reported);
            }
        }

        @Test
        void wheelAndKeys() {
            try (TestApp t = themed(20, 4)) {
                ScrollBoxRenderable box = lines(t, 20);
                t.render();
                t.scroll(2, 1, 1);
                assertEquals(3, box.scrollTop(), "three rows per wheel step");
                assertTrue(t.screenText().startsWith("line 3"));
                t.scroll(2, 1, -2);
                assertEquals(0, box.scrollTop());
                box.focus();
                t.pressKey("pagedown");
                assertEquals(2, box.scrollTop(), "half a view");
                t.pressKey("j");
                t.pressKey("down");
                assertEquals(4, box.scrollTop());
                t.pressKey("k");
                assertEquals(3, box.scrollTop());
                t.pressKey("end");
                assertEquals(16, box.scrollTop());
                assertTrue(t.screenText().contains("line 19"));
                t.pressKey("home");
                assertEquals(0, box.scrollTop());
                t.pressKey("pageup");
                assertEquals(0, box.scrollTop());
            }
        }

        @Test
        void stickyBottomFollowsNewContent() {
            try (TestApp t = themed(20, 4)) {
                ScrollBoxRenderable box = mount(t, new ScrollBoxRenderable(t.app()).size(20, 4).stickyScroll(true)
                        .stickyStart("bottom"));
                for (int i = 0; i < 6; i++) {
                    box.add(new TextRenderable(t.app(), "log " + i));
                }
                t.render();
                assertTrue(t.screenText().contains("log 5"), t.screenText());
                box.add(new TextRenderable(t.app(), "log 6"));
                t.render();
                String screen = t.screenText();
                assertTrue(screen.contains("log 6") && screen.startsWith("log 3"), screen);
                assertTrue(box.scrollState().stuck());
            }
        }

        @Test
        void hiddenScrollBarAndViewport() {
            try (TestApp t = themed(20, 4)) {
                ScrollBoxRenderable box = lines(t, 10).scrollBarVisible(false);
                String screen = t.screenText();
                assertEquals("line 0", screen.lines().findFirst().orElseThrow());
                box.scrollBarVisible(true);
                String withBar = t.row(0);
                assertFalse(withBar.substring(19).isBlank(), "[" + withBar + "]");
            }
        }

        @Test
        void overlayScrollBarPreservesFullContentWidthAndScrollChildIntoView() {
            try (TestApp t = themed(20, 4)) {
                ScrollBoxRenderable box = mount(t, new ScrollBoxRenderable(t.app()).size(20, 4));
                List<BoxRenderable> items = new ArrayList<>();
                for (int i = 0; i < 12; i++) {
                    BoxRenderable row = new BoxRenderable(t.app()).widthPercent(100).height(1);
                    row.add(new TextRenderable(t.app(), "item-" + i));
                    items.add(row);
                    box.add(row);
                }
                t.render();
                int insetWidth = items.get(0).layout().intWidth();
                assertEquals(19, insetWidth, "inset scrollbar narrows content by 1 cell");

                box.scrollBarOverlay(true);
                assertTrue(box.isScrollBarOverlay());
                t.render();
                assertEquals(20, items.get(0).layout().intWidth(), "overlay scrollbar leaves full content width");

                box.scrollChildIntoView(items.get(10));
                t.render();
                assertTrue(t.screenText().contains("item-10"), t.screenText());
                assertEquals(7, box.scrollTop(), "nearest scroll brings item 10 to bottom of 4-row viewport");

                box.scrollChildIntoView(items.get(2), ScrollBoxRenderable.ScrollAlign.START, 0);
                t.render();
                assertEquals(2, box.scrollTop());
                assertTrue(t.screenText().startsWith("item-2"), t.screenText());
            }
        }
    }

    // ---- SelectRenderable -------------------------------------------------------------------------------------------

    @Nested
    class Selects {
        private SelectRenderable select(TestApp t) {
            SelectRenderable select = mount(t, new SelectRenderable(t.app()).size(20, 6).options(List.of(
                    SelectOption.of("Apple", "A red fruit"),
                    SelectOption.of("Banana", "A yellow fruit"),
                    SelectOption.of("Cherry", "A small fruit", 3),
                    SelectOption.of("Date", "A sweet fruit"),
                    SelectOption.of("Elder", "A berry")))).showScrollIndicator(true);
            return select;
        }

        @Test
        void keyboardNavigationAndWrapping() {
            try (TestApp t = themed(20, 6)) {
                SelectRenderable select = select(t);
                List<Integer> changes = new ArrayList<>();
                List<String> chosen = new ArrayList<>();
                t.render();
                select.onChange((cx, index, option) -> changes.add(index));
                select.onSelect((cx, index, option) -> chosen.add(option.name()));
                select.focus();
                assertEquals(0, select.selectedIndex());
                t.pressKey("down");
                t.pressKey("j");
                assertEquals(2, select.selectedIndex());
                assertEquals(3, select.selectedOption().orElseThrow().value());
                t.pressKey("k");
                assertEquals(1, select.selectedIndex());
                t.pressKey("end");
                assertEquals(4, select.selectedIndex());
                t.pressKey("down");
                assertEquals(4, select.selectedIndex(), "no wrapping by default");
                select.wrapSelection(true);
                t.pressKey("down");
                assertEquals(0, select.selectedIndex());
                t.pressKey("up");
                assertEquals(4, select.selectedIndex());
                t.pressKey("home");
                assertEquals(0, select.selectedIndex());
                t.pressKey("enter");
                t.pressKey("pagedown");
                t.pressKey("space");
                assertEquals(List.of("Apple"), chosen, "space no longer chooses, as in @opentui/core");
                t.pressKey("return");
                assertEquals(List.of("Apple", "Date"), chosen);
                assertEquals(List.of(1, 2, 1, 4, 0, 4, 0, 3), changes);
            }
        }

        @Test
        void rendersDescriptionsHighlightAndScrolls() {
            try (TestApp t = themed(20, 6)) {
                SelectRenderable select = select(t);
                Capture capture = t.render();
                assertEquals(" ▶ Apple", capture.row(0).stripTrailing());
                assertEquals("   A red fruit", capture.row(1).substring(0, 19).stripTrailing());
                assertEquals("   Banana", capture.row(2).stripTrailing());
                assertEquals(THEME.highlight(), capture.cell(5, 0).bg());
                assertEquals(THEME.highlight(), capture.cell(5, 1).bg());
                assertNotEquals(THEME.highlight(), capture.cell(5, 2).bg());
                assertEquals(THEME.muted(), capture.cell(3, 3).fg());
                assertEquals("█", capture.cell(19, 1).symbol(), "the scroll indicator");
                select.selectedIndex(4);
                String screen = t.screenText();
                assertTrue(screen.contains("▶ Elder"), screen);
                assertFalse(screen.contains("Apple"), screen);
                select.showDescription(false);
                capture = t.render();
                assertEquals("   Apple", capture.row(0).stripTrailing());
                assertEquals(" ▶ Elder", capture.row(4).stripTrailing());
            }
        }

        @Test
        void mouseClickAndWheel() {
            try (TestApp t = themed(20, 6)) {
                SelectRenderable select = select(t);
                List<String> chosen = new ArrayList<>();
                select.onSelect((cx, index, option) -> chosen.add(option.name()));
                t.render();
                t.click(4, 3);
                assertEquals(1, select.selectedIndex());
                assertTrue(select.isFocused());
                assertEquals(List.of("Banana"), chosen);
                t.scroll(4, 1, 2);
                assertEquals(3, select.selectedIndex());
                t.scroll(4, 1, -1);
                assertEquals(2, select.selectedIndex());
                select.options("One", "Two");
                assertEquals(1, select.selectedIndex());
                assertEquals("Two", select.selectedOption().orElseThrow().name());
            }
        }
    }

    // ---- TabSelect --------------------------------------------------------------------------------------------------

    @Nested
    class Tabs {
        @Test
        void navigationClicksAndRendering() {
            try (TestApp t = themed(30, 3)) {
                TabSelectRenderable tabs = mount(t, new TabSelectRenderable(t.app()).width(30).tabWidth(10)
                        .showDescription(true)
                        .options(List.of(
                        SelectOption.of("Home", "Start here"),
                        SelectOption.of("Files", "Browse files"),
                        SelectOption.of("Settings", "Configure"),
                        SelectOption.of("Help", "Get help"))));
                List<Integer> changes = new ArrayList<>();
                List<String> chosen = new ArrayList<>();
                tabs.onChange((cx, index, option) -> changes.add(index));
                tabs.onSelect((cx, index, option) -> chosen.add(option.name()));
                Capture capture = t.render();
                assertEquals(" Home      Files     Settings›", capture.row(0).stripTrailing());
                assertEquals("▬▬▬▬▬▬▬▬▬▬", capture.row(1).stripTrailing());
                assertEquals(" Start here", capture.row(2).stripTrailing());
                assertEquals(THEME.highlight(), capture.cell(3, 0).bg());
                assertEquals("›", capture.cell(29, 0).symbol());
                tabs.focus();
                t.pressKey("right");
                assertEquals(1, tabs.selectedIndex());
                t.pressKey("end");
                assertEquals(3, tabs.selectedIndex());
                capture = t.render();
                assertTrue(capture.row(0).contains("Help"), capture.row(0));
                assertEquals("‹", capture.cell(0, 0).symbol());
                t.pressKey("left");
                t.pressKey("home");
                assertEquals(0, tabs.selectedIndex());
                t.pressKey("left");
                assertEquals(0, tabs.selectedIndex());
                tabs.wrapSelection(true);
                t.pressKey("left");
                assertEquals(3, tabs.selectedIndex());
                t.pressKey("home");
                t.render();
                t.click(12, 0);
                assertEquals(1, tabs.selectedIndex());
                t.pressKey("enter");
                assertEquals(List.of("Files", "Files"), chosen);
                assertEquals(List.of(1, 3, 2, 0, 3, 0, 1), changes);
                capture = t.render();
                assertEquals(THEME.highlight(), capture.cell(12, 0).bg());
                assertEquals(" Browse files", capture.row(2).stripTrailing());
            }
        }
    }

    // ---- TextTable --------------------------------------------------------------------------------------------------

    @Nested
    class TextTables {
        private TextTableRenderable people(TestApp t) {
            return mount(t, new TextTableRenderable(t.app(), List.of(
                    List.of(StyledText.of(StyledText.bold("Name")), StyledText.of(StyledText.bold("Age"))),
                    List.of(StyledText.of("ada"), StyledText.of(StyledText.fg(THEME.success(), "36"))),
                    List.of(StyledText.of("bob"), StyledText.of("7"))))
                    .columnWidthMode(TextTableRenderable.ColumnWidthMode.CONTENT)
                    .columnAlignments(List.of(Alignment.LEFT, Alignment.RIGHT)));
        }

        @Test
        void styledCellsInAGrid() {
            try (TestApp t = themed(30, 8)) {
                TextTableRenderable table = people(t);
                assertEquals(3, table.rowCount());
                assertEquals(2, table.columnCount());
                Capture capture = t.render();
                assertEquals("┌────┬───┐", screenRow(t, 0));
                assertEquals("│Name│Age│", screenRow(t, 1));
                assertEquals("├────┼───┤", screenRow(t, 2));
                assertEquals("│ada │ 36│", screenRow(t, 3));
                assertEquals("│bob │  7│", screenRow(t, 5));
                assertEquals("└────┴───┘", screenRow(t, 6));
                assertTrue(capture.cell(1, 1).attributes().contains(Attributes.BOLD), "bold header span");
                assertFalse(capture.cell(1, 3).attributes().contains(Attributes.BOLD));
                assertEquals(THEME.success(), capture.cell(7, 3).fg(), "the cell's own span color");
                assertEquals(THEME.border(), capture.cell(0, 0).fg(), "borders take the theme's border color");
                table.cell(2, 0, "eve");
                assertEquals("eve", table.cellText(2, 0));
                assertEquals("│eve │  7│", screenRow(t, 5));
            }
        }

        @Test
        void bordersCanBeHiddenAndRowsMayBeRagged() {
            try (TestApp t = themed(30, 6)) {
                TextTableRenderable table = mount(t, new TextTableRenderable(t.app())
                        .columnWidthMode(TextTableRenderable.ColumnWidthMode.CONTENT)
                        .rows(List.of(List.of("k", "v"), Arrays.asList("only", null), List.of("x"))));
                assertEquals(3, table.rowCount());
                assertEquals(2, table.columnCount());
                assertEquals("", table.cellText(1, 1));
                t.render();
                assertTrue(screenRow(t, 0).startsWith("┌────┬"), screenRow(t, 0));
                table.border(false);
                t.render();
                assertTrue(screenRow(t, 0).startsWith("k"), screenRow(t, 0));
                assertTrue(screenRow(t, 1).startsWith("only"), screenRow(t, 1));
            }
        }
    }

    // ---- Code and LineNumbers -----------------------------------------------------------------------------------------

    @Nested
    class CodeViews {
        private static final String JAVA = """
                @Override
                public int size() { // count
                    return "items".length() + 42;
                }""";

        private static Set<String> groups(String source, String language) {
            return BuiltinSyntaxHighlighter.shared().highlightSync(source, language).stream().map(Highlight::group)
                    .collect(Collectors.toSet());
        }

        @Test
        void builtinHighlighterTokenizesJava() {
            List<Highlight> highlights = BuiltinSyntaxHighlighter.shared().highlightSync(JAVA, "java");
            Set<String> kinds = highlights.stream().map(Highlight::group).collect(Collectors.toSet());
            assertTrue(kinds.containsAll(List.of("annotation", "keyword", "comment", "string", "number")),
                    kinds.toString());
            Highlight string = highlights.stream().filter(h -> h.group().equals("string")).findFirst().orElseThrow();
            assertEquals("\"items\"", JAVA.substring(string.start(), string.end()));
            assertTrue(BuiltinSyntaxHighlighter.supports("json") && BuiltinSyntaxHighlighter.supports("sh")
                    && BuiltinSyntaxHighlighter.supports("yaml") && BuiltinSyntaxHighlighter.supports("xml"));
            assertFalse(BuiltinSyntaxHighlighter.supports("cobol"));
            assertTrue(groups("{\"a\": [1, true, \"x\"]}", "json")
                    .containsAll(List.of("property", "number", "constant", "string")));
            assertTrue(groups("# hi\nif [ $X ]; then echo \"y\"; fi", "bash")
                    .containsAll(List.of("comment", "keyword", "variable", "string")));
            assertTrue(groups("key: true # note\ncount: 3\n", "yaml")
                    .containsAll(List.of("property", "constant", "comment", "number")));
            assertTrue(groups("<tag attr=\"v\">text</tag>", "xml")
                    .containsAll(List.of("tag", "attribute", "string")));
        }

        @Test
        void rendersHighlightedJavaInsideALineNumberWrapper() {
            try (TestApp t = themed(50, 4)) {
                CodeRenderable code = new CodeRenderable(t.app(), JAVA, "java");
                LineNumberRenderable lines = mount(t, new LineNumberRenderable(t.app(), code).size(50, 4));
                Capture capture = t.render();
                assertEquals(" 1 @Override", capture.row(0).stripTrailing());
                assertEquals(" 2 public int size() { // count", capture.row(1).stripTrailing());
                assertEquals(" 4 }", capture.row(3).stripTrailing());
                assertEquals(THEME.muted(), capture.cell(1, 0).fg(), "gutter color");
                assertEquals(code.tokenStyle("annotation").fg(), capture.cell(3, 0).fg());
                assertEquals(code.tokenStyle("keyword").fg(), capture.cell(3, 1).fg());
                assertTrue(capture.cell(3, 1).attributes().contains(Attributes.BOLD), "keyword is bold");
                assertEquals(code.tokenStyle("comment").fg(), capture.cell(25, 1).fg());
                assertEquals(code.tokenStyle("string").fg(), capture.cell(14, 2).fg());
                assertEquals(code.tokenStyle("number").fg(), capture.cell(33, 2).fg());
                assertTrue(code.syntaxStyle().resolve("keyword") > 0);
                assertEquals(code, lines.target());
                lines.showLineNumbers(false);
                assertEquals("@Override", screenRow(t, 0));
            }
        }

        @Test
        void theGutterFollowsTheCodesScrolling() {
            try (TestApp t = themed(20, 3)) {
                List<String> source = new ArrayList<>();
                for (int i = 1; i <= 12; i++) {
                    source.add("int x" + i + ";");
                }
                CodeRenderable code = new CodeRenderable(t.app(), String.join("\n", source), "java").focusable(true);
                mount(t, new LineNumberRenderable(t.app(), code).size(20, 3));
                assertEquals(12, code.lineCount());
                t.render();
                code.focus();
                t.pressKey("down");
                assertEquals("  2 int x2;", screenRow(t, 0));
                t.pressKey("end");
                assertEquals(9, code.scrollY());
                assertEquals(" 12 int x12;", screenRow(t, 2));
                t.scroll(5, 1, -1);
                assertTrue(code.scrollY() < 9, "wheel scroll moves back up");
            }
        }

        @Test
        void lineNumberSignsAndTints() {
            try (TestApp t = themed(16, 4)) {
                Color tint = Color.hex(0x332222);
                StringBuilder lines = new StringBuilder();
                for (int i = 1; i <= 12; i++) {
                    if (i > 1) lines.append('\n');
                    lines.append((char) ('a' + i - 1));
                }
                CodeRenderable code = new CodeRenderable(t.app(), lines.toString(), "");
                LineNumberRenderable gutter = mount(t, new LineNumberRenderable(t.app(), code).height(4)
                        .setLineSign(1, LineSign.before("+", THEME.success()))
                        .setLineSign(2, LineSign.before("!", THEME.error()))
                        .setLineColor(2, tint));
                Capture capture = t.render();
                assertEquals(5, gutter.gutterWidth(), "a one-cell sign column, then two-digit numbers");
                assertEquals("   1 a", capture.row(0).stripTrailing());
                assertEquals("+  2 b", capture.row(1).stripTrailing());
                assertEquals("!  3 c", capture.row(2).stripTrailing());
                assertEquals("+", capture.cell(0, 1).symbol());
                assertEquals(THEME.success(), capture.cell(0, 1).fg());
                assertEquals(THEME.error(), capture.cell(0, 2).fg());
                assertEquals(tint, capture.cell(0, 2).bg(), "the gutter takes the line color");
                assertEquals(tint.darken(0.2f), capture.cell(5, 2).bg(), "and the content a darker one");
                assertEquals(THEME.muted(), capture.cell(3, 0).fg());
                code.scrollY(8);
                assertEquals("  12 l", screenRow(t, 3), "multi-digit line numbers stay right-aligned");
                gutter.clearAllLineSigns();
                assertEquals(4, gutter.gutterWidth());
            }
        }
    }

    // ---- Diff -------------------------------------------------------------------------------------------------------

    @Nested
    class Diffs {
        private static final String BEFORE = "alpha\nbeta\ngamma\ndelta\n";
        private static final String AFTER = "alpha\nBETA\ngamma\ndelta\nepsilon\n";

        @Test
        void comparesLines() {
            List<DiffRenderable.DiffLine> lines = DiffRenderable.compute(BEFORE, AFTER, 3);
            assertEquals(DiffRenderable.LineKind.HUNK, lines.getFirst().kind());
            assertEquals("@@ -1,4 +1,5 @@", lines.getFirst().text());
            List<String> rendered = lines.stream().skip(1)
                    .map(line -> switch (line.kind()) {
                        case ADDED -> "+" + line.text();
                        case REMOVED -> "-" + line.text();
                        default -> " " + line.text();
                    }).toList();
            assertEquals(List.of(" alpha", "-beta", "+BETA", " gamma", " delta", "+epsilon"), rendered);
            assertTrue(DiffRenderable.compute("same\n", "same\n", 3).isEmpty());
            List<DiffRenderable.DiffLine> far = DiffRenderable.compute("1\n2\n3\n4\n5\n6\n7\n8\n9\n10\n",
                    "1\n2\n3\n4\n5\n6\n7\n8\n9\nX\n", 1);
            assertEquals("@@ -9,2 +9,2 @@", far.getFirst().text());
            assertEquals(4, far.size());
        }

        @Test
        void parsesUnifiedDiffs() {
            String patch = """
                    diff --git a/f.txt b/f.txt
                    index 1..2 100644
                    --- a/f.txt
                    +++ b/f.txt
                    @@ -1,3 +1,3 @@ header
                     one
                    -two
                    +TWO
                     three
                    \\ No newline at end of file
                    """;
            List<DiffRenderable.DiffLine> lines = DiffRenderable.parse(patch);
            assertEquals(5, lines.size());
            assertEquals(DiffRenderable.LineKind.HUNK, lines.get(0).kind());
            assertEquals(new DiffRenderable.DiffLine(DiffRenderable.LineKind.REMOVED, 2, 0, "two"), lines.get(2));
            assertEquals(new DiffRenderable.DiffLine(DiffRenderable.LineKind.ADDED, 0, 2, "TWO"), lines.get(3));
            assertEquals(new DiffRenderable.DiffLine(DiffRenderable.LineKind.CONTEXT, 3, 3, "three"), lines.get(4));
        }

        @Test
        void rendersUnifiedAndSplit() {
            try (TestApp t = themed(40, 8)) {
                DiffRenderable diff = mount(t, new DiffRenderable(t.app()).size(40, 8).compare(BEFORE, AFTER));
                assertEquals(2, diff.added());
                assertEquals(1, diff.removed());
                Capture capture = t.render();
                assertEquals(" 1   alpha", capture.row(0).stripTrailing());
                assertEquals(" 2 - beta", capture.row(1).stripTrailing());
                assertEquals(" 2 + BETA", capture.row(2).stripTrailing());
                assertEquals(" 5 + epsilon", capture.row(5).stripTrailing());
                assertEquals(Color.hex(0xef4444), capture.cell(3, 1).fg(), "removed sign color");
                assertEquals(Color.hex(0x22c55e), capture.cell(3, 2).fg(), "added sign color");
                assertEquals(Color.hex(0x1a4d1a), capture.cell(20, 2).bg(), "added rows are tinted");

                diff.view(DiffView.SPLIT);
                capture = t.render();
                String changed = capture.row(1);
                assertTrue(changed.startsWith(" 2 - beta"), changed);
                assertTrue(changed.indexOf("2 + BETA", 20) >= 0, changed);
                String addedOnly = capture.row(4);
                assertTrue(addedOnly.substring(0, 20).isBlank(), "left side is blank for added-only row: " + addedOnly);
                assertTrue(addedOnly.indexOf("5 + epsilon", 20) >= 0, addedOnly);
                assertEquals(diff, diff.rightSide().parent());
            }
        }

        @Test
        void customColorsAndWrapMode() {
            try (TestApp t = themed(24, 10)) {
                Color lineNum = Color.rgb(120, 140, 255);
                Color addFg = Color.rgb(40, 220, 80);
                Color remFg = Color.rgb(240, 60, 60);
                Color addBg = Color.rgb(10, 60, 20);
                Color remBg = Color.rgb(70, 15, 15);
                DiffRenderable diff = mount(t, new DiffRenderable(t.app()).size(24, 10)
                        .lineNumberFg(lineNum)
                        .addedSignColor(addFg).removedSignColor(remFg)
                        .addedBg(addBg).removedBg(remBg)
                        .compare("short\n", "one two three four five six\n"));
                Capture capture = t.render();
                assertEquals(" 1 - short", capture.row(0).stripTrailing());
                assertEquals(lineNum.rgbValue(), capture.cell(1, 0).fg().rgbValue(), "custom line number color");
                assertEquals(remFg.rgbValue(), capture.cell(3, 0).fg().rgbValue(), "custom removed sign");
                assertEquals(addFg.rgbValue(), capture.cell(3, 1).fg().rgbValue(), "custom added sign");
                assertEquals(remBg.rgbValue(), capture.cell(20, 0).bg().rgbValue(), "custom removed bg");
                assertEquals(addBg.rgbValue(), capture.cell(20, 1).bg().rgbValue(), "custom added bg");
                assertEquals(2, t.screenText().lines().filter(line -> !line.isBlank()).count());

                diff.wrapMode(WrapMode.WORD);
                Capture wrapped = t.render();
                assertTrue(wrapped.text().contains("six"), wrapped.text());
                assertEquals(3, wrapped.text().lines().filter(line -> !line.isBlank()).count(), wrapped.text());
                assertEquals(addBg.rgbValue(), wrapped.cell(20, 2).bg().rgbValue(), "wrapped continuation keeps added bg");
            }
        }

        @Test
        void parsePreservesLinesStartingWithDoubleDashesInsideHunk() {
            String patch = """
                    --- a/query.sql
                    +++ b/query.sql
                    @@ -1,3 +1,3 @@
                     SELECT 1;
                    --- old sql comment
                    +++ new header line
                     SELECT 2;
                    """;
            List<DiffRenderable.DiffLine> parsed = DiffRenderable.parse(patch);
            assertEquals(5, parsed.size(), parsed.toString());
            assertEquals(DiffRenderable.LineKind.REMOVED, parsed.get(2).kind());
            assertEquals("-- old sql comment", parsed.get(2).text());
            assertEquals(DiffRenderable.LineKind.ADDED, parsed.get(3).kind());
            assertEquals("++ new header line", parsed.get(3).text());
            assertEquals(DiffRenderable.LineKind.CONTEXT, parsed.get(4).kind());
            assertEquals("SELECT 2;", parsed.get(4).text());
        }

        @Test
        void scrolls() {
            try (TestApp t = themed(30, 3)) {
                StringBuilder before = new StringBuilder();
                StringBuilder after = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    before.append("old ").append(i).append('\n');
                    after.append("new ").append(i).append('\n');
                }
                DiffRenderable diff = mount(t,
                        new DiffRenderable(t.app()).size(30, 3).compare(before.toString(), after.toString()));
                t.render();
                CodeRenderable code = diff.leftCode().focusable(true);
                code.focus();
                t.pressKey("end");
                assertEquals(code.maxScrollY(), code.scrollY());
                assertTrue(t.row(2).contains("new 9"), t.row(2));
                t.pressKey("home");
                assertEquals(0, code.scrollY());
                assertTrue(t.row(0).contains("old 0"), t.row(0));
                t.pressKey("j");
                assertEquals(1, code.scrollY());
            }
        }

    }

    // ---- Markdown ---------------------------------------------------------------------------------------------------

    @Nested
    class MarkdownViews {
        private static final String DOC = """
                # Title

                Some **bold** and *italic* text with `code`.

                - first
                - second

                1. one
                2. two

                > quoted

                ```java
                int x = 1;
                ```

                ---

                | Name | Qty |
                |------|----:|
                | pear |   3 |
                """;

        @Test
        void rendersBlocks() {
            try (TestApp t = themed(40, 30)) {
                MarkdownRenderable markdown = mount(t, new MarkdownRenderable(t.app(), DOC).width(40));
                Capture capture = t.render();
                String screen = capture.text();
                List<String> rows = screen.lines().map(String::stripTrailing).toList();
                assertEquals("Title", rows.get(0));
                assertTrue(capture.cell(0, 0).attributes().contains(Attributes.BOLD));
                assertEquals("", rows.get(1));
                assertEquals("Some bold and italic text with code.", rows.get(2));
                assertTrue(capture.cell(5, 2).attributes().contains(Attributes.BOLD), "bold span");
                assertFalse(capture.cell(0, 2).attributes().contains(Attributes.BOLD));
                assertTrue(capture.cell(14, 2).attributes().contains(Attributes.ITALIC), "italic span");
                assertEquals(THEME.warning(), capture.cell(31, 2).fg(), "inline code");
                assertEquals("- first", rows.get(4), screen);
                assertEquals("- second", rows.get(5));
                assertEquals("1. one", rows.get(7));
                assertEquals("2. two", rows.get(8));
                assertTrue(rows.get(10).endsWith("quoted"), rows.get(10));
                assertEquals(" int x = 1;", rows.get(12));
                assertEquals(new CodeRenderable(t.app()).tokenStyle("keyword").fg(), capture.cell(1, 12).fg(),
                        "code blocks are highlighted by their fence language");
                assertEquals("─".repeat(40), rows.get(14));
                assertTrue(rows.get(16).startsWith("┌"), "tables render as bordered TextTables");
                assertTrue(rows.get(17).startsWith("│Name") && rows.get(17).endsWith("Qty│"), rows.get(17));
                assertTrue(rows.get(19).startsWith("│pear") && rows.get(19).endsWith("  3│"),
                        "right-aligned column: " + rows.get(19));
                assertTrue(markdown.blocks().size() > 10);
            }
        }

        @Test
        void streamsAppendedChunks() {
            try (TestApp t = themed(30, 8)) {
                MarkdownRenderable markdown = mount(t, new MarkdownRenderable(t.app()).width(30));
                markdown.append("## Stream");
                markdown.append("ing\n\nfirst para");
                markdown.append("graph\n\n- item");
                markdown.finish();
                List<String> rows = t.screenText().lines().map(String::stripTrailing).toList();
                assertEquals("Streaming", rows.get(0));
                assertEquals("first paragraph", rows.get(2));
                assertEquals("- item", rows.get(4));
                markdown.content("Plain **only**");
                rows = t.screenText().lines().map(String::stripTrailing).toList();
                assertEquals("Plain only", rows.getFirst());
                assertEquals("Plain **only**", markdown.source());
            }
        }
    }

    // ---- ImageRenderable --------------------------------------------------------------------------------------------

    @Nested
    class Images {
        @Test
        void showsRgbaPixels() {
            try (TestApp t = themed(4, 2)) {
                byte[] pixels = new byte[4 * 4 * 4];
                for (int i = 0; i < 16; i++) {
                    pixels[i * 4] = (byte) 255;
                    pixels[i * 4 + 3] = (byte) 255;
                }
                ImageRenderable image = mount(t, new ImageRenderable(t.app()).size(4, 2).fit(ImageFit.FILL)
                        .protocol(io.github.zchrysaylor.opentui4j.nativeapi.ImageProtocol.BLOCKS).loadRgba(4, 4, pixels));
                assertNotNull(image.imageInfo());
                assertEquals(4, image.imageInfo().width());
                Capture capture = t.render();
                Color cell = capture.cell(1, 0).fg().a() > 0 ? capture.cell(1, 0).fg() : capture.cell(1, 0).bg();
                assertTrue(cell.r() > 200 && cell.g() < 50, capture.cell(1, 0).toString());
                image.clear();
                assertEquals(null, image.imageInfo());
                image.destroy();
            }
        }
    }

    // ---- EmbeddedTerminalRenderable ---------------------------------------------------------------------------------

    @Nested
    class Terminals {
        @Test
        void rendersAnsiOutput() {
            try (TestApp t = themed(20, 3)) {
                EmbeddedTerminalRenderable terminal = mount(t,
                        new EmbeddedTerminalRenderable(t.app(), 20, 3).autoResize(false));
                List<String> replies = new ArrayList<>();
                terminal.onData((bytes, source) -> {
                    if (source == DataSource.RESPONSE) {
                        replies.add(new String(bytes, StandardCharsets.UTF_8));
                    }
                });
                terminal.write("plain \u001b[31mred\u001b[0m\r\n\u001b[1;32mbold green\u001b[0m");
                Capture capture = t.render();
                assertEquals("plain red", capture.row(0).stripTrailing());
                assertEquals("bold green", capture.row(1).stripTrailing());
                Color red = capture.cell(6, 0).fg();
                assertTrue(red.r() > red.g() && red.r() > red.b(), red.toString());
                assertTrue(capture.cell(0, 1).attributes().contains(Attributes.BOLD));
                Color green = capture.cell(0, 1).fg();
                assertTrue(green.g() > green.r(), green.toString());
                assertEquals(10, terminal.cursor().x());
                assertEquals("plain red\nbold green", terminal.screen().text());
                terminal.write("\u001b[6n");
                assertEquals(List.of("\u001b[2;11R"), replies);
                terminal.resizeTerminal(10, 2);
                assertEquals(10, terminal.cols());
                assertEquals(2, terminal.rows());
                t.render();
                assertEquals(10, terminal.layout().intWidth());
            }
        }

        @Test
        void followsLayoutAndScrollsBack() {
            try (TestApp t = themed(12, 3)) {
                EmbeddedTerminalRenderable terminal = mount(t, new EmbeddedTerminalRenderable(t.app()).size(12, 3));
                t.render();
                assertEquals(12, terminal.cols());
                assertEquals(3, terminal.rows());
                for (int i = 0; i < 6; i++) {
                    terminal.write("row " + i + "\r\n");
                }
                assertEquals("row 5", screenRow(t, 1));
                terminal.scrollUp(2);
                assertEquals("row 3", screenRow(t, 1));
                terminal.scrollDown(2);
                assertEquals("row 5", screenRow(t, 1));
                terminal.scrollUp(2).scrollToBottom();
                assertEquals("row 5", screenRow(t, 1));
            }
        }
    }

    @Nested
    class ParityAndBugFixes {
        @Test
        void verticalSliderClearsDefaultHeightToAuto() {
            try (TestApp t = themed(10, 8)) {
                SliderRenderable slider = new SliderRenderable(t.app())
                        .orientation(SliderRenderable.Orientation.VERTICAL)
                        .grow(1);
                t.root().column().add(slider);
                t.render();
                assertEquals(1, slider.width());
                assertEquals(8, slider.height(), "vertical slider grows instead of staying 1x1");
            }
        }

        @Test
        void editorBgPersistsAcrossFocusChangesAndCommitFiresOnBlur() {
            try (TestApp t = themed(20, 3)) {
                Color customBg = Color.rgb(80, 10, 10);
                List<String> commits = new ArrayList<>();
                List<String> changes = new ArrayList<>();
                InputRenderable input = mount(t, new InputRenderable(t.app())
                        .width(20)
                        .bg(customBg)
                        .onInput((cx, v) -> changes.add(v))
                        .onCommit((cx, v) -> commits.add(v)));
                input.focus();
                t.type("ab");
                input.undo();
                t.runPending();
                assertEquals("a", input.value());
                assertTrue(changes.contains("a"));

                input.blur();
                t.render();
                assertEquals(customBg, input.paint().background(), "user bg() survives blur");
                assertEquals(List.of("a"), commits, "onCommit fires on blur after edits");
            }
        }

        @Test
        void scrollBoxAlignEndInsetHorizontalAnchorAndBarState() {
            try (TestApp t = themed(20, 4)) {
                ScrollBoxRenderable box = mount(t, new ScrollBoxRenderable(t.app())
                        .size(20, 4)
                        .scrollX(true)
                        .scrollY(true));
                List<BoxRenderable> rows = new ArrayList<>();
                for (int i = 0; i < 12; i++) {
                    BoxRenderable row = new BoxRenderable(t.app()).size(40, 1)
                            .add(new TextRenderable(t.app(), "row-" + i + "-wide-content-here"));
                    rows.add(row);
                    box.add(row);
                }
                t.render();
                assertNotNull(box.scrollState().verticalBar());
                assertTrue(box.scrollState().verticalBar().visible());

                box.scrollChildIntoView(rows.get(9), ScrollBoxRenderable.ScrollAlign.END, 1);
                t.render();
                assertTrue(box.scrollTop() >= 6, "scrollTop=" + box.scrollTop());

                box.scrollLeft(5);
                t.render();
                assertEquals(5.0, box.scrollLeft());

                box.scrollTop(2);
                t.render();
                assertEquals(2.0, box.scrollTop());

                box.scrollAnchor(rows.get(4));
                box.scrollAnchor(null);

                // Non-descendant is safely ignored.
                BoxRenderable outside = new BoxRenderable(t.app()).size(5, 1);
                box.scrollChildIntoView(outside, ScrollBoxRenderable.ScrollAlign.START, 0);
                outside.destroy();
            }
        }

        @Test
        void selectFastScrollTabSelectHeightTextTableNullCellsAndCodeWrap() {
            try (TestApp t = themed(24, 6)) {
                SelectRenderable select = mount(t, new SelectRenderable(t.app())
                        .size(20, 5)
                        .fastScrollStep(3)
                        .options("0", "1", "2", "3", "4", "5", "6"));
                select.focus();
                t.pressKey("shift+down");
                assertEquals(3, select.selectedIndex());
            }

            try (TestApp t = themed(24, 6)) {
                TabSelectRenderable tabs = mount(t, new TabSelectRenderable(t.app())
                        .width(24)
                        .height(4)
                        .showDescription(true)
                        .showUnderline(false)
                        .options("One", "Two"));
                t.render();
                assertEquals(4, tabs.height(), "explicit height is not overwritten by showDescription/showUnderline");
            }

            try (TestApp t = themed(24, 4)) {
                TextTableRenderable table = mount(t, new TextTableRenderable(t.app())
                        .rows(List.of(List.of("K", "V"), Arrays.asList("r0", null))));
                t.render();
                assertEquals("", table.cellText(1, 1), "a null cell is empty");
            }

            try (TestApp t = themed(20, 4)) {
                CodeRenderable code = mount(t, new CodeRenderable(t.app(),
                        "alpha beta gamma delta epsilon zeta eta theta iota kappa\nsecond line", "java")
                        .size(20, 2)
                        .wrapMode(WrapMode.WORD));
                assertEquals("java", code.filetype());
                t.render();
                code.scrollY(99);
                assertTrue(code.scrollTop() >= 1, "wrapped code scrolls past logical line count");
                assertThrows(UnsupportedOperationException.class, () -> code.add(new BoxRenderable(t.app())));
            }
        }
    }
}
