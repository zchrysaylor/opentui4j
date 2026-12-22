package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.AnimationTickCallback;
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.BoxSizing;
import io.github.zchrysaylor.opentui4j.layout.Display;
import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.layout.FlexDirection;
import io.github.zchrysaylor.opentui4j.layout.Gutter;
import io.github.zchrysaylor.opentui4j.layout.Justify;
import io.github.zchrysaylor.opentui4j.layout.LayoutMode;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.Overflow;
import io.github.zchrysaylor.opentui4j.layout.PositionType;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.layout.Wrap;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.Node;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.Paint;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * A retained renderable: a native scene {@link Node} in its {@link App}, with a place in the tree, layout and paint
 * properties, focus, and event handlers. Setters return the renderable itself, so they chain.
 *
 * <p>Renderables belong to the app's event loop thread. Subclasses add built-in behavior by overriding the protected
 * {@code handle*} hooks; a hook returning {@code true} handles the event, which then stops propagating.
 *
 * @param <SELF> the concrete renderable type, returned by the fluent setters
 */
public abstract class Renderable<SELF extends Renderable<SELF>> {

    /** Called when a renderable's laid-out size changes. */
    @FunctionalInterface
    public interface ResizeListener {
        void onResize(Cx cx, int width, int height);
    }

    private final App app;
    private final Node node;
    private final int num;
    private Renderable<?> parent;
    private final List<Renderable<?>> children = new ArrayList<>();
    private Paint paint = Paint.DEFAULT;
    /** The hooks added with {@link #addHooks(Hooks)}. */
    private Hooks ownHooks = Hooks.NONE;
    /** The registered hooks: the own ones and those the callbacks and buffer below need. */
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
    private Consumer<Painter> renderBefore;
    private Consumer<Painter> renderAfter;
    private BiConsumer<Cx, Double> onUpdate;
    private Buffer frameBuffer;

    private boolean live;
    /** Whether this renderable holds one {@link App#requestLive()}. */
    private boolean liveHeld;
    private int animationFps;
    private AnimationTickCallback onAnimationTick;
    private Runnable stopAnimation;
    /** How many renderables in this subtree, itself included, are live or animated: only they care about being shown. */
    private int activeCount;

