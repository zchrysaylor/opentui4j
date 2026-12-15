package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.parts.Cleanups;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;

/**
 * A thin Input primitive, as tuiparts' {@code @tuiparts/core/input}: OpenTUI's own editing and event model, with
 * consistent disabled gating. While disabled it cannot take focus (and blurs if it had it), and ignores keys, paste,
 * the pointer, and submission.
 */
public class Input extends InputRenderable {
    private final Cleanups cleanups = new Cleanups();
    private boolean partDisabled;
    private boolean desiredFocusable = true;

    public Input(App app) {
        super(app);
    }

    @Override
    public Input focusable(boolean focusable) {
        desiredFocusable = focusable;
        super.focusable(!partDisabled && focusable);
        return this;
    }

    /** Disables or enables every interaction seam, preserving any explicit {@link #focusable(boolean)} preference. */
    @Override
    public Input disabled(boolean disabled) {
        partDisabled = disabled;
        super.disabled(disabled);
        if (disabled && isFocused()) {
            app().blur();
        }
        super.focusable(!disabled && desiredFocusable);
        return this;
    }

    @Override
    public boolean isDisabled() {
        return partDisabled;
    }

    @Override
    public Input focus() {
        if (!partDisabled) {
            super.focus();
        }
        return this;
    }

    /** Runs {@code action} when this part is destroyed. */
    public Input addCleanup(Runnable action) {
        cleanups.add(action);
        return this;
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        return !partDisabled && super.handleKey(cx, key);
    }

    @Override
    protected boolean handlePaste(Cx cx, String text) {
        return !partDisabled && super.handlePaste(cx, text);
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (partDisabled) {
            if (!event.isScroll()) {
                cx.preventDefault();
                return true;
            }
            return false;
        }
        return super.handleMouse(cx, event);
    }

    @Override
    protected void onDestroy() {
        cleanups.run();
        super.onDestroy();
    }
}
