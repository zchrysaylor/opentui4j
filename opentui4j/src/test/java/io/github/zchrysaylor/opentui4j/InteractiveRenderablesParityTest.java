package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.nativeapi.ArrowDirection;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollBarState;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollState;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.renderable.ArrowRenderable;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable.EditorTraits;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable.SelectionOccupancy;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable.TextareaAction;
import io.github.zchrysaylor.opentui4j.renderable.ExtmarksController;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineInfo;
import io.github.zchrysaylor.opentui4j.renderable.LineInfoProvider;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.ScrollAcceleration;
import io.github.zchrysaylor.opentui4j.renderable.ScrollBarRenderable;
import io.github.zchrysaylor.opentui4j.renderable.ScrollBarRenderable.ScrollUnit;
import io.github.zchrysaylor.opentui4j.renderable.ScrollBoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SelectOption;
import io.github.zchrysaylor.opentui4j.renderable.SelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SelectRenderable.SelectAction;
import io.github.zchrysaylor.opentui4j.renderable.SliderRenderable.Orientation;
import io.github.zchrysaylor.opentui4j.renderable.TabSelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TabSelectRenderable.TabSelectAction;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextareaRenderable;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The interactive and scrolling renderables against {@code @opentui/core}'s behavior. */
class InteractiveRenderablesParityTest {
    private static final Color RED = Color.rgb(255, 0, 0);
    private static final Color GREEN = Color.rgb(0, 255, 0);

    private static <R extends Renderable<R>> R mount(TestApp t, R renderable) {
        t.root().add(renderable);
        return renderable;
    }

    private static <R extends Renderable<R>> R focused(TestApp t, R renderable) {
        return mount(t, renderable).focus();
    }

    private static String row(TestApp t, int y) {
        return t.row(y).stripTrailing();
    }

    // ---- ArrowRenderable ----------------------------------------------------------------------------------------

    @Nested
    class Arrows {
        @Test
        void drawsATriangleOrAGlyph() {
            try (TestApp t = TestApp.create(10, 2)) {
                ArrowRenderable arrow = mount(t, new ArrowRenderable(t.app(), ArrowDirection.DOWN).fg(RED));
                Capture frame = t.render();
                assertFalse(frame.cell(0, 0).symbol().isBlank());
                assertEquals(RED, frame.cell(0, 0).fg());
                assertEquals(ArrowDirection.DOWN, arrow.direction());

                arrow.glyph("<<").bg("#00ff00");
                frame = t.render();
                assertEquals("<<", row(t, 0));
                assertEquals(GREEN, frame.cell(0, 0).bg());
                assertEquals(2, arrow.layout().intWidth());

                arrow.glyph(null).direction(ArrowDirection.LEFT);
                t.render();
                assertNull(arrow.glyph());
                assertEquals(1, arrow.layout().intWidth());
            }
        }
    }

    // ---- ScrollBarRenderable --------------------------------------------------------------------------------------

    @Nested
    class ScrollBars {
        private ScrollBarRenderable bar(TestApp t) {
            return mount(t, new ScrollBarRenderable(t.app()).height(10).scrollSize(100).viewportSize(10));
        }

        @Test
        void scrollsByEveryUnitWithinRange() {
            try (TestApp t = TestApp.create(10, 10)) {
                ScrollBarRenderable bar = bar(t);
                List<Integer> changes = new ArrayList<>();
                bar.onChange((cx, position) -> changes.add(position));
                bar.scrollBy(1, ScrollUnit.VIEWPORT);
                assertEquals(10, bar.scrollPosition());
                bar.scrollBy(0.5, ScrollUnit.CONTENT);
                assertEquals(60, bar.scrollPosition());
                bar.scrollStep(3).scrollBy(2, ScrollUnit.STEP);
                assertEquals(66, bar.scrollPosition());
                bar.scrollBy(-1, ScrollUnit.ABSOLUTE);
                assertEquals(65, bar.scrollPosition());
                bar.scrollPosition(1000);
                assertEquals(90, bar.scrollPosition());
                bar.scrollBy(-5, ScrollUnit.CONTENT);
                assertEquals(0, bar.scrollPosition());
                bar.scrollBy(-1, ScrollUnit.ABSOLUTE);
                t.runPending();
                assertEquals(List.of(10, 60, 66, 65, 90, 0), changes);

                // A smaller content pulls the position in.
                bar.scrollPosition(90).scrollSize(50);
                assertEquals(40, bar.scrollPosition());
            }
        }

