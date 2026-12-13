package io.opentui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.nativeapi.Capture;
import io.opentui.nativeapi.CursorPosition;
import io.opentui.nativeapi.ImageFit;
import io.opentui.nativeapi.ScrollState;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.testing.TestApp;
import io.opentui.theme.Theme;
import io.opentui.widget.Code;
import io.opentui.widget.Diff;
import io.opentui.widget.ImageView;
import io.opentui.widget.Input;
import io.opentui.widget.LineNumbers;
import io.opentui.widget.Markdown;
import io.opentui.widget.ScrollBox;
import io.opentui.widget.Select;
import io.opentui.widget.SelectOption;
import io.opentui.widget.Slider;
import io.opentui.widget.TabSelect;
import io.opentui.widget.Table;
import io.opentui.widget.TerminalView;
import io.opentui.widget.Text;
import io.opentui.widget.Textarea;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CoreWidgetsTest {

    private static final Theme THEME = Theme.dark();

    private static String screenRow(TestApp t, int y) {
        return t.row(y).stripTrailing();
    }

    // ---- Input ------------------------------------------------------------------------------------------------------

    @Nested
    class Inputs {
        @Test
        void typesAndEditsWithReadlineKeys() {
            try (TestApp t = TestApp.create(30, 3)) {
                Input input = new Input(t.app()).width(30);
                t.root().add(input);
                input.focus();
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
            try (TestApp t = TestApp.create(30, 1)) {
                Input input = new Input(t.app()).width(30).value("one two three");
                t.root().add(input);
                input.focus();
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
            try (TestApp t = TestApp.create(20, 1)) {
                Input input = new Input(t.app()).width(20);
                t.root().add(input);
                input.focus();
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
            try (TestApp t = TestApp.create(20, 1)) {
                Input input = new Input(t.app()).width(20).maxLength(8);
                t.root().add(input);
                input.focus();
                List<String> changes = new ArrayList<>();
                input.onChange((cx, value) -> changes.add(value));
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
            try (TestApp t = TestApp.create(20, 1)) {
                Input input = new Input(t.app()).width(20);
                t.root().add(input);
                input.focus();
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
            try (TestApp t = TestApp.create(20, 2)) {
                Input input = new Input(t.app()).width(20).placeholder("Your name");
                t.root().add(input);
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
            try (TestApp t = TestApp.create(20, 2)) {
                Input input = new Input(t.app()).width(20).value("abcdef");
                t.root().add(input);
                t.render();
                t.click(2, 0);
                assertTrue(input.isFocused());
                assertEquals(2, input.cursorCol());
                t.type("Z");
                assertEquals("abZcdef", input.value());
            }
        }
    }

    // ---- Textarea ---------------------------------------------------------------------------------------------------

    @Nested
    class Textareas {
        @Test
        void typesLinesAndMovesBetweenThem() {
            try (TestApp t = TestApp.create(20, 5)) {
                Textarea area = new Textarea(t.app()).size(20, 5);
                t.root().add(area);
                area.focus();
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
            try (TestApp t = TestApp.create(20, 5)) {
                Textarea area = new Textarea(t.app(), "start").size(20, 5);
                t.root().add(area);
                area.focus();
                List<String> changes = new ArrayList<>();
                area.onChange((cx, text) -> changes.add(text));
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
                t.pressKey("ctrl+a");
                assertEquals("start\nalpha\nbex", area.selectedText());
                t.pressKey("backspace");
                assertEquals("", area.text());
                assertFalse(changes.isEmpty());
                assertEquals("", changes.getLast());
            }
        }

        @Test
        void submitTabsReadOnlyAndWheel() {
            try (TestApp t = TestApp.create(20, 3)) {
                Textarea area = new Textarea(t.app()).size(20, 3);
                t.root().add(area);
                area.focus();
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
            try (TestApp t = TestApp.create(20, 4)) {
                StringBuilder text = new StringBuilder();
                for (int i = 0; i < 20; i++) {
                    text.append("row ").append(i).append(i < 19 ? "\n" : "");
                }
                Textarea area = new Textarea(t.app(), text.toString()).size(20, 4);
                t.root().add(area);
                area.focus();
                t.render();
                t.pressKey("ctrl+home");
                t.pressKey("pagedown");
                assertEquals(3, area.cursorRow());
                t.pressKey("pagedown");
                assertEquals(6, area.cursorRow());
                t.pressKey("pageup");
                assertEquals(3, area.cursorRow());
                t.render();
                assertTrue(t.app().session().cursorState().visible());
            }
        }
    }

    // ---- Slider -----------------------------------------------------------------------------------------------------

    @Nested
    class Sliders {
        @Test
        void keyboardSteps() {
            try (TestApp t = TestApp.create(11, 3)) {
                Slider slider = new Slider(t.app()).width(11);
                t.root().add(slider);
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
            try (TestApp t = TestApp.create(11, 3)) {
                Slider slider = new Slider(t.app()).width(11);
                t.root().add(slider);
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
            try (TestApp t = TestApp.create(4, 11)) {
                Slider slider = new Slider(t.app()).orientation(Slider.Orientation.VERTICAL).height(11)
                        .min(0).max(10).step(2).largeStep(5).viewportSize(2).value(0);
                t.root().add(slider);
                slider.focus();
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
            try (TestApp t = TestApp.create(10, 1)) {
                Slider slider = new Slider(t.app()).width(10).viewportSize(10);
                t.root().add(slider);
                String atStart = t.row(0);
                assertFalse(atStart.substring(0, 1).isBlank(), "[" + atStart + "]");
                slider.value(100);
                String atEnd = t.row(0);
                assertFalse(atEnd.substring(9, 10).isBlank(), "[" + atEnd + "]");
                assertTrue(atEnd.substring(0, 1).isBlank(), "[" + atEnd + "]");
            }
        }
    }

    // ---- ScrollBox --------------------------------------------------------------------------------------------------

    @Nested
    class ScrollBoxes {
        private ScrollBox lines(TestApp t, int count) {
            ScrollBox box = new ScrollBox(t.app()).size(20, 4);
            t.root().add(box);
            for (int i = 0; i < count; i++) {
                box.add(new Text(t.app(), "line " + i));
            }
            return box;
        }

        @Test
        void programScrolling() {
            try (TestApp t = TestApp.create(20, 4)) {
                ScrollBox box = lines(t, 10);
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
            try (TestApp t = TestApp.create(20, 4)) {
                ScrollBox box = lines(t, 20);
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
            try (TestApp t = TestApp.create(20, 4)) {
                ScrollBox box = new ScrollBox(t.app()).size(20, 4).stickyScroll(true).stickyStart("bottom");
                t.root().add(box);
                for (int i = 0; i < 6; i++) {
                    box.add(new Text(t.app(), "log " + i));
                }
                t.render();
                assertTrue(t.screenText().contains("log 5"), t.screenText());
                box.add(new Text(t.app(), "log 6"));
                t.render();
                String screen = t.screenText();
                assertTrue(screen.contains("log 6") && screen.startsWith("log 3"), screen);
                assertTrue(box.scrollState().stuck());
            }
        }

        @Test
        void hiddenScrollBarAndViewport() {
            try (TestApp t = TestApp.create(20, 4)) {
                ScrollBox box = lines(t, 10).scrollBarVisible(false);
                String screen = t.screenText();
                assertEquals("line 0", screen.lines().findFirst().orElseThrow());
                box.scrollBarVisible(true);
                String withBar = t.row(0);
                assertFalse(withBar.substring(19).isBlank(), "[" + withBar + "]");
            }
        }
    }

    // ---- Select -----------------------------------------------------------------------------------------------------

    @Nested
    class Selects {
        private Select select(TestApp t) {
            Select select = new Select(t.app()).size(20, 6).options(List.of(
                    SelectOption.of("Apple", "A red fruit"),
                    SelectOption.of("Banana", "A yellow fruit"),
                    SelectOption.of("Cherry", "A small fruit", 3),
                    SelectOption.of("Date", "A sweet fruit"),
                    SelectOption.of("Elder", "A berry")));
            t.root().add(select);
            return select;
        }

        @Test
        void keyboardNavigationAndWrapping() {
            try (TestApp t = TestApp.create(20, 6)) {
                Select select = select(t);
                List<Integer> changes = new ArrayList<>();
                List<String> chosen = new ArrayList<>();
                t.render();
                select.onChange((cx, index) -> changes.add(index));
                select.onSelect((cx, option) -> chosen.add(option.name()));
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
                assertEquals(List.of("Apple", "Date"), chosen);
                assertEquals(List.of(1, 2, 1, 4, 0, 4, 0, 3), changes);
            }
        }

        @Test
        void rendersDescriptionsHighlightAndScrolls() {
            try (TestApp t = TestApp.create(20, 6)) {
                Select select = select(t);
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
            try (TestApp t = TestApp.create(20, 6)) {
                Select select = select(t);
                List<String> chosen = new ArrayList<>();
                select.onSelect((cx, option) -> chosen.add(option.name()));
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
            try (TestApp t = TestApp.create(30, 3)) {
                TabSelect tabs = new TabSelect(t.app()).width(30).tabWidth(10).showDescription(true).options(List.of(
                        SelectOption.of("Home", "Start here"),
                        SelectOption.of("Files", "Browse files"),
                        SelectOption.of("Settings", "Configure"),
                        SelectOption.of("Help", "Get help")));
                t.root().add(tabs);
                List<Integer> changes = new ArrayList<>();
                List<String> chosen = new ArrayList<>();
                tabs.onChange((cx, index) -> changes.add(index));
                tabs.onSelect((cx, option) -> chosen.add(option.name()));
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

    // ---- Table ------------------------------------------------------------------------------------------------------

    @Nested
    class Tables {
        private List<List<String>> people(int count) {
            List<List<String>> rows = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                rows.add(List.of("user" + i, Integer.toString(20 + i), i % 2 == 0 ? "admin" : "dev"));
            }
            return rows;
        }

        @Test
        void columnsHeaderAndRows() {
            try (TestApp t = TestApp.create(30, 5)) {
                Table table = new Table(t.app()).size(30, 5).columns(List.of(
                        new Table.Column("Name", new Table.Fixed(8), Alignment.LEFT),
                        new Table.Column("Age", new Table.Auto(), Alignment.RIGHT),
                        new Table.Column("Role", new Table.Flex(1), Alignment.LEFT)))
                        .rows(people(3));
                t.root().add(table);
                assertEquals(8, table.columnWidths(30)[0]);
                assertEquals(3, table.columnWidths(30)[1]);
                assertEquals(17, table.columnWidths(30)[2]);
                Capture capture = t.render();
                assertEquals("Name     Age Role", capture.row(0).stripTrailing());
                assertEquals("user0     20 admin", capture.row(1).stripTrailing());
                assertEquals("user2     22 admin", capture.row(3).stripTrailing());
                assertTrue(capture.cell(0, 0).attributes().contains(Attributes.BOLD));
                assertEquals(THEME.surface(), capture.cell(25, 0).bg());
                table.showHeader(false).striped(true);
                capture = t.render();
                assertEquals("user0     20 admin", capture.row(0).stripTrailing());
                assertEquals(THEME.surface(), capture.cell(25, 1).bg(), "striped odd row");
            }
        }

        @Test
        void selectionKeysScrollingAndMouse() {
            try (TestApp t = TestApp.create(30, 4)) {
                Table table = new Table(t.app()).size(30, 4).columns("Name", "Age", "Role").rows(people(10));
                t.root().add(table);
                List<Integer> changes = new ArrayList<>();
                List<Integer> chosen = new ArrayList<>();
                table.onChange((cx, row) -> changes.add(row));
                table.onSelect((cx, row) -> chosen.add(row));
                t.render();
                assertEquals(-1, table.selectedRow());
                table.focus();
                t.pressKey("down");
                assertEquals(0, table.selectedRow());
                t.pressKey("j");
                t.pressKey("down");
                t.pressKey("down");
                assertEquals(3, table.selectedRow());
                Capture capture = t.render();
                assertEquals(1, table.scrollOffset(), "scrolled to keep the selection in view");
                assertTrue(capture.row(3).startsWith("user3"), capture.toString());
                assertEquals(THEME.highlight(), capture.cell(1, 3).bg());
                t.pressKey("end");
                assertEquals(9, table.selectedRow());
                t.pressKey("pageup");
                assertEquals(6, table.selectedRow());
                t.pressKey("home");
                assertEquals(0, table.selectedRow());
                t.pressKey("enter");
                assertEquals(List.of(0), chosen);
                t.render();
                t.click(3, 2);
                assertEquals(1, table.selectedRow());
                assertEquals(List.of(0, 1), chosen);
                t.scroll(3, 2, 5);
                assertEquals(5, table.scrollOffset());
                assertTrue(t.row(1).startsWith("user5"));
                assertEquals(List.of(0, 1, 2, 3, 9, 6, 0, 1), changes);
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

        @Test
        void tokenizesJava() {
            List<Code.Token> tokens = Code.tokenize(JAVA, "java");
            List<String> kinds = tokens.stream().map(Code.Token::kind).toList();
            assertEquals("annotation", kinds.getFirst());
            assertTrue(kinds.contains("keyword"));
            assertTrue(kinds.contains("comment"));
            assertTrue(kinds.contains("string"));
            assertTrue(kinds.contains("number"));
            Code.Token string = tokens.stream().filter(token -> token.kind().equals("string")).findFirst().orElseThrow();
            assertEquals("\"items\"", JAVA.substring(string.start(), string.end()));
            assertTrue(Code.supports("json") && Code.supports("sh") && Code.supports("yaml") && Code.supports("xml"));
            assertFalse(Code.supports("cobol"));
            List<String> json = Code.tokenize("{\"a\": [1, true, \"x\"]}", "json").stream().map(Code.Token::kind)
                    .toList();
            assertTrue(json.containsAll(List.of("property", "number", "constant", "string")), json.toString());
            List<String> bash = Code.tokenize("# hi\nif [ $X ]; then echo \"y\"; fi", "bash").stream()
                    .map(Code.Token::kind).toList();
            assertTrue(bash.containsAll(List.of("comment", "keyword", "variable", "string")), bash.toString());
            List<String> yaml = Code.tokenize("name: demo # c\ncount: 3\non: true", "yaml").stream()
                    .map(Code.Token::kind).toList();
            assertTrue(yaml.containsAll(List.of("property", "comment", "number", "constant")), yaml.toString());
            List<String> xml = Code.tokenize("<a href=\"x\"><!-- c --></a>", "xml").stream().map(Code.Token::kind)
                    .toList();
            assertTrue(xml.containsAll(List.of("tag", "attribute", "string", "comment")), xml.toString());
        }

        @Test
        void rendersHighlightedJavaWithLineNumbers() {
            try (TestApp t = TestApp.create(50, 4)) {
                Code code = new Code(t.app(), JAVA, "java").size(50, 4);
                t.root().add(code);
                Capture capture = t.render();
                assertEquals(" 1 @Override", capture.row(0).stripTrailing());
                assertEquals(" 2 public int size() { // count", capture.row(1).stripTrailing());
                assertEquals(" 4 }", capture.row(3).stripTrailing());
                assertEquals(THEME.muted(), capture.cell(1, 0).fg(), "gutter color");
                assertEquals(code.tokenStyle("annotation").fg(), capture.cell(3, 0).fg());
                assertEquals(code.tokenStyle("keyword").fg(), capture.cell(3, 1).fg());
                assertTrue(capture.cell(3, 1).attributes().contains(Attributes.BOLD));
                assertEquals(code.tokenStyle("comment").fg(), capture.cell(25, 1).fg());
                assertEquals(code.tokenStyle("string").fg(), capture.cell(14, 2).fg());
                assertEquals(code.tokenStyle("number").fg(), capture.cell(33, 2).fg());
                assertTrue(code.syntaxStyle().resolve("keyword") > 0);
                code.showLineNumbers(false);
                assertEquals("@Override", screenRow(t, 0));
            }
        }

        @Test
        void scrollsWithTheGutter() {
            try (TestApp t = TestApp.create(20, 3)) {
                StringBuilder text = new StringBuilder();
                for (int i = 1; i <= 12; i++) {
                    text.append("int x").append(i).append(";\n");
                }
                Code code = new Code(t.app(), text.toString(), "java").size(20, 3);
                t.root().add(code);
                assertEquals(12, code.lineCount());
                t.render();
                code.focus();
                t.pressKey("down");
                assertEquals("  2 int x2;", screenRow(t, 0));
                t.pressKey("end");
                assertEquals(9, code.scrollOffset());
                assertEquals(" 12 int x12;", screenRow(t, 2));
                t.scroll(3, 1, -1);
                assertEquals(6, code.scrollOffset());
                assertEquals("  7 int x7;", screenRow(t, 0));
            }
        }

        @Test
        void lineNumberGutterSignsAndTints() {
            try (TestApp t = TestApp.create(12, 4)) {
                Color tint = Color.hex(0x332222);
                LineNumbers gutter = new LineNumbers(t.app()).lineCount(12).height(4)
                        .setSign(1, new LineNumbers.LineSign("+", THEME.success()))
                        .setSign(2, new LineNumbers.LineSign("!", THEME.error()))
                        .lineColor(2, tint).activeLine(0);
                t.root().add(gutter);
                assertEquals(6, gutter.gutterWidth());
                Capture capture = t.render();
                assertEquals("    1", capture.row(0).stripTrailing());
                assertEquals(" +  2", capture.row(1).stripTrailing());
                assertEquals("+", capture.cell(1, 1).symbol());
                assertEquals(THEME.success(), capture.cell(1, 1).fg());
                assertEquals(THEME.error(), capture.cell(1, 2).fg());
                assertEquals(tint, capture.cell(4, 2).bg());
                assertEquals(THEME.foreground(), capture.cell(4, 0).fg(), "active line");
                assertEquals(THEME.muted(), capture.cell(4, 1).fg());
                gutter.scrollOffset(8);
                capture = t.render();
                assertEquals("   12", capture.row(3).stripTrailing());
                gutter.clearSigns();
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
            List<Diff.DiffLine> lines = Diff.compute(BEFORE, AFTER, 3);
            assertEquals(Diff.LineKind.HUNK, lines.getFirst().kind());
            assertEquals("@@ -1,4 +1,5 @@", lines.getFirst().text());
            List<String> rendered = lines.stream().skip(1)
                    .map(line -> switch (line.kind()) {
                        case ADDED -> "+" + line.text();
                        case REMOVED -> "-" + line.text();
                        default -> " " + line.text();
                    }).toList();
            assertEquals(List.of(" alpha", "-beta", "+BETA", " gamma", " delta", "+epsilon"), rendered);
            assertTrue(Diff.compute("same\n", "same\n", 3).isEmpty());
            List<Diff.DiffLine> far = Diff.compute("1\n2\n3\n4\n5\n6\n7\n8\n9\n10\n", "1\n2\n3\n4\n5\n6\n7\n8\n9\nX\n",
                    1);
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
            List<Diff.DiffLine> lines = Diff.parse(patch);
            assertEquals(5, lines.size());
            assertEquals(Diff.LineKind.HUNK, lines.get(0).kind());
            assertEquals(new Diff.DiffLine(Diff.LineKind.REMOVED, 2, 0, "two"), lines.get(2));
            assertEquals(new Diff.DiffLine(Diff.LineKind.ADDED, 0, 2, "TWO"), lines.get(3));
            assertEquals(new Diff.DiffLine(Diff.LineKind.CONTEXT, 3, 3, "three"), lines.get(4));
        }

        @Test
        void rendersUnifiedAndSplit() {
            try (TestApp t = TestApp.create(40, 8)) {
                Diff diff = new Diff(t.app()).size(40, 8).compare(BEFORE, AFTER);
                t.root().add(diff);
                assertEquals(2, diff.added());
                assertEquals(1, diff.removed());
                Capture capture = t.render();
                assertEquals("@@ -1,4 +1,5 @@", capture.row(0).stripTrailing());
                assertEquals("1 1   alpha", capture.row(1).stripTrailing());
                assertEquals("2   - beta", capture.row(2).stripTrailing());
                assertEquals("  2 + BETA", capture.row(3).stripTrailing());
                assertEquals("  5 + epsilon", capture.row(6).stripTrailing());
                assertEquals(THEME.error(), capture.cell(4, 2).fg());
                assertEquals(THEME.success(), capture.cell(4, 3).fg());
                assertNotEquals(capture.cell(20, 1).bg(), capture.cell(20, 3).bg(), "added rows are tinted");

                diff.view(Diff.DiffView.SPLIT);
                assertEquals(6, diff.rowCount());
                capture = t.render();
                String changed = capture.row(2);
                assertTrue(changed.startsWith("2 - beta"), changed);
                assertTrue(changed.contains("│2 + BETA"), changed);
                String added = capture.row(5);
                assertTrue(added.contains("│5 + epsilon"), added);
                assertTrue(added.substring(0, 19).isBlank(), added);
            }
        }

        @Test
        void scrolls() {
            try (TestApp t = TestApp.create(30, 3)) {
                StringBuilder before = new StringBuilder();
                StringBuilder after = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    before.append("old ").append(i).append('\n');
                    after.append("new ").append(i).append('\n');
                }
                Diff diff = new Diff(t.app()).size(30, 3).compare(before.toString(), after.toString());
                t.root().add(diff);
                t.render();
                diff.focus();
                t.pressKey("end");
                assertEquals(diff.rowCount() - 3, diff.scrollOffset());
                t.pressKey("home");
                assertEquals(0, diff.scrollOffset());
                t.pressKey("j");
                assertTrue(t.row(0).contains("old 0"), t.row(0));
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
            try (TestApp t = TestApp.create(40, 30)) {
                Markdown markdown = new Markdown(t.app(), DOC).width(40);
                t.root().add(markdown);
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
                assertEquals("• first", rows.get(4));
                assertEquals("• second", rows.get(5));
                assertEquals("1. one", rows.get(7));
                assertEquals("2. two", rows.get(8));
                assertTrue(rows.get(10).endsWith("quoted"), rows.get(10));
                assertEquals(" int x = 1;", rows.get(12));
                assertEquals(new Code(t.app()).tokenStyle("keyword").fg(), capture.cell(1, 12).fg(),
                        "code blocks are highlighted by their fence language");
                assertEquals("─".repeat(40), rows.get(14));
                assertEquals("Name Qty", rows.get(16));
                assertEquals("pear   3", rows.get(17));
                assertTrue(markdown.blocks().size() > 10);
            }
        }

        @Test
        void streamsAppendedChunks() {
            try (TestApp t = TestApp.create(30, 8)) {
                Markdown markdown = new Markdown(t.app()).width(30);
                t.root().add(markdown);
                markdown.append("## Stream");
                markdown.append("ing\n\nfirst para");
                markdown.append("graph\n\n- item");
                markdown.finish();
                List<String> rows = t.screenText().lines().map(String::stripTrailing).toList();
                assertEquals("Streaming", rows.get(0));
                assertEquals("first paragraph", rows.get(2));
                assertEquals("• item", rows.get(4));
                markdown.content("Plain **only**");
                rows = t.screenText().lines().map(String::stripTrailing).toList();
                assertEquals("Plain only", rows.getFirst());
                assertEquals("Plain **only**", markdown.source());
            }
        }
    }

    // ---- ImageView --------------------------------------------------------------------------------------------------

    @Nested
    class Images {
        @Test
        void showsRgbaPixels() {
            try (TestApp t = TestApp.create(4, 2)) {
                byte[] pixels = new byte[4 * 4 * 4];
                for (int i = 0; i < 16; i++) {
                    pixels[i * 4] = (byte) 255;
                    pixels[i * 4 + 3] = (byte) 255;
                }
                ImageView image = new ImageView(t.app()).size(4, 2).fit(ImageFit.FILL)
                        .protocol(io.opentui.nativeapi.ImageProtocol.BLOCKS).loadRgba(4, 4, pixels);
                t.root().add(image);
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

    // ---- TerminalView -----------------------------------------------------------------------------------------------

    @Nested
    class Terminals {
        @Test
        void rendersAnsiOutput() {
            try (TestApp t = TestApp.create(20, 3)) {
                TerminalView terminal = new TerminalView(t.app(), 20, 3).autoResize(false);
                t.root().add(terminal);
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
                terminal.write("\u001b[6n");
                assertEquals("\u001b[2;11R", new String(terminal.drainResponses()));
                terminal.resizeTerminal(10, 2);
                assertEquals(10, terminal.cols());
                assertEquals(2, terminal.rows());
                t.render();
                assertEquals(10, terminal.layout().intWidth());
            }
        }

        @Test
        void followsLayoutAndScrollsBack() {
            try (TestApp t = TestApp.create(12, 3)) {
                TerminalView terminal = new TerminalView(t.app()).size(12, 3);
                t.root().add(terminal);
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
            }
        }
    }
}
