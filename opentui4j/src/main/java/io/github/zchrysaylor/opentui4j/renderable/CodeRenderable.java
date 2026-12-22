package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Cell;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorViewport;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.TextBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.TextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.TextView;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.renderable.SyntaxHighlighter.Highlight;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorMeasure;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextLine;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * A syntax-highlighted source view, matching {@code @opentui/core}'s {@code CodeRenderable}.
 *
 * <p>The node is a native text view over a text buffer: it measures itself, wraps (by word by default), scrolls and
 * selects natively. Highlights come from a pluggable {@link TreeSitterClient} ({@link BuiltinSyntaxHighlighter} by
 * default) and become a native highlight layer whose group names resolve against the {@link SyntaxStyle}, so restyling
 * a group updates in place. There is no gutter: wrap one in a {@link LineNumberRenderable}, which reads this view's
 * {@link LineInfoProvider line information}.
 *
 * <p>Highlighting runs before the next frame. While a highlight is pending, the unstyled text shows
 * ({@link #drawUnstyledText(boolean)}). In {@link #streaming(boolean) streaming} mode, content that extends the previous
 * content is appended to the buffer and keeps the styles already shown, so a growing document never flickers.
 */
public class CodeRenderable extends TextBufferRenderable<CodeRenderable> {
    /** What an {@link #onHighlight} transform sees. */
    public record HighlightContext(String content, String filetype, SyntaxStyle syntaxStyle) {}

    /** What an {@link #onChunks} transform sees: the source, and the highlights the chunks came from. */
    public record ChunkRenderContext(String content, String filetype, SyntaxStyle syntaxStyle,
            List<Highlight> highlights) {
        public ChunkRenderContext {
            highlights = List.copyOf(highlights);
        }
    }

    private static final int SYNTAX_LAYER = 0;
    private static final int[] NO_LINES = {};

    private final TextBuffer buffer;
    private final TextView view;
    private final GroupSets groupSets;
    private final StyleProbe probe;
    private final Map<String, Style> tokenStyles = new LinkedHashMap<>();
    private SyntaxStyle ownedStyle;
    private SyntaxStyle syntaxStyle;
    private TreeSitterClient client = TreeSitterClient.builtin();
    private String content = "";
    private String filetype = "";
    private boolean conceal = true;
    private boolean drawUnstyledText = true;
    private boolean streaming;
    private StyledText initialStyledText;
    private String baseHighlight;
    private BiFunction<List<Highlight>, HighlightContext, List<Highlight>> onHighlight;
    private BiFunction<List<Span>, ChunkRenderContext, List<Span>> onChunks;
    private List<Highlight> highlights = List.of();
    private Throwable highlightError;
    private long version;
    private long configVersion;
    private boolean pending;
    private boolean highlightedOnce;
    private boolean painting = true;
    private CompletableFuture<List<Highlight>> inflight;
    /** The source line of each rendered logical line, or {@code null} when the two are the same. */
    private int[] sourceLines;
    private int scroll;

    public CodeRenderable(App app) {
        this(app, "", "");
    }

    public CodeRenderable(App app, String content, String filetype) {
        super(app, NodeKind.TEXT_VIEW);
        buffer = TextBuffer.following(app.context(), app.widthMethod());
        TextView createdView = null;
        SyntaxStyle createdStyle = null;
        StyleProbe createdProbe = null;
        try {
            createdView = TextView.create(buffer);
            createdStyle = SyntaxStyle.create(app.context());
            BuiltinSyntaxHighlighter.registerDefaultStyles(createdStyle, app.theme().mode());
            buffer.setSyntaxStyle(createdStyle);
            groupSets = new GroupSets(app.context());
            createdProbe = new StyleProbe(app, groupSets);
            view = createdView;
            ownedStyle = createdStyle;
            syntaxStyle = createdStyle;
            probe = createdProbe;
            applyTextOptions(textOptions());
            node().setTextView(view);
            addHooks(Hooks.RESIZE);
            this.filetype = Objects.requireNonNullElse(filetype, "");
            content(content);
        } catch (RuntimeException error) {
            if (createdProbe != null) {
                createdProbe.close();
            }
            if (createdStyle != null) {
                createdStyle.close();
            }
            if (createdView != null) {
                createdView.close();
            }
            buffer.close();
            throw error;
        }
    }

    /** Code draws its own text buffer and takes no children. */
    @Override
    public CodeRenderable insert(int index, Renderable<?> child) {
        throw new UnsupportedOperationException("CodeRenderable takes no children");
    }

    // ---- content ----------------------------------------------------------------------------------------------------

    /**
     * Replaces the source. While {@link #streaming(boolean) streaming}, a source that extends the current one is
     * appended without resetting the styles already shown.
     */
    public CodeRenderable content(String value) {
        String next = normalize(value);
        if (next.equals(content)) {
            return this;
        }
        String previous = content;
        content = next;
        version++;
        if (streaming && highlightedOnce && painting && next.startsWith(previous)
                && onChunks == null && onHighlight == null && baseHighlight == null && sourceLines == null) {
            appendRaw(next.substring(previous.length()));
        } else {
            showPlaceholder();
        }
        schedule();
        return this;
    }

    /** Appends to the source, as {@link #content(String)} with the longer text. */
    public CodeRenderable append(String text) {
        return content(content + Objects.requireNonNullElse(text, ""));
    }

    /** Replaces the source and its language. */
    public CodeRenderable code(String value, String language) {
        String nextLang = Objects.requireNonNullElse(language, "");
        String next = normalize(value);
        boolean langChanged = !nextLang.equals(filetype);
        boolean contentChanged = !next.equals(content);
        if (!langChanged && !contentChanged) {
            return this;
        }
        if (langChanged) {
            filetype = nextLang;
            configVersion++;
            version++;
            if (!contentChanged) {
                schedule();
                return this;
            }
            content = next;
            showPlaceholder();
            schedule();
            return this;
        }
        return content(value);
    }

    public String content() {
        return content;
    }

    /** The language name or file extension the highlighter uses, such as {@code java} or {@code ts}. */
    public CodeRenderable filetype(String value) {
        String next = Objects.requireNonNullElse(value, "");
        if (!next.equals(filetype)) {
            filetype = next;
            configVersion++;
            version++;
            schedule();
        }
        return this;
    }

    public String filetype() {
        return filetype;
    }

    /** Alias for {@link #filetype(String)}. */
    public CodeRenderable language(String value) {
        return filetype(value);
    }

    public String language() {
        return filetype;
    }

    private static String normalize(String value) {
        String text = Objects.requireNonNullElse(value, "");
        return text.indexOf('\r') < 0 ? text : text.replace("\r\n", "\n").replace('\r', '\n');
    }

    // ---- options ----------------------------------------------------------------------------------------------------

    /** Sets the highlighter; {@code null} restores the built-in one. */
    public CodeRenderable treeSitterClient(TreeSitterClient value) {
        client = value == null ? TreeSitterClient.builtin() : value;
        configVersion++;
        version++;
        schedule();
        return this;
    }

    public TreeSitterClient treeSitterClient() {
        return client;
    }

    /**
     * Sets the styles highlight groups resolve against. The caller keeps ownership of {@code style}: this view never
     * closes it. {@code null} restores the view's own default styles.
     */
    public CodeRenderable syntaxStyle(SyntaxStyle style) {
        SyntaxStyle next = style;
        if (next == null) {
            if (ownedStyle == null) {
                ownedStyle = SyntaxStyle.create(app().context());
                BuiltinSyntaxHighlighter.registerDefaultStyles(ownedStyle, app().theme().mode());
                tokenStyles.forEach((name, value) ->
                        ownedStyle.register(name, value.fg(), value.bg(), value.attributes()));
            }
            next = ownedStyle;
        }
        if (next == syntaxStyle) {
            return this;
        }
        syntaxStyle = next;
        buffer.setSyntaxStyle(next);
        probe.reset();
        configVersion++;
        version++;
        schedule();
        return rendered();
    }

    public SyntaxStyle syntaxStyle() {
        return syntaxStyle;
    }

    /** Replaces the style of a group, such as {@code "keyword"}. Updates in place without highlighting again. */
    public CodeRenderable tokenStyle(String group, Style style) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(style, "style");
        tokenStyles.put(group, style);
        syntaxStyle.register(group, style.fg(), style.bg(), style.attributes());
        probe.reset();
        if (onChunks != null) {
            version++;
            schedule();
        }
        return rendered();
    }

    /** The style set with {@link #tokenStyle(String, Style)}, or the built-in default of the group. */
    public Style tokenStyle(String group) {
        Style style = tokenStyles.get(group);
        return style != null ? style : BuiltinSyntaxHighlighter.defaultStyles(app().theme().mode()).get(group);
    }

    /** Whether ranges in {@code conceal} groups are hidden. On by default. */
    public CodeRenderable conceal(boolean value) {
        if (value != conceal) {
            conceal = value;
            configVersion++;
            version++;
            schedule();
        }
        return this;
    }

    public boolean conceal() {
        return conceal;
    }

    /** Whether the plain text shows while its first highlight is pending. On by default. */
    public CodeRenderable drawUnstyledText(boolean value) {
        drawUnstyledText = value;
        if (!highlightedOnce || pending || inflight != null) {
            setPainting(value || highlightedOnce);
        }
        return this;
    }

    public boolean drawUnstyledText() {
        return drawUnstyledText;
    }

    /** Whether content that grows is appended incrementally, keeping the styles already shown. */
    public CodeRenderable streaming(boolean value) {
        streaming = value;
        return this;
    }

    public boolean streaming() {
        return streaming;
    }

    /** Styled text to show until the first highlight arrives. */
    public CodeRenderable initialStyledText(StyledText text) {
        initialStyledText = text;
        if (!highlightedOnce) {
            showPlaceholder();
        }
        return this;
    }

    /** A group applied to every range no highlight covers, or {@code null} for the plain foreground. */
    public CodeRenderable baseHighlight(String group) {
        baseHighlight = group == null || group.isBlank() ? null : group;
        configVersion++;
        version++;
        schedule();
        return this;
    }

    public String baseHighlight() {
        return baseHighlight;
    }

    /** Transforms the highlights before they are drawn; returning {@code null} draws none. */
    public CodeRenderable onHighlight(BiFunction<List<Highlight>, HighlightContext, List<Highlight>> transform) {
        onHighlight = transform;
        configVersion++;
        version++;
        schedule();
        return this;
    }

    /**
     * Transforms the styled chunks before they are drawn. The chunks carry resolved colors, so with this set a change
     * to the syntax style takes effect at the next highlight.
     */
    public CodeRenderable onChunks(BiFunction<List<Span>, ChunkRenderContext, List<Span>> transform) {
        onChunks = transform;
        configVersion++;
        version++;
        schedule();
        return this;
    }

    /** The highlights drawn last, after {@link #onHighlight}. */
    public List<Highlight> highlights() {
        return highlights;
    }

    /** Whether a highlight is pending or running. */
    public boolean isHighlighting() {
        return pending || inflight != null;
    }

    /** The failure of the last highlight, or {@code null}. */
    public Throwable highlightError() {
        return highlightError;
    }

    public TextBuffer textBuffer() {
        return buffer;
    }

    public TextView textView() {
        return view;
    }

    @Override
    protected void applyTextOptions(TextOptions options) {
        buffer.setDefaults(options.fg(), options.bg(), options.attributes());
        view.setWrapMode(options.wrap());
        view.setAlign(options.align());
        view.setTabIndicator(options.tabIndicator());
        view.command(OpenTuiConstants.OT_TEXT_VIEW_TRUNCATE, options.truncate() ? 1 : 0);
        view.command(OpenTuiConstants.OT_TEXT_VIEW_FIRST_LINE_OFFSET, Math.max(0, options.firstLineOffset()));
        if (options.tabColor() != null) {
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment color = arena.allocate(8, 2);
                options.tabColor().writeTo(color, 0);
                OpenTuiException.check("ot_text_buffer_view_set_tab_color", OpenTuiSymbols
                        .ot_text_buffer_view_set_tab_color(app().context().raw(), view.rawHandle(), color));
            }
        }
    }

    // ---- highlighting -----------------------------------------------------------------------------------------------

    private void schedule() {
        if (isDestroyed()) {
            return;
        }
        pending = true;
        app().registerLifecyclePass(this);
        requestRender();
    }

    @Override
    protected void handleLifecyclePass(Cx cx) {
        app().unregisterLifecyclePass(this);
        if (pending && inflight == null) {
            startHighlight();
        }
    }

    /** Runs a pending highlight now, as the next frame would. */
    void flushHighlight() {
        if (pending && inflight == null && !isDestroyed()) {
            app().unregisterLifecyclePass(this);
            startHighlight();
        }
    }

    private void startHighlight() {
        pending = false;
        long started = version;
        long startedConfig = configVersion;
        String source = content;
        TreeSitterClient highlighter = client;
        if (filetype.isBlank() || source.isEmpty()) {
            apply(source, List.of());
            return;
        }
        CompletableFuture<List<Highlight>> future;
        try {
            if (highlighter instanceof BuiltinSyntaxHighlighter builtin && app().isHeadless()) {
                future = CompletableFuture.completedFuture(builtin.highlightSync(source, filetype));
            } else {
                future = highlighter.highlightOnce(source, filetype);
            }
        } catch (RuntimeException error) {
            future = CompletableFuture.failedFuture(error);
        }
        if (future.isDone()) {
            finish(started, startedConfig, source, future);
            return;
        }
        inflight = future;
        CompletableFuture<List<Highlight>> running = future;
        future.whenComplete((result, error) -> app().proxy().post(cx -> {
            if (inflight == running) {
                inflight = null;
                finish(started, startedConfig, source, running);
            }
        }));
    }

    private void finish(long started, long startedConfig, String source, CompletableFuture<List<Highlight>> future) {
        if (isDestroyed() || app().isClosed()) {
            return;
        }
        List<Highlight> result;
        boolean failed = false;
        try {
            result = future.join();
            highlightError = null;
        } catch (RuntimeException error) {
            highlightError = error.getCause() != null ? error.getCause() : error;
            failed = true;
            result = List.of();
        }
        if (started == version) {
            if (!failed) {
                apply(source, result == null ? List.of() : result);
            } else if (!highlightedOnce && drawUnstyledText && initialStyledText == null && onChunks == null) {
                apply(source, List.of());
            }
        } else {
            // A stale reply still styles the prefix it was made for while the rest of a stream shows plain.
            if (!failed && startedConfig == configVersion && streaming && painting
                    && content.startsWith(source) && result != null) {
                apply(source, result);
            }
            if (!pending) {
                schedule();
            }
        }
        if (pending) {
            schedule();
        }
    }

    private void apply(String source, List<Highlight> found) {
        List<Highlight> list = found;
        if (onHighlight != null) {
            list = onHighlight.apply(List.copyOf(list), new HighlightContext(source, filetype, syntaxStyle));
        }
        highlights = list == null ? List.of() : List.copyOf(list);
        String base = baseHighlight;
        if (base == null && syntaxStyle.resolve("default") != 0) {
            base = "default";
        }
        Composition composition = Composition.compose(source, highlights, conceal, base);
        String tail = content.length() > source.length() && content.startsWith(source)
                ? content.substring(source.length()) : "";
        if (onChunks != null) {
            List<Span> spans = new ArrayList<>();
            for (Piece piece : composition.pieces()) {
                spans.add(Span.of(piece.text(), probe.resolve(syntaxStyle, piece.groups())));
            }
            if (!tail.isEmpty()) {
                spans.add(Span.plain(tail));
            }
            List<Span> chunks = onChunks.apply(List.copyOf(spans),
                    new ChunkRenderContext(source, filetype, syntaxStyle, highlights));
            buffer.setSpans(chunks == null ? List.of() : chunks);
        } else {
            buffer.setText(composition.text() + tail);
            composition.applyLayer(buffer, groupSets);
        }
        sourceLines = composition.lineSources();
        if (!tail.isEmpty()) {
            extendSourceLines(tail);
        }
        if (sourceLines != null && isIdentity(sourceLines)) {
            sourceLines = null;
        }
        highlightedOnce = true;
        setPainting(true);
        contentChanged();
    }

    private void showPlaceholder() {
        if (initialStyledText != null && !highlightedOnce) {
            buffer.setSpans(initialStyledText.chunks());
        } else {
            buffer.setText(content);
        }
        sourceLines = null;
        setPainting(drawUnstyledText || highlightedOnce && streaming);
        contentChanged();
    }

    private void appendRaw(String delta) {
        if (sourceLines != null) {
            extendSourceLines(delta);
        }
        buffer.append(delta);
        contentChanged();
    }

    private void extendSourceLines(String added) {
        int newlines = count(added, '\n');
        if (newlines == 0) {
            return;
        }
        int[] lines = sourceLines == null ? identity(count(content, '\n') + 1 - newlines) : sourceLines;
        int last = lines.length == 0 ? 0 : lines[lines.length - 1];
        int[] grown = Arrays.copyOf(lines, lines.length + newlines);
        for (int i = 0; i < newlines; i++) {
            grown[lines.length + i] = last + i + 1;
        }
        sourceLines = grown;
    }

    private static int[] identity(int count) {
        int[] lines = new int[Math.max(0, count)];
        Arrays.setAll(lines, i -> i);
        return lines;
    }

    private static boolean isIdentity(int[] lines) {
        for (int i = 0; i < lines.length; i++) {
            if (lines[i] != i) {
                return false;
            }
        }
        return true;
    }

    private static int count(String text, char c) {
        int n = 0;
        for (int i = text.indexOf(c); i >= 0; i = text.indexOf(c, i + 1)) {
            n++;
        }
        return n;
    }

    private void setPainting(boolean value) {
        if (value == painting || isDestroyed()) {
            return;
        }
        painting = value;
        node().session().flushStaged();
        OpenTuiException.check("ot_scene_set_text_view_paint", OpenTuiSymbols.ot_scene_set_text_view_paint(
                app().context().raw(), node().rawHandle(), value ? 1 : 0));
        requestRender();
    }

    private void contentChanged() {
        clampScroll();
        requestRender();
        fireLineInfoChange();
    }

    // ---- composition ------------------------------------------------------------------------------------------------

    /** A run of rendered text and the groups that style it, weakest first. */
    record Piece(String text, List<String> groups) {}

    /** Highlights resolved into rendered text: concealed ranges removed, overlaps flattened into group lists. */
    record Composition(String text, List<Piece> pieces, int[] lineSources) {
        static Composition compose(String source, List<Highlight> highlights, boolean conceal, String base) {
            int length = source.length();
            List<Highlight> list = new ArrayList<>(highlights.size());
            for (Highlight highlight : highlights) {
                if (highlight == null || highlight.group().isBlank()) {
                    continue;
                }
                int start = Math.clamp(highlight.start(), 0, length);
                int end = Math.clamp(highlight.end(), start, length);
                if (conceal && highlight.group().equals("conceal.lines") && end < length
                        && source.charAt(end) == '\n') {
                    end++;
                }
                if (end > start) {
                    list.add(start == highlight.start() && end == highlight.end() ? highlight
                            : new Highlight(start, end, highlight.group(), highlight.priority(), highlight.hlRef()));
                }
            }
            int count = list.size();
            Integer[] order = new Integer[count];
            Arrays.setAll(order, i -> i);
            Arrays.sort(order, Comparator.<Integer>comparingInt(i -> list.get(i).priority())
                    .thenComparingInt(i -> dots(list.get(i).group())).thenComparingInt(i -> i));
            int[] rank = new int[count];
            for (int r = 0; r < count; r++) {
                rank[order[r]] = r;
            }
            int[] points = new int[count * 2 + 2];
            int p = 0;
            points[p++] = 0;
            points[p++] = length;
            for (Highlight highlight : list) {
                points[p++] = highlight.start();
                points[p++] = highlight.end();
            }
            int[] bounds = Arrays.stream(points, 0, p).sorted().distinct().toArray();
            Integer[] byStart = order.clone();
            Arrays.sort(byStart, Comparator.comparingInt(i -> list.get(i).start()));

            StringBuilder text = new StringBuilder(length);
            List<Piece> pieces = new ArrayList<>();
            List<Integer> active = new ArrayList<>();
            int[] lines = new int[Math.max(4, count(source, '\n') + 1)];
            int lineCount = 0;
            boolean lineOpen = true;
            int sourceLine = 0;
            int next = 0;
            List<String> pieceGroups = null;
            StringBuilder pieceText = new StringBuilder();
            for (int b = 0; b + 1 < bounds.length; b++) {
                int from = bounds[b];
                int to = bounds[b + 1];
                active.removeIf(i -> list.get(i).end() <= from);
                while (next < count && list.get(byStart[next]).start() <= from) {
                    int candidate = byStart[next++];
                    if (list.get(candidate).end() > from) {
                        active.add(candidate);
                    }
                }
                active.sort(Comparator.comparingInt(i -> rank[i]));
                String replacement = null;
                List<String> groups = new ArrayList<>(active.size());
                for (int i : active) {
                    String group = list.get(i).group();
                    if (conceal && isConceal(group)) {
                        if (replacement == null || replacement.isEmpty()) {
                            replacement = group.equals("conceal.with.space") && list.get(i).start() == from ? " " : "";
                        }
                    } else {
                        groups.remove(group);
                        groups.add(group);
                    }
                }
                if (groups.size() > GroupSets.MAX_NAMES) {
                    groups = new ArrayList<>(groups.subList(groups.size() - GroupSets.MAX_NAMES, groups.size()));
                }
                if (groups.isEmpty() && base != null) {
                    groups.add(base);
                }
                String emitted = replacement != null ? replacement : source.substring(from, to);
                if (!emitted.isEmpty()) {
                    if (lineOpen) {
                        lines = record(lines, lineCount++, sourceLine);
                        lineOpen = false;
                    }
                    if (replacement == null) {
                        int at = 0;
                        for (int nl = emitted.indexOf('\n'); nl >= 0; nl = emitted.indexOf('\n', nl + 1)) {
                            at = nl + 1;
                            if (at < emitted.length()) {
                                lines = record(lines, lineCount++, sourceLine + count(emitted.substring(0, at), '\n'));
                            } else {
                                lineOpen = true;
                            }
                        }
                    }
                    if (pieceGroups != null && !pieceGroups.equals(groups)) {
                        pieces.add(new Piece(pieceText.toString(), List.copyOf(pieceGroups)));
                        pieceText.setLength(0);
                    }
                    pieceGroups = groups;
                    pieceText.append(emitted);
                    text.append(emitted);
                }
                sourceLine += count(source.substring(from, to), '\n');
            }
            if (pieceGroups != null) {
                pieces.add(new Piece(pieceText.toString(), List.copyOf(pieceGroups)));
            }
            if (lineOpen) {
                lines = record(lines, lineCount++, sourceLine);
            }
            return new Composition(text.toString(), List.copyOf(pieces), Arrays.copyOf(lines, lineCount));
        }

        private static int[] record(int[] lines, int index, int value) {
            int[] out = index < lines.length ? lines : Arrays.copyOf(lines, lines.length * 2);
            out[index] = value;
            return out;
        }

        void applyLayer(TextBuffer buffer, GroupSets sets) {
            int[] starts = new int[pieces.size()];
            int[] ends = new int[pieces.size()];
            int[] ids = new int[pieces.size()];
            int runs = 0;
            int bytes = 0;
            for (Piece piece : pieces) {
                int size = utf8Length(piece.text());
                if (!piece.groups().isEmpty() && size > 0) {
                    starts[runs] = bytes;
                    ends[runs] = bytes + size;
                    ids[runs] = sets.id(piece.groups());
                    runs++;
                }
                bytes += size;
            }
            buffer.setHighlightLayer(SYNTAX_LAYER, 0, bytes, starts, ends, ids, runs);
        }
    }

    static boolean isConceal(String group) {
        return group.equals("conceal") || group.startsWith("conceal.");
    }

    private static int dots(String group) {
        return count(group, '.');
    }

    /** The UTF-8 length {@link String#getBytes} gives, where a lone surrogate encodes as one byte. */
    static int utf8Length(String text) {
        int bytes = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < 0x80) {
                bytes += 1;
            } else if (c < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(c) && i + 1 < text.length()
                    && Character.isLowSurrogate(text.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else if (Character.isSurrogate(c)) {
                bytes += 1;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }

    /** Interned native group sets of one or more names, cached per owner. */
    static final class GroupSets {
        static final int MAX_NAMES = 16;
        private static final int MAX_NAME_BYTES = 64;
        private final Context context;
        private final Map<List<String>, Integer> cache = new HashMap<>();

        GroupSets(Context context) {
            this.context = context;
        }

        int id(List<String> names) {
            if (names.size() == 1) {
                return context.internGroupSet(names.getFirst());
            }
            Integer cached = cache.get(names);
            if (cached != null) {
                return cached;
            }
            List<byte[]> encoded = new ArrayList<>();
            for (String name : names) {
                byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
                if (bytes.length > 0 && bytes.length <= MAX_NAME_BYTES) {
                    encoded.add(bytes);
                }
            }
            if (encoded.size() > MAX_NAMES) {
                encoded = encoded.subList(encoded.size() - MAX_NAMES, encoded.size());
            }
            int total = encoded.stream().mapToInt(b -> b.length).sum();
            int id;
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment bytes = arena.allocate(Math.max(1, total));
                MemorySegment ends = arena.allocate(ValueLayout.JAVA_INT, Math.max(1, encoded.size()));
                int offset = 0;
                for (int i = 0; i < encoded.size(); i++) {
                    MemorySegment.copy(encoded.get(i), 0, bytes, ValueLayout.JAVA_BYTE, offset, encoded.get(i).length);
                    offset += encoded.get(i).length;
                    ends.setAtIndex(ValueLayout.JAVA_INT, i, offset);
                }
                MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
                OpenTuiException.check("ot_context_group_set", OpenTuiSymbols.ot_context_group_set(context.raw(),
                        bytes, total, ends, encoded.size(), out));
                id = out.get(ValueLayout.JAVA_INT, 0);
            }
            cache.put(List.copyOf(names), id);
            return id;
        }
    }

    /**
     * Resolves group names to the style a {@link SyntaxStyle} gives them by drawing one probe cell, so composition and
     * fallback rules are exactly the native ones.
     */
    static final class StyleProbe implements AutoCloseable {
        private static final Color SENTINEL = Color.rgb(3, 1, 4);
        private final App app;
        private final GroupSets sets;
        private final Map<List<String>, Style> cache = new HashMap<>();
        private SyntaxStyle style;
        private TextBuffer buffer;
        private TextView view;
        private Buffer target;

        StyleProbe(App app, GroupSets sets) {
            this.app = app;
            this.sets = sets;
        }

        void reset() {
            cache.clear();
        }

        Style resolve(SyntaxStyle syntax, List<String> groups) {
            if (groups.isEmpty()) {
                return Style.empty();
            }
            if (syntax != style) {
                cache.clear();
                style = syntax;
            }
            Style cached = cache.get(groups);
            if (cached != null) {
                return cached;
            }
            if (buffer == null) {
                WidthMethod method = app.widthMethod();
                buffer = TextBuffer.create(app.context(), method);
                view = TextView.create(buffer);
                target = Buffer.withAlpha(app.context(), 1, 1, method);
                buffer.setDefaults(SENTINEL, null, null);
                buffer.setText("x");
            }
            buffer.setSyntaxStyle(syntax);
            buffer.setHighlightLayer(SYNTAX_LAYER, 0, 1, new int[] {0}, new int[] {1},
                    new int[] {sets.id(groups)}, 1);
            target.clear(Color.TRANSPARENT);
            target.drawTextView(view, 0, 0);
            Cell cell = target.capture().cell(0, 0);
            Style resolved = Style.empty()
                    .fg(SENTINEL.equals(cell.fg()) ? null : cell.fg())
                    .bg(cell.bg() == null || cell.bg().isTransparent() ? null : cell.bg())
                    .attributes(cell.attributes());
            cache.put(List.copyOf(groups), resolved);
            return resolved;
        }

        @Override
        public void close() {
            if (target != null) {
                target.close();
                view.close();
                buffer.close();
                target = null;
                view = null;
                buffer = null;
            }
        }
    }

    // ---- line information -------------------------------------------------------------------------------------------

    /** Every visual row of the document, whatever the viewport shows. */
    private int[][] rows() {
        return rows(0, Integer.MAX_VALUE);
    }

    /** Visual rows {@code first..first+limit} of the document, whatever the viewport shows. */
    private int[][] rows(int first, int limit) {
        if (isDestroyed() || app().isClosed()) {
            return new int[][] {NO_LINES, NO_LINES, NO_LINES, NO_LINES, {0}, {0}};
        }
        MemorySegment ctx = app().context().raw();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment measure = OtEditorMeasure.allocate(arena);
            OpenTuiException.check("ot_text_buffer_view_get_lines",
                    OpenTuiSymbols.ot_text_buffer_view_get_lines(ctx, view.rawHandle(), 1, 0, MemorySegment.NULL, 0,
                            measure));
            int total = measure.get(ValueLayout.JAVA_INT, OtEditorMeasure.LINE_COUNT_OFFSET);
            int count = Math.clamp((long) total - first, 0, Math.max(0, limit));
            int[] starts = new int[count];
            int[] widths = new int[count];
            int[] sources = new int[count];
            int[] wraps = new int[count];
            if (count > 0) {
                MemorySegment lines = OtSceneTextLine.allocateArray(arena, count);
                OpenTuiException.check("ot_text_buffer_view_get_lines",
                        OpenTuiSymbols.ot_text_buffer_view_get_lines(ctx, view.rawHandle(), 1, first, lines, count,
                                measure));
                int reported = measure.get(ValueLayout.JAVA_INT, OtEditorMeasure.LINE_COUNT_OFFSET);
                count = Math.min(count, reported - first);
                for (int i = 0; i < count; i++) {
                    MemorySegment line = OtSceneTextLine.slice(lines, i);
                    starts[i] = line.get(ValueLayout.JAVA_INT, OtSceneTextLine.START_COLS_OFFSET);
                    widths[i] = line.get(ValueLayout.JAVA_INT, OtSceneTextLine.WIDTH_COLS_OFFSET);
                    sources[i] = toSource(line.get(ValueLayout.JAVA_INT, OtSceneTextLine.SOURCE_LINE_OFFSET));
                    wraps[i] = line.get(ValueLayout.JAVA_INT, OtSceneTextLine.WRAP_INDEX_OFFSET);
                }
            }
            int max = measure.get(ValueLayout.JAVA_INT, OtEditorMeasure.WIDTH_COLS_MAX_OFFSET);
            count = Math.max(0, count);
            return new int[][] {Arrays.copyOf(starts, count), Arrays.copyOf(widths, count),
                    Arrays.copyOf(sources, count), Arrays.copyOf(wraps, count), {max}, {total}};
        }
    }

    private int toSource(int renderedLine) {
        int[] map = sourceLines;
        if (map == null || map.length == 0) {
            return renderedLine;
        }
        return renderedLine < map.length ? map[renderedLine] : map[map.length - 1] + renderedLine - map.length + 1;
    }

    @Override
    public LineInfo lineInfo() {
        int[][] rows = rows();
        return new LineInfo(rows[0], rows[1], rows[4][0], rows[2], rows[3]);
    }

    @Override
    public int[] getLineSources(int startLine, int lineCount) {
        return rows(Math.max(0, startLine), Math.max(0, lineCount))[2];
    }

    /** The number of source lines. */
    @Override
    public int lineCount() {
        return count(content, '\n') + 1;
    }

    @Override
    public int virtualLineCount() {
        return rows(0, 0)[5][0];
    }

    // ---- scrolling --------------------------------------------------------------------------------------------------

    @Override
    public int scrollY() {
        return scroll;
    }

    /** Shows visual row {@code row} first, clamped so the view stays filled. */
    public CodeRenderable scrollY(int row) {
        int before = scroll;
        scroll = Math.max(0, row);
        clampScroll();
        if (scroll != before) {
            fireLineInfoChange();
        }
        return rendered();
    }

    /** Alias for {@link #scrollY(int)}. */
    public CodeRenderable scrollTop(int row) {
        return scrollY(row);
    }

    public int scrollTop() {
        return scroll;
    }

    /** The largest scroll offset for the current size. */
    public int maxScrollY() {
        int height = layout(Observation.CONTENT).intHeight();
        return height <= 0 ? Math.max(0, virtualLineCount() - 1) : Math.max(0, virtualLineCount() - height);
    }

    private void clampScroll() {
        if (isDestroyed()) {
            return;
        }
        scroll = Math.clamp(scroll, 0, maxScrollY());
        Rect rect = layout(Observation.CONTENT);
        view.setViewport(new EditorViewport(0, scroll, Math.max(0, rect.intWidth()), Math.max(0, rect.intHeight())));
    }

    private boolean scrollBy(int rows) {
        int before = scroll;
        scrollY(scroll + rows);
        return scroll != before;
    }

    @Override
    protected void handleResize(Cx cx, int width, int height) {
        clampScroll();
        super.handleResize(cx, width, height);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (!RenderableKeys.plainKey(key)) {
            return false;
        }
        int page = Math.max(1, layout(Observation.CONTENT).intHeight() - 1);
        return RenderableKeys.lineScrollKey(key, page, this::scrollBy, this::scrollY, maxScrollY());
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        return RenderableKeys.wheelScroll(event, this::scrollBy);
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    @Override
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {
        if (isDestroyed() || app().isClosed()) {
            return;
        }
        Rect rect = layout(Observation.CONTENT);
        if (view.selectLocal(anchorX - rect.x(), anchorY - rect.y(), focusX - rect.x(), focusY - rect.y(), extend,
                unit, effectiveSelectionColors())) {
            requestRender();
        }
    }

    @Override
    public void dispatchClearSelection() {
        if (!isDestroyed() && !app().isClosed()) {
            view.clearSelection();
            requestRender();
        }
    }

    @Override
    public String selectedText() {
        if (isDestroyed() || app().isClosed()) {
            return null;
        }
        String text = view.selectedText();
        return text == null || text.isEmpty() ? null : text;
    }

    @Override
    protected void onDestroy() {
        version++;
        pending = false;
        inflight = null;
        app().unregisterLifecyclePass(this);
        if (!node().isClosed()) {
            node().setTextView(null);
        }
        probe.close();
        view.close();
        buffer.close();
        if (ownedStyle != null) {
            ownedStyle.close();
        }
    }
}