    /** Creates a renderable over a new native node of {@code kind}, registered with {@code app} for hit tests. */
    protected Renderable(App app, NodeKind kind) {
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

    /** The native node. Changing it directly bypasses the renderable's own state. */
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

    /** Requests a render and returns this renderable, for setters. */
    final SELF rendered() {
        requestRender();
        return self();
    }

    private void checkLive() {
        if (destroyed) {
            throw new IllegalStateException("renderable is destroyed");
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

    /** Takes a share of free space; a positive factor also sets the basis to zero. Use {@link #flexGrow(float)} to preserve flexBasis. */
    public SELF grow(float factor) {
        return layout(LayoutProperty.flexGrow(factor), LayoutProperty.flexBasis(factor > 0 ? Length.cells(0) : Length.AUTO));
    }

    /** Sets {@code flexGrow} without changing {@code flexBasis}. */
    public SELF flexGrow(float factor) {
        return layout(LayoutProperty.flexGrow(factor));
    }

    public SELF shrink(float factor) {
        return layout(LayoutProperty.flexShrink(factor));
    }

    /** Alias for {@link #shrink(float)}. */
    public SELF flexShrink(float factor) {
        return shrink(factor);
    }

    public SELF basis(Length length) {
        return layout(LayoutProperty.flexBasis(length));
    }

    public SELF basis(float cells) {
        return layout(LayoutProperty.flexBasis(cells));
    }

    /** Alias for {@link #basis(Length)}. */
    public SELF flexBasis(Length length) {
        return basis(length);
    }

    /** Alias for {@link #basis(float)}. */
    public SELF flexBasis(float cells) {
        return basis(cells);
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

    /** Alias for {@link #justify(Justify)}. */
    public SELF justifyContent(Justify justify) {
        return justify(justify);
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

    /** Sets flexbox line wrapping ({@code flexWrap}). */
    public SELF flexWrap(Wrap wrap) {
        return layout(LayoutProperty.flexWrap(wrap));
    }

    /** Alias for {@link #flexWrap(Wrap)}. */
    public SELF wrap(Wrap wrap) {
        return flexWrap(wrap);
    }

    public SELF overflow(Overflow overflow) {
        return layout(LayoutProperty.overflow(overflow));
    }

    /**
     * Sets the display mode. Passing {@link Display#NONE} hides the renderable; passing a non-{@code NONE} mode also
     * restores visibility if it was previously hidden.
     */
    public SELF display(Display display) {
        Objects.requireNonNull(display, "display");
        if (display == Display.NONE) {
            return visible(false);
        }
        this.display = display;
        if (!visible) {
            return visible(true);
        }
        return layout(LayoutProperty.display(display));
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

    /** Alias for {@link #positionType(PositionType)}. */
    public SELF position(PositionType type) {
        return positionType(type);
    }

    /** Takes the renderable out of the flex flow; place it with {@link #top}, {@link #left}, and the other offsets. */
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

    public SELF marginTop(float cells) {
        return margin(Edge.TOP, cells);
    }

    public SELF marginTop(Length length) {
        return margin(Edge.TOP, length);
    }

    public SELF marginRight(float cells) {
        return margin(Edge.RIGHT, cells);
    }

    public SELF marginRight(Length length) {
        return margin(Edge.RIGHT, length);
    }

    public SELF marginBottom(float cells) {
        return margin(Edge.BOTTOM, cells);
    }

    public SELF marginBottom(Length length) {
        return margin(Edge.BOTTOM, length);
    }

    public SELF marginLeft(float cells) {
        return margin(Edge.LEFT, cells);
    }

    public SELF marginLeft(Length length) {
        return margin(Edge.LEFT, length);
    }

    public SELF marginX(float cells) {
        return margin(Edge.HORIZONTAL, cells);
    }

    public SELF marginX(Length length) {
        return margin(Edge.HORIZONTAL, length);
    }

    public SELF marginY(float cells) {
        return margin(Edge.VERTICAL, cells);
    }

    public SELF marginY(Length length) {
        return margin(Edge.VERTICAL, length);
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

    public SELF paddingTop(float cells) {
        return padding(Edge.TOP, cells);
    }

    public SELF paddingTop(Length length) {
        return padding(Edge.TOP, length);
    }

    public SELF paddingRight(float cells) {
        return padding(Edge.RIGHT, cells);
    }

    public SELF paddingRight(Length length) {
        return padding(Edge.RIGHT, length);
    }

    public SELF paddingBottom(float cells) {
        return padding(Edge.BOTTOM, cells);
    }

    public SELF paddingBottom(Length length) {
        return padding(Edge.BOTTOM, length);
    }

    public SELF paddingLeft(float cells) {
        return padding(Edge.LEFT, cells);
    }

    public SELF paddingLeft(Length length) {
        return padding(Edge.LEFT, length);
    }

    public SELF paddingX(float cells) {
        return padding(Edge.HORIZONTAL, cells);
    }

    public SELF paddingX(Length length) {
        return padding(Edge.HORIZONTAL, length);
    }

    public SELF paddingY(float cells) {
        return padding(Edge.VERTICAL, cells);
    }

    public SELF paddingY(Length length) {
        return padding(Edge.VERTICAL, length);
    }

    public SELF gap(float cells) {
        return gap(Length.cells(cells));
    }

    public SELF gap(Length length) {
        return layout(LayoutProperty.gap(Gutter.ALL, length));
    }

    /** Space between rows: between children of a column, or between wrapped lines of a row. */
    public SELF rowGap(float cells) {
        return rowGap(Length.cells(cells));
    }

    public SELF rowGap(Length length) {
        return layout(LayoutProperty.gap(Gutter.ROW, length));
    }

    /** Space between columns: between children of a row, or between wrapped lines of a column. */
    public SELF columnGap(float cells) {
        return columnGap(Length.cells(cells));
    }

    public SELF columnGap(Length length) {
        return layout(LayoutProperty.gap(Gutter.COLUMN, length));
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

    /** Fills the renderable's area with {@code color}. */
    public SELF bg(Color color) {
        return setPaint(paint.withFill(true).withBackground(color));
    }

    /** Alias for {@link #bg(Color)}, matching {@code @opentui/core}'s {@code backgroundColor}. */
    public SELF backgroundColor(Color color) {
        return bg(color);
    }

    /** As {@link #bg(Color)}, with a color {@link Color#parse(String)} reads; so for the other {@code String} colors. */
    public SELF bg(String color) {
        return bg(Color.parse(color));
    }

    public SELF backgroundColor(String color) {
        return backgroundColor(Color.parse(color));
    }

    public SELF fill(boolean fill) {
        return setPaint(paint.withFill(fill));
    }

    /** Alias for {@link #fill(boolean)}. */
    public SELF shouldFill(boolean fill) {
        return fill(fill);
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

    /** Draws a border on every side in the current {@link #borderStyle(BorderStyle)}, or no border. */
    public SELF border(boolean border) {
        return border ? border(paint.borderStyle()) : noBorder();
    }

    /** Changes the border's style, first adding a border on every side if there is none. */
    public SELF borderStyle(BorderStyle style) {
        return paint.border().isEmpty() ? border(style) : setPaint(paint.withBorderStyle(style));
    }

    public SELF borderColor(Color color) {
        borderColorSet = true;
        return setPaint(paint.withBorderColor(color));
    }

    public SELF borderColor(String color) {
        return borderColor(Color.parse(color));
    }

    /** The border color while this renderable or a descendant has focus. */
    public SELF focusedBorderColor(Color color) {
        return setPaint(paint.withFocusable(true).withFocusedBorderColor(color));
    }

    public SELF focusedBorderColor(String color) {
        return focusedBorderColor(Color.parse(color));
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
        ownHooks = ownHooks.or(more);
        syncHooks();
    }

    /** Clears frame hooks when no longer needed. Callbacks and the buffer keep the hooks they need. */
    protected final void removeHooks(Hooks less) {
        ownHooks = new Hooks(ownHooks.bits() & ~less.bits());
        syncHooks();
    }

    private void syncHooks() {
        Hooks next = ownHooks;
        if (renderBefore != null) {
            next = next.or(Hooks.RENDER_BEFORE);
        }
        if (renderAfter != null || (frameBuffer != null && node.kind() != NodeKind.CUSTOM)) {
            next = next.or(Hooks.RENDER_AFTER);
        }
        if (onUpdate != null) {
            next = next.or(Hooks.UPDATE);
        }
        if (frameBuffer != null || !resizeHandlers.isEmpty()) {
            next = next.or(Hooks.RESIZE);
        }
        if (!next.equals(hooks)) {
            hooks = next;
            if (!destroyed && !app.isClosed()) {
                node.setHooks(hooks);
                requestRender();
            }
        }
    }

    /**
     * Draws under the renderable's own content each frame, or stops with {@code null}. Replaces the previous callback.
     * The app's root has no paint hooks.
     */
    public SELF renderBefore(Consumer<Painter> paint) {
        renderBefore = paint;
        syncHooks();
        return rendered();
    }

    /** Draws over the renderable's own content, but under its children, each frame; else as {@link #renderBefore}. */
    public SELF renderAfter(Consumer<Painter> paint) {
        renderAfter = paint;
        syncHooks();
        return rendered();
    }

    /**
     * Runs {@code callback} each frame before layout settles, with the milliseconds since the previous frame, or stops
     * with {@code null}. Replaces the previous callback. It does not cause frames; see {@link #live(boolean)}.
     */
    public SELF onUpdate(BiConsumer<Cx, Double> callback) {
        onUpdate = callback;
        syncHooks();
        return rendered();
    }

    // ---- offscreen buffer -------------------------------------------------------------------------------------------

    /** Whether this renderable owns its native {@code CUSTOM} surface and therefore rejects {@link #buffered(boolean)}. */
    boolean ownsNativeSurface() {
        return false;
    }

    /**
     * Gives the renderable an offscreen {@link #frameBuffer()} that keeps its cells between frames, or releases it. The
     * buffer follows the laid-out size, and a new size clears it to transparent: draw again from {@link #onSizeChange(Consumer)}.
     *
     * <p>Its translucent cells blend. A {@link NodeKind#CUSTOM} renderable shows it under what its own paint callback
     * draws, and any other kind over its native content. The app's root cannot be buffered.
     */
    public SELF buffered(boolean buffered) {
        checkLive();
        if (app.isClosed()) {
            return self();
        }
        if (buffered == isBuffered()) {
            return self();
        }
        if (!buffered) {
            releaseBuffer();
        } else if (node.kind() == NodeKind.ROOT || ownsNativeSurface()) {
            throw new UnsupportedOperationException(getClass().getSimpleName() + " cannot be buffered");
        } else {
            frameBuffer = Buffer.withAlpha(app.context(), Math.max(1, width()), Math.max(1, height()),
                    app.widthMethod());
            // Native buffers start opaque, which would hide the content under them.
            frameBuffer.clear(Color.TRANSPARENT);
            if (node.kind() == NodeKind.CUSTOM) {
                node.setSurface(frameBuffer);
            }
        }
        syncHooks();
        return rendered();
    }

    public boolean isBuffered() {
        return frameBuffer != null;
    }

    /** The offscreen buffer while {@link #isBuffered()}, else {@code null}. Request a render after drawing into it. */
    public Buffer frameBuffer() {
        return frameBuffer;
    }

    private void releaseBuffer() {
        Buffer buffer = frameBuffer;
        frameBuffer = null;
        if (buffer != null) {
            if (node.kind() == NodeKind.CUSTOM && !node.isClosed()) {
                node.setSurface(null);
            }
            buffer.close();
        }
    }

    // ---- live rendering and animation -------------------------------------------------------------------------------

    /** Keeps the app painting continuously ({@link App#requestLive()}) while the renderable is attached and shown. */
    public SELF live(boolean live) {
        checkLive();
        boolean wasActive = isActive();
        this.live = live;
        activeChanged(wasActive);
        return self();
    }

    public boolean isLive() {
        return live;
    }

    /**
     * Repaints {@code fps} times a second on the app's shared clock ({@link App#onAnimationTick}) while the renderable is
     * attached and shown, first calling {@link #onAnimationTick(AnimationTickCallback)}'s callback. 0 stops.
     */
    public SELF animationFps(int fps) {
        checkLive();
        if (fps < 0) {
            throw new IllegalArgumentException("fps must not be negative: " + fps);
        }
        if (fps != animationFps) {
            boolean wasActive = isActive();
            stopAnimation();
            animationFps = fps;
            activeChanged(wasActive);
        }
        return self();
    }

    public int animationFps() {
        return animationFps;
    }

    /** The callback of {@link #animationFps(int)}'s ticks, or none with {@code null}. Replaces the previous one. */
    public SELF onAnimationTick(AnimationTickCallback callback) {
        onAnimationTick = callback;
        return self();
    }

    private boolean isActive() {
        return live || animationFps > 0;
    }

    private void activeChanged(boolean wasActive) {
        if (isActive() != wasActive) {
            countActive(wasActive ? -1 : 1);
        }
        syncActivity(isAttached() && isShown());
    }

    private void countActive(int delta) {
        for (Renderable<?> renderable = this; renderable != null; renderable = renderable.parent) {
            renderable.activeCount += delta;
        }
    }

    /** Starts or stops the live holds and animations in this subtree after it was attached, detached, shown, or hidden. */
    private void syncSubtreeActivity() {
        if (activeCount > 0) {
            syncSubtreeActivity(isAttached() && isShown());
        }
    }

    private void syncSubtreeActivity(boolean shown) {
        syncActivity(shown);
        for (Renderable<?> child : children) {
            if (child.activeCount > 0) {
                child.syncSubtreeActivity(shown && child.visible);
            }
        }
    }

    private void syncActivity(boolean shown) {
        boolean hold = live && shown;
        if (hold != liveHeld) {
            liveHeld = hold;
            if (hold) {
                app.requestLive();
            } else {
                app.dropLive();
            }
        }
        if (animationFps == 0 || !shown) {
            stopAnimation();
        } else if (stopAnimation == null) {
            stopAnimation = app.onAnimationTick(animationFps, (cx, deltaMs, ticks, timeMs) -> {
                requestRender();
                if (onAnimationTick != null) {
                    onAnimationTick.onTick(cx, deltaMs, ticks, timeMs);
                }
            });
        }
    }

    private void stopAnimation() {
        if (stopAnimation != null) {
            stopAnimation.run();
            stopAnimation = null;
        }
    }

    // ---- visibility and focus ----------------------------------------------------------------------------------------

    /**
     * Shows or hides the renderable. Hiding takes it out of layout ({@link Display#NONE}) and clears focus, hover, and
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
        syncSubtreeActivity();
        return rendered();
    }

    /** This renderable's own visibility flag; see {@link #isShown()} for its ancestors too. */
    public boolean isVisible() {
        return visible;
    }

    /** Whether this renderable and every ancestor are visible. */
    public boolean isShown() {
        for (Renderable<?> renderable = this; renderable != null; renderable = renderable.parent) {
            if (!renderable.visible) {
                return false;
            }
        }
        return true;
    }

    /** Whether Tab and clicks can focus the renderable. Making it unfocusable while focused blurs it. */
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

    /** Focuses the renderable if it is focusable, attached, and visible. */
    public SELF focus() {
        app.focus(this);
        return self();
    }

    /** Removes focus from this renderable if it has it. */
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
    public SELF add(Renderable<?> child) {
        return insert(children.size(), child);
    }

    public SELF add(Renderable<?>... children) {
        for (Renderable<?> child : children) {
            add(child);
        }
        return self();
    }

    /** Inserts a child at {@code index} among this renderable's children, moving it from its previous parent. */
    public SELF insert(int index, Renderable<?> child) {
        checkLive();
        Objects.requireNonNull(child, "child");
        child.checkLive();
        if (child.app != app) {
            throw new IllegalArgumentException("the child belongs to another app");
        }
        if (child == this || isWithin(child)) {
            throw new IllegalArgumentException("a renderable cannot contain itself");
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
        if (child.parent == null && child.activeCount > 0) {
            countActive(child.activeCount);
        }
        child.parent = this;
        child.syncSubtreeActivity();
        return rendered();
    }

    /** Inserts {@code child} immediately before {@code anchor} (or appends if {@code anchor} is {@code null} or not a child). */
    public SELF insertBefore(Renderable<?> child, Renderable<?> anchor) {
        if (anchor == null) {
            return add(child);
        }
        int index = children.indexOf(anchor);
        return index < 0 ? add(child) : insert(index, child);
    }

    /** Returns the first descendant (or this renderable) whose {@link #id()} equals {@code targetId}, or {@code null}. */
    public Renderable<?> findDescendantById(String targetId) {
        if (targetId == null) {
            return null;
        }
        if (targetId.equals(id)) {
            return this;
        }
        for (Renderable<?> child : children) {
            Renderable<?> found = child.findDescendantById(targetId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** Alias for {@link #findDescendantById(String)}, matching {@code @opentui/core}'s {@code getRenderable(id)}. */
    public Renderable<?> getRenderable(String targetId) {
        return findDescendantById(targetId);
    }

    /** Detaches a child; it can be added again later. */
    public SELF remove(Renderable<?> child) {
        if (child != null && child.parent == this) {
            removeChild(child, true);
        }
        return self();
    }

    private void removeChild(Renderable<?> child, boolean notify) {
        boolean wasAttached = isAttached();
        children.remove(child);
        if (!child.node.isClosed()) {
            child.node.detach();
        }
        child.parent = null;
        if (child.activeCount > 0) {
            countActive(-child.activeCount);
            child.syncSubtreeActivity();
        }
        app.subtreeRemoved(child);
        if (wasAttached) {
            child.notifySubtreeDetached();
        }
        if (notify) {
            child.onRemove();
        }
        requestRender();
    }

    private void notifySubtreeDetached() {
        onSubtreeDetached();
        for (Renderable<?> child : List.copyOf(children)) {
            child.notifySubtreeDetached();
        }
    }

    /** Called on this renderable and its descendants when an ancestor (or this node) is detached from the app tree. */
    void onSubtreeDetached() {}

    /** Detaches every child. */
    public SELF clearChildren() {
        for (Renderable<?> child : List.copyOf(children)) {
            removeChild(child, true);
        }
        return self();
    }

    /** Detaches this renderable from its parent. */
    public SELF detach() {
        if (parent != null) {
            parent.remove(this);
        }
        return self();
    }

    public Renderable<?> parent() {
        return parent;
    }

    public List<Renderable<?>> children() {
        return Collections.unmodifiableList(children);
    }

    /** Whether the renderable is in its app's tree under the root. */
    public boolean isAttached() {
        Renderable<?> top = this;
        while (top.parent != null) {
            top = top.parent;
        }
        return top == app.root();
    }

    /** Whether {@code ancestor} is this renderable or one of its ancestors. */
    public boolean isWithin(Renderable<?> ancestor) {
        for (Renderable<?> renderable = this; renderable != null; renderable = renderable.parent) {
            if (renderable == ancestor) {
                return true;
            }
        }
        return false;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    /** Detaches the renderable, destroys its subtree, and releases the native nodes. Idempotent. */
    public void destroy() {
        if (destroyed) {
            return;
        }
        app.beginDestroy();
        try {
            detach();
            destroyTree();
        } finally {
            app.endDestroy();
        }
    }

    /** Alias for {@link #destroy()}, matching {@code @opentui/core}'s {@code destroyRecursively}. */
    public final void destroyRecursively() {
        destroy();
    }

    private void destroyTree() {
        syncActivity(false);
        Throwable failure = null;
        for (Renderable<?> child : List.copyOf(children)) {
            child.parent = null;
            try {
                child.destroyTree();
            } catch (Throwable error) {
                if (failure == null) {
                    failure = error;
                } else {
                    failure.addSuppressed(error);
                }
            }
        }
        children.clear();
        app.subtreeRemoved(this);
        try {
            onDestroy();
        } catch (Throwable error) {
            if (failure == null) {
                failure = error;
            } else {
                failure.addSuppressed(error);
            }
        } finally {
            destroyed = true;
            app.unregister(this);
            keyHandlers.clear();
            mouseHandlers.clear();
            pasteHandlers.clear();
            focusHandlers.clear();
            hoverHandlers.clear();
            resizeHandlers.clear();
            releaseBuffer();
            node.close();
        }
        if (failure instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (failure instanceof Error error) {
            throw error;
        }
    }

    // ---- geometry ---------------------------------------------------------------------------------------------------

    /** The computed layout from the last frame; {@link Rect#EMPTY} once destroyed. */
    public Rect layout() {
        return destroyed ? Rect.EMPTY : node.layout();
    }

    /** Reads a specific native layout {@link Observation} (e.g. {@link Observation#YOGA} inside {@link App#onLayoutChange}). */
    public Rect layout(Observation observation) {
        return destroyed ? Rect.EMPTY : node.layout(observation);
    }

    /** The renderable's screen rectangle from the last frame: {@link #layout()}. */
    public Rect bounds() {
        return layout();
    }

    /** Screen column from the last frame's layout. */
    public int x() {
        return layout().x();
    }

    /** Screen row from the last frame's layout. */
    public int y() {
        return layout().y();
    }

    /** Laid-out width in cells from the last frame. */
    public int width() {
        return layout().intWidth();
    }

    /** Laid-out height in cells from the last frame. */
    public int height() {
        return layout().intHeight();
    }

    // ---- event handlers ---------------------------------------------------------------------------------------------

    /** Adds a key handler; it runs while this renderable or a descendant has focus. */
    public SELF onKey(BiConsumer<Cx, KeyEvent> handler) {
        keyHandlers.add(handler);
        return self();
    }

    public SELF onMouse(BiConsumer<Cx, MouseEvent> handler) {
        mouseHandlers.add(handler);
        return self();
    }

    /** Runs on {@link MouseEventKind#DOWN} events targeting this renderable or a descendant. */
    public SELF onMouseDown(BiConsumer<Cx, MouseEvent> handler) {
        return onMouseKind(MouseEventKind.DOWN, handler);
    }

    /** Runs on {@link MouseEventKind#UP} events targeting this renderable or a descendant. */
    public SELF onMouseUp(BiConsumer<Cx, MouseEvent> handler) {
        return onMouseKind(MouseEventKind.UP, handler);
    }

    /** Runs on {@link MouseEventKind#MOVE} events targeting this renderable or a descendant. */
    public SELF onMouseMove(BiConsumer<Cx, MouseEvent> handler) {
        return onMouseKind(MouseEventKind.MOVE, handler);
    }

    /** Runs on {@link MouseEventKind#DRAG} events targeting this renderable or a descendant. */
    public SELF onMouseDrag(BiConsumer<Cx, MouseEvent> handler) {
        return onMouseKind(MouseEventKind.DRAG, handler);
    }

    /** Runs on {@link MouseEventKind#DRAG_END} events when a captured drag finishes. */
    public SELF onMouseDragEnd(BiConsumer<Cx, MouseEvent> handler) {
        return onMouseKind(MouseEventKind.DRAG_END, handler);
    }

    /** Runs on {@link MouseEventKind#DROP} events when a drag releases over this renderable. */
    public SELF onMouseDrop(BiConsumer<Cx, MouseEvent> handler) {
        return onMouseKind(MouseEventKind.DROP, handler);
    }

    /** Runs on wheel scroll events ({@code SCROLL_UP/DOWN/LEFT/RIGHT}) targeting this renderable or a descendant. */
    public SELF onMouseScroll(BiConsumer<Cx, MouseEvent> handler) {
        Objects.requireNonNull(handler, "handler");
        return onMouse((cx, event) -> {
            if (event.isScroll()) {
                handler.accept(cx, event);
            }
        });
    }

    /** Runs when the pointer enters this renderable (convenience alias for {@link #onHover(BiConsumer)}). */
    public SELF onMouseOver(Consumer<Cx> handler) {
        Objects.requireNonNull(handler, "handler");
        return onHover((cx, hovered) -> {
            if (hovered) {
                handler.accept(cx);
            }
        });
    }

    /** Runs when the pointer leaves this renderable (convenience alias for {@link #onHover(BiConsumer)}). */
    public SELF onMouseOut(Consumer<Cx> handler) {
        Objects.requireNonNull(handler, "handler");
        return onHover((cx, hovered) -> {
            if (!hovered) {
                handler.accept(cx);
            }
        });
    }

    private SELF onMouseKind(MouseEventKind kind, BiConsumer<Cx, MouseEvent> handler) {
        Objects.requireNonNull(handler, "handler");
        return onMouse((cx, event) -> {
            if (event.kind() == kind) {
                handler.accept(cx, event);
            }
        });
    }

    public SELF onPaste(BiConsumer<Cx, String> handler) {
        pasteHandlers.add(handler);
        return self();
    }

    /** Runs with {@code true} when the renderable gains focus and {@code false} when it loses it. */
    public SELF onFocus(BiConsumer<Cx, Boolean> handler) {
        focusHandlers.add(handler);
        return self();
    }

    /** Runs with {@code true} when the pointer enters the renderable and {@code false} when it leaves. */
    public SELF onHover(BiConsumer<Cx, Boolean> handler) {
        hoverHandlers.add(handler);
        return self();
    }

    /** Runs when the renderable's laid-out size changes; enables {@link Hooks#RESIZE}. */
    public SELF onResize(ResizeListener handler) {
        addResizeHandler(handler);
        return self();
    }

    /** Runs when the laid-out size changes: {@link #onResize(ResizeListener)} without the size. */
    public SELF onSizeChange(Consumer<Cx> handler) {
        Objects.requireNonNull(handler, "handler");
        return onResize((cx, width, height) -> handler.accept(cx));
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

    public HandlerId addHoverHandler(BiConsumer<Cx, Boolean> handler) {
        return hoverHandlers.add(handler);
    }

    /** Adds a resize handler and enables {@link Hooks#RESIZE}. */
    public HandlerId addResizeHandler(ResizeListener handler) {
        Objects.requireNonNull(handler, "handler");
        HandlerId id = resizeHandlers.add((cx, size) -> handler.onResize(cx, size[0], size[1]));
        syncHooks();
        return id;
    }

    /** Removes a handler added with one of the {@code add*Handler} methods. */
    public boolean removeHandler(HandlerId id) {
        boolean removedResize = resizeHandlers.remove(id);
        if (removedResize) {
            syncHooks();
        }
        return keyHandlers.remove(id) | mouseHandlers.remove(id) | pasteHandlers.remove(id)
                | focusHandlers.remove(id) | hoverHandlers.remove(id) | removedResize;
    }

    // ---- behavior hooks for subclasses --------------------------------------------------------------------------------

    /** Built-in key behavior, after this renderable's handlers. Return {@code true} when handled. */
    protected boolean handleKey(Cx cx, KeyEvent key) {
        return false;
    }

    /** Built-in mouse behavior, after this renderable's handlers. Return {@code true} when handled. */
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        return false;
    }

    /** Built-in paste behavior, after this renderable's handlers. Return {@code true} when handled. */
    protected boolean handlePaste(Cx cx, String text) {
        return false;
    }

    /** Runs when the renderable gains or loses focus, before its focus handlers. */
    protected void handleFocusChange(Cx cx, boolean focused) {}

    /** Runs when the pointer enters or leaves the renderable, before its hover handlers. */
    protected void handleHover(Cx cx, boolean hovered) {}

    /** Runs when the laid-out size changes; needs {@link Hooks#RESIZE}. */
    protected void handleResize(Cx cx, int width, int height) {}

    /** Runs each frame before layout settles; needs {@link Hooks#UPDATE}. */
    protected void handleUpdate(Cx cx) {}

    /** Runs when a scroll node's offset, content, or viewport changed during a frame; needs {@link Hooks#SCROLL}. */
    protected void handleScroll(Cx cx) {}

    /** Records drawing under the native body; needs {@link Hooks#RENDER_BEFORE}. */
    protected void handleRenderBefore(Painter painter) {}

    /** Records drawing in place of the native body; needs {@link Hooks#RENDER_SELF}. */
    protected void handlePaint(Painter painter) {}

    /** Records drawing over the body and under the children; needs {@link Hooks#RENDER_AFTER}. */
    protected void handleRenderAfter(Painter painter) {}

    /** Runs each frame before layout while registered with {@link App#registerLifecyclePass(Renderable)}. */
    protected void handleLifecyclePass(Cx cx) {}

    /** Runs after the renderable is removed from its parent. */
    protected void onRemove() {}

    /** Runs before the renderable's native node is destroyed. */
    protected void onDestroy() {}

    // ---- dispatch entry points for the App ----------------------------------------------------------------------------
    // Public so the app package can call them; not meant for application code.

    /** Runs this renderable's key handlers, then its built-in behavior unless stopped or prevented. */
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

    /** Notifies a hover change: the built-in behavior, then the handlers. */
    public final void dispatchHover(Cx cx, boolean hovered) {
        handleHover(cx, hovered);
        hoverHandlers.emit(cx, hovered);
    }

    public final void dispatchResize(Cx cx, int width, int height) {
        if (frameBuffer != null && width > 0 && height > 0
                && (frameBuffer.width() != width || frameBuffer.height() != height)) {
            frameBuffer.resize(width, height);
            frameBuffer.clear(Color.TRANSPARENT);
        }
        handleResize(cx, width, height);
        resizeHandlers.emit(cx, new int[] {width, height});
    }

    public final void dispatchUpdate(Cx cx, double deltaMs) {
        handleUpdate(cx);
        if (onUpdate != null && !destroyed) {
            onUpdate.accept(cx, deltaMs);
        }
    }

    public final void dispatchLifecyclePass(Cx cx) {
        handleLifecyclePass(cx);
    }

    public final void dispatchScroll(Cx cx) {
        handleScroll(cx);
    }

    /** Records the painter's phase: the built-in drawing, then the callback. */
    public final void dispatchPaint(Painter painter) {
        switch (painter.phase()) {
            case BEFORE -> {
                handleRenderBefore(painter);
                painter.unwindStacks();
                runPaint(renderBefore, painter);
            }
            case BODY -> {
                if (frameBuffer != null && node.kind() == NodeKind.CUSTOM) {
                    // The recorded body replaces the native one, which would have shown the buffer.
                    painter.drawBuffer(frameBuffer, 0, 0);
                }
                handlePaint(painter);
            }
            case AFTER -> {
                if (frameBuffer != null && node.kind() != NodeKind.CUSTOM) {
                    painter.drawBuffer(frameBuffer, 0, 0);
                }
                handleRenderAfter(painter);
                painter.unwindStacks();
                runPaint(renderAfter, painter);
            }
        }
    }

    private void runPaint(Consumer<Painter> callback, Painter painter) {
        if (callback != null && !destroyed) {
            callback.accept(painter);
        }
    }

    /** Re-applies native cursor visibility, e.g. when {@link App#setCursorHidden(boolean)} changes. */
    public void syncCursor() {}

    /** Whether app-level mouse text selection may select this renderable. */
    public boolean isSelectable() {
        return false;
    }

    /** Applies an app-level mouse text selection in screen cells; overridden by selectable renderables. */
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {}

    /** Clears this renderable's part of an app-level mouse text selection. */
    public void dispatchClearSelection() {}

    /** This renderable's currently selected text, or {@code null} / empty when none. */
    public String selectedText() {
        return null;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[num=" + num + (id == null ? "" : ", id=" + id) + "]";
    }
}
