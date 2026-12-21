package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont.Glyph;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont.Metrics;
import io.github.zchrysaylor.opentui4j.renderable.AsciiFont.Segment;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** ASCII fonts: glyph tables, tag parsing, measuring, and drawing into buffers and painters. */
class AsciiFontTest {
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?.+-_=@#$%&()/:;,'\"";
    private static final List<AsciiFont> FONTS = List.of(
            AsciiFont.TINY, AsciiFont.BLOCK, AsciiFont.SHADE,
            AsciiFont.SLICK, AsciiFont.HUGE, AsciiFont.GRID, AsciiFont.PALLET);
    private static final Color BLACK = Color.rgb(0, 0, 0);
    private static final Color RED = Color.rgb(255, 0, 0);
    private static final Color BLUE = Color.rgb(0, 0, 255);

    /** Two rows, two colors: A is three wide, B is two wide, and there is no space glyph. */
    private static AsciiFont custom() {
        Map<Character, String[]> chars = new HashMap<>();
        chars.put('A', new String[] {"<c1>##</c1><c2>.</c2>", "# <c2>.</c2>"});
        chars.put('B', new String[] {"<c3>%</c3>%", "%%"});
        return AsciiFont.of("custom", 2, 2, 1, List.of(" ", " "), chars);
    }

    // ---- glyph tables -----------------------------------------------------------------------------------------------

    @Test
    void builtInGlyphsAreCompleteAndRectangular() {
        assertEquals(57, CHARS.length());
        for (AsciiFont font : FONTS) {
            assertEquals(font.lines(), font.letterspace().size(), font.name());
            Map<Glyph, Character> seen = new HashMap<>();
            for (char ch : CHARS.toCharArray()) {
                String label = font.name() + " '" + ch + "'";
                Glyph glyph = font.glyph(ch);
                assertNotNull(glyph, label);
                assertEquals(font.lines(), glyph.lines().size(), label);
                assertTrue(glyph.width() > 0, label);
                boolean blank = true;
                for (List<Segment> line : glyph.lines()) {
                    String row = String.join("", line.stream().map(Segment::text).toList());
                    assertEquals(glyph.width(), row.length(), label);
                    assertTrue(row.chars().allMatch(c -> c == ' ' || c >= 0x2500 && c <= 0x259F), label + ": " + row);
                    assertTrue(line.stream().allMatch(s -> s.colorIndex() < font.colorCount()), label);
                    blank &= row.isBlank();
                }
                assertEquals(ch == ' ', blank, label);
                assertNull(seen.put(glyph, ch), label + " looks like another character");
            }
        }
    }

    @Test
    void builtInFontsHaveTheirSizesAndNames() {
        assertEquals(List.of(2, 6, 8, 6, 11, 6, 6), FONTS.stream().map(AsciiFont::lines).toList());
        assertEquals(List.of(1, 2, 2, 2, 2, 2, 2), FONTS.stream().map(AsciiFont::colorCount).toList());
        for (AsciiFont font : FONTS) {
            assertEquals(1, font.letterspaceSize());
            assertSame(font, AsciiFont.byName(font.name()));
            assertSame(font, AsciiFont.byName(font.name().toUpperCase(Locale.ROOT)));
        }
        assertTrue(AsciiFont.findByName("nope").isEmpty());
        assertTrue(AsciiFont.findByName(null).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> AsciiFont.byName("nope"));
    }

    @Test
    void lowercaseUsesUppercaseGlyphs() {
        for (AsciiFont font : FONTS) {
            assertSame(font.glyph('Q'), font.glyph('q'));
            assertEquals(font.measure("HELLO"), font.measure("hello"));
            assertNull(font.glyph('~'));
            assertNull(font.glyph('é'));
        }
    }

    // ---- tags -------------------------------------------------------------------------------------------------------

