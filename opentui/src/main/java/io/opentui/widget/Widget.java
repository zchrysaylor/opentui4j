package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.app.Handlers;
import io.opentui.input.KeyEvent;
import io.opentui.input.MouseEvent;
import io.opentui.layout.Align;
import io.opentui.layout.BoxSizing;
import io.opentui.layout.Display;
import io.opentui.layout.Edge;
import io.opentui.layout.FlexDirection;
import io.opentui.layout.Gutter;
import io.opentui.layout.Justify;
import io.opentui.layout.LayoutMode;
import io.opentui.layout.LayoutProperty;
import io.opentui.layout.Length;
import io.opentui.layout.Overflow;
import io.opentui.layout.PositionType;
import io.opentui.layout.Rect;
import io.opentui.layout.Wrap;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.Node;
import io.opentui.nativeapi.NodeKind;
import io.opentui.nativeapi.Paint;
import io.opentui.nativeapi.SelectionUnit;
import io.opentui.style.BorderStyle;
import io.opentui.style.Color;
import io.opentui.style.Sides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 * A retained widget: a native scene {@link Node} in its {@link App}, with a place in the widget tree, layout and paint
 * properties, focus, and event handlers. Setters return the widget itself, so they chain.
 *
 * <p>Widgets belong to the app's event loop thread. Subclasses add built-in behavior by overriding the protected
 * {@code handle*} hooks; a hook returning {@code true} handles the event, which then stops propagating.
 *
 * @param <SELF> the concrete widget type, returned by the fluent setters
 */
public abstract class Widget<SELF extends Widget<SELF>> {

    /** Called when a widget's laid-out size changes. */
    @FunctionalInterface
    public interface ResizeListener {
        void onResize(Cx cx, int width, int height);
    }

    private final App app;
    private final Node node;
    private final int num;
    private Widget<?> parent;
    private final List<Widget<?>> children = new ArrayList<>();
    private Paint paint = Paint.DEFAULT;
    private Hooks hooks = Hooks.NONE;
    private Display display = Display.FLEX;
    private boolean visible = true;
    private boolean focusable;
    private boolean borderColorSet;
    private boolean destroyed;
    private String id;

    private final Handlers<KeyEvent> keyHandlers = new Handlers<>();
    private final Handlers<MouseEvent> mouseHandlers = new Handlers<>();
    private final Handlers<String> pasteHandlers = new Handlers<>();
    private final Handlers<Boolean> focusHandlers = new Handlers<>();
    private final Handlers<Boolean> hoverHandlers = new Handlers<>();
    private final Handlers<int[]> resizeHandlers = new Handlers<>();

    /** Creates a widget over a new native node of {@code kind}, registered with {@code app} for hit tests. */
    protected Widget(App app, NodeKind kind) {
        this.app = Objects.requireNonNull(app, "app");
        this.num = app.allocateNum();
        this.node = Node.create(app.session(), kind, num);
        app.register(this);
    }

    @SuppressWarnings("unchecked")
    protected final SELF self() {
        return (SELF) this;
    }

    public final App app() {
        return app;
    }

    /** The native node. Changing it directly bypasses the widget's own state. */
    public final Node node() {
        return node;
    }

    /** The node's public number, which hit tests report. */
    public final int num() {
        return num;
    }

    public SELF id(String id) {
        this.id = id;
        return self();
    }

    public String id() {
        return id;
    }

    /** Marks the frame dirty so the app paints again. */
    protected final void requestRender() {
        if (!destroyed) {
            app.requestRender();
        }
    }

    /** Requests a render and returns this widget, for setters. */
    final SELF rendered() {
        requestRender();
        return self();
    }

    private void checkLive() {
        if (destroyed) {
            throw new IllegalStateException("widget is destroyed");
        }
    }

    // ---- layout -----------------------------------------------------------------------------------------------------

    /** Sets layout properties on the node and requests a render. */
    public SELF layout(LayoutProperty... properties) {
        checkLive();
        if (app.isClosed()) {
            return self();
        }
        node.setLayout(properties);
        return rendered();
    }

