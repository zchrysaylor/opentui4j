package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import io.github.zchrysaylor.opentui4j.app.TimerId;
import io.github.zchrysaylor.opentui4j.input.KeyAliasMap;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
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
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.TextRange;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable.EditorTraits;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable.SelectionOccupancy;
import io.github.zchrysaylor.opentui4j.renderable.EditBufferRenderable.TextareaAction;
import io.github.zchrysaylor.opentui4j.renderable.ExtmarksController.Extmark;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditHighlight;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditPosition;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorMeasure;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorSelection;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextLine;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Editing behavior shared by {@link InputRenderable} and {@link TextareaRenderable}: a native {@link EditBuffer} shown
 * through an {@link EditorView} bound to the renderable's editor node.
 *
 * <p>Offsets count display cells from the document start, one per newline, as the native editor counts them.
 */
final class EditorCore {
    private static final ValueLayout.OfInt U32 = ValueLayout.JAVA_INT_UNALIGNED;
    private static final float DEFAULT_SCROLL_MARGIN = 0.2f;

    /** What the notifications after an edit or a movement compare with. {@code cursor} is null if nobody listens. */
    private record Before(long epoch, EditorPosition cursor, int scrollY) {}

    private final App app;
    private final Renderable<?> owner;
    private final Node node;
    private final EditBuffer buffer;
    private final EditorView view;
    private final boolean singleLine;
    private final Handlers<String> inputHandlers = new Handlers<>();
    private final Handlers<String> changeHandlers = new Handlers<>();
    private final Handlers<String> submitHandlers = new Handlers<>();
    private final Handlers<EditorPosition> cursorChangeHandlers = new Handlers<>();
    private final Handlers<EditorTraits> traitsHandlers = new Handlers<>();
    private final Map<HandlerId, Runnable> lineInfoListeners = new LinkedHashMap<>();
    /** The text the change handlers last heard of, or that was there on focus. */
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
    /** Spans without a color take {@link #placeholderColor}. */
    private List<Span> placeholder = List.of();
    private int minLength;
    private int maxLength;
    private boolean disabled;
    private boolean readOnly;
    private boolean submitOnEnter;
    private Color selectionFg;
    private Color selectionBg;
    private SelectionOccupancy selectionOccupancy = SelectionOccupancy.CELL;
    private float scrollMargin = DEFAULT_SCROLL_MARGIN;
    private int scrollSpeed = 16;
    private SyntaxStyle syntaxStyle;
    private EditorTraits traits = EditorTraits.NONE;

    private List<KeyBinding<TextareaAction>> keyBindings = List.of();
    private KeyAliasMap keyAliases = KeyAliasMap.DEFAULT;
    private KeyBinding.Table<TextareaAction> keyTable;

    private ExtmarksController marks;
    /** How many steps the buffer can undo. */
    private int undoSteps;

    /** The offset a keyboard selection started from, or -1. */
    private int anchor = -1;
    private boolean dragging;
    /** The last cell of a drag, and the timer that scrolls while it stays near an edge. */
    private int dragX;
    private int dragY;
    private TimerId dragScroll;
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
        rebuildKeyTable();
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
        view.setScrollMargin(scrollMargin);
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
        view.setPlaceholder(placeholder.stream()
                .map(span -> span.style().fg() == null ? span.fg(placeholderColor) : span)
                .toList());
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

    void placeholder(List<Span> spans) {
        placeholder = spans == null ? List.of() : spans.stream().filter(span -> !span.isEmpty()).toList();
        refreshPlaceholder();
        owner.requestRender();
    }

