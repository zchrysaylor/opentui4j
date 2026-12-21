package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Style;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A font that draws large text from block and box-drawing characters, each glyph several cells wide and tall.
 *
 * <p>Fonts are immutable and safe to share. A built-in font reads its glyph table on first use, so unused fonts cost
 * nothing. Glyphs exist for uppercase letters; ASCII lowercase letters use them too. A character without a glyph
 * leaves a gap as wide as a space.
 *
 * <p>Text is handled one {@code char} at a time, so positions and indexes are {@link String} indexes.
 */
public final class AsciiFont {
    /** Two rows, one color: compact half-block lettering. */
    public static final AsciiFont TINY = new AsciiFont(AsciiFontTiny.NAME, AsciiFontTiny.LINES, AsciiFontTiny.COLORS,
            AsciiFontTiny.LETTERSPACE_SIZE, () -> List.of(AsciiFontTiny.LETTERSPACE), () -> AsciiFontTiny.CHARS);
    /** Six rows, two colors: a solid face with a double-line bevel. */
    public static final AsciiFont BLOCK = new AsciiFont(AsciiFontBlock.NAME, AsciiFontBlock.LINES,
            AsciiFontBlock.COLORS, AsciiFontBlock.LETTERSPACE_SIZE, () -> List.of(AsciiFontBlock.LETTERSPACE),
            () -> AsciiFontBlock.CHARS);
    /** Eight rows, two colors: a solid face with a stippled drop shadow. */
    public static final AsciiFont SHADE = new AsciiFont(AsciiFontShade.NAME, AsciiFontShade.LINES,
            AsciiFontShade.COLORS, AsciiFontShade.LETTERSPACE_SIZE, () -> List.of(AsciiFontShade.LETTERSPACE),
            () -> AsciiFontShade.CHARS);
    /** Six rows, two colors: slanted half-block lettering with diagonal accents. */
    public static final AsciiFont SLICK = new AsciiFont(AsciiFontSlick.NAME, AsciiFontSlick.LINES,
            AsciiFontSlick.COLORS, AsciiFontSlick.LETTERSPACE_SIZE, () -> List.of(AsciiFontSlick.LETTERSPACE),
            () -> AsciiFontSlick.CHARS);
    /** Eleven rows, two colors: tall bold banner lettering with a double-line bevel. */
    public static final AsciiFont HUGE = new AsciiFont(AsciiFontHuge.NAME, AsciiFontHuge.LINES,
            AsciiFontHuge.COLORS, AsciiFontHuge.LETTERSPACE_SIZE, () -> List.of(AsciiFontHuge.LETTERSPACE),
            () -> AsciiFontHuge.CHARS);
    /** Six rows, two colors: heavy block lettering over light grid accents. */
    public static final AsciiFont GRID = new AsciiFont(AsciiFontGrid.NAME, AsciiFontGrid.LINES,
            AsciiFontGrid.COLORS, AsciiFontGrid.LETTERSPACE_SIZE, () -> List.of(AsciiFontGrid.LETTERSPACE),
            () -> AsciiFontGrid.CHARS);
    /** Six rows, two colors: bold lettering accented with horizontal double bars. */
    public static final AsciiFont PALLET = new AsciiFont(AsciiFontPallet.NAME, AsciiFontPallet.LINES,
            AsciiFontPallet.COLORS, AsciiFontPallet.LETTERSPACE_SIZE, () -> List.of(AsciiFontPallet.LETTERSPACE),
            () -> AsciiFontPallet.CHARS);

    /**
     * A run of characters in one color.
     *
     * @param text the characters, each one cell wide
     * @param colorIndex the 0-based index into the colors the text is drawn with
     */
    public record Segment(String text, int colorIndex) {
        public Segment {
            Objects.requireNonNull(text, "text");
        }
    }

    /**
     * One parsed character.
     *
     * @param lines the segments of each row, top to bottom
     * @param width the width of every row in cells
     */
    public record Glyph(List<List<Segment>> lines, int width) {
        public Glyph {
            lines = lines.stream().map(List::copyOf).toList();
        }
    }

    /** The size of rendered text in cells. */
    public record Metrics(int width, int height) {}

    private record Tables(Map<Character, Glyph> glyphs, List<List<Segment>> letterspace) {}

    @FunctionalInterface
    private interface CellSink {
        void cell(int x, int y, char ch, int colorIndex);
    }

