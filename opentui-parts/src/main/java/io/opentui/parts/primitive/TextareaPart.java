package io.opentui.parts.primitive;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.input.KeyEvent;
import io.opentui.input.MouseEvent;
import io.opentui.parts.Cleanups;
import io.opentui.widget.Textarea;

/**
 * A thin Textarea primitive, as tuiparts' {@code @tuiparts/core/textarea}: OpenTUI's own editing and event model, with
 * consistent disabled gating. While disabled it cannot take focus (and blurs if it had it), and ignores keys, paste,
 * the pointer, and submission.
 */
public class TextareaPart extends Textarea {
    private final Cleanups cleanups = new Cleanups();
    private boolean partDisabled;

    public TextareaPart(App app) {
        super(app);
    }

    /** Disables or enables every interaction seam. */
    @Override
    public TextareaPart disabled(boolean disabled) {
        partDisabled = disabled;
        super.disabled(disabled);
        if (disabled && isFocused()) {
            app().blur();
        }
        focusable(!disabled);
        return this;
    }

    @Override
    public boolean isDisabled() {
        return partDisabled;
    }

    @Override
    public TextareaPart focus() {
        if (!partDisabled) {
            super.focus();
        }
        return this;
    }

    /** Runs {@code action} when this part is destroyed. */
    public TextareaPart addCleanup(Runnable action) {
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
            cx.preventDefault();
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
