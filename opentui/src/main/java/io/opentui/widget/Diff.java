package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseEvent;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A diff viewer, unified or side by side, as the Rust binding's {@code Diff}: parses a unified diff
 * ({@link #diff(String)}) or computes a line diff of two texts ({@link #compare(String, String)}), then paints each
 * line with its old and new line numbers in added, removed, hunk-header, and context colors.
 *
 * <p>While focused, Up / Down / j / k scroll a line, PageUp / PageDown a view, Home / End to the ends; the wheel
 * scrolls 3 lines.
 */
public class Diff extends Widget<Diff> {
    /** How lines show. */
    public enum DiffView {
        /** One column: removed lines, then added lines, between context. */
        UNIFIED,
        /** Old text on the left and new on the right, changes paired row by row. */
        SPLIT
    }

    /** The kind of a diff line. */
    public enum LineKind {
        CONTEXT,
        ADDED,
        REMOVED,
        HUNK
    }

    /**
     * One line of a unified diff.
     *
     * @param oldNumber the line's number in the old text, or 0 when it has none
     * @param newNumber the line's number in the new text, or 0 when it has none
     */
    public record DiffLine(LineKind kind, int oldNumber, int newNumber, String text) {
        public DiffLine {
            Objects.requireNonNull(kind, "kind");
            text = Objects.requireNonNullElse(text, "");
        }
    }

    /** A row of a split view: the old side, the new side, either of which may be {@code null}. */
    public record SplitRow(DiffLine left, DiffLine right) {}

    private static final Pattern HUNK = Pattern.compile("^@@ -(\\d+)(?:,(\\d+))? \\+(\\d+)(?:,(\\d+))? @@(.*)$");

    private List<DiffLine> lines = List.of();
    private List<SplitRow> splitRows = List.of();
    private DiffView view = DiffView.UNIFIED;
    private boolean showLineNumbers = true;
    private int contextLines = 3;
    private int scroll;
    private Color fg;
    private Color muted;
    private Color addedFg;
    private Color removedFg;
    private Color addedBg;
    private Color removedBg;
    private Color hunkFg;
    private Color hunkBg;
    private Color gutterFg;

    public Diff(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        muted = theme.muted();
        gutterFg = theme.muted();
        addedFg = theme.success();
        removedFg = theme.error();
        Color base = theme.background().a() > 0 ? theme.background() : Color.BLACK;
        addedBg = base.blend(theme.success(), 0.18);
        removedBg = base.blend(theme.error(), 0.18);
        hunkFg = theme.accent();
        hunkBg = base.blend(theme.accent(), 0.10);
        focusable(true);
        addHooks(Hooks.RENDER_SELF);
    }

    // ---- content ------------------------------------------------------------------------------------------------

    /** Shows a unified diff, as {@code diff -u} or {@code git diff} print it. File headers are skipped. */
    public Diff diff(String unifiedDiff) {
        return lines(parse(unifiedDiff));
    }

    /** Shows the line diff from {@code before} to {@code after}, in hunks with {@link #contextLines(int)} of context. */
    public Diff compare(String before, String after) {
        return lines(compute(before, after, contextLines));
    }

    /** Shows these lines. */
    public Diff lines(List<DiffLine> lines) {
        this.lines = List.copyOf(lines);
        this.splitRows = pair(this.lines);
        scroll = 0;
        requestRender();
        return this;
    }

    public List<DiffLine> lines() {
        return lines;
    }

    /** The rows of the split view. */
    public List<SplitRow> splitRows() {
        return splitRows;
    }

    public Diff view(DiffView view) {
        this.view = Objects.requireNonNull(view, "view");
        scroll = Math.clamp(scroll, 0, maxScroll());
        requestRender();
        return this;
    }

    public DiffView view() {
        return view;
    }

    public Diff showLineNumbers(boolean show) {
        showLineNumbers = show;
        requestRender();
        return this;
    }

    /** Unchanged lines kept around each change by {@link #compare}; 3 by default, negative keeps all. */
    public Diff contextLines(int lines) {
        contextLines = lines;
        return this;
    }

    public Diff colors(Color added, Color removed, Color addedBackground, Color removedBackground) {
        addedFg = Objects.requireNonNull(added, "added");
        removedFg = Objects.requireNonNull(removed, "removed");
        addedBg = Objects.requireNonNull(addedBackground, "addedBackground");
        removedBg = Objects.requireNonNull(removedBackground, "removedBackground");
        requestRender();
        return this;
    }

    public Diff fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Diff hunkColors(Color foreground, Color background) {
        hunkFg = Objects.requireNonNull(foreground, "foreground");
        hunkBg = Objects.requireNonNull(background, "background");
        requestRender();
        return this;
    }

    /** Rows the current view has. */
    public int rowCount() {
        return view == DiffView.UNIFIED ? lines.size() : splitRows.size();
    }

    public int added() {
        return (int) lines.stream().filter(line -> line.kind() == LineKind.ADDED).count();
    }

    public int removed() {
        return (int) lines.stream().filter(line -> line.kind() == LineKind.REMOVED).count();
    }

    // ---- parsing and diffing ------------------------------------------------------------------------------------

    /** Parses a unified diff into lines. */
    public static List<DiffLine> parse(String unifiedDiff) {
        List<DiffLine> out = new ArrayList<>();
        int oldLine = 0;
        int newLine = 0;
        boolean inHunk = false;
        for (String raw : splitLines(unifiedDiff)) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            Matcher hunk = HUNK.matcher(line);
            if (hunk.matches()) {
                oldLine = Integer.parseInt(hunk.group(1));
                newLine = Integer.parseInt(hunk.group(3));
                inHunk = true;
                out.add(new DiffLine(LineKind.HUNK, 0, 0, line));
                continue;
            }
            if (!inHunk) {
                continue;
            }
            if (line.startsWith("diff ") || line.startsWith("--- ") || line.startsWith("+++ ")
                    || line.startsWith("index ")) {
                inHunk = false;
                continue;
            }
            if (line.startsWith("+")) {
                out.add(new DiffLine(LineKind.ADDED, 0, newLine++, line.substring(1)));
            } else if (line.startsWith("-")) {
                out.add(new DiffLine(LineKind.REMOVED, oldLine++, 0, line.substring(1)));
            } else if (line.startsWith(" ")) {
                out.add(new DiffLine(LineKind.CONTEXT, oldLine++, newLine++, line.substring(1)));
            } else if (line.startsWith("\\")) {
                continue;
            } else if (line.isEmpty()) {
                // A blank context line that some tools print without its leading space.
                out.add(new DiffLine(LineKind.CONTEXT, oldLine++, newLine++, ""));
            }
        }
        return List.copyOf(out);
    }

    private static List<String> splitLines(String text) {
        String normalized = Objects.requireNonNullElse(text, "").replace("\r\n", "\n");
        if (normalized.isEmpty()) {
            return List.of();
        }
        List<String> list = new ArrayList<>(List.of(normalized.split("\n", -1)));
        if (normalized.endsWith("\n")) {
            list.removeLast();
        }
        return list;
    }

    /** The line diff from {@code before} to {@code after}, with hunk headers; negative context keeps every line. */
    public static List<DiffLine> compute(String before, String after, int context) {
        List<String> a = splitLines(before);
        List<String> b = splitLines(after);
        // Trim the common prefix and suffix, then a longest-common-subsequence table for the middle.
        int prefix = 0;
        while (prefix < a.size() && prefix < b.size() && a.get(prefix).equals(b.get(prefix))) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < a.size() - prefix && suffix < b.size() - prefix
                && a.get(a.size() - 1 - suffix).equals(b.get(b.size() - 1 - suffix))) {
            suffix++;
        }
        int n = a.size() - prefix - suffix;
        int m = b.size() - prefix - suffix;
        List<DiffLine> ops = new ArrayList<>(a.size() + b.size());
        for (int i = 0; i < prefix; i++) {
            ops.add(new DiffLine(LineKind.CONTEXT, i + 1, i + 1, a.get(i)));
        }
        if ((long) n * m > 25_000_000L) {
            // Too large for the table: everything in the middle changed.
            for (int i = 0; i < n; i++) {
                ops.add(new DiffLine(LineKind.REMOVED, prefix + i + 1, 0, a.get(prefix + i)));
            }
            for (int j = 0; j < m; j++) {
                ops.add(new DiffLine(LineKind.ADDED, 0, prefix + j + 1, b.get(prefix + j)));
            }
        } else {
            int[][] lcs = new int[n + 1][m + 1];
            for (int i = n - 1; i >= 0; i--) {
                for (int j = m - 1; j >= 0; j--) {
                    lcs[i][j] = a.get(prefix + i).equals(b.get(prefix + j))
                            ? lcs[i + 1][j + 1] + 1
                            : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
                }
            }
            int i = 0;
            int j = 0;
            while (i < n || j < m) {
                if (i < n && j < m && a.get(prefix + i).equals(b.get(prefix + j))) {
                    ops.add(new DiffLine(LineKind.CONTEXT, prefix + i + 1, prefix + j + 1, a.get(prefix + i)));
                    i++;
                    j++;
                } else if (j < m && (i == n || lcs[i][j + 1] > lcs[i + 1][j])) {
                    ops.add(new DiffLine(LineKind.ADDED, 0, prefix + j + 1, b.get(prefix + j)));
                    j++;
                } else {
                    ops.add(new DiffLine(LineKind.REMOVED, prefix + i + 1, 0, a.get(prefix + i)));
                    i++;
                }
            }
        }
        for (int k = 0; k < suffix; k++) {
            int oldIndex = a.size() - suffix + k;
            int newIndex = b.size() - suffix + k;
            ops.add(new DiffLine(LineKind.CONTEXT, oldIndex + 1, newIndex + 1, a.get(oldIndex)));
        }
        return hunks(ops, context);
    }

    /** Groups diff operations into hunks with {@code context} lines around each change. */
    private static List<DiffLine> hunks(List<DiffLine> ops, int context) {
        if (ops.stream().allMatch(line -> line.kind() == LineKind.CONTEXT)) {
            return context < 0 ? List.copyOf(ops) : List.of();
        }
        if (context < 0) {
            List<DiffLine> out = new ArrayList<>();
            out.add(header(ops, 0, ops.size()));
            out.addAll(ops);
            return List.copyOf(out);
        }
        boolean[] keep = new boolean[ops.size()];
        for (int i = 0; i < ops.size(); i++) {
            if (ops.get(i).kind() != LineKind.CONTEXT) {
                for (int k = Math.max(0, i - context); k <= Math.min(ops.size() - 1, i + context); k++) {
                    keep[k] = true;
                }
            }
        }
        List<DiffLine> out = new ArrayList<>();
        int i = 0;
        while (i < ops.size()) {
            if (!keep[i]) {
                i++;
                continue;
            }
            int end = i;
            while (end < ops.size() && keep[end]) {
                end++;
            }
            out.add(header(ops, i, end));
            out.addAll(ops.subList(i, end));
            i = end;
        }
        return List.copyOf(out);
    }

    private static DiffLine header(List<DiffLine> ops, int from, int to) {
        int oldStart = 0;
        int newStart = 0;
        int oldCount = 0;
        int newCount = 0;
        for (int i = from; i < to; i++) {
            DiffLine line = ops.get(i);
            if (line.oldNumber() > 0) {
                oldStart = oldStart == 0 ? line.oldNumber() : oldStart;
                oldCount++;
            }
            if (line.newNumber() > 0) {
                newStart = newStart == 0 ? line.newNumber() : newStart;
                newCount++;
            }
        }
        if (oldStart == 0) {
            oldStart = firstBefore(ops, from, true);
        }
        if (newStart == 0) {
            newStart = firstBefore(ops, from, false);
        }
        return new DiffLine(LineKind.HUNK, 0, 0,
                "@@ -" + oldStart + "," + oldCount + " +" + newStart + "," + newCount + " @@");
    }

    private static int firstBefore(List<DiffLine> ops, int from, boolean old) {
        for (int i = from - 1; i >= 0; i--) {
            int number = old ? ops.get(i).oldNumber() : ops.get(i).newNumber();
            if (number > 0) {
                return number;
            }
        }
        return 0;
    }

    /** Pairs unified lines into split rows: each run of removals beside the additions that follow it. */
    public static List<SplitRow> pair(List<DiffLine> lines) {
        List<SplitRow> rows = new ArrayList<>();
        int i = 0;
        while (i < lines.size()) {
            DiffLine line = lines.get(i);
            if (line.kind() == LineKind.CONTEXT || line.kind() == LineKind.HUNK) {
                rows.add(new SplitRow(line, line));
                i++;
                continue;
            }
            List<DiffLine> removed = new ArrayList<>();
            List<DiffLine> added = new ArrayList<>();
            while (i < lines.size() && lines.get(i).kind() == LineKind.REMOVED) {
                removed.add(lines.get(i++));
            }
            while (i < lines.size() && lines.get(i).kind() == LineKind.ADDED) {
                added.add(lines.get(i++));
            }
            for (int k = 0; k < Math.max(removed.size(), added.size()); k++) {
                rows.add(new SplitRow(k < removed.size() ? removed.get(k) : null, k < added.size() ? added.get(k) : null));
            }
        }
        return List.copyOf(rows);
    }

    // ---- scrolling ----------------------------------------------------------------------------------------------

    public int scrollOffset() {
        return scroll;
    }

    public Diff scrollTo(int row) {
        scroll = Math.clamp(row, 0, maxScroll());
        requestRender();
        return this;
    }

    private int viewHeight() {
        return Math.max(1, layout().intHeight());
    }

    private int maxScroll() {
        return Math.max(0, rowCount() - viewHeight());
    }

    private boolean scrollBy(int rows) {
        int before = scroll;
        scrollTo(scroll + rows);
        return before != scroll;
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || !key.modifiers().withoutLocks().without(Modifiers.SHIFT).isEmpty()) {
            return false;
        }
        int page = Math.max(1, viewHeight() - 1);
        if (key.code() instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'j' -> scrollBy(1);
                case 'k' -> scrollBy(-1);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case UP -> scrollBy(-1);
                case DOWN -> scrollBy(1);
                case PAGE_UP -> scrollBy(-page);
                case PAGE_DOWN -> scrollBy(page);
                case HOME -> scrollTo(0);
                case END -> scrollTo(maxScroll());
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
        int dy = event.scrollDeltaY();
        return dy != 0 && scrollBy(dy * ScrollBox.WHEEL_ROWS);
    }

    // ---- painting -----------------------------------------------------------------------------------------------

    private int numberWidth() {
        int widest = 1;
        for (DiffLine line : lines) {
            widest = Math.max(widest, Math.max(line.oldNumber(), line.newNumber()));
        }
        return Integer.toString(widest).length();
    }

    private static String number(int value, int width) {
        return Cells.fit(value > 0 ? Integer.toString(value) : "", width, Alignment.RIGHT);
    }

    private Color lineFg(LineKind kind) {
        return switch (kind) {
            case ADDED -> addedFg;
            case REMOVED -> removedFg;
            case HUNK -> hunkFg;
            case CONTEXT -> fg;
        };
    }

    private Color lineBg(LineKind kind) {
        return switch (kind) {
            case ADDED -> addedBg;
            case REMOVED -> removedBg;
            case HUNK -> hunkBg;
            case CONTEXT -> null;
        };
    }

    private static String sign(LineKind kind) {
        return switch (kind) {
            case ADDED -> "+";
            case REMOVED -> "-";
            default -> " ";
        };
    }

    @Override
    protected void handlePaint(Painter painter) {
        int width = painter.width();
        int height = painter.height();
        scroll = Math.clamp(scroll, 0, Math.max(0, rowCount() - height));
        int digits = numberWidth();
        if (view == DiffView.UNIFIED) {
            for (int row = 0; row < height && scroll + row < lines.size(); row++) {
                DiffLine line = lines.get(scroll + row);
                paintLine(painter, line, 0, row, width, digits, true);
            }
            return;
        }
        int half = Math.max(1, (width - 1) / 2);
        for (int row = 0; row < height && scroll + row < splitRows.size(); row++) {
            SplitRow split = splitRows.get(scroll + row);
            if (split.left() != null && split.left().kind() == LineKind.HUNK) {
                paintLine(painter, split.left(), 0, row, width, digits, false);
                continue;
            }
            if (split.left() != null) {
                paintLine(painter, split.left(), 0, row, half, digits, false);
            }
            painter.drawText("│", half, row, muted);
            if (split.right() != null) {
                paintLine(painter, split.right(), half + 1, row, width - half - 1, digits, false);
            }
        }
    }

    /** Paints one line at {@code x}; a unified line shows both numbers, a split side the number of its own side. */
    private void paintLine(Painter painter, DiffLine line, int x, int y, int width, int digits, boolean unified) {
        if (width <= 0) {
            return;
        }
        Color background = lineBg(line.kind());
        if (background != null) {
            painter.fillRect(x, y, width, 1, background);
        }
        if (line.kind() == LineKind.HUNK) {
            painter.drawText(Cells.truncate(line.text(), width), x, y, hunkFg, null, Attributes.DIM);
            return;
        }
        StringBuilder gutter = new StringBuilder();
        if (showLineNumbers) {
            if (unified) {
                gutter.append(number(line.oldNumber(), digits)).append(' ').append(number(line.newNumber(), digits));
            } else {
                boolean leftSide = x == 0;
                int value = leftSide ? line.oldNumber() : line.newNumber();
                if (line.kind() == LineKind.ADDED) {
                    value = line.newNumber();
                } else if (line.kind() == LineKind.REMOVED) {
                    value = line.oldNumber();
                }
                gutter.append(number(value, digits));
            }
            gutter.append(' ');
        }
        String gutterText = Cells.truncate(gutter.toString(), width);
        painter.drawText(gutterText, x, y, gutterFg);
        int at = x + Cells.width(gutterText);
        int room = x + width - at;
        if (room <= 0) {
            return;
        }
        Color color = lineFg(line.kind());
        painter.drawText(sign(line.kind()), at, y, color, null, Attributes.BOLD);
        String text = Cells.truncate(line.text().replace("\t", "    "), Math.max(0, room - 2));
        painter.drawText(text, at + 2, y, line.kind() == LineKind.CONTEXT ? fg : color);
    }
}