    private final String name;
    private final int lines;
    private final int colorCount;
    private final int letterspaceSize;
    private final Supplier<List<String>> rawLetterspace;
    private final Supplier<Map<Character, String[]>> rawChars;
    // Parsed on first use. Racing threads parse equal tables, and either result is fine to keep.
    private volatile Tables tables;

    private AsciiFont(String name, int lines, int colorCount, int letterspaceSize,
            Supplier<List<String>> rawLetterspace, Supplier<Map<Character, String[]>> rawChars) {
        this.name = name;
        this.lines = lines;
        this.colorCount = colorCount;
        this.letterspaceSize = letterspaceSize;
        this.rawLetterspace = rawLetterspace;
        this.rawChars = rawChars;
    }

    // ---- factories ------------------------------------------------------------------------------------------------

    /**
     * A custom font. Rows may color parts of themselves with {@code <cN>...</cN>} tags, as {@link #parseTags} reads
     * them. Every character must be one cell wide.
     *
     * @param name the font's name; {@link #byName} finds only built-in fonts
     * @param lines the rows in every glyph
     * @param colorCount how many colors the glyphs use
     * @param letterspaceSize the empty columns between characters
     * @param letterspace the pattern between characters, one entry per row; may be empty
     * @param rawChars the rows of each character, all equally wide once tags are removed
     * @throws IllegalArgumentException if the sizes are out of range or a glyph's rows do not match them
     */
    public static AsciiFont of(String name, int lines, int colorCount, int letterspaceSize, List<String> letterspace,
            Map<Character, String[]> rawChars) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(letterspace, "letterspace");
        Objects.requireNonNull(rawChars, "rawChars");
        if (lines <= 0) {
            throw new IllegalArgumentException("lines must be positive: " + lines);
        }
        if (colorCount <= 0) {
            throw new IllegalArgumentException("colorCount must be positive: " + colorCount);
        }
        if (letterspaceSize < 0) {
            throw new IllegalArgumentException("letterspaceSize must not be negative: " + letterspaceSize);
        }
        if (!letterspace.isEmpty() && letterspace.size() != lines) {
            throw new IllegalArgumentException(
                    "letterspace needs " + lines + " rows, got " + letterspace.size());
        }
        // Parse now: this reports bad glyphs here, and later changes to the caller's arrays have no effect.
        AsciiFont font = new AsciiFont(name, lines, colorCount, letterspaceSize, List::of, Map::of);
        font.tables = parse(name, lines, letterspace, rawChars);
        return font;
    }

    /**
     * The built-in font with a name, ignoring case.
     *
     * @throws IllegalArgumentException if there is no such font
     */
    public static AsciiFont byName(String name) {
        return findByName(name).orElseThrow(() -> new IllegalArgumentException("unknown font \"" + name + "\""));
    }

    /** As {@link #byName(String)}, returning empty instead of throwing. */
    public static Optional<AsciiFont> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        // The one place that maps names to built-in fonts.
        return Optional.ofNullable(switch (name.toLowerCase(Locale.ROOT)) {
            case AsciiFontTiny.NAME -> TINY;
            case AsciiFontBlock.NAME -> BLOCK;
            case AsciiFontShade.NAME -> SHADE;
            case AsciiFontSlick.NAME -> SLICK;
            case AsciiFontHuge.NAME -> HUGE;
            case AsciiFontGrid.NAME -> GRID;
            case AsciiFontPallet.NAME -> PALLET;
            default -> null;
        });
    }

    // ---- parsing --------------------------------------------------------------------------------------------------

    /**
     * Splits a row into colored segments. {@code <cN>text</cN>} has color index {@code N - 1}, at least 0; text outside
     * tags has index 0. Tags do not nest, and one that is never closed is kept as text.
     */
    public static List<Segment> parseTags(String line) {
        List<Segment> segments = new ArrayList<>();
        int plainStart = 0;
        int open = line.indexOf("<c");
        while (open >= 0) {
            int numberEnd = open + 2;
            int number = 0;
            // Eight digits cannot overflow; no font has that many colors.
            while (numberEnd < line.length() && numberEnd < open + 10 && isDigit(line.charAt(numberEnd))) {
                number = number * 10 + (line.charAt(numberEnd) - '0');
                numberEnd++;
            }
            int next = open + 2;
            if (numberEnd > open + 2 && numberEnd < line.length() && line.charAt(numberEnd) == '>') {
                String closeTag = "</" + line.substring(open + 1, numberEnd + 1);
                int close = line.indexOf(closeTag, numberEnd + 1);
                if (close >= 0) {
                    addSegment(segments, line.substring(plainStart, open), 0);
                    addSegment(segments, line.substring(numberEnd + 1, close), Math.max(0, number - 1));
                    plainStart = close + closeTag.length();
                    next = plainStart;
                }
            }
            open = line.indexOf("<c", next);
        }
        addSegment(segments, line.substring(plainStart), 0);
        return List.copyOf(segments);
    }

    private static boolean isDigit(char ch) {
        return ch >= '0' && ch <= '9';
    }

    private static void addSegment(List<Segment> segments, String text, int colorIndex) {
        if (!text.isEmpty()) {
            segments.add(new Segment(text, colorIndex));
        }
    }

    private static Tables parse(String name, int lines, List<String> letterspace, Map<Character, String[]> rawChars) {
        Map<Character, Glyph> glyphs = HashMap.newHashMap(rawChars.size());
        rawChars.forEach((ch, rows) -> {
            if (glyphs.put(upper(ch), parseGlyph(name, lines, ch, rows)) != null) {
                throw new IllegalArgumentException(
                        "font \"" + name + "\" has two glyphs for '" + upper(ch) + "'; case is ignored");
            }
        });
        return new Tables(Map.copyOf(glyphs), letterspace.stream().map(AsciiFont::parseTags).toList());
    }

    private static Glyph parseGlyph(String name, int lines, char ch, String[] rows) {
        if (rows.length != lines) {
            throw new IllegalArgumentException("font \"" + name + "\" glyph '" + ch + "' needs " + lines
                    + " rows, got " + rows.length);
        }
        List<List<Segment>> parsed = new ArrayList<>(lines);
        int width = 0;
        for (int row = 0; row < lines; row++) {
            List<Segment> segments = parseTags(rows[row]);
            int rowWidth = 0;
            for (Segment segment : segments) {
                rowWidth += segment.text().length();
            }
            if (row > 0 && rowWidth != width) {
                throw new IllegalArgumentException("font \"" + name + "\" glyph '" + ch + "' row " + row + " is "
                        + rowWidth + " cells wide, expected " + width);
            }
            width = rowWidth;
            parsed.add(segments);
        }
        return new Glyph(parsed, width);
    }

    private Tables tables() {
        Tables parsed = tables;
        if (parsed == null) {
            parsed = parse(name, lines, rawLetterspace.get(), rawChars.get());
            tables = parsed;
        }
        return parsed;
    }

    private static char upper(char ch) {
        return ch >= 'a' && ch <= 'z' ? (char) (ch - ('a' - 'A')) : ch;
    }

    // ---- properties -----------------------------------------------------------------------------------------------

    public String name() {
        return name;
    }

    /** The rows in every glyph. */
    public int lines() {
        return lines;
    }

    /** How many colors the glyphs use. */
    public int colorCount() {
        return colorCount;
    }

    /** The columns between characters. */
    public int letterspaceSize() {
        return letterspaceSize;
    }

    /** The pattern between characters, one list per row. Rendering leaves these columns untouched, as Core does. */
    public List<List<Segment>> letterspace() {
        return tables().letterspace();
    }

    /** The glyph for a character, or {@code null} if the font has none. */
    public Glyph glyph(char ch) {
        return tables().glyphs().get(upper(ch));
    }

    // ---- measuring ------------------------------------------------------------------------------------------------

    /** The size of {@code text} in cells. Empty text is 0 wide and still {@link #lines()} tall. */
    public Metrics measure(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += advance(text, i);
        }
        return new Metrics(width, lines);
    }

    /**
     * The first column of each character, then the total width: {@code text.length() + 1} values starting with 0. The
     * last one always equals {@link #measure}'s width.
     */
    public int[] characterPositions(String text) {
        int[] positions = new int[text.length() + 1];
        for (int i = 0; i < text.length(); i++) {
            positions[i + 1] = positions[i] + advance(text, i);
        }
        return positions;
    }

    /**
     * The caret index nearest to a column: the character's own index in its left half, the next one in its right half.
     * Columns before the text give 0 and columns after it give its length.
     */
    public int coordinateToCharacterIndex(int x, String text) {
        if (x < 0) {
            return 0;
        }
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            int end = start + advance(text, i);
            if (x < end) {
                return x < start + (end - start) / 2.0 ? i : i + 1;
            }
            start = end;
        }
        return text.length();
    }

    /** The columns from the start of character {@code i} to the start of the next one, or to the end of the text. */
    private int advance(String text, int i) {
        Glyph glyph = glyph(text.charAt(i));
        if (glyph == null) {
            glyph = glyph(' ');
        }
        int width = glyph == null ? 1 : glyph.width();
        return i < text.length() - 1 ? width + letterspaceSize : width;
    }

    // ---- rendering ------------------------------------------------------------------------------------------------

    /**
     * Draws {@code text} with its top-left cell at a local position, cut off at the renderable's edges. Blank cells
     * are left as they are, and colors blend by their alpha.
     *
     * @param colors the color for each color index; an index past the end uses the first color, and {@code null} or an
     *     empty list draws in {@link Color#WHITE}
     * @param background the background of drawn cells; {@code null} is {@link Color#TRANSPARENT}
     * @return the size of the whole text, including any part that was cut off
     */
    public Metrics renderTo(Painter painter, String text, int x, int y, List<Color> colors, Color background) {
        List<Color> palette = palette(colors);
        Color bg = Objects.requireNonNullElse(background, Color.TRANSPARENT);
        List<Style> styles = palette.stream().map(fg -> Style.of(fg, bg)).toList();
        return render(painter.width(), painter.height(), text, x, y,
                (cellX, cellY, ch, index) -> painter.drawCell(cellX, cellY, ch, pick(styles, index)));
    }

    /** As {@link #renderTo(Painter, String, int, int, List, Color)}, with one color for every segment. */
    public Metrics renderTo(Painter painter, String text, int x, int y, Color color, Color background) {
        return renderTo(painter, text, x, y, color == null ? null : List.of(color), background);
    }

    /**
     * Draws {@code text} into an offscreen buffer with its top-left cell at a position, cut off at the buffer's edges.
     * Blank cells are left as they are, and colors blend by their alpha.
     *
     * @param colors the color for each color index; an index past the end uses the first color, and {@code null} or an
     *     empty list draws in {@link Color#WHITE}
     * @param background the background of drawn cells; {@code null} is {@link Color#TRANSPARENT}
     * @return the size of the whole text, including any part that was cut off
     */
    public Metrics renderTo(Buffer buffer, String text, int x, int y, List<Color> colors, Color background) {
        List<Color> palette = palette(colors);
        Color bg = Objects.requireNonNullElse(background, Color.TRANSPARENT);
        return render(buffer.width(), buffer.height(), text, x, y, (cellX, cellY, ch, index) ->
                buffer.setCellBlend(cellX, cellY, ch, pick(palette, index), bg, Attributes.NONE));
    }

    /** As {@link #renderTo(Buffer, String, int, int, List, Color)}, with one color for every segment. */
    public Metrics renderTo(Buffer buffer, String text, int x, int y, Color color, Color background) {
        return renderTo(buffer, text, x, y, color == null ? null : List.of(color), background);
    }

    private static List<Color> palette(List<Color> colors) {
        return colors == null || colors.isEmpty() ? List.of(Color.WHITE) : colors;
    }

    private static <T> T pick(List<T> values, int index) {
        return values.get(index < values.size() ? index : 0);
    }

    /** Sends every non-blank cell inside {@code width} by {@code height} to {@code sink}. */
    private Metrics render(int width, int height, String text, int x, int y, CellSink sink) {
        int glyphX = x;
        for (int i = 0; i < text.length() && glyphX < width; i++) {
            Glyph glyph = glyph(text.charAt(i));
            if (glyph != null && glyphX + glyph.width() > 0) {
                for (int row = Math.max(0, -y); row < lines && y + row < height; row++) {
                    int cellX = glyphX;
                    for (Segment segment : glyph.lines().get(row)) {
                        String cells = segment.text();
                        for (int c = 0; c < cells.length(); c++, cellX++) {
                            char ch = cells.charAt(c);
                            if (ch != ' ' && cellX >= 0 && cellX < width) {
                                sink.cell(cellX, y + row, ch, segment.colorIndex());
                            }
                        }
                    }
                }
            }
            glyphX += advance(text, i);
        }
        return measure(text);
    }

    @Override
    public String toString() {
        return "AsciiFont[" + name + "]";
    }
}