        @Test
        void showsOnlyWhileTheContentOverflowsUnlessToldOtherwise() {
            try (TestApp t = TestApp.create(10, 10)) {
                ScrollBarRenderable bar = mount(t, new ScrollBarRenderable(t.app(), Orientation.HORIZONTAL));
                assertFalse(bar.isVisible());
                bar.viewportSize(10).scrollSize(20);
                assertTrue(bar.isVisible());
                bar.scrollSize(5);
                assertFalse(bar.isVisible());
                bar.visible(true);
                assertTrue(bar.isVisible());
                bar.scrollSize(4);
                assertTrue(bar.isVisible());
                bar.resetVisibilityControl();
                assertFalse(bar.isVisible());
                assertEquals(Orientation.HORIZONTAL, bar.orientation());
                assertEquals(ArrowDirection.LEFT, bar.startArrow().direction());
            }
        }

        @Test
        void arrowsScrollAndRepeatWhileHeld() {
            try (TestApp t = TestApp.create(10, 10)) {
                ScrollBarRenderable bar = bar(t).showArrows(true).scrollPosition(50);
                t.render();
                assertTrue(bar.startArrow().isVisible());
                t.mouseDown(0, 0);
                assertEquals(45, bar.scrollPosition());
                t.advanceTime(Duration.ofMillis(500));
                assertEquals(43, bar.scrollPosition());
                t.advanceTime(Duration.ofMillis(200));
                assertEquals(41, bar.scrollPosition());
                t.mouseUp(0, 0);
                t.advanceTime(Duration.ofSeconds(1));
                assertEquals(41, bar.scrollPosition());

                t.mouseDown(0, 9);
                assertEquals(46, bar.scrollPosition());
                t.mouseUp(0, 9);
            }
        }

        @Test
        void dragsTheThumbAndScrollsByKey() {
            try (TestApp t = TestApp.create(10, 10)) {
                ScrollBarRenderable bar = bar(t);
                List<Integer> changes = new ArrayList<>();
                bar.onChange((cx, position) -> changes.add(position));
                t.render();
                t.drag(0, 0, 0, 9);
                assertEquals(90, bar.scrollPosition());
                t.drag(0, 9, 0, 0);
                assertEquals(0, bar.scrollPosition());
                assertFalse(changes.isEmpty());

                bar.focusable(true).focus();
                t.pressKey("down");
                assertEquals(2, bar.scrollPosition());
                t.pressKey("j");
                assertEquals(4, bar.scrollPosition());
                t.pressKey("pagedown");
                assertEquals(9, bar.scrollPosition());
                t.pressKey("end");
                assertEquals(90, bar.scrollPosition());
                t.pressKey("home");
                assertEquals(0, bar.scrollPosition());
            }
        }
    }

    // ---- ScrollBoxRenderable --------------------------------------------------------------------------------------

    @Nested
    class ScrollBoxes {
        private ScrollBoxRenderable filled(TestApp t, int width, int height, int rows) {
            ScrollBoxRenderable box = mount(t, new ScrollBoxRenderable(t.app()).size(width, height));
            for (int i = 0; i < rows; i++) {
                box.add(new TextRenderable(t.app(), "row " + i));
            }
            return box;
        }

