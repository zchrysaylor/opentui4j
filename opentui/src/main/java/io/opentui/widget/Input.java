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
import io.opentui.style.Color;
import java.util.function.BiConsumer;

/**
 * A single-line text input over a native editor node, as OpenTUI Core's {@code InputRenderable}: line breaks typed or
 * pasted are dropped, and Enter submits.
 *
 * <p>Keys: printable characters insert; Backspace, Delete; Left, Right, Home, End; Ctrl+A / Ctrl+E (line start / end);
 * Ctrl+U / Ctrl+K (delete to line start / end); Ctrl+W and Alt+Backspace (delete the word before); Ctrl or Alt with
 * Left / Right (word movement); Shift with movement selects; Ctrl+Z undoes, Ctrl+Shift+Z and Ctrl+Y redo; Enter calls
 * {@link #onSubmit}. While the input has focus, native paint keeps the terminal cursor on its caret.
 */
public class Input extends Widget<Input> {
    private final EditorCore core;

    public Input(App app) {
        super(app, NodeKind.EDITOR);
        core = new EditorCore(app, this, true);
        focusable(true);
        height(1);
    }

    /** The edit buffer, for advanced use. Edits through it do not call {@link #onChange} handlers. */
    public EditBuffer editBuffer() {
        return core.buffer();
    }

    public EditorView editorView() {
        return core.view();
    }

    /** Replaces the value without undo history, dropping line breaks, and moves the cursor to the end. */
    public Input value(String value) {
        core.setText(value);
        return this;
    }

    public String value() {
        return core.text();
    }

    /** Inserts text at the cursor as typing does, and calls the change handlers. */
    public Input insert(String text) {
        core.insertNotifying(app(), text);
        return this;
    }

    /** Text shown while the input is empty. */
    public Input placeholder(String placeholder) {
        core.placeholder(placeholder);
        return this;
    }

    public String placeholder() {
        return core.placeholder();
    }

    /** The most characters the input holds; 0 is unlimited. Longer values are cut. */
    public Input maxLength(int max) {
        core.maxLength(max);
        return this;
    }

    public int maxLength() {
        return core.maxLength();
    }

    /** The text color while unfocused. */
    public Input fg(Color color) {
        core.colors(color, null);
        return this;
    }

    /** The background while unfocused. */
    public Input textBg(Color color) {
        core.colors(null, color);
        return this;
    }

    public Input focusedFg(Color color) {
        core.focusedColors(color, null);
        return this;
    }

    public Input focusedBg(Color color) {
        core.focusedColors(null, color);
        return this;
    }

    public Input placeholderColor(Color color) {
        core.placeholderColor(color);
        return this;
    }

    public Input cursorColor(Color color) {
        core.cursorColor(color);
        return this;
    }

    public Input cursorStyle(CursorStyle style) {
        core.cursorStyle(style, false);
        return this;
    }

    public Input cursorStyle(CursorStyle style, boolean blinking) {
        core.cursorStyle(style, blinking);
        return this;
    }

    public Input showCursor(boolean show) {
        core.showCursor(show);
        return this;
    }

    public Input selectionColors(SelectionColors colors) {
        core.selectionColors(colors);
        return this;
    }

    /** A disabled input ignores keys, paste, and the mouse, and shows no cursor. */
    public Input disabled(boolean disabled) {
        core.disabled(disabled);
        requestRender();
        return this;
    }

    public boolean isDisabled() {
        return core.isDisabled();
    }

    /** The cursor's column in display cells. */
    public int cursorCol() {
        return core.info().cursorCol();
    }

    /** Display cells from the start to the cursor. */
    public int cursorOffset() {
        return core.cursorOffset();
    }

    /** Moves the cursor to a display-cell offset. */
    public Input cursorOffset(int offset) {
        core.view().setCursorOffset(Math.max(0, offset));
        requestRender();
        return this;
    }

    public String selectedText() {
        return core.view().selectedText();
    }

    public Input selectAll() {
        core.selectAll();
        requestRender();
        return this;
    }

    public Input undo() {
        core.undo();
        return this;
    }

    public Input redo() {
        core.redo();
        return this;
    }

    /** Called with the new value after each edit by typing or pasting; {@link #value(String)} does not call it. */
    public HandlerId onChange(BiConsumer<Cx, String> handler) {
        return core.onChange(handler);
    }

    /** Called with the value when Enter is pressed. */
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