    @Test
    void tagsSplitIntoColoredSegments() {
        assertEquals(List.of(), AsciiFont.parseTags(""));
        assertEquals(List.of(new Segment("plain", 0)), AsciiFont.parseTags("plain"));
        assertEquals(List.of(new Segment("a", 0)), AsciiFont.parseTags("<c1>a</c1>"));
        assertEquals(List.of(new Segment("b", 1)), AsciiFont.parseTags("<c2>b</c2>"));
        assertEquals(List.of(new Segment("z", 0)), AsciiFont.parseTags("<c0>z</c0>"));
        assertEquals(List.of(new Segment("z", 11)), AsciiFont.parseTags("<c12>z</c12>"));
        assertEquals(
                List.of(new Segment("x ", 0), new Segment("a", 0), new Segment("b ", 1), new Segment(" y", 0)),
                AsciiFont.parseTags("x <c1>a</c1><c2>b </c2> y"));
        assertEquals(List.of(), AsciiFont.parseTags("<c1></c1>"));
    }

    @Test
    void malformedTagsStayText() {
        for (String text : List.of("<", "<c", "<c1", "<c>a</c>", "<c1>a", "<c1>a</c2>", "a < b", "<c123456789>a")) {
            assertEquals(List.of(new Segment(text, 0)), AsciiFont.parseTags(text));
        }
        assertEquals(List.of(new Segment("<c1>", 0), new Segment("a", 1)), AsciiFont.parseTags("<c1><c2>a</c2>"));
    }

    // ---- measuring --------------------------------------------------------------------------------------------------

    @Test
    void measuresTextWithLetterspaceBetweenCharacters() {
        AsciiFont font = custom();
        assertEquals(new Metrics(0, 2), font.measure(""));
        assertEquals(new Metrics(3, 2), font.measure("A"));
        assertEquals(new Metrics(3 + 1 + 2, 2), font.measure("ab"));
        assertArrayEquals(new int[] {0}, font.characterPositions(""));
        assertArrayEquals(new int[] {0, 4, 7, 10}, font.characterPositions("ABA"));
        // Without a space glyph an unknown character is one cell, and still gets letterspace.
        assertArrayEquals(new int[] {0, 4, 6, 8}, font.characterPositions("A?B"));

        for (AsciiFont builtIn : FONTS) {
            assertEquals(new Metrics(0, builtIn.lines()), builtIn.measure(""));
            assertEquals(builtIn.measure("A B"), builtIn.measure("A~B"));
            for (String text : List.of("", "A", "~", "Hello, World", "a~b", CHARS)) {
                int[] positions = builtIn.characterPositions(text);
                assertEquals(text.length() + 1, positions.length);
                assertEquals(builtIn.measure(text).width(), positions[text.length()]);
            }
        }
    }

    @Test
    void coordinatesRoundToTheNearestCharacterBoundary() {
        AsciiFont font = custom();
        // A spans [0, 4) with midpoint 2; the final B spans [4, 6) with midpoint 5.
        int[] expected = {0, 0, 1, 1, 1, 2, 2};
        for (int x = 0; x < expected.length; x++) {
            assertEquals(expected[x], font.coordinateToCharacterIndex(x, "AB"), "x=" + x);
        }
        assertEquals(0, font.coordinateToCharacterIndex(-1, "AB"));
        assertEquals(2, font.coordinateToCharacterIndex(100, "AB"));
        // An odd width has its midpoint inside a cell: A alone spans [0, 3) with midpoint 1.5.
        assertEquals(0, font.coordinateToCharacterIndex(1, "A"));
        assertEquals(1, font.coordinateToCharacterIndex(2, "A"));
        assertEquals(0, font.coordinateToCharacterIndex(0, ""));
        assertEquals(0, font.coordinateToCharacterIndex(5, ""));
    }

    // ---- rendering --------------------------------------------------------------------------------------------------