    public SELF width(float cells) {
        return layout(LayoutProperty.width(cells));
    }

    public SELF width(Length length) {
        return layout(LayoutProperty.width(length));
    }

    public SELF widthPercent(float percent) {
        return width(Length.percent(percent));
    }

    public SELF widthAuto() {
        return width(Length.AUTO);
    }

    public SELF height(float cells) {
        return layout(LayoutProperty.height(cells));
    }

    public SELF height(Length length) {
        return layout(LayoutProperty.height(length));
    }

    public SELF heightPercent(float percent) {
        return height(Length.percent(percent));
    }

    public SELF heightAuto() {
        return height(Length.AUTO);
    }

    public SELF size(float width, float height) {
        return width(width).height(height);
    }

    public SELF minWidth(float cells) {
        return layout(LayoutProperty.minWidth(cells));
    }

    public SELF minWidth(Length length) {
        return layout(LayoutProperty.minWidth(length));
    }

    public SELF minHeight(float cells) {
        return layout(LayoutProperty.minHeight(cells));
    }

    public SELF minHeight(Length length) {
        return layout(LayoutProperty.minHeight(length));
    }

    public SELF maxWidth(float cells) {
        return layout(LayoutProperty.maxWidth(cells));
    }

    public SELF maxWidth(Length length) {
        return layout(LayoutProperty.maxWidth(length));
    }

    public SELF maxHeight(float cells) {
        return layout(LayoutProperty.maxHeight(cells));
    }

    public SELF maxHeight(Length length) {
        return layout(LayoutProperty.maxHeight(length));
    }

    public SELF flex(float value) {
        return layout(LayoutProperty.flex(value));
    }

    /** Takes a share of free space; a positive factor also sets the basis to zero, as the Rust binding does. */
    public SELF grow(float factor) {
        return layout(LayoutProperty.flexGrow(factor), LayoutProperty.flexBasis(factor > 0 ? Length.cells(0) : Length.AUTO));
    }

    public SELF shrink(float factor) {
        return layout(LayoutProperty.flexShrink(factor));
    }

    public SELF basis(Length length) {
        return layout(LayoutProperty.flexBasis(length));
    }

    public SELF basis(float cells) {
        return layout(LayoutProperty.flexBasis(cells));
    }

    public SELF aspectRatio(float ratio) {
        return layout(LayoutProperty.aspectRatio(ratio));
    }

    public SELF flexDirection(FlexDirection direction) {
        return layout(LayoutProperty.flexDirection(direction));
    }

    /** Lays children out left to right. */
    public SELF row() {
        return flexDirection(FlexDirection.ROW);
    }

    /** Lays children out top to bottom. */
    public SELF column() {
        return flexDirection(FlexDirection.COLUMN);
    }

    public SELF justify(Justify justify) {
        return layout(LayoutProperty.justifyContent(justify));
    }

    public SELF alignItems(Align align) {
        return layout(LayoutProperty.alignItems(align));
    }

    public SELF alignSelf(Align align) {
        return layout(LayoutProperty.alignSelf(align));
    }

    public SELF alignContent(Align align) {
        return layout(LayoutProperty.alignContent(align));
    }

    public SELF wrap(Wrap wrap) {
        return layout(LayoutProperty.flexWrap(wrap));
    }

    public SELF overflow(Overflow overflow) {
        return layout(LayoutProperty.overflow(overflow));
    }

    /** Sets the display mode. {@link #visible(boolean)} uses {@link Display#NONE} and restores this value. */
    public SELF display(Display display) {
        Objects.requireNonNull(display, "display");
        if (display == Display.NONE) {
            return visible(false);
        }
        this.display = display;
        if (visible) {
            layout(LayoutProperty.display(display));
        }
        return self();
    }

    public SELF boxSizing(BoxSizing sizing) {
        return layout(LayoutProperty.boxSizing(sizing));
    }

    public SELF layoutMode(LayoutMode mode) {
        return layout(LayoutProperty.layoutMode(mode));
    }

    public SELF positionType(PositionType type) {
        return layout(LayoutProperty.positionType(type));
    }

