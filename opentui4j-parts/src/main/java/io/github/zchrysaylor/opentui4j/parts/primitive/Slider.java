package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.parts.Cleanups;
import io.github.zchrysaylor.opentui4j.parts.Decimals;
import io.github.zchrysaylor.opentui4j.parts.Keys;
import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Store;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A ranged value slider, as tuiparts' {@code @tuiparts/core/slider}: {@link Root} owns a {@link SliderStore};
 * {@link Track} is the focusable interaction surface (arrows along the orientation step, Shift+arrow and Page Up /
 * Page Down take the large step, Home / End go to the bounds, and a primary press or drag maps the pointer onto the
 * track); {@link Range} and {@link Thumb} are passive parts a recipe positions from the state. Arithmetic is
 * decimal-safe.
 */
public final class Slider {
    private Slider() {}

    /** Observable slider state. */
    public record SliderState(double value, double min, double max, double step, double largeStep,
            Orientation orientation, boolean disabled, boolean readOnly, boolean focused, boolean dragging) {
        public SliderState {
            Objects.requireNonNull(orientation, "orientation");
        }

        /** Where the value lies between the bounds, 0 to 1. */
        public double ratio() {
            return max == min ? 0 : (value - min) / (max - min);
        }

        SliderState withValue(double v) {
            return new SliderState(v, min, max, step, largeStep, orientation, disabled, readOnly, focused, dragging);
        }

        SliderState withFlags(boolean d, boolean r, boolean f, boolean g) {
            return new SliderState(value, min, max, step, largeStep, orientation, d, r, f, g);
        }

        /** New bounds with the value re-clamped; ends any drag. */
        private SliderState withBounds(double lo, double hi) {
            return new SliderState(Math.clamp(value, lo, hi), lo, hi, step, largeStep, orientation, disabled, readOnly,
                    focused, false);
        }

        private SliderState withSteps(double s, double large) {
            return new SliderState(value, min, max, s, large, orientation, disabled, readOnly, focused, dragging);
        }

        /** A new orientation; ends any drag. */
        private SliderState withOrientation(Orientation o) {
            return new SliderState(value, min, max, step, largeStep, o, disabled, readOnly, focused, false);
        }
    }

    /** What produced one value request. */
    public enum Reason {
        /** Home or End. */
        BOUND,
        /** A pointer drag. */
        DRAG,
        /** An arrow or page key. */
        STEP,
        /** A pointer press on the track. */
        TRACK
    }

    /** Details of one value request or commit. */
    public record SliderChangeDetails(Reason reason, PressDetails.Source source) {}

    /** Framework-neutral value, interaction, and commit owner. */
    public static final class SliderStore extends Store<SliderState> {
        private boolean controlled;
        private BiConsumer<? super Double, ? super SliderChangeDetails> onValueChange;
        private BiConsumer<? super Double, ? super SliderChangeDetails> onValueCommit;
        private boolean pointerActive;
        private boolean pointerChanged;
        private Double pointerLastRequested;
        private SliderChangeDetails pointerLastDetails;

        /** A 0 to 100 slider with step 1 and large step 10, at 0. */
        public SliderStore() {
            this(0, 100, 0, 1);
        }

        public SliderStore(double min, double max, double defaultValue, double step) {
            this(min, max, defaultValue, step, 10, Orientation.HORIZONTAL);
        }

        public SliderStore(double min, double max, double defaultValue, double step, double largeStep,
                Orientation orientation) {
            super(initial(min, max, defaultValue, step, largeStep, orientation));
        }

        private static SliderState initial(double min, double max, double value, double step, double largeStep,
                Orientation orientation) {
            checkBounds(min, max);
            checkStep("step", step);
            checkStep("largeStep", largeStep);
            checkFinite("value", value);
            return new SliderState(Math.clamp(value, min, max), min, max, step, largeStep, orientation, false, false,
                    false, false);
        }

