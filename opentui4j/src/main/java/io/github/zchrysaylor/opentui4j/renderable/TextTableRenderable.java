package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorViewport;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.MeasureCallback;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.TextBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.TextView;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A table of styled text cells, matching {@code @opentui/core}'s {@code TextTableRenderable}.
 *
 * <p>Each cell is its own native text buffer and view, so cells wrap, align and select natively. Column widths come
 * from the cells' content: in {@link ColumnWidthMode#FULL FULL} mode the table fills the width it is given; in
 * {@link ColumnWidthMode#CONTENT CONTENT} mode it is only as wide as its content. When the content is too wide, the
 * columns shrink with the {@link ColumnFitter} and the cells wrap. The table measures itself for layout.
 *
 * <p>Borders are a box-drawing grid with junctions. Dragging a selection inside one cell selects text in that cell;
 * dragging down one column selects that column's cells; dragging across columns selects a grid of whole cells.
 * {@link #selectedText()} joins a row's cells with tabs and rows with newlines.
 */
public class TextTableRenderable extends Renderable<TextTableRenderable> {
    /** How wide the columns are when the content is narrower than the table may be. */
    public enum ColumnWidthMode {
        /** Columns as wide as their content. */
        CONTENT,
        /** Columns grow evenly to fill the available width. */
        FULL
    }

    /** How columns shrink when the content is wider than the table may be. */
    public enum ColumnFitter {
        /** Columns shrink in proportion to the square root of their spare width, keeping narrow columns whole. */
        PROPORTIONAL,
        /** Columns first shrink toward an even share, then by weight. */
        BALANCED
    }

    private static final int UNWRAPPED = 0;

    private record Cell(StyledText content, TextBuffer buffer, TextView view) {}

    private record TableLayout(int[] columnWidths, int[] rowHeights, int[] columnOffsets, int[] rowOffsets,
            int tableWidth, int tableHeight) {
        static final TableLayout EMPTY = new TableLayout(new int[0], new int[0], new int[] {0}, new int[] {0}, 0, 0);
    }

    private enum Mode { SINGLE_CELL, COLUMN_LOCKED, GRID }

    private List<List<StyledText>> content = List.of();
    private Cell[][] cells = new Cell[0][];
    private int rowCount;
    private int columnCount;
    private WidthMethod cellWidthMethod;
    private WrapMode wrapMode = WrapMode.WORD;
    private ColumnWidthMode columnWidthMode = ColumnWidthMode.FULL;
    private ColumnFitter columnFitter = ColumnFitter.PROPORTIONAL;
    private List<Alignment> columnAlignments = List.of();
    private int cellPaddingX;
    private int cellPaddingY;
    private int columnGap;
    private boolean showBorders = true;
    private boolean border = true;
    private boolean outerBorder = true;
    private boolean explicitOuterBorder;
    private BorderStyle borderStyle = BorderStyle.SINGLE;
    private Color borderColor;
    private Color borderBackgroundColor = Color.TRANSPARENT;
    private Color backgroundColor = Color.TRANSPARENT;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private Attributes attributes = Attributes.NONE;
    private boolean selectable = true;
    private Color selectionBg;
    private Color selectionFg;
    private TableLayout layout = TableLayout.EMPTY;
    private boolean layoutDirty = true;
    private TableLayout measuredLayout;
    private int measuredWidth = -2;
    private Mode lastMode;
    private int[] lastSelection;

    public TextTableRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        fg = app.theme().foreground();
        borderColor = app.theme().border();
        flexShrink(0);
        addHooks(Hooks.RENDER_SELF.or(Hooks.RESIZE));
        node().setMeasure(this::measure);
        cellWidthMethod = app.widthMethod();
        app.registerLifecyclePass(this);
    }

    public TextTableRenderable(App app, List<List<StyledText>> content) {
        this(app);
        content(content);
    }

    // ---- content ----------------------------------------------------------------------------------------------------

    /** Replaces the cells, row by row. Rows may differ in length; a {@code null} cell is empty. */
    public TextTableRenderable content(List<List<StyledText>> rows) {
        List<List<StyledText>> copy = new ArrayList<>();
        if (rows != null) {
            for (List<StyledText> row : rows) {
                copy.add(row == null ? List.of() : copyAllowingNulls(row));
            }
        }
        rebuild(List.copyOf(copy));
        return this;
    }

    /** Replaces the cells with plain text. */
    public TextTableRenderable rows(List<List<String>> rows) {
        List<List<StyledText>> styled = new ArrayList<>();
        if (rows != null) {
            for (List<String> row : rows) {
                List<StyledText> cellsOfRow = new ArrayList<>();
                if (row != null) {
                    for (String text : row) {
                        cellsOfRow.add(text == null ? null : new StyledText(List.of(Span.plain(text))));
                    }
                }
                styled.add(cellsOfRow);
            }
        }
        return content(styled);
    }

    /** Replaces one cell, growing the table when the cell is outside it. */
    public TextTableRenderable cell(int row, int column, StyledText text) {
        if (row < 0 || column < 0) {
            throw new IndexOutOfBoundsException("row " + row + ", column " + column);
        }
        List<List<StyledText>> rows = new ArrayList<>();
        for (List<StyledText> existing : content) {
            rows.add(new ArrayList<>(existing));
        }
        while (rows.size() <= row) {
            rows.add(new ArrayList<>());
        }
        List<StyledText> target = rows.get(row);
        while (target.size() <= column) {
            target.add(null);
        }
        target.set(column, text);
        return content(rows);
    }

    public TextTableRenderable cell(int row, int column, String text) {
        return cell(row, column, text == null ? null : new StyledText(List.of(Span.plain(text))));
    }

    /** The cells, row by row, as last set. */
    public List<List<StyledText>> content() {
        return content;
    }

    public int rowCount() {
        return rowCount;
    }

    public int columnCount() {
        return columnCount;
    }

    /** The plain text of a cell, or {@code ""} outside the table. */
    public String cellText(int row, int column) {
        Cell cell = row >= 0 && row < rowCount && column >= 0 && column < columnCount ? cells[row][column] : null;
        return cell == null ? "" : cell.buffer().text();
    }

    private static <T> List<T> copyAllowingNulls(List<T> list) {
        return Collections.unmodifiableList(new ArrayList<>(list));
    }

    private void rebuild(List<List<StyledText>> rows) {
        checkUsable();
        int newRows = rows.size();
        int newColumns = rows.stream().mapToInt(List::size).max().orElse(0);
        Cell[][] next = new Cell[newRows][newColumns];
        List<Cell> created = new ArrayList<>();
        try {
            for (int r = 0; r < newRows; r++) {
                List<StyledText> row = rows.get(r);
                for (int c = 0; c < newColumns; c++) {
                    StyledText text = c < row.size() && row.get(c) != null ? row.get(c) : StyledText.empty();
                    Cell old = r < cells.length && c < cells[r].length ? cells[r][c] : null;
                    if (old != null && old.content().equals(text)) {
                        old.view().clearSelection();
                        next[r][c] = old;
                    } else if (old != null) {
                        old.view().clearSelection();
                        old.buffer().setSpans(text.chunks());
                        next[r][c] = new Cell(text, old.buffer(), old.view());
                    } else {
                        Cell cell = createCell(text);
                        created.add(cell);
                        next[r][c] = cell;
                    }
                }
            }
        } catch (RuntimeException error) {
            for (Cell cell : created) {
                cell.view().close();
                cell.buffer().close();
            }
            throw error;
        }
        for (int r = 0; r < cells.length; r++) {
            for (int c = 0; c < cells[r].length; c++) {
                if (r < newRows && c < newColumns && cells[r][c] != null) {
                    cells[r][c] = null;
                }
            }
        }
        destroyCells(cells);
        cells = next;
        content = rows;
        rowCount = newRows;
        columnCount = newColumns;
        lastSelection = null;
        lastMode = null;
        invalidateLayout(true);
    }

    private Cell createCell(StyledText text) {
        TextBuffer buffer = TextBuffer.create(app().context(), app().widthMethod());
        TextView view = null;
        try {
            buffer.setDefaults(fg, bg, attributes);
            buffer.setSpans(text.chunks());
            view = TextView.create(buffer);
            view.setWrapMode(wrapMode);
            return new Cell(text, buffer, view);
        } catch (RuntimeException error) {
            if (view != null) {
                view.close();
            }
            buffer.close();
            throw error;
        }
    }

    private static void destroyCells(Cell[][] grid) {
        for (Cell[] row : grid) {
            for (Cell cell : row) {
                if (cell != null) {
                    cell.view().close();
                    cell.buffer().close();
                }
            }
        }
    }

    private void checkUsable() {
        if (isDestroyed()) {
            throw new IllegalStateException("TextTableRenderable is destroyed");
        }
    }

    private void forEachCell(Consumer<Cell> action) {
        for (Cell[] row : cells) {
            for (Cell cell : row) {
                action.accept(cell);
            }
        }
    }

    @Override
    protected void handleLifecyclePass(Cx cx) {
        WidthMethod method = app().widthMethod();
        if (method != cellWidthMethod) {
            cellWidthMethod = method;
            forEachCell(cell -> cell.buffer().setWidthMethod(method));
            invalidateLayout(true);
        }
    }

    // ---- options ----------------------------------------------------------------------------------------------------

    public TextTableRenderable wrapMode(WrapMode mode) {
        WrapMode next = Objects.requireNonNull(mode, "mode");
        if (next != wrapMode) {
            wrapMode = next;
            forEachCell(cell -> cell.view().setWrapMode(next));
            invalidateLayout(true);
        }
        return this;
    }

    public WrapMode wrapMode() {
        return wrapMode;
    }

    public TextTableRenderable columnWidthMode(ColumnWidthMode mode) {
        ColumnWidthMode next = Objects.requireNonNull(mode, "mode");
        if (next != columnWidthMode) {
            columnWidthMode = next;
            invalidateLayout(true);
        }
        return this;
    }

    public ColumnWidthMode columnWidthMode() {
        return columnWidthMode;
    }

    public TextTableRenderable columnFitter(ColumnFitter fitter) {
        ColumnFitter next = Objects.requireNonNull(fitter, "fitter");
        if (next != columnFitter) {
            columnFitter = next;
            invalidateLayout(true);
        }
        return this;
    }

    public ColumnFitter columnFitter() {
        return columnFitter;
    }

    /** The alignment of each column's text; missing columns align left. */
    public TextTableRenderable columnAlignments(List<Alignment> alignments) {
        columnAlignments = alignments == null ? List.of() : copyAllowingNulls(alignments);
        invalidateLayout(false);
        return this;
    }

    public List<Alignment> columnAlignments() {
        return columnAlignments;
    }

    /** Sets both {@link #cellPaddingX(int)} and {@link #cellPaddingY(int)}. */
    public TextTableRenderable cellPadding(int cells) {
        int next = Math.max(0, cells);
        if (next != cellPaddingX || next != cellPaddingY) {
            cellPaddingX = next;
            cellPaddingY = next;
            invalidateLayout(true);
        }
        return this;
    }

    /** The common padding, or {@code 0} when the two differ. */
    public int cellPadding() {
        return cellPaddingX == cellPaddingY ? cellPaddingX : 0;
    }

    /** Columns of space on each side of a cell's text. */
    public TextTableRenderable cellPaddingX(int cells) {
        int next = Math.max(0, cells);
        if (next != cellPaddingX) {
            cellPaddingX = next;
            invalidateLayout(true);
        }
        return this;
    }

    public int cellPaddingX() {
        return cellPaddingX;
    }

    /** Rows of space above and below a cell's text. */
    public TextTableRenderable cellPaddingY(int cells) {
        int next = Math.max(0, cells);
        if (next != cellPaddingY) {
            cellPaddingY = next;
            invalidateLayout(true);
        }
        return this;
    }

    public int cellPaddingY() {
        return cellPaddingY;
    }

    /** Columns between cells where no inner vertical border separates them. */
    public TextTableRenderable columnGap(int cells) {
        int next = Math.max(0, cells);
        if (next != columnGap) {
            columnGap = next;
            invalidateLayout(true);
        }
        return this;
    }

    public int columnGap() {
        return columnGap;
    }

    /** Whether the borders are drawn. Hidden borders keep their space. */
    public TextTableRenderable showBorders(boolean show) {
        showBorders = show;
        return rendered();
    }

    public boolean showBorders() {
        return showBorders;
    }

    /** Whether there are inner borders, and outer ones unless {@link #outerBorder(boolean)} says otherwise. */
    @Override
    public TextTableRenderable border(boolean value) {
        if (value != border) {
            border = value;
            if (!explicitOuterBorder) {
                outerBorder = value;
            }
            invalidateLayout(true);
        }
        return this;
    }

    @Override
    public TextTableRenderable border() {
        return border(true);
    }

    @Override
    public TextTableRenderable noBorder() {
        return border(false);
    }

    /** Sets the border style and turns borders on. */
    @Override
    public TextTableRenderable border(BorderStyle style) {
        return borderStyle(style).border(true);
    }

    public boolean hasBorder() {
        return border;
    }

    /** Whether the outer border is drawn, independently of {@link #border(boolean)}. */
    public TextTableRenderable outerBorder(boolean value) {
        explicitOuterBorder = true;
        if (value != outerBorder) {
            outerBorder = value;
            invalidateLayout(true);
        }
        return this;
    }

    public boolean outerBorder() {
        return outerBorder;
    }

    @Override
    public TextTableRenderable borderStyle(BorderStyle style) {
        borderStyle = Objects.requireNonNull(style, "style");
        return rendered();
    }

    public BorderStyle borderStyle() {
        return borderStyle;
    }

    @Override
    public TextTableRenderable borderColor(Color color) {
        borderColor = color == null ? app().theme().border() : color;
        return rendered();
    }

    @Override
    public TextTableRenderable borderColor(String color) {
        return borderColor(color == null ? null : Color.parse(color));
    }

    public Color borderColor() {
        return borderColor;
    }

    public TextTableRenderable borderBackgroundColor(Color color) {
        borderBackgroundColor = color == null ? Color.TRANSPARENT : color;
        return rendered();
    }

    public TextTableRenderable borderBackgroundColor(String color) {
        return borderBackgroundColor(color == null ? null : Color.parse(color));
    }

    /** The fill behind the whole table. */
    @Override
    public TextTableRenderable backgroundColor(Color color) {
        backgroundColor = color == null ? Color.TRANSPARENT : color;
        return rendered();
    }

    @Override
    public TextTableRenderable backgroundColor(String color) {
        return backgroundColor(color == null ? null : Color.parse(color));
    }

    public Color backgroundColor() {
        return backgroundColor;
    }

    /** The default text color of the cells. */
    public TextTableRenderable fg(Color color) {
        fg = color == null ? app().theme().foreground() : color;
        forEachCell(cell -> cell.buffer().setDefaults(fg, bg, attributes));
        return rendered();
    }

    public TextTableRenderable fg(String color) {
        return fg(color == null ? null : Color.parse(color));
    }

    public Color fg() {
        return fg;
    }

    /** The default text background of the cells. */
    @Override
    public TextTableRenderable bg(Color color) {
        bg = color == null ? Color.TRANSPARENT : color;
        forEachCell(cell -> cell.buffer().setDefaults(fg, bg, attributes));
        return rendered();
    }

    @Override
    public TextTableRenderable bg(String color) {
        return bg(color == null ? null : Color.parse(color));
    }

    public Color bg() {
        return bg;
    }

    /** The default text attributes of the cells. */
    public TextTableRenderable attributes(Attributes value) {
        attributes = value == null ? Attributes.NONE : value;
        forEachCell(cell -> cell.buffer().setDefaults(fg, bg, attributes));
        return rendered();
    }

    public Attributes attributes() {
        return attributes;
    }

    public TextTableRenderable selectable(boolean value) {
        selectable = value;
        if (!value) {
            dispatchClearSelection();
        }
        return this;
    }

    @Override
    public boolean isSelectable() {
        return selectable;
    }

    public TextTableRenderable selectionBg(Color color) {
        selectionBg = color;
        return rendered();
    }

    public TextTableRenderable selectionBg(String color) {
        return selectionBg(color == null ? null : Color.parse(color));
    }

    public TextTableRenderable selectionFg(Color color) {
        selectionFg = color;
        return rendered();
    }

    public TextTableRenderable selectionFg(String color) {
        return selectionFg(color == null ? null : Color.parse(color));
    }

    private SelectionColors selectionColors() {
        return new SelectionColors(selectionFg != null ? selectionFg : app().selectionFg(),
                selectionBg != null ? selectionBg : app().selectionBg());
    }

    // ---- layout -----------------------------------------------------------------------------------------------------

    private void invalidateLayout(boolean remeasure) {
        layoutDirty = true;
        measuredLayout = null;
        measuredWidth = -2;
        if (remeasure && !isDestroyed()) {
            node().markDirty();
        }
        requestRender();
    }

    private MeasureCallback.Size measure(float width, MeasureCallback.Mode widthMode, float height,
            MeasureCallback.Mode heightMode) {
        boolean bounded = widthMode != MeasureCallback.Mode.UNDEFINED && Float.isFinite(width);
        int raw = bounded ? Math.max(1, (int) Math.floor(width)) : -1;
        int constraint = widthConstraint(raw);
        TableLayout measured = computeLayout(constraint);
        measuredLayout = measured;
        measuredWidth = constraint;
        int w = measured.tableWidth() > 0 ? measured.tableWidth() : 1;
        int h = measured.tableHeight() > 0 ? measured.tableHeight() : 1;
        if (widthMode == MeasureCallback.Mode.AT_MOST && raw > 0) {
            w = Math.min(raw, w);
        }
        return new MeasureCallback.Size(w, h);
    }

    private int widthConstraint(int width) {
        if (width <= 0) {
            return -1;
        }
        return wrapMode != WrapMode.NONE || columnWidthMode == ColumnWidthMode.FULL ? width : -1;
    }

    @Override
    protected void handleResize(Cx cx, int width, int height) {
        layoutDirty = true;
        requestRender();
    }

    private void ensureLayout() {
        if (!layoutDirty) {
            return;
        }
        int constraint = widthConstraint(layout(Observation.PAINT).intWidth());
        TableLayout next = measuredLayout != null && measuredWidth == constraint ? measuredLayout
                : computeLayout(constraint);
        measuredLayout = null;
        measuredWidth = -2;
        layout = next;
        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < columnCount; c++) {
                int w = Math.max(1, next.columnWidths()[c] - 2 * cellPaddingX);
                int h = Math.max(1, next.rowHeights()[r] - 2 * cellPaddingY);
                TextView view = cells[r][c].view();
                view.setViewport(new EditorViewport(0, 0, w, h));
                Alignment align = c < columnAlignments.size() ? columnAlignments.get(c) : null;
                view.setAlign(align == null ? Alignment.LEFT : align);
            }
        }
        layoutDirty = false;
        if (lastSelection != null) {
            applySelection(lastSelection, true, SelectionUnit.CELL);
        }
    }

    private boolean innerVertical() {
        return border && columnCount > 1;
    }

    private boolean innerHorizontal() {
        return border && rowCount > 1;
    }

    private int interColumnGap() {
        return innerVertical() ? 0 : columnGap;
    }

    private int verticalBorderCount() {
        return (outerBorder ? 2 : 0) + (innerVertical() ? Math.max(0, columnCount - 1) : 0);
    }

    private TableLayout computeLayout(int maxWidth) {
        if (rowCount == 0 || columnCount == 0) {
            return TableLayout.EMPTY;
        }
        int[][][] intrinsic = new int[rowCount][columnCount][];
        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < columnCount; c++) {
                intrinsic[r][c] = cells[r][c].view().measure(UNWRAPPED);
            }
        }
        int[] widths = columnWidths(maxWidth, intrinsic);
        int[] heights = rowHeights(widths, intrinsic);
        int[] columnOffsets = offsets(widths, outerBorder, outerBorder, innerVertical(), interColumnGap());
        int[] rowOffsets = offsets(heights, outerBorder, outerBorder, innerHorizontal(), 0);
        return new TableLayout(widths, heights, columnOffsets, rowOffsets,
                columnOffsets[columnOffsets.length - 1] + 1, rowOffsets[rowOffsets.length - 1] + 1);
    }

    private int[] columnWidths(int maxWidth, int[][][] intrinsic) {
        int padding = 2 * cellPaddingX;
        int[] widths = new int[columnCount];
        Arrays.fill(widths, 1 + padding);
        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < columnCount; c++) {
                widths[c] = Math.max(widths[c], Math.max(1, intrinsic[r][c][1]) + padding);
            }
        }
        if (maxWidth <= 0) {
            return widths;
        }
        int maxContent = Math.max(1, maxWidth - verticalBorderCount() - Math.max(0, columnCount - 1) * interColumnGap());
        int current = Arrays.stream(widths).sum();
        if (current == maxContent) {
            return widths;
        }
        if (current < maxContent) {
            return columnWidthMode == ColumnWidthMode.FULL ? expand(widths, maxContent) : widths;
        }
        if (wrapMode == WrapMode.NONE) {
            return widths;
        }
        return columnFitter == ColumnFitter.BALANCED ? fitBalanced(widths, maxContent, 1 + padding)
                : allocateProportional(widths, maxContent, 1 + padding);
    }

    private static int[] expand(int[] widths, int target) {
        int[] expanded = widths.clone();
        int total = Arrays.stream(expanded).sum();
        if (total >= target) {
            return expanded;
        }
        int extra = target - total;
        int shared = extra / expanded.length;
        int remainder = extra % expanded.length;
        for (int i = 0; i < expanded.length; i++) {
            expanded[i] += shared + (i < remainder ? 1 : 0);
        }
        return expanded;
    }

    /** Compares the priority of growing a column, as growth² / capacity, exactly. */
    private static int comparePriority(long leftGrowth, long leftCapacity, long rightGrowth, long rightCapacity) {
        return Long.compare(leftGrowth * leftGrowth * rightCapacity, rightGrowth * rightGrowth * leftCapacity);
    }

    /** Shrinks columns to {@code target} in proportion to the square root of their spare width. */
    static int[] allocateProportional(int[] widths, int target, int minWidth) {
        int n = widths.length;
        int[] base = new int[n];
        int[] capacity = new int[n];
        long totalBase = 0;
        long totalCapacity = 0;
        for (int i = 0; i < n; i++) {
            base[i] = Math.max(minWidth, widths[i]);
            capacity[i] = base[i] - minWidth;
            totalBase += base[i];
            totalCapacity += capacity[i];
        }
        long available = Math.min(Math.max(0, (long) target - (long) minWidth * n), totalBase - (long) minWidth * n);
        int[] out = new int[n];
        if (available == 0) {
            Arrays.fill(out, minWidth);
            return out;
        }
        if (available == totalCapacity) {
            return base;
        }
        double[] weights = new double[n];
        List<Integer> active = new ArrayList<>();
        boolean allEqual = true;
        for (int i = 0; i < n; i++) {
            weights[i] = Math.sqrt(capacity[i]);
            if (capacity[i] > 0) {
                active.add(i);
            }
            allEqual &= capacity[i] == capacity[0];
        }
        if (active.size() == n && allEqual) {
            long shared = available / n;
            long remainder = available % n;
            for (int i = 0; i < n; i++) {
                out[i] = (int) (minWidth + shared + (i < remainder ? 1 : 0));
            }
            return out;
        }
        active.sort((a, b) -> Double.compare(weights[a], weights[b]));
        long[] growth = new long[n];
        double remaining = available;
        double totalWeight = 0;
        for (int i : active) {
            totalWeight += weights[i];
        }
        for (int i : active) {
            if (remaining / totalWeight <= weights[i]) {
                break;
            }
            growth[i] = capacity[i];
            remaining -= capacity[i];
            totalWeight -= weights[i];
        }
        double level = remaining / totalWeight;
        for (int i : active) {
            if (growth[i] == capacity[i]) {
                continue;
            }
            growth[i] = Math.min(capacity[i], (long) Math.floor(level * weights[i]));
        }
        long allocated = Arrays.stream(growth).sum();
        while (allocated > available) {
            int worst = -1;
            for (int i = 0; i < n; i++) {
                if (growth[i] == 0) {
                    continue;
                }
                int comparison = worst == -1 ? 1 : comparePriority(growth[i], capacity[i], growth[worst], capacity[worst]);
                if (comparison > 0 || comparison == 0 && i > worst) {
                    worst = i;
                }
            }
            if (worst == -1) {
                break;
            }
            growth[worst]--;
            allocated--;
        }
        while (allocated < available) {
            int best = -1;
            for (int i = 0; i < n; i++) {
                if (growth[i] >= capacity[i]) {
                    continue;
                }
                int comparison = best == -1 ? -1
                        : comparePriority(growth[i] + 1, capacity[i], growth[best] + 1, capacity[best]);
                if (comparison < 0) {
                    best = i;
                }
            }
            if (best == -1) {
                break;
            }
            growth[best]++;
            allocated++;
        }
        for (int i = 0; i < n; i++) {
            out[i] = (int) (growth[i] + minWidth);
        }
        return out;
    }

    /** Shrinks columns toward an even share first, then by the square root of what each can lose. */
    static int[] fitBalanced(int[] widths, int target, int minWidth) {
        int n = widths.length;
        int[] base = new int[n];
        for (int i = 0; i < n; i++) {
            base[i] = Math.max(1, widths[i]);
        }
        int total = Arrays.stream(base).sum();
        if (n == 0 || total <= target) {
            return base;
        }
        int evenShare = Math.max(minWidth, target / n);
        int[] preferred = new int[n];
        for (int i = 0; i < n; i++) {
            preferred[i] = Math.min(base[i], evenShare);
        }
        int[] floor;
        if (Arrays.stream(preferred).sum() <= target) {
            floor = preferred;
        } else {
            floor = new int[n];
            Arrays.fill(floor, minWidth);
        }
        int clampedTarget = Math.max(Arrays.stream(floor).sum(), target);
        if (total <= clampedTarget) {
            return base;
        }
        int[] shrinkable = new int[n];
        int totalShrinkable = 0;
        for (int i = 0; i < n; i++) {
            shrinkable[i] = base[i] - floor[i];
            totalShrinkable += shrinkable[i];
        }
        if (totalShrinkable <= 0) {
            return floor.clone();
        }
        int[] shrink = shrinkByWeight(shrinkable, total - clampedTarget);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = Math.max(floor[i], base[i] - shrink[i]);
        }
        return out;
    }

    private static int[] shrinkByWeight(int[] shrinkable, int target) {
        int n = shrinkable.length;
        int[] shrink = new int[n];
        if (target <= 0) {
            return shrink;
        }
        double[] weights = new double[n];
        double totalWeight = 0;
        for (int i = 0; i < n; i++) {
            weights[i] = shrinkable[i] <= 0 ? 0 : Math.sqrt(shrinkable[i]);
            totalWeight += weights[i];
        }
        if (totalWeight <= 0) {
            return shrink;
        }
        double[] fractions = new double[n];
        int used = 0;
        for (int i = 0; i < n; i++) {
            if (shrinkable[i] <= 0 || weights[i] <= 0) {
                continue;
            }
            double exact = weights[i] / totalWeight * target;
            int whole = (int) Math.min(shrinkable[i], Math.floor(exact));
            shrink[i] = whole;
            fractions[i] = exact - whole;
            used += whole;
        }
        int remaining = target - used;
        while (remaining > 0) {
            int best = -1;
            double bestFraction = -1;
            for (int i = 0; i < n; i++) {
                if (shrinkable[i] - shrink[i] <= 0) {
                    continue;
                }
                if (best == -1 || fractions[i] > bestFraction
                        || fractions[i] == bestFraction && shrinkable[i] > shrinkable[best]) {
                    best = i;
                    bestFraction = fractions[i];
                }
            }
            if (best == -1) {
                break;
            }
            shrink[best]++;
            fractions[best] = 0;
            remaining--;
        }
        return shrink;
    }

    private int[] rowHeights(int[] widths, int[][][] intrinsic) {
        int[] heights = new int[rowCount];
        Arrays.fill(heights, 1 + 2 * cellPaddingY);
        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < columnCount; c++) {
                int width = Math.max(1, widths[c] - 2 * cellPaddingX);
                int[] measured = wrapMode == WrapMode.NONE || intrinsic[r][c][1] <= width ? intrinsic[r][c]
                        : cells[r][c].view().measure(width);
                heights[r] = Math.max(heights[r], Math.max(1, measured[0]) + 2 * cellPaddingY);
            }
        }
        return heights;
    }

    private static int[] offsets(int[] parts, boolean start, boolean end, boolean inner, int gap) {
        int[] offsets = new int[parts.length + 1];
        offsets[0] = start ? 0 : -1;
        int cursor = offsets[0];
        for (int i = 0; i < parts.length; i++) {
            int separator = i < parts.length - 1 ? (inner ? 1 : gap) : end ? 1 : 0;
            cursor += parts[i] + separator;
            offsets[i + 1] = cursor;
        }
        return offsets;
    }

    /** The table's computed size in cells, as {@code {width, height}}. */
    public int[] tableSize() {
        ensureLayout();
        return new int[] {layout.tableWidth(), layout.tableHeight()};
    }

    /** The computed width of each column, padding included. */
    public int[] columnWidths() {
        ensureLayout();
        return layout.columnWidths().clone();
    }

    /** The computed height of each row, padding included. */
    public int[] rowHeights() {
        ensureLayout();
        return layout.rowHeights().clone();
    }

    // ---- paint ------------------------------------------------------------------------------------------------------

    @Override
    protected void handlePaint(Painter painter) {
        if (isDestroyed()) {
            return;
        }
        ensureLayout();
        int width = painter.width();
        int height = painter.height();
        painter.pushScissor(0, 0, width, height);
        try {
            if (!backgroundColor.isTransparent()) {
                painter.fillRect(0, 0, width, height, backgroundColor);
            }
            if (showBorders) {
                drawGrid(painter);
            }
            for (int r = 0; r < rowCount; r++) {
                int y = layout.rowOffsets()[r] + 1 + cellPaddingY;
                for (int c = 0; c < columnCount; c++) {
                    int x = layout.columnOffsets()[c] + 1 + cellPaddingX;
                    painter.recorder().drawTextView(cells[r][c].view(), painter.originX() + x, painter.originY() + y);
                }
            }
        } finally {
            painter.popScissor();
        }
    }

    private void drawGrid(Painter painter) {
        boolean inner = border;
        boolean outer = outerBorder;
        if (rowCount == 0 || columnCount == 0 || !inner && !outer) {
            return;
        }
        int[] chars = borderStyle.chars();
        int[] columns = layout.columnOffsets();
        int[] rows = layout.rowOffsets();
        int width = painter.width();
        int height = painter.height();
        int firstColumn = 0;
        while (firstColumn <= columnCount && columns[firstColumn] < 0) {
            firstColumn++;
        }
        for (int r = 0; r <= rowCount; r++) {
            boolean outerRow = r == 0 || r == rowCount;
            int y = rows[r];
            if (y >= height) {
                break;
            }
            if ((outerRow ? outer : inner) && y >= 0) {
                for (int c = firstColumn; c <= columnCount; c++) {
                    boolean outerColumn = c == 0 || c == columnCount;
                    boolean vertical = outerColumn ? outer : inner;
                    int x = columns[c];
                    if (x >= width) {
                        break;
                    }
                    if (!vertical || x < 0) {
                        continue;
                    }
                    cell(painter, x, y, junction(chars, r > 0, r < rowCount, c > 0, c < columnCount));
                }
                for (int c = Math.max(0, firstColumn - 1); c < columnCount; c++) {
                    boolean boundaryAfter = c < columnCount - 1 ? inner : outer;
                    int start = columns[c] + 1;
                    int end = columns[c + 1] + (boundaryAfter ? 0 : 1);
                    if (start >= width) {
                        break;
                    }
                    for (int x = Math.max(0, start); x < Math.min(width, end); x++) {
                        cell(painter, x, y, chars[4]);
                    }
                }
            }
            if (r >= rowCount) {
                break;
            }
            boolean boundaryAfter = r < rowCount - 1 ? inner : outer;
            int end = rows[r + 1] + (boundaryAfter ? 0 : 1);
            for (int cy = Math.max(0, y + 1); cy < end && cy < height; cy++) {
                for (int c = firstColumn; c <= columnCount; c++) {
                    boolean outerColumn = c == 0 || c == columnCount;
                    int x = columns[c];
                    if (x >= width) {
                        break;
                    }
                    if ((outerColumn ? outer : inner) && x >= 0) {
                        cell(painter, x, cy, chars[5]);
                    }
                }
            }
        }
    }

    private void cell(Painter painter, int x, int y, int codePoint) {
        painter.drawText(Character.toString(codePoint), x, y, borderColor, borderBackgroundColor, Attributes.NONE);
    }

    /** The border glyph joining the given directions; chars are TL, TR, BL, BR, H, V, ┬, ┴, ├, ┤, ┼. */
    private static int junction(int[] chars, boolean up, boolean down, boolean left, boolean right) {
        if (up && down && left && right) {
            return chars[10];
        }
        if (down && left && right) {
            return chars[6];
        }
        if (up && left && right) {
            return chars[7];
        }
        if (up && down && right) {
            return chars[8];
        }
        if (up && down && left) {
            return chars[9];
        }
        if (down && right) {
            return chars[0];
        }
        if (down && left) {
            return chars[1];
        }
        if (up && right) {
            return chars[2];
        }
        if (up && left) {
            return chars[3];
        }
        return up || down ? chars[5] : chars[4];
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    private int[] cellAt(int x, int y) {
        if (rowCount == 0 || columnCount == 0 || x < 0 || y < 0 || x >= layout.tableWidth() || y >= layout.tableHeight()) {
            return null;
        }
        int row = -1;
        for (int r = 0; r < rowCount; r++) {
            int top = layout.rowOffsets()[r] + 1;
            if (y >= top && y < top + layout.rowHeights()[r]) {
                row = r;
                break;
            }
        }
        int column = columnAt(x);
        return row < 0 || column < 0 ? null : new int[] {row, column};
    }

    private int columnAt(int x) {
        if (columnCount == 0 || x < 0 || x >= layout.tableWidth()) {
            return -1;
        }
        for (int c = 0; c < columnCount; c++) {
            int left = layout.columnOffsets()[c] + 1;
            if (x >= left && x < left + layout.columnWidths()[c]) {
                return c;
            }
        }
        return -1;
    }

    private int rowForY(int y) {
        if (rowCount == 0 || y < 0) {
            return 0;
        }
        for (int r = 0; r < rowCount; r++) {
            if (y <= layout.rowOffsets()[r] + layout.rowHeights()[r]) {
                return r;
            }
        }
        return rowCount - 1;
    }

    @Override
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {
        if (isDestroyed() || app().isClosed() || !selectable) {
            return;
        }
        ensureLayout();
        Rect rect = layout(Observation.PAINT);
        int ox = (int) Math.floor(rect.screenX());
        int oy = (int) Math.floor(rect.screenY());
        int[] local = {anchorX - ox, anchorY - oy, focusX - ox, focusY - oy};
        lastSelection = local;
        applySelection(local, !extend, unit == null ? SelectionUnit.CELL : unit);
        requestRender();
    }

    private void applySelection(int[] local, boolean start, SelectionUnit unit) {
        SelectionColors colors = selectionColors();
        int ax = local[0];
        int ay = local[1];
        int fx = local[2];
        int fy = local[3];
        if (ax == fx && ay == fy) {
            resetCells();
            lastMode = null;
            int[] pressed = cellAt(ax, ay);
            if (pressed != null) {
                int x = ax - (layout.columnOffsets()[pressed[1]] + 1 + cellPaddingX);
                int y = ay - (layout.rowOffsets()[pressed[0]] + 1 + cellPaddingY);
                cells[pressed[0]][pressed[1]].view().selectLocal(x, y, x, y, false, unit, colors);
            }
            return;
        }
        int firstRow = rowForY(Math.min(ay, fy));
        int lastRow = rowForY(Math.max(ay, fy));
        int[] anchorCell = cellAt(ax, ay);
        int[] focusCell = cellAt(fx, fy);
        int anchorColumn = anchorCell != null ? anchorCell[1] : columnAt(ax);
        Mode mode;
        if (anchorCell != null && focusCell != null && Arrays.equals(anchorCell, focusCell)) {
            mode = Mode.SINGLE_CELL;
        } else if (anchorColumn >= 0 && columnAt(fx) == anchorColumn) {
            mode = Mode.COLUMN_LOCKED;
        } else {
            mode = Mode.GRID;
        }
        boolean modeChanged = lastMode != mode;
        lastMode = mode;
        for (int r = 0; r < rowCount; r++) {
            if (r < firstRow || r > lastRow) {
                for (Cell cell : cells[r]) {
                    cell.view().clearSelection();
                }
                continue;
            }
            int top = layout.rowOffsets()[r] + 1 + cellPaddingY;
            for (int c = 0; c < columnCount; c++) {
                TextView view = cells[r][c].view();
                boolean isAnchor = anchorCell != null && anchorCell[0] == r && anchorCell[1] == c;
                if (mode == Mode.COLUMN_LOCKED && c != anchorColumn || mode == Mode.SINGLE_CELL && !isAnchor) {
                    view.clearSelection();
                    continue;
                }
                int left = layout.columnOffsets()[c] + 1 + cellPaddingX;
                int sax = ax - left;
                int say = ay - top;
                int sfx = fx - left;
                int sfy = fy - top;
                boolean force = isAnchor && mode != Mode.SINGLE_CELL;
                if (force) {
                    sax = -1;
                    say = 0;
                    sfx = Math.max(1, layout.columnWidths()[c] - 2 * cellPaddingX);
                    sfy = Math.max(1, layout.rowHeights()[r] - 2 * cellPaddingY);
                }
                boolean isFocus = focusCell != null && focusCell[0] == r && focusCell[1] == c;
                SelectionUnit cellUnit = isFocus ? unit : SelectionUnit.CELL;
                boolean set = start || modeChanged || force || cellUnit != SelectionUnit.CELL;
                view.selectLocal(sax, say, sfx, sfy, !set, cellUnit, colors);
            }
        }
    }

    private void resetCells() {
        forEachCell(cell -> cell.view().clearSelection());
    }

    @Override
    public void dispatchClearSelection() {
        lastSelection = null;
        lastMode = null;
        if (!isDestroyed() && !app().isClosed()) {
            resetCells();
            requestRender();
        }
    }

    /** Whether any cell has selected text. */
    public boolean hasSelection() {
        for (Cell[] row : cells) {
            for (Cell cell : row) {
                String text = cell.view().selectedText();
                if (text != null && !text.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public String selectedText() {
        if (isDestroyed() || app().isClosed()) {
            return null;
        }
        List<String> rows = new ArrayList<>();
        for (Cell[] row : cells) {
            List<String> selected = new ArrayList<>();
            for (Cell cell : row) {
                String text = cell.view().selectedText();
                if (text != null && !text.isEmpty()) {
                    selected.add(text);
                }
            }
            if (!selected.isEmpty()) {
                rows.add(String.join("\t", selected));
            }
        }
        return rows.isEmpty() ? null : String.join("\n", rows);
    }

    @Override
    protected void onDestroy() {
        app().unregisterLifecyclePass(this);
        node().setMeasure(null);
        destroyCells(cells);
        cells = new Cell[0][];
        rowCount = 0;
        columnCount = 0;
    }
}