    /** Takes the widget out of the flex flow; place it with {@link #top}, {@link #left}, and the other offsets. */
    public SELF absolute() {
        return positionType(PositionType.ABSOLUTE);
    }

    public SELF relative() {
        return positionType(PositionType.RELATIVE);
    }

    public SELF top(Length length) {
        return layout(LayoutProperty.position(Edge.TOP, length));
    }

    public SELF top(float cells) {
        return top(Length.cells(cells));
    }

    public SELF right(Length length) {
        return layout(LayoutProperty.position(Edge.RIGHT, length));
    }

    public SELF right(float cells) {
        return right(Length.cells(cells));
    }

    public SELF bottom(Length length) {
        return layout(LayoutProperty.position(Edge.BOTTOM, length));
    }

    public SELF bottom(float cells) {
        return bottom(Length.cells(cells));
    }

    public SELF left(Length length) {
        return layout(LayoutProperty.position(Edge.LEFT, length));
    }

    public SELF left(float cells) {
        return left(Length.cells(cells));
    }

    public SELF margin(float cells) {
        return margin(Edge.ALL, Length.cells(cells));
    }

    /** Vertical, then horizontal margin. */
    public SELF margin(float vertical, float horizontal) {
        return layout(LayoutProperty.margin(Edge.VERTICAL, vertical), LayoutProperty.margin(Edge.HORIZONTAL, horizontal));
    }

    public SELF margin(Edge edge, Length length) {
        return layout(LayoutProperty.margin(edge, length));
    }

    public SELF margin(Edge edge, float cells) {
        return margin(edge, Length.cells(cells));
    }

    public SELF padding(float cells) {
        return padding(Edge.ALL, Length.cells(cells));
    }

    /** Vertical, then horizontal padding. */
    public SELF padding(float vertical, float horizontal) {
        return layout(LayoutProperty.padding(Edge.VERTICAL, vertical),
                LayoutProperty.padding(Edge.HORIZONTAL, horizontal));
    }

    public SELF padding(Edge edge, Length length) {
        return layout(LayoutProperty.padding(edge, length));
    }

    public SELF padding(Edge edge, float cells) {
        return padding(edge, Length.cells(cells));
    }

    public SELF gap(float cells) {
        return layout(LayoutProperty.gap(Gutter.ALL, cells));
    }

    /** Space between rows: between children of a column, or between wrapped lines of a row. */
    public SELF rowGap(float cells) {
        return layout(LayoutProperty.gap(Gutter.ROW, cells));
    }

    /** Space between columns: between children of a row, or between wrapped lines of a column. */
    public SELF columnGap(float cells) {
        return layout(LayoutProperty.gap(Gutter.COLUMN, cells));
    }

    // ---- paint ------------------------------------------------------------------------------------------------------

    /** The paint properties as last set. */
    public final Paint paint() {
        return paint;
    }

    /** Replaces the paint properties. */
    protected final SELF setPaint(Paint value) {
        checkLive();
        paint = Objects.requireNonNull(value, "paint");
        if (app.isClosed()) {
            return self();
        }
        node.setPaint(paint);
        return rendered();
    }

    /** Fills the widget's area with {@code color}. */
    public SELF bg(Color color) {
        return setPaint(paint.withFill(true).withBackground(color));
    }

    public SELF fill(boolean fill) {
        return setPaint(paint.withFill(fill));
    }

    /** Draws a border on every side, in the theme's border color unless {@link #borderColor} set one. */
    public SELF border(BorderStyle style) {
        return border(Sides.ALL, style);
    }

    public SELF border(Sides sides, BorderStyle style) {
        Paint next = paint.withBorder(sides).withBorderStyle(style);
        if (!borderColorSet) {
            next = next.withBorderColor(app.theme().border());
        }
        return setPaint(next);
    }

    /** Draws a single-line border on every side. */
    public SELF border() {
        return border(BorderStyle.SINGLE);
    }

    public SELF borderColor(Color color) {
        borderColorSet = true;
        return setPaint(paint.withBorderColor(color));
    }

