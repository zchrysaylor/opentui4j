package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownBlock;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownDoc;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownResult;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable.ColumnFitter;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable.ColumnWidthMode;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtMarkdownOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtMarkdownResult;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtStyledTextChunk;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Rendered Markdown, matching {@code @opentui/core}'s {@code MarkdownRenderable}, over OpenTUI's native streaming
 * parser ({@link MarkdownDoc}: CommonMark with GFM tables, task lists and strikethrough, and optional math).
 *
 * <p>Each block becomes child renderables. Paragraphs and headings are {@link TextRenderable}s with inline styles
 * resolved through a {@link SyntaxStyle} of {@code markup.*} names; code blocks are {@link CodeRenderable}s highlighted
 * by their fence language; tables are {@link TextTableRenderable}s with styled cells; lists, quotes and rules are
 * boxes. With {@link #conceal(boolean) conceal} on (the default) the syntax markers are hidden.
 *
 * <p>{@link #append(String)} streams source in {@code O(delta)} and keeps the blocks that did not change;
 * {@link #finish()} ends the stream. In {@link #streaming(boolean) streaming} mode, {@link #content(String)} with a
 * longer version of the same source appends the difference, and {@code streaming(false)} finishes.
 */
public class MarkdownRenderable extends Renderable<MarkdownRenderable> {
    /** The look of markdown tables. */
    public enum TableStyle {
        /** A boxed grid with borders. */
        GRID,
        /** Borderless columns two cells apart. */
        COLUMNS
    }

    /**
     * Options for rendered tables. A {@code null} field takes its default: {@link TableStyle#GRID}; borders for a grid;
     * {@link ColumnWidthMode#FULL} for a grid and {@link ColumnWidthMode#CONTENT} for columns;
     * {@link ColumnFitter#PROPORTIONAL}; {@link WrapMode#WORD}; no padding; single borders in the {@code conceal}
     * style's color; selectable.
     */
    public record MarkdownTableOptions(TableStyle style, ColumnWidthMode widthMode, ColumnFitter columnFitter,
            WrapMode wrapMode, Integer cellPadding, Integer cellPaddingX, Integer cellPaddingY, Boolean borders,
            Boolean outerBorder, BorderStyle borderStyle, Color borderColor, Boolean selectable) {
        public static final MarkdownTableOptions DEFAULT = new MarkdownTableOptions(null, null, null, null, null, null,
                null, null, null, null, null, null);

        public MarkdownTableOptions withStyle(TableStyle value) {
            return new MarkdownTableOptions(value, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withWidthMode(ColumnWidthMode value) {
            return new MarkdownTableOptions(style, value, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withColumnFitter(ColumnFitter value) {
            return new MarkdownTableOptions(style, widthMode, value, wrapMode, cellPadding, cellPaddingX, cellPaddingY,
                    borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withWrapMode(WrapMode value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, value, cellPadding, cellPaddingX,
                    cellPaddingY, borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withCellPadding(Integer value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, value, cellPaddingX,
                    cellPaddingY, borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withCellPaddingX(Integer value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, value, cellPaddingY,
                    borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withCellPaddingY(Integer value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX, value,
                    borders, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withBorders(Boolean value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, value, outerBorder, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withOuterBorder(Boolean value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, borders, value, borderStyle, borderColor, selectable);
        }

        public MarkdownTableOptions withBorderStyle(BorderStyle value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, borders, outerBorder, value, borderColor, selectable);
        }

        public MarkdownTableOptions withBorderColor(Color value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, borders, outerBorder, borderStyle, value, selectable);
        }

        public MarkdownTableOptions withSelectable(Boolean value) {
            return new MarkdownTableOptions(style, widthMode, columnFitter, wrapMode, cellPadding, cellPaddingX,
                    cellPaddingY, borders, outerBorder, borderStyle, borderColor, value);
        }
    }

    /**
     * What a {@link #renderBlock} callback knows: the styles and options in force, and the default rendering, which
     * {@link #defaultRender()} creates on first use and which the callback may wrap or return.
     */
    public static final class RenderBlockContext {
        private final SyntaxStyle syntaxStyle;
        private final boolean conceal;
        private final boolean concealCode;
        private final TreeSitterClient treeSitterClient;
        private final String source;
        private final Supplier<Renderable<?>> defaultRender;

        RenderBlockContext(SyntaxStyle syntaxStyle, boolean conceal, boolean concealCode,
                TreeSitterClient treeSitterClient, String source, Supplier<Renderable<?>> defaultRender) {
            this.syntaxStyle = syntaxStyle;
            this.conceal = conceal;
            this.concealCode = concealCode;
            this.treeSitterClient = treeSitterClient;
            this.source = source;
            this.defaultRender = defaultRender;
        }

        public SyntaxStyle syntaxStyle() {
            return syntaxStyle;
        }

        public boolean conceal() {
            return conceal;
        }

        public boolean concealCode() {
            return concealCode;
        }

        public TreeSitterClient treeSitterClient() {
            return treeSitterClient;
        }

        /** The block's Markdown source. */
        public String source() {
            return source;
        }

        /** The default renderable for the block, created on the first call. */
        public Renderable<?> defaultRender() {
            return defaultRender.get();
        }
    }

    private static final class Shown {
        MarkdownBlock block;
        Renderable<?> root;
        /** Child container for {@code QUOTE}, {@code LIST} and {@code ITEM}; {@code null} for leaves. */
        BoxRenderable container;
        /** Left accent bar for {@code QUOTE}. */
        BoxRenderable quoteBar;
        /** For paragraphs and headings. */
        TextRenderable text;
        boolean hostWritten;
        CodeRenderable code;
        TextRenderable html;
        TextRenderable bullet;
        String bulletText;
        TextTableRenderable table;
        /** Shown by a {@link #renderBlock} callback; its descendants have no renderables of their own. */
        boolean custom;
        /** The default rendering a callback asked for and did not show, destroyed with the entry. */
        Renderable<?> unusedDefault;

        Shown(MarkdownBlock block) {
            this.block = block;
        }
    }

    private static final int MAX_HOOK_FILTERS = 16;
    private static final int MAX_HOOK_FILTER_BYTES = 64;

    private final MarkdownDoc doc;
    private final SyntaxStyle ownedStyle;
    private final CodeRenderable.GroupSets groupSets;
    private final CodeRenderable.StyleProbe probe;
    private final List<Shown> shown = new ArrayList<>();
    private final Theme theme;
    private final BoxRenderable body;
    private final StringBuilder mirror = new StringBuilder();
    private SyntaxStyle style;
    private Color fg;
    private boolean conceal = true;
    private boolean concealCode = true;
    private boolean math;
    private String uncheckedMarker = "☐";
    private String checkedMarker = "☑";
    private MarkdownTableOptions tableOptions = MarkdownTableOptions.DEFAULT;
    private TreeSitterClient client = TreeSitterClient.builtin();
    private BiFunction<MarkdownBlock, RenderBlockContext, Renderable<?>> renderBlock;
    private Function<List<Span>, List<Span>> inlineHook;
    private List<String> hookFilter = List.of();
    private boolean streaming;
    private boolean finished;
    /** A high surrogate held back from the stream until its pair arrives. */
    private String pendingSurrogate = "";

    public MarkdownRenderable(App app) {
        this(app, "");
    }

    public MarkdownRenderable(App app, String markdown) {
        super(app, NodeKind.BOX);
        theme = app.theme();
        fg = theme.foreground();
        ownedStyle = SyntaxStyle.create(app.context());
        MarkdownDoc created;
        try {
            registerDefaultStyles(ownedStyle, theme);
            created = MarkdownDoc.create(app.context(), flags(), ownedStyle);
        } catch (RuntimeException error) {
            ownedStyle.close();
            throw error;
        }
        doc = created;
        style = ownedStyle;
        groupSets = new CodeRenderable.GroupSets(app.context());
        probe = new CodeRenderable.StyleProbe(app, groupSets);
        column();
        body = new BoxRenderable(app).column().gap(1);
        super.insert(0, body);
        if (markdown != null && !markdown.isEmpty()) {
            content(markdown);
        }
    }

    @Override
    public MarkdownRenderable add(Renderable<?> child) {
        throw new UnsupportedOperationException("MarkdownRenderable manages its own internal children");
    }

    @Override
    public MarkdownRenderable insert(int index, Renderable<?> child) {
        throw new UnsupportedOperationException("MarkdownRenderable manages its own internal children");
    }

    @Override
    public MarkdownRenderable remove(Renderable<?> child) {
        throw new UnsupportedOperationException("MarkdownRenderable manages its own internal children");
    }

    @Override
    public MarkdownRenderable clearChildren() {
        throw new UnsupportedOperationException("MarkdownRenderable manages its own internal children");
    }

    /** Registers the default code colors and {@code markup.*} styles of {@code theme} on {@code target}. */
    public static void registerDefaultStyles(SyntaxStyle target, Theme theme) {
        BuiltinSyntaxHighlighter.registerDefaultStyles(target, theme.mode());
        Color accent = theme.accent();
        Color focus = theme.focus();
        Color[] headings = {accent, focus, accent, focus, theme.foreground(), theme.muted()};
        for (int level = 1; level <= 6; level++) {
            target.register("markup.heading." + level, headings[level - 1], null,
                    level <= 2 ? Attributes.of(Attributes.BOLD, Attributes.UNDERLINE) : Attributes.BOLD);
        }
        target.register("markup.heading", theme.foreground(), null, Attributes.BOLD);
        target.register("markup.strong", null, null, Attributes.BOLD);
        target.register("markup.italic", null, null, Attributes.ITALIC);
        target.register("markup.strikethrough", null, null, Attributes.STRIKETHROUGH);
        target.register("markup.raw", theme.warning(), theme.surface(), Attributes.NONE);
        target.register("markup.link", focus, null, Attributes.UNDERLINE);
        target.register("markup.link.label", focus, null, Attributes.UNDERLINE);
        target.register("markup.link.url", theme.muted(), null, Attributes.UNDERLINE);
        target.register("markup.math", theme.warning(), null, Attributes.ITALIC);
        target.register("markup.list", theme.muted(), null, Attributes.NONE);
        target.register("markup.quote", theme.muted(), null, Attributes.ITALIC);
        target.register("conceal", theme.muted(), null, Attributes.NONE);
    }

    // ---- options ----------------------------------------------------------------------------------------------------

    private int flags() {
        return (conceal ? OpenTuiConstants.OT_MD_CONCEAL : 0) | OpenTuiConstants.OT_MD_HYPERLINKS
                | (math ? OpenTuiConstants.OT_MD_MATH : 0) | (inlineHook != null ? OpenTuiConstants.OT_MD_HOOK : 0);
    }

    private void applyOptions() {
        MarkdownResult result;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment options = OtMarkdownOptions.allocate(arena);
            options.set(ValueLayout.JAVA_INT, OtMarkdownOptions.FLAGS_OFFSET, flags());
            MemorySegment.copy(style.rawHandle(), 0, options, OtMarkdownOptions.SYNTAX_STYLE_OFFSET, 16);
            byte[] filter = hookFilterBytes();
            options.set(ValueLayout.JAVA_INT, OtMarkdownOptions.HOOK_FILTER_BYTE_COUNT_OFFSET, filter.length);
            MemorySegment.copy(filter, 0, options, ValueLayout.JAVA_BYTE, OtMarkdownOptions.HOOK_FILTER_OFFSET,
                    filter.length);
            MemorySegment out = OtMarkdownResult.allocate(arena);
            OpenTuiException.check("ot_markdown_set_options", OpenTuiSymbols.ot_markdown_set_options(
                    app().context().raw(), doc.rawHandle(), options, out));
            result = new MarkdownResult(out.get(ValueLayout.JAVA_INT, OtMarkdownResult.CHANGED_BLOCK_COUNT_OFFSET),
                    out.get(ValueLayout.JAVA_INT, OtMarkdownResult.COMMITTED_TOP_LEVEL_COUNT_OFFSET),
                    out.get(ValueLayout.JAVA_INT, OtMarkdownResult.REMOVED_FROM_INDEX_OFFSET));
        }
        apply(result);
        refreshAll();
    }

    private byte[] hookFilterBytes() {
        if (inlineHook == null || hookFilter.isEmpty()) {
            return new byte[0];
        }
        List<byte[]> parts = new ArrayList<>();
        int total = 0;
        for (String entry : hookFilter) {
            byte[] bytes = entry.getBytes(StandardCharsets.UTF_8);
            int size = bytes.length + (parts.isEmpty() ? 0 : 1);
            if (parts.size() == MAX_HOOK_FILTERS
                    || total + size > OpenTuiConstants.OT_MD_HOOK_FILTER_BYTE_COUNT_MAX) {
                break;
            }
            parts.add(bytes);
            total += size;
        }
        byte[] out = new byte[total];
        int at = 0;
        for (byte[] part : parts) {
            if (at > 0) {
                out[at++] = 0;
            }
            System.arraycopy(part, 0, out, at, part.length);
            at += part.length;
        }
        return out;
    }

    /**
     * Sets the styles of {@code markup.*} names and of fenced code. The caller keeps ownership of {@code value};
     * {@code null} restores the renderable's own default styles.
     */
    public MarkdownRenderable syntaxStyle(SyntaxStyle value) {
        SyntaxStyle next = value == null ? ownedStyle : value;
        if (next != style) {
            style = next;
            probe.reset();
            applyOptions();
        }
        return this;
    }

    /** The style table the document resolves {@code markup.*} names through. */
    public SyntaxStyle syntaxStyle() {
        return style;
    }

    /** The default text color. */
    public MarkdownRenderable fg(Color color) {
        fg = color == null ? theme.foreground() : color;
        refreshAll();
        return this;
    }

    public MarkdownRenderable fg(String color) {
        return fg(color == null ? null : Color.parse(color));
    }

    public Color fg() {
        return fg;
    }

    /** Whether syntax markers in text blocks are hidden. On by default. */
    public MarkdownRenderable conceal(boolean value) {
        if (value != conceal) {
            conceal = value;
            applyOptions();
        }
        return this;
    }

    public boolean conceal() {
        return conceal;
    }

    /** Whether concealed syntax inside fenced code blocks is hidden. On by default. */
    public MarkdownRenderable concealCode(boolean value) {
        if (value != concealCode) {
            concealCode = value;
            refreshAll();
        }
        return this;
    }

    public boolean concealCode() {
        return concealCode;
    }

    /** Whether {@code $…$} is inline math and {@code $$} opens a math block (a code block of language {@code math}). */
    public MarkdownRenderable math(boolean value) {
        if (value != math) {
            math = value;
            applyOptions();
        }
        return this;
    }

    public boolean math() {
        return math;
    }

    /** The boxes task items show with conceal on; {@code ☐} and {@code ☑} by default. */
    public MarkdownRenderable taskMarkers(String unchecked, String checked) {
        uncheckedMarker = Objects.requireNonNullElse(unchecked, "☐");
        checkedMarker = Objects.requireNonNullElse(checked, "☑");
        refreshAll();
        return this;
    }

    public MarkdownRenderable tableOptions(MarkdownTableOptions options) {
        tableOptions = options == null ? MarkdownTableOptions.DEFAULT : options;
        refreshAll();
        return this;
    }

    public MarkdownTableOptions tableOptions() {
        return tableOptions;
    }

    /** The highlighter of fenced code blocks; {@code null} restores the built-in one. */
    public MarkdownRenderable treeSitterClient(TreeSitterClient value) {
        client = value == null ? TreeSitterClient.builtin() : value;
        for (Shown entry : shown) {
            if (entry.code != null) {
                entry.code.treeSitterClient(client);
            }
        }
        return this;
    }

    public TreeSitterClient treeSitterClient() {
        return client;
    }

    /**
     * Renders top-level blocks, and code blocks at any depth, with {@code renderer} when it returns a renderable; a
     * {@code null} result shows the default rendering. It runs when a block is built or changes.
     */
    public MarkdownRenderable renderBlock(BiFunction<MarkdownBlock, RenderBlockContext, Renderable<?>> renderer) {
        renderBlock = renderer;
        rebuildAll();
        return this;
    }

    /**
     * Rewrites the display spans of paragraphs, headings and table cells before they show; with
     * {@link #inlineHookFilter(List)}, only of blocks whose source contains one of the filter strings.
     */
    public MarkdownRenderable inlineHook(Function<List<Span>, List<Span>> hook) {
        inlineHook = hook;
        applyOptions();
        return this;
    }

    /** At most 16 strings of 1 to 64 UTF-8 bytes; an empty list hooks every block. */
    public MarkdownRenderable inlineHookFilter(List<String> filter) {
        List<String> next = new ArrayList<>();
        if (filter != null) {
            for (String entry : filter) {
                int bytes = entry == null ? 0 : entry.getBytes(StandardCharsets.UTF_8).length;
                if (bytes > 0 && bytes <= MAX_HOOK_FILTER_BYTES) {
                    next.add(entry);
                }
            }
        }
        hookFilter = List.copyOf(next);
        if (inlineHook != null) {
            applyOptions();
        }
        return this;
    }

    public List<String> inlineHookFilter() {
        return hookFilter;
    }

    // ---- content ----------------------------------------------------------------------------------------------------

    /** The native document. */
    public MarkdownDoc doc() {
        return doc;
    }

    /**
     * Replaces the document. While {@link #streaming(boolean) streaming}, a source that extends the current one is
     * appended and the document stays open; otherwise the document ends.
     */
    public MarkdownRenderable content(String markdown) {
        String next = Objects.requireNonNullElse(markdown, "");
        String current = mirror + pendingSurrogate;
        if (streaming && !finished && next.startsWith(current)) {
            return append(next.substring(current.length()));
        }
        pendingSurrogate = "";
        mirror.setLength(0);
        String sent = holdSurrogate(next);
        mirror.append(sent);
        finished = false;
        apply(doc.set(sent));
        if (!streaming) {
            finish();
        }
        return this;
    }

    /** Streams more source incrementally; unchanged earlier blocks keep their renderables. */
    public MarkdownRenderable append(String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return this;
        }
        String sent = holdSurrogate(pendingSurrogate + chunk);
        if (sent.isEmpty()) {
            return this;
        }
        mirror.append(sent);
        finished = false;
        apply(doc.append(sent));
        return this;
    }

    private String holdSurrogate(String text) {
        if (!text.isEmpty() && Character.isHighSurrogate(text.charAt(text.length() - 1))) {
            pendingSurrogate = text.substring(text.length() - 1);
            return text.substring(0, text.length() - 1);
        }
        pendingSurrogate = "";
        return text;
    }

    /** Ends the stream: the last line is complete and every block closes. */
    public MarkdownRenderable finish() {
        if (!pendingSurrogate.isEmpty()) {
            String held = pendingSurrogate;
            pendingSurrogate = "";
            mirror.append(held);
            apply(doc.append(held));
        }
        finished = true;
        apply(doc.finish());
        for (Shown entry : shown) {
            if (entry.code != null) {
                entry.code.streaming(false);
            }
        }
        return this;
    }

    /** Whether more content is coming: {@code content} appends, and turning it off finishes the document. */
    public MarkdownRenderable streaming(boolean value) {
        boolean was = streaming;
        streaming = value;
        if (was && !value && !finished) {
            finish();
        }
        return this;
    }

    public boolean streaming() {
        return streaming;
    }

    /** The Markdown source. */
    public String source() {
        return doc.source();
    }

    /** The document's blocks, in preorder. */
    public List<MarkdownBlock> blocks() {
        List<MarkdownBlock> out = new ArrayList<>(shown.size());
        for (Shown entry : shown) {
            out.add(entry.block);
        }
        return List.copyOf(out);
    }

    /** The renderable showing block {@code index}, or {@code null}. */
    public Renderable<?> blockRenderable(int index) {
        return index >= 0 && index < shown.size() ? shown.get(index).root : null;
    }

    // ---- incremental update -----------------------------------------------------------------------------------------

    private void apply(MarkdownResult result) {
        Set<Integer> dirtyLists = new LinkedHashSet<>();
        Set<Integer> dirtyTables = new LinkedHashSet<>();
        Set<Integer> dirtyCustom = new LinkedHashSet<>();
        int removedFrom = -1;
        List<Shown> removed = null;

        if (result.removedFrom() >= 0 && result.removedFrom() < shown.size()) {
            removedFrom = result.removedFrom();
            List<Shown> tail = shown.subList(removedFrom, shown.size());
            removed = new ArrayList<>(tail);
            tail.clear();
            for (Shown entry : removed) {
                int parent = entry.block.parent();
                if (parent >= 0 && parent < removedFrom) {
                    addIfFound(dirtyLists, enclosing(entry.block, OpenTuiConstants.OT_MD_LIST));
                    addIfFound(dirtyTables, enclosing(entry.block, OpenTuiConstants.OT_MD_TABLE));
                    addIfFound(dirtyCustom, customAncestor(entry.block));
                }
            }
        }

        // Read changes whenever something changed or was removed, so the doc's pending state is acknowledged.
        if (result.changed() > 0 || result.removedFrom() >= 0) {
            boolean canReuse = removed != null;
            for (MarkdownBlock block : doc.readChanges()) {
                int index = block.index();
                int custom = customAncestor(block);
                if (index == shown.size()) {
                    Shown reused = canReuse && custom < 0 ? takeReusable(removed, removedFrom, block) : null;
                    if (reused != null) {
                        reuseEntry(reused, block);
                        shown.add(reused);
                    } else {
                        canReuse = false;
                        Shown created = buildEntry(block);
                        shown.add(created);
                        attach(block.parent(), created);
                    }
                } else if (index < shown.size()) {
                    Shown existing = shown.get(index);
                    int oldKind = existing.block.kind();
                    existing.block = block;
                    if (existing.custom) {
                        dirtyCustom.add(index);
                    } else if (oldKind != block.kind()) {
                        if (isProse(oldKind) && isProse(block.kind()) && existing.text != null) {
                            writeProse(existing);
                        } else {
                            Shown replacement = buildEntry(block);
                            replace(block.parent(), existing.root, replacement.root);
                            destroyUnused(existing);
                            shown.set(index, replacement);
                        }
                    } else {
                        updateInPlace(existing, block);
                    }
                }
                addIfFound(dirtyCustom, custom);
                if (block.kind() == OpenTuiConstants.OT_MD_LIST || block.kind() == OpenTuiConstants.OT_MD_ITEM) {
                    addIfFound(dirtyLists, block.kind() == OpenTuiConstants.OT_MD_LIST ? block.index()
                            : enclosing(block, OpenTuiConstants.OT_MD_LIST));
                } else if (isTablePart(block.kind())) {
                    addIfFound(dirtyTables, block.kind() == OpenTuiConstants.OT_MD_TABLE ? block.index()
                            : enclosing(block, OpenTuiConstants.OT_MD_TABLE));
                }
            }
        }

        if (removed != null) {
            for (Shown entry : removed) {
                if (entry != null) {
                    if (entry.block.parent() < removedFrom && entry.root != null && !entry.root.isDestroyed()) {
                        entry.root.destroy();
                    }
                    destroyUnused(entry);
                }
            }
        }
        for (int listIdx : dirtyLists) {
            if (listIdx < shown.size() && shown.get(listIdx).block.kind() == OpenTuiConstants.OT_MD_LIST) {
                refreshList(listIdx);
            }
        }
        for (int tableIdx : dirtyTables) {
            if (tableIdx < shown.size() && shown.get(tableIdx).block.kind() == OpenTuiConstants.OT_MD_TABLE) {
                refreshTable(tableIdx);
            }
        }
        for (int customIdx : dirtyCustom) {
            if (customIdx < shown.size() && shown.get(customIdx).custom) {
                if (rerender(customIdx)) {
                    break;
                }
            }
        }
        requestRender();
    }

    private static void addIfFound(Set<Integer> set, int index) {
        if (index >= 0) {
            set.add(index);
        }
    }

    private Shown takeReusable(List<Shown> removed, int removedFrom, MarkdownBlock block) {
        if (removed == null || removedFrom < 0) {
            return null;
        }
        int slot = block.index() - removedFrom;
        if (slot < 0 || slot >= removed.size()) {
            return null;
        }
        Shown candidate = removed.get(slot);
        if (candidate == null || candidate.custom || candidate.root == null || candidate.root.isDestroyed()
                || candidate.block.parent() != block.parent()) {
            return null;
        }
        int oldKind = candidate.block.kind();
        int newKind = block.kind();
        boolean compatible = isProse(oldKind) && isProse(newKind)
                || oldKind == OpenTuiConstants.OT_MD_CODE && newKind == OpenTuiConstants.OT_MD_CODE
                || oldKind == OpenTuiConstants.OT_MD_HTML && newKind == OpenTuiConstants.OT_MD_HTML;
        if (!compatible) {
            return null;
        }
        removed.set(slot, null);
        return candidate;
    }

    private void reuseEntry(Shown entry, MarkdownBlock block) {
        entry.block = block;
        if (entry.text != null) {
            entry.hostWritten = false;
            doc.bind(block.index(), entry.text.node());
            writeProse(entry);
        } else {
            updateInPlace(entry, block);
        }
    }

    private void updateInPlace(Shown entry, MarkdownBlock block) {
        switch (block.kind()) {
            case OpenTuiConstants.OT_MD_PARAGRAPH, OpenTuiConstants.OT_MD_HEADING -> writeProse(entry);
            case OpenTuiConstants.OT_MD_CODE -> updateCode(entry, block);
            case OpenTuiConstants.OT_MD_HTML -> {
                if (entry.html != null) {
                    entry.html.text(stripTrailingNewline(doc.readLeaf(block.index()).text()));
                }
            }
            default -> {
                // RULE is static; LIST/ITEM and TABLE parts refresh through their enclosing block.
            }
        }
    }

    private boolean hostWrites(MarkdownBlock block) {
        return !conceal || inlineHook != null && block.has(OpenTuiConstants.OT_MD_BLOCK_HOOKED);
    }

    /** Writes a paragraph or heading the host draws, or hands it back to the document. */
    private void writeProse(Shown entry) {
        if (entry.text == null) {
            return;
        }
        MarkdownBlock block = entry.block;
        if (hostWrites(block)) {
            List<Span> spans = styledLeaf(block.index());
            if (inlineHook != null && block.has(OpenTuiConstants.OT_MD_BLOCK_HOOKED)) {
                spans = hook(spans);
            }
            entry.text.spans(spans);
            entry.hostWritten = true;
        } else if (entry.hostWritten) {
            entry.hostWritten = false;
            doc.bind(block.index(), entry.text.node());
        }
    }

    private List<Span> hook(List<Span> spans) {
        List<Span> hooked = inlineHook.apply(List.copyOf(spans));
        return hooked == null ? List.of() : hooked;
    }

    /** The parser's display spans of a leaf, with styles resolved through the doc's style. */
    private List<Span> styledLeaf(int index) {
        MemorySegment ctx = app().context().raw();
        MemorySegment handle = doc.rawHandle();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment byteCount = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment chunkCount = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment urlCount = arena.allocate(ValueLayout.JAVA_INT);
            OpenTuiException.check("ot_markdown_read_leaf", OpenTuiSymbols.ot_markdown_read_leaf(ctx, handle, index,
                    MemorySegment.NULL, 0, byteCount, MemorySegment.NULL, MemorySegment.NULL, 0, chunkCount,
                    MemorySegment.NULL, 0, urlCount));
            int bytes = byteCount.get(ValueLayout.JAVA_INT, 0);
            int chunks = chunkCount.get(ValueLayout.JAVA_INT, 0);
            int urls = urlCount.get(ValueLayout.JAVA_INT, 0);
            if (chunks == 0) {
                return List.of();
            }
            MemorySegment text = arena.allocate(Math.max(1, bytes));
            MemorySegment records = OtStyledTextChunk.allocateArray(arena, chunks);
            MemorySegment urlBytes = arena.allocate(Math.max(1, urls));
            OpenTuiException.check("ot_markdown_read_leaf", OpenTuiSymbols.ot_markdown_read_leaf(ctx, handle, index,
                    text, bytes, byteCount, records, MemorySegment.NULL, chunks, chunkCount, urlBytes, urls,
                    urlCount));
            chunks = Math.min(chunks, chunkCount.get(ValueLayout.JAVA_INT, 0));
            byte[] textBytes = text.asSlice(0, bytes).toArray(ValueLayout.JAVA_BYTE);
            byte[] linkBytes = urlBytes.asSlice(0, urls).toArray(ValueLayout.JAVA_BYTE);
            List<Span> spans = new ArrayList<>(chunks);
            int at = 0;
            for (int i = 0; i < chunks; i++) {
                MemorySegment chunk = OtStyledTextChunk.slice(records, i);
                int size = chunk.get(ValueLayout.JAVA_INT, OtStyledTextChunk.BYTE_COUNT_OFFSET);
                int flags = chunk.get(ValueLayout.JAVA_INT, OtStyledTextChunk.FLAGS_OFFSET);
                String piece = new String(textBytes, at, Math.min(size, bytes - at), StandardCharsets.UTF_8);
                at += size;
                Style spanStyle = Style.empty()
                        .attributes(Attributes.fromPacked(
                                chunk.get(ValueLayout.JAVA_INT, OtStyledTextChunk.ATTRIBUTES_OFFSET)));
                if ((flags & OpenTuiConstants.OT_SCENE_TEXT_FOREGROUND) != 0) {
                    spanStyle = spanStyle.fg(Color.readFrom(chunk, OtStyledTextChunk.FOREGROUND_OFFSET));
                }
                if ((flags & OpenTuiConstants.OT_SCENE_TEXT_BACKGROUND) != 0) {
                    spanStyle = spanStyle.bg(Color.readFrom(chunk, OtStyledTextChunk.BACKGROUND_OFFSET));
                }
                if ((flags & OpenTuiConstants.OT_SCENE_TEXT_LINK) != 0) {
                    int offset = chunk.get(ValueLayout.JAVA_INT, OtStyledTextChunk.LINK_OFFSET_OFFSET);
                    int length = chunk.get(ValueLayout.JAVA_INT, OtStyledTextChunk.LINK_BYTE_COUNT_OFFSET);
                    if (offset >= 0 && length > 0 && offset + length <= linkBytes.length) {
                        spanStyle = spanStyle.link(new String(linkBytes, offset, length, StandardCharsets.UTF_8));
                    }
                }
                if (!piece.isEmpty()) {
                    spans.add(Span.of(piece, spanStyle));
                }
            }
            return List.copyOf(spans);
        }
    }

    private Shown buildEntry(MarkdownBlock block) {
        Shown entry = new Shown(block);
        if (customAncestor(block) >= 0) {
            return entry;
        }
        if (renderBlock != null && (block.parent() < 0 || block.kind() == OpenTuiConstants.OT_MD_CODE)) {
            renderCustom(entry);
            if (entry.root != null) {
                return entry;
            }
        }
        buildDefault(entry);
        return entry;
    }

    private void renderCustom(Shown entry) {
        MarkdownBlock block = entry.block;
        Renderable<?>[] fallback = new Renderable<?>[1];
        Supplier<Renderable<?>> defaultRender = () -> {
            if (fallback[0] == null) {
                buildDefault(entry);
                fallback[0] = entry.root;
                entry.root = null;
            }
            return fallback[0];
        };
        RenderBlockContext context = new RenderBlockContext(style, conceal, concealCode, client,
                doc.sourceSlice(block.sourceStart(), block.sourceEnd()), defaultRender);
        Renderable<?> custom;
        try {
            custom = renderBlock.apply(block, context);
        } catch (RuntimeException error) {
            if (fallback[0] != null && !fallback[0].isDestroyed()) {
                fallback[0].destroy();
            }
            throw error;
        }
        if (custom == null || custom == fallback[0]) {
            entry.root = fallback[0];
            return;
        }
        entry.root = custom;
        if (fallback[0] != null) {
            if (fallback[0].isWithin(custom)) {
                entry.unusedDefault = null;
            } else {
                entry.unusedDefault = fallback[0];
                entry.custom = true;
                entry.container = null;
            }
        } else {
            entry.custom = true;
            entry.container = null;
        }
    }

    private void buildDefault(Shown entry) {
        App app = app();
        MarkdownBlock block = entry.block;
        switch (block.kind()) {
            case OpenTuiConstants.OT_MD_PARAGRAPH, OpenTuiConstants.OT_MD_HEADING -> {
                TextRenderable text = new TextRenderable(app).wrap(WrapMode.WORD).fg(fg);
                doc.bind(block.index(), text.node());
                entry.text = text;
                entry.root = text;
                writeProse(entry);
            }
            case OpenTuiConstants.OT_MD_HTML -> {
                TextRenderable html = new TextRenderable(app, stripTrailingNewline(doc.readLeaf(block.index()).text()))
                        .fg(theme.muted()).wrap(WrapMode.WORD);
                entry.root = html;
                entry.html = html;
            }
            case OpenTuiConstants.OT_MD_CODE -> {
                CodeRenderable code = new CodeRenderable(app).syntaxStyle(style).treeSitterClient(client)
                        .conceal(concealCode).fg(fg).streaming(!block.has(OpenTuiConstants.OT_MD_BLOCK_CLOSED));
                code.code(stripTrailingNewline(doc.readLeaf(block.index()).text()), fenceLanguage(block));
                entry.code = code;
                entry.root = new BoxRenderable(app).column().bg(theme.surface()).padding(0, 1).add(code);
            }
            case OpenTuiConstants.OT_MD_RULE -> entry.root = new CustomRenderable(app, painter -> painter.drawText(
                    "─".repeat(Math.max(0, painter.width())), 0, 0, concealStyle().fg() != null ? concealStyle().fg()
                            : theme.border())).height(1);
            case OpenTuiConstants.OT_MD_QUOTE -> {
                BoxRenderable inner = new BoxRenderable(app).column().grow(1).gap(1);
                Style quote = resolved("markup.quote");
                BoxRenderable bar = new BoxRenderable(app).width(1)
                        .bg(quote.fg() != null ? quote.fg() : theme.border());
                entry.quoteBar = bar;
                entry.container = inner;
                entry.root = new BoxRenderable(app).row().gap(1).add(bar, inner);
            }
            case OpenTuiConstants.OT_MD_LIST -> {
                BoxRenderable column = new BoxRenderable(app).column().gap(0);
                entry.container = column;
                entry.root = column;
            }
            case OpenTuiConstants.OT_MD_ITEM -> {
                TextRenderable bullet = new TextRenderable(app, "- ");
                bullet.shrink(0);
                BoxRenderable content = new BoxRenderable(app).column().grow(1).gap(0);
                entry.bullet = bullet;
                entry.bulletText = null;
                entry.container = content;
                entry.root = new BoxRenderable(app).row().add(bullet, content);
            }
            case OpenTuiConstants.OT_MD_TABLE -> {
                TextTableRenderable table = new TextTableRenderable(app);
                entry.table = table;
                entry.root = table;
                applyTableOptions(table);
            }
            default -> {
                // Table rows and cells are projected into their enclosing table.
            }
        }
    }

    private Style concealStyle() {
        return resolved("conceal");
    }

    private Style resolved(String group) {
        return probe.resolve(style, List.of(group));
    }

    private void attach(int parentIndex, Shown entry) {
        if (entry.root == null) {
            return;
        }
        BoxRenderable parent = parentContainer(parentIndex);
        if (parent != null) {
            parent.add(entry.root);
        } else {
            entry.root.destroy();
            entry.root = null;
        }
    }

    private void replace(int parentIndex, Renderable<?> oldRenderable, Renderable<?> newRenderable) {
        BoxRenderable parent = parentContainer(parentIndex);
        int position = oldRenderable == null || parent == null ? -1 : parent.children().indexOf(oldRenderable);
        if (oldRenderable != null && !oldRenderable.isDestroyed()) {
            oldRenderable.destroy();
        }
        if (newRenderable == null) {
            return;
        }
        if (parent == null) {
            newRenderable.destroy();
        } else if (position >= 0) {
            parent.insert(position, newRenderable);
        } else {
            parent.add(newRenderable);
        }
    }

    private BoxRenderable parentContainer(int parentIndex) {
        if (parentIndex < 0) {
            return body;
        }
        return parentIndex < shown.size() ? shown.get(parentIndex).container : null;
    }

    private static void destroyUnused(Shown entry) {
        if (entry.unusedDefault != null && !entry.unusedDefault.isDestroyed() && entry.unusedDefault.parent() == null) {
            entry.unusedDefault.destroy();
        }
        entry.unusedDefault = null;
    }

    /** The custom-rendered ancestor of a block, or -1. */
    private int customAncestor(MarkdownBlock block) {
        int parent = block.parent();
        while (parent >= 0 && parent < shown.size()) {
            Shown candidate = shown.get(parent);
            if (candidate.custom) {
                return parent;
            }
            parent = candidate.block.parent();
        }
        return -1;
    }

    private boolean rerender(int index) {
        Shown old = shown.get(index);
        Shown next = new Shown(old.block);
        renderCustom(next);
        if (next.root == null) {
            buildDefault(next);
        }
        replace(old.block.parent(), old.root, next.root);
        destroyUnused(old);
        shown.set(index, next);
        if (!next.custom) {
            // The default rendering of a container needs its descendants built again.
            rebuildAll();
            return true;
        }
        return false;
    }

    private void updateCode(Shown entry, MarkdownBlock block) {
        if (entry.code == null) {
            return;
        }
        String language = fenceLanguage(block);
        String text = stripTrailingNewline(doc.readLeaf(block.index()).text());
        boolean open = !block.has(OpenTuiConstants.OT_MD_BLOCK_CLOSED) && !finished;
        entry.code.streaming(open);
        if (!language.equals(entry.code.filetype())) {
            entry.code.code(text, language);
        } else {
            entry.code.content(text);
        }
    }

    private String fenceLanguage(MarkdownBlock block) {
        if (block.has(OpenTuiConstants.OT_MD_BLOCK_MATH)) {
            return "math";
        }
        String language = doc.sourceSlice(block.infoStart(), block.infoEnd()).trim();
        int space = language.indexOf(' ');
        return space > 0 ? language.substring(0, space) : language;
    }

    private void refreshList(int listIndex) {
        Shown listEntry = shown.get(listIndex);
        MarkdownBlock list = listEntry.block;
        List<Shown> items = new ArrayList<>();
        for (int j = listIndex + 1; j < shown.size(); j++) {
            Shown candidate = shown.get(j);
            if (candidate.block.parent() < listIndex) {
                break;
            }
            if (candidate.block.parent() == listIndex && candidate.block.kind() == OpenTuiConstants.OT_MD_ITEM) {
                items.add(candidate);
            }
        }
        boolean ordered = list.has(OpenTuiConstants.OT_MD_BLOCK_ORDERED);
        boolean tight = list.has(OpenTuiConstants.OT_MD_BLOCK_TIGHT) || list.has(OpenTuiConstants.OT_MD_BLOCK_OPEN);
        if (!tight) {
            tight = items.stream().noneMatch(item -> item.block.has(OpenTuiConstants.OT_MD_BLOCK_BLANK_AFTER));
        }
        int gap = tight ? 0 : 1;
        if (listEntry.container != null) {
            listEntry.container.gap(gap);
        }
        int number = list.number();
        int width = ordered ? Integer.toString(number + Math.max(0, items.size() - 1)).length() + 1 : 1;
        Style markerStyle = resolved("markup.list");
        Color markerFg = markerStyle.fg() != null ? markerStyle.fg() : theme.muted();
        for (Shown item : items) {
            String marker = ordered ? Cells.fit(number++ + ".", width, Alignment.RIGHT) : "-";
            if (item.block.has(OpenTuiConstants.OT_MD_BLOCK_TASK)) {
                boolean checked = item.block.has(OpenTuiConstants.OT_MD_BLOCK_CHECKED);
                marker += " " + (conceal ? (checked ? checkedMarker : uncheckedMarker) : checked ? "[x]" : "[ ]");
            }
            marker += " ";
            if (item.bullet != null && !marker.equals(item.bulletText)) {
                item.bulletText = marker;
                item.bullet.text(marker);
            }
            if (item.bullet != null) {
                item.bullet.fg(markerFg);
            }
            if (item.container != null) {
                item.container.gap(gap);
            }
        }
    }

    private void applyTableOptions(TextTableRenderable table) {
        MarkdownTableOptions options = tableOptions;
        TableStyle tableStyle = options.style() == null ? TableStyle.GRID : options.style();
        boolean borders = options.borders() != null ? options.borders() : tableStyle == TableStyle.GRID;
        int padding = options.cellPadding() == null ? 0 : options.cellPadding();
        Color concealFg = concealStyle().fg();
        table.columnWidthMode(options.widthMode() != null ? options.widthMode()
                        : tableStyle == TableStyle.COLUMNS ? ColumnWidthMode.CONTENT : ColumnWidthMode.FULL)
                .columnFitter(options.columnFitter() != null ? options.columnFitter() : ColumnFitter.PROPORTIONAL)
                .wrapMode(options.wrapMode() != null ? options.wrapMode() : WrapMode.WORD)
                .cellPaddingX(options.cellPaddingX() != null ? options.cellPaddingX() : padding)
                .cellPaddingY(options.cellPaddingY() != null ? options.cellPaddingY() : padding)
                .columnGap(tableStyle == TableStyle.COLUMNS && !borders ? 2 : 0)
                .border(borders)
                .outerBorder(options.outerBorder() != null ? options.outerBorder() : borders)
                .showBorders(borders)
                .borderStyle(options.borderStyle() != null ? options.borderStyle() : BorderStyle.SINGLE)
                .borderColor(options.borderColor() != null ? options.borderColor()
                        : concealFg != null ? concealFg : theme.border())
                .fg(fg)
                .selectable(options.selectable() == null || options.selectable());
    }

    private void refreshTable(int tableIndex) {
        Shown tableEntry = shown.get(tableIndex);
        if (tableEntry.table == null) {
            return;
        }
        applyTableOptions(tableEntry.table);
        Style heading = resolved("markup.heading");
        List<List<StyledText>> rows = new ArrayList<>();
        List<Alignment> alignments = new ArrayList<>();
        int columns = Math.max(0, tableEntry.block.number());
        for (int j = tableIndex + 1; j < shown.size(); j++) {
            MarkdownBlock row = shown.get(j).block;
            if (row.parent() < tableIndex) {
                break;
            }
            if (row.parent() != tableIndex || row.kind() != OpenTuiConstants.OT_MD_TABLE_ROW) {
                continue;
            }
            boolean header = row.has(OpenTuiConstants.OT_MD_BLOCK_HEADER);
            List<StyledText> cells = new ArrayList<>();
            for (int k = j + 1; k < shown.size(); k++) {
                MarkdownBlock cell = shown.get(k).block;
                if (cell.parent() < row.index()) {
                    break;
                }
                if (cell.parent() != row.index()) {
                    continue;
                }
                cells.add(new StyledText(cellSpans(cell, header ? heading : null)));
                if (header) {
                    boolean left = cell.has(OpenTuiConstants.OT_MD_BLOCK_ALIGN_LEFT);
                    boolean right = cell.has(OpenTuiConstants.OT_MD_BLOCK_ALIGN_RIGHT);
                    alignments.add(left && right ? Alignment.CENTER : right ? Alignment.RIGHT : Alignment.LEFT);
                }
            }
            while (cells.size() < columns) {
                cells.add(new StyledText(List.of(Span.plain(" "))));
            }
            rows.add(cells);
        }
        tableEntry.table.columnAlignments(alignments).content(rows);
    }

    private List<Span> cellSpans(MarkdownBlock cell, Style heading) {
        List<Span> spans = new ArrayList<>();
        for (Span span : styledLeaf(cell.index())) {
            String text = span.text().replace('\n', ' ');
            Style own = span.style();
            if (heading != null) {
                Attributes strike = own.attributes().and(Attributes.STRIKETHROUGH);
                own = own.fg(heading.fg() != null ? heading.fg() : own.fg())
                        .bg(heading.bg() != null ? heading.bg() : own.bg())
                        .attributes(heading.attributes().or(strike));
            }
            spans.add(Span.of(text, own));
        }
        if (inlineHook != null && cell.has(OpenTuiConstants.OT_MD_BLOCK_HOOKED)) {
            return hook(spans);
        }
        return spans;
    }

    /** Applies option changes to every block already shown. */
    private void refreshAll() {
        probe.reset();
        if (renderBlock != null) {
            rebuildAll();
            return;
        }
        Style quote = resolved("markup.quote");
        Color quoteColor = quote.fg() != null ? quote.fg() : theme.border();
        for (int i = 0; i < shown.size(); i++) {
            Shown entry = shown.get(i);
            if (entry.text != null) {
                entry.text.fg(fg);
                writeProse(entry);
            }
            if (entry.code != null) {
                entry.code.syntaxStyle(style).conceal(concealCode).fg(fg);
            }
            if (entry.quoteBar != null) {
                entry.quoteBar.bg(quoteColor);
            }
            if (entry.block.kind() == OpenTuiConstants.OT_MD_LIST) {
                refreshList(i);
            } else if (entry.block.kind() == OpenTuiConstants.OT_MD_TABLE) {
                refreshTable(i);
            }
        }
        requestRender();
    }

    /** Builds every block again, as after a change to {@link #renderBlock}. */
    private void rebuildAll() {
        for (Shown entry : shown) {
            destroyUnused(entry);
        }
        shown.clear();
        for (Renderable<?> child : List.copyOf(body.children())) {
            child.destroy();
        }
        // A fresh parse keeps equal leading blocks unreported, so clear the document before parsing it again.
        String source = doc.source();
        apply(doc.set(""));
        if (!source.isEmpty()) {
            apply(doc.set(source));
        }
        if (finished) {
            apply(doc.finish());
        }
    }

    private int enclosing(MarkdownBlock block, int kind) {
        int parent = block.parent();
        while (parent >= 0 && parent < shown.size()) {
            MarkdownBlock candidate = shown.get(parent).block;
            if (candidate.kind() == kind) {
                return parent;
            }
            parent = candidate.parent();
        }
        return -1;
    }

    private static boolean isProse(int kind) {
        return kind == OpenTuiConstants.OT_MD_PARAGRAPH || kind == OpenTuiConstants.OT_MD_HEADING;
    }

    private static boolean isTablePart(int kind) {
        return kind == OpenTuiConstants.OT_MD_TABLE || kind == OpenTuiConstants.OT_MD_TABLE_ROW
                || kind == OpenTuiConstants.OT_MD_TABLE_CELL;
    }

    private static String stripTrailingNewline(String text) {
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == '\n') {
            end--;
        }
        return end == text.length() ? text : text.substring(0, end);
    }

    @Override
    protected void onDestroy() {
        for (Shown entry : shown) {
            destroyUnused(entry);
        }
        shown.clear();
        probe.close();
        doc.close();
        ownedStyle.close();
    }
}
