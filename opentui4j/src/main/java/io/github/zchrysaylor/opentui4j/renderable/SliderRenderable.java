package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SliderOptions;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * A slider over a native slider node: a track with a thumb whose position shows a value in {@code [min, max]}.
 *
 * <p>Keys while focused: Left / Right (horizontal) or Up / Down (vertical) step by {@link #step(double)}; with Shift,
 * or PageUp / PageDown, by {@link #largeStep(double)}; Home and End go to the ends. A left press on the track jumps
 * there and dragging follows the pointer, which the app captures until release; the wheel steps.
 */
public class SliderRenderable extends Renderable<SliderRenderable> {
    /** The track's direction. */
    public enum Orientation {
        HORIZONTAL,
        VERTICAL
    }

    private final Handlers<Double> changeHandlers = new Handlers<>();
    private Orientation orientation = Orientation.HORIZONTAL;
    private double min;
    private double max = 100;
    private double value;
    private double step = 1;
    private double largeStep = 10;
    private double viewportSize = 10;
    private Color thumb;
    private Color track;
    private boolean disabled;
    private boolean dragging;

    public SliderRenderable(App app) {
        super(app, NodeKind.SLIDER);
        Theme theme = app.theme();
        thumb = theme.thumb();
        track = theme.track();
        focusable(true);
        applyOrientationSize();
        apply();
    }

    private void apply() {
        node().setSlider(new SliderOptions(orientation == Orientation.VERTICAL, min, max, value, viewportSize, thumb,
                track));
        requestRender();
    }

    private void applyOrientationSize() {
        if (orientation == Orientation.VERTICAL) {
            width(1);
            heightAuto();
        } else {
            height(1);
            widthAuto();
        }
    }

    public SliderRenderable orientation(Orientation orientation) {
        Orientation next = Objects.requireNonNull(orientation, "orientation");
        if (next != this.orientation) {
            this.orientation = next;
            applyOrientationSize();
            apply();
        }
        return this;
    }

    public Orientation orientation() {
        return orientation;
    }

    public SliderRenderable min(double min) {
        this.min = min;
        if (max < min) {
            max = min;
        }
        value = clamp(value);
        apply();
        return this;
    }

    public double min() {
        return min;
    }

    public SliderRenderable max(double max) {
        this.max = max;
        if (min > max) {
            min = max;
        }
        value = clamp(value);
        apply();
        return this;
    }

    public double max() {
        return max;
    }

    /** Sets the value, clamped to the range, without calling the change handlers. */
    public SliderRenderable value(double value) {
        this.value = clamp(value);
        apply();
        return this;
    }

    public double value() {
        return value;
    }

    public SliderRenderable step(double step) {
        this.step = Math.abs(step);
        return this;
    }

    public double step() {
        return step;
    }

    public SliderRenderable largeStep(double largeStep) {
        this.largeStep = Math.abs(largeStep);
        return this;
    }

    public double largeStep() {
        return largeStep;
    }

    /** The thumb's share of the range, as a scrollbar's visible size. */
    public SliderRenderable viewportSize(double size) {
        this.viewportSize = Math.max(0, size);
        apply();
        return this;
    }

    public double viewportSize() {
        return viewportSize;
    }

    /** The thumb color. */
    public SliderRenderable fg(Color color) {
        return thumbColor(color);
    }

    /** The thumb color (alias for {@link #fg(Color)}). */
    public SliderRenderable thumbColor(Color color) {
        this.thumb = Objects.requireNonNull(color, "color");
        apply();
        return this;
    }

    /** The track background color (alias for {@link #trackBg(Color)}). */
    @Override
    public SliderRenderable bg(Color color) {
        return trackBg(color);
    }

    public SliderRenderable trackBg(Color color) {
        this.track = Objects.requireNonNull(color, "color");
        apply();
        return this;
    }

    /** A disabled slider ignores keys and the mouse. */
    public SliderRenderable disabled(boolean disabled) {
        this.disabled = disabled;
        if (disabled) {
            dragging = false;
        }
        return this;
    }

    public boolean isDisabled() {
        return disabled;
    }

    /** Called with the new value after a key or the mouse changes it. */
    public SliderRenderable onChange(BiConsumer<Cx, Double> handler) {
        addChangeHandler(handler);
        return this;
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(BiConsumer<Cx, Double> handler) {
        return changeHandlers.add(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | super.removeHandler(id);
    }

    private double clamp(double v) {
        if (Double.isNaN(v)) {
            return min;
        }
        return Math.clamp(v, min, max);
    }

    private void setAndNotify(Cx cx, double next) {
        double clamped = clamp(next);
        if (clamped == value) {
            return;
        }
        value = clamped;
        apply();
        changeHandlers.emit(cx, value);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (disabled || key.isRelease() || !(key.code() instanceof KeyCode.Special special)) {
            return false;
        }
        boolean vertical = orientation == Orientation.VERTICAL;
        double amount = key.modifiers().hasShift() ? largeStep : step;
        Double next = switch (special) {
            case LEFT -> vertical ? null : value - amount;
            case RIGHT -> vertical ? null : value + amount;
            case UP -> vertical ? value - amount : null;
            case DOWN -> vertical ? value + amount : null;
            case PAGE_UP -> value - largeStep;
            case PAGE_DOWN -> value + largeStep;
            case HOME -> min;
            case END -> max;
            default -> null;
        };
        if (next == null) {
            return false;
        }
        setAndNotify(cx, next);
        return true;
    }

    /** The value at a screen cell along the track. */
    private double valueAt(MouseEvent event) {
        Rect rect = layout(Observation.PAINT);
        boolean vertical = orientation == Orientation.VERTICAL;
        int length = vertical ? rect.intHeight() : rect.intWidth();
        int position = vertical ? event.y() - rect.y() : event.x() - rect.x();
        if (length <= 1) {
            return position <= 0 ? min : max;
        }
        double ratio = Math.clamp(position / (double) (length - 1), 0.0, 1.0);
        return min + ratio * (max - min);
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (disabled) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                dragging = true;
                setAndNotify(cx, valueAt(event));
                return true;
            }
            case DRAG -> {
                if (!dragging) {
                    return false;
                }
                setAndNotify(cx, valueAt(event));
                return true;
            }
            case UP -> {
                if (!dragging) {
                    return false;
                }
                dragging = false;
                setAndNotify(cx, valueAt(event));
                return true;
            }
            case SCROLL_UP, SCROLL_LEFT -> {
                setAndNotify(cx, value - step);
                return true;
            }
            case SCROLL_DOWN, SCROLL_RIGHT -> {
                setAndNotify(cx, value + step);
                return true;
            }
            default -> {
                return false;
            }
        }
    }
}
