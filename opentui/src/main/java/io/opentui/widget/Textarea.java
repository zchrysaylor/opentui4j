package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.input.KeyEvent;
import io.opentui.input.MouseEvent;
import io.opentui.nativeapi.CursorStyle;
import io.opentui.nativeapi.EditBuffer;
import io.opentui.nativeapi.EditorView;
import io.opentui.nativeapi.NodeKind;
import io.opentui.nativeapi.SelectionColors;
import io.opentui.nativeapi.WrapMode;
import io.opentui.style.Color;
import java.util.function.BiConsumer;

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
public class Textarea extends Widget<Textarea> {
    private final EditorCore core;

    public Textarea(App app) {
        this(app, "");
    }

    public Textarea(App app, String initialValue) {
        super(app, NodeKind.EDITOR);
        core = new EditorCore(app, this, false);
        focusable(true);
        if (initialValue != null && !initialValue.isEmpty()) {
            core.setText(initialValue);
        }
    }

    public EditBuffer editBuffer() {
        return core.buffer();
    }

    public EditorView editorView() {
        return core.view();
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

    public Textarea placeholder(String placeholder) {
        core.placeholder(placeholder);
        return this;
    }

    public String placeholder() {
        return core.placeholder();
    }

    /** How lines wrap: {@link WrapMode#WORD} by default. */
    public Textarea wrap(WrapMode mode) {
        core.wrap(mode);
        return this;
    }

    /** The text color while unfocused. */
    public Textarea fg(Color color) {
        core.colors(color, null);
        return this;
    }

    /** The background while unfocused. */
    public Textarea textBg(Color color) {
        core.colors(null, color);
        return this;
    }

    public Textarea focusedFg(Color color) {
        core.focusedColors(color, null);
        return this;
    }

    public Textarea focusedBg(Color color) {
        core.focusedColors(null, color);
        return this;
    }

    public Textarea placeholderColor(Color color) {
        core.placeholderColor(color);
        return this;
    }

    public Textarea cursorColor(Color color) {
        core.cursorColor(color);
        return this;
    }

    public Textarea cursorStyle(CursorStyle style) {
        core.cursorStyle(style, false);
        return this;
    }

    public Textarea cursorStyle(CursorStyle style, boolean blinking) {
        core.cursorStyle(style, blinking);
        return this;
    }

    public Textarea showCursor(boolean show) {
        core.showCursor(show);
        return this;
    }

    public Textarea selectionColors(SelectionColors colors) {
        core.selectionColors(colors);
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

    /** The most characters the textarea holds; 0 is unlimited. */
    public Textarea maxLength(int max) {
        core.maxLength(max);
        return this;
    }

    /** Whether a plain Enter submits instead of inserting a line break. */
    public Textarea submitOnEnter(boolean submit) {
        core.submitOnEnter(submit);
        return this;
    }

    /** A disabled textarea ignores keys, paste, and the mouse, and shows no cursor. */
    public Textarea disabled(boolean disabled) {
        core.disabled(disabled);
        requestRender();
        return this;
    }

    public boolean isDisabled() {
        return core.isDisabled();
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

    /** The cursor's display column in its logical row. */
    public int cursorCol() {
        return core.info().cursorCol();
    }

    /** Display cells from the document start to the cursor, one per newline. */
    public int cursorOffset() {
        return core.cursorOffset();
    }

    /** Moves the cursor to a logical row and display column. */
    public Textarea cursor(int row, int col) {
        core.buffer().setCursor(Math.max(0, row), Math.max(0, col));
        requestRender();
        return this;
    }

    public String selectedText() {
        return core.view().selectedText();
    }

    public Textarea selectAll() {
        core.selectAll();
        requestRender();
        return this;
    }

    public Textarea undo() {
        core.undo();
        return this;
    }

    public Textarea redo() {
        core.redo();
        return this;
    }

    /** Called with the new text after each edit by typing or pasting; {@link #text(String)} does not call it. */
    public HandlerId onChange(BiConsumer<Cx, String> handler) {
        return core.onChange(handler);
    }

    /** Called with the text on Ctrl+Enter, Alt+Enter, or Meta+Enter (and plain Enter with submit-on-enter). */
    public HandlerId onSubmit(BiConsumer<Cx, String> handler) {
        return core.onSubmit(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return core.removeHandler(id) | super.removeHandler(id);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        return core.key(cx, key);
    }

    @Override
    protected boolean handlePaste(Cx cx, String text) {
        return core.paste(cx, text);
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        return core.mouse(cx, event);
    }

    @Override
    protected void handleFocusChange(Cx cx, boolean focused) {
        core.applyColors(focused);
    }

    @Override
    protected void onDestroy() {
        core.close();
    }
}
