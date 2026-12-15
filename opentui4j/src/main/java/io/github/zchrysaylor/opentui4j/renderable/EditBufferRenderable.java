package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.EditBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorPosition;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorView;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.function.BiConsumer;

/**
 * The configuration and event wiring {@link InputRenderable} and {@link TextareaRenderable} share: a focusable editor
 * node whose editing lives in an {@link EditorCore}.
 *
 * @param <SELF> the concrete editor type, returned by the fluent setters
 */
public abstract class EditBufferRenderable<SELF extends EditBufferRenderable<SELF>> extends Renderable<SELF> {
    final EditorCore core;

    protected EditBufferRenderable(App app, boolean singleLine) {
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

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public SELF textColor(Color color) {
        return fg(color);
    }

    /** The background while unfocused; overrides {@link Renderable#bg(Color)} so focus transitions preserve it. */
    @Override
    public SELF bg(Color color) {
        core.colors(null, color);
        return self();
    }

    /** The background while unfocused (alias for {@link #bg(Color)}). */
    public SELF textBg(Color color) {
        return bg(color);
    }

    public SELF focusedFg(Color color) {
        core.focusedColors(color, null);
        return self();
    }

    /** Alias for {@link #focusedFg(Color)}, matching {@code @opentui/core}'s {@code focusedTextColor}. */
    public SELF focusedTextColor(Color color) {
        return focusedFg(color);
    }

    public SELF focusedBg(Color color) {
        core.focusedColors(null, color);
        return self();
    }

    /** Alias for {@link #focusedBg(Color)}, matching {@code @opentui/core}'s {@code focusedBackgroundColor}. */
    public SELF focusedBackgroundColor(Color color) {
        return focusedBg(color);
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

    public boolean isShowCursor() {
        return core.isShowCursor();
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

    /** The cursor's visual, logical, and offset position within the editor view. */
    public EditorPosition cursorPosition() {
        return core.cursorPosition();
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

    /**
     * Called with the new text after each edit by typing, pasting, undo, or redo; setting the text directly does not
     * call it. (Alias of {@link #onInput(BiConsumer)}; use {@link #onCommit(BiConsumer)} for blur/submit commit
     * notifications.)
     */
    public SELF onChange(BiConsumer<Cx, String> handler) {
        addChangeHandler(handler);
        return self();
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(BiConsumer<Cx, String> handler) {
        return core.onChange(handler);
    }

    /**
     * Called with the new text after each live edit, matching {@code @opentui/core}'s {@code input} event.
     */
    public SELF onInput(BiConsumer<Cx, String> handler) {
        return onChange(handler);
    }

    /** Adds a live input handler and returns its {@link HandlerId}. */
    public HandlerId addInputHandler(BiConsumer<Cx, String> handler) {
        return addChangeHandler(handler);
    }

    /**
     * Called on blur or submit when the value changed since the editor gained focus (matches {@code @opentui/core}'s
     * {@code change} commit semantics).
     */
    public SELF onCommit(BiConsumer<Cx, String> handler) {
        addCommitHandler(handler);
        return self();
    }

    /** Adds a commit handler and returns its {@link HandlerId}. */
    public HandlerId addCommitHandler(BiConsumer<Cx, String> handler) {
        return core.onCommit(handler);
    }

    /** Called with the text when the editor submits. */
    public SELF onSubmit(BiConsumer<Cx, String> handler) {
        addSubmitHandler(handler);
        return self();
    }

    /** Adds a submit handler and returns its {@link HandlerId}. */
    public HandlerId addSubmitHandler(BiConsumer<Cx, String> handler) {
        return core.onSubmit(handler);
    }

    /** Called with the new {@link EditorPosition} whenever the cursor moves (by keys, mouse, paste, or edits). */
    public SELF onCursorChange(BiConsumer<Cx, EditorPosition> handler) {
        addCursorChangeHandler(handler);
        return self();
    }

    /** Adds a cursor-change handler and returns its {@link HandlerId}. */
    public HandlerId addCursorChangeHandler(BiConsumer<Cx, EditorPosition> handler) {
        return core.onCursorChange(handler);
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
        core.handleFocus(cx, focused);
    }

    @Override
    public void syncCursor() {
        core.applyCursor();
    }

    @Override
    protected void onDestroy() {
        core.close();
    }
}
