package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.parts.Cleanups;
import io.github.zchrysaylor.opentui4j.parts.Decimals;
import io.github.zchrysaylor.opentui4j.parts.Keys;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Pressable;
import io.github.zchrysaylor.opentui4j.parts.Store;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * A numeric field, as tuiparts' {@code @tuiparts/core/number-field}: {@link Root} owns a {@link NumberFieldStore};
 * {@link Input} edits a draft (committed, clamped, and reformatted on Enter or blur) and steps with Up / Down
 * (Shift or Page Up / Page Down for the large step) and Home / End to finite bounds; {@link Increment} and
 * {@link Decrement} step on press; {@link ScrubArea} changes the value by one step per cell of horizontal drag.
 * Arithmetic is decimal-safe.
 */
public final class NumberField {
    private NumberField() {}

    private static final Pattern DRAFT = Pattern.compile("[+-]?\\d*(\\.\\d*)?");
    private static final Pattern COMPLETE = Pattern.compile("[+-]?(\\d+(\\.\\d+)?|\\.\\d+)");

    /** Observable number field state; {@code value} is {@code null} while empty. */
    public record NumberFieldState(Double value, String draft, Double min, Double max, double step, double largeStep,
            boolean disabled, boolean readOnly, boolean focused, boolean scrubbing) {
        public NumberFieldState {
            Objects.requireNonNull(draft, "draft");
        }

        NumberFieldState with(Double v, String d) {
            return new NumberFieldState(v, d, min, max, step, largeStep, disabled, readOnly, focused, scrubbing);
        }

        NumberFieldState withFlags(boolean dis, boolean ro, boolean foc, boolean scr) {
            return new NumberFieldState(value, draft, min, max, step, largeStep, dis, ro, foc, scr);
        }
    }

    /** What produced one value request. */
    public enum Reason {
        INPUT,
        INPUT_CLEAR,
        INPUT_COMMIT,
        KEYBOARD,
        INCREMENT,
        DECREMENT,
        SCRUB
    }

    /** Details of one value request or commit. */
    public record NumberFieldChangeDetails(Reason reason, PressDetails.Source source) {}

    /** Formats a value as the field shows it: empty for {@code null}, no trailing zeros. */
    public static String format(Double value) {
        return value == null ? "" : Decimals.format(value);
    }

    /** Framework-neutral numeric value, draft, step, and commit owner. */
    public static final class NumberFieldStore extends Store<NumberFieldState> {
        private boolean controlled;
        private boolean inputDirty;
        private BiConsumer<? super Double, ? super NumberFieldChangeDetails> onValueChange;
        private BiConsumer<? super Double, ? super NumberFieldChangeDetails> onValueCommit;
        private double scrubInitial;
        private Double scrubLastRequested;
        private int scrubLastDelta;

        /** An empty, unbounded field with step 1 and large step 10. */
        public NumberFieldStore() {
            this(null, null, null, 1);
        }

        public NumberFieldStore(Double defaultValue, Double min, Double max, double step) {
            this(defaultValue, min, max, step, step * 10);
        }

        public NumberFieldStore(Double defaultValue, Double min, Double max, double step, double largeStep) {
            super(initial(defaultValue, min, max, step, largeStep));
        }

        private static NumberFieldState initial(Double value, Double min, Double max, double step, double largeStep) {
            checkBounds(min, max);
            if (!(step > 0) || !(largeStep > 0) || !Double.isFinite(step) || !Double.isFinite(largeStep)) {
                throw new IllegalArgumentException("NumberField steps must be positive finite numbers");
            }
            Double clamped = value == null ? null : clamp(value, min, max);
            return new NumberFieldState(clamped, format(clamped), min, max, step, largeStep, false, false, false,
                    false);
        }

        private static void checkBounds(Double min, Double max) {
            if (min != null && max != null && min > max) {
                throw new IllegalArgumentException("NumberField min cannot exceed max");
            }
        }

        private static double clamp(double value, Double min, Double max) {
            double result = value;
            if (min != null) {
                result = Math.max(min, result);
            }
            if (max != null) {
                result = Math.min(max, result);
            }
            return result;
        }

        private double clamp(double value) {
            return clamp(value, state().min(), state().max());
        }

        private boolean inBounds(double value) {
            NumberFieldState s = state();
            return (s.min() == null || value >= s.min()) && (s.max() == null || value <= s.max());
        }

        /** Sets a controlled value (clamped); call {@link #release()} to return to uncontrolled ownership. */
        public void setValue(Double value) {
            controlled = true;
            Double clamped = value == null ? null : clamp(value);
            inputDirty = false;
            update(state().with(clamped, format(clamped)));
        }

        public void release() {
            controlled = false;
        }

