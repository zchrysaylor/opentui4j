package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.EditBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.EditCommand;
import io.github.zchrysaylor.opentui4j.nativeapi.EditInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorPosition;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorView;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorViewport;
import io.github.zchrysaylor.opentui4j.nativeapi.MousePointer;
import io.github.zchrysaylor.opentui4j.nativeapi.Node;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionState;
import io.github.zchrysaylor.opentui4j.nativeapi.TextRange;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Editing behavior shared by {@link InputRenderable} and {@link TextareaRenderable}: a native {@link EditBuffer} shown
 * through an {@link EditorView} bound to the renderable's editor node.
 *
 * <p>Offsets count display cells from the document start, one per newline, as the native editor counts them.
 */
final class EditorCore {
    private final App app;
    private final Renderable<?> owner;
    private final Node node;
    private final EditBuffer buffer;
    private final EditorView view;
    private final boolean singleLine;
    private final Handlers<String> changeHandlers = new Handlers<>();
    private final Handlers<String> commitHandlers = new Handlers<>();
    private final Handlers<String> submitHandlers = new Handlers<>();
    private final Handlers<EditorPosition> cursorChangeHandlers = new Handlers<>();
    private String committedText = "";

    private Color fg;
    private Color bg;
    private Color focusedFg;
    private Color focusedBg;
    private Color placeholderColor;
    private Color cursorColor;
    private CursorStyle cursorStyle = CursorStyle.BLOCK;
    private boolean cursorBlinking;
    private boolean showCursor = true;
    private String placeholder = "";
    private int maxLength;
    private boolean disabled;
    private boolean readOnly;
    private boolean submitOnEnter;
    private SelectionColors selectionColors;
    /** The offset a keyboard selection started from, or -1. */
    private int anchor = -1;
    private boolean dragging;
    private boolean closed;

    EditorCore(App app, Renderable<?> owner, boolean singleLine) {
        this.app = app;
        this.owner = owner;
        this.node = owner.node();
        this.singleLine = singleLine;
        Theme theme = app.theme();
        fg = theme.foreground();
        bg = theme.input();
        focusedFg = theme.foreground();
        focusedBg = theme.inputFocused();
        placeholderColor = theme.muted();
        cursorColor = theme.cursor();
        selectionColors = new SelectionColors(theme.selectionForeground(), theme.selection());
        buffer = EditBuffer.following(app.context(), app.widthMethod());
        EditorView created;
        try {
            created = EditorView.create(buffer, 0, 0);
        } catch (RuntimeException error) {
            buffer.close();
            throw error;
        }
        view = created;
        node.setEditorView(view);
        view.setScrollMargin(0.2f);
        view.setWrapMode(singleLine ? WrapMode.NONE : WrapMode.WORD);
        applyCursor();
        applyColors(false);
    }

    EditBuffer buffer() {
        return buffer;
    }

    EditorView view() {
        return view;
    }

    // ---- configuration ----------------------------------------------------------------------------------------------

    void applyColors(boolean focused) {
        Color text = focused ? focusedFg : fg;
        Color background = focused ? focusedBg : bg;
        buffer.setDefaults(text, background, null);
        owner.setPaint(owner.paint().withFill(true).withBackground(background));
        refreshPlaceholder();
        owner.requestRender();
    }

    void applyCursor() {
        node.setEditorOptions(showCursor && !disabled && !app.isCursorHidden(), cursorStyle, cursorBlinking,
                cursorColor, MousePointer.TEXT);
        owner.requestRender();
    }

    private void refreshPlaceholder() {
        List<Span> spans = placeholder.isEmpty() ? List.of() : List.of(Span.of(placeholder, Style.of(placeholderColor)));
        view.setPlaceholder(spans);
    }

    void colors(Color fg, Color bg) {
        if (fg != null) {
            this.fg = fg;
        }
        if (bg != null) {
            this.bg = bg;
        }
        applyColors(owner.isFocused());
    }

    void focusedColors(Color fg, Color bg) {
        if (fg != null) {
            this.focusedFg = fg;
        }
        if (bg != null) {
            this.focusedBg = bg;
        }
        applyColors(owner.isFocused());
    }

