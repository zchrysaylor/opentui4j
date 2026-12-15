package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.layout.Rect;
import io.opentui.nativeapi.NodeKind;
import io.opentui.nativeapi.SelectionColors;
import io.opentui.nativeapi.SelectionUnit;
import io.opentui.nativeapi.TextInfo;
import io.opentui.nativeapi.TextOptions;
import io.opentui.nativeapi.WrapMode;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.style.Span;
import io.opentui.theme.Theme;
import java.util.List;
import java.util.Objects;

/** Text, plain or styled spans, over a native text node that measures and wraps it. */
public class Text extends Widget<Text> {
    private TextOptions options;
    private String content = "";
    private List<Span> spans;
    private boolean selectable = true;

    public Text(App app) {
        this(app, "");
    }

    public Text(App app, String content) {
        super(app, NodeKind.TEXT);
        options = TextOptions.DEFAULT.withFg(app.theme().foreground());
        node().setTextOptions(options);
        text(content);
    }

    public Text(App app, List<Span> spans) {
        this(app, "");
        spans(spans);
    }

    /** Replaces the content with plain text. */
    public Text text(String content) {
        this.content = Objects.requireNonNullElse(content, "");
        this.spans = null;
        node().setText(this.content);
        return rendered();
    }

    /** Replaces the content with styled spans. */
    public Text spans(List<Span> spans) {
        this.spans = List.copyOf(spans);
        StringBuilder text = new StringBuilder();
        for (Span span : this.spans) {
            text.append(span.text());
        }
        this.content = text.toString();
        node().setSpans(this.spans);
        return rendered();
    }

    public Text spans(Span... spans) {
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

    public TextOptions textOptions() {
        return options;
    }

    private Text options(TextOptions value) {
        options = value;
        node().setTextOptions(options);
        return rendered();
    }

    /** The color of text without a span color. */
    public Text fg(Color color) {
        return options(options.withFg(color));
    }

    /** The background of text without a span background. */
    public Text textBg(Color color) {
        return options(options.withBg(color));
    }

    public Text attributes(Attributes attributes) {
        return options(options.withAttributes(attributes));
    }

    private Text addAttributes(Attributes more) {
        return attributes(Attributes.of(options.attributes(), more));
    }

    public Text bold() {
        return addAttributes(Attributes.BOLD);
    }

    public Text italic() {
        return addAttributes(Attributes.ITALIC);
    }

    public Text underline() {
        return addAttributes(Attributes.UNDERLINE);
    }

    public Text dim() {
        return addAttributes(Attributes.DIM);
    }

    public Text wrap(WrapMode mode) {
        return options(options.withWrap(mode));
    }

    /** Truncates lines that do not fit instead of overflowing. */
    public Text truncate(boolean truncate) {
        return options(options.withTruncate(truncate));
    }

    public Text align(Alignment alignment) {
        return options(options.withAlign(alignment));
    }

    /** Whether mouse selection may select this text. */
    public Text selectable(boolean selectable) {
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
        Rect rect = layout();
        int ax = anchorX - rect.x();
        int ay = anchorY - rect.y();
        int fx = focusX - rect.x();
        int fy = focusY - rect.y();
        Theme theme = app().theme();
        SelectionColors colors = new SelectionColors(theme.selectionForeground(), theme.selection());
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
