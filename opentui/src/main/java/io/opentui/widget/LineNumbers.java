package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.theme.Theme;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A gutter of right-aligned line numbers, as the Rust binding's {@code LineNumbers}: one row per line from
 * {@link #scrollOffset(int)}, with an optional sign before each number (such as {@code +} or a diagnostic marker), a
 * highlighted active line, and per-line background tints. Lines count from 0 in the API and show from
 * {@link #startNumber(int)}, 1 by default. The gutter sizes its own width to the widest number and sign.
 */
public class LineNumbers extends Widget<LineNumbers> {
    /** A marker shown before a line's number. */
    public record LineSign(String text, Color color) {
        public LineSign {
            text = Objects.requireNonNullElse(text, "");
        }
    }

    private final Map<Integer, LineSign> signs = new HashMap<>();
    private final Map<Integer, Color> lineColors = new HashMap<>();
    private final Map<Integer, Integer> numbers = new HashMap<>();
    private int lineCount;
    private int scrollOffset;
    private int activeLine = -1;
    private int startNumber = 1;
    private int minDigits = 1;
    private int paddingRight = 1;
    private Color fg;
    private Color activeFg;
    private Color gutterBg = Color.TRANSPARENT;
    private Color activeBg = Color.TRANSPARENT;

    public LineNumbers(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.muted();
        activeFg = theme.foreground();
        addHooks(Hooks.RENDER_SELF);
        shrink(0);
        updateWidth();
    }

    private int signWidth() {
        int widest = 0;
        for (LineSign sign : signs.values()) {
            widest = Math.max(widest, Cells.width(sign.text()));
        }
        return widest;
    }

    private int digits() {
        int last = startNumber + Math.max(0, lineCount - 1);
        for (int number : numbers.values()) {
            last = Math.max(last, number);
        }
        return Math.max(minDigits, Integer.toString(Math.max(0, last)).length());
    }

    /** The gutter's width in cells: a space, the sign column, the number, and the right padding. */
    public int gutterWidth() {
        int signs = signWidth();
        return 1 + (signs > 0 ? signs + 1 : 0) + digits() + paddingRight;
    }

    private void updateWidth() {
        width(gutterWidth());
    }

    public LineNumbers lineCount(int count) {
        lineCount = Math.max(0, count);
        updateWidth();
        return this;
    }

    public int lineCount() {
        return lineCount;
    }

    /** The line shown on the gutter's first row. */
    public LineNumbers scrollOffset(int offset) {
        scrollOffset = Math.max(0, offset);
        requestRender();
        return this;
    }

    public int scrollOffset() {
        return scrollOffset;
    }

    /** The number shown for line 0; 1 by default. */
    public LineNumbers startNumber(int number) {
        startNumber = number;
        updateWidth();
        return this;
    }

    /** Shows {@code number} for one line instead of its position, as a diff's old or new line number. */
    public LineNumbers lineNumber(int line, int number) {
        numbers.put(line, number);
        updateWidth();
        return this;
    }

    /** Shows no number for a line. */
    public LineNumbers hideNumber(int line) {
        numbers.put(line, Integer.MIN_VALUE);
        requestRender();
        return this;
    }

    public LineNumbers clearLineNumbers() {
        numbers.clear();
        updateWidth();
        return this;
    }

    public LineNumbers minDigits(int digits) {
        minDigits = Math.max(1, digits);
        updateWidth();
        return this;
    }

    public LineNumbers paddingRight(int cells) {
        paddingRight = Math.max(0, cells);
        updateWidth();
        return this;
    }

    public LineNumbers setSign(int line, LineSign sign) {
        if (sign == null) {
            signs.remove(line);
        } else {
            signs.put(line, sign);
        }
        updateWidth();
        return this;
    }

    public LineNumbers clearSigns() {
        signs.clear();
        updateWidth();
        return this;
    }

    /** Tints a line's row, or removes the tint with {@code null}. */
    public LineNumbers lineColor(int line, Color color) {
        if (color == null) {
            lineColors.remove(line);
        } else {
            lineColors.put(line, color);
        }
        requestRender();
        return this;
    }

    public LineNumbers clearLineColors() {
        lineColors.clear();
        requestRender();
        return this;
    }

    /** The line drawn in the active color, or -1 for none. */
    public LineNumbers activeLine(int line) {
        activeLine = line;
        requestRender();
        return this;
    }

    public int activeLine() {
        return activeLine;
    }

    public LineNumbers fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public LineNumbers activeFg(Color color) {
        activeFg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public LineNumbers gutterBg(Color color) {
        gutterBg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public LineNumbers activeBg(Color color) {
        activeBg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    /** The text of one gutter row, without colors. */
    public String rowText(int line) {
        int signWidth = signWidth();
        StringBuilder text = new StringBuilder(" ");
        if (signWidth > 0) {
            LineSign sign = signs.get(line);
            text.append(Cells.fit(sign == null ? "" : sign.text(), signWidth, io.opentui.style.Alignment.LEFT))
                    .append(' ');
        }
        Integer number = numbers.get(line);
        String shown = number == null ? Integer.toString(startNumber + line)
                : number == Integer.MIN_VALUE ? "" : Integer.toString(number);
        text.append(Cells.fit(shown, digits(), io.opentui.style.Alignment.RIGHT));
        text.append(" ".repeat(paddingRight));
        return text.toString();
    }

    @Override
    protected void handlePaint(Painter painter) {
        int width = painter.width();
        int height = painter.height();
        if (gutterBg.a() > 0) {
            painter.clear(gutterBg);
        }
        int signWidth = signWidth();
        for (int row = 0; row < height; row++) {
            int line = scrollOffset + row;
            if (line >= lineCount) {
                break;
            }
            Color tint = lineColors.get(line);
            boolean active = line == activeLine;
            if (tint != null) {
                painter.fillRect(0, row, width, 1, tint);
            } else if (active && activeBg.a() > 0) {
                painter.fillRect(0, row, width, 1, activeBg);
            }
            String text = rowText(line);
            painter.drawText(text, 0, row, active ? activeFg : fg, null, Attributes.NONE);
            LineSign sign = signs.get(line);
            if (sign != null && sign.color() != null && signWidth > 0) {
                painter.drawText(sign.text(), 1, row, sign.color());
            }
        }
    }
}
