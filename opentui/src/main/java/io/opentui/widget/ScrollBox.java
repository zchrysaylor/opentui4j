package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.app.Handlers;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.MouseEvent;
import io.opentui.layout.Length;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.nativeapi.ScrollBarOptions;
import io.opentui.nativeapi.ScrollOptions;
import io.opentui.nativeapi.ScrollState;
import io.opentui.style.Color;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.theme.Theme;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * A scrolling container over a native scroll node (see {@code ot_scene_set_scroll}): the box owns a hidden viewport
 * layout node that clips, and a content layout node inside it that moves with the offset. This widget puts one
 * {@link View} column, {@link #content()}, in that content node; {@link #add(Widget)} and the other tree methods put
 * children into it.
 *
 * <p>Native code clamps the offset to the content after every layout, shows scroll bars while the content overflows,
 * and with sticky scrolling keeps following an edge the view reached. The wheel scrolls 3 rows per step; while focused,
 * Up / Down / j / k scroll a row, PageUp / PageDown half a view, Home / End to the ends, and Left / Right a column when
 * horizontal scrolling is on.
 */
public class ScrollBox extends Widget<ScrollBox> {
    /** The edge a sticky box starts at and follows. */
    public enum StickyEdge {
        TOP,
        BOTTOM,
        LEFT,
        RIGHT
    }

    /** Rows per wheel step. */
    public static final int WHEEL_ROWS = 3;

    private final View content;
    private final Handlers<ScrollState> scrollHandlers = new Handlers<>();
    private boolean scrollX;
    private boolean scrollY = true;
    private boolean sticky;
    private StickyEdge stickyEdge = StickyEdge.BOTTOM;
    private boolean scrollBarVisible = true;
    private Color thumb;
    private Color track;
    private Color viewportBg = Color.TRANSPARENT;
    private double reportedX;
    private double reportedY;
    private boolean contentAdded;

    public ScrollBox(App app) {
        super(app, NodeKind.BOX);
        Theme theme = app.theme();
        thumb = theme.thumb();
        track = theme.track();
        focusable(true);
        applyScroll();
        content = new View(app).column().shrink(0);
        super.insert(0, content);
        contentAdded = true;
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
        ScrollBarOptions bar = scrollBarVisible ? ScrollBarOptions.AUTO.withColors(thumb, track) : ScrollBarOptions.NEVER;
        ScrollBarOptions horizontal = scrollX ? bar : ScrollBarOptions.NEVER;
        ScrollBarOptions vertical = scrollY ? bar : ScrollBarOptions.NEVER;
        node().setScroll(options, horizontal, vertical);
        requestRender();
    }

    private void applyContentSize() {
        if (content == null) {
            return;
        }
        // On an axis that does not scroll the content fills the viewport; on one that does it grows with its children.
        content.width(scrollX ? Length.AUTO : Length.percent(100));
        content.height(Length.AUTO);
    }

    /** The column that holds the scrolled children. */
    public View content() {
        return content;
    }

    // ---- tree: children go into the content column -------------------------------------------------------------

    @Override
    public ScrollBox add(Widget<?> child) {
        if (!contentAdded) {
            return super.add(child);
        }
        content.add(child);
        return this;
    }

    @Override
    public ScrollBox insert(int index, Widget<?> child) {
        if (!contentAdded) {
            return super.insert(index, child);
        }
        content.insert(index, child);
        return this;
    }

    @Override
    public ScrollBox remove(Widget<?> child) {
        if (child == content) {
            return this;
        }
        content.remove(child);
        return this;
    }

    @Override
    public ScrollBox clearChildren() {
        content.clearChildren();
        return this;
    }

    // ---- options ------------------------------------------------------------------------------------------------

    public ScrollBox scrollX(boolean enabled) {
        scrollX = enabled;
        applyScroll();
        applyContentSize();
        return this;
    }

    public boolean isScrollX() {
        return scrollX;
    }

    public ScrollBox scrollY(boolean enabled) {
        scrollY = enabled;
        applyScroll();
        applyContentSize();
        return this;
    }

    public boolean isScrollY() {
        return scrollY;
    }

    /** Keeps following the {@link #stickyStart sticky edge} while the view is at it, as a log view does. */
    public ScrollBox stickyScroll(boolean sticky) {
        this.sticky = sticky;
        applyScroll();
        return this;
    }

    public boolean isStickyScroll() {
        return sticky;
    }

    /** The edge a sticky box starts at and follows; {@link StickyEdge#BOTTOM} by default. */
    public ScrollBox stickyStart(StickyEdge edge) {
        this.stickyEdge = Objects.requireNonNull(edge, "edge");
        applyScroll();
        return this;
    }

    /** {@code "top"}, {@code "bottom"}, {@code "left"}, or {@code "right"}. */
    public ScrollBox stickyStart(String edge) {
        return stickyStart(StickyEdge.valueOf(edge.trim().toUpperCase(java.util.Locale.ROOT)));
    }

    public StickyEdge stickyEdge() {
        return stickyEdge;
    }

    /** Whether scroll bars show while the content overflows. On by default. */
    public ScrollBox scrollBarVisible(boolean visible) {
        this.scrollBarVisible = visible;
        applyScroll();
        return this;
    }

    public boolean isScrollBarVisible() {
        return scrollBarVisible;
    }

    /** Scroll bar thumb and track colors. */
    public ScrollBox scrollBarColors(Color thumb, Color track) {
        this.thumb = Objects.requireNonNull(thumb, "thumb");
        this.track = Objects.requireNonNull(track, "track");
        applyScroll();
        return this;
    }

    /** The background behind the content inside the viewport. */
    public ScrollBox viewportBg(Color color) {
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

    public double scrollLeft() {
        return scrollState().offsetX();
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
    public ScrollBox scrollTo(double x, double y) {
        report(scroll(x, y, 0));
        return this;
    }

    public ScrollBox scrollBy(double dx, double dy) {
        report(scrollRelative(dx, dy));
        return this;
    }

    public ScrollBox scrollToTop() {
        report(scroll(0, 0, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X));
        return this;
    }

    public ScrollBox scrollToBottom() {
        report(scroll(0, Double.POSITIVE_INFINITY, OpenTuiConstants.OT_SCENE_SCROLL_RELATIVE_X));
        return this;
    }

    /** Called with the scroll state after the offset changes, by input, the program, or layout. */
    public HandlerId onScroll(BiConsumer<Cx, ScrollState> handler) {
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
        if (key.isRelease() || !key.modifiers().withoutLocks().without(io.opentui.input.Modifiers.SHIFT).isEmpty()) {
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
