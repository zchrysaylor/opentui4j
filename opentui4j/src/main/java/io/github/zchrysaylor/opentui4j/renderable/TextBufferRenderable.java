package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.TextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Shared base of renderables that show wrapped text: its default colors and attributes, wrapping, tab indicators,
 * selection colors, and line information. The {@code String} colors are those {@link Color#parse(String)} reads.
 *
 * <p>The text options go to a {@link NodeKind#TEXT} node by themselves. A subclass over another kind of node overrides
 * {@link #applyTextOptions(TextOptions)}, and applies the initial {@link #textOptions()} itself.
 *
 * @param <SELF> the concrete renderable type, returned by the fluent setters
 */
public abstract class TextBufferRenderable<SELF extends TextBufferRenderable<SELF>> extends Renderable<SELF>
        implements LineInfoProvider {
    private final Map<HandlerId, Runnable> lineInfoListeners = new LinkedHashMap<>();
    private TextOptions options;
    private boolean selectable = true;
    private Color selectionBg;
    private Color selectionFg;

    /** Starts with the theme's foreground and {@link TextOptions#DEFAULT}. */
    protected TextBufferRenderable(App app, NodeKind kind) {
        super(app, kind);
        options = TextOptions.DEFAULT.withFg(app.theme().foreground());
        if (kind == NodeKind.TEXT) {
            node().setTextOptions(options);
        }
    }

    // ---- text options -----------------------------------------------------------------------------------------------

    public TextOptions textOptions() {
        return options;
    }

    /** Applies changed options to the native text. */
    protected void applyTextOptions(TextOptions options) {
        node().setTextOptions(options);
    }

    private SELF options(TextOptions value) {
        applyTextOptions(value);
        options = value;
        return rendered();
    }

    private SELF relayout(TextOptions value) {
        options(value);
        fireLineInfoChange();
        return self();
    }

    /** The color of text without a span color. */
    public SELF fg(Color color) {
        return options(options.withFg(color));
    }

    public SELF fg(String color) {
        return fg(Color.parse(color));
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public SELF textColor(Color color) {
        return fg(color);
    }

    public SELF textColor(String color) {
        return fg(color);
    }

    /** The background of text without a span background. */
    public SELF textBg(Color color) {
        return options(options.withBg(color));
    }

    public SELF textBg(String color) {
        return textBg(Color.parse(color));
    }

    /** Replaces the attributes of the whole text. */
    public SELF attributes(Attributes attributes) {
        return options(options.withAttributes(attributes));
    }

    private SELF addAttributes(Attributes more) {
        return attributes(options.attributes().or(more));
    }

    public SELF bold() {
        return addAttributes(Attributes.BOLD);
    }

    public SELF italic() {
        return addAttributes(Attributes.ITALIC);
    }

    public SELF underline() {
        return addAttributes(Attributes.UNDERLINE);
    }

    public SELF dim() {
        return addAttributes(Attributes.DIM);
    }

    public SELF strikethrough() {
        return addAttributes(Attributes.STRIKETHROUGH);
    }

    public SELF inverse() {
        return addAttributes(Attributes.INVERSE);
    }

    public SELF blink() {
        return addAttributes(Attributes.BLINK);
    }

    public SELF hidden() {
        return addAttributes(Attributes.HIDDEN);
    }

    /** Sets text wrapping mode, matching {@code @opentui/core}'s {@code wrapMode}. */
    public SELF wrapMode(WrapMode mode) {
        return relayout(options.withWrap(mode));
    }

    /** Alias for {@link #wrapMode(WrapMode)}. */
    public SELF wrap(WrapMode mode) {
        return wrapMode(mode);
    }

    /** Truncates lines that do not fit instead of overflowing. */
    public SELF truncate(boolean truncate) {
        return relayout(options.withTruncate(truncate));
    }

    public SELF align(Alignment alignment) {
        return options(options.withAlign(alignment));
    }

    /** Draws the first character of {@code indicator} where tabs start, or nothing with {@code null} or no character. */
    public SELF tabIndicator(String indicator) {
        return tabIndicator(indicator == null || indicator.isEmpty() ? 0 : indicator.codePointAt(0));
    }

    /** Draws a code point where tabs start, or nothing with 0. */
    public SELF tabIndicator(int codePoint) {
        return tab(codePoint, options.tabColor());
    }

    /** The tab indicator's color, or the text's with {@code null}. */
    public SELF tabIndicatorColor(Color color) {
        return tab(options.tabIndicator(), color);
    }

    public SELF tabIndicatorColor(String color) {
        return tabIndicatorColor(color == null ? null : Color.parse(color));
    }

    private SELF tab(int indicator, Color color) {
        return options(new TextOptions(options.fg(), options.bg(), options.attributes(), options.wrap(),
                options.truncate(), options.firstLineOffset(), options.scrollX(), options.scrollY(), indicator, color,
                options.align()));
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    /** Whether mouse selection may select this text. */
    public SELF selectable(boolean selectable) {
        this.selectable = selectable;
        return self();
    }

    @Override
    public boolean isSelectable() {
        return selectable;
    }

    /** The background of selected text, or the app's ({@link App#selectionBg()}) with {@code null}. */
    public SELF selectionBg(Color color) {
        selectionBg = color;
        return rendered();
    }

    public SELF selectionBg(String color) {
        return selectionBg(color == null ? null : Color.parse(color));
    }

    /** The color of selected text, or the app's ({@link App#selectionFg()}) with {@code null}. */
    public SELF selectionFg(Color color) {
        selectionFg = color;
        return rendered();
    }

    public SELF selectionFg(String color) {
        return selectionFg(color == null ? null : Color.parse(color));
    }

    /** Sets both selection colors; {@code null} takes the app's. */
    public SELF selectionColors(SelectionColors colors) {
        return selectionFg(colors == null ? null : colors.fg()).selectionBg(colors == null ? null : colors.bg());
    }

    /** The colors to select with: this renderable's own, else the app's. */
    protected final SelectionColors effectiveSelectionColors() {
        return new SelectionColors(selectionFg != null ? selectionFg : app().selectionFg(),
                selectionBg != null ? selectionBg : app().selectionBg());
    }

    // ---- line information -------------------------------------------------------------------------------------------

    @Override
    public int scrollY() {
        return (int) options.scrollY();
    }

    /** Runs {@code listener} when the text, its wrapping, or the laid-out size changes. */
    @Override
    public HandlerId addLineInfoChangeListener(Runnable listener) {
        Objects.requireNonNull(listener, "listener");
        HandlerId id = HandlerId.next();
        lineInfoListeners.put(id, listener);
        addHooks(Hooks.RESIZE);
        return id;
    }

    @Override
    public boolean removeLineInfoChangeListener(HandlerId id) {
        return lineInfoListeners.remove(id) != null;
    }

    /** Tells the listeners that {@link #lineInfo()}, a line count, or the scroll offset may have changed. */
    protected final void fireLineInfoChange() {
        for (Runnable listener : List.copyOf(lineInfoListeners.values())) {
            listener.run();
        }
    }

    /** Overrides must call this, so that the line information listeners hear of a new size. */
    @Override
    protected void handleResize(Cx cx, int width, int height) {
        fireLineInfoChange();
    }
}
