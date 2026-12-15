package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.nativeapi.WrapMode;

/**
 * A multi-line text editor over a native editor node, as OpenTUI Core's {@code TextareaRenderable}. Text wraps at
 * word boundaries by default.
 *
 * <p>Keys: printable characters insert; Enter inserts a line break (or submits with {@link #submitOnEnter(boolean)});
 * Ctrl, Alt, or Meta with Enter submits; arrows, Home, End, PageUp, PageDown move, with Shift selecting; Ctrl+Home and
 * Ctrl+End go to the document's ends; Backspace, Delete; Tab inserts a tab; Ctrl+A selects all; Ctrl+U / Ctrl+K delete
 * to the line's start / end; Ctrl+W deletes the word before; Ctrl+Z undoes, Ctrl+Shift+Z and Ctrl+Y redo. The wheel
 * scrolls. While the textarea has focus, native paint keeps the terminal cursor on its caret.
 */
public class Textarea extends EditorWidget<Textarea> {

    public Textarea(App app) {
        this(app, "");
    }

    public Textarea(App app, String initialValue) {
        super(app, false);
        if (initialValue != null && !initialValue.isEmpty()) {
            core.setText(initialValue);
        }
    }

    /** Replaces the text without undo history and moves the cursor to the end. */
    public Textarea text(String text) {
        core.setText(text);
        return this;
    }

    /** The same as {@link #text(String)}. */
    public Textarea setText(String text) {
        return text(text);
    }

    public String text() {
        return core.text();
    }

    /** Inserts text at the cursor, replacing any selection, and calls the change handlers after the current event. */
    public Textarea insertText(String text) {
        core.insertNotifying(app(), text);
        return this;
    }

    /** How lines wrap: {@link WrapMode#WORD} by default. */
    public Textarea wrap(WrapMode mode) {
        core.wrap(mode);
        return this;
    }

    /** Display cells per tab stop. */
    public Textarea tabWidth(int width) {
        core.tabWidth(width);
        return this;
    }

    /** The share of the view kept between the cursor and the edge while scrolling, 0 to 0.5; 0.2 by default. */
    public Textarea scrollMargin(float margin) {
        core.scrollMargin(margin);
        return this;
    }

    /** Whether a plain Enter submits instead of inserting a line break. */
    public Textarea submitOnEnter(boolean submit) {
        core.submitOnEnter(submit);
        return this;
    }

    /** A read-only textarea moves the cursor and selects but does not edit. */
    public Textarea readOnly(boolean readOnly) {
        core.readOnly(readOnly);
        return this;
    }

    public boolean isReadOnly() {
        return core.isReadOnly();
    }

    public int lineCount() {
        return core.info().lineCount();
    }

    /** The cursor's logical row. */
    public int cursorRow() {
        return core.info().cursorRow();
    }

    /** Moves the cursor to a logical row and display column. */
    public Textarea cursor(int row, int col) {
        core.buffer().setCursor(Math.max(0, row), Math.max(0, col));
        return rendered();
    }
}