        @Test
        void hasBoxBordersAndTitles() {
            try (TestApp t = TestApp.create(20, 6)) {
                ScrollBoxRenderable box = filled(t, 20, 6, 10).border(true).title("Logs").bottomTitle("end");
                t.render();
                assertTrue(row(t, 0).contains("Logs"), row(t, 0));
                assertTrue(row(t, 5).contains("end"), row(t, 5));
                assertTrue(row(t, 1).contains("row 0"), row(t, 1));
                assertTrue(box.isViewportCulling());
                box.viewportCulling(false);
                t.render();
                assertFalse(box.isViewportCulling());
                assertTrue(row(t, 1).contains("row 0"), row(t, 1));
            }
        }

        @Test
        void dragsAndPressesTheScrollBar() {
            try (TestApp t = TestApp.create(20, 10)) {
                ScrollBoxRenderable box = filled(t, 20, 10, 50);
                t.render();
                ScrollBarState bar = box.scrollState().verticalBar();
                assertTrue(bar.visible());
                int x = (int) bar.track()[0];
                int bottom = (int) (bar.track()[1] + bar.track()[3] - 1);
                t.mouseDown(x, bottom);
                assertEquals(box.maxScrollTop(), box.scrollTop());
                t.mouseDrag(x, 0);
                assertEquals(0, box.scrollTop());
                t.mouseDrag(x, 5);
                double middle = box.scrollTop();
                assertTrue(middle > 0 && middle < box.maxScrollTop(), "scrollTop " + middle);
                t.mouseUp(x, 5);
                t.mouseDrag(x, 0);
                assertEquals(middle, box.scrollTop());
            }
        }

        @Test
        void arrowsScrollWhenShown() {
            try (TestApp t = TestApp.create(20, 10)) {
                ScrollBoxRenderable box = filled(t, 20, 10, 50).showArrows(true);
                t.render();
                ScrollBarState bar = box.scrollState().verticalBar();
                assertTrue(bar.endArrow()[3] > 0);
                t.mouseDown((int) bar.endArrow()[0], (int) bar.endArrow()[1]);
                assertEquals(5, box.scrollTop());
                t.advanceTime(Duration.ofMillis(500));
                assertEquals(7, box.scrollTop());
                t.mouseUp((int) bar.endArrow()[0], (int) bar.endArrow()[1]);
                t.advanceTime(Duration.ofSeconds(1));
                assertEquals(7, box.scrollTop());
                assertTrue(box.hasVerticalScrollBarArrows());
            }
        }

        @Test
        void accelerationGrowsQuickWheelSteps() {
            try (TestApp t = TestApp.create(20, 10)) {
                ScrollBoxRenderable linear = filled(t, 20, 10, 500);
                t.render();
                for (int i = 0; i < 6; i++) {
                    t.scroll(2, 2, 1);
                    t.advanceTime(Duration.ofMillis(20));
                }
                assertEquals(18, linear.scrollTop());

                linear.scrollTo(0, 0).scrollAcceleration(ScrollAcceleration.macOS());
                for (int i = 0; i < 6; i++) {
                    t.scroll(2, 2, 1);
                    t.advanceTime(Duration.ofMillis(20));
                }
                assertTrue(linear.scrollTop() > 18, "scrollTop " + linear.scrollTop());
                assertTrue(linear.scrollAcceleration() instanceof ScrollAcceleration.MacOSScrollAccel);
            }
        }

        @Test
        void perAxisScrollBarsAndColors() {
            try (TestApp t = TestApp.create(20, 10)) {
                ScrollBoxRenderable box = filled(t, 20, 10, 50).verticalScrollBarColors("#ff0000", "#00ff00");
                Capture frame = t.render();
                ScrollBarState bar = box.scrollState().verticalBar();
                int x = (int) bar.track()[0];
                boolean red = false;
                boolean green = false;
                for (int y = 0; y < 10; y++) {
                    red |= RED.equals(frame.cell(x, y).fg()) || RED.equals(frame.cell(x, y).bg());
                    green |= GREEN.equals(frame.cell(x, y).fg()) || GREEN.equals(frame.cell(x, y).bg());
                }
                assertTrue(red && green);
                assertEquals(RED, box.verticalThumbColor());

                box.verticalScrollBarVisible(false);
                t.render();
                assertFalse(box.scrollState().verticalBar().visible());
                assertTrue(box.isHorizontalScrollBarVisible());
                box.viewportBg("#0000ff");
                assertEquals(Color.rgb(0, 0, 255), box.viewportBg());
            }
        }