    /** The placeholder without its styles. */
    String placeholder() {
        StringBuilder text = new StringBuilder();
        for (Span span : placeholder) {
            text.append(span.text());
        }
        return text.toString();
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

    void selectionFg(Color color) {
        selectionFg = color;
        recolorSelection();
    }

    void selectionBg(Color color) {
        selectionBg = color;
        recolorSelection();
    }

    /** The colors to select with: the editor's own, else the app's. */
    private SelectionColors selectionColors() {
        return new SelectionColors(selectionFg != null ? selectionFg : app.selectionFg(),
                selectionBg != null ? selectionBg : app.selectionBg());
    }

    private void recolorSelection() {
        SelectionColors colors = selectionColors();
        select(raw -> {
            OtEditorSelection.operation(raw, OpenTuiConstants.OT_EDITOR_SELECT_COLORS);
            raw.set(U32, OtEditorSelection.FLAGS_OFFSET,
                    OpenTuiConstants.OT_SCENE_TEXT_FOREGROUND | OpenTuiConstants.OT_SCENE_TEXT_BACKGROUND);
            colors.fg().writeTo(raw, OtEditorSelection.FOREGROUND_OFFSET);
            colors.bg().writeTo(raw, OtEditorSelection.BACKGROUND_OFFSET);
        });
    }

    void selectionOccupancy(SelectionOccupancy occupancy) {
        Objects.requireNonNull(occupancy, "occupancy");
        select(raw -> {
            OtEditorSelection.operation(raw, OpenTuiConstants.OT_EDITOR_SELECT_OCCUPANCY);
            OtEditorSelection.behavior(raw, occupancy == SelectionOccupancy.BOUNDARY
                    ? OpenTuiConstants.OT_SELECTION_OCCUPANCY_BOUNDARY
                    : OpenTuiConstants.OT_SELECTION_OCCUPANCY_CELL);
        });
        selectionOccupancy = occupancy;
    }

    SelectionOccupancy selectionOccupancy() {
        return selectionOccupancy;
    }

    void minLength(int min) {
        int next = Math.max(0, min);
        if (maxLength > 0 && next > maxLength) {
            throw new IllegalArgumentException("minLength " + next + " is over maxLength " + maxLength);
        }
        minLength = next;
    }

    int minLength() {
        return minLength;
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
        if (value) {
            endDrag();
        }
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

    void wrap(WrapMode mode) {
        view.setWrapMode(Objects.requireNonNull(mode, "mode"));
        owner.requestRender();
        fireLineInfoChange();
    }

    void tabWidth(int width) {
        buffer.setTabWidth(width);
        owner.requestRender();
        fireLineInfoChange();
    }

    void tabIndicator(int codePoint) {
        view.setTabIndicator(codePoint);
        owner.requestRender();
    }

    void tabIndicatorColor(Color color) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = MemorySegment.NULL;
            if (color != null) {
                raw = arena.allocate(8, 2);
                color.writeTo(raw, 0);
            }
            OpenTuiException.check("ot_editor_view_set_tab_color",
                    OpenTuiSymbols.ot_editor_view_set_tab_color(context(), view.rawHandle(), raw));
        }
        owner.requestRender();
    }

    void scrollMargin(float margin) {
        scrollMargin = Math.clamp(margin, 0f, 0.5f);
        view.setScrollMargin(scrollMargin);
        owner.requestRender();
    }

    void scrollSpeed(int rowsPerSecond) {
        scrollSpeed = Math.max(0, rowsPerSecond);
        stopDragScroll();
    }

    int scrollSpeed() {
        return scrollSpeed;
    }

    void traits(EditorTraits value) {
        if (Objects.requireNonNull(value, "traits").equals(traits)) {
            return;
        }
        traits = value;
        if (!traitsHandlers.isEmpty()) {
            deferred(cx -> traitsHandlers.emit(cx, value));
        }
    }

    EditorTraits traits() {
        return traits;
    }

    // ---- key bindings -----------------------------------------------------------------------------------------------

    private void rebuildKeyTable() {
        List<KeyBinding<TextareaAction>> overrides = new ArrayList<>();
        if (singleLine || submitOnEnter) {
            overrides.addAll(InputRenderable.defaultInputKeyBindings());
        }
        overrides.addAll(keyBindings);
        keyTable = KeyBinding.Table.merge(TextareaRenderable.defaultTextareaKeyBindings(), overrides, keyAliases);
    }

    void submitOnEnter(boolean value) {
        submitOnEnter = value;
        rebuildKeyTable();
    }

    void keyBindings(List<KeyBinding<TextareaAction>> bindings) {
        keyBindings = bindings == null ? List.of() : List.copyOf(bindings);
        rebuildKeyTable();
    }

    List<KeyBinding<TextareaAction>> keyBindings() {
        return keyTable.bindings();
    }

    void keyAliasMap(KeyAliasMap aliases) {
        keyAliases = aliases == null ? KeyAliasMap.DEFAULT : KeyAliasMap.withDefaults(aliases.aliases());
        rebuildKeyTable();
    }

    // ---- highlights -------------------------------------------------------------------------------------------------

    void syntaxStyle(SyntaxStyle style) {
        buffer.setSyntaxStyle(style);
        syntaxStyle = style;
        owner.requestRender();
    }

    SyntaxStyle syntaxStyle() {
        return syntaxStyle;
    }

