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
 * The configuration and event wiring {@link Input} and {@link Textarea} share: a focusable editor node whose editing
 * lives in an {@link EditorCore}.
 *
 * @param <SELF> the concrete editor type, returned by the fluent setters
 */
abstract class EditorWidget<SELF extends EditorWidget<SELF>> extends Widget<SELF> {
    final EditorCore core;

    EditorWidget(App app, boolean singleLine) {
        super(app, NodeKind.EDITOR);
        core = new EditorCore(app, this, singleLine);
        focusable(true);
    }

    /** The edit buffer, for advanced use. Edits through it do not call {@link #onChange} handlers. */
    public EditBuffer editBuffer() {
        return core.buffer();
    }

    public EditorView editorView() {
        return core.view();
    }

    /** Text shown while the editor is empty. */
    public SELF placeholder(String placeholder) {
        core.placeholder(placeholder);
        return self();
    }

    public String placeholder() {
        return core.placeholder();
    }

    /** The text color while unfocused. */
    public SELF fg(Color color) {
        core.colors(color, null);
        return self();
    }

    /** The background while unfocused. */
    public SELF textBg(Color color) {
        core.colors(null, color);
        return self();
    }

    public SELF focusedFg(Color color) {
        core.focusedColors(color, null);
        return self();
    }

    public SELF focusedBg(Color color) {
        core.focusedColors(null, color);
        return self();
    }

    public SELF placeholderColor(Color color) {
        core.placeholderColor(color);
        return self();
    }

    public SELF cursorColor(Color color) {
        core.cursorColor(color);
        return self();
    }

    public SELF cursorStyle(CursorStyle style) {
        core.cursorStyle(style, false);
        return self();
    }

    public SELF cursorStyle(CursorStyle style, boolean blinking) {
        core.cursorStyle(style, blinking);
        return self();
    }

    public SELF showCursor(boolean show) {
        core.showCursor(show);
        return self();
    }

    public SELF selectionColors(SelectionColors colors) {
        core.selectionColors(colors);
        return self();
    }

    /** The most characters the editor holds; 0 is unlimited. Longer text is cut. */
    public SELF maxLength(int max) {
        core.maxLength(max);
        return self();
    }

    /** A disabled editor ignores keys, paste, and the mouse, and shows no cursor. */
    public SELF disabled(boolean disabled) {
        core.disabled(disabled); // re-applies the cursor options, which requests a render
        return self();
    }

    public boolean isDisabled() {
        return core.isDisabled();
    }

    /** The cursor's display column in its logical row. */
    public int cursorCol() {
        return core.info().cursorCol();
    }

    /** Display cells from the start to the cursor, one per newline. */
    public int cursorOffset() {
        return core.cursorOffset();
    }

    @Override
    public String selectedText() {
        return core.view().selectedText();
    }

    public SELF selectAll() {
        core.selectAll();
        return rendered();
    }

    public SELF undo() {
        core.undo();
        return self();
    }

    public SELF redo() {
        core.redo();
        return self();
    }

    /** Called with the new text after each edit by typing or pasting; setting the text directly does not call it. */
    public HandlerId onChange(BiConsumer<Cx, String> handler) {
        return core.onChange(handler);
    }

    /** Called with the text when the editor submits. */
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