    void placeholder(String text) {
        placeholder = Objects.requireNonNullElse(text, "");
        refreshPlaceholder();
        owner.requestRender();
    }

    String placeholder() {
        return placeholder;
    }

    void placeholderColor(Color color) {
        placeholderColor = Objects.requireNonNull(color, "color");
        refreshPlaceholder();
        owner.requestRender();
    }

    void cursorColor(Color color) {
        cursorColor = Objects.requireNonNull(color, "color");
        applyCursor();
    }

    void cursorStyle(CursorStyle style, boolean blinking) {
        cursorStyle = Objects.requireNonNull(style, "style");
        cursorBlinking = blinking;
        applyCursor();
    }

    void showCursor(boolean show) {
        showCursor = show;
        applyCursor();
    }

    boolean isShowCursor() {
        return showCursor;
    }

    EditorPosition cursorPosition() {
        return view.cursorPosition();
    }

    void selectionColors(SelectionColors colors) {
        selectionColors = Objects.requireNonNull(colors, "colors");
    }

    void maxLength(int max) {
        maxLength = Math.max(0, max);
        String text = text();
        if (maxLength > 0 && length(text) > maxLength) {
            setText(text);
        }
    }

    int maxLength() {
        return maxLength;
    }

    void disabled(boolean value) {
        disabled = value;
        applyCursor();
    }

    boolean isDisabled() {
        return disabled;
    }

    void readOnly(boolean value) {
        readOnly = value;
    }

    boolean isReadOnly() {
        return readOnly;
    }

    void submitOnEnter(boolean value) {
        submitOnEnter = value;
    }

    void wrap(WrapMode mode) {
        view.setWrapMode(Objects.requireNonNull(mode, "mode"));
        owner.requestRender();
    }

    void tabWidth(int width) {
        buffer.setTabWidth(width);
        owner.requestRender();
    }

    void scrollMargin(float margin) {
        view.setScrollMargin(Math.clamp(margin, 0f, 0.5f));
        owner.requestRender();
    }

    void handleFocus(Cx cx, boolean focused) {
        applyColors(focused);
        applyCursor();
        if (focused) {
            committedText = text();
        } else {
            emitCommitIfChanged(cx);
        }
    }

    private void emitCommitIfChanged(Cx cx) {
        if (commitHandlers.isEmpty()) {
            return;
        }
        String current = text();
        if (!current.equals(committedText)) {
            committedText = current;
            commitHandlers.emit(cx, current);
        }
    }

    HandlerId onChange(BiConsumer<Cx, String> handler) {
        return changeHandlers.add(handler);
    }

    HandlerId onCommit(BiConsumer<Cx, String> handler) {
        return commitHandlers.add(handler);
    }

    HandlerId onSubmit(BiConsumer<Cx, String> handler) {
        return submitHandlers.add(handler);
    }

    HandlerId onCursorChange(BiConsumer<Cx, EditorPosition> handler) {
        return cursorChangeHandlers.add(handler);
    }

    boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | commitHandlers.remove(id) | submitHandlers.remove(id)
                | cursorChangeHandlers.remove(id);
    }

    // ---- state --------------------------------------------------------------------------------------------------

    String text() {
        return buffer.getText();
    }

    EditInfo info() {
        return buffer.info();
    }

    int cursorOffset() {
        return info().cursorOffset();
    }

    /** Replaces the text without undo history and moves the cursor to the end. */
    void setText(String text) {
        EditorPosition beforeCursor = snapshotCursor();
        String accepted = limit(accepted(Objects.requireNonNullElse(text, "")), Integer.MAX_VALUE, true);
        clearSelection();
        buffer.setText(accepted);
        gotoBufferEnd();
        owner.requestRender();
        notifyCursorDeferred(beforeCursor);
    }

    void setCursorOffset(int offset) {
        EditorPosition beforeCursor = snapshotCursor();
        view.setCursorOffset(Math.max(0, offset));
        owner.requestRender();
        notifyCursorDeferred(beforeCursor);
    }

    void setCursor(int row, int col) {
        EditorPosition beforeCursor = snapshotCursor();
        buffer.setCursor(Math.max(0, row), Math.max(0, col));
        owner.requestRender();
        notifyCursorDeferred(beforeCursor);
    }

    /** The text as the editor takes it: an {@link InputRenderable} drops line breaks. */
    private String accepted(String text) {
        if (singleLine && (text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0)) {
            return text.replace("\r", "").replace("\n", "");
        }
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    /** Cuts {@code text} so the document stays within the maximum length, with {@code removed} characters replaced. */
    private String limit(String text, int removed, boolean replacingAll) {
        if (maxLength <= 0) {
            return text;
        }
        int current = replacingAll ? 0 : length(text());
        int room = Math.max(0, maxLength - Math.max(0, current - removed));
        if (length(text) <= room) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, room));
    }

    private TextRange selection() {
        TextRange range = view.selection();
        return range == null || range.start() == range.end() ? null : range;
    }

    private void clearSelection() {
        anchor = -1;
        view.resetSelection();
    }

    /** Inserts text at the cursor, replacing any selection. */
    void insert(String raw) {
        String text = accepted(raw);
        int removed = selection() == null ? 0 : length(view.selectedText());
        text = limit(text, removed, false);
        if (text.isEmpty()) {
            return;
        }
        anchor = -1;
        view.replaceSelection(text);
        view.resetSelection();
    }

    private boolean deleteSelection() {
        boolean selected = selection() != null;
        if (selected) {
            view.deleteSelection();
        }
        clearSelection();
        return selected;
    }

    // ---- movement -----------------------------------------------------------------------------------------------

    private void gotoBufferEnd() {
        buffer.command(EditCommand.GOTO_LINE, Math.max(0, info().lineCount() - 1));
        lineEnd();
    }

    private void lineHome() {
        EditInfo info = info();
        buffer.setCursor(info.cursorRow(), 0);
    }

    private void lineEnd() {
        EditorPosition end = view.position(OpenTuiConstants.OT_EDITOR_POSITION_EOL);
        buffer.setCursor(end.logicalRow(), end.logicalCol());
    }

    private EditorPosition wordPosition(boolean forward) {
        return view.position(forward ? OpenTuiConstants.OT_EDITOR_POSITION_NEXT_WORD
                : OpenTuiConstants.OT_EDITOR_POSITION_PREV_WORD);
    }

    private void wordMove(boolean forward) {
        buffer.command(EditCommand.CURSOR_OFFSET, wordPosition(forward).offset());
    }

    private void deleteWord(boolean forward) {
        if (deleteSelection()) {
            return;
        }
        EditInfo info = info();
        EditorPosition word = wordPosition(forward);
        if (forward && word.offset() > info.cursorOffset()) {
            buffer.deleteRange(info.cursorRow(), info.cursorCol(), word.logicalRow(), word.logicalCol());
        } else if (!forward && word.offset() < info.cursorOffset()) {
            buffer.deleteRange(word.logicalRow(), word.logicalCol(), info.cursorRow(), info.cursorCol());
        }
    }

    private void deleteToLineStart() {
        clearSelection();
        EditInfo info = info();
        if (info.cursorCol() > 0) {
            buffer.deleteRange(info.cursorRow(), 0, info.cursorRow(), info.cursorCol());
        } else if (info.cursorRow() > 0) {
            buffer.command(EditCommand.BACKSPACE);
        }
    }

    private void deleteToLineEnd() {
        clearSelection();
        EditInfo info = info();
        EditorPosition end = view.position(OpenTuiConstants.OT_EDITOR_POSITION_EOL);
        if (end.logicalCol() > info.cursorCol()) {
            buffer.deleteRange(info.cursorRow(), info.cursorCol(), end.logicalRow(), end.logicalCol());
        } else if (!singleLine && info.cursorRow() + 1 < info.lineCount()) {
            buffer.command(EditCommand.DELETE_FORWARD);
        }
    }

    /** Moves the cursor; with {@code select}, extends the selection from its anchor, otherwise clears it. */
    private void movement(boolean select, Boolean collapseToEnd, Runnable step) {
        if (select) {
            int start = anchor >= 0 ? anchor : cursorOffset();
            TextRange current = selection();
            if (current != null && anchor < 0) {
                start = current.start();
            }
            step.run();
            int cursor = cursorOffset();
            anchor = start;
            if (start == cursor) {
                view.resetSelection();
            } else {
                view.setSelection(Math.min(start, cursor), Math.max(start, cursor), selectionColors);
            }
            return;
        }
        TextRange current = selection();
        if (collapseToEnd != null && current != null) {
            clearSelection();
            buffer.command(EditCommand.CURSOR_OFFSET, collapseToEnd ? current.end() : current.start());
            return;
        }
        clearSelection();
        step.run();
    }

    void selectAll() {
        EditorPosition beforeCursor = snapshotCursor();
        clearSelection();
        buffer.setCursor(0, 0);
        movement(true, null, this::gotoBufferEnd);
        notifyCursorDeferred(beforeCursor);
    }

    private int pageRows() {
        EditorViewport viewport = view.getViewport();
        return Math.max(1, viewport.height() - 1);
    }

    // ---- input --------------------------------------------------------------------------------------------------

    private boolean editable() {
        return !disabled && !readOnly;
    }

    /** Handles a key; returns whether the editor used it. */
    boolean key(Cx cx, KeyEvent key) {
        if (disabled || key.isRelease()) {
            return false;
        }
        long before = epoch();
        EditorPosition beforeCursor = snapshotCursor();
        boolean handled = run(cx, key);
        if (handled) {
            changed(cx, before);
            cursorChanged(cx, beforeCursor);
            owner.requestRender();
        }
        return handled;
    }

    private boolean run(Cx cx, KeyEvent key) {
        Modifiers mods = key.modifiers().withoutLocks();
        boolean ctrl = mods.hasCtrl();
        boolean alt = mods.hasAlt() || mods.hasMeta();
        boolean shift = mods.hasShift();
        boolean superKey = mods.hasSuper();
        KeyCode code = key.code();
        if (code instanceof KeyCode.Special special) {
            switch (special) {
                case ENTER, LINE_FEED -> {
                    boolean submit = singleLine || submitOnEnter || ctrl || alt || superKey;
                    if (submit) {
                        String current = text();
                        emitCommitIfChanged(cx);
                        submitHandlers.emit(cx, current);
                    } else if (editable()) {
                        deleteSelection();
                        buffer.command(EditCommand.NEW_LINE);
                    }
                    return true;
                }
                case BACKSPACE -> {
                    return deleteKey(false, ctrl || alt);
                }
                case DELETE -> {
                    return deleteKey(true, ctrl || alt);
                }
                case LEFT -> {
                    movement(shift, false, ctrl || alt ? () -> wordMove(false)
                            : () -> buffer.command(EditCommand.MOVE_LEFT));
                    return true;
                }
                case RIGHT -> {
                    movement(shift, true, ctrl || alt ? () -> wordMove(true)
                            : () -> buffer.command(EditCommand.MOVE_RIGHT));
                    return true;
                }
                case UP -> {
                    return vertical(shift, 1, true);
                }
                case DOWN -> {
                    return vertical(shift, 1, false);
                }
                case PAGE_UP -> {
                    return vertical(shift, singleLine ? 0 : pageRows(), true);
                }
                case PAGE_DOWN -> {
                    return vertical(shift, singleLine ? 0 : pageRows(), false);
                }
                case HOME -> {
                    movement(shift, false, ctrl && !singleLine ? () -> buffer.setCursor(0, 0) : this::lineHome);
                    return true;
                }
                case END -> {
                    movement(shift, true, ctrl && !singleLine ? this::gotoBufferEnd : this::lineEnd);
                    return true;
                }
                case TAB -> {
                    if (singleLine || !editable() || ctrl || alt) {
                        return false;
                    }
                    insert("\t");
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
        if (code instanceof KeyCode.Char character && (ctrl || superKey)) {
            int lower = character.lowercase();
            boolean upper = character.codePoint() != lower || shift;
            switch (lower) {
                case 'a' -> {
                    if (singleLine) {
                        movement(false, false, this::lineHome);
                    } else {
                        selectAll();
                    }
                    return true;
                }
                case 'e' -> {
                    movement(false, true, this::lineEnd);
                    return true;
                }
                case 'u' -> {
                    if (editable()) {
                        deleteToLineStart();
                    }
                    return true;
                }
                case 'k' -> {
                    if (editable()) {
                        deleteToLineEnd();
                    }
                    return true;
                }
                case 'w' -> {
                    if (editable()) {
                        deleteWord(false);
                    }
                    return true;
                }
                case 'd' -> {
                    if (editable() && !deleteSelection()) {
                        buffer.command(EditCommand.DELETE_FORWARD);
                    }
                    return true;
                }
                case 'b' -> {
                    movement(false, false, () -> buffer.command(EditCommand.MOVE_LEFT));
                    return true;
                }
                case 'f' -> {
                    movement(false, true, () -> buffer.command(EditCommand.MOVE_RIGHT));
                    return true;
                }
                case 'z' -> {
                    if (editable()) {
                        clearSelection();
                        if (upper) {
                            buffer.redo();
                        } else {
                            buffer.undo();
                        }
                    }
                    return true;
                }
                case 'y' -> {
                    if (editable()) {
                        clearSelection();
                        buffer.redo();
                    }
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
        if (code instanceof KeyCode.Char ch && alt && !ctrl) {
            int lower = ch.lowercase();
            switch (lower) {
                case 'b' -> {
                    movement(shift, false, () -> wordMove(false));
                    return true;
                }
                case 'f' -> {
                    movement(shift, true, () -> wordMove(true));
                    return true;
                }
                case 'd' -> {
                    if (editable()) {
                        deleteWord(true);
                    }
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
        String text = key.text();
        if (!text.isEmpty() && !ctrl && !alt && !superKey) {
            if (editable()) {
                insert(text);
            }
            return true;
        }
        return false;
    }

    /** Backspace or Delete: deletes the selection, else a word with {@code word}, else one character. */
    private boolean deleteKey(boolean forward, boolean word) {
        if (!editable()) {
            return true;
        }
        if (word) {
            deleteWord(forward);
        } else if (!deleteSelection()) {
            buffer.command(forward ? EditCommand.DELETE_FORWARD : EditCommand.BACKSPACE);
        }
        return true;
    }

    /** Moves {@code rows} visual rows up or down; a single-line editor leaves the key unused. */
    private boolean vertical(boolean shift, int rows, boolean up) {
        if (singleLine) {
            return false;
        }
        movement(shift, null, () -> {
            for (int i = 0; i < rows; i++) {
                if (up) {
                    view.moveUp();
                } else {
                    view.moveDown();
                }
            }
        });
        return true;
    }

    /** Inserts pasted text: escape sequences and control characters other than tab and line breaks are dropped. */
    boolean paste(Cx cx, String raw) {
        if (!editable()) {
            return false;
        }
        long before = epoch();
        EditorPosition beforeCursor = snapshotCursor();
        insert(sanitize(raw));
        changed(cx, before);
        cursorChanged(cx, beforeCursor);
        owner.requestRender();
        return true;
    }

    private static String sanitize(String raw) {
        String text = raw.replaceAll("\u001b\\[[0-9;?]*[ -/]*[@-~]", "").replaceAll("\u001b\\][^\u0007\u001b]*(\u0007|\u001b\\\\)", "");
        StringBuilder out = new StringBuilder(text.length());
        text.codePoints().forEach(c -> {
            if (!Character.isISOControl(c) || c == '\t' || c == '\n' || c == '\r') {
                out.appendCodePoint(c);
            }
        });
        return out.toString();
    }

    boolean mouse(Cx cx, MouseEvent event) {
        if (disabled) {
            return false;
        }
        switch (event.kind()) {
            case SCROLL_UP -> {
                scroll(-1);
                return true;
            }
            case SCROLL_DOWN -> {
                scroll(1);
                return true;
            }
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                cx.app().clearSelection();
                EditorPosition beforeCursor = snapshotCursor();
                int[] local = local(event);
                anchor = -1;
                view.selectLocal(local[0], local[1], local[0], local[1], false, SelectionUnit.CELL, true,
                        selectionColors);
                view.resetSelection();
                dragging = true;
                cursorChanged(cx, beforeCursor);
                owner.requestRender();
                return true;
            }
            case DRAG -> {
                if (!dragging) {
                    return false;
                }
                EditorPosition beforeCursor = snapshotCursor();
                int[] local = local(event);
                view.selectLocal(0, 0, local[0], local[1], true, SelectionUnit.CELL, true, selectionColors);
                cursorChanged(cx, beforeCursor);
                owner.requestRender();
                return true;
            }
            case UP -> {
                boolean was = dragging;
                dragging = false;
                if (was) {
                    String selected = view.selectedText();
                    if (selected != null && !selected.isEmpty()) {
                        cx.app().finishSelection(selected);
                    }
                }
                return was;
            }
            default -> {
                return false;
            }
        }
    }

    private int[] local(MouseEvent event) {
        Rect rect = owner.layout(Observation.CONTENT);
        int x = Math.clamp(event.x() - rect.x(), 0, Math.max(0, rect.intWidth() - 1));
        int y = Math.clamp(event.y() - rect.y(), 0, Math.max(0, rect.intHeight() - 1));
        return new int[] {x, y};
    }

    private void scroll(int rows) {
        if (singleLine) {
            return;
        }
        EditorViewport viewport = view.getViewport();
        int total = view.lineCounts(false)[1];
        int max = Math.max(0, total - viewport.height());
        int y = Math.clamp((long) viewport.y() + rows, 0, max);
        if (y != viewport.y()) {
            view.setViewport(new EditorViewport(viewport.x(), y, viewport.width(), viewport.height()), true);
            owner.requestRender();
        }
    }

    /** Runs the change handlers when the content changed since {@code before}, a content epoch. */
    void changed(Cx cx, long before) {
        if (contentChangedSince(before)) {
            changeHandlers.emit(cx, text());
        }
    }

    private long epoch() {
        return info().contentEpoch();
    }

    /** Whether the content changed since {@code before}, a content epoch, and change handlers are listening. */
    private boolean contentChangedSince(long before) {
        return epoch() != before && !changeHandlers.isEmpty();
    }

    private EditorPosition snapshotCursor() {
        return cursorChangeHandlers.isEmpty() ? null : view.cursorPosition();
    }

    private void cursorChanged(Cx cx, EditorPosition before) {
        if (before != null && !cursorChangeHandlers.isEmpty()) {
            EditorPosition after = view.cursorPosition();
            if (!after.equals(before)) {
                cursorChangeHandlers.emit(cx, after);
            }
        }
    }

    private void notifyCursorDeferred(EditorPosition before) {
        if (before != null && !cursorChangeHandlers.isEmpty()) {
            EditorPosition after = view.cursorPosition();
            if (!after.equals(before)) {
                app.defer(cx -> {
                    if (!closed) {
                        cursorChangeHandlers.emit(cx, after);
                    }
                });
            }
        }
    }

    /** Inserts text for the program and tells the change handlers after the current event, as typing would. */
    void insertNotifying(App app, String text) {
        long before = epoch();
        EditorPosition beforeCursor = snapshotCursor();
        insert(text);
        owner.requestRender();
        if (contentChangedSince(before)) {
            String now = text();
            app.defer(cx -> {
                if (!closed) {
                    changeHandlers.emit(cx, now);
                }
            });
        }
        notifyCursorDeferred(beforeCursor);
    }

    // ---- program edits --------------------------------------------------------------------------------------------

    void undo() {
        long before = epoch();
        EditorPosition beforeCursor = snapshotCursor();
        clearSelection();
        buffer.undo();
        owner.requestRender();
        if (contentChangedSince(before)) {
            String now = text();
            app.defer(cx -> {
                if (!closed) {
                    changeHandlers.emit(cx, now);
                }
            });
        }
        notifyCursorDeferred(beforeCursor);
    }

    void redo() {
        long before = epoch();
        EditorPosition beforeCursor = snapshotCursor();
        clearSelection();
        buffer.redo();
        owner.requestRender();
        if (contentChangedSince(before)) {
            String now = text();
            app.defer(cx -> {
                if (!closed) {
                    changeHandlers.emit(cx, now);
                }
            });
        }
        notifyCursorDeferred(beforeCursor);
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        changeHandlers.clear();
        commitHandlers.clear();
        submitHandlers.clear();
        cursorChangeHandlers.clear();
        if (!node.isClosed() && node.session().sessionState() == SessionState.OPEN) {
            node.setEditorView(null);
        }
        view.close();
        buffer.close();
    }
}
