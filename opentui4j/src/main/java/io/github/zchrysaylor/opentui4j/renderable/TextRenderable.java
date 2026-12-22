package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.TextInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.VisualLine;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import java.util.List;
import java.util.Objects;

/**
 * Text, plain or styled spans, over a native text node that measures and wraps it.
 *
 * <p>The text can also be composed from {@link TextNodeRenderable}s: {@link #add(TextNodeRenderable)} and the other tree
 * methods edit {@link #textNode()}, which starts with the content set before. Changes in the tree reach the screen with
 * the next frame. Setting the content replaces the tree's children and clears its root's style.
 */
public class TextRenderable extends TextBufferRenderable<TextRenderable> {
    private String content = "";
    private List<Span> spans;
    /** The tree the content comes from, or {@code null} until something asks for it. */
    private TextNodeRenderable textNode;

    public TextRenderable(App app) {
        this(app, "");
    }

    public TextRenderable(App app, String content) {
        super(app, NodeKind.TEXT);
        text(content);
    }

    public TextRenderable(App app, List<Span> spans) {
        this(app, "");
        spans(spans);
    }

    public TextRenderable(App app, StyledText content) {
        this(app, content.chunks());
    }

    // ---- content ----------------------------------------------------------------------------------------------------

    /** Replaces the content with plain text. */
    public TextRenderable text(String content) {
        setContent(Objects.requireNonNullElse(content, ""), null, true);
        return this;
    }

    /** Alias for {@link #text(String)}, matching {@code @opentui/core}'s {@code content}. */
    public TextRenderable content(String content) {
        return text(content);
    }

    /** Replaces the content with styled text. */
    public TextRenderable content(StyledText content) {
        return spans(content.chunks());
    }

    /** Replaces the content with styled spans. */
    public TextRenderable spans(List<Span> spans) {
        setSpans(spans, true);
        return this;
    }

    public TextRenderable spans(Span... spans) {
        return spans(List.of(spans));
    }

    private void setSpans(List<Span> value, boolean resetTree) {
        StyledText text = new StyledText(value);
        setContent(text.plainText(), text.chunks(), resetTree);
    }

    private void setContent(String text, List<Span> styled, boolean resetTree) {
        if (styled == null) {
            node().setText(text);
        } else {
            node().setSpans(styled);
        }
        content = text;
        spans = styled;
        if (resetTree) {
            resetTextNode();
        }
        requestRender();
        fireLineInfoChange();
    }

    /** The plain text content. */
    public String content() {
        flushTextNode();
        return content;
    }

    /** The spans set last, or {@code null} for plain text. */
    public List<Span> spanList() {
        flushTextNode();
        return spans;
    }

    /** Alias for {@link #spanList()}. */
    public List<Span> spans() {
        return spanList();
    }

    @Override
    public TextRenderable attributes(Attributes attributes) {
        super.attributes(attributes);
        if (textNode != null) {
            // The tree's spans carry the attributes they inherited.
            textNode.markDirty();
        }
        return this;
    }

    // ---- text nodes -------------------------------------------------------------------------------------------------

    /** The root of the text's node tree. Its style applies to the whole text. */
    public TextNodeRenderable textNode() {
        if (textNode == null) {
            textNode = new TextNodeRenderable();
            resetTextNode();
        }
        return textNode;
    }

    /** Makes the tree hold the current content, without counting as a change of the tree. */
    private void resetTextNode() {
        if (textNode == null) {
            return;
        }
        textNode.onDirty(null);
        textNode.clear().style(Style.empty());
        if (spans != null) {
            textNode.add(new StyledText(spans));
        } else if (!content.isEmpty()) {
            textNode.add(content);
        }
        textNode.clearDirty();
        app().unregisterLifecyclePass(this);
        textNode.onDirty(() -> {
            if (!isDestroyed()) {
                app().registerLifecyclePass(this);
                requestRender();
            }
        });
    }

    private void flushTextNode() {
        if (textNode == null || !textNode.isDirty() || isDestroyed() || app().isClosed()) {
            return;
        }
        app().unregisterLifecyclePass(this);
        List<Span> composed = textNode.toSpans(Style.empty().attributes(textOptions().attributes()));
        textNode.clearDirty();
        setSpans(composed, false);
    }

