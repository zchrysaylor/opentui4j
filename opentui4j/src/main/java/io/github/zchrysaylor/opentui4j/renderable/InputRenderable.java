package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;

/**
 * A single-line text input over a native editor node, as OpenTUI Core's {@code InputRenderable}: line breaks typed or
 * pasted are dropped, and Enter submits.
 *
 * <p>Keys: printable characters insert; Backspace, Delete; Left, Right, Home, End; Ctrl+A / Ctrl+E (line start / end);
 * Ctrl+U / Ctrl+K (delete to line start / end); Ctrl+W and Alt+Backspace (delete the word before); Ctrl or Alt with
 * Left / Right (word movement); Shift with movement selects; Ctrl+Z undoes, Ctrl+Shift+Z and Ctrl+Y redo; Enter calls
 * {@link #onSubmit}. While the input has focus, native paint keeps the terminal cursor on its caret.
 */
public class InputRenderable extends EditBufferRenderable<InputRenderable> {

    public InputRenderable(App app) {
        super(app, true);
        height(1);
    }

    /** Replaces the value without undo history, dropping line breaks, and moves the cursor to the end. */
    public InputRenderable value(String value) {
        core.setText(value);
        return this;
    }

    public String value() {
        return core.text();
    }

    /** Inserts text at the cursor as typing does, and calls the change handlers. */
    public InputRenderable insertText(String text) {
        core.insertNotifying(app(), text);
        return this;
    }

    /** Alias for {@link #insertText(String)}. */
    public InputRenderable insert(String text) {
        return insertText(text);
    }

    public int maxLength() {
        return core.maxLength();
    }

    /** Moves the cursor to a display-cell offset. */
    public InputRenderable cursorOffset(int offset) {
        core.setCursorOffset(offset);
        return this;
    }
}