        public void setBounds(Double min, Double max) {
            checkBounds(min, max);
            NumberFieldState s = state();
            Double value = s.value() == null ? null : clamp(s.value(), min, max);
            update(new NumberFieldState(value, Objects.equals(value, s.value()) ? s.draft() : format(value), min, max,
                    s.step(), s.largeStep(), s.disabled(), s.readOnly(), s.focused(), s.scrubbing()));
        }

        public void setDisabled(boolean disabled) {
            NumberFieldState s = state();
            update(s.withFlags(disabled, s.readOnly(), !disabled && s.focused(), !disabled && s.scrubbing()));
        }

        public void setReadOnly(boolean readOnly) {
            NumberFieldState s = state();
            update(s.withFlags(s.disabled(), readOnly, s.focused(), !readOnly && s.scrubbing()));
        }

        public void setFocused(boolean focused) {
            NumberFieldState s = state();
            if (focused && s.disabled()) {
                return;
            }
            update(s.withFlags(s.disabled(), s.readOnly(), focused, s.scrubbing()));
        }

        public void setOnValueChange(BiConsumer<? super Double, ? super NumberFieldChangeDetails> handler) {
            this.onValueChange = handler;
        }

        public void setOnValueCommit(BiConsumer<? super Double, ? super NumberFieldChangeDetails> handler) {
            this.onValueCommit = handler;
        }

        /** Accepts one input draft; returns {@code false} (and changes nothing) for a non-numeric draft. */
        public boolean editInput(String draft) {
            NumberFieldState s = state();
            if (s.disabled() || s.readOnly() || draft == null || !DRAFT.matcher(draft).matches()) {
                return false;
            }
            if (draft.equals(s.draft())) {
                return true;
            }
            inputDirty = true;
            Double requested = null;
            NumberFieldChangeDetails details = null;
            boolean request = false;
            if (draft.isEmpty()) {
                request = true;
                details = new NumberFieldChangeDetails(Reason.INPUT_CLEAR, PressDetails.Source.KEYBOARD);
            } else if (COMPLETE.matcher(draft).matches()) {
                double parsed = new BigDecimal(draft).doubleValue();
                if (inBounds(parsed)) {
                    request = true;
                    requested = parsed;
                    details = new NumberFieldChangeDetails(Reason.INPUT, PressDetails.Source.KEYBOARD);
                }
            }
            if (!request || Objects.equals(requested, s.value())) {
                update(s.with(s.value(), draft));
                return true;
            }
            update(s.with(controlled ? s.value() : requested, draft));
            if (onValueChange != null) {
                onValueChange.accept(requested, details);
            }
            return true;
        }

        /** Commits the draft: parses, clamps, and reformats it, or restores the value for an incomplete draft. */
        public void commitInput() {
            NumberFieldState s = state();
            if (!inputDirty || s.disabled() || s.readOnly()) {
                return;
            }
            inputDirty = false;
            Double requested;
            if (s.draft().isEmpty()) {
                requested = null;
            } else if (COMPLETE.matcher(s.draft()).matches()) {
                requested = clamp(new BigDecimal(s.draft()).doubleValue());
            } else {
                requested = s.value();
            }
            NumberFieldChangeDetails details = new NumberFieldChangeDetails(Reason.INPUT_COMMIT,
                    PressDetails.Source.KEYBOARD);
            boolean changed = !Objects.equals(requested, s.value());
            if (changed) {
                if (!controlled) {
                    update(state().with(requested, state().draft()));
                }
                if (onValueChange != null) {
                    onValueChange.accept(requested, details);
                }
            }
            Double observed = controlled ? state().value() : requested;
            update(state().with(state().value(), format(observed)));
            if (onValueCommit != null) {
                onValueCommit.accept(requested, details);
            }
        }

        /** Steps for Up / Down / Page Up / Page Down and goes to finite bounds for Home / End. */
        public boolean stepByKey(KeyEvent key) {
            NumberFieldState s = state();
            if (s.disabled() || s.readOnly()) {
                return false;
            }
            boolean shift = Keys.shiftOnly(key);
            if (!Keys.plain(key) && !shift) {
                return false;
            }
            KeyCode code = key.code();
            Double requested;
            if (code == KeyCode.Special.HOME && s.min() != null) {
                requested = s.min();
            } else if (code == KeyCode.Special.END && s.max() != null) {
                requested = s.max();
            } else {
                int direction = code == KeyCode.Special.UP || code == KeyCode.Special.PAGE_UP ? 1
                        : code == KeyCode.Special.DOWN || code == KeyCode.Special.PAGE_DOWN ? -1 : 0;
                if (direction == 0) {
                    return false;
                }
                boolean large = shift || code == KeyCode.Special.PAGE_UP || code == KeyCode.Special.PAGE_DOWN;
                double amount = large ? s.largeStep() : s.step();
                requested = clamp(Decimals.add(base(), direction * amount));
            }
            requestAndCommit(requested, new NumberFieldChangeDetails(Reason.KEYBOARD, PressDetails.Source.KEYBOARD));
            return true;
        }

