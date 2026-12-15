package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * A table of rows under column headers, with an optional selected row, painted each frame with a {@link Painter}.
 * Columns are fixed, sized to their content, or share the free space by weight, with one space between them. The rows
 * scroll to keep the selection in view.
 *
 * <p>Keys while focused: Up / k and Down / j move the selection (from none, to the first row), PageUp / PageDown a view,
 * Home / End to the ends, Enter chooses. A click selects and chooses a row; the wheel scrolls.
 */
public class TableRenderable extends Renderable<TableRenderable> {
    /** How wide a column is. */
    public sealed interface ColumnWidth permits Fixed, Flex, Auto {}

    /** A fixed number of cells. */
    public record Fixed(int cells) implements ColumnWidth {
        public Fixed {
            cells = Math.max(0, cells);
        }
    }

    /** A share of the space left after fixed and auto columns, by weight. */
    public record Flex(float weight) implements ColumnWidth {
        public Flex {
            weight = Math.max(0f, weight);
        }
    }

    /** As wide as the widest of the header and the cells. */
    public record Auto() implements ColumnWidth {}

    /** One column: its header, width, and the alignment of its cells. */
    public record Column(String header, ColumnWidth width, Alignment align) {
        public Column {
            header = Objects.requireNonNullElse(header, "");
            width = Objects.requireNonNullElse(width, new Flex(1));
            align = Objects.requireNonNullElse(align, Alignment.LEFT);
        }

        /** A left-aligned column that shares the free space equally. */
        public static Column of(String header) {
            return new Column(header, new Flex(1), Alignment.LEFT);
        }

        public static Column of(String header, ColumnWidth width) {
            return new Column(header, width, Alignment.LEFT);
        }
    }

    private final Handlers<Integer> changeHandlers = new Handlers<>();
    private final Handlers<Integer> selectHandlers = new Handlers<>();
    private List<Column> columns = List.of();
    private List<List<String>> rows = List.of();
    private int selected = -1;
    private int offset;
    private boolean showHeader = true;
    private boolean striped;
    private Color fg;
    private Color headerFg;
    private Color headerBg;
    private Color stripeBg;
    private Color selectedBg;
    private Color selectedFg;
    private int paintedRows;

