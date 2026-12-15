package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.parts.Keys;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.Pressable;
import io.github.zchrysaylor.opentui4j.parts.Store;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A modal dialog, as tuiparts' {@code @tuiparts/core/dialog}.
 *
 * <p>{@link Root} owns a {@link DialogStore}; {@link Trigger} opens it; {@link Portal} (mount it on
 * {@code app.root()}) hosts the {@link Backdrop} and {@link Popup} layers, shown only while the dialog is open;
 * {@link Close} dismisses it; {@link Title} and {@link Description} are semantic text.
 *
 * <p>Per app, one coordinator stacks open dialogs: each layer paints above the previous ({@code zIndex}
 * {@code 1000 + 10 * depth}, backdrop {@code +1}, popup {@code +2}); while any is open, Escape dismisses the topmost and
 * Tab / Shift+Tab cycle focus inside its popup before any widget sees the key. Opening focuses the popup's first
 * focusable descendant (or the popup); closing the topmost restores focus to the widget focused when it opened.
 * Dismissals by the user (trigger, Escape, backdrop, close) are cancelable through
 * {@link DialogOpenChangeDetails#preventDefault()}.
 */
public final class Dialog {
    private Dialog() {}

    /** Why the open state is changing. */
    public enum Reason {
        TRIGGER,
        ESCAPE,
        OUTSIDE,
        CLOSE,
        ACTION,
        PROGRAMMATIC
    }

    /** Observable dialog state. */
    public record DialogState(boolean open) {}

    /** Details of one open-state request; cancelable requests can be prevented by the handler. */
    public static final class DialogOpenChangeDetails {
        private final boolean open;
        private final Reason reason;
        private final boolean cancelable;
        private boolean prevented;

        DialogOpenChangeDetails(boolean open, Reason reason, boolean cancelable) {
            this.open = open;
            this.reason = reason;
            this.cancelable = cancelable;
        }

        public boolean open() {
            return open;
        }

        public Reason reason() {
            return reason;
        }

        public boolean cancelable() {
            return cancelable;
        }

        /** Keeps a cancelable request from changing the state; ignored otherwise. */
        public void preventDefault() {
            if (cancelable) {
                prevented = true;
            }
        }

        public boolean isDefaultPrevented() {
            return prevented;
        }

        @Override
        public String toString() {
            return "DialogOpenChangeDetails[open=" + open + ", reason=" + reason + ", cancelable=" + cancelable
                    + ", prevented=" + prevented + "]";
        }
    }

    /** Framework-neutral open state owner, controlled or uncontrolled, bound to one app's coordinator. */
    public static final class DialogStore extends Store<DialogState> {
        private final App app;
        private boolean controlled;
        private BiConsumer<? super Boolean, ? super DialogOpenChangeDetails> onOpenChange;

        public DialogStore(App app) {
            this(app, false);
        }

        public DialogStore(App app, boolean defaultOpen) {
            super(new DialogState(defaultOpen));
            this.app = Objects.requireNonNull(app, "app");
        }

        public static DialogStore controlled(App app, boolean open) {
            DialogStore store = new DialogStore(app, open);
            store.controlled = true;
            return store;
        }

        public App app() {
            return app;
        }

        public boolean isOpen() {
            return state().open();
        }

        /** Requests an open-state change; returns whether the handler let it through. */
        public boolean requestOpen(boolean open, Reason reason, boolean cancelable) {
            if (open == state().open()) {
                return false;
            }
            DialogOpenChangeDetails details = new DialogOpenChangeDetails(open, reason, cancelable);
            if (onOpenChange != null) {
                onOpenChange.accept(open, details);
            }
            if (details.isDefaultPrevented()) {
                return false;
            }
            if (!controlled) {
                apply(open);
            }
            return true;
        }

        /** Opens or closes programmatically (not cancelable). */
        public boolean setOpen(boolean open) {
            return requestOpen(open, Reason.PROGRAMMATIC, false);
        }

        /** Sets a controlled open state; {@code null} or {@link #release()} releases control. */
        public void setControlledOpen(Boolean open) {
            if (open == null) {
                release();
                return;
            }
            controlled = true;
            apply(open);
        }

        /** Releases controlled ownership so the store manages its own open state again. */
        public void release() {
            controlled = false;
        }

        public void setOnOpenChange(BiConsumer<? super Boolean, ? super DialogOpenChangeDetails> handler) {
            this.onOpenChange = handler;
        }

        /** Releases this store's coordinator layer and listeners. */
        public void destroy() {
            DialogCoordinator.existing(app).ifPresent(coordinator -> coordinator.dispose(this));
            clearListeners();
            onOpenChange = null;
        }

        private void apply(boolean open) {
            boolean wasOpen = state().open();
            if (wasOpen == open) {
                return;
            }
            // Update the snapshot first so the coordinator sees the new state, then notify subscribers.
            pending = new DialogState(open);
            DialogCoordinator.forApp(app).stateChanged(this, wasOpen);
            notifyState();
        }

        private DialogState pending;

        private void notifyState() {
            DialogState next = pending;
            pending = null;
            if (next != null) {
                update(next);
            }
        }

        boolean effectiveOpen() {
            return pending != null ? pending.open() : state().open();
        }
    }

    // ---- coordinator ---------------------------------------------------------------------------------------------

    private static final class Layer {
        final DialogStore store;
        Portal portal;
        Popup popup;
        Backdrop backdrop;
        Renderable<?> capturedFocus;

        Layer(DialogStore store) {
            this.store = store;
        }
    }

    /** Coordinates the dialog layers of one app; stored per-app via {@link App#attachment} for thread safety and GC. */
    static final class DialogCoordinator implements AutoCloseable {
        private final App app;
        private final Map<DialogStore, Layer> registrations = new LinkedHashMap<>();
        private final List<Layer> openLayers = new ArrayList<>();
        private HandlerId keyHandler;

        private DialogCoordinator(App app) {
            this.app = app;
        }

        static DialogCoordinator forApp(App app) {
            return app.attachment(DialogCoordinator.class, DialogCoordinator::new);
        }

        static Optional<DialogCoordinator> existing(App app) {
            return app.findAttachment(DialogCoordinator.class);
        }

        @Override
        public void close() {
            if (keyHandler != null && !app.isClosed()) {
                app.removeHandler(keyHandler);
            }
            keyHandler = null;
            openLayers.clear();
            registrations.clear();
        }

        /** The open dialogs' stores, bottom first. */
        List<DialogStore> openStack() {
            return openLayers.stream().map(layer -> layer.store).toList();
        }

        void attach(DialogStore store, Portal portal) {
            Layer layer = layerFor(store);
            layer.portal = portal;
            listen();
            sync(layer);
            if (store.effectiveOpen()) {
                open(layer);
            }
        }

        void detach(DialogStore store, Portal portal) {
            Layer layer = registrations.get(store);
            if (layer == null || layer.portal != portal) {
                return;
            }
            remove(layer, !app.isClosed());
            registrations.remove(store);
            releaseIfUnused();
        }

        void setPopup(DialogStore store, Popup popup) {
            Layer layer = layerFor(store);
            layer.popup = popup;
            sync(layer);
            if (store.effectiveOpen()) {
                focusInitial(layer);
            }
        }

        void setBackdrop(DialogStore store, Backdrop backdrop) {
            Layer layer = layerFor(store);
            layer.backdrop = backdrop;
            sync(layer);
        }

        void stateChanged(DialogStore store, boolean wasOpen) {
            Layer layer = layerFor(store);
            boolean open = store.effectiveOpen();
            if (open && !wasOpen) {
                open(layer);
            }
            if (!open && wasOpen) {
                remove(layer, true);
            }
            sync(layer);
        }

        void dispose(DialogStore store) {
            Layer layer = registrations.get(store);
            if (layer == null) {
                return;
            }
            remove(layer, true);
            registrations.remove(store);
            releaseIfUnused();
        }

        void setRestorationTarget(DialogStore store, Renderable<?> target) {
            layerFor(store).capturedFocus = target;
        }

        boolean requestBackdropDismissal(DialogStore store) {
            if (top() == null || top().store != store) {
                return false;
            }
            return store.requestOpen(false, Reason.OUTSIDE, true);
        }

        private Layer layerFor(DialogStore store) {
            return registrations.computeIfAbsent(store, Layer::new);
        }

        private Layer top() {
            return openLayers.isEmpty() ? null : openLayers.getLast();
        }

        private void open(Layer layer) {
            if (layer.portal == null) {
                return;
            }
            if (layer.capturedFocus == null) {
                layer.capturedFocus = app.focused();
            }
            openLayers.remove(layer);
            openLayers.add(layer);
            syncAll();
            focusInitial(layer);
        }

        private void remove(Layer layer, boolean restoreFocus) {
            int index = openLayers.indexOf(layer);
            if (index < 0) {
                return;
            }
            boolean wasTop = index == openLayers.size() - 1;
            Renderable<?> target = layer.capturedFocus;
            openLayers.remove(index);
            syncAll();
            if (restoreFocus && wasTop) {
                Layer parent = top();
                if (target != null && isLiveFocusTarget(target)) {
                    app.focus(target);
                } else if (parent != null && parent.popup != null) {
                    focusInitial(parent);
                } else if (app.focused() != null && layer.portal != null && app.focused().isWithin(layer.portal)) {
                    app.blur();
                }
            }
            layer.capturedFocus = null;
        }

        private void handleKey(Cx cx, KeyEvent key) {
            Layer layer = top();
            if (layer == null || !layer.store.isOpen() || key.isRelease()) {
                return;
            }
            if (Keys.plain(key) && Keys.is(key, KeyCode.Special.ESCAPE)) {
                layer.store.requestOpen(false, Reason.ESCAPE, true);
                cx.preventDefault();
                cx.stopPropagation();
                return;
            }
            if ((Keys.plain(key) || Keys.shiftOnly(key)) && Keys.isTab(key) && layer.popup != null) {
                layer.popup.moveFocus(Keys.isBackTab(key) ? -1 : 1);
                cx.preventDefault();
                cx.stopPropagation();
            }
        }

        private void focusInitial(Layer layer) {
            if (top() != layer || !layer.store.effectiveOpen() || layer.popup == null) {
                return;
            }
            layer.popup.focusInitial();
        }

        private void syncAll() {
            for (Layer layer : List.copyOf(registrations.values())) {
                sync(layer);
            }
        }

        private void sync(Layer layer) {
            int index = openLayers.indexOf(layer);
            boolean visible = index >= 0 && layer.store.effectiveOpen() && layer.portal != null;
            int zIndex = 1000 + Math.max(index, 0) * 10;
            if (layer.portal != null && !layer.portal.isDestroyed()) {
                layer.portal.showLayer(visible, zIndex);
            }
            if (layer.backdrop != null && !layer.backdrop.isDestroyed()) {
                layer.backdrop.showLayer(visible, zIndex + 1);
            }
            if (layer.popup != null && !layer.popup.isDestroyed()) {
                layer.popup.showLayer(visible, zIndex + 2);
            }
        }

        private boolean isLiveFocusTarget(Renderable<?> target) {
            return !target.isDestroyed() && target.isAttached() && target.isShown() && target.isFocusable();
        }

        private void listen() {
            if (keyHandler == null) {
                keyHandler = app.onKeyPrepend(this::handleKey);
            }
        }

        private void releaseIfUnused() {
            if (!registrations.isEmpty()) {
                return;
            }
            if (keyHandler != null && !app.isClosed()) {
                app.removeHandler(keyHandler);
            }
            keyHandler = null;
            app.removeAttachment(DialogCoordinator.class);
        }
    }

    /** The open dialog stores of {@code app}, bottom first. */
    public static List<DialogStore> openDialogs(App app) {
        return DialogCoordinator.existing(app).map(DialogCoordinator::openStack).orElse(List.of());
    }

    // ---- parts ---------------------------------------------------------------------------------------------------

    /** The ownership boundary: it holds the store; destroying it releases a store it created. */
    public static class Root extends PartBox<Root> {
        private final DialogStore store;

        public Root(App app) {
            this(app, new DialogStore(app), true);
        }

        public Root(App app, boolean defaultOpen) {
            this(app, new DialogStore(app, defaultOpen), true);
        }

        public Root(App app, DialogStore store) {
            this(app, store, false);
        }

        private Root(App app, DialogStore store, boolean owns) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            if (owns) {
                addCleanup(store::destroy);
            }
        }

        public DialogStore store() {
            return store;
        }

        public DialogState state() {
            return store.state();
        }

        public boolean isOpen() {
            return store.isOpen();
        }

        public Root onOpenChange(BiConsumer<? super Boolean, ? super DialogOpenChangeDetails> handler) {
            store.setOnOpenChange(handler);
            return this;
        }

        public Root onStateChange(Consumer<? super DialogState> listener) {
            addCleanup(store.subscribe(listener));
            return this;
        }
    }

    /** Opens the dialog on press; focus returns here when it closes. */
    public static class Trigger extends Pressable<Trigger> {
        private final DialogStore store;
        private boolean disabled;

        public Trigger(App app, Root root) {
            this(app, root.store());
        }

        public Trigger(App app, DialogStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
        }

        public DialogStore store() {
            return store;
        }

        public Trigger disabled(boolean disabled) {
            this.disabled = disabled;
            syncPressable();
            return this;
        }

        public boolean isDisabled() {
            return disabled;
        }

        @Override
        protected boolean pressableDisabled() {
            return disabled;
        }

        @Override
        public boolean press() {
            if (isDestroyed() || pressableDisabled()) {
                return false;
            }
            return open();
        }

        @Override
        protected void handlePress(PressDetails details) {
            open();
        }

        private boolean open() {
            DialogCoordinator.forApp(app()).setRestorationTarget(store, this);
            boolean changed = store.requestOpen(true, Reason.TRIGGER, true);
            // A canceled or controlled request has not moved focus into a popup.
            if (!store.isOpen()) {
                focus();
            }
            return changed;
        }
    }

    /** A dialog layer the coordinator shows, hides, and stacks. */
    abstract static class LayerBox<SELF extends LayerBox<SELF>> extends PartBox<SELF> {
        LayerBox(App app) {
            super(app);
        }

        final void showLayer(boolean visible, int zIndex) {
            zIndex(zIndex);
            super.visible(visible);
        }
    }

    /** Hosts the backdrop and popup; mount it on {@code app.root()}. Hidden while the dialog is closed. */
    public static class Portal extends LayerBox<Portal> {
        private final DialogStore store;

        public Portal(App app, Root root) {
            this(app, root.store());
        }

        public Portal(App app, DialogStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            absolute();
            top(0);
            left(0);
            visible(false);
            DialogCoordinator.forApp(app).attach(store, this);
        }

        public DialogStore store() {
            return store;
        }

        @Override
        protected void onDestroy() {
            DialogCoordinator.existing(app()).ifPresent(coordinator -> coordinator.detach(store, this));
            super.onDestroy();
        }
    }

    /** The layer behind the popup; a primary release on it dismisses the topmost dialog ({@link Reason#OUTSIDE}). */
    public static class Backdrop extends LayerBox<Backdrop> {
        private final DialogStore store;

        public Backdrop(App app, Root root) {
            this(app, root.store());
        }

        public Backdrop(App app, DialogStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            visible(false);
            DialogCoordinator.forApp(app).setBackdrop(store, this);
        }

        @Override
        protected boolean handleMouse(Cx cx, MouseEvent event) {
            if (event.kind() == MouseEventKind.DOWN) {
                cx.preventDefault();
                return true;
            }
            if (event.kind() == MouseEventKind.UP
                    && (event.button() == MouseButton.LEFT || event.button() == MouseButton.NONE)) {
                DialogCoordinator.forApp(app()).requestBackdropDismissal(store);
                return true;
            }
            return false;
        }

        @Override
        protected void onDestroy() {
            DialogCoordinator.existing(app()).ifPresent(coordinator -> coordinator.setBackdrop(store, null));
            super.onDestroy();
        }
    }

    /** The dialog's content layer: focusable, and the scope Tab cycles through while it is topmost. */
    public static class Popup extends LayerBox<Popup> {
        private final DialogStore store;
        private final Set<Renderable<?>> targets = new LinkedHashSet<>();
        private Renderable<?> initialFocus;

        public Popup(App app, Root root) {
            this(app, root.store());
        }

        public Popup(App app, DialogStore store) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            focusable(true);
            visible(false);
            DialogCoordinator.forApp(app).setPopup(store, this);
        }

        public DialogStore store() {
            return store;
        }

        /** The renderable focused first when the dialog opens. */
        public Popup initialFocus(Renderable<?> target) {
            this.initialFocus = target;
            return this;
        }

        public Renderable<?> initialFocus() {
            return initialFocus;
        }

        /** Adds a focus target beyond the focusable descendants; the returned action removes it. */
        public Runnable registerFocusable(Renderable<?> target, boolean initial) {
            targets.add(target);
            if (initial) {
                initialFocus = target;
            }
            return () -> {
                targets.remove(target);
                if (initialFocus == target) {
                    initialFocus = null;
                }
            };
        }

        /** Focuses the initial target, the first focusable descendant, or the popup itself. */
        public void focusInitial() {
            app().focus(liveTargets().getFirst());
        }

        /** Moves focus one target forward ({@code 1}) or back ({@code -1}), wrapping. */
        public void moveFocus(int direction) {
            List<Renderable<?>> live = liveTargets();
            Renderable<?> current = app().focused();
            int index = live.indexOf(current);
            if (index < 0) {
                app().focus(direction > 0 ? live.getFirst() : live.getLast());
                return;
            }
            int next = Math.floorMod(index + (direction > 0 ? 1 : -1), live.size());
            app().focus(live.get(next));
        }

        /** The focus targets in order: the initial one first, then descendants and registered ones. */
        public List<Renderable<?>> liveTargets() {
            LinkedHashSet<Renderable<?>> all = new LinkedHashSet<>();
            collect(this, all);
            for (Renderable<?> target : targets) {
                if (isLiveDescendant(target)) {
                    all.add(target);
                }
            }
            List<Renderable<?>> ordered = new ArrayList<>(all);
            if (initialFocus != null && isLiveDescendant(initialFocus)) {
                ordered.remove(initialFocus);
                ordered.addFirst(initialFocus);
            }
            if (ordered.isEmpty()) {
                ordered.add(this);
            }
            return ordered;
        }

        private void collect(Renderable<?> parent, Set<Renderable<?>> out) {
            for (Renderable<?> child : parent.children()) {
                if (child.isDestroyed() || !child.isVisible()) {
                    continue;
                }
                if (child.isFocusable()) {
                    out.add(child);
                }
                collect(child, out);
            }
        }

        private boolean isLiveDescendant(Renderable<?> target) {
            if (target.isDestroyed() || !target.isFocusable()) {
                return false;
            }
            for (Renderable<?> current = target; current != null; current = current.parent()) {
                if (current == this) {
                    return true;
                }
                if (current.isDestroyed() || !current.isVisible()) {
                    return false;
                }
            }
            return false;
        }

        @Override
        protected void onDestroy() {
            DialogCoordinator.existing(app()).ifPresent(coordinator -> coordinator.setPopup(store, null));
            targets.clear();
            super.onDestroy();
        }
    }

    /** Dismisses the dialog on press, with {@link Reason#CLOSE} or {@link Reason#ACTION}. */
    public static class Close extends Pressable<Close> {
        private final DialogStore store;
        private Reason reason;
        private boolean disabled;

        public Close(App app, Root root) {
            this(app, root.store(), Reason.CLOSE);
        }

        public Close(App app, DialogStore store) {
            this(app, store, Reason.CLOSE);
        }

        public Close(App app, DialogStore store, Reason reason) {
            super(app);
            this.store = Objects.requireNonNull(store, "store");
            reason(reason);
        }

        public Reason reason() {
            return reason;
        }

        public Close reason(Reason reason) {
            if (reason != Reason.CLOSE && reason != Reason.ACTION) {
                throw new IllegalArgumentException("a Close reason is CLOSE or ACTION, got " + reason);
            }
            this.reason = reason;
            return this;
        }

        public Close disabled(boolean disabled) {
            this.disabled = disabled;
            syncPressable();
            return this;
        }

        public boolean isDisabled() {
            return disabled;
        }

        @Override
        protected boolean pressableDisabled() {
            return disabled;
        }

        @Override
        public boolean press() {
            return !isDestroyed() && !pressableDisabled() && store.requestOpen(false, reason, true);
        }

        @Override
        protected void handlePress(PressDetails details) {
            store.requestOpen(false, reason, true);
        }
    }

    /** Semantic title text; content and appearance stay caller-owned. */
    public static class Title extends TextRenderable {
        public Title(App app, String content) {
            super(app, content);
        }
    }

    /** Semantic description text; content and appearance stay caller-owned. */
    public static class Description extends TextRenderable {
        public Description(App app, String content) {
            super(app, content);
        }
    }
}