    @Override
    protected void onDestroy() {
        if (textNode != null) {
            textNode.onDirty(null);
            textNode.clear();
        }
        super.onDestroy();
    }

    @Override
    protected void handleLifecyclePass(Cx cx) {
        flushTextNode();
    }

    /** Appends text to {@link #textNode()}. */
    public TextRenderable add(String text) {
        textNode().add(text);
        return this;
    }

    /** Appends a node to {@link #textNode()}, moving it from its previous parent. */
    public TextRenderable add(TextNodeRenderable node) {
        textNode().add(node);
        return this;
    }

    public TextRenderable add(Span span) {
        textNode().add(span);
        return this;
    }

    public TextRenderable add(StyledText text) {
        textNode().add(text);
        return this;
    }

    /**
     * Inserts text before a child node of {@link #textNode()}; so for the other overloads.
     *
     * @throws IllegalArgumentException if {@code anchor} is not a child node
     */
    public TextRenderable insertBefore(String text, TextNodeRenderable anchor) {
        textNode().insertBefore(text, anchor);
        return this;
    }

    public TextRenderable insertBefore(TextNodeRenderable node, TextNodeRenderable anchor) {
        textNode().insertBefore(node, anchor);
        return this;
    }

    public TextRenderable insertBefore(Span span, TextNodeRenderable anchor) {
        textNode().insertBefore(span, anchor);
        return this;
    }

    public TextRenderable insertBefore(StyledText text, TextNodeRenderable anchor) {
        textNode().insertBefore(text, anchor);
        return this;
    }

    /** Detaches a child node of {@link #textNode()}. Does nothing if {@code node} is not one. */
    public TextRenderable remove(TextNodeRenderable node) {
        textNode().remove(node);
        return this;
    }

    /** Removes all text and text nodes. */
    public TextRenderable clear() {
        return text("");
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    @Override
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {
        if (isDestroyed() || app().isClosed()) {
            return;
        }
        Rect rect = layout(Observation.CONTENT);
        int ax = anchorX - rect.x();
        int ay = anchorY - rect.y();
        int fx = focusX - rect.x();
        int fy = focusY - rect.y();
        boolean changed = extend
                ? node().updateTextSelection(ax, ay, fx, fy, unit, effectiveSelectionColors())
                : node().setTextSelection(ax, ay, fx, fy, unit, effectiveSelectionColors());
        if (changed) {
            requestRender();
        }
    }

    @Override
    public void dispatchClearSelection() {
        if (!isDestroyed() && !app().isClosed() && node().resetTextSelection()) {
            requestRender();
        }
    }

    @Override
    public String selectedText() {
        if (isDestroyed() || app().isClosed() || !node().hasTextSelection()) {
            return null;
        }
        return node().getSelectedText();
    }

    // ---- line information -------------------------------------------------------------------------------------------

    /** Native measurements of the text. */
    public TextInfo textInfo() {
        flushTextNode();
        return node().textInfo();
    }

    @Override
    public int lineCount() {
        return textInfo().lineCount();
    }

    @Override
    public int virtualLineCount() {
        return textInfo().virtualLineCount();
    }

    @Override
    public LineInfo lineInfo() {
        List<VisualLine> lines = visualLines(0, Integer.MAX_VALUE);
        int[] widths = lines.stream().mapToInt(VisualLine::width).toArray();
        int widest = 0;
        for (int width : widths) {
            widest = Math.max(widest, width);
        }
        return new LineInfo(lines.stream().mapToInt(VisualLine::startColumn).toArray(), widths, widest,
                lines.stream().mapToInt(VisualLine::sourceLine).toArray(),
                lines.stream().mapToInt(VisualLine::wrapIndex).toArray());
    }

    @Override
    public int[] getLineSources(int startLine, int lineCount) {
        return visualLines(Math.max(0, startLine), Math.max(0, lineCount)).stream()
                .mapToInt(VisualLine::sourceLine).toArray();
    }

    private List<VisualLine> visualLines(int first, int max) {
        flushTextNode();
        return node().textLines(first, max);
    }
}
