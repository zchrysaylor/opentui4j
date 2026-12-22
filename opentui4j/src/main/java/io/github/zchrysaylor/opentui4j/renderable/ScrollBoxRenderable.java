package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollBarOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollBarState;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollState;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * A scrolling box over a native scroll node (see {@code ot_scene_set_scroll}), as {@code @opentui/core}'s
 * {@code ScrollBoxRenderable}: the box, with its border and titles, owns a hidden viewport layout node that clips,
 * and a content layout node inside it that moves with the offset. This renderable puts one {@link BoxRenderable}
 * column, {@link #content()}, in that content node; {@link #add(Renderable)} and the other tree methods put children
 * into it.
 *
 * <p>Native code clamps the offset to the content after every layout, shows scroll bars while the content overflows,
 * and with sticky scrolling keeps following an edge the view reached. The wheel scrolls 3 rows per step, times the
 * {@link #scrollAcceleration(ScrollAcceleration)}; while focused, Up / Down / j / k scroll a row, PageUp / PageDown
 * half a view, Home / End to the ends, and Left / Right a column when horizontal scrolling is on. Pressing a bar's
 * track or dragging its thumb scrolls, and its arrows, when shown, scroll half a view and repeat while held. While
 * the app selects text with the pointer past an edge of the viewport, the box scrolls toward it.
 */
public class ScrollBoxRenderable extends AbstractBoxRenderable<ScrollBoxRenderable> {
    /** The edge a sticky box starts at and follows. */
    public enum StickyEdge {
        TOP,
        BOTTOM,
        LEFT,
        RIGHT
    }

    /** How {@link #scrollChildIntoView(Renderable, ScrollAlign, int)} aligns the target inside the viewport. */
    public enum ScrollAlign {
        /** Moves the least distance needed to bring the target into view. */
        NEAREST,
        /** Aligns the target's start edge with the viewport's start edge. */
        START,
        /** Aligns the target's end edge with the viewport's end edge. */
        END
    }

    /** Rows per wheel step. */
    public static final int WHEEL_ROWS = 3;
    /** Cells per second the selection scrolls at, one, two, and three or more cells past the viewport. */
    private static final double[] AUTO_SCROLL_SPEEDS = {6, 36, 72};

    /** One axis's scroll bar settings. */
    private static final class Bar {
        boolean visible = true;
        boolean arrows;
        Color thumb;
        Color track;

        Bar(Theme theme) {
            thumb = theme.thumb();
            track = theme.track();
        }
    }

    private final BoxRenderable content;
    private final Handlers<ScrollState> scrollHandlers = new Handlers<>();
    private final Bar vertical;
    private final Bar horizontal;
    private final ScrollBarRenderable.ArrowRepeat arrowRepeat;
    private boolean scrollX;
    private boolean scrollY = true;
    private boolean sticky;
    private StickyEdge stickyEdge = StickyEdge.BOTTOM;
    private boolean scrollBarOverlay;
    private boolean viewportCulling = true;
    private Color viewportBg = Color.TRANSPARENT;
    private double reportedX;
    private double reportedY;

    private ScrollAcceleration acceleration = ScrollAcceleration.linear();
    private double wheelRemainderX;
    private double wheelRemainderY;

    /** The thumb being dragged: whether it is the vertical one, and where in it, in half cells, it was grabbed. */
    private Boolean draggingVertical;
    private double grab;

    /** The pointer of a text selection, and whether the box scrolls after it. */
    private int pointerX;
    private int pointerY;
    private boolean autoScrolling;
    private long autoScrollNs;
    private double autoRemainderX;
    private double autoRemainderY;

    public ScrollBoxRenderable(App app) {
        super(app, NodeKind.BOX);
        Theme theme = app.theme();
        vertical = new Bar(theme);
        horizontal = new Bar(theme);
        arrowRepeat = new ScrollBarRenderable.ArrowRepeat(app);
        focusable(true);
        applyScroll();
        content = new BoxRenderable(app).column().shrink(0);
        super.insert(0, content);
        applyContentSize();
        addHooks(Hooks.SCROLL);
    }

    private void applyScroll() {
        int axes = (scrollX ? OpenTuiConstants.OT_SCENE_SCROLL_X : 0) | (scrollY ? OpenTuiConstants.OT_SCENE_SCROLL_Y : 0);
        int follow = !sticky ? OpenTuiConstants.OT_SCENE_SCROLL_FOLLOW_NONE : switch (stickyEdge) {
            case TOP -> OpenTuiConstants.OT_SCENE_SCROLL_FOLLOW_TOP;
            case BOTTOM -> OpenTuiConstants.OT_SCENE_SCROLL_FOLLOW_BOTTOM;
            case LEFT -> OpenTuiConstants.OT_SCENE_SCROLL_FOLLOW_LEFT;
            case RIGHT -> OpenTuiConstants.OT_SCENE_SCROLL_FOLLOW_RIGHT;
        };
        int fills = viewportBg.equals(Color.TRANSPARENT) ? 0 : OpenTuiConstants.OT_SCENE_SCROLL_FILL_VIEWPORT;
        ScrollOptions options = new ScrollOptions(axes, follow, viewportCulling, fills, new float[4],
                Color.TRANSPARENT, viewportBg, Color.TRANSPARENT);
        node().setScroll(options, barOptions(horizontal, scrollX), barOptions(vertical, scrollY));
        requestRender();
    }

    private ScrollBarOptions barOptions(Bar bar, boolean enabled) {
        if (!enabled || !bar.visible) {
            return ScrollBarOptions.NEVER;
        }
        int placement = scrollBarOverlay
                ? OpenTuiConstants.OT_SCENE_SCROLL_BAR_OVERLAY
                : OpenTuiConstants.OT_SCENE_SCROLL_BAR_INSET;
        return ScrollBarOptions.AUTO.withPlacement(placement).withColors(bar.thumb, bar.track).withArrows(bar.arrows);
    }

    private void applyContentSize() {
        // On a non-scrolling axis the content fills the viewport; on a scrolling axis it is at least viewport-sized
        // (so flex-grow children can fill the viewport) while growing with taller/wider content.
        content.width(scrollX ? Length.AUTO : Length.percent(100));
        content.minWidth(scrollX ? Length.percent(100) : Length.UNDEFINED);
        content.height(scrollY ? Length.AUTO : Length.percent(100));
        content.minHeight(scrollY ? Length.percent(100) : Length.UNDEFINED);
    }

    /** The column that holds the scrolled children. */
    public BoxRenderable content() {
        return content;
    }

    // ---- tree: children go into the content column -------------------------------------------------------------

    @Override
    public ScrollBoxRenderable add(Renderable<?> child) {
        content.add(child);
        return this;
    }

    @Override
    public ScrollBoxRenderable insert(int index, Renderable<?> child) {
        content.insert(index, child);
        return this;
    }

    @Override
    public ScrollBoxRenderable insertBefore(Renderable<?> child, Renderable<?> anchor) {
        content.insertBefore(child, anchor);
        return this;
    }

    @Override
    public ScrollBoxRenderable remove(Renderable<?> child) {
        if (child == content) {
            return this;
        }
        content.remove(child);
        return this;
    }

    @Override
    public ScrollBoxRenderable clearChildren() {
        content.clearChildren();
        return this;
    }

    // ---- options ------------------------------------------------------------------------------------------------

    public ScrollBoxRenderable scrollX(boolean enabled) {
        scrollX = enabled;
        applyScroll();
        applyContentSize();
        return this;
    }

    public boolean isScrollX() {
        return scrollX;
    }

    public ScrollBoxRenderable scrollY(boolean enabled) {
        scrollY = enabled;
        applyScroll();
        applyContentSize();
        return this;
    }

    public boolean isScrollY() {
        return scrollY;
    }

    /** Keeps following the {@link #stickyStart sticky edge} while the view is at it, as a log view does. */
    public ScrollBoxRenderable stickyScroll(boolean sticky) {
        this.sticky = sticky;
        applyScroll();
        return this;
    }

    public boolean isStickyScroll() {
        return sticky;
    }

    /** The edge a sticky box starts at and follows; {@link StickyEdge#BOTTOM} by default. */
    public ScrollBoxRenderable stickyStart(StickyEdge edge) {
        this.stickyEdge = Objects.requireNonNull(edge, "edge");
        applyScroll();
        return this;
    }

    /** {@code "top"}, {@code "bottom"}, {@code "left"}, or {@code "right"}. */
    public ScrollBoxRenderable stickyStart(String edge) {
        return stickyStart(StickyEdge.valueOf(edge.trim().toUpperCase(Locale.ROOT)));
    }

    public StickyEdge stickyEdge() {
        return stickyEdge;
    }

    /** Whether scroll bars show while the content overflows, on both axes. On by default. */
    public ScrollBoxRenderable scrollBarVisible(boolean visible) {
        vertical.visible = visible;
        horizontal.visible = visible;
        applyScroll();
        return this;
    }

    /** Whether either scroll bar may show. */
    public boolean isScrollBarVisible() {
        return vertical.visible || horizontal.visible;
    }

    /** Whether the vertical scroll bar shows while the content overflows. On by default. */
    public ScrollBoxRenderable verticalScrollBarVisible(boolean visible) {
        vertical.visible = visible;
        applyScroll();
        return this;
    }

    public boolean isVerticalScrollBarVisible() {
        return vertical.visible;
    }

    /** Whether the horizontal scroll bar shows while the content overflows. On by default. */
    public ScrollBoxRenderable horizontalScrollBarVisible(boolean visible) {
        horizontal.visible = visible;
        applyScroll();
        return this;
    }

    public boolean isHorizontalScrollBarVisible() {
        return horizontal.visible;
    }

    /**
     * Places scroll bars on top of the viewport instead of reserving an inset gutter (so scroll bars do not narrow
     * content layout). Off by default.
     */
    public ScrollBoxRenderable scrollBarOverlay(boolean overlay) {
        this.scrollBarOverlay = overlay;
        applyScroll();
        return this;
    }

    public boolean isScrollBarOverlay() {
        return scrollBarOverlay;
    }

    /** Thumb and track colors of both scroll bars. */
    public ScrollBoxRenderable scrollBarColors(Color thumb, Color track) {
        Objects.requireNonNull(thumb, "thumb");
        Objects.requireNonNull(track, "track");
        vertical.thumb = horizontal.thumb = thumb;
        vertical.track = horizontal.track = track;
        applyScroll();
        return this;
    }

    public ScrollBoxRenderable scrollBarColors(String thumb, String track) {
        return scrollBarColors(Color.parse(thumb), Color.parse(track));
    }

    public ScrollBoxRenderable verticalScrollBarColors(Color thumb, Color track) {
        vertical.thumb = Objects.requireNonNull(thumb, "thumb");
        vertical.track = Objects.requireNonNull(track, "track");
        applyScroll();
        return this;
    }

    public ScrollBoxRenderable verticalScrollBarColors(String thumb, String track) {
        return verticalScrollBarColors(Color.parse(thumb), Color.parse(track));
    }

    public ScrollBoxRenderable horizontalScrollBarColors(Color thumb, Color track) {
        horizontal.thumb = Objects.requireNonNull(thumb, "thumb");
        horizontal.track = Objects.requireNonNull(track, "track");
        applyScroll();
        return this;
    }

    public ScrollBoxRenderable horizontalScrollBarColors(String thumb, String track) {
        return horizontalScrollBarColors(Color.parse(thumb), Color.parse(track));
    }

    /** The vertical bar's thumb color. */
    public Color verticalThumbColor() {
        return vertical.thumb;
    }

    public Color verticalTrackColor() {
        return vertical.track;
    }

    public Color horizontalThumbColor() {
        return horizontal.thumb;
    }

    public Color horizontalTrackColor() {
        return horizontal.track;
    }

    /** Whether both scroll bars show arrows at their ends. Off by default. */
    public ScrollBoxRenderable showArrows(boolean show) {
        vertical.arrows = show;
        horizontal.arrows = show;
        applyScroll();
        return this;
    }

    public ScrollBoxRenderable verticalScrollBarArrows(boolean show) {
        vertical.arrows = show;
        applyScroll();
        return this;
    }

    public boolean hasVerticalScrollBarArrows() {
        return vertical.arrows;
    }

    public ScrollBoxRenderable horizontalScrollBarArrows(boolean show) {
        horizontal.arrows = show;
        applyScroll();
        return this;
    }

    public boolean hasHorizontalScrollBarArrows() {
        return horizontal.arrows;
    }

    /** Whether children outside the viewport skip painting. On by default. */
    public ScrollBoxRenderable viewportCulling(boolean culling) {
        viewportCulling = culling;
        applyScroll();
        return this;
    }

    public boolean isViewportCulling() {
        return viewportCulling;
    }

    /** How fast wheel steps in quick succession scroll; {@link ScrollAcceleration#linear()} by default. */
    public ScrollBoxRenderable scrollAcceleration(ScrollAcceleration acceleration) {
        this.acceleration = Objects.requireNonNull(acceleration, "acceleration");
        resetWheel();
        return this;
    }

    public ScrollAcceleration scrollAcceleration() {
        return acceleration;
    }

    /** Sets the viewport background (overrides {@link Renderable#bg(Color)}). */
    @Override
    public ScrollBoxRenderable bg(Color color) {
        return viewportBg(color);
    }

    /** The background behind the content inside the viewport. */
    public ScrollBoxRenderable viewportBg(Color color) {
        this.viewportBg = Objects.requireNonNull(color, "color");
        applyScroll();
        return this;
    }

    public ScrollBoxRenderable viewportBg(String color) {
        return viewportBg(Color.parse(color));
    }

    public Color viewportBg() {
        return viewportBg;
    }

    // ---- scrolling ----------------------------------------------------------------------------------------------

    /** The native scroll state as of the last frame or explicit scroll. */
    public ScrollState scrollState() {
        return node().scrollState();
    }

    public double scrollTop() {
        return scrollState().offsetY();
    }

    /** Sets the vertical scroll offset, keeping the current horizontal offset. */
    public ScrollBoxRenderable scrollTop(double y) {
        report(scroll(0, y, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X));
        return this;
    }

    public double scrollLeft() {
        return scrollState().offsetX();
    }

    /** Sets the horizontal scroll offset, keeping the current vertical offset. */
    public ScrollBoxRenderable scrollLeft(double x) {
        report(scroll(x, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_Y));
        return this;
    }

    public double maxScrollTop() {
        return scrollState().maxY();
    }

    public double maxScrollLeft() {
        return scrollState().maxX();
    }

    /** An explicit scroll that the next frame applies again against its own layout. */
    private ScrollState scroll(double x, double y, int flags) {
        ScrollState state = node().scrollTo(x, y, flags | OpenTuiConstants.OT_SCENE_SCROLL_REAPPLY);
        requestRender();
        return state;
    }

    /**
     * Moves by a delta from the current offset to a clamped absolute target, so moves past an edge do not add up in
     * a pending target.
     */
    private ScrollState scrollRelative(double dx, double dy) {
        ScrollState current = node().scrollState();
        double x = dx == 0 ? current.offsetX() : Math.clamp(current.offsetX() + dx, 0, current.maxX());
        double y = dy == 0 ? current.offsetY() : Math.clamp(current.offsetY() + dy, 0, current.maxY());
        return scroll(x, y, 0);
    }

    /** Scrolls to an offset, clamped to the content; the next frame applies it again against its layout. */
    public ScrollBoxRenderable scrollTo(double x, double y) {
        report(scroll(x, y, 0));
        return this;
    }

    public ScrollBoxRenderable scrollBy(double dx, double dy) {
        report(scrollRelative(dx, dy));
        return this;
    }

    public ScrollBoxRenderable scrollToTop() {
        report(scroll(0, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X));
        return this;
    }

    public ScrollBoxRenderable scrollToBottom() {
        report(scroll(0, Double.POSITIVE_INFINITY, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X));
        return this;
    }

    /** Scrolls the minimum distance needed to bring descendant {@code child} into the viewport. */
    public ScrollBoxRenderable scrollChildIntoView(Renderable<?> child) {
        return scrollChildIntoView(child, ScrollAlign.NEAREST, 0);
    }

    /** Scrolls to bring descendant {@code child} into the viewport with {@code inset} cells of margin. */
    public ScrollBoxRenderable scrollChildIntoView(Renderable<?> child, int inset) {
        return scrollChildIntoView(child, ScrollAlign.NEAREST, inset);
    }

    /**
     * Scrolls to bring descendant {@code child} into the viewport using native {@code ot_scene_scroll_request}. If the
     * child has not yet been laid out, the scroll applies automatically after the next layout solve.
     */
    public ScrollBoxRenderable scrollChildIntoView(Renderable<?> child, ScrollAlign align, int inset) {
        if (child == null || child.isDestroyed() || child == this || !child.isWithin(this)) {
            return this;
        }
        io.github.zchrysaylor.opentui4j.nativeapi.ScrollAlign nativeAlign = switch (Objects.requireNonNull(align, "align")) {
            case NEAREST -> io.github.zchrysaylor.opentui4j.nativeapi.ScrollAlign.NEAREST;
            case START -> io.github.zchrysaylor.opentui4j.nativeapi.ScrollAlign.START;
            case END -> io.github.zchrysaylor.opentui4j.nativeapi.ScrollAlign.END;
        };
        ScrollState state = node().scrollIntoView(child.node(), nativeAlign, Math.max(0, inset));
        requestRender();
        report(state);
        return this;
    }

    /** Anchors the viewport to keep descendant {@code target} stable across layout changes, or clears with {@code null}. */
    public ScrollBoxRenderable scrollAnchor(Renderable<?> target) {
        if (target != null && (target.isDestroyed() || target == this || !target.isWithin(this))) {
            return this;
        }
        ScrollState state = node().scrollAnchor(target == null ? null : target.node());
        requestRender();
        report(state);
        return this;
    }

    /** Called with the scroll state after the offset changes, by input, the program, or layout. */
    public ScrollBoxRenderable onScroll(BiConsumer<Cx, ScrollState> handler) {
        addScrollHandler(handler);
        return this;
    }

    /** Adds a scroll handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addScrollHandler(BiConsumer<Cx, ScrollState> handler) {
        return scrollHandlers.add(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return scrollHandlers.remove(id) | super.removeHandler(id);
    }

    /** Tells the scroll handlers, after the current event, when the offset moved since they last heard. */
    private void report(ScrollState state) {
        if (state.offsetX() == reportedX && state.offsetY() == reportedY) {
            return;
        }
        reportedX = state.offsetX();
        reportedY = state.offsetY();
        if (!scrollHandlers.isEmpty()) {
            app().defer(cx -> {
                if (!isDestroyed()) {
                    scrollHandlers.emit(cx, state);
                }
            });
        }
    }

    @Override
    protected void handleScroll(Cx cx) {
        report(node().scrollState());
    }

    private int viewportHeight() {
        double[] viewport = scrollState().viewport();
        int height = (int) viewport[3];
        return height > 0 ? height : Math.max(1, layout().intHeight());
    }

    // ---- mouse ----------------------------------------------------------------------------------------------------

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (event.kind() == MouseEventKind.DRAG && event.button() == MouseButton.LEFT && draggingVertical == null) {
            trackSelection(event);
        }
        if (draggingVertical != null) {
            switch (event.kind()) {
                case DRAG -> {
                    dragThumb(draggingVertical, event);
                    return true;
                }
                case UP, DRAG_END, DROP -> {
                    draggingVertical = null;
                    return true;
                }
                default -> { }
            }
        }
        if (event.kind() == MouseEventKind.UP) {
            arrowRepeat.stop();
            stopAutoScroll();
        }
        if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT && cx.target() == this
                && pressBar(cx, event)) {
            return true;
        }
        return wheel(event);
    }

    private static boolean inside(double[] rect, int x, int y) {
        return rect != null && rect.length == 4 && rect[2] > 0 && rect[3] > 0
                && x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3];
    }

    /** Handles a press on a scroll bar; false if the pointer is on neither. */
    private boolean pressBar(Cx cx, MouseEvent event) {
        ScrollState state = scrollState();
        for (boolean isVertical : new boolean[] {true, false}) {
            ScrollBarState bar = isVertical ? state.verticalBar() : state.horizontalBar();
            if (bar == null || !bar.visible()) {
                continue;
            }
            boolean arrowsEnabled = isVertical ? vertical.arrows : horizontal.arrows;
            int sign = !arrowsEnabled ? 0
                    : inside(bar.startArrow(), event.x(), event.y()) ? -1
                    : inside(bar.endArrow(), event.x(), event.y()) ? 1 : 0;
            if (sign != 0) {
                cx.preventDefault();
                pressArrow(isVertical, sign);
                return true;
            }
            if (inside(bar.track(), event.x(), event.y())) {
                cx.preventDefault();
                pressTrack(isVertical, bar, event);
                return true;
            }
        }
        return false;
    }

    /** Scrolls half a view toward the arrow, and keeps scrolling while it is held. */
    private void pressArrow(boolean isVertical, int sign) {
        arrowStep(isVertical, sign * 0.5);
        arrowRepeat.start(cx -> arrowStep(isVertical, sign * 0.2),
                () -> isAttached() && isShown() && (isVertical ? vertical.arrows : horizontal.arrows));
    }

    private void arrowStep(boolean isVertical, double views) {
        double[] viewport = scrollState().viewport();
        double size = Math.max(1, isVertical ? viewport[3] : viewport[2]);
        double delta = Math.round(views * size);
        if (delta == 0) {
            delta = Math.signum(views);
        }
        report(isVertical ? scrollRelative(0, delta) : scrollRelative(delta, 0));
    }

    /** The pointer's position along a bar's track, in half cells from its start. */
    private static double along(boolean isVertical, ScrollBarState bar, MouseEvent event) {
        double[] track = bar.track();
        return isVertical ? (event.y() - track[1]) * 2.0 + 1 : (event.x() - track[0]) * 2.0 + 1;
    }

    /** Grabs the thumb where it was pressed, or centers it on the pointer first, then drags it. */
    private void pressTrack(boolean isVertical, ScrollBarState bar, MouseEvent event) {
        double at = along(isVertical, bar, event);
        double cellStart = Math.floor(bar.thumbStart() / 2.0) * 2.0;
        double cellEnd = Math.ceil((bar.thumbStart() + bar.thumbSize()) / 2.0) * 2.0;
        boolean onThumb = at >= cellStart && at < cellEnd;
        grab = onThumb ? Math.clamp(at - bar.thumbStart(), 0.0, bar.thumbSize()) : bar.thumbSize() / 2;
        draggingVertical = isVertical;
        if (!onThumb) {
            dragThumb(isVertical, event);
        }
    }

    private void dragThumb(boolean isVertical, MouseEvent event) {
        ScrollState state = scrollState();
        ScrollBarState bar = isVertical ? state.verticalBar() : state.horizontalBar();
        if (bar == null) {
            return;
        }
        double length = (isVertical ? bar.track()[3] : bar.track()[2]) * 2;
        double room = length - bar.thumbSize();
        double max = isVertical ? state.maxY() : state.maxX();
        double ratio = room <= 0 ? 0 : Math.clamp((along(isVertical, bar, event) - grab) / room, 0.0, 1.0);
        double offset = Math.round(ratio * max);
        report(isVertical
                ? scroll(0, offset, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X)
                : scroll(offset, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_Y));
    }

    private boolean wheel(MouseEvent event) {
        int dy = event.scrollDeltaY();
        int dx = event.scrollDeltaX();
        if (event.modifiers().hasShift() && dy != 0 && scrollX) {
            dx = dy;
            dy = 0;
        }
        if (!((dy != 0 && scrollY) || (dx != 0 && scrollX))) {
            return false;
        }
        double multiplier = acceleration.tick(app().nowNs() / 1_000_000);
        if (scrollX) {
            wheelRemainderX += dx * WHEEL_ROWS * multiplier;
        }
        if (scrollY) {
            wheelRemainderY += dy * WHEEL_ROWS * multiplier;
        }
        double stepX = (long) wheelRemainderX;
        double stepY = (long) wheelRemainderY;
        wheelRemainderX -= stepX;
        wheelRemainderY -= stepY;
        ScrollState before = scrollState();
        ScrollState after = scrollRelative(stepX, stepY);
        report(after);
        boolean moved = after.offsetX() != before.offsetX() || after.offsetY() != before.offsetY();
        if (!moved) {
            // At an edge the wheel passes on to an outer scroll box.
            resetWheel();
        }
        return moved;
    }

    private void resetWheel() {
        acceleration.reset();
        wheelRemainderX = 0;
        wheelRemainderY = 0;
    }

    // ---- scrolling after a text selection ---------------------------------------------------------------------

    /** Notes where a selecting pointer is, and starts or stops scrolling after it. */
    private void trackSelection(MouseEvent event) {
        if (!app().isSelecting()) {
            stopAutoScroll();
            return;
        }
        pointerX = event.x();
        pointerY = event.y();
        if (autoScrollDirection(true) != 0 || autoScrollDirection(false) != 0) {
            startAutoScroll();
        } else {
            stopAutoScroll();
        }
    }

    /**
     * How far, from 1 to 3, past the viewport's edge the pointer is, negative before the start; 0 inside. On a
     * viewport edge that is also the screen's, where the pointer cannot go further, it counts as 1.
     */
    private int autoScrollDirection(boolean isVertical) {
        if (isVertical ? !scrollY : !scrollX) {
            return 0;
        }
        double[] viewport = scrollState().viewport();
        if (viewport == null || viewport[2] <= 0 || viewport[3] <= 0) {
            return 0;
        }
        int pointer = isVertical ? pointerY : pointerX;
        int start = (int) (isVertical ? viewport[1] : viewport[0]);
        int end = start + (int) (isVertical ? viewport[3] : viewport[2]) - 1;
        int screenEnd = (isVertical ? app().height() : app().width()) - 1;
        if (pointer < start) {
            return -Math.min(3, start - pointer);
        }
        if (pointer > end) {
            return Math.min(3, pointer - end);
        }
        if (pointer == start && start == 0) {
            return -1;
        }
        if (pointer == end && end == screenEnd) {
            return 1;
        }
        return 0;
    }

    private void startAutoScroll() {
        if (autoScrolling) {
            return;
        }
        autoScrolling = true;
        autoScrollNs = app().nowNs();
        autoRemainderX = 0;
        autoRemainderY = 0;
        app().requestLive();
        addHooks(Hooks.UPDATE);
    }

    private void stopAutoScroll() {
        if (!autoScrolling) {
            return;
        }
        autoScrolling = false;
        app().dropLive();
        // Frame hooks change outside a frame.
        app().defer(cx -> {
            if (!autoScrolling && !isDestroyed()) {
                removeHooks(Hooks.UPDATE);
            }
        });
    }

    @Override
    protected void handleUpdate(Cx cx) {
        if (!autoScrolling) {
            return;
        }
        if (!app().isSelecting() || !isAttached() || !isShown()) {
            stopAutoScroll();
            return;
        }
        long now = app().nowNs();
        double seconds = Math.min(0.25, Math.max(0, now - autoScrollNs) / 1e9);
        autoScrollNs = now;
        int dirY = autoScrollDirection(true);
        int dirX = autoScrollDirection(false);
        autoRemainderY += dirY == 0 ? 0 : Math.signum(dirY) * AUTO_SCROLL_SPEEDS[Math.abs(dirY) - 1] * seconds;
        autoRemainderX += dirX == 0 ? 0 : Math.signum(dirX) * AUTO_SCROLL_SPEEDS[Math.abs(dirX) - 1] * seconds;
        double stepY = (long) autoRemainderY;
        double stepX = (long) autoRemainderX;
        autoRemainderY -= stepY;
        autoRemainderX -= stepX;
        if (stepX == 0 && stepY == 0) {
            return;
        }
        ScrollState before = scrollState();
        ScrollState after = scrollRelative(stepX, stepY);
        report(after);
        if (after.offsetX() != before.offsetX() || after.offsetY() != before.offsetY()) {
            // The selection extends over what scrolled in, as if the pointer had moved.
            int x = pointerX;
            int y = pointerY;
            app().defer(c -> {
                if (autoScrolling && app().isSelecting()) {
                    app().dispatch(new Event.Mouse(new MouseEvent(MouseEventKind.DRAG, MouseButton.LEFT, x, y)));
                }
            });
        }
    }

    /** Whether the box scrolls after a text selection's pointer. */
    public boolean isAutoScrolling() {
        return autoScrolling;
    }

    // ---- keys -----------------------------------------------------------------------------------------------------

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (!RenderableKeys.plainKey(key)) {
            return false;
        }
        resetWheel();
        int page = Math.max(1, viewportHeight() / 2);
        ScrollState state;
        KeyCode code = key.code();
        if (code instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'j' -> state = scrollY ? scrollRelative(0, 1) : null;
                case 'k' -> state = scrollY ? scrollRelative(0, -1) : null;
                default -> state = null;
            }
        } else if (code instanceof KeyCode.Special special) {
            state = switch (special) {
                case UP -> scrollY ? scrollRelative(0, -1) : null;
                case DOWN -> scrollY ? scrollRelative(0, 1) : null;
                case LEFT -> scrollX ? scrollRelative(-1, 0) : null;
                case RIGHT -> scrollX ? scrollRelative(1, 0) : null;
                case PAGE_UP -> scrollY ? scrollRelative(0, -page) : null;
                case PAGE_DOWN -> scrollY ? scrollRelative(0, page) : null;
                case HOME -> scrollY
                        ? scroll(0, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X)
                        : scrollX ? scroll(0, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_Y) : null;
                case END -> scrollY
                        ? scroll(0, Double.POSITIVE_INFINITY, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X)
                        : scrollX ? scroll(Double.POSITIVE_INFINITY, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_Y) : null;
                default -> null;
            };
        } else {
            state = null;
        }
        if (state == null) {
            return false;
        }
        report(state);
        return true;
    }

    @Override
    void onSubtreeDetached() {
        onRemove();
    }

    @Override
    protected void onRemove() {
        arrowRepeat.stop();
        draggingVertical = null;
        stopAutoScroll();
    }

    @Override
    protected void onDestroy() {
        arrowRepeat.stop();
        if (autoScrolling) {
            autoScrolling = false;
            app().dropLive();
        }
    }
}