    /** The border color while this widget or a descendant has focus. */
    public SELF focusedBorderColor(Color color) {
        return setPaint(paint.withFocusable(true).withFocusedBorderColor(color));
    }

    public SELF noBorder() {
        return setPaint(paint.withBorder(Sides.NONE));
    }

    public SELF opacity(float opacity) {
        return setPaint(paint.withOpacity(opacity));
    }

    public SELF zIndex(int zIndex) {
        return setPaint(paint.withZIndex(zIndex));
    }

    public SELF translate(double x, double y) {
        return setPaint(paint.withTranslate(x, y));
    }

    /** Registered frame hooks. */
    public final Hooks hooks() {
        return hooks;
    }

    /** Adds frame hooks, such as {@link Hooks#UPDATE} for {@link #handleUpdate(Cx)}. */
    protected final void addHooks(Hooks more) {
        Hooks next = hooks.or(more);
        if (!next.equals(hooks)) {
            hooks = next;
            node.setHooks(hooks);
            requestRender();
        }
    }

    // ---- visibility and focus ----------------------------------------------------------------------------------------

    /**
     * Shows or hides the widget. Hiding takes it out of layout ({@link Display#NONE}) and clears focus, hover, and
     * capture inside it; showing restores its display mode.
     */
    public SELF visible(boolean visible) {
        checkLive();
        if (visible == this.visible) {
            return self();
        }
        this.visible = visible;
        node.setLayout(LayoutProperty.display(visible ? display : Display.NONE));
        if (!visible) {
            app.subtreeRemoved(this);
        }
        return rendered();
    }

    /** This widget's own visibility flag; see {@link #isShown()} for its ancestors too. */
    public boolean isVisible() {
        return visible;
    }

    /** Whether this widget and every ancestor are visible. */
    public boolean isShown() {
        for (Widget<?> widget = this; widget != null; widget = widget.parent) {
            if (!widget.visible) {
                return false;
            }
        }
        return true;
    }

    /** Whether Tab and clicks can focus the widget. Making it unfocusable while focused blurs it. */
    public SELF focusable(boolean focusable) {
        this.focusable = focusable;
        if (!focusable && isFocused()) {
            app.blur();
        }
        return self();
    }

    public boolean isFocusable() {
        return focusable;
    }

    /** Focuses the widget if it is focusable. */
    public SELF focus() {
        app.focus(this);
        return self();
    }

    /** Removes focus from this widget if it has it. */
    public SELF blur() {
        if (isFocused()) {
            app.blur();
        }
        return self();
    }

    public boolean isFocused() {
        return app.focused() == this;
    }

    // ---- tree -------------------------------------------------------------------------------------------------------

    /** Appends a child, moving it from its previous parent. */
    public SELF add(Widget<?> child) {
        return insert(children.size(), child);
    }

    public SELF add(Widget<?>... children) {
        for (Widget<?> child : children) {
            add(child);
        }
        return self();
    }

    /** Inserts a child at {@code index} among this widget's children, moving it from its previous parent. */
    public SELF insert(int index, Widget<?> child) {
        checkLive();
        Objects.requireNonNull(child, "child");
        child.checkLive();
        if (child.app != app) {
            throw new IllegalArgumentException("the child belongs to another app");
        }
        if (child == this || isWithin(child)) {
            throw new IllegalArgumentException("a widget cannot contain itself");
        }
        if (child.parent == this) {
            int at = children.indexOf(child);
            children.remove(at);
            if (index > at) {
                index--;
            }
        } else if (child.parent != null) {
            child.parent.removeChild(child, false);
        }
        int at = Math.clamp(index, 0, children.size());
        child.node.insertInto(node, at);
        children.add(at, child);
        child.parent = this;
        return rendered();
    }

    /** Detaches a child; it can be added again later. */
    public SELF remove(Widget<?> child) {
        if (child != null && child.parent == this) {
            removeChild(child, true);
        }
        return self();
    }

