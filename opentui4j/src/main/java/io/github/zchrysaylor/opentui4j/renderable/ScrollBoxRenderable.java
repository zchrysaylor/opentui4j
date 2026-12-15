package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollBarOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.ScrollState;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * A scrolling container over a native scroll node (see {@code ot_scene_set_scroll}): the box owns a hidden viewport
 * layout node that clips, and a content layout node inside it that moves with the offset. This renderable puts one
 * {@link BoxRenderable} column, {@link #content()}, in that content node; {@link #add(Renderable)} and the other tree
 * methods put children into it.
 *
 * <p>Native code clamps the offset to the content after every layout, shows scroll bars while the content overflows,
 * and with sticky scrolling keeps following an edge the view reached. The wheel scrolls 3 rows per step; while focused,
 * Up / Down / j / k scroll a row, PageUp / PageDown half a view, Home / End to the ends, and Left / Right a column when
 * horizontal scrolling is on.
 */
public class ScrollBoxRenderable extends Renderable<ScrollBoxRenderable> {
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

    private final BoxRenderable content;
    private final Handlers<ScrollState> scrollHandlers = new Handlers<>();
    private boolean scrollX;
    private boolean scrollY = true;
    private boolean sticky;
    private StickyEdge stickyEdge = StickyEdge.BOTTOM;
    private boolean scrollBarVisible = true;
    private boolean scrollBarOverlay;
    private Color thumb;
    private Color track;
    private Color viewportBg = Color.TRANSPARENT;
    private double reportedX;
    private double reportedY;

    public ScrollBoxRenderable(App app) {
        super(app, NodeKind.BOX);
        Theme theme = app.theme();
        thumb = theme.thumb();
        track = theme.track();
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
        ScrollOptions options = new ScrollOptions(axes, follow, true, fills, new float[4], Color.TRANSPARENT,
                viewportBg, Color.TRANSPARENT);
        int placement = scrollBarOverlay
                ? OpenTuiConstants.OT_SCENE_SCROLL_BAR_OVERLAY
                : OpenTuiConstants.OT_SCENE_SCROLL_BAR_INSET;
        ScrollBarOptions bar = scrollBarVisible
                ? ScrollBarOptions.AUTO.withPlacement(placement).withColors(thumb, track)
                : ScrollBarOptions.NEVER;
        ScrollBarOptions horizontal = scrollX ? bar : ScrollBarOptions.NEVER;
        ScrollBarOptions vertical = scrollY ? bar : ScrollBarOptions.NEVER;
        node().setScroll(options, horizontal, vertical);
        requestRender();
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

    /** Whether scroll bars show while the content overflows. On by default. */
    public ScrollBoxRenderable scrollBarVisible(boolean visible) {
        this.scrollBarVisible = visible;
        applyScroll();
        return this;
    }

    public boolean isScrollBarVisible() {
        return scrollBarVisible;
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

    /** Scroll bar thumb and track colors. */
    public ScrollBoxRenderable scrollBarColors(Color thumb, Color track) {
        this.thumb = Objects.requireNonNull(thumb, "thumb");
        this.track = Objects.requireNonNull(track, "track");
        applyScroll();
        return this;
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

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        int dy = event.scrollDeltaY();
        int dx = event.scrollDeltaX();
        if (event.modifiers().hasShift() && dy != 0 && scrollX) {
            dx = dy;
            dy = 0;
        }
        if ((dy != 0 && scrollY) || (dx != 0 && scrollX)) {
            ScrollState before = scrollState();
            ScrollState after = scrollRelative(scrollX ? dx * WHEEL_ROWS : 0, scrollY ? dy * WHEEL_ROWS : 0);
            report(after);
            // At an edge the wheel passes on to an outer scroll box.
            return after.offsetX() != before.offsetX() || after.offsetY() != before.offsetY();
        }
        return false;
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (!RenderableKeys.plainKey(key)) {
            return false;
        }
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
                        : scroll(0, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_Y);
                case END -> scrollY
                        ? scroll(0, Double.POSITIVE_INFINITY, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X)
                        : scroll(Double.POSITIVE_INFINITY, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_Y);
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
}
