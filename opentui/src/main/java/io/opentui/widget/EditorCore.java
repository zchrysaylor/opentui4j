package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.app.Handlers;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.input.MouseEventKind;
import io.opentui.layout.Rect;
import io.opentui.nativeapi.CursorStyle;
import io.opentui.nativeapi.EditBuffer;
import io.opentui.nativeapi.EditCommand;
import io.opentui.nativeapi.EditInfo;
import io.opentui.nativeapi.EditorPosition;
import io.opentui.nativeapi.EditorView;
import io.opentui.nativeapi.EditorViewport;
import io.opentui.nativeapi.MousePointer;
import io.opentui.nativeapi.Node;
import io.opentui.nativeapi.SelectionColors;
import io.opentui.nativeapi.SelectionUnit;
import io.opentui.nativeapi.TextRange;
import io.opentui.nativeapi.WrapMode;
import io.opentui.style.Color;
import io.opentui.style.Span;
import io.opentui.style.Style;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.theme.Theme;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Editing behavior shared by {@link Input} and {@link Textarea}, after the Rust binding's {@code EditorCore}: a native
 * {@link EditBuffer} shown through an {@link EditorView} bound to the widget's editor node.
 *
 * <p>Offsets count display cells from the document start, one per newline, as the native editor counts them.
 */
final class EditorCore {
    private final Widget<?> owner;
    private final Node node;
    private final EditBuffer buffer;
    private final EditorView view;
    private final boolean singleLine;
    private final Handlers<String> changeHandlers = new Handlers<>();
    private final Handlers<String> submitHandlers = new Handlers<>();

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

