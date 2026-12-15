package io.github.zchrysaylor.opentui4j.parts;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;

/**
 * Focusable box behavior shared by every press-activated primitive, as tuiparts' {@code PressableRenderable}.
 *
 * <p>The base owns the interaction contract: unmodified Space and Enter press; a primary-button press that starts on
 * the renderable and is released inside it presses (and focuses); disabled state blocks keys, the pointer, focus, and
 * {@link #press()}, and blurs the renderable; the pointer-pressed state clears on release, blur, disable, and destroy.
 * Subclasses define what one press means through {@link #handlePress(PressDetails)} and may claim other keys through
 * {@link #handleUnclaimedKey(Cx, KeyEvent)}.
 *
 * <p>Subclasses report state changes that affect focusability by calling {@link #syncPressable()}.
 *
 * @param <SELF> the concrete type, returned by the fluent setters
 */
public abstract class Pressable<SELF extends Pressable<SELF>> extends Renderable<SELF> {
    private final Cleanups cleanups = new Cleanups();
    private boolean pressed;

    protected Pressable(App app) {
        super(app, NodeKind.BOX);
        focusable(true);
    }

    /** Applies the subclass meaning of one semantic press. */
    protected abstract void handlePress(PressDetails details);

    /** Claims keys outside Space and Enter, such as collection navigation. Called only for unmodified keys. */
    protected boolean handleUnclaimedKey(Cx cx, KeyEvent key) {
        return false;
    }

    /** Observes the pointer-pressed visual state. */
    protected void onPointerPressedChanged(boolean pressed) {}

    /** Whether every input seam is currently disabled. */
    protected boolean pressableDisabled() {
        return false;
    }

    /** Whether Tab may reach this renderable; roving collection items return whether they are the tab stop. */
    protected boolean pressableTabbable() {
        return true;
    }

    /** Whether a pointer press moves focus to this renderable. */
    protected boolean focusOnPointerPress() {
        return true;
    }

    /** Runs synchronously after {@link #focus()} focused this renderable. */
    protected void onFocusRequested() {}

    /** Runs after {@link #visible(boolean)} changed visibility; {@code hadFocus} tells whether it held focus. */
    protected void onVisibilityChanged(boolean visible, boolean hadFocus) {}

    /** Re-derives focusability from {@link #pressableDisabled()} and {@link #pressableTabbable()}. */
    protected final void syncPressable() {
        if (isDestroyed()) {
            return;
        }
        boolean disabled = pressableDisabled();
        if (disabled) {
            setPointerPressed(false);
            if (isFocused()) {
                app().blur();
            }
        }
        focusable(!disabled && (pressableTabbable() || isFocused()));
        requestRender();
    }

    /** Whether a primary-button press that started on this renderable is still down. */
    public boolean isPressed() {
        return pressed;
    }

    /** Requests one imperative press; returns whether it was delivered (not destroyed or disabled). */
    public boolean press() {
        if (isDestroyed() || pressableDisabled()) {
            return false;
        }
        handlePress(PressDetails.IMPERATIVE);
        return true;
    }

    /** Runs {@code action} when this part is destroyed. */
    public final SELF addCleanup(Runnable action) {
        cleanups.add(action);
        return self();
    }

    @Override
    public SELF focus() {
        if (isDestroyed() || pressableDisabled() || !isShown()) {
            return self();
        }
        if (!isFocusable()) {
            focusable(true);
        }
        super.focus();
        if (isFocused()) {
            onFocusRequested();
        }
        return self();
    }

    @Override
    public SELF visible(boolean visible) {
        boolean hadFocus = isFocused();
        boolean changed = visible != isVisible();
        super.visible(visible);
        if (changed) {
            if (!visible) {
                setPointerPressed(false);
            }
            onVisibilityChanged(visible, hadFocus);
        }
        return self();
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (isDestroyed() || pressableDisabled() || !Keys.plain(key)) {
            return false;
        }
        if (Keys.isSpace(key) || Keys.isEnter(key)) {
            handlePress(PressDetails.KEYBOARD);
            return true;
        }
        return handleUnclaimedKey(cx, key);
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (pressableDisabled()) {
            if (!event.isScroll()) {
                cx.preventDefault();
                setPointerPressed(false);
            }
            return !event.isScroll();
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                if (!focusOnPointerPress()) {
                    cx.preventDefault();
                }
                setPointerPressed(true);
                return true;
            }
            case UP -> {
                if (event.button() != MouseButton.LEFT && event.button() != MouseButton.NONE) {
                    return false;
                }
                boolean shouldPress = pressed && bounds().contains(event.x(), event.y());
                setPointerPressed(false);
                if (shouldPress) {
                    if (focusOnPointerPress()) {
                        focus();
                    }
                    handlePress(PressDetails.POINTER);
                }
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
            setPointerPressed(false);
        }
    }

    @Override
    protected void onDestroy() {
        setPointerPressed(false);
        cleanups.run();
        super.onDestroy();
    }

    private void setPointerPressed(boolean value) {
        if (pressed == value) {
            return;
        }
        pressed = value;
        onPointerPressedChanged(value);
    }
}
