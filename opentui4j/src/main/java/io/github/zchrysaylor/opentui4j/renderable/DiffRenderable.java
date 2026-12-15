package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A diff viewer, unified or side by side: parses a unified diff ({@link #diff(String)}) or computes a line diff of two
 * texts ({@link #compare(String, String)}), then paints each line with its old and new line numbers in added, removed,
 * hunk-header, and context colors.
 *
 * <p>While focused, Up / Down / j / k scroll a line, PageUp / PageDown a view, Home / End to the ends; the wheel
 * scrolls 3 lines.
 */
public class DiffRenderable extends Renderable<DiffRenderable> {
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

    private List<DiffLine> rawLines = List.of();
    private List<DiffLine> lines = List.of();
    private List<SplitRow> splitRows = List.of();
    private String compareBefore;
    private String compareAfter;
    private DiffView view = DiffView.UNIFIED;
    private WrapMode wrapMode = WrapMode.NONE;
    private boolean showLineNumbers = true;
    private boolean showHunkHeaders = true;
    private int contextLines = 3;
    private int scroll;
    private Color fg;
    /** Line numbers and the split view's divider. */
    private Color muted;
    private Color contextBg;
    private Color addedFg;
    private Color removedFg;
    private Color addedBg;
    private Color removedBg;
    private Color addedSignColor;
    private Color removedSignColor;
    private Color lineNumberBg;
    private Color addedLineNumberBg;
    private Color removedLineNumberBg;
    private Color hunkFg;
    private Color hunkBg;
    private boolean customHunkColors;
    private long layoutDataRevision;
    private long cachedWrapRevision = -1;
    private int cachedWrapWidth = -1;
    private int cachedRowCount;
    private List<List<String>> cachedUnifiedSegments;
    private List<List<String>> cachedSplitLeftSegments;
    private List<List<String>> cachedSplitRightSegments;

    public DiffRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        muted = theme.muted();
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
    public DiffRenderable diff(String unifiedDiff) {
        compareBefore = null;
        compareAfter = null;
        return lines(parse(unifiedDiff));
    }

    /** Shows the line diff from {@code before} to {@code after}, in hunks with {@link #contextLines(int)} of context. */
    public DiffRenderable compare(String before, String after) {
        compareBefore = before;
        compareAfter = after;
        return setLines(compute(before, after, contextLines));
    }

    /** Shows these lines. */
    public DiffRenderable lines(List<DiffLine> lines) {
        compareBefore = null;
        compareAfter = null;
        return setLines(lines);
    }

    private DiffRenderable setLines(List<DiffLine> lines) {
        this.rawLines = List.copyOf(lines);
        rebuildLines();
        scroll = 0;
        return rendered();
    }

    private void invalidateWrapCache() {
        layoutDataRevision++;
        cachedWrapRevision = -1;
        cachedWrapWidth = -1;
        cachedUnifiedSegments = null;
        cachedSplitLeftSegments = null;
        cachedSplitRightSegments = null;
    }

    private void rebuildLines() {
        this.lines = showHunkHeaders
                ? rawLines
                : rawLines.stream().filter(line -> line.kind() != LineKind.HUNK).toList();
        this.splitRows = pair(this.lines);
        invalidateWrapCache();
    }

    public List<DiffLine> lines() {
        return lines;
    }

    /** The rows of the split view. */
    public List<SplitRow> splitRows() {
        return splitRows;
    }

    public DiffRenderable view(DiffView view) {
        this.view = Objects.requireNonNull(view, "view");
        invalidateWrapCache();
        scroll = Math.clamp(scroll, 0, maxScroll());
        return rendered();
    }

    public DiffView view() {
        return view;
    }

    public DiffRenderable wrapMode(WrapMode mode) {
        this.wrapMode = Objects.requireNonNull(mode, "mode");
        invalidateWrapCache();
        scroll = Math.clamp(scroll, 0, maxScroll());
        return rendered();
    }

    public WrapMode wrapMode() {
        return wrapMode;
    }

    public DiffRenderable showLineNumbers(boolean show) {
        showLineNumbers = show;
        invalidateWrapCache();
        return rendered();
    }

    public boolean isShowLineNumbers() {
        return showLineNumbers;
    }

    /** Whether {@code @@ ... @@} hunk header rows are displayed. On by default. */
    public DiffRenderable showHunkHeaders(boolean show) {
        if (this.showHunkHeaders == show) {
            return this;
        }
        this.showHunkHeaders = show;
        rebuildLines();
        scroll = Math.clamp(scroll, 0, maxScroll());
        return rendered();
    }

    public boolean isShowHunkHeaders() {
        return showHunkHeaders;
    }

    /** Unchanged lines kept around each change by {@link #compare}; 3 by default, negative keeps all. */
    public DiffRenderable contextLines(int lines) {
        contextLines = lines;
        if (compareBefore != null || compareAfter != null) {
            return setLines(compute(compareBefore, compareAfter, contextLines));
        }
        return this;
    }

    public DiffRenderable colors(Color added, Color removed, Color addedBackground, Color removedBackground) {
        addedFg = Objects.requireNonNull(added, "added");
        removedFg = Objects.requireNonNull(removed, "removed");
        addedBg = Objects.requireNonNull(addedBackground, "addedBackground");
        removedBg = Objects.requireNonNull(removedBackground, "removedBackground");
        return rendered();
    }

    public DiffRenderable addedColor(Color color) {
        addedFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public DiffRenderable removedColor(Color color) {
        removedFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public DiffRenderable addedBg(Color color) {
        addedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public DiffRenderable removedBg(Color color) {
        removedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    /** Optional background color for unchanged context lines ({@code null} for transparent). */
    public DiffRenderable contextBg(Color color) {
        contextBg = color;
        return rendered();
    }

    /** Optional sign color for {@code +} markers (defaults to {@link #addedColor(Color)} when {@code null}). */
    public DiffRenderable addedSignColor(Color color) {
        addedSignColor = color;
        return rendered();
    }

    /** Optional sign color for {@code -} markers (defaults to {@link #removedColor(Color)} when {@code null}). */
    public DiffRenderable removedSignColor(Color color) {
        removedSignColor = color;
        return rendered();
    }

    /** Optional background color for the line-number gutter. */
    public DiffRenderable lineNumberBg(Color color) {
        lineNumberBg = color;
        return rendered();
    }

    /** Optional gutter background for added lines. */
    public DiffRenderable addedLineNumberBg(Color color) {
        addedLineNumberBg = color;
        return rendered();
    }

    /** Optional gutter background for removed lines. */
    public DiffRenderable removedLineNumberBg(Color color) {
        removedLineNumberBg = color;
        return rendered();
    }

    public DiffRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    /** The color of line numbers and the split-view divider. */
    public DiffRenderable lineNumberColor(Color color) {
        muted = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public DiffRenderable hunkColors(Color foreground, Color background) {
        hunkFg = Objects.requireNonNull(foreground, "foreground");
        hunkBg = Objects.requireNonNull(background, "background");
        customHunkColors = true;
        return rendered();
    }

    /** Rendered rows in the current view (accounting for {@link #wrapMode()} when laid out). */
    public int rowCount() {
        if (wrapMode == WrapMode.NONE) {
            return logicalRowCount();
        }
        int width = layout(Observation.PAINT).intWidth();
        return width > 0 ? rowCount(width) : logicalRowCount();
    }

    /** Rendered rows in the current view for a given cell {@code width}. */
    public int rowCount(int width) {
        if (wrapMode == WrapMode.NONE || width <= 0) {
            return logicalRowCount();
        }
        ensureWrapCache(width);
        return cachedRowCount;
    }

    private void ensureWrapCache(int width) {
        if (cachedWrapRevision == layoutDataRevision && cachedWrapWidth == width) {
            return;
        }
        int digits = numberWidth();
        if (view == DiffView.UNIFIED) {
            List<List<String>> unified = new ArrayList<>(lines.size());
            int total = 0;
            for (DiffLine line : lines) {
                List<String> segs = wrappedSegments(line, width, digits, true);
                unified.add(segs);
                total += segs.size();
            }
            cachedUnifiedSegments = unified;
            cachedSplitLeftSegments = null;
            cachedSplitRightSegments = null;
            cachedRowCount = total;
        } else {
            int half = Math.max(1, (width - 1) / 2);
            int rightWidth = Math.max(0, width - half - 1);
            List<List<String>> lefts = new ArrayList<>(splitRows.size());
            List<List<String>> rights = new ArrayList<>(splitRows.size());
            int total = 0;
            for (SplitRow split : splitRows) {
                if (split.left() != null && split.left().kind() == LineKind.HUNK) {
                    List<String> segs = wrappedSegments(split.left(), width, digits, false);
                    lefts.add(segs);
                    rights.add(List.of());
                    total += segs.size();
                } else {
                    List<String> leftSegs = split.left() == null ? List.of()
                            : wrappedSegments(split.left(), half, digits, false);
                    List<String> rightSegs = split.right() == null ? List.of()
                            : wrappedSegments(split.right(), rightWidth, digits, false);
                    lefts.add(leftSegs);
                    rights.add(rightSegs);
                    total += Math.max(1, Math.max(leftSegs.size(), rightSegs.size()));
                }
            }
            cachedUnifiedSegments = null;
            cachedSplitLeftSegments = lefts;
            cachedSplitRightSegments = rights;
            cachedRowCount = total;
        }
        cachedWrapWidth = width;
        cachedWrapRevision = layoutDataRevision;
    }

    /** Logical (unwrapped) rows in the current view. */
    public int logicalRowCount() {
        return view == DiffView.UNIFIED ? lines.size() : splitRows.size();
    }

    public int added() {
        return count(LineKind.ADDED);
    }

    public int removed() {
        return count(LineKind.REMOVED);
    }

    private int count(LineKind kind) {
        return (int) lines.stream().filter(line -> line.kind() == kind).count();
    }

    // ---- parsing and diffing ------------------------------------------------------------------------------------

    /** Parses a unified diff into lines. */
    public static List<DiffLine> parse(String unifiedDiff) {
        List<DiffLine> out = new ArrayList<>();
        int oldLine = 0;
        int newLine = 0;
        int remainingOld = 0;
        int remainingNew = 0;
        boolean inHunk = false;
        for (String raw : splitLines(unifiedDiff)) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (!inHunk || (remainingOld <= 0 && remainingNew <= 0)) {
                Matcher hunk = HUNK.matcher(line);
                if (hunk.matches()) {
                    oldLine = Integer.parseInt(hunk.group(1));
                    remainingOld = hunk.group(2) == null ? 1 : Integer.parseInt(hunk.group(2));
                    newLine = Integer.parseInt(hunk.group(3));
                    remainingNew = hunk.group(4) == null ? 1 : Integer.parseInt(hunk.group(4));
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
            }
            if (line.startsWith("\\")) {
                // "\ No newline at end of file" metadata line does not consume hunk counts.
                continue;
            }
            if (line.startsWith("+")) {
                if (remainingNew > 0) {
                    remainingNew--;
                }
                out.add(new DiffLine(LineKind.ADDED, 0, newLine++, line.substring(1)));
            } else if (line.startsWith("-")) {
                if (remainingOld > 0) {
                    remainingOld--;
                }
                out.add(new DiffLine(LineKind.REMOVED, oldLine++, 0, line.substring(1)));
            } else if (line.startsWith(" ")) {
                if (remainingOld > 0) {
                    remainingOld--;
                }
                if (remainingNew > 0) {
                    remainingNew--;
                }
                out.add(new DiffLine(LineKind.CONTEXT, oldLine++, newLine++, line.substring(1)));
            } else if (line.isEmpty()) {
                // A blank context line that some tools print without its leading space.
                if (remainingOld > 0) {
                    remainingOld--;
                }
                if (remainingNew > 0) {
                    remainingNew--;
                }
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

    /** Alias for {@link #scrollOffset()}. */
    public int scrollTop() {
        return scroll;
    }

    /** Alias for {@link #scrollTo(int)}. */
    public DiffRenderable scrollTop(int row) {
        return scrollTo(row);
    }

    public DiffRenderable scrollTo(int row) {
        scroll = Math.clamp(row, 0, maxScroll());
        return rendered();
    }

    private int viewHeight() {
        int h = layout(Observation.PAINT).intHeight();
        return Math.max(1, h > 0 ? h : layout().intHeight());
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
        if (!RenderableKeys.plainKey(key)) {
            return false;
        }
        int page = Math.max(1, viewHeight() - 1);
        return RenderableKeys.lineScrollKey(key, page, this::scrollBy, this::scrollTo, maxScroll());
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        return RenderableKeys.wheelScroll(event, this::scrollBy);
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

    private int gutterWidth(int digits, boolean unified) {
        if (!showLineNumbers) {
            return 0;
        }
        return unified ? (digits * 2 + 2) : (digits + 1);
    }

    private List<String> wrappedSegments(DiffLine line, int width, int digits, boolean unified) {
        if (width <= 0) {
            return List.of("");
        }
        if (line.kind() == LineKind.HUNK) {
            return wrapMode == WrapMode.NONE
                    ? List.of(Cells.truncate(app(), line.text(), width))
                    : wrapText(app(), line.text(), width, wrapMode);
        }
        int textRoom = Math.max(0, width - gutterWidth(digits, unified) - 2);
        String expanded = line.text().replace("\t", "    ");
        if (wrapMode == WrapMode.NONE || textRoom <= 0) {
            return List.of(Cells.truncate(app(), expanded, textRoom));
        }
        return wrapText(app(), expanded, textRoom, wrapMode);
    }

    private static List<String> wrapText(App app, String text, int maxWidth, WrapMode mode) {
        if (maxWidth <= 0 || text.isEmpty()) {
            return List.of("");
        }
        if (Cells.width(app, text) <= maxWidth) {
            return List.of(text);
        }
        List<String> segments = new ArrayList<>();
        BreakIterator graphemes = BreakIterator.getCharacterInstance();
        graphemes.setText(text);
        int len = text.length();
        int start = 0;
        while (start < len) {
            if (Cells.width(app, text.substring(start)) <= maxWidth) {
                segments.add(text.substring(start));
                break;
            }
            int used = 0;
            int pos = start;
            int lastSpace = -1;
            int next = graphemes.following(start);
            while (next != BreakIterator.DONE) {
                String cluster = text.substring(pos, next);
                int w = Cells.width(app, cluster);
                if (used + w > maxWidth) {
                    if (pos == start) {
                        // Single wide grapheme exceeds maxWidth: still advance by one cluster to make progress.
                        pos = next;
                    }
                    break;
                }
                if (cluster.equals(" ")) {
                    lastSpace = pos;
                }
                used += w;
                pos = next;
                next = graphemes.next();
            }
            int split = (mode == WrapMode.WORD && lastSpace > start) ? lastSpace : pos;
            segments.add(text.substring(start, split));
            start = split;
            if (mode == WrapMode.WORD && start < len && text.charAt(start) == ' ') {
                start++;
            }
        }
        return segments.isEmpty() ? List.of("") : segments;
    }

    @Override
    protected void handlePaint(Painter painter) {
        int width = painter.width();
        int height = painter.height();
        int totalRows = rowCount(width);
        scroll = Math.clamp(scroll, 0, Math.max(0, totalRows - height));
        int digits = numberWidth();
        if (wrapMode == WrapMode.NONE) {
            paintUnwrapped(painter, width, height, digits);
        } else {
            paintWrapped(painter, width, height, digits);
        }
    }

    private void paintUnwrapped(Painter painter, int width, int height, int digits) {
        if (view == DiffView.UNIFIED) {
            for (int row = 0; row < height && scroll + row < lines.size(); row++) {
                DiffLine line = lines.get(scroll + row);
                paintLine(painter, line, 0, row, width, digits, true, null, true);
            }
            return;
        }
        int half = Math.max(1, (width - 1) / 2);
        for (int row = 0; row < height && scroll + row < splitRows.size(); row++) {
            SplitRow split = splitRows.get(scroll + row);
            if (split.left() != null && split.left().kind() == LineKind.HUNK) {
                paintLine(painter, split.left(), 0, row, width, digits, false, null, true);
                continue;
            }
            if (split.left() != null) {
                paintLine(painter, split.left(), 0, row, half, digits, false, null, true);
            }
            painter.drawText("│", half, row, muted);
            if (split.right() != null) {
                paintLine(painter, split.right(), half + 1, row, width - half - 1, digits, false, null, true);
            }
        }
    }

    private void paintWrapped(Painter painter, int width, int height, int digits) {
        ensureWrapCache(width);
        int visualIndex = 0;
        if (view == DiffView.UNIFIED) {
            for (int i = 0; i < lines.size(); i++) {
                DiffLine line = lines.get(i);
                List<String> segments = cachedUnifiedSegments.get(i);
                for (int s = 0; s < segments.size(); s++) {
                    int row = visualIndex - scroll;
                    if (row >= height) {
                        return;
                    }
                    if (row >= 0) {
                        paintLine(painter, line, 0, row, width, digits, true, segments.get(s), s == 0);
                    }
                    visualIndex++;
                }
            }
            return;
        }
        int half = Math.max(1, (width - 1) / 2);
        int rightWidth = Math.max(0, width - half - 1);
        for (int i = 0; i < splitRows.size(); i++) {
            SplitRow split = splitRows.get(i);
            if (split.left() != null && split.left().kind() == LineKind.HUNK) {
                List<String> segments = cachedSplitLeftSegments.get(i);
                for (int s = 0; s < segments.size(); s++) {
                    int row = visualIndex - scroll;
                    if (row >= height) {
                        return;
                    }
                    if (row >= 0) {
                        paintLine(painter, split.left(), 0, row, width, digits, false, segments.get(s), s == 0);
                    }
                    visualIndex++;
                }
                continue;
            }
            List<String> leftSegs = cachedSplitLeftSegments.get(i);
            List<String> rightSegs = cachedSplitRightSegments.get(i);
            int span = Math.max(1, Math.max(leftSegs.size(), rightSegs.size()));
            for (int s = 0; s < span; s++) {
                int row = visualIndex - scroll;
                if (row >= height) {
                    return;
                }
                if (row >= 0) {
                    if (split.left() != null && s < leftSegs.size()) {
                        paintLine(painter, split.left(), 0, row, half, digits, false, leftSegs.get(s), s == 0);
                    }
                    painter.drawText("│", half, row, muted);
                    if (split.right() != null && s < rightSegs.size()) {
                        paintLine(painter, split.right(), half + 1, row, rightWidth, digits, false, rightSegs.get(s),
                                s == 0);
                    }
                }
                visualIndex++;
            }
        }
    }

    /** Paints one line or wrapped continuation segment at {@code x}. */
    private void paintLine(Painter painter, DiffLine line, int x, int y, int width, int digits, boolean unified,
            String segmentOverride, boolean firstRow) {
        if (width <= 0) {
            return;
        }
        Color background = line.kind() == LineKind.CONTEXT ? contextBg : lineBg(line.kind());
        if (background != null) {
            painter.fillRect(x, y, width, 1, background);
        }
        if (line.kind() == LineKind.HUNK) {
            String hunkText = segmentOverride != null ? segmentOverride : Cells.truncate(painter, line.text(), width);
            painter.drawText(hunkText, x, y, hunkFg, null, customHunkColors ? Attributes.NONE : Attributes.DIM);
            return;
        }
        StringBuilder gutter = new StringBuilder();
        if (showLineNumbers) {
            if (firstRow) {
                if (unified) {
                    gutter.append(number(line.oldNumber(), digits)).append(' ').append(number(line.newNumber(), digits));
                } else {
                    int value = switch (line.kind()) {
                        case ADDED -> line.newNumber();
                        case REMOVED -> line.oldNumber();
                        default -> x == 0 ? line.oldNumber() : line.newNumber();
                    };
                    gutter.append(number(value, digits));
                }
                gutter.append(' ');
            } else {
                gutter.append(" ".repeat(gutterWidth(digits, unified)));
            }
        }
        String gutterText = Cells.truncate(painter, gutter.toString(), width);
        int gutterCells = Cells.width(painter, gutterText);
        if (gutterCells > 0) {
            Color gutterBackground = switch (line.kind()) {
                case ADDED -> addedLineNumberBg != null ? addedLineNumberBg : lineNumberBg;
                case REMOVED -> removedLineNumberBg != null ? removedLineNumberBg : lineNumberBg;
                default -> lineNumberBg;
            };
            if (gutterBackground != null) {
                painter.fillRect(x, y, gutterCells, 1, gutterBackground);
            }
            if (firstRow) {
                painter.drawText(gutterText, x, y, muted);
            }
        }
        int at = x + gutterCells;
        int room = x + width - at;
        if (room <= 0) {
            return;
        }
        Color color = lineFg(line.kind());
        Color signColor = switch (line.kind()) {
            case ADDED -> addedSignColor != null ? addedSignColor : color;
            case REMOVED -> removedSignColor != null ? removedSignColor : color;
            default -> color;
        };
        if (firstRow) {
            painter.drawText(sign(line.kind()), at, y, signColor, null, Attributes.BOLD);
        }
        String text = segmentOverride != null
                ? segmentOverride
                : Cells.truncate(painter, line.text().replace("\t", "    "), Math.max(0, room - 2));
        painter.drawText(text, at + 2, y, line.kind() == LineKind.CONTEXT ? fg : color);
    }
}