    public TableRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        headerFg = theme.foreground();
        headerBg = theme.surface();
        stripeBg = theme.surface();
        selectedBg = theme.highlight();
        selectedFg = theme.highlightForeground();
        focusable(true);
        addHooks(Hooks.RENDER_SELF);
    }

    public TableRenderable columns(List<Column> columns) {
        this.columns = List.copyOf(columns);
        return rendered();
    }

    /** Columns with these headers, sharing the width equally. */
    public TableRenderable columns(String... headers) {
        return columns(Arrays.stream(headers).map(Column::of).toList());
    }

    public List<Column> columns() {
        return columns;
    }

    public TableRenderable rows(List<List<String>> rows) {
        List<List<String>> copy = new ArrayList<>(rows.size());
        for (List<String> row : rows) {
            if (row == null) {
                copy.add(List.of());
            } else {
                List<String> cells = new ArrayList<>(row.size());
                for (String cell : row) {
                    cells.add(cell == null ? "" : cell);
                }
                copy.add(Collections.unmodifiableList(cells));
            }
        }
        this.rows = Collections.unmodifiableList(copy);
        if (selected >= this.rows.size()) {
            selected = this.rows.size() - 1;
        }
        offset = Math.clamp(offset, 0, Math.max(0, this.rows.size() - 1));
        return rendered();
    }

    public List<List<String>> rows() {
        return rows;
    }

    public int rowCount() {
        return rows.size();
    }

    public TableRenderable showHeader(boolean show) {
        showHeader = show;
        return rendered();
    }

    /** Whether every other row has a tinted background. */
    public TableRenderable striped(boolean striped) {
        this.striped = striped;
        return rendered();
    }

    /** Selects a row (scrolling it into view), or none with -1, without calling the change handlers. */
    public TableRenderable selectedRow(int row) {
        selected = rows.isEmpty() || row < 0 ? -1 : Math.min(row, rows.size() - 1);
        if (selected >= 0) {
            follow(bodyRows());
        }
        return rendered();
    }

    /** The selected row, or -1. */
    public int selectedRow() {
        return selected;
    }

    /** The first row shown. */
    public int scrollOffset() {
        return offset;
    }

    /** Alias for {@link #scrollOffset()}. */
    public int scrollTop() {
        return offset;
    }

    public TableRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TableRenderable headerColors(Color fg, Color bg) {
        headerFg = Objects.requireNonNull(fg, "fg");
        headerBg = Objects.requireNonNull(bg, "bg");
        return rendered();
    }

    public TableRenderable stripeBg(Color color) {
        stripeBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TableRenderable selectedColors(Color fg, Color bg) {
        selectedFg = Objects.requireNonNull(fg, "fg");
        selectedBg = Objects.requireNonNull(bg, "bg");
        return rendered();
    }

    /** Called with the new row when the selection moves. */
    public TableRenderable onChange(BiConsumer<Cx, Integer> handler) {
        addChangeHandler(handler);
        return this;
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(BiConsumer<Cx, Integer> handler) {
        return changeHandlers.add(handler);
    }

    /** Called with the row chosen with Enter or a click. */
    public TableRenderable onSelect(BiConsumer<Cx, Integer> handler) {
        addSelectHandler(handler);
        return this;
    }

    /** Adds a select handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addSelectHandler(BiConsumer<Cx, Integer> handler) {
        return selectHandlers.add(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | selectHandlers.remove(id) | super.removeHandler(id);
    }

    // ---- layout -------------------------------------------------------------------------------------------------

    /** Column widths in cells for a table {@code width} cells wide. */
    public int[] columnWidths(int width) {
        int count = columns.size();
        int[] widths = new int[count];
        if (count == 0) {
            return widths;
        }
        int free = Math.max(0, width - (count - 1));
        float weights = 0;
        for (int i = 0; i < count; i++) {
            switch (columns.get(i).width()) {
                case Fixed fixed -> widths[i] = fixed.cells();
                case Auto auto -> {
                    int widest = Cells.width(app(), columns.get(i).header());
                    for (List<String> row : rows) {
                        if (i < row.size()) {
                            widest = Math.max(widest, Cells.width(app(), row.get(i)));
                        }
                    }
                    widths[i] = widest;
                }
                case Flex flex -> weights += flex.weight();
            }
            if (!(columns.get(i).width() instanceof Flex)) {
                widths[i] = Math.min(widths[i], free);
                free -= widths[i];
            }
        }
        if (weights > 0) {
            int left = free;
            int lastFlex = -1;
            for (int i = 0; i < count; i++) {
                if (columns.get(i).width() instanceof Flex flex) {
                    widths[i] = (int) Math.floor(free * (flex.weight() / weights));
                    left -= widths[i];
                    lastFlex = i;
                }
            }
            if (lastFlex >= 0) {
                widths[lastFlex] += Math.max(0, left);
            }
        }
        return widths;
    }

    private int headerRows() {
        return showHeader && !columns.isEmpty() ? 1 : 0;
    }

    private int bodyRows() {
        int height = paintedRows > 0 ? paintedRows : layout().intHeight() - headerRows();
        return Math.max(1, height);
    }

    private void follow(int visible) {
        offset = OptionList.follow(selected, offset, visible, rows.size());
    }

    // ---- behavior -----------------------------------------------------------------------------------------------

    private void moveTo(Cx cx, int row) {
        if (rows.isEmpty()) {
            return;
        }
        int next = Math.clamp(row, 0, rows.size() - 1);
        if (next == selected) {
            return;
        }
        selected = next;
        follow(bodyRows());
        requestRender();
        changeHandlers.emit(cx, selected);
    }

    private void move(Cx cx, int delta) {
        moveTo(cx, selected < 0 ? 0 : selected + delta);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (!RenderableKeys.plainKey(key) || rows.isEmpty()) {
            return false;
        }
        if (key.code() instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'k' -> move(cx, -1);
                case 'j' -> move(cx, 1);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case UP -> move(cx, -1);
                case DOWN -> move(cx, 1);
                case PAGE_UP -> move(cx, -bodyRows());
                case PAGE_DOWN -> move(cx, bodyRows());
                case HOME -> moveTo(cx, 0);
                case END -> moveTo(cx, rows.size() - 1);
                case ENTER, LINE_FEED -> {
                    if (selected >= 0) {
                        selectHandlers.emit(cx, selected);
                    }
                }
                default -> {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (rows.isEmpty()) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                Rect rect = layout(Observation.PAINT);
                int line = event.y() - rect.y() - headerRows();
                int row = offset + line;
                if (line < 0 || row >= rows.size()) {
                    return false;
                }
                moveTo(cx, row);
                selectHandlers.emit(cx, row);
                return true;
            }
            case SCROLL_UP, SCROLL_DOWN -> {
                int visible = bodyRows();
                int before = offset;
                int delta = event.scrollDeltaY() * ScrollBoxRenderable.WHEEL_ROWS;
                offset = Math.clamp(offset + delta, 0, Math.max(0, rows.size() - visible));
                requestRender();
                return offset != before;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    protected void handlePaint(Painter painter) {
        int width = painter.width();
        int height = painter.height();
        int header = headerRows();
        int visible = Math.max(1, height - header);
        paintedRows = visible;
        // Scrolling by wheel leaves the selection; keyboard moves bring it back into view.
        offset = Math.clamp(offset, 0, Math.max(0, rows.size() - visible));
        int[] widths = columnWidths(width);
        if (header > 0) {
            painter.fillRect(0, 0, width, 1, headerBg);
            drawRow(painter, 0, headerTexts(), widths, headerFg, Attributes.BOLD);
        }
        for (int line = 0; line < visible && offset + line < rows.size(); line++) {
            int row = offset + line;
            int y = header + line;
            boolean isSelected = row == selected;
            if (isSelected) {
                painter.fillRect(0, y, width, 1, selectedBg);
            } else if (striped && row % 2 == 1) {
                painter.fillRect(0, y, width, 1, stripeBg);
            }
            drawRow(painter, y, rows.get(row), widths, isSelected ? selectedFg : fg, Attributes.NONE);
        }
    }

    private List<String> headerTexts() {
        return columns.stream().map(Column::header).toList();
    }

    private void drawRow(Painter painter, int y, List<String> cells, int[] widths, Color color, Attributes attributes) {
        int x = 0;
        for (int i = 0; i < widths.length; i++) {
            String text = i < cells.size() ? cells.get(i) : "";
            if (widths[i] > 0) {
                // Keep right-aligned padding; only trailing spaces go.
                String fitted = Cells.fit(painter, text, widths[i], columns.get(i).align()).stripTrailing();
                painter.drawText(fitted, x, y, color, null, attributes);
            }
            x += widths[i] + 1;
        }
    }
}