    private void removeChild(Widget<?> child, boolean notify) {
        children.remove(child);
        if (!child.node.isClosed()) {
            child.node.detach();
        }
        child.parent = null;
        app.subtreeRemoved(child);
        if (notify) {
            child.onRemove();
        }
        requestRender();
    }

    /** Detaches every child. */
    public SELF clearChildren() {
        for (Widget<?> child : List.copyOf(children)) {
            removeChild(child, true);
        }
        return self();
    }

    /** Detaches this widget from its parent. */
    public SELF detach() {
        if (parent != null) {
            parent.remove(this);
        }
        return self();
    }

    public Widget<?> parent() {
        return parent;
    }

    public List<Widget<?>> children() {
        return Collections.unmodifiableList(children);
    }

    /** Whether the widget is in its app's tree under the root. */
    public boolean isAttached() {
        Widget<?> top = this;
        while (top.parent != null) {
            top = top.parent;
        }
        return top == app.root();
    }

    /** Whether {@code ancestor} is this widget or one of its ancestors. */
    public boolean isWithin(Widget<?> ancestor) {
        for (Widget<?> widget = this; widget != null; widget = widget.parent) {
            if (widget == ancestor) {
                return true;
            }
        }
        return false;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    /** Detaches the widget, destroys its subtree, and releases the native nodes. Idempotent. */
    public void destroy() {
        if (destroyed) {
            return;
        }
        detach();
        destroyTree();
    }

    private void destroyTree() {
        for (Widget<?> child : List.copyOf(children)) {
            child.parent = null;
            child.destroyTree();
        }
        children.clear();
        app.subtreeRemoved(this);
        try {
            onDestroy();
        } finally {
            destroyed = true;
            app.unregister(this);
            keyHandlers.clear();
            mouseHandlers.clear();
            pasteHandlers.clear();
            focusHandlers.clear();
            hoverHandlers.clear();
            resizeHandlers.clear();
            node.close();
        }
    }

    // ---- geometry ---------------------------------------------------------------------------------------------------

    /** The computed layout from the last frame; {@link Rect#EMPTY} once destroyed. */
    public Rect layout() {
        return destroyed ? Rect.EMPTY : node.layout();
    }

    /** The widget's screen rectangle from the last frame: {@link #layout()}. */
    public Rect bounds() {
        return layout();
    }

    // ---- event handlers ---------------------------------------------------------------------------------------------

    /** Adds a key handler; it runs while this widget or a descendant has focus. */
    public SELF onKey(BiConsumer<Cx, KeyEvent> handler) {
        keyHandlers.add(handler);
        return self();
    }

    public SELF onMouse(BiConsumer<Cx, MouseEvent> handler) {
        mouseHandlers.add(handler);
        return self();
    }

    public SELF onPaste(BiConsumer<Cx, String> handler) {
        pasteHandlers.add(handler);
        return self();
    }

    /** Runs with {@code true} when the widget gains focus and {@code false} when it loses it. */
    public SELF onFocus(BiConsumer<Cx, Boolean> handler) {
        focusHandlers.add(handler);
        return self();
    }

    /** Runs with {@code true} when the pointer enters the widget and {@code false} when it leaves. */
    public SELF onHover(BiConsumer<Cx, Boolean> handler) {
        hoverHandlers.add(handler);
        return self();
    }

    public SELF onResize(ResizeListener handler) {
        Objects.requireNonNull(handler, "handler");
        resizeHandlers.add((cx, size) -> handler.onResize(cx, size[0], size[1]));
        return self();
    }

    public HandlerId addKeyHandler(BiConsumer<Cx, KeyEvent> handler) {
        return keyHandlers.add(handler);
    }

    public HandlerId addMouseHandler(BiConsumer<Cx, MouseEvent> handler) {
        return mouseHandlers.add(handler);
    }

    public HandlerId addPasteHandler(BiConsumer<Cx, String> handler) {
        return pasteHandlers.add(handler);
    }

    public HandlerId addFocusHandler(BiConsumer<Cx, Boolean> handler) {
        return focusHandlers.add(handler);
    }

    /** Removes a handler added with one of the {@code add*Handler} methods. */
    public boolean removeHandler(HandlerId id) {
        return keyHandlers.remove(id) | mouseHandlers.remove(id) | pasteHandlers.remove(id)
                | focusHandlers.remove(id) | hoverHandlers.remove(id) | resizeHandlers.remove(id);
    }

    // ---- behavior hooks for subclasses --------------------------------------------------------------------------------

    /** Built-in key behavior, after this widget's handlers. Return {@code true} when handled. */
    protected boolean handleKey(Cx cx, KeyEvent key) {
        return false;
    }

    /** Built-in mouse behavior, after this widget's handlers. Return {@code true} when handled. */
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        return false;
    }

