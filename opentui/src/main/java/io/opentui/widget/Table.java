package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.app.Handlers;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.layout.Rect;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * A table of rows under column headers, with an optional selected row, as the Rust binding's {@code Table}: painted
 * each frame with a {@link Painter}. Columns are fixed, sized to their content, or share the free space by weight,
 * with one space between them. The rows scroll to keep the selection in view.
 *
 * <p>Keys while focused: Up / k and Down / j move the selection (from none, to the first row), PageUp / PageDown a view,
 * Home / End to the ends, Enter chooses. A click selects and chooses a row; the wheel scrolls.
 */
public class Table extends Widget<Table> {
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

    public Table(App app) {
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

    public Table columns(List<Column> columns) {
        this.columns = List.copyOf(columns);
        requestRender();
        return this;
    }

    /** Columns with these headers, sharing the width equally. */
    public Table columns(String... headers) {
        List<Column> list = new ArrayList<>();
        for (String header : headers) {
            list.add(Column.of(header));
        }
        return columns(list);
    }

    public List<Column> columns() {
        return columns;
    }

    public Table rows(List<List<String>> rows) {
        List<List<String>> copy = new ArrayList<>(rows.size());
        for (List<String> row : rows) {
            copy.add(List.copyOf(row));
        }
        this.rows = List.copyOf(copy);
        if (selected >= this.rows.size()) {
            selected = this.rows.size() - 1;
        }
        offset = Math.clamp(offset, 0, Math.max(0, this.rows.size() - 1));
        requestRender();
        return this;
    }

    public List<List<String>> rows() {
        return rows;
    }

    public int rowCount() {
        return rows.size();
    }

    public Table showHeader(boolean show) {
        showHeader = show;
        requestRender();
        return this;
    }

    /** Whether every other row has a tinted background. */
    public Table striped(boolean striped) {
        this.striped = striped;
        requestRender();
        return this;
    }

    /** Selects a row, or none with -1, without calling the change handlers. */
    public Table selectedRow(int row) {
        selected = rows.isEmpty() || row < 0 ? -1 : Math.min(row, rows.size() - 1);
        requestRender();
        return this;
    }

    /** The selected row, or -1. */
    public int selectedRow() {
        return selected;
    }

    /** The first row shown. */
    public int scrollOffset() {
        return offset;
    }

    public Table fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Table headerColors(Color fg, Color bg) {
        headerFg = Objects.requireNonNull(fg, "fg");
        headerBg = Objects.requireNonNull(bg, "bg");
        requestRender();
        return this;
    }

    public Table stripeBg(Color color) {
        stripeBg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Table selectedColors(Color fg, Color bg) {
        selectedFg = Objects.requireNonNull(fg, "fg");
        selectedBg = Objects.requireNonNull(bg, "bg");
        requestRender();
        return this;
    }

    /** Called with the new row when the selection moves. */
    public HandlerId onChange(BiConsumer<Cx, Integer> handler) {
        return changeHandlers.add(handler);
    }

    /** Called with the row chosen with Enter or a click. */
    public HandlerId onSelect(BiConsumer<Cx, Integer> handler) {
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
                    int widest = Cells.width(columns.get(i).header());
                    for (List<String> row : rows) {
                        if (i < row.size()) {
                            widest = Math.max(widest, Cells.width(row.get(i)));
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
        if (selected >= 0) {
            if (selected < offset) {
                offset = selected;
            } else if (selected >= offset + visible) {
                offset = selected - visible + 1;
            }
        }
        offset = Math.clamp(offset, 0, Math.max(0, rows.size() - visible));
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
        if (key.isRelease() || rows.isEmpty() || !key.modifiers().withoutLocks().without(Modifiers.SHIFT).isEmpty()) {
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
                Rect rect = layout();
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
                offset = Math.clamp(offset + event.scrollDeltaY(), 0, Math.max(0, rows.size() - visible));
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
        List<String> headers = new ArrayList<>(columns.size());
        for (Column column : columns) {
            headers.add(column.header());
        }
        return headers;
    }

    private void drawRow(Painter painter, int y, List<String> cells, int[] widths, Color color, Attributes attributes) {
        int x = 0;
        for (int i = 0; i < widths.length; i++) {
            String text = i < cells.size() ? cells.get(i) : "";
            if (widths[i] > 0) {
                String fitted = Cells.fit(text, widths[i], columns.get(i).align()).stripTrailing();
                // Keep right-aligned padding; only trailing spaces go.
                painter.drawText(fitted, x, y, color, null, attributes);
            }
            x += widths[i] + 1;
        }
    }
}