    @Test
    void rendersGlyphsIntoABuffer() {
        try (Context context = Context.create()) {
            for (AsciiFont font : FONTS) {
                Metrics size = font.measure("OpenTUI");
                try (Buffer buffer = Buffer.create(context, size.width(), size.height(), WidthMethod.UNICODE)) {
                    buffer.clear(BLACK);
                    assertEquals(size, font.renderTo(buffer, "OpenTUI", 0, 0, List.of(RED, BLUE), null));
                    Capture capture = buffer.capture();
                    for (int row = 0; row < font.lines(); row++) {
                        assertEquals(expectedRow(font, "OpenTUI", row), capture.row(row), font.name());
                        int[] expectedColors = expectedColorIndices(font, "OpenTUI", row);
                        for (int x = 0; x < size.width(); x++) {
                            if (!capture.cell(x, row).symbol().equals(" ")) {
                                Color expectedFg = expectedColors[x] == 0 ? RED : BLUE;
                                assertEquals(expectedFg, capture.cell(x, row).fg(), font.name() + " @" + x + "," + row);
                                assertEquals(BLACK, capture.cell(x, row).bg());
                            }
                        }
                    }
                }
            }
        }
    }

    private static String expectedRow(AsciiFont font, String text, int row) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            out.append(i == 0 ? "" : " ".repeat(font.letterspaceSize()));
            font.glyph(text.charAt(i)).lines().get(row).forEach(segment -> out.append(segment.text()));
        }
        return out.toString();
    }

    private static int[] expectedColorIndices(AsciiFont font, String text, int row) {
        int[] indices = new int[font.measure(text).width()];
        int x = 0;
        for (int i = 0; i < text.length(); i++) {
            if (i > 0) {
                x += font.letterspaceSize();
            }
            for (Segment segment : font.glyph(text.charAt(i)).lines().get(row)) {
                for (int c = 0; c < segment.text().length(); c++) {
                    indices[x++] = segment.colorIndex();
                }
            }
        }
        return indices;
    }

    @Test
    void renderingBlendsAlphaAndKeepsBlankCells() {
        try (Context context = Context.create();
                Buffer buffer = Buffer.create(context, 6, 2, WidthMethod.UNICODE)) {
            buffer.clear(BLUE);
            buffer.drawText("......", 0, 1, RED, null, Attributes.NONE);
            custom().renderTo(buffer, "A", 0, 0, RED.withAlpha(128), RED.withAlpha(128));
            Capture capture = buffer.capture();
            assertEquals("##.   ", capture.row(0));
            // Row 1 of A is "# .": its blank keeps the dot below it.
            assertEquals("#.....", capture.row(1));
            for (Color blended : List.of(capture.cell(0, 0).fg(), capture.cell(0, 0).bg())) {
                assertTrue(blended.r() > 0 && blended.r() < 255, blended.toString());
                assertTrue(blended.b() > 0 && blended.b() < 255, blended.toString());
            }
            assertEquals(BLUE, capture.cell(1, 1).bg());
        }
    }

    @Test
    void setCellReplacesWhereSetCellBlendBlends() {
        try (Context context = Context.create();
                Buffer buffer = Buffer.create(context, 2, 1, WidthMethod.UNICODE)) {
            buffer.clear(BLUE);
            buffer.setCell(0, 0, 'x', RED, Color.TRANSPARENT, Attributes.NONE);
            buffer.setCellBlend(1, 0, 'x', RED, Color.TRANSPARENT, Attributes.NONE);
            Capture capture = buffer.capture();
            assertEquals("xx", capture.row(0));
            assertEquals(Color.TRANSPARENT, capture.cell(0, 0).bg());
            assertEquals(BLUE, capture.cell(1, 0).bg());
            assertEquals(RED, capture.cell(1, 0).fg());
        }
    }

    @Test
    void colorsFallBack() {
        try (Context context = Context.create();
                Buffer buffer = Buffer.create(context, 3, 2, WidthMethod.UNICODE)) {
            AsciiFont font = custom();
            buffer.clear(BLACK);
            // The second color is missing, so the first draws those segments.
            font.renderTo(buffer, "A", 0, 0, List.of(RED), null);
            assertEquals(RED, buffer.capture().cell(2, 0).fg());
            font.renderTo(buffer, "A", 0, 0, List.of(), null);
            assertEquals(Color.WHITE, buffer.capture().cell(0, 0).fg());
            font.renderTo(buffer, "A", 0, 0, (List<Color>) null, null);
            assertEquals(Color.WHITE, buffer.capture().cell(2, 0).fg());
            font.renderTo(buffer, "A", 0, 0, (Color) null, null);
            assertEquals(Color.WHITE, buffer.capture().cell(0, 0).fg());
        }
    }

    @Test
    void renderingIsCutOffAtTheBuffersEdges() {
        try (Context context = Context.create();
                Buffer buffer = Buffer.create(context, 5, 2, WidthMethod.UNICODE)) {
            AsciiFont font = custom();
            Metrics full = font.measure("ABA");
            buffer.clear(BLACK);
            assertEquals(full, font.renderTo(buffer, "ABA", -1, -1, RED, null));
            assertEquals(" . %%", buffer.capture().row(0));
            assertEquals("     ", buffer.capture().row(1));

            buffer.clear(BLACK);
            assertEquals(full, font.renderTo(buffer, "ABA", 3, 1, RED, null));
            assertEquals("     ", buffer.capture().row(0));
            assertEquals("   ##", buffer.capture().row(1));

            buffer.clear(BLACK);
            for (int[] at : new int[][] {{5, 0}, {0, 2}, {-100, 0}, {0, -100}}) {
                assertEquals(full, font.renderTo(buffer, "ABA", at[0], at[1], RED, null));
            }
            assertEquals("\n", buffer.capture().text());
        }
    }

    @Test
    void rendersThroughAPainterInLocalCoordinates() {
        try (TestApp test = TestApp.create(9, 4)) {
            Metrics[] drawn = new Metrics[1];
            test.root().add(new CustomRenderable(test.app(), painter -> {
                painter.clear(BLACK);
                drawn[0] = custom().renderTo(painter, "ABA", -1, 1, List.of(RED, BLUE), null);
            }).width(5).height(2).margin(Edge.LEFT, 2));
            Capture capture = test.render();
            assertEquals(custom().measure("ABA"), drawn[0]);
            assertEquals("", capture.row(0).stripTrailing());
            // One column is cut off on the left, and the second A on the right.
            assertEquals("  #. %%", capture.row(1).stripTrailing());
            assertEquals("", capture.row(2).stripTrailing());
            assertEquals(RED, capture.cell(2, 1).fg());
            assertEquals(BLUE, capture.cell(3, 1).fg());
            assertEquals(BLACK, capture.cell(2, 1).bg());
        }
    }

    // ---- custom fonts -----------------------------------------------------------------------------------------------

    @Test
    void customFontsCopyAndCheckTheirGlyphs() {
        String[] rows = {"ab"};
        AsciiFont font = AsciiFont.of("mine", 1, 1, 0, List.of(), Map.of('x', rows));
        rows[0] = "changed";
        assertEquals(new Glyph(List.of(List.of(new Segment("ab", 0))), 2), font.glyph('X'));
        assertEquals(font.glyph('X'), font.glyph('x'));
        assertEquals(new Metrics(4, 1), font.measure("xx"));
        assertEquals("mine", font.name());
        assertFalse(AsciiFont.findByName("mine").isPresent());

        List<String> none = List.of();
        assertThrows(IllegalArgumentException.class,
                () -> AsciiFont.of("bad", 2, 1, 0, none, Map.of('A', new String[] {"a"})));
        assertThrows(IllegalArgumentException.class,
                () -> AsciiFont.of("bad", 2, 1, 0, none, Map.of('A', new String[] {"a", "ab"})));
        assertThrows(IllegalArgumentException.class, () -> AsciiFont.of("bad", 1, 1, 0, none,
                Map.of('A', new String[] {"a"}, 'a', new String[] {"b"})));
        assertThrows(IllegalArgumentException.class, () -> AsciiFont.of("bad", 0, 1, 0, none, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> AsciiFont.of("bad", 1, 0, 0, none, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> AsciiFont.of("bad", 1, 1, -1, none, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> AsciiFont.of("bad", 2, 1, 1, List.of(" "), Map.of()));
    }
}
