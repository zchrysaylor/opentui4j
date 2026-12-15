package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownBlock;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownDoc;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownResult;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Rendered Markdown over OpenTUI's native streaming parser ({@link MarkdownDoc}, CommonMark with GFM tables, task
 * lists, and strikethrough): each block becomes child renderables. Paragraphs and
 * headings are {@link TextRenderable} nodes the document writes itself, with styled inline spans (bold, italic, code, links,
 * strikethrough) resolved through a native {@link SyntaxStyle} of {@code markup.*} names; code blocks are
 * {@link CodeRenderable} nodes highlighted by their fence language; lists, block quotes, rules, and tables are laid out with
 * box renderables.
 *
 * <p>{@link #content(String)} replaces the document; {@link #append(String)} streams more of it incrementally in
 * {@code O(delta)} without tearing down unchanged blocks, and {@link #finish()} ends the stream so open blocks close.
 */
public class MarkdownRenderable extends Renderable<MarkdownRenderable> {
    private static final class Shown {
        MarkdownBlock block;
        Renderable<?> root;
        /** Child container for {@code QUOTE}, {@code LIST}, and {@code ITEM}; {@code null} for leaves. */
        BoxRenderable container;
        /** For {@code CODE} blocks, updated in place as lines stream in. */
        CodeRenderable code;
        /** For {@code HTML} blocks, updated in place. */
        TextRenderable html;
        /** For {@code ITEM} blocks, the bullet/number marker text updated when list numbering/tightness changes. */
        TextRenderable bullet;
        String bulletText;
        /** For {@code TABLE} blocks, updated in place when rows or cells change. */
        TableRenderable table;

        Shown(MarkdownBlock block) {
            this.block = block;
        }
    }

    private final MarkdownDoc doc;
    private final SyntaxStyle style;
    private final List<Shown> shown = new ArrayList<>();
    private final Theme theme;
    private final BoxRenderable body;

    public MarkdownRenderable(App app) {
        this(app, "");
    }

    public MarkdownRenderable(App app, String markdown) {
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
    public MarkdownRenderable content(String markdown) {
        apply(doc.set(Objects.requireNonNullElse(markdown, "")));
        apply(doc.finish());
        return this;
    }

    /** Streams more source incrementally; unchanged earlier blocks keep their widgets. */
    public MarkdownRenderable append(String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return this;
        }
        apply(doc.append(chunk));
        return this;
    }

    /** Ends the stream: the last line is complete and every block closes. */
    public MarkdownRenderable finish() {
        apply(doc.finish());
        return this;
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

    // ---- incremental update -----------------------------------------------------------------------------------------

    private void apply(MarkdownResult result) {
        Set<Integer> dirtyLists = null;
        Set<Integer> dirtyTables = null;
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
                    int listIdx = enclosingList(entry.block);
                    if (listIdx >= 0) {
                        if (dirtyLists == null) dirtyLists = new LinkedHashSet<>();
                        dirtyLists.add(listIdx);
                    }
                    int tableIdx = enclosingTable(entry.block);
                    if (tableIdx >= 0) {
                        if (dirtyTables == null) dirtyTables = new LinkedHashSet<>();
                        dirtyTables.add(tableIdx);
                    }
                }
            }
        }

        if (result.changed() > 0) {
            boolean canReuse = removed != null;
            List<MarkdownBlock> changes = doc.readChanges();
            for (MarkdownBlock block : changes) {
                int index = block.index();
                if (index == shown.size()) {
                    Shown reused = canReuse ? takeReusable(removed, removedFrom, block) : null;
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
                    if (oldKind != block.kind()) {
                        if (isProse(oldKind) && isProse(block.kind()) && existing.root instanceof TextRenderable text) {
                            // E.g. paragraph promoted to setext heading: native doc keeps updating the bound Text node.
                            doc.bind(block.index(), text.node());
                        } else {
                            Shown replacement = buildEntry(block);
                            replace(block.parent(), existing.root, replacement.root);
                            shown.set(index, replacement);
                        }
                    } else {
                        updateInPlace(existing, block);
                    }
                }
                if (block.kind() == OpenTuiConstants.OT_MD_LIST || block.kind() == OpenTuiConstants.OT_MD_ITEM) {
                    int listIdx = block.kind() == OpenTuiConstants.OT_MD_LIST ? block.index() : enclosingList(block);
                    if (listIdx >= 0) {
                        if (dirtyLists == null) dirtyLists = new LinkedHashSet<>();
                        dirtyLists.add(listIdx);
                    }
                } else if (isTablePart(block.kind())) {
                    int tableIdx = block.kind() == OpenTuiConstants.OT_MD_TABLE ? block.index() : enclosingTable(block);
                    if (tableIdx >= 0) {
                        if (dirtyTables == null) dirtyTables = new LinkedHashSet<>();
                        dirtyTables.add(tableIdx);
                    }
                }
            }
        }

        if (removed != null) {
            for (Shown entry : removed) {
                if (entry != null && entry.root != null && !entry.root.isDestroyed()
                        && entry.block.parent() < removedFrom) {
                    entry.root.destroy();
                }
            }
        }

        if (dirtyLists != null) {
            for (int listIdx : dirtyLists) {
                if (listIdx < shown.size() && shown.get(listIdx).block.kind() == OpenTuiConstants.OT_MD_LIST) {
                    refreshList(listIdx);
                }
            }
        }
        if (dirtyTables != null) {
            for (int tableIdx : dirtyTables) {
                if (tableIdx < shown.size() && shown.get(tableIdx).block.kind() == OpenTuiConstants.OT_MD_TABLE) {
                    refreshTable(tableIdx);
                }
            }
        }
        requestRender();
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
        if (candidate == null || candidate.root == null || candidate.root.isDestroyed()
                || candidate.block.parent() != block.parent()) {
            return null;
        }
        int oldKind = candidate.block.kind();
        int newKind = block.kind();
        boolean compatible = (isProse(oldKind) && isProse(newKind))
                || (oldKind == OpenTuiConstants.OT_MD_CODE && newKind == OpenTuiConstants.OT_MD_CODE)
                || (oldKind == OpenTuiConstants.OT_MD_HTML && newKind == OpenTuiConstants.OT_MD_HTML);
        if (!compatible) {
            return null;
        }
        removed.set(slot, null);
        return candidate;
    }

    private void reuseEntry(Shown entry, MarkdownBlock block) {
        entry.block = block;
        switch (block.kind()) {
            case OpenTuiConstants.OT_MD_PARAGRAPH, OpenTuiConstants.OT_MD_HEADING -> {
                if (entry.root instanceof TextRenderable text) {
                    doc.bind(block.index(), text.node());
                }
            }
            case OpenTuiConstants.OT_MD_CODE -> updateCode(entry, block);
            case OpenTuiConstants.OT_MD_HTML -> {
                if (entry.html != null) {
                    entry.html.text(stripTrailingNewline(doc.readLeaf(block.index()).text()));
                }
            }
            default -> { }
        }
    }

    private void updateInPlace(Shown entry, MarkdownBlock block) {
        switch (block.kind()) {
            case OpenTuiConstants.OT_MD_CODE -> updateCode(entry, block);
            case OpenTuiConstants.OT_MD_HTML -> {
                if (entry.html != null) {
                    entry.html.text(stripTrailingNewline(doc.readLeaf(block.index()).text()));
                }
            }
            default -> {
                // Bound PARAGRAPH/HEADING text is updated natively by MarkdownDoc; RULE is static;
                // LIST/ITEM and TABLE parts are refreshed via dirtyLists/dirtyTables.
            }
        }
    }

    private Shown buildEntry(MarkdownBlock block) {
        App app = app();
        Shown entry = new Shown(block);
        switch (block.kind()) {
            case OpenTuiConstants.OT_MD_PARAGRAPH, OpenTuiConstants.OT_MD_HEADING -> {
                TextRenderable text = new TextRenderable(app).wrap(WrapMode.WORD).fg(theme.foreground());
                doc.bind(block.index(), text.node());
                entry.root = text;
            }
            case OpenTuiConstants.OT_MD_HTML -> {
                TextRenderable html = new TextRenderable(app, stripTrailingNewline(doc.readLeaf(block.index()).text()))
                        .fg(theme.muted()).wrap(WrapMode.WORD);
                entry.root = html;
                entry.html = html;
            }
            case OpenTuiConstants.OT_MD_CODE -> {
                String language = fenceLanguage(block);
                String text = stripTrailingNewline(doc.readLeaf(block.index()).text());
                CodeRenderable code = new CodeRenderable(app, text, language).showLineNumbers(false);
                code.focusable(false);
                code.height(Math.max(1, code.lineCount()));
                entry.code = code;
                entry.root = new BoxRenderable(app).column().bg(theme.surface()).padding(0, 1).add(code);
            }
            case OpenTuiConstants.OT_MD_RULE -> entry.root = new CustomRenderable(app, painter -> painter.drawText(
                    "─".repeat(Math.max(0, painter.width())), 0, 0, theme.border())).height(1);
            case OpenTuiConstants.OT_MD_QUOTE -> {
                BoxRenderable inner = new BoxRenderable(app).column().grow(1).gap(1);
                BoxRenderable bar = new BoxRenderable(app).width(1).bg(theme.border());
                entry.container = inner;
                entry.root = new BoxRenderable(app).row().gap(1).add(bar, inner);
            }
            case OpenTuiConstants.OT_MD_LIST -> {
                BoxRenderable column = new BoxRenderable(app).column().gap(0);
                entry.container = column;
                entry.root = column;
            }
            case OpenTuiConstants.OT_MD_ITEM -> {
                TextRenderable bullet = new TextRenderable(app, "• ").fg(theme.muted());
                bullet.shrink(0);
                BoxRenderable content = new BoxRenderable(app).column().grow(1).gap(0);
                entry.bullet = bullet;
                entry.bulletText = "• ";
                entry.container = content;
                entry.root = new BoxRenderable(app).row().add(bullet, content);
            }
            case OpenTuiConstants.OT_MD_TABLE -> {
                TableRenderable table = new TableRenderable(app).showHeader(false);
                table.focusable(false);
                entry.table = table;
                entry.root = table;
            }
            default -> {
                // OT_MD_TABLE_ROW and OT_MD_TABLE_CELL are projected into their enclosing Table widget.
            }
        }
        return entry;
    }

    private void attach(int parentIndex, Shown entry) {
        if (entry.root == null) {
            return;
        }
        BoxRenderable parent = parentContainer(parentIndex);
        if (parent != null) {
            parent.add(entry.root);
        }
    }

    private void replace(int parentIndex, Renderable<?> oldRenderable, Renderable<?> newRenderable) {
        BoxRenderable parent = parentContainer(parentIndex);
        if (parent == null) {
            if (oldRenderable != null && !oldRenderable.isDestroyed()) {
                oldRenderable.destroy();
            }
            return;
        }
        int position = oldRenderable == null ? -1 : parent.children().indexOf(oldRenderable);
        if (oldRenderable != null && !oldRenderable.isDestroyed()) {
            oldRenderable.destroy();
        }
        if (newRenderable != null) {
            if (position >= 0) {
                parent.insert(position, newRenderable);
            } else {
                parent.add(newRenderable);
            }
        }
    }

    private BoxRenderable parentContainer(int parentIndex) {
        if (parentIndex < 0) {
            return body;
        }
        return parentIndex < shown.size() ? shown.get(parentIndex).container : null;
    }

    private void updateCode(Shown entry, MarkdownBlock block) {
        if (entry.code == null) {
            return;
        }
        String language = fenceLanguage(block);
        String text = stripTrailingNewline(doc.readLeaf(block.index()).text());
        if (!text.equals(entry.code.content()) || !language.equals(entry.code.language())) {
            entry.code.code(text, language);
            entry.code.height(Math.max(1, entry.code.lineCount()));
        }
    }

    private String fenceLanguage(MarkdownBlock block) {
        String language = doc.sourceSlice(block.infoStart(), block.infoEnd()).trim();
        int space = language.indexOf(' ');
        if (space > 0) {
            language = language.substring(0, space);
        }
        if (block.has(OpenTuiConstants.OT_MD_BLOCK_MATH)) {
            language = "math";
        }
        return language;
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
            boolean anyBlank = false;
            for (Shown item : items) {
                if (item.block.has(OpenTuiConstants.OT_MD_BLOCK_BLANK_AFTER)) {
                    anyBlank = true;
                    break;
                }
            }
            tight = !anyBlank;
        }
        int gap = tight ? 0 : 1;
        if (listEntry.container != null) {
            listEntry.container.gap(gap);
        }
        int number = list.number();
        int markerWidth = ordered ? Integer.toString(number + Math.max(0, items.size() - 1)).length() + 2 : 2;
        for (Shown item : items) {
            String marker = ordered ? Cells.fit(number++ + ".", markerWidth - 1, Alignment.RIGHT) + " " : "• ";
            if (item.block.has(OpenTuiConstants.OT_MD_BLOCK_TASK)) {
                marker += item.block.has(OpenTuiConstants.OT_MD_BLOCK_CHECKED) ? "[x] " : "[ ] ";
            }
            if (item.bullet != null && !marker.equals(item.bulletText)) {
                item.bulletText = marker;
                item.bullet.text(marker);
            }
            if (item.container != null) {
                item.container.gap(gap);
            }
        }
    }

    private void refreshTable(int tableIndex) {
        Shown tableEntry = shown.get(tableIndex);
        if (tableEntry.table == null) {
            return;
        }
        List<TableRenderable.Column> columns = new ArrayList<>();
        List<List<String>> rowsBody = new ArrayList<>();
        boolean header = false;
        for (int j = tableIndex + 1; j < shown.size(); j++) {
            MarkdownBlock row = shown.get(j).block;
            if (row.parent() < tableIndex) {
                break;
            }
            if (row.parent() != tableIndex || row.kind() != OpenTuiConstants.OT_MD_TABLE_ROW) {
                continue;
            }
            List<MarkdownBlock> rowCells = new ArrayList<>();
            List<String> cells = new ArrayList<>();
            for (int k = j + 1; k < shown.size(); k++) {
                MarkdownBlock cell = shown.get(k).block;
                if (cell.parent() < row.index()) {
                    break;
                }
                if (cell.parent() == row.index()) {
                    rowCells.add(cell);
                    cells.add(stripTrailingNewline(doc.readLeaf(cell.index()).text()).replace('\n', ' '));
                }
            }
            if (row.has(OpenTuiConstants.OT_MD_BLOCK_HEADER) && columns.isEmpty()) {
                header = true;
                for (int i = 0; i < rowCells.size(); i++) {
                    MarkdownBlock cell = rowCells.get(i);
                    boolean left = cell.has(OpenTuiConstants.OT_MD_BLOCK_ALIGN_LEFT);
                    boolean right = cell.has(OpenTuiConstants.OT_MD_BLOCK_ALIGN_RIGHT);
                    Alignment align = left && right ? Alignment.CENTER : right ? Alignment.RIGHT : Alignment.LEFT;
                    columns.add(new TableRenderable.Column(cells.get(i), new TableRenderable.Auto(), align));
                }
            } else {
                rowsBody.add(cells);
            }
        }
        if (columns.isEmpty() && !rowsBody.isEmpty()) {
            for (int i = 0; i < rowsBody.getFirst().size(); i++) {
                columns.add(new TableRenderable.Column("", new TableRenderable.Auto(), Alignment.LEFT));
            }
        }
        tableEntry.table.columns(columns).rows(rowsBody).showHeader(header);
        tableEntry.table.height(rowsBody.size() + (header ? 1 : 0));
    }

    private int enclosingList(MarkdownBlock block) {
        int parent = block.parent();
        while (parent >= 0 && parent < shown.size()) {
            MarkdownBlock candidate = shown.get(parent).block;
            if (candidate.kind() == OpenTuiConstants.OT_MD_LIST) {
                return parent;
            }
            parent = candidate.parent();
        }
        return -1;
    }

    private int enclosingTable(MarkdownBlock block) {
        int parent = block.parent();
        while (parent >= 0 && parent < shown.size()) {
            MarkdownBlock candidate = shown.get(parent).block;
            if (candidate.kind() == OpenTuiConstants.OT_MD_TABLE) {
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
        shown.clear();
        doc.close();
        style.close();
    }
}
