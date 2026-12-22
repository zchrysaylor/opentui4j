package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.FlexDirection;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable.LineColorConfig;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable.LineSign;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A unified or side-by-side diff, matching {@code @opentui/core}'s {@code DiffRenderable}.
 *
 * <p>Each pane is a {@link LineNumberRenderable} around a {@link CodeRenderable}, so the code is syntax-highlighted
 * for its {@link #filetype(String) filetype}, wraps, scrolls and selects like any code view. The gutter shows each
 * line's old or new number and a {@code +} or {@code -} sign; added, removed and context lines get their own gutter and
 * content backgrounds. {@link DiffView#SPLIT} shows the old text on the left and the new text on the right, changes
 * paired row by row and, when lines wrap, padded so the two sides stay aligned.
 *
 * <p>Hunk headers are not shown: the line numbers carry their positions. {@link #hunkStartLines()} gives the line where
 * each hunk starts in the left pane.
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

    /**
     * The gutter's spacing: columns before and after the numbers, and the fewest digits to reserve. A {@code minDigits}
     * above zero also reserves the sign column on every pane, so diffs with and without changes line up.
     */
    public record DiffGutterOptions(int paddingLeft, int paddingRight, int minDigits) {
        public static final DiffGutterOptions DEFAULT = new DiffGutterOptions(1, 1, 0);

        public DiffGutterOptions {
            paddingLeft = Math.max(0, paddingLeft);
            paddingRight = Math.max(0, paddingRight);
            minDigits = Math.max(0, minDigits);
        }
    }

    private static final Pattern HUNK = Pattern.compile("^@@ -(\\d+)(?:,(\\d+))? \\+(\\d+)(?:,(\\d+))? @@(.*)$");
    /** The width of the {@code " +"} and {@code " -"} signs. */
    private static final int SIGN_WIDTH = 2;

    private enum RowType { CONTEXT, ADD, REMOVE, EMPTY }

    private record Logical(String content, int number, RowType type, LineSign sign, boolean hunkStart) {
        static final Logical EMPTY = new Logical("", -1, RowType.EMPTY, null, false);

        Logical withHunkStart() {
            return new Logical(content, number, type, sign, true);
        }
    }

    private final CodeRenderable leftCode;
    private final CodeRenderable rightCode;
    private final LineNumberRenderable leftSide;
    private final LineNumberRenderable rightSide;
    private final TextRenderable errorText;
    private final HandlerId leftListener;
    private final HandlerId rightListener;
    private SyntaxStyle ownedStyle;
    private String diff = "";
    private List<DiffLine> lines = List.of();
    private List<SplitRow> splitRows = List.of();
    private String compareBefore;
    private String compareAfter;
    private int contextLines = 3;
    private DiffView view = DiffView.UNIFIED;
    private boolean syncScroll;
    private boolean syncing;
    private String filetype = "";
    private WrapMode wrapMode = WrapMode.NONE;
    private boolean conceal;
    private boolean showLineNumbers = true;
    private DiffGutterOptions gutter = DiffGutterOptions.DEFAULT;
    private Color lineNumberFg;
    private Color lineNumberBg = Color.TRANSPARENT;
    private Color addedBg;
    private Color removedBg;
    private Color contextBg = Color.TRANSPARENT;
    private Color addedContentBg;
    private Color removedContentBg;
    private Color contextContentBg;
    private Color addedSignColor;
    private Color removedSignColor;
    private Color addedLineNumberBg = Color.TRANSPARENT;
    private Color removedLineNumberBg = Color.TRANSPARENT;
    private List<Integer> hunkStartLines = List.of();
    private boolean dirty;
    private int[] alignedWidths = {-1, -1};
    private boolean error;
    private boolean building;
    private boolean waitingForSplitHighlight;

    public DiffRenderable(App app) {
        super(app, NodeKind.BOX);
        boolean light = app.theme().mode() == ThemeMode.LIGHT;
        addedBg = Color.hex(light ? 0xdcfce7 : 0x1a4d1a);
        removedBg = Color.hex(light ? 0xfee2e2 : 0x4d1a1a);
        addedSignColor = Color.hex(light ? 0x16a34a : 0x22c55e);
        removedSignColor = Color.hex(light ? 0xdc2626 : 0xef4444);
        lineNumberFg = app.theme().muted();
        ownedStyle = SyntaxStyle.create(app.context());
        try {
            BuiltinSyntaxHighlighter.registerDefaultStyles(ownedStyle, app.theme().mode());
            leftCode = code(app);
            rightCode = code(app);
            leftSide = side(app, leftCode);
            rightSide = side(app, rightCode);
            errorText = new TextRenderable(app).fg(app.theme().error());
            column();
            super.insert(0, leftSide);
            leftListener = leftCode.addLineInfoChangeListener(() -> paneChanged(leftCode, rightCode));
            rightListener = rightCode.addLineInfoChangeListener(() -> paneChanged(rightCode, leftCode));
        } catch (RuntimeException ex) {
            ownedStyle.close();
            throw ex;
        }
    }

    private CodeRenderable code(App app) {
        return new CodeRenderable(app).syntaxStyle(ownedStyle).conceal(false).wrapMode(WrapMode.NONE);
    }

    private LineNumberRenderable side(App app, CodeRenderable code) {
        LineNumberRenderable side = new LineNumberRenderable(app, code).fg(lineNumberFg).bg(lineNumberBg).minWidth(0);
        side.flexGrow(1).flexShrink(1).minWidth(0f).minHeight(0f).alignSelf(Align.STRETCH);
        return side;
    }

    @Override
    public DiffRenderable add(Renderable<?> child) {
        throw new UnsupportedOperationException("DiffRenderable manages its own children");
    }

    @Override
    public DiffRenderable insert(int index, Renderable<?> child) {
        throw new UnsupportedOperationException("DiffRenderable manages its own children");
    }

    // ---- content ----------------------------------------------------------------------------------------------------

    /** Shows a unified diff, such as the output of {@code git diff}. */
    public DiffRenderable diff(String unifiedDiff) {
        diff = Objects.requireNonNullElse(unifiedDiff, "");
        compareBefore = null;
        compareAfter = null;
        return setLines(parse(diff));
    }

    /** Shows the line diff from {@code before} to {@code after}, with {@link #contextLines(int)} around each change. */
    public DiffRenderable compare(String before, String after) {
        compareBefore = Objects.requireNonNullElse(before, "");
        compareAfter = Objects.requireNonNullElse(after, "");
        diff = "";
        return setLines(compute(compareBefore, compareAfter, contextLines));
    }

    /** Shows already parsed lines. */
    public DiffRenderable lines(List<DiffLine> value) {
        diff = "";
        compareBefore = null;
        compareAfter = null;
        return setLines(List.copyOf(value));
    }

    private DiffRenderable setLines(List<DiffLine> value) {
        lines = value;
        splitRows = pair(value);
        return invalidate();
    }

    /** The unified diff given to {@link #diff(String)}, or {@code ""}. */
    public String diff() {
        return diff;
    }

    public List<DiffLine> lines() {
        return lines;
    }

    public List<SplitRow> splitRows() {
        return splitRows;
    }

    /** Context lines kept around each change by {@link #compare(String, String)}; negative keeps every line. */
    public DiffRenderable contextLines(int count) {
        contextLines = count;
        if (compareBefore != null) {
            setLines(compute(compareBefore, compareAfter, contextLines));
        }
        return this;
    }

    public int added() {
        return count(LineKind.ADDED);
    }

    public int removed() {
        return count(LineKind.REMOVED);
    }

    /** The line of the left pane where each hunk starts, as of the last build. */
    public List<Integer> hunkStartLines() {
        flush();
        return hunkStartLines;
    }

    // ---- options ----------------------------------------------------------------------------------------------------

    public DiffRenderable view(DiffView value) {
        view = Objects.requireNonNull(value, "view");
        return invalidate();
    }

    public DiffView view() {
        return view;
    }

    /** Whether scrolling one split pane scrolls the other. */
    public DiffRenderable syncScroll(boolean value) {
        syncScroll = value;
        if (value) {
            paneChanged(leftCode, rightCode);
        }
        return this;
    }

    public boolean syncScroll() {
        return syncScroll;
    }

    public DiffRenderable filetype(String value) {
        filetype = Objects.requireNonNullElse(value, "");
        leftCode.filetype(filetype);
        rightCode.filetype(filetype);
        return invalidate();
    }

    public String filetype() {
        return filetype;
    }

    /** The styles of both panes; the caller keeps ownership. {@code null} restores the default styles. */
    public DiffRenderable syntaxStyle(SyntaxStyle style) {
        SyntaxStyle next = style != null ? style : ownedStyle;
        leftCode.syntaxStyle(next);
        rightCode.syntaxStyle(next);
        return rendered();
    }

    public SyntaxStyle syntaxStyle() {
        return leftCode.syntaxStyle();
    }

    public DiffRenderable treeSitterClient(TreeSitterClient client) {
        leftCode.treeSitterClient(client);
        rightCode.treeSitterClient(client);
        return invalidate();
    }

    /** How long lines wrap; {@link WrapMode#NONE} by default. */
    public DiffRenderable wrapMode(WrapMode mode) {
        wrapMode = Objects.requireNonNull(mode, "mode");
        leftCode.wrapMode(mode);
        rightCode.wrapMode(mode);
        return invalidate();
    }

    public WrapMode wrapMode() {
        return wrapMode;
    }

    /** Whether concealed syntax, such as markdown markers, is hidden; off by default. */
    public DiffRenderable conceal(boolean value) {
        conceal = value;
        leftCode.conceal(value);
        rightCode.conceal(value);
        return invalidate();
    }

    public boolean conceal() {
        return conceal;
    }

    /** The color of code outside highlights. */
    public DiffRenderable fg(Color color) {
        leftCode.fg(color);
        rightCode.fg(color);
        return rendered();
    }

    public DiffRenderable fg(String color) {
        return fg(Color.parse(color));
    }

    public DiffRenderable selectable(boolean value) {
        leftCode.selectable(value);
        rightCode.selectable(value);
        return this;
    }

    public DiffRenderable selectionBg(Color color) {
        leftCode.selectionBg(color);
        rightCode.selectionBg(color);
        return this;
    }

    public DiffRenderable selectionBg(String color) {
        return selectionBg(color == null ? null : Color.parse(color));
    }

    public DiffRenderable selectionFg(Color color) {
        leftCode.selectionFg(color);
        rightCode.selectionFg(color);
        return this;
    }

    public DiffRenderable selectionFg(String color) {
        return selectionFg(color == null ? null : Color.parse(color));
    }

    public DiffRenderable showLineNumbers(boolean show) {
        showLineNumbers = show;
        leftSide.showLineNumbers(show);
        rightSide.showLineNumbers(show);
        return rendered();
    }

    public boolean showLineNumbers() {
        return showLineNumbers;
    }

    public DiffRenderable gutter(DiffGutterOptions options) {
        gutter = options == null ? DiffGutterOptions.DEFAULT : options;
        return invalidate();
    }

    public DiffGutterOptions gutter() {
        return gutter;
    }

    public DiffRenderable lineNumberFg(Color color) {
        lineNumberFg = color == null ? app().theme().muted() : color;
        leftSide.fg(lineNumberFg);
        rightSide.fg(lineNumberFg);
        return rendered();
    }

    public DiffRenderable lineNumberFg(String color) {
        return lineNumberFg(color == null ? null : Color.parse(color));
    }

    public DiffRenderable lineNumberBg(Color color) {
        lineNumberBg = orTransparent(color);
        leftSide.bg(lineNumberBg);
        rightSide.bg(lineNumberBg);
        return invalidate();
    }

    public DiffRenderable lineNumberBg(String color) {
        return lineNumberBg(parseColor(color));
    }

    public DiffRenderable addedBg(Color color) {
        addedBg = orTransparent(color);
        return invalidate();
    }

    public DiffRenderable addedBg(String color) {
        return addedBg(parseColor(color));
    }

    public DiffRenderable removedBg(Color color) {
        removedBg = orTransparent(color);
        return invalidate();
    }

    public DiffRenderable removedBg(String color) {
        return removedBg(parseColor(color));
    }

    public DiffRenderable contextBg(Color color) {
        contextBg = orTransparent(color);
        return invalidate();
    }

    public DiffRenderable contextBg(String color) {
        return contextBg(parseColor(color));
    }

    /** The content background of added lines; {@code null} uses {@link #addedBg(Color)}. */
    public DiffRenderable addedContentBg(Color color) {
        addedContentBg = color;
        return invalidate();
    }

    public DiffRenderable addedContentBg(String color) {
        return addedContentBg(parseColor(color));
    }

    public DiffRenderable removedContentBg(Color color) {
        removedContentBg = color;
        return invalidate();
    }

    public DiffRenderable removedContentBg(String color) {
        return removedContentBg(parseColor(color));
    }

    public DiffRenderable contextContentBg(Color color) {
        contextContentBg = color;
        return invalidate();
    }

    public DiffRenderable contextContentBg(String color) {
        return contextContentBg(parseColor(color));
    }

    public DiffRenderable addedSignColor(Color color) {
        addedSignColor = Objects.requireNonNull(color, "color");
        return invalidate();
    }

    public DiffRenderable addedSignColor(String color) {
        return addedSignColor(Color.parse(color));
    }

    public DiffRenderable removedSignColor(Color color) {
        removedSignColor = Objects.requireNonNull(color, "color");
        return invalidate();
    }

    public DiffRenderable removedSignColor(String color) {
        return removedSignColor(Color.parse(color));
    }

    /** The gutter background of added lines. */
    public DiffRenderable addedLineNumberBg(Color color) {
        addedLineNumberBg = orTransparent(color);
        return invalidate();
    }

    public DiffRenderable addedLineNumberBg(String color) {
        return addedLineNumberBg(parseColor(color));
    }

    public DiffRenderable removedLineNumberBg(Color color) {
        removedLineNumberBg = orTransparent(color);
        return invalidate();
    }

    public DiffRenderable removedLineNumberBg(String color) {
        return removedLineNumberBg(parseColor(color));
    }

    private static Color orTransparent(Color color) {
        return color == null ? Color.TRANSPARENT : color;
    }

    private static Color parseColor(String color) {
        return color == null ? null : Color.parse(color);
    }

    /** The left (or only) pane's code view. */
    public CodeRenderable leftCode() {
        return leftCode;
    }

    /** The right pane's code view, shown in {@link DiffView#SPLIT}. */
    public CodeRenderable rightCode() {
        return rightCode;
    }

    /** The left (or only) pane. */
    public LineNumberRenderable leftSide() {
        return leftSide;
    }

    /** The right pane, attached in {@link DiffView#SPLIT}. */
    public LineNumberRenderable rightSide() {
        return rightSide;
    }

    // ---- building ---------------------------------------------------------------------------------------------------

    private DiffRenderable invalidate() {
        if (!isDestroyed()) {
            dirty = true;
            app().registerLifecyclePass(this);
            requestRender();
        }
        return this;
    }

    @Override
    protected void handleLifecyclePass(Cx cx) {
        app().unregisterLifecyclePass(this);
        flush();
    }

    private void flush() {
        if (dirty && !isDestroyed() && !building) {
            dirty = false;
            building = true;
            try {
                build();
            } finally {
                building = false;
            }
        }
    }

    private void build() {
        boolean broken = isMalformedDiff(diff, lines);
        setError(broken);
        if (broken) {
            hunkStartLines = List.of();
            return;
        }
        if (view == DiffView.UNIFIED) {
            buildUnified();
            leftCode.flushHighlight();
        } else {
            buildSplit();
            leftCode.flushHighlight();
            rightCode.flushHighlight();
            waitingForSplitHighlight = wrapMode != WrapMode.NONE
                    && (leftCode.isHighlighting() || rightCode.isHighlighting());
        }
    }

    private static boolean isMalformedDiff(String source, List<DiffLine> parsed) {
        if (source == null || source.isEmpty()) {
            return false;
        }
        boolean hasHunkLine = false;
        for (String raw : splitLines(source)) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (line.startsWith("@@")) {
                hasHunkLine = true;
                break;
            }
        }
        if (!hasHunkLine) {
            return false;
        }
        if (parsed.isEmpty()) {
            return true;
        }
        // A diff with hunk headers that parsed no actual content lines at all when hunks expected lines is malformed.
        boolean anyContent = parsed.stream().anyMatch(l -> l.kind() != LineKind.HUNK);
        return !anyContent;
    }

    private void setError(boolean value) {
        if (value) {
            boolean wasError = error;
            error = true;
            waitingForSplitHighlight = false;
            errorText.text("Error parsing diff");
            leftCode.filetype("diff");
            leftCode.content(diff);
            leftSide.widthPercent(100).showLineNumbers(false)
                    .clearAllLineColors().clearAllLineSigns().lineNumbers(Map.of()).hideLineNumbers(Set.of());
            if (rightSide.parent() == this) {
                super.remove(rightSide);
            }
            flexDirection(FlexDirection.COLUMN);
            if (!wasError && errorText.parent() != this) {
                super.insert(0, errorText);
            }
            leftCode.flushHighlight();
        } else if (error) {
            error = false;
            leftCode.filetype(filetype);
            if (errorText.parent() == this) {
                super.remove(errorText);
            }
        }
    }

    private void applyGutter(LineNumberRenderable side) {
        side.paddingLeft(gutter.paddingLeft()).paddingRight(gutter.paddingRight()).minDigits(gutter.minDigits())
                .minAfterWidth(gutter.minDigits() > 0 ? SIGN_WIDTH : 0).showLineNumbers(showLineNumbers);
    }

    private LineColorConfig colors(RowType type) {
        return switch (type) {
            case ADD -> LineColorConfig.both(addedLineNumberBg, addedContentBg != null ? addedContentBg : addedBg);
            case REMOVE -> LineColorConfig.both(removedLineNumberBg,
                    removedContentBg != null ? removedContentBg : removedBg);
            case CONTEXT -> LineColorConfig.both(lineNumberBg, contextContentBg != null ? contextContentBg : contextBg);
            case EMPTY -> null;
        };
    }

    private LineSign sign(RowType type) {
        return switch (type) {
            case ADD -> LineSign.after(" +", addedSignColor);
            case REMOVE -> LineSign.after(" -", removedSignColor);
            default -> null;
        };
    }

    private void buildUnified() {
        flexDirection(FlexDirection.COLUMN);
        if (rightSide.parent() == this) {
            super.remove(rightSide);
        }
        if (leftSide.parent() != this) {
            super.insert(0, leftSide);
        }
        leftSide.widthPercent(100);
        List<String> content = new ArrayList<>();
        Map<Integer, LineColorConfig> lineColors = new HashMap<>();
        Map<Integer, LineSign> signs = new HashMap<>();
        Map<Integer, Integer> numbers = new HashMap<>();
        List<Integer> hunks = new ArrayList<>();
        boolean hunkPending = true;
        for (DiffLine line : lines) {
            if (line.kind() == LineKind.HUNK) {
                hunkPending = true;
                continue;
            }
            int index = content.size();
            if (hunkPending) {
                hunks.add(index);
                hunkPending = false;
            }
            RowType type = switch (line.kind()) {
                case ADDED -> RowType.ADD;
                case REMOVED -> RowType.REMOVE;
                default -> RowType.CONTEXT;
            };
            content.add(line.text());
            lineColors.put(index, colors(type));
            LineSign sign = sign(type);
            if (sign != null) {
                signs.put(index, sign);
            }
            numbers.put(index, type == RowType.REMOVE ? line.oldNumber() : line.newNumber());
        }
        hunkStartLines = List.copyOf(hunks);
        leftCode.content(String.join("\n", content));
        applyGutter(leftSide);
        leftSide.setLineColors(lineColors).setLineSigns(signs).lineNumbers(numbers).hideLineNumbers(Set.of());
    }

    private void buildSplit() {
        flexDirection(FlexDirection.ROW);
        if (leftSide.parent() != this) {
            super.insert(0, leftSide);
        }
        if (rightSide.parent() != this) {
            super.insert(1, rightSide);
        }
        leftSide.widthPercent(50);
        rightSide.widthPercent(50);
        List<Logical> left = new ArrayList<>();
        List<Logical> right = new ArrayList<>();
        boolean hunkPending = true;
        for (SplitRow row : splitRows) {
            DiffLine l = row.left();
            DiffLine r = row.right();
            if (l != null && l.kind() == LineKind.HUNK) {
                hunkPending = true;
                continue;
            }
            Logical leftLine;
            Logical rightLine;
            if (l != null && l.kind() == LineKind.CONTEXT) {
                leftLine = new Logical(l.text(), l.oldNumber(), RowType.CONTEXT, null, false);
                rightLine = new Logical(l.text(), l.newNumber(), RowType.CONTEXT, null, false);
            } else {
                leftLine = l == null ? Logical.EMPTY
                        : new Logical(l.text(), l.oldNumber(), RowType.REMOVE, sign(RowType.REMOVE), false);
                rightLine = r == null ? Logical.EMPTY
                        : new Logical(r.text(), r.newNumber(), RowType.ADD, sign(RowType.ADD), false);
            }
            if (hunkPending) {
                leftLine = leftLine.withHunkStart();
                hunkPending = false;
            }
            left.add(leftLine);
            right.add(rightLine);
        }
        leftCode.content(join(left));
        rightCode.content(join(right));
        List<Logical> finalLeft = left;
        List<Logical> finalRight = right;
        int leftWidth = leftCode.layout().intWidth();
        int rightWidth = rightCode.layout().intWidth();
        alignedWidths = new int[] {leftWidth, rightWidth};
        if (wrapMode != WrapMode.NONE && leftWidth > 0 && rightWidth > 0) {
            leftCode.flushHighlight();
            rightCode.flushHighlight();
            int[] leftCounts = visualCounts(leftCode, left.size());
            int[] rightCounts = visualCounts(rightCode, right.size());
            finalLeft = new ArrayList<>();
            finalRight = new ArrayList<>();
            int leftPos = 0;
            int rightPos = 0;
            for (int i = 0; i < left.size(); i++) {
                while (leftPos < rightPos) {
                    finalLeft.add(Logical.EMPTY);
                    leftPos++;
                }
                while (rightPos < leftPos) {
                    finalRight.add(Logical.EMPTY);
                    rightPos++;
                }
                finalLeft.add(left.get(i));
                finalRight.add(right.get(i));
                leftPos += leftCounts[i];
                rightPos += rightCounts[i];
            }
            while (leftPos < rightPos) {
                finalLeft.add(Logical.EMPTY);
                leftPos++;
            }
            while (rightPos < leftPos) {
                finalRight.add(Logical.EMPTY);
                rightPos++;
            }
        }
        List<Integer> hunks = new ArrayList<>();
        for (int i = 0; i < finalLeft.size(); i++) {
            if (finalLeft.get(i).hunkStart()) {
                hunks.add(i);
            }
        }
        hunkStartLines = List.copyOf(hunks);
        leftCode.content(join(finalLeft));
        rightCode.content(join(finalRight));
        decorate(leftSide, finalLeft);
        decorate(rightSide, finalRight);
    }

    private static String join(List<Logical> logical) {
        List<String> texts = new ArrayList<>(logical.size());
        for (Logical line : logical) {
            texts.add(line.content());
        }
        return String.join("\n", texts);
    }

    private static int[] visualCounts(CodeRenderable code, int lineCount) {
        int[] counts = new int[lineCount];
        for (int source : code.lineInfo().lineSources()) {
            if (source >= 0 && source < lineCount) {
                counts[source]++;
            }
        }
        return counts;
    }

    private void decorate(LineNumberRenderable side, List<Logical> logical) {
        Map<Integer, LineColorConfig> lineColors = new HashMap<>();
        Map<Integer, LineSign> signs = new HashMap<>();
        Map<Integer, Integer> numbers = new HashMap<>();
        Set<Integer> hidden = new HashSet<>();
        for (int i = 0; i < logical.size(); i++) {
            Logical line = logical.get(i);
            if (line.type() == RowType.EMPTY) {
                hidden.add(i);
                continue;
            }
            numbers.put(i, line.number());
            lineColors.put(i, colors(line.type()));
            if (line.sign() != null) {
                signs.put(i, line.sign());
            }
        }
        applyGutter(side);
        side.setLineColors(lineColors).setLineSigns(signs).lineNumbers(numbers).hideLineNumbers(hidden);
    }

    /** Keeps split panes aligned when their widths change, and in step when scrolling is synchronized. */
    private void paneChanged(CodeRenderable source, CodeRenderable other) {
        if (isDestroyed() || syncing || building) {
            return;
        }
        if (view == DiffView.SPLIT && wrapMode != WrapMode.NONE && !error) {
            boolean widthChanged = leftCode.layout().intWidth() != alignedWidths[0]
                    || rightCode.layout().intWidth() != alignedWidths[1];
            boolean highlightDone = waitingForSplitHighlight
                    && !leftCode.isHighlighting() && !rightCode.isHighlighting();
            if (widthChanged || highlightDone) {
                waitingForSplitHighlight = false;
                // Realign at once: content set during layout callbacks still shows in this frame.
                invalidate();
                flush();
            }
        }
        if (view == DiffView.SPLIT && syncScroll && other.scrollY() != source.scrollY()) {
            syncing = true;
            try {
                other.scrollY(source.scrollY());
            } finally {
                syncing = false;
            }
        }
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
                    try {
                        oldLine = Integer.parseInt(hunk.group(1));
                        remainingOld = hunk.group(2) == null ? 1 : Integer.parseInt(hunk.group(2));
                        newLine = Integer.parseInt(hunk.group(3));
                        remainingNew = hunk.group(4) == null ? 1 : Integer.parseInt(hunk.group(4));
                    } catch (NumberFormatException ignored) {
                        return List.of();
                    }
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
                if (remainingOld <= 0 && remainingNew <= 0) {
                    continue;
                }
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

    @Override
    protected void onDestroy() {
        leftCode.removeLineInfoChangeListener(leftListener);
        rightCode.removeLineInfoChangeListener(rightListener);
        for (Renderable<?> detached : List.of(leftSide, rightSide, errorText)) {
            if (!detached.isDestroyed()) {
                detached.destroy();
            }
        }
        ownedStyle.close();
    }
}
