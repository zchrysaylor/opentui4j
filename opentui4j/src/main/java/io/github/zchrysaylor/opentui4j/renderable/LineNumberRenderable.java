package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A line-number gutter beside a text renderable, matching {@code @opentui/core}'s {@code LineNumberRenderable}.
 *
 * <p>It is a row: a gutter, then the {@link #target(Renderable) target}, any renderable that is also a
 * {@link LineInfoProvider}, such as {@link CodeRenderable} or {@link TextRenderable}. The gutter follows the target's
 * visual rows: a wrapped line shows its number on its first row only, and scrolling the target scrolls the numbers.
 * Lines can carry signs before and after the number, gutter and content background colors, hidden numbers and custom
 * numbers. Lines are the target's zero-based source lines.
 */
public class LineNumberRenderable extends Renderable<LineNumberRenderable> {
    /** Text drawn before and after a line's number, each in its own color ({@code null} uses the gutter color). */
    public record LineSign(String before, Color beforeColor, String after, Color afterColor) {
        public static LineSign before(String sign, Color color) {
            return new LineSign(sign, color, null, null);
        }

        public static LineSign after(String sign, Color color) {
            return new LineSign(null, null, sign, color);
        }

        public static LineSign of(String before, Color beforeColor, String after, Color afterColor) {
            return new LineSign(before, beforeColor, after, afterColor);
        }
    }

    /**
     * The background of a line in the gutter and behind its content. A {@code null} content color is the gutter color
     * darkened by 20%.
     */
    public record LineColorConfig(Color gutter, Color content) {
        public static LineColorConfig gutter(Color color) {
            return new LineColorConfig(color, null);
        }

        public static LineColorConfig both(Color gutter, Color content) {
            return new LineColorConfig(gutter, content);
        }
    }

    private final Gutter gutter;
    private final Map<Integer, Color> gutterColors = new HashMap<>();
    private final Map<Integer, Color> contentColors = new HashMap<>();
    private final Map<Integer, LineSign> signs = new LinkedHashMap<>();
    private final Set<Integer> hidden = new HashSet<>();
    private final Map<Integer, Integer> numbers = new HashMap<>();
    private Renderable<?> target;
    private LineInfoProvider info;
    private HandlerId listener;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private int minWidth = 3;
    private int paddingLeft = 1;
    private int paddingRight = 1;
    private int minDigits;
    private int minAfterWidth;
    private int lineNumberOffset;
    private int maxBefore;
    private int maxAfter;
    private boolean internal;

    public LineNumberRenderable(App app) {
        super(app, NodeKind.BOX);
        fg = app.theme().muted();
        row();
        alignItems(Align.STRETCH);
        addHooks(Hooks.RENDER_AFTER);
        gutter = new Gutter(app);
        internal = true;
        try {
            super.insert(0, gutter);
        } finally {
            internal = false;
        }
        sync();
    }

    public <T extends Renderable<?> & LineInfoProvider> LineNumberRenderable(App app, T target) {
        this(app);
        target(target);
    }

    // ---- target -----------------------------------------------------------------------------------------------------

    /** Shows the gutter beside {@code target}, which becomes this renderable's second child. */
    public <T extends Renderable<?> & LineInfoProvider> LineNumberRenderable target(T value) {
        Objects.requireNonNull(value, "target");
        if (value == target) {
            return this;
        }
        if (value.isDestroyed()) {
            throw new IllegalArgumentException("LineNumberRenderable: cannot use a destroyed target");
        }
        clearTarget();
        target = value;
        info = value;
        value.flexGrow(1).flexShrink(1).minWidth(0f);
        internal = true;
        try {
            super.insert(1, value);
        } finally {
            internal = false;
        }
        listener = value.addLineInfoChangeListener(this::sync);
        sync();
        return this;
    }

    /** The target, or {@code null}. */
    public Renderable<?> target() {
        return target;
    }

    /** Removes the target, keeping it alive. */
    public LineNumberRenderable clearTarget() {
        Renderable<?> old = target;
        if (old == null) {
            return this;
        }
        if (listener != null) {
            info.removeLineInfoChangeListener(listener);
        }
        listener = null;
        target = null;
        info = null;
        if (old.parent() == this) {
            internal = true;
            try {
                super.remove(old);
            } finally {
                internal = false;
            }
        }
        sync();
        return this;
    }

    /** Accepts a {@link LineInfoProvider} as the target while there is none; anything else is refused. */
    @Override
    public LineNumberRenderable insert(int index, Renderable<?> child) {
        if (internal) {
            return super.insert(index, child);
        }
        if (target == null && child instanceof LineInfoProvider) {
            return attach(child);
        }
        throw new UnsupportedOperationException(
                "LineNumberRenderable holds only its gutter and one LineInfoProvider target");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private LineNumberRenderable attach(Renderable<?> child) {
        return target((Renderable & LineInfoProvider) child);
    }

    @Override
    public LineNumberRenderable remove(Renderable<?> child) {
        if (internal) {
            return super.remove(child);
        }
        if (child != null && child == target) {
            return clearTarget();
        }
        if (child == gutter) {
            throw new UnsupportedOperationException("LineNumberRenderable: the gutter cannot be removed");
        }
        return super.remove(child);
    }

    @Override
    public LineNumberRenderable clearChildren() {
        return clearTarget();
    }

    private boolean hasLiveTarget() {
        return target != null && !target.isDestroyed() && target.parent() == this;
    }

    // ---- options ----------------------------------------------------------------------------------------------------

    /** The color of the numbers and of signs without their own color. */
    public LineNumberRenderable fg(Color color) {
        fg = color == null ? app().theme().muted() : color;
        return repaint();
    }

    public LineNumberRenderable fg(String color) {
        return fg(color == null ? null : Color.parse(color));
    }

    public Color fg() {
        return fg;
    }

    /** The gutter background; transparent by default. */
    @Override
    public LineNumberRenderable bg(Color color) {
        bg = color == null ? Color.TRANSPARENT : color;
        return repaint();
    }

    @Override
    public LineNumberRenderable bg(String color) {
        return bg(color == null ? null : Color.parse(color));
    }

    public Color bg() {
        return bg;
    }

    /** The narrowest gutter, signs aside; {@code 3} by default. */
    public LineNumberRenderable minWidth(int cells) {
        minWidth = Math.max(0, cells);
        return sync();
    }

    public LineNumberRenderable paddingLeft(int cells) {
        paddingLeft = Math.max(0, cells);
        return sync();
    }

    public LineNumberRenderable paddingRight(int cells) {
        paddingRight = Math.max(0, cells);
        return sync();
    }

    /** Reserves room for at least this many digits. */
    public LineNumberRenderable minDigits(int digits) {
        minDigits = Math.max(0, digits);
        return sync();
    }

    /** Reserves at least this many columns for signs after the numbers. */
    public LineNumberRenderable minAfterWidth(int cells) {
        minAfterWidth = Math.max(0, cells);
        return sync();
    }

    /** Added to every shown line number: with {@code 9}, the first line shows {@code 10}. */
    public LineNumberRenderable lineNumberOffset(int offset) {
        lineNumberOffset = offset;
        return sync();
    }

    public int lineNumberOffset() {
        return lineNumberOffset;
    }

    public LineNumberRenderable showLineNumbers(boolean show) {
        gutter.visible(show);
        return repaint();
    }

    public boolean showLineNumbers() {
        return gutter.isVisible();
    }

    /** The gutter's width in cells, as last computed. */
    public int gutterWidth() {
        return gutter.cells;
    }

    // ---- signs ------------------------------------------------------------------------------------------------------

    public LineNumberRenderable setLineSign(int line, LineSign sign) {
        if (sign == null) {
            signs.remove(line);
        } else {
            signs.put(line, sign);
        }
        return sync();
    }

    public LineNumberRenderable clearLineSign(int line) {
        signs.remove(line);
        return sync();
    }

    public LineNumberRenderable clearAllLineSigns() {
        signs.clear();
        return sync();
    }

    public LineNumberRenderable setLineSigns(Map<Integer, LineSign> value) {
        signs.clear();
        value.forEach(this::putSign);
        return sync();
    }

    private void putSign(Integer line, LineSign sign) {
        if (line != null && sign != null) {
            signs.put(line, sign);
        }
    }

    public Map<Integer, LineSign> getLineSigns() {
        return Map.copyOf(signs);
    }

    // ---- colors -----------------------------------------------------------------------------------------------------

    /** Colors a line's gutter, and its content with the color darkened by 20%. */
    public LineNumberRenderable setLineColor(int line, Color color) {
        return setLineColor(line, LineColorConfig.gutter(color));
    }

    public LineNumberRenderable setLineColor(int line, String color) {
        return setLineColor(line, Color.parse(color));
    }

    public LineNumberRenderable setLineColor(int line, LineColorConfig config) {
        putColor(line, config);
        return repaint();
    }

    private void putColor(int line, LineColorConfig config) {
        gutterColors.remove(line);
        contentColors.remove(line);
        if (config == null) {
            return;
        }
        if (config.gutter() != null) {
            gutterColors.put(line, config.gutter());
        }
        if (config.content() != null) {
            contentColors.put(line, config.content());
        } else if (config.gutter() != null) {
            contentColors.put(line, config.gutter().darken(0.2f));
        }
    }

    public LineNumberRenderable clearLineColor(int line) {
        gutterColors.remove(line);
        contentColors.remove(line);
        return repaint();
    }

    public LineNumberRenderable clearAllLineColors() {
        gutterColors.clear();
        contentColors.clear();
        return repaint();
    }

    public LineNumberRenderable setLineColors(Map<Integer, LineColorConfig> colors) {
        gutterColors.clear();
        contentColors.clear();
        colors.forEach((line, config) -> {
            if (line != null) {
                putColor(line, config);
            }
        });
        return repaint();
    }

    /** Colors lines {@code startLine..endLine}, both included. */
    public LineNumberRenderable highlightLines(int startLine, int endLine, LineColorConfig config) {
        for (int line = startLine; line <= endLine; line++) {
            putColor(line, config);
        }
        return repaint();
    }

    public LineNumberRenderable highlightLines(int startLine, int endLine, Color color) {
        return highlightLines(startLine, endLine, LineColorConfig.gutter(color));
    }

    public LineNumberRenderable clearHighlightLines(int startLine, int endLine) {
        for (int line = startLine; line <= endLine; line++) {
            gutterColors.remove(line);
            contentColors.remove(line);
        }
        return repaint();
    }

    /** The gutter colors by line. */
    public Map<Integer, Color> gutterLineColors() {
        return Map.copyOf(gutterColors);
    }

    /** The content colors by line. */
    public Map<Integer, Color> contentLineColors() {
        return Map.copyOf(contentColors);
    }

    // ---- numbers ----------------------------------------------------------------------------------------------------

    public LineNumberRenderable hideLineNumber(int line) {
        hidden.add(line);
        return repaint();
    }

    public LineNumberRenderable showLineNumber(int line) {
        hidden.remove(line);
        return repaint();
    }

    /** Replaces the set of lines without a number. */
    public LineNumberRenderable hideLineNumbers(Set<Integer> lines) {
        hidden.clear();
        if (lines != null) {
            hidden.addAll(lines);
        }
        return repaint();
    }

    public Set<Integer> hiddenLineNumbers() {
        return Collections.unmodifiableSet(new HashSet<>(hidden));
    }

    /** Shows {@code displayNumber} for {@code line} in place of its own number. */
    public LineNumberRenderable setLineNumber(int line, int displayNumber) {
        numbers.put(line, displayNumber);
        return sync();
    }

    public LineNumberRenderable clearLineNumber(int line) {
        numbers.remove(line);
        return sync();
    }

    /** Replaces every custom number. */
    public LineNumberRenderable lineNumbers(Map<Integer, Integer> value) {
        numbers.clear();
        if (value != null) {
            value.forEach((line, number) -> {
                if (line != null && number != null) {
                    numbers.put(line, number);
                }
            });
        }
        return sync();
    }

    public Map<Integer, Integer> lineNumbers() {
        return Map.copyOf(numbers);
    }

    // ---- layout and paint -------------------------------------------------------------------------------------------

    private LineNumberRenderable repaint() {
        gutter.repaint();
        return rendered();
    }

    /** Recomputes the gutter width from the target's lines and the signs. */
    private LineNumberRenderable sync() {
        if (isDestroyed()) {
            return this;
        }
        if (target != null && (target.isDestroyed() || target.parent() != this)) {
            HandlerId stale = listener;
            LineInfoProvider staleInfo = info;
            listener = null;
            target = null;
            info = null;
            if (stale != null) {
                staleInfo.removeLineInfoChangeListener(stale);
            }
        }
        lastWidthMethod = app().widthMethod();
        maxBefore = 0;
        maxAfter = minAfterWidth;
        for (LineSign sign : signs.values()) {
            if (sign.before() != null) {
                maxBefore = Math.max(maxBefore, Cells.width(app(), sign.before()));
            }
            if (sign.after() != null) {
                maxAfter = Math.max(maxAfter, Cells.width(app(), sign.after()));
            }
        }
        int lines = info == null ? 1 : Math.max(1, info.lineCount());
        long largest = (long) lines + lineNumberOffset;
        for (int number : numbers.values()) {
            largest = Math.max(largest, number);
        }
        int digits = Math.max(largest > 0 ? Long.toString(largest).length() : 1, minDigits);
        int width = Math.max(minWidth, digits + paddingLeft + paddingRight) + maxBefore + maxAfter;
        if (width != gutter.cells) {
            gutter.cells = width;
            gutter.width(width);
        }
        return repaint();
    }

    /** The rows the target's text fills relative to {@code origin}'s top, and the target's first shown row. */
    private int[] textRows(Renderable<?> origin) {
        Rect content = target.layout(Observation.CONTENT);
        Rect box = origin.layout(Observation.PAINT);
        int top = (int) Math.floor(content.screenY()) - (int) Math.floor(box.screenY());
        return new int[] {top, content.intHeight()};
    }

    private WidthMethod lastWidthMethod;

    /** Paints content colors under the target. */
    @Override
    protected void handleRenderAfter(Painter painter) {
        if (contentColors.isEmpty() || !hasLiveTarget()) {
            return;
        }
        int viewTop = Math.max(0, -painter.originY());
        int viewBottom = Math.min(painter.height(), app().height() - painter.originY());
        int[] rows = textRows(this);
        int from = Math.max(viewTop, rows[0]);
        int to = Math.min(viewBottom, rows[0] + rows[1]);
        if (to <= from) {
            return;
        }
        int start = info.scrollY() + from - rows[0];
        int[] sources = info.getLineSources(start, to - from);
        Rect targetRect = target.layout(Observation.PAINT);
        int left = Math.max(0, (int) Math.floor(targetRect.screenX()) - painter.originX());
        int width = Math.min(targetRect.intWidth(), painter.width() - left);
        if (width <= 0) {
            return;
        }
        for (int i = 0; i < sources.length; i++) {
            Color color = contentColors.get(sources[i]);
            if (color != null) {
                painter.fillRect(left, from + i, width, 1, color);
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (listener != null && info != null) {
            info.removeLineInfoChangeListener(listener);
        }
        listener = null;
        target = null;
        info = null;
    }

    /** The gutter: numbers, signs and gutter colors, row by row with the target. */
    private final class Gutter extends Renderable<Gutter> {
        int cells = -1;

        Gutter(App app) {
            super(app, NodeKind.CUSTOM);
            flexGrow(0);
            flexShrink(0);
            addHooks(Hooks.RENDER_SELF);
        }

        void repaint() {
            requestRender();
        }

        @Override
        protected void handlePaint(Painter painter) {
            if (app().widthMethod() != lastWidthMethod) {
                sync();
            }
            int width = painter.width();
            int viewTop = Math.max(0, -painter.originY());
            int viewBottom = Math.min(painter.height(), app().height() - painter.originY());
            if (width <= 0 || viewBottom <= viewTop) {
                return;
            }
            if (!hasLiveTarget()) {
                painter.fillRect(0, viewTop, width, viewBottom - viewTop, bg);
                return;
            }
            int[] rows = textRows(this);
            int from = Math.clamp(rows[0], viewTop, viewBottom);
            int to = Math.clamp((long) rows[0] + rows[1], from, viewBottom);
            for (int row = viewTop; row < viewBottom; row++) {
                if (row < from || row >= to) {
                    painter.fillRect(0, row, width, 1, bg);
                }
            }
            if (to <= from) {
                return;
            }
            int startLine = info.scrollY() + from - rows[0];
            int sourceStart = Math.max(0, startLine - 1);
            int offset = startLine - sourceStart;
            int[] sources = info.getLineSources(sourceStart, to - from + offset);
            int last = offset > 0 && sources.length > 0 ? sources[0] : -1;
            for (int i = offset; i < to - from + offset; i++) {
                int row = from + i - offset;
                if (i >= sources.length) {
                    painter.fillRect(0, row, width, 1, bg);
                    continue;
                }
                int line = sources[i];
                Color lineBg = gutterColors.get(line);
                if (lineBg == null || lineBg.a() < 255) {
                    painter.fillRect(0, row, width, 1, bg);
                }
                if (lineBg != null) {
                    painter.fillRect(0, row, width, 1, lineBg);
                }
                if (line != last) {
                    paintLine(painter, line, row, width);
                }
                last = line;
            }
        }

        private void paintLine(Painter painter, int line, int row, int width) {
            LineSign sign = signs.get(line);
            if (sign != null && sign.before() != null) {
                int x = maxBefore - Cells.width(painter, sign.before());
                painter.drawText(sign.before(), x, row, color(sign.beforeColor()), Color.TRANSPARENT, Attributes.NONE);
            }
            if (!hidden.contains(line)) {
                Integer custom = numbers.get(line);
                String text = Long.toString(custom != null ? custom : (long) line + 1 + lineNumberOffset);
                int x = width - maxAfter - paddingRight - text.length();
                if (x >= maxBefore + paddingLeft) {
                    painter.drawText(text, x, row, fg, Color.TRANSPARENT, Attributes.NONE);
                }
            }
            if (sign != null && sign.after() != null) {
                int x = width - paddingRight - maxAfter;
                painter.drawText(sign.after(), x, row, color(sign.afterColor()), Color.TRANSPARENT, Attributes.NONE);
            }
        }

        private Color color(Color own) {
            return own != null ? own : fg;
        }
    }
}