    EditorCore(App app, Widget<?> owner, boolean singleLine) {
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

    private void applyCursor() {
        node.setEditorOptions(showCursor && !disabled, cursorStyle, cursorBlinking, cursorColor, MousePointer.TEXT);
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

    boolean submitOnEnter() {
        return submitOnEnter;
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

    HandlerId onChange(BiConsumer<Cx, String> handler) {
        return changeHandlers.add(handler);
    }

    HandlerId onSubmit(BiConsumer<Cx, String> handler) {
        return submitHandlers.add(handler);
    }

    boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | submitHandlers.remove(id);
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
        String accepted = limit(accepted(Objects.requireNonNullElse(text, "")), Integer.MAX_VALUE, true);
        clearSelection();
        buffer.setText(accepted);
        gotoBufferEnd();
        owner.requestRender();
    }

    /** The text as the editor takes it: an {@link Input} drops line breaks. */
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
        EditInfo info = info();
        buffer.command(EditCommand.GOTO_LINE, Math.max(0, info.lineCount() - 1));
        EditorPosition end = view.position(OpenTuiConstants.OT_EDITOR_POSITION_EOL);
        buffer.setCursor(end.logicalRow(), end.logicalCol());
    }

    private void lineHome() {
        EditInfo info = info();
        buffer.setCursor(info.cursorRow(), 0);
    }

    private void lineEnd() {
        EditorPosition end = view.position(OpenTuiConstants.OT_EDITOR_POSITION_EOL);
        buffer.setCursor(end.logicalRow(), end.logicalCol());
    }

    private void wordMove(boolean forward) {
        EditorPosition word = view.position(forward ? OpenTuiConstants.OT_EDITOR_POSITION_NEXT_WORD
                : OpenTuiConstants.OT_EDITOR_POSITION_PREV_WORD);
        buffer.command(EditCommand.CURSOR_OFFSET, word.offset());
    }

    private void deleteWord(boolean forward) {
        if (deleteSelection()) {
            return;
        }
        EditInfo info = info();
        EditorPosition word = view.position(forward ? OpenTuiConstants.OT_EDITOR_POSITION_NEXT_WORD
                : OpenTuiConstants.OT_EDITOR_POSITION_PREV_WORD);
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
        clearSelection();
        buffer.setCursor(0, 0);
        movement(true, null, this::gotoBufferEnd);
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
        long before = info().contentEpoch();
        boolean handled = run(cx, key);
        if (handled) {
            changed(cx, before);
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
                        submitHandlers.emit(cx, text());
                    } else if (editable()) {
                        deleteSelection();
                        buffer.command(EditCommand.NEW_LINE);
                    }
                    return true;
                }
                case BACKSPACE -> {
                    if (!editable()) {
                        return true;
                    }
                    if (ctrl || alt) {
                        deleteWord(false);
                    } else if (!deleteSelection()) {
                        buffer.command(EditCommand.BACKSPACE);
                    }
                    return true;
                }
                case DELETE -> {
                    if (!editable()) {
                        return true;
                    }
                    if (ctrl || alt) {
                        deleteWord(true);
                    } else if (!deleteSelection()) {
                        buffer.command(EditCommand.DELETE_FORWARD);
                    }
                    return true;
                }
                case LEFT -> {
                    if (ctrl || alt) {
                        movement(shift, false, () -> wordMove(false));
                    } else {
                        movement(shift, false, () -> buffer.command(EditCommand.MOVE_LEFT));
                    }
                    return true;
                }
                case RIGHT -> {
                    if (ctrl || alt) {
                        movement(shift, true, () -> wordMove(true));
                    } else {
                        movement(shift, true, () -> buffer.command(EditCommand.MOVE_RIGHT));
                    }
                    return true;
                }
                case UP -> {
                    if (singleLine) {
                        return false;
                    }
                    movement(shift, null, view::moveUp);
                    return true;
                }
                case DOWN -> {
                    if (singleLine) {
                        return false;
                    }
                    movement(shift, null, view::moveDown);
                    return true;
                }
                case PAGE_UP -> {
                    if (singleLine) {
                        return false;
                    }
                    int rows = pageRows();
                    movement(shift, null, () -> {
                        for (int i = 0; i < rows; i++) {
                            view.moveUp();
                        }
                    });
                    return true;
                }
                case PAGE_DOWN -> {
                    if (singleLine) {
                        return false;
                    }
                    int rows = pageRows();
                    movement(shift, null, () -> {
                        for (int i = 0; i < rows; i++) {
                            view.moveDown();
                        }
                    });
                    return true;
                }
                case HOME -> {
                    if (ctrl && !singleLine) {
                        movement(shift, false, () -> buffer.setCursor(0, 0));
                    } else {
                        movement(shift, false, this::lineHome);
                    }
                    return true;
                }
                case END -> {
                    if (ctrl && !singleLine) {
                        movement(shift, true, this::gotoBufferEnd);
                    } else {
                        movement(shift, true, this::lineEnd);
                    }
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
        if (code instanceof KeyCode.Char && alt && !ctrl) {
            int lower = ((KeyCode.Char) code).lowercase();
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

    /** Inserts pasted text: escape sequences and control characters other than tab and line breaks are dropped. */
    boolean paste(Cx cx, String raw) {
        if (!editable()) {
            return false;
        }
        long before = info().contentEpoch();
        insert(sanitize(raw));
        changed(cx, before);
        owner.requestRender();
        return true;
    }

    static String sanitize(String raw) {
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
                int[] local = local(event);
                anchor = -1;
                view.selectLocal(local[0], local[1], local[0], local[1], false, SelectionUnit.CELL, true,
                        selectionColors);
                view.resetSelection();
                dragging = true;
                owner.requestRender();
                return true;
            }
            case DRAG -> {
                if (!dragging) {
                    return false;
                }
                int[] local = local(event);
                view.selectLocal(0, 0, local[0], local[1], true, SelectionUnit.CELL, true, selectionColors);
                owner.requestRender();
                return true;
            }
            case UP -> {
                boolean was = dragging;
                dragging = false;
                return was;
            }
            default -> {
                return false;
            }
        }
    }

    private int[] local(MouseEvent event) {
        Rect rect = owner.layout();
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
        if (info().contentEpoch() != before && !changeHandlers.isEmpty()) {
            changeHandlers.emit(cx, text());
        }
    }

    /** Inserts text for the program and tells the change handlers after the current event, as typing would. */
    void insertNotifying(App app, String text) {
        long before = info().contentEpoch();
        insert(text);
        owner.requestRender();
        if (info().contentEpoch() != before && !changeHandlers.isEmpty()) {
            String now = text();
            app.defer(cx -> changeHandlers.emit(cx, now));
        }
    }

    // ---- program edits --------------------------------------------------------------------------------------------

    void undo() {
        clearSelection();
        buffer.undo();
        owner.requestRender();
    }

    void redo() {
        clearSelection();
        buffer.redo();
        owner.requestRender();
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        changeHandlers.clear();
        submitHandlers.clear();
        if (!node.isClosed() && node.session().sessionState() == io.opentui.nativeapi.SessionState.OPEN) {
            node.setEditorView(null);
        }
        view.close();
        buffer.close();
    }
}