        @Test
        void selectionPastTheEdgeScrolls() {
            try (TestApp t = TestApp.create(20, 12)) {
                BoxRenderable column = mount(t, new BoxRenderable(t.app()).column());
                column.add(new TextRenderable(t.app(), "header"));
                ScrollBoxRenderable box = new ScrollBoxRenderable(t.app()).size(20, 8);
                column.add(box);
                for (int i = 0; i < 50; i++) {
                    box.add(new TextRenderable(t.app(), "line " + i).selectable(true));
                }
                t.render();
                t.mouseDown(1, 2);
                t.mouseDrag(3, 5);
                assertTrue(t.app().isSelecting());
                assertFalse(box.isAutoScrolling());
                t.mouseDrag(3, 11);
                assertTrue(box.isAutoScrolling());
                for (int i = 0; i < 10; i++) {
                    t.advanceTime(Duration.ofMillis(50));
                    t.render();
                }
                assertTrue(box.scrollTop() > 0, "scrollTop " + box.scrollTop());
                t.mouseUp(3, 11);
                t.render();
                double stopped = box.scrollTop();
                t.advanceTime(Duration.ofMillis(500));
                t.render();
                assertEquals(stopped, box.scrollTop());
                assertFalse(box.isAutoScrolling());
            }
        }
    }

    // ---- InputRenderable --------------------------------------------------------------------------------------

    @Nested
    class Inputs {
        @Test
        void inputIsLiveAndChangeCommitsOnBlur() {
            try (TestApp t = TestApp.create(30, 3)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(30));
                InputRenderable other = mount(t, new InputRenderable(t.app()).width(30));
                List<String> inputs = new ArrayList<>();
                List<String> changes = new ArrayList<>();
                List<String> contents = new ArrayList<>();
                input.onInput((cx, text) -> inputs.add(text));
                input.onChange((cx, text) -> changes.add(text));
                input.onContentChange(cx -> contents.add(input.value()));
                t.type("ab");
                assertEquals(List.of("a", "ab"), inputs);
                assertEquals(List.of("a", "ab"), contents);
                assertEquals(List.of(), changes);
                t.pressKey("ctrl+-");
                assertEquals("a", input.value());
                assertEquals("a", inputs.getLast());

                other.focus();
                t.runPending();
                assertEquals(List.of("a"), changes);
                input.focus();
                other.focus();
                t.runPending();
                assertEquals(List.of("a"), changes);
            }
        }