        private static void checkFinite(String name, double value) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Slider " + name + " must be finite");
            }
        }

        private static void checkBounds(double min, double max) {
            checkFinite("min", min);
            checkFinite("max", max);
            if (min > max) {
                throw new IllegalArgumentException("Slider min cannot exceed max");
            }
        }

        private static void checkStep(String name, double step) {
            if (!Double.isFinite(step) || step <= 0) {
                throw new IllegalArgumentException("Slider " + name + " must be a positive finite number");
            }
        }

        /** Sets a controlled value (clamped); {@code null} or {@link #release()} releases control. */
        public void setValue(Double value) {
            if (value == null) {
                release();
                return;
            }
            checkFinite("value", value);
            controlled = true;
            update(state().withValue(clamp(value)));
        }

        /** Releases controlled ownership so the store manages its own value again. */
        public void release() {
            controlled = false;
        }

        /** Updates both bounds atomically, re-clamping the value. */
        public void setBounds(double min, double max) {
            checkBounds(min, max);
            SliderState s = state();
            cancelPointer();
            update(s.withBounds(min, max));
        }

        public void setStep(double step) {
            checkStep("step", step);
            SliderState s = state();
            update(s.withSteps(step, s.largeStep()));
        }

        public void setLargeStep(double largeStep) {
            checkStep("largeStep", largeStep);
            SliderState s = state();
            update(s.withSteps(s.step(), largeStep));
        }

        public void setOrientation(Orientation orientation) {
            SliderState s = state();
            cancelPointer();
            update(s.withOrientation(orientation));
        }

        public void setDisabled(boolean disabled) {
            if (disabled) {
                cancelPointer();
            }
            SliderState s = state();
            update(s.withFlags(disabled, s.readOnly(), !disabled && s.focused(), s.dragging()));
        }

        public void setReadOnly(boolean readOnly) {
            if (readOnly) {
                cancelPointer();
            }
            SliderState s = state();
            update(s.withFlags(s.disabled(), readOnly, s.focused(), s.dragging()));
        }

        public void setFocused(boolean focused) {
            SliderState s = state();
            if (focused && s.disabled()) {
                return;
            }
            update(s.withFlags(s.disabled(), s.readOnly(), focused, s.dragging()));
        }

        public void setOnValueChange(BiConsumer<? super Double, ? super SliderChangeDetails> handler) {
            this.onValueChange = handler;
        }

        public void setOnValueCommit(BiConsumer<? super Double, ? super SliderChangeDetails> handler) {
            this.onValueCommit = handler;
        }

        /**
         * Requests one orientation-aware keyboard step or bound; returns whether the key is claimed. Shift with an
         * arrow takes the large step, as Page Up and Page Down do.
         */
        public boolean stepByKey(KeyEvent key) {
            SliderState s = state();
            if (s.disabled() || s.readOnly()) {
                return false;
            }
            boolean shift = Keys.shiftOnly(key);
            if (!Keys.plain(key) && !shift) {
                return false;
            }
            KeyCode code = key.code();
            int direction;
            double amount = shift ? s.largeStep() : s.step();
            Reason reason = Reason.STEP;
            if (code == KeyCode.Special.HOME && !shift) {
                direction = -1;
                reason = Reason.BOUND;
            } else if (code == KeyCode.Special.END && !shift) {
                direction = 1;
                reason = Reason.BOUND;
            } else if (code == KeyCode.Special.PAGE_UP && !shift) {
                direction = 1;
                amount = s.largeStep();
            } else if (code == KeyCode.Special.PAGE_DOWN && !shift) {
                direction = -1;
                amount = s.largeStep();
            } else if (s.orientation() == Orientation.HORIZONTAL
                    && (code == KeyCode.Special.LEFT || code == KeyCode.Special.RIGHT)) {
                direction = code == KeyCode.Special.RIGHT ? 1 : -1;
            } else if (s.orientation() == Orientation.VERTICAL
                    && (code == KeyCode.Special.UP || code == KeyCode.Special.DOWN)) {
                direction = code == KeyCode.Special.UP ? 1 : -1;
            } else {
                return false;
            }
            double requested = reason == Reason.BOUND
                    ? (direction > 0 ? s.max() : s.min())
                    : clamp(Decimals.add(s.value(), direction * amount));
            SliderChangeDetails details = new SliderChangeDetails(reason, PressDetails.Source.KEYBOARD);
            if (requestValue(requested, details, false) && onValueCommit != null) {
                onValueCommit.accept(requested, details);
            }
            return true;
        }

        /** Whether one pointer interaction is active. */
        public boolean hasActivePointer() {
            return pointerActive;
        }

        /** Begins one pointer interaction unless disabled, read-only, or already active. */
        public boolean startPointer() {
            SliderState s = state();
            if (pointerActive || s.disabled() || s.readOnly()) {
                return false;
            }
            pointerActive = true;
            pointerChanged = false;
            pointerLastRequested = s.value();
            pointerLastDetails = null;
            return true;
        }

        /** Marks the active pointer interaction as a drag. */
        public void markPointerDragging() {
            SliderState s = state();
            if (!pointerActive || s.dragging()) {
                return;
            }
            update(s.withFlags(s.disabled(), s.readOnly(), s.focused(), true));
        }

        /** Requests the stepped value a track ratio (0 to 1) represents. */
        public void requestPointerRatio(double ratio) {
            if (!pointerActive || !Double.isFinite(ratio)) {
                return;
            }
            SliderState s = state();
            double bounded = Math.clamp(ratio, 0.0, 1.0);
            double requested;
            if (bounded <= 0) {
                requested = s.min();
            } else if (bounded >= 1) {
                requested = s.max();
            } else {
                double raw = s.min() + bounded * (s.max() - s.min());
                long index = Math.round((raw - s.min()) / s.step());
                requested = clamp(Decimals.offset(s.min(), index, s.step()));
            }
            if (pointerLastRequested != null && Double.compare(pointerLastRequested, requested) == 0) {
                return;
            }
            SliderChangeDetails details = new SliderChangeDetails(s.dragging() ? Reason.DRAG : Reason.TRACK,
                    PressDetails.Source.POINTER);
            pointerLastRequested = requested;
            pointerLastDetails = details;
            if (requestValue(requested, details, true)) {
                pointerChanged = true;
            }
        }

        /** Finishes the pointer interaction, committing its final request once if it changed anything. */
        public void finishPointer() {
            if (!pointerActive) {
                return;
            }
            boolean changed = pointerChanged;
            Double requested = pointerLastRequested;
            SliderChangeDetails details = pointerLastDetails;
            pointerActive = false;
            pointerChanged = false;
            pointerLastRequested = null;
            pointerLastDetails = null;
            SliderState s = state();
            update(s.withFlags(s.disabled(), s.readOnly(), s.focused(), false));
            if (changed && requested != null && details != null && onValueCommit != null) {
                onValueCommit.accept(requested, details);
            }
        }

        /** Cancels the pointer interaction without committing. */
        public void cancelPointer() {
            pointerActive = false;
            pointerChanged = false;
            pointerLastRequested = null;
            pointerLastDetails = null;
            SliderState s = state();
            if (s.dragging()) {
                update(s.withFlags(s.disabled(), s.readOnly(), s.focused(), false));
            }
        }

        private boolean requestValue(double requested, SliderChangeDetails details, boolean pointer) {
            SliderState s = state();
            if (s.disabled() || s.readOnly()) {
                return false;
            }
            if (!pointer && requested == s.value()) {
                return false;
            }
            if (!controlled) {
                update(s.withValue(requested));
            }
            if (onValueChange != null) {
                onValueChange.accept(requested, details);
            }
            return true;
        }

        private double clamp(double value) {
            SliderState s = state();
            return Math.clamp(value, s.min(), s.max());
        }
    }

    /** The slider's ownership boundary. */
    public static class Root extends PartBox<Root> {
        private final SliderStore store;

        public Root(App app) {
            this(app, new SliderStore());
        }

        public Root(App app, SliderStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
        }

        public SliderStore store() {
            return store;
        }

        public SliderState state() {
            return store.state();
        }

        public double value() {
            return store.state().value();
        }

        public Root disabled(boolean disabled) {
            store.setDisabled(disabled);
            return this;
        }

        public Root readOnly(boolean readOnly) {
            store.setReadOnly(readOnly);
            return this;
        }

        public Root onValueChange(BiConsumer<? super Double, ? super SliderChangeDetails> handler) {
            store.setOnValueChange(handler);
            return this;
        }

        public Root onValueCommit(BiConsumer<? super Double, ? super SliderChangeDetails> handler) {
            store.setOnValueCommit(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super SliderState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }

    /** The focusable keyboard and pointer surface. */
    public static class Track extends Renderable<Track> {
        private final SliderStore store;
        private final Cleanups cleanups = new Cleanups();

        public Track(App app, Root root) {
            this(app, root.store());
        }

        public Track(App app, SliderStore store) {
            super(app, NodeKind.BOX);
            this.store = Objects.requireNonNull(store, "store");
            cleanups.add(store.subscribe(state -> sync()));
            sync();
        }

        private void sync() {
            if (isDestroyed()) {
                return;
            }
            boolean disabled = store.state().disabled();
            if (disabled && isFocused()) {
                app().blur();
            }
            focusable(!disabled);
            requestRender();
        }

        public SliderStore store() {
            return store;
        }

        public SliderState state() {
            return store.state();
        }

        public Track addCleanup(Runnable action) {
            cleanups.add(action);
            return this;
        }

        /** The track ratio (0 to 1) a cell maps to, along the orientation. */
        public double ratioAt(int x, int y) {
            Rect rect = bounds();
            if (store.state().orientation() == Orientation.HORIZONTAL) {
                int width = rect.intWidth();
                return width <= 1 ? 0 : (x - rect.x()) / (double) (width - 1);
            }
            int height = rect.intHeight();
            return height <= 1 ? 0 : 1 - (y - rect.y()) / (double) (height - 1);
        }

        @Override
        protected boolean handleKey(Cx cx, KeyEvent key) {
            return store.stepByKey(key);
        }

        @Override
        protected boolean handleMouse(Cx cx, MouseEvent event) {
            SliderState s = store.state();
            if (s.disabled()) {
                cx.preventDefault();
                return !event.isScroll();
            }
            switch (event.kind()) {
                case DOWN -> {
                    if (event.button() != MouseButton.LEFT || !store.startPointer()) {
                        return false;
                    }
                    store.requestPointerRatio(ratioAt(event.x(), event.y()));
                    return true;
                }
                case DRAG -> {
                    if (!store.hasActivePointer()) {
                        return false;
                    }
                    store.markPointerDragging();
                    store.requestPointerRatio(ratioAt(event.x(), event.y()));
                    return true;
                }
                case UP -> {
                    if (!store.hasActivePointer()) {
                        return false;
                    }
                    store.finishPointer();
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }

        @Override
        protected void handleFocusChange(Cx cx, boolean focused) {
            if (!focused) {
                store.cancelPointer();
            }
            store.setFocused(focused && isFocused());
        }

        @Override
        protected void onDestroy() {
            store.cancelPointer();
            cleanups.run();
            super.onDestroy();
        }
    }

    /** A passive part that re-renders on every slider state change. */
    abstract static class Passive<SELF extends Passive<SELF>> extends PartBox<SELF> {
        private final SliderStore store;

        Passive(App app, Root root) {
            super(app);
            this.store = root.store();
            addCleanup(store.subscribe(state -> requestRender()));
        }

        public SliderState state() {
            return store.state();
        }
    }

    /** The filled part of the track; passive, positioned by a recipe. */
    public static class Range extends Passive<Range> {
        public Range(App app, Root root) {
            super(app, root);
        }
    }

    /** The value marker; passive, positioned by a recipe. */
    public static class Thumb extends Passive<Thumb> {
        public Thumb(App app, Root root) {
            super(app, root);
        }
    }
}
