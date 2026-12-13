package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.nativeapi.MarkdownBlock;
import io.opentui.nativeapi.MarkdownDoc;
import io.opentui.nativeapi.MarkdownResult;
import io.opentui.nativeapi.NodeKind;
import io.opentui.nativeapi.SyntaxStyle;
import io.opentui.nativeapi.WrapMode;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.theme.Theme;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Rendered Markdown over OpenTUI's native streaming parser ({@link MarkdownDoc}, CommonMark with GFM tables, task
 * lists, and strikethrough), as the Rust binding's {@code Markdown}: each block becomes child widgets. Paragraphs and
 * headings are {@link Text} nodes the document writes itself, with styled inline spans (bold, italic, code, links,
 * strikethrough) resolved through a native {@link SyntaxStyle} of {@code markup.*} names; code blocks are
 * {@link Code} views highlighted by their fence language; lists, block quotes, rules, and tables are laid out with
 * views.
 *
 * <p>{@link #content(String)} replaces the document; {@link #append(String)} streams more of it, and
 * {@link #finish()} ends the stream so open blocks close.
 */
public class Markdown extends Widget<Markdown> {
    private final MarkdownDoc doc;
    private final SyntaxStyle style;
    private final TreeMap<Integer, MarkdownBlock> blocks = new TreeMap<>();
    private final Theme theme;
    private final View body;
    private boolean finished;

    public Markdown(App app) {
        this(app, "");
    }

    public Markdown(App app, String markdown) {
        super(app, NodeKind.BOX);
        theme = app.theme();
        style = SyntaxStyle.create(app.context());
        registerStyles();
        MarkdownDoc created;
        try {
            created = MarkdownDoc.create(app.context(),
                    OpenTuiConstants.OT_MD_CONCEAL | OpenTuiConstants.OT_MD_HYPERLINKS, style);
        } catch (RuntimeException error) {
            style.close();
            throw error;
        }
        doc = created;
        column();
        body = new View(app).column().gap(1);
        add(body);
        if (markdown != null && !markdown.isEmpty()) {
            content(markdown);
        }
    }

    private void registerStyles() {
        Color accent = theme.accent();
        Color focus = theme.focus();
        Color[] headings = {accent, focus, accent, focus, theme.foreground(), theme.muted()};
        for (int level = 1; level <= 6; level++) {
            style.register("markup.heading." + level, headings[level - 1], null,
                    level <= 2 ? Attributes.of(Attributes.BOLD, Attributes.UNDERLINE) : Attributes.BOLD);
        }
        style.register("markup.heading", theme.foreground(), null, Attributes.BOLD);
        style.register("markup.strong", null, null, Attributes.BOLD);
        style.register("markup.italic", null, null, Attributes.ITALIC);
        style.register("markup.strikethrough", null, null, Attributes.STRIKETHROUGH);
        style.register("markup.raw", theme.warning(), theme.surface(), Attributes.NONE);
        style.register("markup.link", focus, null, Attributes.UNDERLINE);
        style.register("markup.link.label", focus, null, Attributes.UNDERLINE);
        style.register("markup.link.url", theme.muted(), null, Attributes.UNDERLINE);
        style.register("markup.math", theme.warning(), null, Attributes.ITALIC);
        style.register("markup.list", theme.muted(), null, Attributes.NONE);
        style.register("markup.quote", theme.muted(), null, Attributes.ITALIC);
    }

    /** The native document. */
    public MarkdownDoc doc() {
        return doc;
    }

    /** The style table the document resolves {@code markup.*} names through. */
    public SyntaxStyle syntaxStyle() {
        return style;
    }

    /** Replaces the whole document and ends it. */
    public Markdown content(String markdown) {
        MarkdownResult result = doc.set(Objects.requireNonNullElse(markdown, ""));
        absorb(result);
        absorb(doc.finish());
        finished = true;
        rebuild();
        return this;
    }

    /** Streams more source; blocks still open may change with later chunks. */
    public Markdown append(String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return this;
        }
        if (finished) {
            // After finish an append parses the whole source again; keep streaming from here.
            finished = false;
        }
        absorb(doc.append(chunk));
        rebuild();
        return this;
    }

    /** Ends the stream: the last line is complete and every block closes. */
    public Markdown finish() {
        absorb(doc.finish());
        finished = true;
        rebuild();
        return this;
    }

    /** The Markdown source. */
    public String source() {
        return doc.source();
    }

    /** The document's blocks, in preorder. */
    public List<MarkdownBlock> blocks() {
        return List.copyOf(blocks.values());
    }

    private void absorb(MarkdownResult result) {
        if (result.removedFrom() >= 0) {
            blocks.tailMap(result.removedFrom(), true).clear();
        }
        for (MarkdownBlock block : doc.readChanges()) {
            blocks.put(block.index(), block);
        }
    }

    // ---- building ---------------------------------------------------------------------------------------------------

    private void rebuild() {
        for (Widget<?> child : List.copyOf(body.children())) {
            child.destroy();
        }
        Map<Integer, List<MarkdownBlock>> children = new HashMap<>();
        List<MarkdownBlock> top = new ArrayList<>();
        for (MarkdownBlock block : blocks.values()) {
            if (block.parent() < 0) {
                top.add(block);
            } else {
                children.computeIfAbsent(block.parent(), key -> new ArrayList<>()).add(block);
            }
        }
        byte[] source = doc.source().getBytes(StandardCharsets.UTF_8);
        for (MarkdownBlock block : top) {
            Widget<?> widget = build(block, children, source);
            if (widget != null) {
                body.add(widget);
            }
        }
        requestRender();
    }

    private Widget<?> build(MarkdownBlock block, Map<Integer, List<MarkdownBlock>> children, byte[] source) {
        App app = app();
        List<MarkdownBlock> kids = children.getOrDefault(block.index(), List.of());
        return switch (block.kind()) {
            case OpenTuiConstants.OT_MD_PARAGRAPH, OpenTuiConstants.OT_MD_HEADING -> {
                Text text = new Text(app).wrap(WrapMode.WORD).fg(theme.foreground());
                doc.bind(block.index(), text.node());
                yield text;
            }
            case OpenTuiConstants.OT_MD_HTML -> new Text(app, stripTrailingNewline(doc.readLeaf(block.index()).text()))
                    .fg(theme.muted()).wrap(WrapMode.WORD);
            case OpenTuiConstants.OT_MD_CODE -> codeBlock(block, source);
            case OpenTuiConstants.OT_MD_RULE -> new Custom(app, painter -> painter.drawText(
                    "─".repeat(Math.max(0, painter.width())), 0, 0, theme.border())).height(1);
            case OpenTuiConstants.OT_MD_QUOTE -> {
                View inner = new View(app).column().grow(1).gap(1);
                for (MarkdownBlock kid : kids) {
                    Widget<?> widget = build(kid, children, source);
                    if (widget != null) {
                        inner.add(widget);
                    }
                }
                View bar = new View(app).width(1).bg(theme.border());
                yield new View(app).row().gap(1).add(bar, inner);
            }
            case OpenTuiConstants.OT_MD_LIST -> list(block, kids, children, source);
            case OpenTuiConstants.OT_MD_TABLE -> table(kids, children);
            default -> null;
        };
    }

    private static String stripTrailingNewline(String text) {
        String out = text;
        while (out.endsWith("\n")) {
            out = out.substring(0, out.length() - 1);
        }
        return out;
    }

    private static String slice(byte[] source, int start, int end) {
        if (start < 0 || end > source.length || end <= start) {
            return "";
        }
        return new String(source, start, end - start, StandardCharsets.UTF_8);
    }

    private Widget<?> codeBlock(MarkdownBlock block, byte[] source) {
        String language = slice(source, block.infoStart(), block.infoEnd()).trim();
        int space = language.indexOf(' ');
        if (space > 0) {
            language = language.substring(0, space);
        }
        if (block.has(OpenTuiConstants.OT_MD_BLOCK_MATH)) {
            language = "math";
        }
        String text = stripTrailingNewline(doc.readLeaf(block.index()).text());
        Code code = new Code(app(), text, language).showLineNumbers(false);
        code.focusable(false);
        code.height(Math.max(1, code.lineCount()));
        return new View(app()).column().bg(theme.surface()).padding(0, 1).add(code);
    }

    private Widget<?> list(MarkdownBlock list, List<MarkdownBlock> items, Map<Integer, List<MarkdownBlock>> children,
            byte[] source) {
        App app = app();
        boolean ordered = list.has(OpenTuiConstants.OT_MD_BLOCK_ORDERED);
        boolean tight = list.has(OpenTuiConstants.OT_MD_BLOCK_TIGHT) || list.has(OpenTuiConstants.OT_MD_BLOCK_OPEN)
                || items.stream().noneMatch(item -> item.has(OpenTuiConstants.OT_MD_BLOCK_BLANK_AFTER));
        View column = new View(app).column().gap(tight ? 0 : 1);
        int number = list.number();
        int markerWidth = ordered ? Integer.toString(number + Math.max(0, items.size() - 1)).length() + 2 : 2;
        for (MarkdownBlock item : items) {
            if (item.kind() != OpenTuiConstants.OT_MD_ITEM) {
                continue;
            }
            String marker = ordered ? Cells.fit(number++ + ".", markerWidth - 1, Alignment.RIGHT) + " " : "• ";
            if (item.has(OpenTuiConstants.OT_MD_BLOCK_TASK)) {
                marker += item.has(OpenTuiConstants.OT_MD_BLOCK_CHECKED) ? "[x] " : "[ ] ";
            }
            Text bullet = new Text(app, marker).fg(theme.muted());
            bullet.shrink(0);
            View content = new View(app).column().grow(1).gap(tight ? 0 : 1);
            for (MarkdownBlock kid : children.getOrDefault(item.index(), List.of())) {
                Widget<?> widget = build(kid, children, source);
                if (widget != null) {
                    content.add(widget);
                }
            }
            column.add(new View(app).row().add(bullet, content));
        }
        return column;
    }

    private Widget<?> table(List<MarkdownBlock> rows, Map<Integer, List<MarkdownBlock>> children) {
        List<Table.Column> columns = new ArrayList<>();
        List<List<String>> body = new ArrayList<>();
        boolean header = false;
        for (MarkdownBlock row : rows) {
            if (row.kind() != OpenTuiConstants.OT_MD_TABLE_ROW) {
                continue;
            }
            List<String> cells = new ArrayList<>();
            List<MarkdownBlock> rowCells = children.getOrDefault(row.index(), List.of());
            for (MarkdownBlock cell : rowCells) {
                cells.add(stripTrailingNewline(doc.readLeaf(cell.index()).text()).replace('\n', ' '));
            }
            if (row.has(OpenTuiConstants.OT_MD_BLOCK_HEADER) && columns.isEmpty()) {
                header = true;
                for (int i = 0; i < rowCells.size(); i++) {
                    MarkdownBlock cell = rowCells.get(i);
                    boolean left = cell.has(OpenTuiConstants.OT_MD_BLOCK_ALIGN_LEFT);
                    boolean right = cell.has(OpenTuiConstants.OT_MD_BLOCK_ALIGN_RIGHT);
                    Alignment align = left && right ? Alignment.CENTER : right ? Alignment.RIGHT : Alignment.LEFT;
                    columns.add(new Table.Column(cells.get(i), new Table.Auto(), align));
                }
            } else {
                body.add(cells);
            }
        }
        if (columns.isEmpty() && !body.isEmpty()) {
            for (int i = 0; i < body.getFirst().size(); i++) {
                columns.add(new Table.Column("", new Table.Auto(), Alignment.LEFT));
            }
        }
        Table table = new Table(app()).columns(columns).rows(body).showHeader(header);
        table.focusable(false);
        table.height(body.size() + (header ? 1 : 0));
        return table;
    }

    @Override
    protected void onDestroy() {
        doc.close();
        style.close();
    }
}
