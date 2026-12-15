package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A gutter of right-aligned line numbers: one row per line from {@link #scrollOffset(int)}, with an optional sign
 * before each number (such as {@code +} or a diagnostic marker), a highlighted active line, and per-line background
 * tints. Lines count from 0 in the API and show from {@link #startNumber(int)}, 1 by default. The gutter sizes its
 * own width to the widest number and sign.
 */
public class LineNumberRenderable extends Renderable<LineNumberRenderable> {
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

    public LineNumberRenderable(App app) {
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
            widest = Math.max(widest, Cells.width(app(), sign.text()));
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

    public LineNumberRenderable lineCount(int count) {
        lineCount = Math.max(0, count);
        updateWidth();
        return this;
    }

    public int lineCount() {
        return lineCount;
    }

    /** The line shown on the gutter's first row. */
    public LineNumberRenderable scrollOffset(int offset) {
        scrollOffset = Math.max(0, offset);
        return rendered();
    }

    public int scrollOffset() {
        return scrollOffset;
    }

    /** The number shown for line 0; 1 by default. */
    public LineNumberRenderable startNumber(int number) {
        startNumber = number;
        updateWidth();
        return this;
    }

    /** Alias for {@link #startNumber(int)} using zero-based offset ({@code offset + 1}), matching {@code @opentui/core}'s {@code lineNumberOffset}. */
    public LineNumberRenderable lineNumberOffset(int offset) {
        return startNumber(offset + 1);
    }

    /** Shows {@code number} for one line instead of its position, as a diff's old or new line number. */
    public LineNumberRenderable lineNumber(int line, int number) {
        numbers.put(line, number);
        updateWidth();
        return this;
    }

    /** Shows no number for a line. */
    public LineNumberRenderable hideNumber(int line) {
        numbers.put(line, Integer.MIN_VALUE);
        return rendered();
    }

    public LineNumberRenderable clearLineNumbers() {
        numbers.clear();
        updateWidth();
        return this;
    }

    public LineNumberRenderable minDigits(int digits) {
        minDigits = Math.max(1, digits);
        updateWidth();
        return this;
    }

    public LineNumberRenderable paddingRight(int cells) {
        paddingRight = Math.max(0, cells);
        updateWidth();
        return this;
    }

    public LineNumberRenderable setSign(int line, LineSign sign) {
        if (sign == null) {
            signs.remove(line);
        } else {
            signs.put(line, sign);
        }
        updateWidth();
        return this;
    }

    /** Alias for {@link #setSign(int, LineSign)}, matching {@code @opentui/core}'s {@code setLineSign}. */
    public LineNumberRenderable setLineSign(int line, LineSign sign) {
        return setSign(line, sign);
    }

    public LineNumberRenderable clearSigns() {
        signs.clear();
        updateWidth();
        return this;
    }

    /** Tints a line's row, or removes the tint with {@code null}. */
    public LineNumberRenderable lineColor(int line, Color color) {
        if (color == null) {
            lineColors.remove(line);
        } else {
            lineColors.put(line, color);
        }
        return rendered();
    }

    public LineNumberRenderable clearLineColors() {
        lineColors.clear();
        return rendered();
    }

    /** The line drawn in the active color, or -1 for none. */
    public LineNumberRenderable activeLine(int line) {
        activeLine = line;
        return rendered();
    }

    public int activeLine() {
        return activeLine;
    }

    public LineNumberRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public LineNumberRenderable activeFg(Color color) {
        activeFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    /** The gutter background color (overrides {@link Renderable#bg(Color)}). */
    @Override
    public LineNumberRenderable bg(Color color) {
        return gutterBg(color);
    }

    public LineNumberRenderable gutterBg(Color color) {
        gutterBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public LineNumberRenderable activeBg(Color color) {
        activeBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    /** The text of one gutter row, without colors. */
    public String rowText(int line) {
        return rowText(line, signWidth(), digits());
    }

    private String rowText(int line, int signWidth, int digits) {
        StringBuilder text = new StringBuilder(" ");
        if (signWidth > 0) {
            LineSign sign = signs.get(line);
            text.append(Cells.fit(app(), sign == null ? "" : sign.text(), signWidth, Alignment.LEFT))
                    .append(' ');
        }
        Integer number = numbers.get(line);
        String shown = number == null ? Integer.toString(startNumber + line)
                : number == Integer.MIN_VALUE ? "" : Integer.toString(number);
        text.append(Cells.fit(app(), shown, digits, Alignment.RIGHT));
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
        int digits = digits();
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
            String text = rowText(line, signWidth, digits);
            painter.drawText(text, 0, row, active ? activeFg : fg, null, Attributes.NONE);
            LineSign sign = signs.get(line);
            if (sign != null && sign.color() != null && signWidth > 0) {
                painter.drawText(sign.text(), 1, row, sign.color());
            }
        }
    }
}