        /** Steps once for an Increment ({@code +1}) or Decrement ({@code -1}) press. */
        public void stepByPress(int direction, PressDetails press) {
            int sign = Integer.signum(direction);
            if (sign == 0 || isStepDisabled(sign)) {
                return;
            }
            double requested = clamp(Decimals.add(base(), sign * state().step()));
            requestAndCommit(requested, new NumberFieldChangeDetails(sign > 0 ? Reason.INCREMENT : Reason.DECREMENT,
                    press.source()));
        }

        /** Whether stepping in {@code direction} is unavailable: disabled, read-only, or at that bound. */
        public boolean isStepDisabled(int direction) {
            NumberFieldState s = state();
            if (s.disabled() || s.readOnly()) {
                return true;
            }
            if (direction > 0 && s.max() != null) {
                return s.value() != null && s.value() >= s.max();
            }
            if (direction < 0 && s.min() != null) {
                return s.value() != null && s.value() <= s.min();
            }
            return false;
        }

        private double base() {
            Double value = state().value();
            if (inputDirty && COMPLETE.matcher(state().draft()).matches()) {
                return new BigDecimal(state().draft()).doubleValue();
            }
            return value == null ? 0 : value;
        }

        /** Begins one scrub gesture. */
        public boolean startScrub() {
            NumberFieldState s = state();
            if (s.disabled() || s.readOnly() || s.scrubbing()) {
                return false;
            }
            scrubInitial = s.value() == null ? 0 : s.value();
            scrubLastRequested = null;
            scrubLastDelta = 0;
            update(s.withFlags(s.disabled(), s.readOnly(), s.focused(), true));
            return true;
        }

        /** Applies one absolute horizontal displacement in cells since the gesture began. */
        public void scrub(int delta) {
            NumberFieldState s = state();
            if (!s.scrubbing() || delta == scrubLastDelta) {
                return;
            }
            scrubLastDelta = delta;
            double requested = clamp(Decimals.add(scrubInitial, Decimals.multiply(delta, s.step())));
            if (scrubLastRequested != null && scrubLastRequested == requested) {
                return;
            }
            scrubLastRequested = requested;
            request(requested, new NumberFieldChangeDetails(Reason.SCRUB, PressDetails.Source.POINTER));
        }

        /** Finishes the scrub gesture, committing once if it moved the value. */
        public void finishScrub() {
            NumberFieldState s = state();
            if (!s.scrubbing()) {
                return;
            }
            Double requested = scrubLastRequested;
            scrubLastRequested = null;
            scrubLastDelta = 0;
            update(s.withFlags(s.disabled(), s.readOnly(), s.focused(), false));
            if (requested != null && onValueCommit != null) {
                onValueCommit.accept(requested, new NumberFieldChangeDetails(Reason.SCRUB,
                        PressDetails.Source.POINTER));
            }
        }

        /** Cancels the scrub gesture without committing. */
        public void cancelScrub() {
            NumberFieldState s = state();
            scrubLastRequested = null;
            scrubLastDelta = 0;
            if (s.scrubbing()) {
                update(s.withFlags(s.disabled(), s.readOnly(), s.focused(), false));
            }
        }

        private void requestAndCommit(Double requested, NumberFieldChangeDetails details) {
            if (request(requested, details) && onValueCommit != null) {
                onValueCommit.accept(requested, details);
            }
        }

        private boolean request(Double requested, NumberFieldChangeDetails details) {
            NumberFieldState s = state();
            if (s.disabled() || s.readOnly()) {
                return false;
            }
            if (Objects.equals(requested, s.value())) {
                if (inputDirty) {
                    inputDirty = false;
                    update(s.with(s.value(), format(s.value())));
                }
                return false;
            }
            inputDirty = false;
            if (!controlled) {
                update(s.with(requested, format(requested)));
            }
            if (onValueChange != null) {
                onValueChange.accept(requested, details);
            }
            if (controlled) {
                update(state().with(state().value(), format(state().value())));
            }
            return true;
        }
    }

    /** The field's ownership boundary. */
    public static class Root extends PartBox<Root> {
        private final NumberFieldStore store;

        public Root(App app) {
            this(app, new NumberFieldStore());
        }

        public Root(App app, NumberFieldStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            row();
        }

        public NumberFieldStore store() {
            return store;
        }

        public NumberFieldState state() {
            return store.state();
        }