        @Test
        void submitHonorsMinLength() {
            try (TestApp t = TestApp.create(30, 3)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(30).minLength(3));
                List<String> submits = new ArrayList<>();
                List<String> changes = new ArrayList<>();
                input.onSubmit((cx, text) -> submits.add(text));
                input.onChange((cx, text) -> changes.add(text));
                t.type("ab");
                t.pressKey("return");
                assertEquals(List.of(), submits);
                t.type("c");
                t.pressKey("return");
                assertEquals(List.of("abc"), submits);
                assertEquals(List.of("abc"), changes);
                assertEquals(3, input.minLength());
                assertThrows(IllegalArgumentException.class, () -> input.maxLength(5).minLength(6));
            }
        }

        @Test
        void customKeyBindings() {
            try (TestApp t = TestApp.create(30, 3)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(30));
                List<String> submits = new ArrayList<>();
                input.onSubmit((cx, text) -> submits.add(text));
                input.keyBindings(List.of(KeyBinding.unbind("return"), KeyBinding.of("ctrl+s", TextareaAction.SUBMIT),
                        KeyBinding.of("ctrl+x", TextareaAction.DELETE_LINE)));
                t.type("hi");
                t.pressKey("return");
                assertEquals(List.of(), submits);
                t.pressKey("ctrl+s");
                assertEquals(List.of("hi"), submits);
                t.pressKey("ctrl+x");
                assertEquals("", input.value());
                assertTrue(InputRenderable.defaultInputKeyBindings().stream()
                        .anyMatch(binding -> binding.name().equals("kpenter")));
            }
        }

        @Test
        void suspendedTraitsOnlyType() {
            try (TestApp t = TestApp.create(30, 3)) {
                InputRenderable input = focused(t, new InputRenderable(t.app()).width(30));
                List<EditorTraits> heard = new ArrayList<>();
                input.onTraitsChange((cx, traits) -> heard.add(traits));
                t.type("abc");
                input.traits(EditorTraits.NONE.withSuspend(true));
                t.pressKey("backspace");
                assertEquals("abc", input.value());
                t.runPending();
                assertEquals(1, heard.size());
                assertTrue(input.traits().suspend());
            }
        }
    }

    // ---- TextareaRenderable -----------------------------------------------------------------------------------

    @Nested
    class Textareas {
        @Test
        void styledPlaceholder() {
            try (TestApp t = TestApp.create(20, 3)) {
                TextareaRenderable area = mount(t, new TextareaRenderable(t.app()).size(20, 3)
                        .placeholderColor(GREEN));
                area.placeholder(StyledText.of(Span.of("Hi", RED), " there"));
                Capture frame = t.render();
                assertEquals("Hi there", row(t, 0));
                assertEquals(RED, frame.cell(0, 0).fg());
                assertEquals(GREEN, frame.cell(3, 0).fg());
                assertEquals("Hi there", area.placeholder());
                area.placeholder(List.of(Span.plain("plain")));
                t.render();
                assertEquals("plain", row(t, 0));
            }
        }

        @Test
        void extmarksFollowEditsUndoAndRedo() {
            try (TestApp t = TestApp.create(30, 3)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "hello world").size(30, 3));
                t.pressKey("home");
                t.type("ab");
                ExtmarksController marks = area.extmarks();
                int id = marks.create(8, 13);
                t.pressKey("home");
                t.type("XX");
                assertEquals(10, marks.get(id).start());
                assertEquals(15, marks.get(id).end());
                // Each typed character is an undo step.
                t.pressKey("ctrl+z");
                assertEquals("Xabhello world", area.text());
                assertEquals(9, marks.get(id).start());
                t.pressKey("ctrl+z");
                assertEquals("abhello world", area.text());
                assertEquals(8, marks.get(id).start());
                t.pressKey("ctrl+y");
                t.pressKey("ctrl+y");
                assertEquals("XXabhello world", area.text());
                assertEquals(10, marks.get(id).start());
                assertEquals(15, marks.get(id).end());
                // Undoing past the marks' creation is undoing to before there were any.
                for (int i = 0; i < 4; i++) {
                    t.pressKey("ctrl+z");
                }
                assertEquals("hello world", area.text());
            }
        }

        @Test
        void virtualExtmarksAreSkippedAndDeletedWhole() {
            try (TestApp t = TestApp.create(30, 3)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "hello world").size(30, 3));
                ExtmarksController marks = area.extmarks();
                marks.create(ExtmarksController.Options.range(0, 5).virtual(true));
                area.cursorOffset(5);
                t.pressKey("left");
                assertEquals(0, area.cursorOffset());
                area.cursorOffset(5);
                t.pressKey("backspace");
                assertEquals(" world", area.text());
                assertTrue(marks.getAll().isEmpty());
            }
        }

        @Test
        void syntaxStyleHighlights() {
            try (TestApp t = TestApp.create(30, 3)) {
                SyntaxStyle style = SyntaxStyle.create(t.app().context());
                int keyword = style.register("keyword", RED, null, Attributes.NONE);
                TextareaRenderable area = mount(t, new TextareaRenderable(t.app(), "let x\nlet y").size(30, 3)
                        .syntaxStyle(style));
                area.addHighlight(0, 0, 3, keyword, 1, 7).addHighlightByCharRange(5, 8, keyword, 1, 8);
                Capture frame = t.render();
                assertEquals(RED, frame.cell(0, 0).fg());
                assertNotEquals(RED, frame.cell(4, 0).fg());
                assertEquals(RED, frame.cell(0, 1).fg());
                area.removeHighlightsByRef(7);
                frame = t.render();
                assertNotEquals(RED, frame.cell(0, 0).fg());
                assertEquals(RED, frame.cell(0, 1).fg());
                area.clearHighlights();
                frame = t.render();
                assertNotEquals(RED, frame.cell(0, 1).fg());
                assertEquals(style, area.syntaxStyle());
            }
        }

        @Test
        void providesLineInfo() {
            try (TestApp t = TestApp.create(10, 4)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "a\nbb\ncccccccccccccc")
                        .size(10, 4));
                LineInfoProvider provider = area;
                t.render();
                assertEquals(3, provider.lineCount());
                assertEquals(4, provider.virtualLineCount());
                LineInfo info = provider.lineInfo();
                assertEquals(4, info.lineSources().length);
                assertEquals(2, info.lineSources()[3]);
                assertEquals(2, info.lineWidthCols()[1]);
                int[] fired = {0};
                provider.addLineInfoChangeListener(() -> fired[0]++);
                t.type("x");
                assertTrue(fired[0] > 0);
                assertEquals(0, provider.scrollY());
            }
        }

        @Test
        void keyBindingsAndDefaults() {
            try (TestApp t = TestApp.create(30, 3)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "one two").size(30, 3));
                t.pressKey("ctrl+a");
                assertEquals(0, area.cursorOffset());
                assertEquals("", area.selectedText());
                t.pressKey("super+a");
                assertEquals("one two", area.selectedText());
                area.keyBindings(List.of(KeyBinding.of("ctrl+a", TextareaAction.SELECT_ALL)));
                t.pressKey("end");
                t.pressKey("ctrl+a");
                assertEquals("one two", area.selectedText());
                t.pressKey("end");
                t.pressKey("meta+backspace");
                assertEquals("one ", area.text());
                assertTrue(TextareaRenderable.defaultTextareaKeyBindings().size() > 60);
            }
        }

        @Test
        void conveniences() {
            try (TestApp t = TestApp.create(30, 4)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "zero\none two three\nend")
                        .size(30, 4));
                List<String> inputs = new ArrayList<>();
                area.onInput((cx, text) -> inputs.add(text));
                assertEquals("zero\none two three\nend", area.plainText());
                area.gotoLine(2).deleteLine();
                assertEquals("zero\none two three", area.text());
                area.gotoBufferEnd().deleteWordBackward();
                assertEquals("zero\none two ", area.text());
                area.gotoLine(1).deleteWordForward();
                assertEquals("zero\ntwo ", area.text());
                area.replaceText("new text");
                assertEquals("new text", area.text());
                area.undo();
                assertEquals("zero\ntwo ", area.text());
                area.clear();
                assertEquals("", area.text());
                t.runPending();
                assertEquals(List.of("zero\none two three", "zero\none two ", "zero\ntwo ", "new text", "zero\ntwo ",
                        ""), inputs);
                area.tabIndicator("→").tabIndicatorColor("#ff0000").scrollSpeed(30)
                        .selectionOccupancy(SelectionOccupancy.BOUNDARY).selectionBg("#00ff00");
                assertEquals(30, area.scrollSpeed());
                assertEquals(SelectionOccupancy.BOUNDARY, area.selectionOccupancy());
            }
        }

        @Test
        void selectionUsesTheAppColorsUnlessSet() {
            try (TestApp t = TestApp.create(30, 3)) {
                TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "hello").size(30, 3));
                area.selectAll();
                Capture frame = t.render();
                assertEquals(t.app().selectionBg(), frame.cell(0, 0).bg());
                area.selectionBg(RED);
                area.selectAll();
                frame = t.render();
                assertEquals(RED, frame.cell(0, 0).bg());
            }
        }
    }

    // ---- SelectRenderable ---------------------------------------------------------------------------------

    @Nested
    class Selects {
        private SelectRenderable select(TestApp t) {
            return focused(t, new SelectRenderable(t.app()).size(30, 10)
                    .options(List.of(SelectOption.of("one", "first"), SelectOption.of("two", "second"),
                            SelectOption.of("three", "third"))));
        }

        @Test
        void defaultsAndEnterOnly() {
            try (TestApp t = TestApp.create(30, 10)) {
                SelectRenderable select = select(t);
                assertFalse(select.isShowScrollIndicator());
                List<String> chosen = new ArrayList<>();
                List<String> changes = new ArrayList<>();
                select.onSelect((cx, index, option) -> chosen.add(index + ":" + option.name()));
                select.onChange((cx, index, option) -> changes.add(index + ":" + option.name()));
                t.pressKey("down");
                assertEquals(List.of("1:two"), changes);
                t.type(" ");
                assertEquals(List.of(), chosen);
                t.pressKey("return");
                assertEquals(List.of("1:two"), chosen);
                t.pressKey("up");
                t.pressKey("up");
                assertEquals(List.of("1:two", "0:one"), changes);
            }
        }

        @Test
        void fastMovesFollowWrapping() {
            try (TestApp t = TestApp.create(30, 10)) {
                SelectRenderable select = select(t).fastScrollStep(2);
                t.pressKey("shift+down");
                assertEquals(2, select.selectedIndex());
                t.pressKey("shift+down");
                assertEquals(2, select.selectedIndex());
                select.wrapSelection(true);
                t.pressKey("shift+down");
                assertEquals(0, select.selectedIndex());
                t.pressKey("up");
                assertEquals(2, select.selectedIndex());
            }
        }

        @Test
        void drawsNamesInAFont() {
            try (TestApp t = TestApp.create(40, 20)) {
                SelectRenderable select = select(t).showDescription(false).size(40, 20).font(AsciiFont.TINY);
                t.render();
                int lines = AsciiFont.TINY.lines();
                assertNotNull(select.font());
                assertFalse(row(t, lines - 1).isBlank());
                t.click(5, lines);
                assertEquals(1, select.selectedIndex());
                select.font("block");
                assertEquals(AsciiFont.BLOCK.lines(), select.font().lines());
            }
        }

        @Test
        void customKeyBindings() {
            try (TestApp t = TestApp.create(30, 10)) {
                SelectRenderable select = select(t);
                select.keyBindings(List.of(KeyBinding.of("n", SelectAction.MOVE_DOWN), KeyBinding.unbind("j"),
                        KeyBinding.of("space", SelectAction.SELECT_CURRENT)));
                List<Integer> chosen = new ArrayList<>();
                select.onSelect((cx, index, option) -> chosen.add(index));
                t.type("n");
                assertEquals(1, select.selectedIndex());
                t.type("j");
                assertEquals(1, select.selectedIndex());
                t.type(" ");
                assertEquals(List.of(1), chosen);
                select.selectedFg("#ff0000").selectedBg("#00ff00");
                Capture frame = t.render();
                assertEquals(GREEN, frame.cell(0, 2).bg());
            }
        }
    }

    // ---- TabSelectRenderable ------------------------------------------------------------------------------

    @Nested
    class TabSelects {
        private TabSelectRenderable tabs(TestApp t) {
            return mount(t, new TabSelectRenderable(t.app()).width(40).tabWidth(10)
                    .options(List.of(SelectOption.of("one", "first"), SelectOption.of("two", "second"),
                            SelectOption.of("three", "third"))));
        }

        @Test
        void defaultsAndEnterOnly() {
            try (TestApp t = TestApp.create(40, 5)) {
                TabSelectRenderable tabs = tabs(t).focus();
                t.render();
                assertTrue(tabs.isShowDescription());
                assertEquals(3, tabs.layout().intHeight());
                assertTrue(row(t, 2).contains("first"), row(t, 2));
                List<String> chosen = new ArrayList<>();
                List<String> changes = new ArrayList<>();
                tabs.onSelect((cx, index, option) -> chosen.add(index + ":" + option.name()));
                tabs.onChange((cx, index, option) -> changes.add(index + ":" + option.name()));
                t.pressKey("right");
                t.type("]");
                assertEquals(List.of("1:two", "2:three"), changes);
                t.type(" ");
                assertEquals(List.of(), chosen);
                t.pressKey("return");
                assertEquals(List.of("2:three"), chosen);
            }
        }

        @Test
        void focusedColors() {
            try (TestApp t = TestApp.create(40, 5)) {
                TabSelectRenderable tabs = tabs(t).focusedBg("#ff0000").focusedFg("#00ff00");
                Capture frame = t.render();
                assertNotEquals(RED, frame.cell(15, 0).bg());
                tabs.focus();
                frame = t.render();
                assertEquals(RED, frame.cell(15, 0).bg());
                assertEquals(GREEN, frame.cell(11, 0).fg());
                tabs.blur();
                frame = t.render();
                assertNotEquals(RED, frame.cell(15, 0).bg());
            }
        }

        @Test
        void customKeyBindings() {
            try (TestApp t = TestApp.create(40, 5)) {
                TabSelectRenderable tabs = tabs(t).focus();
                tabs.keyBindings(List.of(KeyBinding.of("l", TabSelectAction.MOVE_RIGHT),
                        KeyBinding.of("h", TabSelectAction.MOVE_LEFT)));
                t.type("l");
                t.type("l");
                assertEquals(2, tabs.selectedIndex());
                t.type("h");
                assertEquals(1, tabs.selectedIndex());
                tabs.wrapSelection(true);
                t.type("h");
                t.type("h");
                assertEquals(2, tabs.selectedIndex());
            }
        }
    }

    @Test
    void reviewRegressionsAreFixed() {
        try (TestApp t = TestApp.create(30, 6)) {
            // ScrollBox.insertBefore inserts before anchor in content.
            ScrollBoxRenderable box = mount(t, new ScrollBoxRenderable(t.app()).size(20, 4));
            TextRenderable first = new TextRenderable(t.app(), "first");
            TextRenderable second = new TextRenderable(t.app(), "second");
            TextRenderable middle = new TextRenderable(t.app(), "middle");
            box.add(first).add(second).insertBefore(middle, second);
            assertEquals(List.of(first, middle, second), box.content().children());

            // Textarea mouse drag selection anchors where pressed (not (0, 0)).
            TextareaRenderable area = focused(t, new TextareaRenderable(t.app(), "hello world").size(20, 2));
            box.detach();
            t.render();
            t.mouseDown(6, 0);
            t.mouseDrag(10, 0);
            t.mouseUp(10, 0);
            assertEquals("world", area.selectedText());

            // SelectRenderable focusedBg(Color.TRANSPARENT) overrides opaque bg.
            area.detach();
            SelectRenderable select = mount(t, new SelectRenderable(t.app()).size(20, 4)
                    .options("one").bg(RED).focusedBg(Color.TRANSPARENT));
            assertEquals(RED, t.render().cell(15, 3).bg());
            select.focus();
            assertNotEquals(RED, t.render().cell(15, 3).bg());
        }
    }
}
