package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * One line of large text drawn with an {@link AsciiFont}.
 *
 * <p>The renderable sizes itself to its text, at least one cell each way, whenever the text or font changes, which
 * replaces any width and height set before. Mouse selection picks whole characters, and {@link #selectedText()} is the
 * underlying text rather than the drawn cells.
 */
public class AsciiFontRenderable extends Renderable<AsciiFontRenderable> {
    /** The characters that end a word for native text selection, so double-clicks here match {@link TextRenderable}. */
    private static final String WORD_SEPARATORS = " \t'\"│`|:;,()[]{}<>$";

    /** A mouse selection in local cells, kept so it can be applied again when the text or font changes. */
    private record LocalSelection(int anchorX, int anchorY, int focusX, int focusY, SelectionUnit unit) {}

    private String text;
    private AsciiFont font;
    private List<Color> colors;
    private Color backgroundColor = Color.TRANSPARENT;
    private boolean selectable = true;
    private Color selectionFg;
    private Color selectionBg;
    private LocalSelection lastSelection;
    // The selected characters, [selStart, selEnd); equal when nothing is selected.
    private int selStart;
    private int selEnd;

    public AsciiFontRenderable(App app) {
        this(app, "");
    }

    public AsciiFontRenderable(App app, String text) {
        this(app, text, AsciiFont.TINY);
    }

    public AsciiFontRenderable(App app, String text, AsciiFont font) {
        super(app, NodeKind.CUSTOM);
        this.text = Objects.requireNonNullElse(text, "");
        this.font = Objects.requireNonNull(font, "font");
        colors = List.of(app.theme().foreground());
        addHooks(Hooks.RENDER_SELF);
        flexShrink(0);
        contentChanged();
    }

    // ---- content ----------------------------------------------------------------------------------------------------

    /** Replaces the text; {@code null} is empty. */
    public AsciiFontRenderable text(String text) {
        this.text = Objects.requireNonNullElse(text, "");
        return contentChanged();
    }

    public String text() {
        return text;
    }

    public AsciiFontRenderable font(AsciiFont font) {
        this.font = Objects.requireNonNull(font, "font");
        return contentChanged();
    }

    /**
     * Sets a built-in font by name, ignoring case.
     *
     * @throws IllegalArgumentException if there is no such font
     */
    public AsciiFontRenderable font(String fontName) {
        return font(AsciiFont.byName(fontName));
    }

    public AsciiFont font() {
        return font;
    }

    /** Fits the size to the text and moves an active selection onto the new characters. */
    private AsciiFontRenderable contentChanged() {
        AsciiFont.Metrics metrics = font.measure(text);
        int width = Math.max(1, metrics.width());
        int height = Math.max(1, metrics.height());
        width(width);
        height(height);
        // The laid-out size is stale until the next frame, so use the one just set.
        updateSelection(width, height);
        return rendered();
    }

    // ---- colors -----------------------------------------------------------------------------------------------------

    /** Draws every part of the font in one color; {@code null} resets to the app theme's foreground. */
    public AsciiFontRenderable color(Color color) {
        return colors(color == null ? null : List.of(color));
    }

    /** As {@link #colors(List)}. */
    public AsciiFontRenderable colors(Color... colors) {
        return colors(colors == null ? null : Arrays.asList(colors));
    }

    /**
     * Sets the color for each of the font's color indexes; an index past the end uses the first color. {@code null} or
     * an empty list resets to the app theme's foreground.
     */
    public AsciiFontRenderable colors(List<Color> colors) {
        this.colors = colors == null || colors.isEmpty() ? List.of(app().theme().foreground()) : List.copyOf(colors);
        return rendered();
    }

    /** The colors in use, as an immutable list. */
    public List<Color> colors() {
        return colors;
    }

    /** Fills the area behind the text; {@code null} resets to {@link Color#TRANSPARENT}, which keeps what is below. */
    @Override
    public AsciiFontRenderable bg(Color color) {
        return backgroundColor(color);
    }

    /** Alias for {@link #bg(Color)}, matching {@code @opentui/core}'s {@code backgroundColor}. */
    @Override
    public AsciiFontRenderable backgroundColor(Color color) {
        backgroundColor = Objects.requireNonNullElse(color, Color.TRANSPARENT);
        return rendered();
    }

    public Color backgroundColor() {
        return backgroundColor;
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    /** Whether mouse selection may select this text. */
    public AsciiFontRenderable selectable(boolean selectable) {
        this.selectable = selectable;
        return this;
    }

    @Override
    public boolean isSelectable() {
        return selectable;
    }

    /** Sets selection highlight background color (defaults to the app theme when unset). */
    public AsciiFontRenderable selectionBg(Color color) {
        this.selectionBg = color;
        return rendered();
    }

    /** The selection background set last, or {@code null} for the app theme's. */
    public Color selectionBg() {
        return selectionBg;
    }

    /** Sets selection highlight foreground color (defaults to the app theme when unset). */
    public AsciiFontRenderable selectionFg(Color color) {
        this.selectionFg = color;
        return rendered();
    }

    /** The selection foreground set last, or {@code null} for the app theme's. */
    public Color selectionFg() {
        return selectionFg;
    }

    /** Sets both selection highlight colors (defaults to the app theme when {@code null}). */
    public AsciiFontRenderable selectionColors(SelectionColors colors) {
        this.selectionFg = colors == null ? null : colors.fg();
        this.selectionBg = colors == null ? null : colors.bg();
        return rendered();
    }

    /** Whether any characters are selected. */
    public boolean hasSelection() {
        return selStart < selEnd;
    }

    @Override
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {
        if (isDestroyed() || app().isClosed()) {
            return;
        }
        Rect rect = layout(Observation.CONTENT);
        lastSelection = new LocalSelection(
                anchorX - rect.x(), anchorY - rect.y(), focusX - rect.x(), focusY - rect.y(), unit);
        if (updateSelection(rect.intWidth(), rect.intHeight())) {
            requestRender();
        }
    }

    @Override
    public void dispatchClearSelection() {
        lastSelection = null;
        if (select(0, 0)) {
            requestRender();
        }
    }

    @Override
    public String selectedText() {
        if (isDestroyed() || app().isClosed() || !hasSelection()) {
            return null;
        }
        return text.substring(selStart, selEnd);
    }

    private boolean select(int start, int end) {
        boolean changed = start != selStart || end != selEnd;
        selStart = start;
        selEnd = end;
        return changed;
    }

    /** Applies the last mouse selection to the current text in an area of the given size; true if the range changed. */
    private boolean updateSelection(int width, int height) {
        LocalSelection last = lastSelection;
        if (last == null
                || Math.max(last.anchorY(), last.focusY()) < 0
                || Math.min(last.anchorY(), last.focusY()) >= height) {
            return select(0, 0);
        }
        if (last.unit() == SelectionUnit.LINE) {
            return select(0, text.length());
        }
        boolean samePoint = last.anchorX() == last.focusX() && last.anchorY() == last.focusY();
        if (last.unit() == SelectionUnit.CELL && samePoint) {
            return select(0, 0);
        }
        int[] positions = font.characterPositions(text);
        int anchor = indexAt(positions, last.anchorX(), last.anchorY(), width, height);
        int focus = indexAt(positions, last.focusX(), last.focusY(), width, height);
        int start = Math.min(anchor, focus);
        int end = Math.min(Math.max(anchor, focus) + 1, text.length());
        if (start >= end) {
            return select(0, 0);
        }
        if (last.unit() == SelectionUnit.WORD) {
            while (start > 0 && sameWord(start - 1, start)) {
                start--;
            }
            while (end < text.length() && sameWord(end - 1, end)) {
                end++;
            }
        }
        return select(start, end);
    }

    /**
     * The character under a local cell. Cells outside the area come before or after the whole text in reading order:
     * rows decide first, then columns.
     */
    private int indexAt(int[] positions, int x, int y, int width, int height) {
        if (y < 0) {
            return 0;
        }
        if (y >= height) {
            return text.length();
        }
        if (x < 0) {
            return 0;
        }
        if (x >= width) {
            return text.length();
        }
        for (int i = 0; i < text.length(); i++) {
            if (x < positions[i + 1]) {
                return i;
            }
        }
        return text.length();
    }

    /** Whether two characters belong to one double-click selection: both are word separators, or neither is. */
    private boolean sameWord(int a, int b) {
        return isWordSeparator(text.charAt(a)) == isWordSeparator(text.charAt(b));
    }

    private static boolean isWordSeparator(char ch) {
        return WORD_SEPARATORS.indexOf(ch) >= 0;
    }

    // ---- painting ---------------------------------------------------------------------------------------------------

    @Override
    protected void handlePaint(Painter painter) {
        if (!backgroundColor.isTransparent()) {
            painter.clear(backgroundColor);
        }
        font.renderTo(painter, text, 0, 0, colors, Color.TRANSPARENT);
        if (hasSelection()) {
            Color fg = selectionFg != null ? selectionFg : app().theme().selectionForeground();
            Color bg = selectionBg != null ? selectionBg : app().theme().selection();
            int[] positions = font.characterPositions(text);
            int startX = positions[selStart];
            painter.fillRect(startX, 0, positions[selEnd] - startX, painter.height(), bg);
            font.renderTo(painter, text.substring(selStart, selEnd), startX, 0, fg, Color.TRANSPARENT);
        }
    }
}