        public Double value() {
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

        public Root onValueChange(BiConsumer<? super Double, ? super NumberFieldChangeDetails> handler) {
            store.setOnValueChange(handler);
            return this;
        }

        public Root onValueCommit(BiConsumer<? super Double, ? super NumberFieldChangeDetails> handler) {
            store.setOnValueCommit(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super NumberFieldState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }

    /** The editable draft: an {@link io.github.zchrysaylor.opentui4j.parts.primitive.Input} kept in step with the store. */
    public static class Input extends io.github.zchrysaylor.opentui4j.parts.primitive.Input {
        private final NumberFieldStore store;

        public Input(App app, Root root) {
            this(app, root.store());
        }

        public Input(App app, NumberFieldStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            super.value(store.state().draft());
            onChange((cx, text) -> {
                if (!store.editInput(text)) {
                    super.value(store.state().draft());
                }
            });
            addCleanup(store.subscribe(state -> sync()));
            sync();
        }

        private void sync() {
            if (isDestroyed()) {
                return;
            }
            NumberFieldState s = store.state();
            if (!value().equals(s.draft())) {
                super.value(s.draft());
            }
            if (isDisabled() != s.disabled()) {
                super.disabled(s.disabled());
            }
        }

        public NumberFieldStore store() {
            return store;
        }

        public NumberFieldState state() {
            return store.state();
        }

        @Override
        public Input focus() {
            super.focus();
            return this;
        }

        @Override
        protected boolean handleKey(Cx cx, KeyEvent key) {
            if (isDisabled()) {
                return false;
            }
            if (store.stepByKey(key)) {
                return true;
            }
            if (Keys.plain(key) && Keys.isEnter(key)) {
                store.commitInput();
                return true;
            }
            if (store.state().readOnly() && !key.text().isEmpty()) {
                return true;
            }
            return super.handleKey(cx, key);
        }

        @Override
        protected boolean handlePaste(Cx cx, String text) {
            if (isDisabled() || store.state().readOnly()) {
                return false;
            }
            return super.handlePaste(cx, text);
        }

        @Override
        protected void handleFocusChange(Cx cx, boolean focused) {
            super.handleFocusChange(cx, focused);
            store.setFocused(focused && isFocused());
            if (!focused) {
                store.commitInput();
            }
        }
    }

    /** Backwards-compatible alias for {@link Input}. */
    public static class InputField extends Input {
        public InputField(App app, Root root) {
            super(app, root);
        }

        public InputField(App app, NumberFieldStore store) {
            super(app, store);
        }
    }

    /** Shared behavior of the step buttons: they press without taking focus and are not tab stops. */
    public abstract static class StepButton<SELF extends StepButton<SELF>> extends Pressable<SELF> {
        private final NumberFieldStore store;
        private final int direction;

        protected StepButton(App app, NumberFieldStore store, int direction) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            this.direction = direction;
            addCleanup(store.subscribe(state -> syncPressable()));
            syncPressable();
        }

        public NumberFieldStore store() {
            return store;
        }

        /** Whether this step is unavailable now. */
        public boolean isDisabled() {
            return store.isStepDisabled(direction);
        }

        @Override
        protected void handlePress(PressDetails details) {
            store.stepByPress(direction, details);
        }

        @Override
        protected boolean pressableDisabled() {
            return store.isStepDisabled(direction);
        }

        @Override
        protected boolean pressableTabbable() {
            return false;
        }

        @Override
        protected boolean focusOnPointerPress() {
            return false;
        }
    }

    /** Steps the value up by one step on press. */
    public static class Increment extends StepButton<Increment> {
        public Increment(App app, Root root) {
            super(app, root.store(), 1);
        }
    }

    /** Steps the value down by one step on press. */
    public static class Decrement extends StepButton<Decrement> {
        public Decrement(App app, Root root) {
            super(app, root.store(), -1);
        }
    }

    /** Changes the value by one step per cell of horizontal primary-button drag. */
    public static class ScrubArea extends PartBox<ScrubArea> {
        private final NumberFieldStore store;
        private int originX;

        public ScrubArea(App app, Root root) {
            super(app);
            this.store = root.store();
        }

        @Override
        protected boolean handleMouse(Cx cx, MouseEvent event) {
            switch (event.kind()) {
                case DOWN -> {
                    if (event.button() != MouseButton.LEFT || !store.startScrub()) {
                        return false;
                    }
                    originX = event.x();
                    cx.preventDefault();
                    return true;
                }
                case DRAG -> {
                    if (!store.state().scrubbing()) {
                        return false;
                    }
                    store.scrub(event.x() - originX);
                    return true;
                }
                case UP -> {
                    if (!store.state().scrubbing()) {
                        return false;
                    }
                    store.finishScrub();
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }

        @Override
        protected void onDestroy() {
            store.cancelScrub();
            super.onDestroy();
        }
    }
}
