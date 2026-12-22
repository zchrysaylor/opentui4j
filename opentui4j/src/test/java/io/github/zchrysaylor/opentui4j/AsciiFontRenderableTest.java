package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont.Metrics;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont.Segment;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFontRenderable;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** ASCII font renderables: painting, sizing to the text, and mouse selection of whole characters. */
class AsciiFontRenderableTest {
    private static final Color RED = Color.rgb(255, 0, 0);
    private static final Color GREEN = Color.rgb(0, 255, 0);
    private static final Color BLUE = Color.rgb(0, 0, 255);
    private static final Color YELLOW = Color.rgb(255, 255, 0);
    private static final int LEFT = 3;
    private static final int TOP = 2;

    /** Every glyph is three by two with a blank bottom middle cell, so character {@code i} starts at column 4i. */
    private static final AsciiFont GRID = AsciiFont.of("test", 2, 2, 1, List.of(), Map.of(
            'A', new String[] {"aa<c2>a</c2>", "a <c2>a</c2>"},
            'B', new String[] {"bb<c2>b</c2>", "b <c2>b</c2>"},
            'C', new String[] {"cc<c2>c</c2>", "c <c2>c</c2>"},
            'D', new String[] {"dd<c2>d</c2>", "d <c2>d</c2>"},
            ' ', new String[] {"   ", "   "}));

