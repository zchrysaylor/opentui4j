package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.app.TimerId;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.nativeapi.ArrowDirection;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.renderable.SliderRenderable.Orientation;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A scroll bar, as {@code @opentui/core}'s {@code ScrollBarRenderable}: a {@link SliderRenderable} track between two
 * optional {@link ArrowRenderable}s, for a position in {@code [0, scrollSize - viewportSize]}.
 *
 * <p>Unless {@link #visible(boolean)} was called, the bar shows only while the content overflows the viewport;
 * {@link #resetVisibilityControl()} returns to that. Pressing an arrow scrolls half a viewport, then keeps scrolling
 * while held. With focus, the arrow keys (and h, j, k, l) scroll a fifth of the viewport, PageUp and PageDown half,
 * and Home and End to the ends. {@link #onChange} hears every change of the position.
 */
public class ScrollBarRenderable extends Renderable<ScrollBarRenderable> {

    /** What {@link #scrollBy(double, ScrollUnit)} counts in. */
    public enum ScrollUnit {
        /** Cells. */
        ABSOLUTE,
        /** Viewport sizes. */
        VIEWPORT,
        /** Content sizes. */
        CONTENT,
        /** {@link #scrollStep(Integer)}s, one cell if unset. */
        STEP
    }

    private final Handlers<Integer> changeHandlers = new Handlers<>();
    private final SliderRenderable slider;
    private final ArrowRenderable startArrow;
    private final ArrowRenderable endArrow;
    private final ArrowRepeat repeat;
    private Orientation orientation;
    private int scrollSize;
    private int viewportSize;
    private int position;
    private Integer scrollStep;
    private boolean showArrows;
    /** Null while visibility follows the overflow. */
    private Boolean manualVisible;

    /** A vertical scroll bar. */
    public ScrollBarRenderable(App app) {
        this(app, Orientation.VERTICAL);
    }

    public ScrollBarRenderable(App app, Orientation orientation) {
        super(app, NodeKind.BOX);
        this.orientation = Objects.requireNonNull(orientation, "orientation");
        repeat = new ArrowRepeat(app);
        startArrow = new ArrowRenderable(app);
        endArrow = new ArrowRenderable(app);
        slider = new SliderRenderable(app).orientation(orientation).min(0).max(0).viewportSize(1).step(1);
        slider.focusable(false).flexGrow(1).flexShrink(1);
        slider.addChangeHandler((cx, value) -> scrollPosition(cx, (int) Math.round(value)));
        for (ArrowRenderable arrow : new ArrowRenderable[] {startArrow, endArrow}) {
            arrow.alignSelf(Align.CENTER).flexShrink(0).visible(false);
        }
        alignSelf(Align.STRETCH).alignItems(Align.STRETCH).flexShrink(0);
        focusable(true);
        super.insert(0, startArrow);
        super.insert(1, slider);
        super.insert(2, endArrow);
        applyOrientation();
        syncSlider();
        syncVisibility();
    }

    private void applyOrientation() {
        boolean vertical = orientation == Orientation.VERTICAL;
        if (vertical) {
            column();
            width(1);
            heightAuto();
        } else {
            row();
            height(1);
            widthAuto();
        }
        slider.orientation(orientation);
        startArrow.direction(vertical ? ArrowDirection.UP : ArrowDirection.LEFT);
        endArrow.direction(vertical ? ArrowDirection.DOWN : ArrowDirection.RIGHT);
    }

    public ScrollBarRenderable orientation(Orientation orientation) {
        Orientation next = Objects.requireNonNull(orientation, "orientation");
        if (next != this.orientation) {
            this.orientation = next;
            applyOrientation();
        }
        return this;
    }

    public Orientation orientation() {
        return orientation;
    }

    /** The track between the arrows. */
    public SliderRenderable slider() {
        return slider;
    }

    /** The arrow before the track: up, or left. */
    public ArrowRenderable startArrow() {
        return startArrow;
    }

    /** The arrow after the track: down, or right. */
    public ArrowRenderable endArrow() {
        return endArrow;
    }

    // ---- sizes and position -------------------------------------------------------------------------------------

    private int maxPosition() {
        return Math.max(0, scrollSize - viewportSize);
    }

    private void syncSlider() {
        slider.max(maxPosition()).viewportSize(Math.max(1, viewportSize)).value(position)
                .step(scrollStep == null ? 1 : scrollStep);
    }

    /** The content's length along the bar, in cells. */
    public ScrollBarRenderable scrollSize(int size) {
        scrollSize = Math.max(0, size);
        afterResize();
        return this;
    }

    public int scrollSize() {
        return scrollSize;
    }

    /** The visible length of the content, in cells. */
    public ScrollBarRenderable viewportSize(int size) {
        viewportSize = Math.max(0, size);
        afterResize();
        return this;
    }

    public int viewportSize() {
        return viewportSize;
    }

    private void afterResize() {
        int clamped = Math.clamp(position, 0, maxPosition());
        boolean moved = clamped != position;
        position = clamped;
        syncSlider();
        syncVisibility();
        if (moved) {
            emitDeferred();
        }
    }

    /** Moves to a position, rounded into range; the change handlers hear of it after the current event. */
    public ScrollBarRenderable scrollPosition(int position) {
        if (setPosition(position)) {
            emitDeferred();
        }
        return this;
    }

    public int scrollPosition() {
        return position;
    }

    private boolean setPosition(long next) {
        int clamped = Math.clamp(next, 0, maxPosition());
        if (clamped == position) {
            return false;
        }
        position = clamped;
        syncSlider();
        requestRender();
        return true;
    }

    private void scrollPosition(Cx cx, long next) {
        if (setPosition(next)) {
            changeHandlers.emit(cx, position);
        }
    }

    private void emitDeferred() {
        if (changeHandlers.isEmpty()) {
            return;
        }
        int now = position;
        app().defer(cx -> {
            if (!isDestroyed()) {
                changeHandlers.emit(cx, now);
            }
        });
    }

    /** What {@link ScrollUnit#STEP} and the wheel move by; null, the default, is one cell. */
    public ScrollBarRenderable scrollStep(Integer step) {
        scrollStep = step == null || step <= 0 ? null : step;
        syncSlider();
        return this;
    }

    public Integer scrollStep() {
        return scrollStep;
    }

    /** Moves by {@code delta} {@code unit}s; the change handlers hear of it after the current event. */
    public ScrollBarRenderable scrollBy(double delta, ScrollUnit unit) {
        return scrollPosition(Math.clamp(Math.round(position + amount(delta, unit)), 0, Integer.MAX_VALUE));
    }

    private double amount(double delta, ScrollUnit unit) {
        return delta * switch (Objects.requireNonNull(unit, "unit")) {
            case ABSOLUTE -> 1;
            case VIEWPORT -> viewportSize;
            case CONTENT -> scrollSize;
            case STEP -> scrollStep == null ? 1 : scrollStep;
        };
    }

    private void scrollBy(Cx cx, double delta, ScrollUnit unit) {
        scrollPosition(cx, Math.round(position + amount(delta, unit)));
    }

    // ---- appearance -----------------------------------------------------------------------------------------------

    /** Whether the arrows show at the ends of the track; off by default. */
    public ScrollBarRenderable showArrows(boolean show) {
        showArrows = show;
        startArrow.visible(show);
        endArrow.visible(show);
        if (!show) {
            repeat.stop();
        }
        return this;
    }

    public boolean showArrows() {
        return showArrows;
    }

    public ScrollBarRenderable thumbColor(Color color) {
        slider.thumbColor(color);
        return this;
    }

    public ScrollBarRenderable thumbColor(String color) {
        return thumbColor(Color.parse(color));
    }

    public ScrollBarRenderable trackBg(Color color) {
        slider.trackBg(color);
        return this;
    }

    public ScrollBarRenderable trackBg(String color) {
        return trackBg(Color.parse(color));
    }

    public ScrollBarRenderable arrowColor(Color color) {
        startArrow.fg(color);
        endArrow.fg(color);
        return this;
    }

    public ScrollBarRenderable arrowColor(String color) {
        return arrowColor(Color.parse(color));
    }

    /** Shows or hides the bar, which then no longer follows the overflow; see {@link #resetVisibilityControl()}. */
    @Override
    public ScrollBarRenderable visible(boolean visible) {
        manualVisible = visible;
        return applyVisible(visible);
    }

    /** Lets the bar show only while the content overflows the viewport again. */
    public ScrollBarRenderable resetVisibilityControl() {
        manualVisible = null;
        syncVisibility();
        return this;
    }

    private void syncVisibility() {
        applyVisible(manualVisible != null ? manualVisible : scrollSize > viewportSize);
    }

    private ScrollBarRenderable applyVisible(boolean visible) {
        if (!visible) {
            repeat.stop();
        }
        return super.visible(visible);
    }

    // ---- events ---------------------------------------------------------------------------------------------------

    /** Called with the position whenever it changes. */
    public ScrollBarRenderable onChange(BiConsumer<Cx, Integer> handler) {
        addChangeHandler(handler);
        return this;
    }

    public HandlerId addChangeHandler(BiConsumer<Cx, Integer> handler) {
        return changeHandlers.add(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | super.removeHandler(id);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        Modifiers mods = key.modifiers().withoutLocks();
        if (key.isRelease() || mods.hasCtrl() || mods.hasAlt() || mods.hasMeta() || mods.hasSuper()
                || mods.hasShift()) {
            return false;
        }
        boolean vertical = orientation == Orientation.VERTICAL;
        double fifth = Math.max(1, viewportSize / 5.0);
        Double delta = null;
        if (key.code() instanceof KeyCode.Special special) {
            delta = switch (special) {
                case LEFT -> vertical ? null : -fifth;
                case RIGHT -> vertical ? null : fifth;
                case UP -> vertical ? -fifth : null;
                case DOWN -> vertical ? fifth : null;
                case PAGE_UP -> -viewportSize / 2.0;
                case PAGE_DOWN -> viewportSize / 2.0;
                case HOME -> (double) -Math.max(1, scrollSize);
                case END -> (double) Math.max(1, scrollSize);
                default -> null;
            };
        } else {
            delta = switch (key.text()) {
                case "h" -> vertical ? null : -fifth;
                case "l" -> vertical ? null : fifth;
                case "k" -> vertical ? -fifth : null;
                case "j" -> vertical ? fifth : null;
                default -> null;
            };
        }
        if (delta == null) {
            return false;
        }
        scrollBy(cx, delta, ScrollUnit.ABSOLUTE);
        return true;
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        boolean start = cx.target() == startArrow;
        if (!start && cx.target() != endArrow) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                cx.preventDefault();
                double sign = start ? -1 : 1;
                ArrowRenderable arrow = start ? startArrow : endArrow;
                scrollBy(cx, sign * 0.5, ScrollUnit.VIEWPORT);
                repeat.start(c -> scrollBy(c, sign * 0.2, ScrollUnit.VIEWPORT),
                        () -> isAttached() && isShown() && showArrows && !arrow.isDestroyed());
                return true;
            }
            case UP -> {
                repeat.stop();
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    void onSubtreeDetached() {
        repeat.stop();
    }

    @Override
    protected void onRemove() {
        repeat.stop();
    }

    @Override
    protected void onDestroy() {
        repeat.stop();
        changeHandlers.clear();
    }

    /**
     * Repeats a step while an arrow is held: once after {@link #DELAY}, then every {@link #INTERVAL}, until
     * {@link #stop()} or the condition fails.
     */
    static final class ArrowRepeat {
        static final Duration DELAY = Duration.ofMillis(500);
        static final Duration INTERVAL = Duration.ofMillis(200);

        private final App app;
        private TimerId timer;
        private long generation;

        ArrowRepeat(App app) {
            this.app = app;
        }

        void start(Consumer<Cx> step, BooleanSupplier holding) {
            stop();
            long token = ++generation;
            timer = app.setTimeout(DELAY, cx -> {
                timer = null;
                if (generation != token || !holding.getAsBoolean()) {
                    return;
                }
                step.accept(cx);
                if (generation != token || !holding.getAsBoolean()) {
                    return;
                }
                timer = app.setInterval(INTERVAL, c -> {
                    if (generation == token && holding.getAsBoolean()) {
                        step.accept(c);
                    } else {
                        stop();
                    }
                });
            });
        }

        boolean isRunning() {
            return timer != null;
        }

        void stop() {
            generation++;
            if (timer != null) {
                app.cancelTimer(timer);
                timer = null;
            }
        }
    }
}
