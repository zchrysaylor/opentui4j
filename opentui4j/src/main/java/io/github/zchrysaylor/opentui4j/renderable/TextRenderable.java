package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.TextInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.TextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.List;
import java.util.Objects;

/** Text, plain or styled spans, over a native text node that measures and wraps it. */
public class TextRenderable extends Renderable<TextRenderable> {
    private TextOptions options;
    private String content = "";
    private List<Span> spans;
    private boolean selectable = true;
    private Color selectionFg;
    private Color selectionBg;

    public TextRenderable(App app) {
        this(app, "");
    }

    public TextRenderable(App app, String content) {
        super(app, NodeKind.TEXT);
        options = TextOptions.DEFAULT.withFg(app.theme().foreground());
        node().setTextOptions(options);
        text(content);
    }

    public TextRenderable(App app, List<Span> spans) {
        this(app, "");
        spans(spans);
    }

    /** Replaces the content with plain text. */
    public TextRenderable text(String content) {
        this.content = Objects.requireNonNullElse(content, "");
        this.spans = null;
        node().setText(this.content);
        return rendered();
    }

    /** Alias for {@link #text(String)}, matching {@code @opentui/core}'s {@code content}. */
    public TextRenderable content(String content) {
        return text(content);
    }

    /** Replaces the content with styled spans. */
    public TextRenderable spans(List<Span> spans) {
        this.spans = List.copyOf(spans);
        StringBuilder text = new StringBuilder();
        for (Span span : this.spans) {
            text.append(span.text());
        }
        this.content = text.toString();
        node().setSpans(this.spans);
        return rendered();
    }

    public TextRenderable spans(Span... spans) {
        return spans(List.of(spans));
    }

    /** The plain text content. */
    public String content() {
        return content;
    }

    /** The spans set last, or {@code null} for plain text. */
    public List<Span> spanList() {
        return spans;
    }

    /** Alias for {@link #spanList()}. */
    public List<Span> spans() {
        return spans;
    }

    public TextOptions textOptions() {
        return options;
    }

    private TextRenderable options(TextOptions value) {
        options = value;
        node().setTextOptions(options);
        return rendered();
    }

    /** The color of text without a span color. */
    public TextRenderable fg(Color color) {
        return options(options.withFg(color));
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public TextRenderable textColor(Color color) {
        return fg(color);
    }

    /** The background of text without a span background. */
    public TextRenderable textBg(Color color) {
        return options(options.withBg(color));
    }

    /** Sets selection highlight background color (defaults to the app theme when unset). */
    public TextRenderable selectionBg(Color color) {
        this.selectionBg = color;
        return rendered();
    }

    /** Sets selection highlight foreground color (defaults to the app theme when unset). */
    public TextRenderable selectionFg(Color color) {
        this.selectionFg = color;
        return rendered();
    }

    /** Sets both selection highlight colors (defaults to the app theme when {@code null}). */
    public TextRenderable selectionColors(SelectionColors colors) {
        this.selectionFg = colors == null ? null : colors.fg();
        this.selectionBg = colors == null ? null : colors.bg();
        return rendered();
    }

    public TextRenderable attributes(Attributes attributes) {
        return options(options.withAttributes(attributes));
    }

    private TextRenderable addAttributes(Attributes more) {
        return attributes(Attributes.of(options.attributes(), more));
    }

    public TextRenderable bold() {
        return addAttributes(Attributes.BOLD);
    }

    public TextRenderable italic() {
        return addAttributes(Attributes.ITALIC);
    }

    public TextRenderable underline() {
        return addAttributes(Attributes.UNDERLINE);
    }

    public TextRenderable dim() {
        return addAttributes(Attributes.DIM);
    }

    /** Sets text wrapping mode, matching {@code @opentui/core}'s {@code wrapMode}. */
    public TextRenderable wrapMode(WrapMode mode) {
        return options(options.withWrap(mode));
    }

    /** Alias for {@link #wrapMode(WrapMode)}. */
    public TextRenderable wrap(WrapMode mode) {
        return wrapMode(mode);
    }

    /** Truncates lines that do not fit instead of overflowing. */
    public TextRenderable truncate(boolean truncate) {
        return options(options.withTruncate(truncate));
    }

    public TextRenderable align(Alignment alignment) {
        return options(options.withAlign(alignment));
    }

    /** Whether mouse selection may select this text. */
    public TextRenderable selectable(boolean selectable) {
        this.selectable = selectable;
        return this;
    }

    @Override
    public boolean isSelectable() {
        return selectable;
    }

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
        Theme theme = app().theme();
        SelectionColors colors = new SelectionColors(
                selectionFg != null ? selectionFg : theme.selectionForeground(),
                selectionBg != null ? selectionBg : theme.selection());
        boolean changed = extend
                ? node().updateTextSelection(ax, ay, fx, fy, unit, colors)
                : node().setTextSelection(ax, ay, fx, fy, unit, colors);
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

    /** Native measurements of the text. */
    public TextInfo textInfo() {
        return node().textInfo();
    }
}