    /** Adds {@code text} in the test font at ({@link #LEFT}, {@link #TOP}) and lays it out. */
    private static AsciiFontRenderable place(TestApp test, String text) {
        AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), text, GRID)
                .margin(Edge.LEFT, LEFT).margin(Edge.TOP, TOP);
        test.root().column().add(renderable);
        test.render();
        return renderable;
    }

    /** Drags between local cells of a renderable that {@link #place} added. */
    private static void drag(TestApp test, int fromX, int fromY, int toX, int toY) {
        test.drag(LEFT + fromX, TOP + fromY, LEFT + toX, TOP + toY);
    }

    private static void assertSize(Metrics expected, AsciiFontRenderable renderable) {
        assertEquals(expected, new Metrics(renderable.layout().intWidth(), renderable.layout().intHeight()));
    }

    /** Checks every cell of {@code text} drawn at the screen's top-left corner. */
    private static void assertDrawn(Capture capture, AsciiFont font, String text, List<Color> colors) {
        int[] positions = font.characterPositions(text);
        for (int i = 0; i < text.length(); i++) {
            for (int row = 0; row < font.lines(); row++) {
                int x = positions[i];
                for (Segment segment : font.glyph(text.charAt(i)).lines().get(row)) {
                    for (char ch : segment.text().toCharArray()) {
                        String at = font.name() + " @" + x + "," + row;
                        assertEquals(String.valueOf(ch), capture.cell(x, row).symbol(), at);
                        if (ch != ' ') {
                            assertEquals(colors.get(segment.colorIndex()), capture.cell(x, row).fg(), at);
                        }
                        x++;
                    }
                }
            }
        }
    }

    // ---- rendering --------------------------------------------------------------------------------------------------

    @Test
    void defaultsToTinyInTheThemeForeground() {
        try (TestApp test = TestApp.create(40, 4)) {
            AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), "Hello");
            Color foreground = test.app().theme().foreground();
            assertEquals("Hello", renderable.text());
            assertSame(AsciiFont.TINY, renderable.font());
            assertEquals(List.of(foreground), renderable.colors());
            assertEquals(Color.TRANSPARENT, renderable.backgroundColor());
            assertTrue(renderable.isSelectable());
            assertNull(renderable.selectionBg());
            assertNull(renderable.selectionFg());
            assertFalse(renderable.hasSelection());
            assertNull(renderable.selectedText());
            test.root().add(renderable);
            assertDrawn(test.render(), AsciiFont.TINY, "Hello", List.of(foreground));
        }
    }

    @Test
    void rendersEveryFontWithItsColors() {
        for (AsciiFont font : List.of(AsciiFont.TINY, AsciiFont.BLOCK, AsciiFont.SHADE, AsciiFont.SLICK,
                AsciiFont.HUGE, AsciiFont.GRID, AsciiFont.PALLET)) {
            Metrics size = font.measure("Hi 5");
            try (TestApp test = TestApp.create(size.width() + 2, size.height() + 1)) {
                AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), "Hi 5", font).colors(RED, BLUE);
                test.root().add(renderable);
                assertDrawn(test.render(), font, "Hi 5", List.of(RED, BLUE));
                assertSize(size, renderable);

                renderable.color(GREEN);
                assertDrawn(test.render(), font, "Hi 5", List.of(GREEN, GREEN));
            }
        }
    }

    @Test
    void colorsAreCopiedAndResetToTheTheme() {
        try (TestApp test = TestApp.create(20, 4)) {
            AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), "A");
            List<Color> theme = List.of(test.app().theme().foreground());
            List<Color> mine = new ArrayList<>(List.of(RED, BLUE));
            assertSame(renderable, renderable.colors(mine));
            mine.clear();
            assertEquals(List.of(RED, BLUE), renderable.colors());
            assertThrows(UnsupportedOperationException.class, () -> renderable.colors().add(GREEN));

            assertEquals(theme, renderable.colors(List.of()).colors());
            assertEquals(theme, renderable.color(RED).colors((List<Color>) null).colors());
            assertEquals(theme, renderable.color(RED).colors((Color[]) null).colors());
            assertEquals(List.of(RED), renderable.color(RED).colors());
            assertEquals(theme, renderable.color(null).colors());
        }
    }

    @Test
    void transparentBackgroundKeepsTheParentsAndOpaqueCoversIt() {
        try (TestApp test = TestApp.create(12, 4)) {
            AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), "AB", GRID).color(RED);
            test.root().add(new BoxRenderable(test.app()).width(12).height(4).bg(BLUE).add(renderable));
            // Column 3 is letterspace, and (1, 1) is the hole inside A.
            for (int[] cell : new int[][] {{0, 0}, {1, 1}, {3, 0}, {4, 0}}) {
                assertEquals(BLUE, test.render().cell(cell[0], cell[1]).bg());
            }

            renderable.backgroundColor(GREEN);
            assertEquals(GREEN, renderable.backgroundColor());
            Capture capture = test.render();
            for (int y = 0; y < 2; y++) {
                for (int x = 0; x < 7; x++) {
                    assertEquals(GREEN, capture.cell(x, y).bg());
                }
            }
            assertEquals("aaa bbb", capture.row(0).stripTrailing());
            assertEquals(RED, capture.cell(0, 0).fg());
            assertEquals(BLUE, capture.cell(7, 0).bg());
            assertEquals(BLUE, capture.cell(0, 2).bg());

            renderable.backgroundColor((Color) null);
            assertEquals(Color.TRANSPARENT, renderable.backgroundColor());
            assertEquals(BLUE, test.render().cell(1, 1).bg());

            // bg(...) is a true alias for backgroundColor(...), and translucent backgrounds blend only once.
            renderable.bg(RED.withAlpha(128));
            assertEquals(RED.withAlpha(128), renderable.backgroundColor());
            Capture translucent = test.render();
            Color glyphBg = translucent.cell(0, 0).bg();
            Color blankBg = translucent.cell(1, 1).bg();
            assertEquals(blankBg, glyphBg, "glyph cells must not double-blend translucent backgrounds");
            assertTrue(glyphBg.r() > 0 && glyphBg.r() < 255, glyphBg.toString());
            assertTrue(glyphBg.b() > 0 && glyphBg.b() < 255, glyphBg.toString());
        }
    }

    // ---- sizing -----------------------------------------------------------------------------------------------------

    @Test
    void sizeFollowsTextAndFont() {
        try (TestApp test = TestApp.create(100, 20)) {
            AsciiFontRenderable renderable = new AsciiFontRenderable(test.app());
            test.root().add(renderable);
            test.render();
            assertEquals("", renderable.text());
            assertSize(new Metrics(1, 2), renderable);

            assertSame(renderable, renderable.text("Hello"));
            assertDrawn(test.render(), AsciiFont.TINY, "Hello", List.of(test.app().theme().foreground()));
            assertSize(AsciiFont.TINY.measure("Hello"), renderable);

            assertSame(renderable, renderable.font(AsciiFont.HUGE));
            test.render();
            assertSize(AsciiFont.HUGE.measure("Hello"), renderable);

            renderable.font("Shade").text("Hi");
            test.render();
            assertSame(AsciiFont.SHADE, renderable.font());
            assertSize(AsciiFont.SHADE.measure("Hi"), renderable);

            renderable.text(null);
            assertEquals("", test.render().text().strip());
            assertEquals("", renderable.text());
            assertSize(new Metrics(1, 8), renderable);

            assertThrows(NullPointerException.class, () -> renderable.font((AsciiFont) null));
            assertThrows(IllegalArgumentException.class, () -> renderable.font("nope"));
            assertSame(AsciiFont.SHADE, renderable.font());
        }
    }

    @Test
    void doesNotShrinkInANarrowParent() {
        try (TestApp test = TestApp.create(20, 4)) {
            AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), "ABCD", GRID);
            test.root().add(new BoxRenderable(test.app()).row().width(6).height(2).add(renderable));
            test.render();
            assertSize(GRID.measure("ABCD"), renderable);
        }
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    @Test
    void draggingSelectsWholeCharactersInEitherDirection() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            // Columns 4-7 are B and its letterspace; 8-11 are C.
            drag(test, 5, 0, 8, 1);
            assertEquals("BC", test.selectedText());
            assertEquals("BC", renderable.selectedText());
            assertEquals("BC", test.lastCopiedText());
            assertTrue(renderable.hasSelection());

            drag(test, 8, 1, 5, 0);
            assertEquals("BC", test.selectedText());
            drag(test, 4, 0, 7, 0);
            assertEquals("B", test.selectedText());
            drag(test, 0, 0, 14, 0);
            assertEquals("ABCD", test.selectedText());
            // Past the right edge is after the text.
            drag(test, 9, 0, 20, 0);
            assertEquals("CD", test.selectedText());
            drag(test, 5, 0, -2, 0);
            assertEquals("AB", test.selectedText());
        }
    }

    @Test
    void aClickOrReturningToTheAnchorSelectsNothing() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            test.click(LEFT + 5, TOP);
            assertFalse(renderable.hasSelection());
            assertNull(test.selectedText());

            test.app().resetClickStreak();
            test.mouseDown(LEFT + 5, TOP);
            test.mouseDrag(LEFT + 9, TOP);
            assertEquals("BC", renderable.selectedText());
            test.mouseDrag(LEFT + 5, TOP);
            assertFalse(renderable.hasSelection());
            test.mouseUp(LEFT + 5, TOP);
            assertNull(renderable.selectedText());
        }
    }

    @Test
    void draggingOutVerticallySelectsToTheTextsEnds() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            // From above to below, whatever the columns.
            for (int[] rows : new int[][] {{-1, 3}, {3, -1}}) {
                renderable.dispatchSelect(LEFT + 9, TOP + rows[0], LEFT + 5, TOP + rows[1], true, SelectionUnit.CELL);
                assertEquals("ABCD", renderable.selectedText());
            }
            // From the first and last characters through the app.
            drag(test, 1, 0, 1, 4);
            assertEquals("ABCD", test.selectedText());
            drag(test, 13, 1, 13, -2);
            assertEquals("ABCD", test.selectedText());
            // From the middle, reading order decides.
            drag(test, 5, 0, 5, 4);
            assertEquals("BCD", test.selectedText());
            drag(test, 5, 0, 5, -2);
            assertEquals("AB", test.selectedText());

            for (int row : new int[] {-1, 2}) {
                drag(test, 5, 0, 8, 0);
                assertTrue(renderable.hasSelection());
                renderable.dispatchSelect(LEFT, TOP + row, LEFT + 9, TOP + row, true, SelectionUnit.CELL);
                assertFalse(renderable.hasSelection());
            }
        }
    }

    @Test
    void doubleClickSelectsAWordAndTripleClickEverything() {
        try (TestApp test = TestApp.create(40, 8)) {
            place(test, "AB CD");
            test.doubleClick(LEFT + 5, TOP);
            assertEquals("AB", test.selectedText());
            test.doubleClick(LEFT + 13, TOP + 1);
            assertEquals("CD", test.selectedText());
            test.tripleClick(LEFT + 5, TOP);
            assertEquals("AB CD", test.selectedText());

            // Dragging after a double-click grows by words.
            test.app().resetClickStreak();
            test.mouseDown(LEFT, TOP);
            test.mouseUp(LEFT, TOP);
            test.mouseDown(LEFT, TOP);
            test.mouseDrag(LEFT + 13, TOP);
            assertEquals("AB CD", test.selectedText());
        }
    }

    @Test
    void wordsMatchTextRenderable() {
        String text = "ab_c  d1-e.. f(x) don't a/b, <c>";
        try (TestApp test = TestApp.create(160, 4)) {
            AsciiFontRenderable renderable = new AsciiFontRenderable(test.app(), text);
            test.root().column().add(new TextRenderable(test.app(), text), renderable);
            int[] positions = renderable.font().characterPositions(text);
            for (int i = 0; i < text.length(); i++) {
                test.doubleClick(i, 0);
                String expected = test.selectedText();
                test.doubleClick(positions[i], 1);
                assertEquals(expected, test.selectedText(), "index " + i);
                assertEquals(expected, renderable.selectedText(), "index " + i);
            }
        }
    }

    @Test
    void selectionIsHighlighted() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD").colors(RED, BLUE);
            Color plainBg = test.render().cell(LEFT, TOP).bg();
            drag(test, 5, 0, 8, 0);
            assertHighlight(test, test.app().theme().selectionForeground(), test.app().theme().selection(), plainBg);

            renderable.selectionBg(YELLOW);
            assertHighlight(test, test.app().theme().selectionForeground(), YELLOW, plainBg);
            renderable.selectionFg(GREEN);
            assertHighlight(test, GREEN, YELLOW, plainBg);
            renderable.selectionColors(new SelectionColors(YELLOW, GREEN));
            assertEquals(YELLOW, renderable.selectionFg());
            assertEquals(GREEN, renderable.selectionBg());
            assertHighlight(test, YELLOW, GREEN, plainBg);
            renderable.selectionColors(null);
            assertNull(renderable.selectionFg());
            assertNull(renderable.selectionBg());
            assertHighlight(test, test.app().theme().selectionForeground(), test.app().theme().selection(), plainBg);

            renderable.backgroundColor(GREEN).selectionColors(new SelectionColors(BLUE, YELLOW));
            assertHighlight(test, BLUE, YELLOW, GREEN);
        }
    }

    /** Checks "ABCD" with "BC" selected, drawn in red and blue: the highlight covers columns 4 to 11. */
    private static void assertHighlight(TestApp test, Color fg, Color bg, Color plainBg) {
        Capture capture = test.render();
        assertEquals("aaa bbb ccc ddd", capture.row(TOP).strip());
        assertEquals("a a b b c c d d", capture.row(TOP + 1).strip());
        assertNotEquals(bg, plainBg);
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 15; x++) {
                boolean selected = x >= 4 && x < 12;
                String at = x + "," + y;
                assertEquals(selected ? bg : plainBg, capture.cell(LEFT + x, TOP + y).bg(), at);
                if (!capture.cell(LEFT + x, TOP + y).symbol().equals(" ")) {
                    Color plain = x % 4 == 2 ? BLUE : RED;
                    assertEquals(selected ? fg : plain, capture.cell(LEFT + x, TOP + y).fg(), at);
                }
            }
        }
    }

    @Test
    void clearingRemovesTheHighlightAndForgetsTheDrag() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            Color plainBg = test.render().cell(LEFT + 5, TOP).bg();
            drag(test, 5, 0, 8, 0);
            assertNotEquals(plainBg, test.render().cell(LEFT + 5, TOP).bg());

            renderable.dispatchClearSelection();
            assertTrue(test.app().needsRender());
            assertFalse(renderable.hasSelection());
            assertNull(renderable.selectedText());
            assertEquals(plainBg, test.render().cell(LEFT + 5, TOP).bg());

            // Nothing left to clear, so nothing to paint; and new text must not revive the old drag.
            renderable.dispatchClearSelection();
            assertFalse(test.app().needsRender());
            renderable.text("DCBA");
            assertFalse(renderable.hasSelection());

            drag(test, 5, 0, 8, 0);
            assertEquals("CB", test.selectedText());
            test.app().clearSelection();
            assertFalse(renderable.hasSelection());
        }
    }

    @Test
    void unselectableTextIgnoresDrags() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            assertSame(renderable, renderable.selectable(false));
            assertFalse(renderable.isSelectable());
            drag(test, 0, 0, 13, 0);
            assertFalse(renderable.hasSelection());
            assertNull(test.selectedText());

            renderable.selectable(true);
            drag(test, 0, 0, 13, 0);
            assertEquals("ABCD", test.selectedText());
        }
    }

    @Test
    void changingTextOrFontUpdatesTheSelection() {
        try (TestApp test = TestApp.create(60, 14)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            drag(test, 5, 0, 13, 0);
            assertEquals("BCD", test.selectedText());

            renderable.text("DCBA");
            assertEquals("CBA", test.selectedText());
            // The focus is now past the end.
            renderable.text("DC");
            assertEquals("C", test.selectedText());
            // Both ends are past the end; painting must cope with no selection.
            renderable.text("D");
            assertNull(test.selectedText());
            assertEquals("ddd", test.render().row(TOP).strip());
            renderable.text("");
            assertNull(test.selectedText());
            test.render();
            // The drag still applies once the text reaches it again.
            renderable.text("AAAAA");
            assertEquals("AAA", test.selectedText());

            // HUGE glyphs are wider, so the same cells cover fewer characters.
            renderable.font(AsciiFont.HUGE);
            int[] positions = AsciiFont.HUGE.characterPositions("AAAAA");
            int first = positions[1] > 5 ? 0 : 1;
            int last = 0;
            while (positions[last + 1] <= 13) {
                last++;
            }
            assertEquals("A".repeat(last - first + 1), test.selectedText());
            test.render();
            assertTrue(renderable.hasSelection());
        }
    }

    @Test
    void aShorterFontClearsASelectionBelowIt() {
        try (TestApp test = TestApp.create(60, 14)) {
            AsciiFontRenderable renderable = place(test, "ABCD").font(AsciiFont.HUGE);
            test.render();
            drag(test, 0, 6, 12, 8);
            assertTrue(renderable.hasSelection());
            renderable.font(AsciiFont.TINY);
            assertFalse(renderable.hasSelection());
            assertNull(test.selectedText());
        }
    }

    @Test
    void destroyedRenderablesHaveNoSelectedText() {
        try (TestApp test = TestApp.create(30, 8)) {
            AsciiFontRenderable renderable = place(test, "ABCD");
            drag(test, 0, 0, 13, 0);
            renderable.destroy();
            assertNull(renderable.selectedText());
            assertNull(test.selectedText());
            renderable.dispatchSelect(0, 0, 20, 5, false, SelectionUnit.LINE);
            assertNull(renderable.selectedText());
        }
    }
}
