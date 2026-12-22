package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyAliasMap;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.EditBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorPosition;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorView;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The configuration and event wiring {@link InputRenderable} and {@link TextareaRenderable} share, as
 * {@code @opentui/core}'s {@code EditBufferRenderable}: a focusable editor node whose editing lives in an
 * {@link EditorCore}.
 *
 * <p>Events: {@link #onInput} runs after every live edit (typing, paste, undo, redo, and the editing methods);
 * {@link #onChange} runs on blur or submit when the text differs from the last committed text; {@link #onSubmit} runs
 * when a {@link TextareaAction#SUBMIT} key is pressed.
 *
 * @param <SELF> the concrete editor type, returned by the fluent setters
 */
public abstract class EditBufferRenderable<SELF extends EditBufferRenderable<SELF>> extends Renderable<SELF>
        implements LineInfoProvider {

    /** The actions editor keys are bound to, as {@code @opentui/core}'s {@code TextareaAction}. */
    public enum TextareaAction {
        MOVE_LEFT, MOVE_RIGHT, MOVE_UP, MOVE_DOWN,
        SELECT_LEFT, SELECT_RIGHT, SELECT_UP, SELECT_DOWN,
        LINE_HOME, LINE_END, SELECT_LINE_HOME, SELECT_LINE_END,
        VISUAL_LINE_HOME, VISUAL_LINE_END, SELECT_VISUAL_LINE_HOME, SELECT_VISUAL_LINE_END,
        BUFFER_HOME, BUFFER_END, SELECT_BUFFER_HOME, SELECT_BUFFER_END,
        DELETE_LINE, DELETE_TO_LINE_END, DELETE_TO_LINE_START, BACKSPACE, DELETE, NEWLINE,
        UNDO, REDO,
        WORD_FORWARD, WORD_BACKWARD, SELECT_WORD_FORWARD, SELECT_WORD_BACKWARD,
        DELETE_WORD_FORWARD, DELETE_WORD_BACKWARD,
        SELECT_ALL, SUBMIT
    }

    /** Keys a host may claim from an editor, as {@code @opentui/core}'s {@code EditorCapture}. */
    public enum EditorCapture {
        ESCAPE, NAVIGATE, SUBMIT, TAB
    }

    /** Where a selection edge sits: on a cell, or on the boundary between cells. */
    public enum SelectionOccupancy {
        CELL, BOUNDARY
    }

    /**
     * What an editor tells its host about itself, as {@code @opentui/core}'s {@code EditorTraits}: the keys it
     * captures, whether its key bindings are suspended (keys then only type text), and a status for the host to show.
     *
     * @param capture the keys the editor wants before its host
     * @param suspend whether the key bindings are off
     * @param status  a short status, or null
     */
    public record EditorTraits(Set<EditorCapture> capture, boolean suspend, String status) {
        public static final EditorTraits NONE = new EditorTraits(Set.of(), false, null);

        public EditorTraits {
            capture = capture == null || capture.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(capture));
        }

        public static EditorTraits capturing(EditorCapture... keys) {
            return new EditorTraits(Set.of(keys), false, null);
        }

        public EditorTraits withCapture(Set<EditorCapture> keys) {
            return new EditorTraits(keys, suspend, status);
        }

        public EditorTraits withSuspend(boolean value) {
            return new EditorTraits(capture, value, status);
        }

        public EditorTraits withStatus(String value) {
            return new EditorTraits(capture, suspend, value);
        }

        public boolean captures(EditorCapture key) {
            return capture.contains(key);
        }
    }

    final EditorCore core;

    protected EditBufferRenderable(App app, boolean singleLine) {
        super(app, NodeKind.EDITOR);
        core = new EditorCore(app, this, singleLine);
        focusable(true);
    }

    /** The edit buffer, for advanced use. Edits through it call no handlers and are not seen by {@link #extmarks()}. */
    public EditBuffer editBuffer() {
        return core.buffer();
    }

    public EditorView editorView() {
        return core.view();
    }

    // ---- placeholder ------------------------------------------------------------------------------------------------

    /** Text shown, in {@link #placeholderColor(Color)}, while the editor is empty. */
    public SELF placeholder(String placeholder) {
        core.placeholder(placeholder == null ? List.of() : List.of(Span.plain(placeholder)));
        return self();
    }

    /** A styled placeholder; spans without a color take {@link #placeholderColor(Color)}. */
    public SELF placeholder(StyledText placeholder) {
        core.placeholder(placeholder == null ? List.of() : placeholder.chunks());
        return self();
    }

    public SELF placeholder(List<Span> placeholder) {
        core.placeholder(placeholder);
        return self();
    }

    /** The placeholder's text without its styles. */
    public String placeholder() {
        return core.placeholder();
    }

    // ---- colors -----------------------------------------------------------------------------------------------------

    /** The text color while unfocused. */
    public SELF fg(Color color) {
        core.colors(color, null);
        return self();
    }

    public SELF fg(String color) {
        return fg(Color.parse(color));
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public SELF textColor(Color color) {
        return fg(color);
    }

    public SELF textColor(String color) {
        return fg(color);
    }

    /** The background while unfocused; overrides {@link Renderable#bg(Color)} so focus changes keep it. */
    @Override
    public SELF bg(Color color) {
        core.colors(null, color);
        return self();
    }

    /** Alias for {@link #bg(Color)}. */
    public SELF textBg(Color color) {
        return bg(color);
    }

    public SELF textBg(String color) {
        return bg(color);
    }

    public SELF focusedFg(Color color) {
        core.focusedColors(color, null);
        return self();
    }

    public SELF focusedFg(String color) {
        return focusedFg(Color.parse(color));
    }

    /** Alias for {@link #focusedFg(Color)}, matching {@code @opentui/core}'s {@code focusedTextColor}. */
    public SELF focusedTextColor(Color color) {
        return focusedFg(color);
    }

    public SELF focusedTextColor(String color) {
        return focusedFg(color);
    }

    public SELF focusedBg(Color color) {
        core.focusedColors(null, color);
        return self();
    }

    public SELF focusedBg(String color) {
        return focusedBg(Color.parse(color));
    }

    /** Alias for {@link #focusedBg(Color)}, matching {@code @opentui/core}'s {@code focusedBackgroundColor}. */
    public SELF focusedBackgroundColor(Color color) {
        return focusedBg(color);
    }

    public SELF focusedBackgroundColor(String color) {
        return focusedBg(color);
    }

    public SELF placeholderColor(Color color) {
        core.placeholderColor(color);
        return self();
    }

    public SELF placeholderColor(String color) {
        return placeholderColor(Color.parse(color));
    }

    public SELF cursorColor(Color color) {
        core.cursorColor(color);
        return self();
    }

    public SELF cursorColor(String color) {
        return cursorColor(Color.parse(color));
    }

    /** The selected text's color; null, the default, uses the app's {@link App#selectionFg()}. */
    public SELF selectionFg(Color color) {
        core.selectionFg(color);
        return self();
    }

    public SELF selectionFg(String color) {
        return selectionFg(color == null ? null : Color.parse(color));
    }

    /** The selection's background; null, the default, uses the app's {@link App#selectionBg()}. */
    public SELF selectionBg(Color color) {
        core.selectionBg(color);
        return self();
    }

    public SELF selectionBg(String color) {
        return selectionBg(color == null ? null : Color.parse(color));
    }

    public SELF selectionColors(SelectionColors colors) {
        core.selectionFg(colors == null ? null : colors.fg());
        core.selectionBg(colors == null ? null : colors.bg());
        return self();
    }

    /** Whether selection edges sit on cells, the default, or between them. */
    public SELF selectionOccupancy(SelectionOccupancy occupancy) {
        core.selectionOccupancy(occupancy);
        return self();
    }

    public SelectionOccupancy selectionOccupancy() {
        return core.selectionOccupancy();
    }

    /** The glyph drawn at the start of a tab; null or empty draws none. */
    public SELF tabIndicator(String glyph) {
        core.tabIndicator(glyph == null || glyph.isEmpty() ? 0 : glyph.codePointAt(0));
        return self();
    }

    /** The code point drawn at the start of a tab; 0 draws none. */
    public SELF tabIndicator(int codePoint) {
        core.tabIndicator(codePoint);
        return self();
    }

    /** The tab indicator's color; null uses the text color. */
    public SELF tabIndicatorColor(Color color) {
        core.tabIndicatorColor(color);
        return self();
    }

    public SELF tabIndicatorColor(String color) {
        return tabIndicatorColor(color == null ? null : Color.parse(color));
    }

    // ---- cursor -----------------------------------------------------------------------------------------------------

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

    /** The cursor's display column in its logical row. */
    public int cursorCol() {
        return core.info().cursorCol();
    }

    /** The cursor's logical row. */
    public int cursorRow() {
        return core.info().cursorRow();
    }

    /** Display cells from the start to the cursor, one per newline. */
    public int cursorOffset() {
        return core.cursorOffset();
    }

    /** Moves the cursor to a display-cell offset. */
    public SELF cursorOffset(int offset) {
        core.setCursorOffset(offset);
        return self();
    }

    /** Moves the cursor to a logical row and display column. */
    public SELF cursor(int row, int col) {
        core.setCursor(row, col);
        return self();
    }

    /** The cursor's visual, logical, and offset position within the editor view. */
    public EditorPosition cursorPosition() {
        return core.cursorPosition();
    }

    /** Moves the cursor to the start of a logical line; past the last line, to the end of the text. */
    public SELF gotoLine(int line) {
        core.gotoLine(line);
        return self();
    }

    public SELF gotoBufferHome() {
        core.setCursorOffset(0);
        return self();
    }

    public SELF gotoBufferEnd() {
        core.gotoEnd();
        return self();
    }

    // ---- limits and modes -------------------------------------------------------------------------------------------

    /** The most characters the editor holds; 0 is unlimited. Longer text is cut. */
    public SELF maxLength(int max) {
        core.maxLength(max);
        return self();
    }

    public int maxLength() {
        return core.maxLength();
    }

    /** A disabled editor ignores keys, paste, and the mouse, and shows no cursor. */
    public SELF disabled(boolean disabled) {
        core.disabled(disabled);
        return self();
    }

    public boolean isDisabled() {
        return core.isDisabled();
    }

    /** A read-only editor moves the cursor and selects but does not edit. */
    public SELF readOnly(boolean readOnly) {
        core.readOnly(readOnly);
        return self();
    }

    public boolean isReadOnly() {
        return core.isReadOnly();
    }

    /** Rows per second a drag selection scrolls while held near or past an edge; 16 by default, 0 never. */
    public SELF scrollSpeed(int rowsPerSecond) {
        core.scrollSpeed(rowsPerSecond);
        return self();
    }

    public int scrollSpeed() {
        return core.scrollSpeed();
    }

    /** What the editor tells its host; {@link EditorTraits#suspend()} turns the key bindings off. */
    public SELF traits(EditorTraits traits) {
        core.traits(traits);
        return self();
    }

    public EditorTraits traits() {
        return core.traits();
    }

    /** Called, after the current event, when {@link #traits(EditorTraits)} changes. */
    public SELF onTraitsChange(BiConsumer<Cx, EditorTraits> handler) {
        core.onTraitsChange(handler);
        return self();
    }

    // ---- key bindings -----------------------------------------------------------------------------------------------

    /**
     * Bindings over the defaults: one for a key the defaults bind replaces theirs, and {@link KeyBinding#unbind}
     * removes it.
     */
    public SELF keyBindings(List<KeyBinding<TextareaAction>> bindings) {
        core.keyBindings(bindings);
        return self();
    }

    /** The bindings in force: the defaults merged with {@link #keyBindings(List)}. */
    public List<KeyBinding<TextareaAction>> keyBindings() {
        return core.keyBindings();
    }

    /** Key name aliases, added to {@link KeyAliasMap#DEFAULT}. */
    public SELF keyAliasMap(KeyAliasMap aliases) {
        core.keyAliasMap(aliases);
        return self();
    }

    // ---- highlights -------------------------------------------------------------------------------------------------

    /** The style table highlights name their styles from. */
    public SELF syntaxStyle(SyntaxStyle style) {
        core.syntaxStyle(style);
        return self();
    }

    public SyntaxStyle syntaxStyle() {
        return core.syntaxStyle();
    }

    /**
     * Highlights display columns {@code start} to {@code end} of a logical line in a style of {@link #syntaxStyle()}.
     *
     * @param ref an id for {@link #removeHighlightsByRef(int)}
     */
    public SELF addHighlight(int line, int start, int end, int styleId, int priority, int ref) {
        core.addLineHighlight(line, start, end, styleId, priority, ref);
        return self();
    }

    public SELF addHighlight(int line, int start, int end, int styleId) {
        return addHighlight(line, start, end, styleId, 0, 0);
    }

    /** Highlights characters {@code start} to {@code end} of the text, counted without line breaks. */
    public SELF addHighlightByCharRange(int start, int end, int styleId, int priority, int ref) {
        core.addHighlight(start, end, styleId, priority, ref);
        return self();
    }

    public SELF addHighlightByCharRange(int start, int end, int styleId) {
        return addHighlightByCharRange(start, end, styleId, 0, 0);
    }

    public SELF removeHighlightsByRef(int ref) {
        core.removeHighlights(ref);
        return self();
    }

    /** Removes every highlight but those of {@link #extmarks()}. */
    public SELF clearHighlights() {
        core.clearHighlights();
        return self();
    }

    /** Ranges that move with edits, made on first use; undo and redo restore them with the text. */
    public ExtmarksController extmarks() {
        return core.extmarks();
    }

    // ---- text -------------------------------------------------------------------------------------------------------

    /** The text, as {@code @opentui/core}'s {@code plainText}. */
    public String plainText() {
        return core.text();
    }

    /** Inserts text at the cursor, replacing any selection, and calls the input handlers after the current event. */
    public SELF insertText(String text) {
        core.insertText(text);
        return self();
    }

    /** Replaces the text as one undo step and calls the input handlers after the current event. */
    public SELF replaceText(String text) {
        core.replaceText(text);
        return self();
    }

    /** Empties the editor as one undo step and removes the highlights. */
    public SELF clear() {
        core.clear();
        return self();
    }

    public SELF deleteLine() {
        core.deleteLineNow();
        return self();
    }

    public SELF deleteWordBackward() {
        core.deleteWordNow(false);
        return self();
    }

    public SELF deleteWordForward() {
        core.deleteWordNow(true);
        return self();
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

    // ---- line information ---------------------------------------------------------------------------------------

    @Override
    public LineInfo lineInfo() {
        return core.lineInfo();
    }

    /** Logical lines of the text. */
    @Override
    public int lineCount() {
        return core.info().lineCount();
    }

    /** Lines after wrapping. */
    @Override
    public int virtualLineCount() {
        return core.virtualLineCount();
    }

    @Override
    public int scrollY() {
        return core.scrollY();
    }

    /** Runs {@code listener} when the text, its wrapping, the scroll offset, or the laid-out size changes. */
    @Override
    public HandlerId addLineInfoChangeListener(Runnable listener) {
        HandlerId id = core.addLineInfoListener(listener);
        addHooks(Hooks.RESIZE);
        return id;
    }

    @Override
    public boolean removeLineInfoChangeListener(HandlerId id) {
        return core.removeLineInfoListener(id);
    }

    // ---- events -----------------------------------------------------------------------------------------------------

    /** Called with the text after every live edit: typing, paste, undo, redo, and the editing methods. */
    public SELF onInput(BiConsumer<Cx, String> handler) {
        addInputHandler(handler);
        return self();
    }

    public HandlerId addInputHandler(BiConsumer<Cx, String> handler) {
        return core.onInput(handler);
    }

    /** Called after every live edit, as {@link #onInput}, without the text. */
    public SELF onContentChange(Consumer<Cx> handler) {
        Objects.requireNonNull(handler, "handler");
        core.onInput((cx, text) -> handler.accept(cx));
        return self();
    }

    /** Called with the text on blur or submit when it differs from the last committed text. */
    public SELF onChange(BiConsumer<Cx, String> handler) {
        addChangeHandler(handler);
        return self();
    }

    public HandlerId addChangeHandler(BiConsumer<Cx, String> handler) {
        return core.onChange(handler);
    }

    /** Alias for {@link #onChange(BiConsumer)}. */
    public SELF onCommit(BiConsumer<Cx, String> handler) {
        return onChange(handler);
    }

    /** Alias for {@link #addChangeHandler(BiConsumer)}. */
    public HandlerId addCommitHandler(BiConsumer<Cx, String> handler) {
        return addChangeHandler(handler);
    }

    /** Called with the text when a {@link TextareaAction#SUBMIT} key is pressed. */
    public SELF onSubmit(BiConsumer<Cx, String> handler) {
        addSubmitHandler(handler);
        return self();
    }

    public HandlerId addSubmitHandler(BiConsumer<Cx, String> handler) {
        return core.onSubmit(handler);
    }

    /** Called with the new {@link EditorPosition} whenever the cursor moves. */
    public SELF onCursorChange(BiConsumer<Cx, EditorPosition> handler) {
        addCursorChangeHandler(handler);
        return self();
    }

    public HandlerId addCursorChangeHandler(BiConsumer<Cx, EditorPosition> handler) {
        return core.onCursorChange(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return core.removeHandler(id) | core.removeLineInfoListener(id) | super.removeHandler(id);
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
    protected void handleResize(Cx cx, int width, int height) {
        core.fireLineInfoChange();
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