    /** Built-in paste behavior, after this widget's handlers. Return {@code true} when handled. */
    protected boolean handlePaste(Cx cx, String text) {
        return false;
    }

    /** Runs when the widget gains or loses focus, before its focus handlers. */
    protected void handleFocusChange(Cx cx, boolean focused) {}

    /** Runs when the laid-out size changes; needs {@link Hooks#RESIZE}. */
    protected void handleResize(Cx cx, int width, int height) {}

    /** Runs each frame before layout settles; needs {@link Hooks#UPDATE}. */
    protected void handleUpdate(Cx cx) {}

    /** Runs when a scroll node's offset, content, or viewport changed during a frame; needs {@link Hooks#SCROLL}. */
    protected void handleScroll(Cx cx) {}

    /** Records custom drawing; needs a render hook such as {@link Hooks#RENDER_SELF}. */
    protected void handlePaint(Painter painter) {}

    /** Runs after the widget is removed from its parent. */
    protected void onRemove() {}

    /** Runs before the widget's native node is destroyed. */
    protected void onDestroy() {}

    // ---- dispatch entry points for the App ----------------------------------------------------------------------------
    // Public so the app package can call them; not meant for application code.

    /** Runs this widget's key handlers, then its built-in behavior unless stopped or prevented. */
    public final void dispatchKey(Cx cx, KeyEvent key) {
        dispatch(cx, keyHandlers, key, this::handleKey);
    }

    public final void dispatchMouse(Cx cx, MouseEvent event) {
        dispatch(cx, mouseHandlers, event, this::handleMouse);
    }

    public final void dispatchPaste(Cx cx, String text) {
        dispatch(cx, pasteHandlers, text, this::handlePaste);
    }

    /** Runs the handlers, then the built-in behavior unless stopped or prevented; handled stops propagation. */
    private static <T> void dispatch(Cx cx, Handlers<T> handlers, T event, BiPredicate<Cx, T> builtIn) {
        handlers.emit(cx, event);
        if (!cx.isStopped() && !cx.isDefaultPrevented() && builtIn.test(cx, event)) {
            cx.stopPropagation();
        }
    }

    /** Notifies a focus change: the built-in behavior, then the handlers. */
    public final void dispatchFocus(Cx cx, boolean focused) {
        handleFocusChange(cx, focused);
        focusHandlers.emit(cx, focused);
    }

    public final void dispatchHover(Cx cx, boolean hovered) {
        hoverHandlers.emit(cx, hovered);
    }

    public final void dispatchResize(Cx cx, int width, int height) {
        handleResize(cx, width, height);
        resizeHandlers.emit(cx, new int[] {width, height});
    }

    public final void dispatchUpdate(Cx cx) {
        handleUpdate(cx);
    }

    public final void dispatchScroll(Cx cx) {
        handleScroll(cx);
    }

    public final void dispatchPaint(Painter painter) {
        handlePaint(painter);
    }

    /** Whether app-level mouse text selection may select this widget. */
    public boolean isSelectable() {
        return false;
    }

    /** Applies an app-level mouse text selection in screen cells; overridden by selectable widgets. */
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {}

    /** Clears this widget's part of an app-level mouse text selection. */
    public void dispatchClearSelection() {}

    /** This widget's currently selected text, or {@code null} / empty when none. */
    public String selectedText() {
        return null;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[num=" + num + (id == null ? "" : ", id=" + id) + "]";
    }
}