    void addLineHighlight(int line, int start, int end, int styleId, int priority, int ref) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditHighlight.allocate(arena);
            raw.set(U32, OtEditHighlight.START_OFFSET, start);
            raw.set(U32, OtEditHighlight.END_OFFSET, end);
            raw.set(U32, OtEditHighlight.STYLE_ID_OFFSET, styleId);
            raw.set(U32, OtEditHighlight.PRIORITY_OFFSET, priority);
            raw.set(U32, OtEditHighlight.REF_OFFSET, ref);
            OpenTuiException.check("ot_edit_buffer_highlight", OpenTuiSymbols.ot_edit_buffer_highlight(context(),
                    buffer.rawHandle(), OpenTuiConstants.OT_EDIT_HIGHLIGHT_ADD_LINE, line, raw));
        }
        owner.requestRender();
    }

    void addHighlight(int start, int end, int styleId, int priority, int ref) {
        buffer.addHighlight(start, end, styleId, priority, ref);
        owner.requestRender();
    }

    void removeHighlights(int ref) {
        buffer.removeHighlights(ref);
        owner.requestRender();
    }

    void clearHighlights() {
        buffer.clearHighlights();
        if (marks != null) {
            marks.syncHighlights();
        }
        owner.requestRender();
    }

    // ---- extmarks ---------------------------------------------------------------------------------------------------

    ExtmarksController extmarks() {
        if (marks == null) {
            marks = new ExtmarksController(buffer);
            // Undoing past this moment finds no marks, as there were none.
            for (int step = 0; step < undoSteps; step++) {
                marks.saveSnapshot();
            }
        }
        return marks;
    }

    /** Records that the buffer added an undo step. Call it before moving the marks. */
    private void stepAdded() {
        undoSteps++;
        if (marks != null) {
            marks.saveSnapshot();
        }
    }

    /** Runs an edit that adds one undo step and only deletes text, leaving the cursor where that text was. */
    private void deleting(Runnable edit) {
        long epoch = epoch();
        int end = marks == null ? 0 : endOffset();
        edit.run();
        if (epoch() == epoch) {
            return;
        }
        stepAdded();
        if (marks != null) {
            marks.adjustForDelete(cursorOffset(), Math.max(0, end - endOffset()));
        }
    }

    /** Moves the cursor out of a virtual mark that a movement from {@code from} ended in or stepped onto. */
    private void stepOverMarks(int from) {
        if (marks == null) {
            return;
        }
        int at = cursorOffset();
        int outside = marks.resolveCursorOffset(from, at);
        if (outside != at) {
            buffer.command(EditCommand.CURSOR_OFFSET, outside);
        }
    }

    /** Deletes the virtual mark at the cursor as one unit; false if there is none on that side. */
    private boolean deleteVirtualMark(boolean forward) {
        Extmark mark = marks == null ? null : marks.virtualToDelete(cursorOffset(), forward);
        if (mark == null) {
            return false;
        }
        view.setSelection(mark.start(), mark.end(), null);
        return deleteSelection();
    }

    // ---- focus and handlers -----------------------------------------------------------------------------------------

    void handleFocus(Cx cx, boolean focused) {
        applyColors(focused);
        applyCursor();
        if (focused) {
            committedText = text();
        } else {
            commit(cx);
        }
    }

    /** Runs the change handlers if the text differs from the committed one. */
    private void commit(Cx cx) {
        String current = text();
        if (!current.equals(committedText)) {
            committedText = current;
            changeHandlers.emit(cx, current);
        }
    }

    /** Commits and submits, unless the text is shorter than the minimum length. */
    private boolean submit(Cx cx) {
        String current = text();
        if (length(current) < minLength) {
            return false;
        }
        commit(cx);
        submitHandlers.emit(cx, current);
        return true;
    }

    HandlerId onInput(BiConsumer<Cx, String> handler) {
        return inputHandlers.add(handler);
    }

    HandlerId onChange(BiConsumer<Cx, String> handler) {
        return changeHandlers.add(handler);
    }

    HandlerId onSubmit(BiConsumer<Cx, String> handler) {
        return submitHandlers.add(handler);
    }

    HandlerId onCursorChange(BiConsumer<Cx, EditorPosition> handler) {
        return cursorChangeHandlers.add(handler);
    }

    HandlerId onTraitsChange(BiConsumer<Cx, EditorTraits> handler) {
        return traitsHandlers.add(handler);
    }

    boolean removeHandler(HandlerId id) {
        return inputHandlers.remove(id) | changeHandlers.remove(id) | submitHandlers.remove(id)
                | cursorChangeHandlers.remove(id) | traitsHandlers.remove(id);
    }

    // ---- line information -------------------------------------------------------------------------------------------

    /** Every wrapped line of the document; those of the placeholder while it shows. */
    LineInfo lineInfo() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment measure = OtEditorMeasure.allocate(arena);
            readLines(MemorySegment.NULL, 0, measure);
            int count = measure.get(U32, OtEditorMeasure.LINE_COUNT_OFFSET);
            if (count == 0) {
                return LineInfo.EMPTY;
            }
            MemorySegment lines = OtSceneTextLine.allocateArray(arena, count);
            readLines(lines, count, measure);
            return new LineInfo(column(lines, count, OtSceneTextLine.START_COLS_OFFSET),
                    column(lines, count, OtSceneTextLine.WIDTH_COLS_OFFSET),
                    measure.get(U32, OtEditorMeasure.WIDTH_COLS_MAX_OFFSET),
                    column(lines, count, OtSceneTextLine.SOURCE_LINE_OFFSET),
                    column(lines, count, OtSceneTextLine.WRAP_INDEX_OFFSET));
        }
    }

    private void readLines(MemorySegment lines, int capacity, MemorySegment measure) {
        OpenTuiException.check("ot_editor_view_get_lines", OpenTuiSymbols.ot_editor_view_get_lines(context(),
                view.rawHandle(), 1, lines, capacity, measure));
    }

    /** One field of every line. */
    private static int[] column(MemorySegment lines, int count, long field) {
        int[] values = new int[count];
        for (int i = 0; i < count; i++) {
            values[i] = lines.get(U32, (long) i * OtSceneTextLine.SIZE + field);
        }
        return values;
    }

    int virtualLineCount() {
        return view.lineCounts(false)[1];
    }

    int scrollY() {
        return view.getViewport().y();
    }

    HandlerId addLineInfoListener(Runnable listener) {
        HandlerId id = HandlerId.next();
        lineInfoListeners.put(id, Objects.requireNonNull(listener, "listener"));
        return id;
    }

    boolean removeLineInfoListener(HandlerId id) {
        return lineInfoListeners.remove(id) != null;
    }

    void fireLineInfoChange() {
        for (Runnable listener : List.copyOf(lineInfoListeners.values())) {
            listener.run();
        }
    }

    // ---- native calls the wrappers do not have ------------------------------------------------------------------------

    private MemorySegment context() {
        return buffer.context().raw();
    }

    private interface SelectionRequest {
        void fill(MemorySegment raw);
    }

    private void select(SelectionRequest request) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditorSelection.allocate(arena);
            request.fill(raw);
            OpenTuiException.check("ot_editor_view_select",
                    OpenTuiSymbols.ot_editor_view_select(context(), view.rawHandle(), raw, arena.allocate(U32)));
        }
        owner.requestRender();
    }

    /** The offset of the document's end. */
    private int endOffset() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditPosition.allocate(arena);
            OpenTuiException.check("ot_edit_buffer_get_position", OpenTuiSymbols.ot_edit_buffer_get_position(
                    context(), buffer.rawHandle(), OpenTuiConstants.OT_EDIT_POSITION_END, 0, 0, raw));
            return raw.get(U32, OtEditPosition.OFFSET_OFFSET);
        }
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

    /** Replaces the text without undo history and moves the cursor to the end. Does not call the input handlers. */
    void setText(String text) {
        Before before = before();
        clearSelection();
        buffer.setText(fitted(text));
        undoSteps = 0;
        if (marks != null) {
            marks.clear();
            marks.clearHistory();
        }
        gotoBufferEnd();
        if (!owner.isFocused()) {
            committedText = text();
        }
        owner.requestRender();
        notifyViewDeferred(before);
    }

    private String fitted(String text) {
        return limit(accepted(Objects.requireNonNullElse(text, "")), Integer.MAX_VALUE, true);
    }

    void setCursorOffset(int offset) {
        moveCursor(() -> view.setCursorOffset(Math.max(0, offset)));
    }

    void setCursor(int row, int col) {
        moveCursor(() -> buffer.setCursor(Math.max(0, row), Math.max(0, col)));
    }

    void gotoLine(int line) {
        moveCursor(() -> buffer.command(EditCommand.GOTO_LINE, Math.max(0, line)));
    }

    void gotoEnd() {
        moveCursor(this::gotoBufferEnd);
    }

    /** A cursor movement by the program. */
    private void moveCursor(Runnable step) {
        Before before = before();
        int from = cursorOffset();
        clearSelection();
        step.run();
        stepOverMarks(from);
        owner.requestRender();
        notifyViewDeferred(before);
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
    private void insert(String raw) {
        TextRange selected = selection();
        String text = limit(accepted(raw), selected == null ? 0 : length(view.selectedText()), false);
        if (text.isEmpty()) {
            return;
        }
        int start = selected == null ? cursorOffset() : selected.start();
        int removed = selected == null ? 0 : selected.end() - selected.start();
        int end = marks == null ? 0 : endOffset();
        anchor = -1;
        view.replaceSelection(text);
        view.resetSelection();
        // Replacing a selection is two undo steps: the deletion, then the insertion.
        if (removed > 0) {
            stepAdded();
            if (marks != null) {
                marks.adjustForDelete(start, removed);
            }
        }
        stepAdded();
        if (marks != null) {
            marks.adjustForInsert(start, Math.max(0, endOffset() - (end - removed)));
        }
    }

    private boolean deleteSelection() {
        boolean selected = selection() != null;
        if (selected) {
            deleting(view::deleteSelection);
        }
        clearSelection();
        return selected;
    }

    // ---- movement -----------------------------------------------------------------------------------------------

    private void gotoBufferEnd() {
        buffer.command(EditCommand.GOTO_LINE, Math.max(0, info().lineCount() - 1));
        EditorPosition end = lineEndPosition();
        buffer.setCursor(end.logicalRow(), end.logicalCol());
    }

    private EditorPosition lineEndPosition() {
        return view.position(OpenTuiConstants.OT_EDITOR_POSITION_EOL);
    }

    /** To the line's start, or from there to the end of the line before. */
    private void lineHome() {
        EditInfo info = info();
        if (info.cursorCol() > 0 || info.cursorRow() == 0) {
            buffer.setCursor(info.cursorRow(), 0);
        } else {
            buffer.command(EditCommand.MOVE_LEFT);
        }
    }

    /** To the line's end, or from there to the start of the next line. */
    private void lineEnd() {
        EditInfo info = info();
        EditorPosition end = lineEndPosition();
        if (info.cursorCol() == end.logicalCol() && info.cursorRow() + 1 < info.lineCount()) {
            buffer.setCursor(info.cursorRow() + 1, 0);
        } else {
            buffer.setCursor(end.logicalRow(), end.logicalCol());
        }
    }

    private void visualLineHome() {
        EditorPosition start = view.position(OpenTuiConstants.OT_EDITOR_POSITION_VISUAL_SOL);
        buffer.setCursor(start.logicalRow(), start.logicalCol());
    }

    private EditorPosition wordPosition(boolean forward) {
        return view.position(forward ? OpenTuiConstants.OT_EDITOR_POSITION_NEXT_WORD
                : OpenTuiConstants.OT_EDITOR_POSITION_PREV_WORD);
    }

    private void wordMove(boolean forward) {
        buffer.command(EditCommand.CURSOR_OFFSET, wordPosition(forward).offset());
    }

    private void deleteRange(int startRow, int startCol, int endRow, int endCol) {
        deleting(() -> buffer.deleteRange(startRow, startCol, endRow, endCol));
    }

    private void deleteCharacter(boolean forward) {
        if (!deleteSelection() && !deleteVirtualMark(forward)) {
            deleting(() -> buffer.command(forward ? EditCommand.DELETE_FORWARD : EditCommand.BACKSPACE));
        }
    }

    private void deleteWord(boolean forward) {
        if (deleteSelection()) {
            return;
        }
        EditInfo info = info();
        EditorPosition word = wordPosition(forward);
        if (forward && word.offset() > info.cursorOffset()) {
            deleteRange(info.cursorRow(), info.cursorCol(), word.logicalRow(), word.logicalCol());
        } else if (!forward && word.offset() < info.cursorOffset()) {
            deleteRange(word.logicalRow(), word.logicalCol(), info.cursorRow(), info.cursorCol());
        }
    }

    private void deleteToLineStart() {
        clearSelection();
        EditInfo info = info();
        if (info.cursorCol() > 0) {
            deleteRange(info.cursorRow(), 0, info.cursorRow(), info.cursorCol());
        } else if (info.cursorRow() > 0) {
            deleteCharacter(false);
        }
    }

    private void deleteToLineEnd() {
        clearSelection();
        EditInfo info = info();
        EditorPosition end = lineEndPosition();
        if (end.logicalCol() > info.cursorCol()) {
            deleteRange(info.cursorRow(), info.cursorCol(), end.logicalRow(), end.logicalCol());
        } else if (!singleLine && info.cursorRow() + 1 < info.lineCount()) {
            deleteCharacter(true);
        }
    }

    private void deleteLine() {
        clearSelection();
        deleting(() -> buffer.command(EditCommand.DELETE_LINE));
    }

    /** Moves the cursor; with {@code select}, extends the selection from its anchor, otherwise clears it. */
    private void movement(boolean select, Boolean collapseToEnd, Runnable step) {
        int from = cursorOffset();
        TextRange current = selection();
        if (select) {
            int start = anchor >= 0 ? anchor : from;
            if (current != null && anchor < 0) {
                start = from == current.start() ? current.end() : current.start();
            }
            step.run();
            int cursor = cursorOffset();
            anchor = start;
            if (start == cursor) {
                view.resetSelection();
            } else {
                view.setSelection(Math.min(start, cursor), Math.max(start, cursor), selectionColors());
            }
            return;
        }
        clearSelection();
        if (collapseToEnd != null && current != null) {
            int edge = collapseToEnd ? current.end() : current.start();
            buffer.command(EditCommand.CURSOR_OFFSET, edge);
            stepOverMarks(edge);
            return;
        }
        step.run();
        stepOverMarks(from);
    }

    void selectAll() {
        Before before = before();
        selectEverything();
        owner.requestRender();
        notifyViewDeferred(before);
    }

    private void selectEverything() {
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
        Before before = before();
        boolean handled = run(cx, key);
        if (handled && !closed) {
            notifyAfter(cx, before);
            owner.requestRender();
        }
        return handled;
    }

    private boolean run(Cx cx, KeyEvent key) {
        Modifiers mods = key.modifiers().withoutLocks();
        boolean chorded = mods.hasCtrl() || mods.hasAlt() || mods.hasMeta() || mods.hasSuper() || mods.hasHyper();
        if (!traits.suspend()) {
            Optional<TextareaAction> action = keyTable.match(key);
            if (action.isPresent()) {
                return perform(cx, action.get());
            }
            if (!chorded && !singleLine && key.code() instanceof KeyCode.Special special) {
                switch (special) {
                    case PAGE_UP -> {
                        return vertical(mods.hasShift(), pageRows(), true);
                    }
                    case PAGE_DOWN -> {
                        return vertical(mods.hasShift(), pageRows(), false);
                    }
                    case TAB -> {
                        if (!editable()) {
                            return false;
                        }
                        insert("\t");
                        return true;
                    }
                    default -> { }
                }
            }
        }
        if (chorded || key.text().isEmpty() || containsControlChar(key.text())) {
            return false;
        }
        if (!editable()) {
            return false;
        }
        insert(key.text());
        return true;
    }

    private static boolean containsControlChar(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < 0x20 || (c >= 0x7f && c <= 0x9f)) {
                return true;
            }
        }
        return false;
    }

    /** Runs a bound action; false leaves the key to the renderables around the editor. */
    private boolean perform(Cx cx, TextareaAction action) {
        return switch (action) {
            case MOVE_LEFT -> move(false, false, () -> buffer.command(EditCommand.MOVE_LEFT));
            case MOVE_RIGHT -> move(false, true, () -> buffer.command(EditCommand.MOVE_RIGHT));
            case MOVE_UP -> vertical(false, 1, true);
            case MOVE_DOWN -> vertical(false, 1, false);
            case SELECT_LEFT -> move(true, false, () -> buffer.command(EditCommand.MOVE_LEFT));
            case SELECT_RIGHT -> move(true, true, () -> buffer.command(EditCommand.MOVE_RIGHT));
            case SELECT_UP -> vertical(true, 1, true);
            case SELECT_DOWN -> vertical(true, 1, false);
            case LINE_HOME -> move(false, false, this::lineHome);
            case LINE_END -> move(false, true, this::lineEnd);
            case SELECT_LINE_HOME -> move(true, false, this::lineHome);
            case SELECT_LINE_END -> move(true, true, this::lineEnd);
            case VISUAL_LINE_HOME -> move(false, false, this::visualLineHome);
            case VISUAL_LINE_END -> move(false, true, view::gotoVisualLineEnd);
            case SELECT_VISUAL_LINE_HOME -> move(true, false, this::visualLineHome);
            case SELECT_VISUAL_LINE_END -> move(true, true, view::gotoVisualLineEnd);
            case BUFFER_HOME -> move(false, false, () -> buffer.setCursor(0, 0));
            case BUFFER_END -> move(false, true, this::gotoBufferEnd);
            case SELECT_BUFFER_HOME -> move(true, false, () -> buffer.setCursor(0, 0));
            case SELECT_BUFFER_END -> move(true, true, this::gotoBufferEnd);
            case WORD_FORWARD -> move(false, true, () -> wordMove(true));
            case WORD_BACKWARD -> move(false, false, () -> wordMove(false));
            case SELECT_WORD_FORWARD -> move(true, true, () -> wordMove(true));
            case SELECT_WORD_BACKWARD -> move(true, false, () -> wordMove(false));
            case SELECT_ALL -> {
                selectEverything();
                yield true;
            }
            case DELETE_LINE -> edit(this::deleteLine);
            case DELETE_TO_LINE_END -> edit(this::deleteToLineEnd);
            case DELETE_TO_LINE_START -> edit(this::deleteToLineStart);
            case BACKSPACE -> edit(() -> deleteCharacter(false));
            case DELETE -> edit(() -> deleteCharacter(true));
            case DELETE_WORD_FORWARD -> edit(() -> deleteWord(true));
            case DELETE_WORD_BACKWARD -> edit(() -> deleteWord(false));
            case NEWLINE -> !singleLine && edit(() -> insert("\n"));
            case UNDO -> edit(() -> history(false));
            case REDO -> edit(() -> history(true));
            case SUBMIT -> submit(cx);
        };
    }

    private boolean move(boolean select, boolean collapseToEnd, Runnable step) {
        movement(select, collapseToEnd, step);
        return true;
    }

    /** Runs an edit unless the editor is read-only, which uses the key all the same. */
    private boolean edit(Runnable edit) {
        if (editable()) {
            edit.run();
        }
        return true;
    }

    private void history(boolean redo) {
        clearSelection();
        if (redo ? !buffer.redo() : !buffer.undo()) {
            return;
        }
        undoSteps = Math.max(0, undoSteps + (redo ? 1 : -1));
        if (marks != null) {
            if (redo) {
                marks.redo();
            } else {
                marks.undo();
            }
        }
    }

    /** Moves {@code rows} visual rows up or down; a single-line editor leaves the key unused. */
    private boolean vertical(boolean select, int rows, boolean up) {
        if (singleLine) {
            return false;
        }
        movement(select, null, () -> {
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
        Before before = before();
        insert(sanitize(raw));
        notifyAfter(cx, before);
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
            case SCROLL_UP, SCROLL_DOWN -> {
                Before before = before();
                scroll(event.scrollDeltaY(), true);
                notifyAfter(cx, before);
                return true;
            }
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                cx.app().clearSelection();
                Before before = before();
                int[] local = local(event.x(), event.y());
                anchor = -1;
                dragAnchorX = local[0];
                dragAnchorY = local[1];
                view.selectLocal(local[0], local[1], local[0], local[1], false, SelectionUnit.CELL, true,
                        selectionColors());
                view.resetSelection();
                stepOverMarks(cursorOffset());
                dragging = true;
                notifyAfter(cx, before);
                owner.requestRender();
                return true;
            }
            case DRAG -> {
                if (!dragging) {
                    return false;
                }
                dragX = event.x();
                dragY = event.y();
                extendDrag(cx);
                syncDragScroll();
                return true;
            }
            case UP -> {
                boolean was = dragging;
                endDrag();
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

    private int[] local(int screenX, int screenY) {
        Rect rect = owner.layout(Observation.CONTENT);
        int x = Math.clamp(screenX - rect.x(), 0, Math.max(0, rect.intWidth() - 1));
        int y = Math.clamp(screenY - rect.y(), 0, Math.max(0, rect.intHeight() - 1));
        return new int[] {x, y};
    }

    private int dragAnchorX;
    private int dragAnchorY;

    private void extendDrag(Cx cx) {
        extendDrag(cx, true);
    }

    private void extendDrag(Cx cx, boolean followCursor) {
        Before before = before();
        int[] local = local(dragX, dragY);
        anchor = -1;
        view.selectLocal(dragAnchorX, dragAnchorY, local[0], local[1], true, SelectionUnit.CELL, true,
                selectionColors());
        notifyAfter(cx, before, followCursor);
        owner.requestRender();
    }

    private void endDrag() {
        dragging = false;
        stopDragScroll();
    }

    /** Which way a drag scrolls: -1 near or above the top edge, 1 near or below the bottom one, else 0. */
    private int dragDirection() {
        Rect rect = owner.layout(Observation.CONTENT);
        int height = rect.intHeight();
        int y = dragY - rect.y();
        // In a view too low for a middle, only leaving it scrolls.
        int margin = Math.max(1, (int) (height * scrollMargin));
        if (height <= 2 * margin) {
            margin = 0;
        }
        return y < margin ? -1 : y >= height - margin ? 1 : 0;
    }

    private void syncDragScroll() {
        if (singleLine || scrollSpeed == 0 || dragDirection() == 0) {
            stopDragScroll();
        } else if (dragScroll == null) {
            long intervalNs = Math.max(1_000_000L, 1_000_000_000L / Math.max(1, scrollSpeed));
            dragScroll = app.setInterval(Duration.ofNanos(intervalNs), this::dragScrollStep);
        }
    }

    private void dragScrollStep(Cx cx) {
        if (!dragging || !owner.isAttached() || !owner.isShown()) {
            endDrag();
            return;
        }
        if (scroll(dragDirection(), false)) {
            extendDrag(cx, false);
        }
    }

    private void stopDragScroll() {
        if (dragScroll != null) {
            app.cancelTimer(dragScroll);
            dragScroll = null;
        }
    }

    /** Scrolls by rows; {@code moveCursor} keeps the cursor in the view. Returns whether the view moved. */
    private boolean scroll(int rows, boolean moveCursor) {
        if (singleLine || rows == 0) {
            return false;
        }
        EditorViewport viewport = view.getViewport();
        int max = Math.max(0, virtualLineCount() - viewport.height());
        int y = Math.clamp((long) viewport.y() + rows, 0, max);
        if (y == viewport.y()) {
            return false;
        }
        int from = cursorOffset();
        view.setViewport(new EditorViewport(viewport.x(), y, viewport.width(), viewport.height()), moveCursor);
        if (moveCursor) {
            stepOverMarks(from);
        }
        owner.requestRender();
        return true;
    }

    // ---- notifications ------------------------------------------------------------------------------------------------

    private long epoch() {
        return info().contentEpoch();
    }

    private Before before() {
        return new Before(epoch(), cursorChangeHandlers.isEmpty() ? null : view.cursorPosition(),
                lineInfoListeners.isEmpty() ? 0 : scrollY());
    }

    /** Tells the handlers and listeners what changed since {@code before}. */
    private void notifyAfter(Cx cx, Before before) {
        notifyAfter(cx, before, true);
    }

    private void notifyAfter(Cx cx, Before before, boolean followCursor) {
        boolean edited = epoch() != before.epoch;
        notifyLineInfo(before, edited, followCursor);
        if (edited && !inputHandlers.isEmpty()) {
            inputHandlers.emit(cx, text());
        }
        if (closed || before.cursor == null) {
            return;
        }
        EditorPosition cursor = view.cursorPosition();
        if (!cursor.equals(before.cursor)) {
            cursorChangeHandlers.emit(cx, cursor);
        }
    }

    private void notifyLineInfo(Before before, boolean edited) {
        notifyLineInfo(before, edited, true);
    }

    private void notifyLineInfo(Before before, boolean edited, boolean followCursor) {
        if (lineInfoListeners.isEmpty()) {
            return;
        }
        // Counting with followCursor first scrolls to the cursor, as the next frame would.
        view.lineCounts(followCursor);
        if (edited || scrollY() != before.scrollY) {
            fireLineInfoChange();
        }
    }

    /** Tells the cursor handlers, after the current event, and the line listeners what changed. */
    private void notifyViewDeferred(Before before) {
        notifyLineInfo(before, epoch() != before.epoch);
        if (before.cursor == null) {
            return;
        }
        EditorPosition cursor = view.cursorPosition();
        if (!cursor.equals(before.cursor)) {
            deferred(cx -> cursorChangeHandlers.emit(cx, cursor));
        }
    }

    private void deferred(Consumer<Cx> task) {
        app.defer(cx -> {
            if (!closed) {
                task.accept(cx);
            }
        });
    }

    // ---- program edits --------------------------------------------------------------------------------------------

    /** Runs an edit for the program and tells the input handlers after the current event, as typing would. */
    private void programEdit(Runnable edit) {
        Before before = before();
        edit.run();
        owner.requestRender();
        if (epoch() != before.epoch && !inputHandlers.isEmpty()) {
            String now = text();
            deferred(cx -> inputHandlers.emit(cx, now));
        }
        notifyViewDeferred(before);
    }

    void insertText(String text) {
        programEdit(() -> insert(text));
    }

    /** Replaces the text as one undo step, dropping the marks. */
    void replaceText(String text) {
        programEdit(() -> {
            clearSelection();
            long beforeEpoch = epoch();
            buffer.setText(fitted(text), true);
            if (epoch() != beforeEpoch) {
                stepAdded();
            }
            if (marks != null) {
                marks.clear();
            }
            gotoBufferEnd();
        });
    }

    void clear() {
        if (!text().isEmpty()) {
            replaceText("");
        }
        clearHighlights();
    }

    void deleteLineNow() {
        programEdit(this::deleteLine);
    }

    void deleteWordNow(boolean forward) {
        programEdit(() -> deleteWord(forward));
    }

    void undo() {
        programEdit(() -> history(false));
    }

    void redo() {
        programEdit(() -> history(true));
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        endDrag();
        inputHandlers.clear();
        changeHandlers.clear();
        submitHandlers.clear();
        cursorChangeHandlers.clear();
        traitsHandlers.clear();
        lineInfoListeners.clear();
        if (marks != null) {
            marks.destroy();
        }
        if (!node.isClosed() && node.session().sessionState() == SessionState.OPEN) {
            node.setEditorView(null);
        }
        view.close();
        buffer.close();
    }
}
