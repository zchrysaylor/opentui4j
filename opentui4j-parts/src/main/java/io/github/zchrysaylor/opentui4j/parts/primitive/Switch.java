package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Pressable;
import io.github.zchrysaylor.opentui4j.parts.Store;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * An on/off switch, as tuiparts' {@code @tuiparts/core/switch}: {@link Root} toggles on press; {@link Thumb} stays
 * mounted in both states and re-renders as the state changes, so a recipe can move it along a track.
 */
public final class Switch {
    private Switch() {}

    /** Observable switch state. */
    public record SwitchState(boolean checked, boolean disabled, boolean focused) {}

    /** Framework-neutral checked state owner, controlled or uncontrolled. */
    public static final class SwitchStore extends Store<SwitchState> {
        private boolean controlled;
        private BiConsumer<? super Boolean, ? super PressDetails> onCheckedChange;

        public SwitchStore() {
            this(false);
        }

        public SwitchStore(boolean defaultChecked) {
            super(new SwitchState(defaultChecked, false, false));
        }

        public static SwitchStore controlled(boolean checked) {
            SwitchStore store = new SwitchStore(checked);
            store.controlled = true;
            return store;
        }

        public void requestToggle(PressDetails details) {
            SwitchState s = state();
            if (s.disabled()) {
                return;
            }
            boolean next = !s.checked();
            if (!controlled) {
                update(new SwitchState(next, false, s.focused()));
            }
            if (onCheckedChange != null) {
                onCheckedChange.accept(next, details);
            }
        }

        /** Sets a controlled checked state; {@code null} or {@link #release()} releases control. */
        public void setChecked(Boolean checked) {
            if (checked == null) {
                release();
                return;
            }
            controlled = true;
            SwitchState s = state();
            update(new SwitchState(checked, s.disabled(), s.focused()));
        }

        /** Releases controlled ownership so the store manages its own checked state again. */
        public void release() {
            controlled = false;
        }

        public void setDisabled(boolean disabled) {
            SwitchState s = state();
            update(new SwitchState(s.checked(), disabled, !disabled && s.focused()));
        }

        public void setFocused(boolean focused) {
            SwitchState s = state();
            if (s.disabled() && focused) {
                return;
            }
            update(new SwitchState(s.checked(), s.disabled(), focused));
        }

        public void setOnCheckedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            this.onCheckedChange = handler;
        }
    }

    /** The focusable, press-toggled switch. */
    public static class Root extends Pressable<Root> {
        private final SwitchStore store;

        public Root(App app) {
            this(app, new SwitchStore());
        }

        public Root(App app, SwitchStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            addCleanup(store.subscribe(state -> syncPressable()));
            syncPressable();
        }

        public SwitchStore store() {
            return store;
        }

        public SwitchState state() {
            return store.state();
        }

        public boolean isChecked() {
            return store.state().checked();
        }

        public Root checked(Boolean checked) {
            store.setChecked(checked);
            return this;
        }

        public Root disabled(boolean disabled) {
            store.setDisabled(disabled);
            return this;
        }

        public Root onCheckedChange(BiConsumer<? super Boolean, ? super PressDetails> handler) {
            store.setOnCheckedChange(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super SwitchState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }

        @Override
        protected void handlePress(PressDetails details) {
            store.requestToggle(details);
        }

        @Override
        protected boolean pressableDisabled() {
            return store.state().disabled();
        }

        @Override
        protected void handleFocusChange(Cx cx, boolean focused) {
            super.handleFocusChange(cx, focused);
            store.setFocused(focused && isFocused());
        }
    }

    /** The switch's thumb: always mounted, re-rendering on every state change. */
    public static class Thumb extends PartBox<Thumb> {
        private final SwitchStore store;

        public Thumb(App app, Root root) {
            this(app, root.store());
        }

        public Thumb(App app, SwitchStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            addCleanup(store.subscribe(state -> requestRender()));
        }

        public SwitchState state() {
            return store.state();
        }

        /** Subscribes to state changes for this thumb's lifetime, such as to move it along a track. */
        public Thumb onStateChange(Consumer<? super SwitchState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }
}
