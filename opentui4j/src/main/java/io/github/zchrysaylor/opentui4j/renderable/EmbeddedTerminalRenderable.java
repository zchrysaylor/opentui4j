package io.github.zchrysaylor.opentui4j.renderable;

import static io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants.*;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Cell;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.EmbeddedTerminal;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalCursor;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalKey;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalMouse;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalViewport;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.TerminalColors;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * An interactive terminal emulator pane. Program output written with {@link #write(byte[])} is interpreted by a native
 * {@link EmbeddedTerminal} (colors, cursor movement, scrollback) and composed into a {@link Buffer} the renderable shows.
 * While focused, keys, pastes, and focus changes are encoded the way the program asked for, as are mouse events it
 * tracks, and go to {@link #onData} together with the replies to the program's queries.
 *
 * <p>Connecting a process is the application's part: feed its output to {@link #write}, send it the bytes from
 * {@link #onData}, and resize its terminal from {@link #onTerminalResize}. With {@link #autoResize(boolean)}, on by
 * default, the emulated screen follows the renderable's laid-out size.
 *
 * <p>Unless the program tracks the mouse, the wheel scrolls the scrollback. Dragging selects text, and holding the
 * drag above or below the pane scrolls the history that way.
 */
public class EmbeddedTerminalRenderable extends Renderable<EmbeddedTerminalRenderable> {
    /** What produced the bytes {@link #onData} receives. */
    public enum DataSource {
        /** The user: a key, a paste, the mouse, or a focus change. */
        INPUT,
        /** The emulator, answering a query in the program's output. */
        RESPONSE
    }

    /**
     * The visible screen as text.
     *
     * @param text {@code lines} joined with newlines
     * @param lines the rows without trailing spaces, up to the last row with text
     * @param cursor the emulated cursor
     */
    public record Screen(String text, List<String> lines, int columns, int rows, TerminalCursor cursor) {
        public Screen {
            lines = List.copyOf(lines);
        }
    }

    /** Columns {@code start} through {@code end}, both included, of one row. */
    private record Span(int start, int end) {}

    /** The terminal cursor this renderable last asked for, in screen cells. */
    private record ScreenCursor(int x, int y, CursorStyle style, boolean blinking, Color color) {}

    private static final int DEFAULT_SCROLLBACK = 10_000_000;
    private static final int SIZE_MAX = 0xffff;
    /** Rows per second a drag held above or below the pane scrolls. */
    private static final double AUTO_SCROLL_SPEED = 72;
    private static final int AUTO_SCROLL_FPS = 60;
    private static final byte[] NO_BYTES = {};
    private static final TerminalCursor NO_CURSOR =
            new TerminalCursor(false, 0, 0, false, false, false, OT_EMBEDDED_TERMINAL_CURSOR_BLOCK, null);

    private final EmbeddedTerminal terminal;
    private final Buffer buffer;
    private final Map<HandlerId, BiConsumer<byte[], DataSource>> dataHandlers = new LinkedHashMap<>();
    private BiConsumer<Integer, Integer> onTerminalResize;
    private Runnable onScreenChange;
    private boolean autoResize = true;
    private boolean transparentBackground;
    private Color background = Color.TRANSPARENT;
    private Color[] defaultPalette;
    private Color defaultForeground;
    private Color defaultBackground;
    private ScreenCursor shownCursor;

    private boolean selectable = true;
    private boolean selection;
    /** What the drag's press selected, on the row it was pressed on. */
    private Span anchorSpan;
    /** Rows the anchor's text moved down the pane since the selection started. */
    private int anchorShift;
    private boolean anchored;
    private int anchorX;
    private int anchorY;
    private int focusX;
    private int focusY;
    private SelectionUnit selectionUnit = SelectionUnit.CELL;
    /** While a drag holds the pointer above (-1) or below (1) the pane, the history scrolls that way; else 0. */
    private int autoScroll;
    private double autoScrollRows;
    private Runnable stopAutoScroll;

    /** An 80 by 24 terminal with 10 MB of scrollback. */
    public EmbeddedTerminalRenderable(App app) {
        this(app, 80, 24);
    }

    public EmbeddedTerminalRenderable(App app, int cols, int rows) {
        this(app, cols, rows, DEFAULT_SCROLLBACK);
    }

    /** @param maxScrollback the most bytes of scrollback to keep; 0 for none */
    public EmbeddedTerminalRenderable(App app, int cols, int rows, int maxScrollback) {
        super(app, NodeKind.CUSTOM);
        if (maxScrollback < 0) {
            throw new IllegalArgumentException("maxScrollback must not be negative: " + maxScrollback);
        }
        int c = clampSize(cols);
        int r = clampSize(rows);
        terminal = EmbeddedTerminal.create(app.context(), c, r, maxScrollback);
        try {
            buffer = Buffer.withAlpha(app.context(), c, r, app.widthMethod());
        } catch (RuntimeException error) {
            terminal.close();
            throw error;
        }
        width(c);
        height(r);
        focusable(true);
        addHooks(Hooks.RESIZE);
        node().setSurface(buffer);
        compose();
    }

    private static int clampSize(int cells) {
        return Math.clamp(cells, 1, SIZE_MAX);
    }

    /** The emulator. Call {@link #refresh()} after changing it directly. */
    public EmbeddedTerminal terminal() {
        return terminal;
    }

    /** The cells the renderable shows. Composing replaces the rows the program changed. */
    public Buffer buffer() {
        return buffer;
    }

    // ---- output and responses ---------------------------------------------------------------------------------------

    /** Feeds program output. Replies to its queries go to the {@link #onData} handlers, or wait for {@link #drainResponses()}. */
    public EmbeddedTerminalRenderable write(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        if (isDestroyed()) {
            return this;
        }
        terminal.write(bytes);
        try {
            flushResponses();
        } finally {
            compose();
        }
        return this;
    }

    public EmbeddedTerminalRenderable write(String text) {
        return write(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * The replies the program's queries produced, to send back to the program. Empty while there is an {@link #onData}
     * handler, which gets them instead.
     */
    public byte[] drainResponses() {
        return isDestroyed() ? NO_BYTES : terminal.drainResponses();
    }

    private void flushResponses() {
        if (!dataHandlers.isEmpty()) {
            send(terminal.drainResponses(), DataSource.RESPONSE);
        }
    }

    /** Adds a handler for the bytes to send to the program. */
    public EmbeddedTerminalRenderable onData(BiConsumer<byte[], DataSource> handler) {
        addDataHandler(handler);
        return this;
    }

    /** As {@link #onData}, returning the id {@link #removeHandler(HandlerId)} takes. */
    public HandlerId addDataHandler(BiConsumer<byte[], DataSource> handler) {
        Objects.requireNonNull(handler, "handler");
        HandlerId id = HandlerId.next();
        dataHandlers.put(id, handler);
        return id;
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return dataHandlers.remove(id) != null || super.removeHandler(id);
    }

    /**
     * Runs {@code handler} with the columns and rows after the emulated screen changed size, or stops with {@code null}.
     * Replaces the previous handler.
     */
    public EmbeddedTerminalRenderable onTerminalResize(BiConsumer<Integer, Integer> handler) {
        onTerminalResize = handler;
        return this;
    }

    /**
     * Runs {@code handler} after the emulated screen was composed again, when {@link #screen()} is current, or stops with
     * {@code null}. Replaces the previous handler.
     */
    public EmbeddedTerminalRenderable onScreenChange(Runnable handler) {
        onScreenChange = handler;
        return this;
    }

    /** Sends bytes to the handlers; returns whether there were any bytes and a handler to take them. */
    private boolean send(byte[] bytes, DataSource source) {
        if (bytes.length == 0 || dataHandlers.isEmpty()) {
            return false;
        }
        for (BiConsumer<byte[], DataSource> handler : List.copyOf(dataHandlers.values())) {
            handler.accept(bytes, source);
        }
        return true;
    }

    // ---- composition ------------------------------------------------------------------------------------------------

    /** Composes the changed rows into the buffer, which keeps the others. */
    private void compose() {
        if (isDestroyed()) {
            return;
        }
        terminal.compose(buffer, 0, 0);
        requestRender();
        if (isFocused()) {
            Rect rect = layout();
            showCursor(rect.x(), rect.y());
        }
        if (onScreenChange != null) {
            onScreenChange.run();
        }
    }

    /** Composes the whole screen again, as after drawing into {@link #buffer()}. */
    public EmbeddedTerminalRenderable invalidate() {
        if (!isDestroyed()) {
            terminal.invalidate();
            compose();
        }
        return this;
    }

    /** As {@link #invalidate()}, for use after changing {@link #terminal()} directly. */
    public EmbeddedTerminalRenderable refresh() {
        return invalidate();
    }

    /**
     * Whether cells the program leaves at its default background show the terminal's own default background instead of the
     * emulator's opaque color.
     */
    public EmbeddedTerminalRenderable transparentBackground(boolean transparent) {
        if (transparent != transparentBackground && !isDestroyed()) {
            transparentBackground = transparent;
            terminal.setTransparentBackground(transparent);
            compose();
        }
        return this;
    }

    public boolean isTransparentBackground() {
        return transparentBackground;
    }

    /**
     * The default background the program sees, in place of {@link #setDefaultColors}'s; a transparent color, the default,
     * goes back to that one. {@link #transparentBackground(boolean)} keeps it from showing.
     */
    public EmbeddedTerminalRenderable background(Color color) {
        background = Objects.requireNonNull(color, "color");
        return applyDefaultColors();
    }

    public EmbeddedTerminalRenderable background(String color) {
        return background(Color.parse(color));
    }

    /** Makes the palette and default colors a terminal reported the emulator's defaults. {@code null} colors take built-in ones. */
    public EmbeddedTerminalRenderable setDefaultColors(TerminalColors colors) {
        Objects.requireNonNull(colors, "colors");
        return setDefaultColors(colors.palette().toArray(Color[]::new), colors.defaultForeground(),
                colors.defaultBackground());
    }

    /**
     * Sets the emulator's default colors, keeping those the program set itself. {@code null} and missing colors take
     * built-in ones.
     *
     * @param palette at most 256 colors by palette slot, or {@code null}
     */
    public EmbeddedTerminalRenderable setDefaultColors(Color[] palette, Color fg, Color bg) {
        if (palette != null && palette.length > TerminalColors.PALETTE_SIZE) {
            throw new IllegalArgumentException("a terminal palette has at most " + TerminalColors.PALETTE_SIZE
                    + " colors, got " + palette.length);
        }
        defaultPalette = palette == null ? null : palette.clone();
        defaultForeground = fg;
        defaultBackground = bg;
        return applyDefaultColors();
    }

    private EmbeddedTerminalRenderable applyDefaultColors() {
        if (!isDestroyed()) {
            terminal.setDefaultColors(defaultPalette, defaultForeground,
                    background.isTransparent() ? defaultBackground : background);
            compose();
        }
        return this;
    }

    // ---- size, scrolling, and screen ----------------------------------------------------------------------------------

    /** Resizes the emulated screen and the renderable to {@code cols} by {@code rows}. */
    public EmbeddedTerminalRenderable resizeTerminal(int cols, int rows) {
        int c = clampSize(cols);
        int r = clampSize(rows);
        width(c);
        height(r);
        resizeScreen(c, r);
        return this;
    }

    private void resizeScreen(int cols, int rows) {
        if (cols == cols() && rows == rows()) {
            return;
        }
        terminal.resize(cols, rows);
        buffer.resize(cols, rows);
        // The resized buffer is blank.
        terminal.invalidate();
        try {
            flushResponses();
        } finally {
            compose();
        }
        if (onTerminalResize != null && !isDestroyed()) {
            onTerminalResize.accept(cols, rows);
        }
    }

    @Override
    boolean ownsNativeSurface() {
        return true;
    }

    public int cols() {
        return isDestroyed() ? 0 : buffer.width();
    }

    public int rows() {
        return isDestroyed() ? 0 : buffer.height();
    }

    /** Whether the emulated screen follows the renderable's laid-out size. */
    public EmbeddedTerminalRenderable autoResize(boolean autoResize) {
        this.autoResize = autoResize;
        return this;
    }

    public boolean isAutoResize() {
        return autoResize;
    }

    @Override
    protected void handleResize(Cx cx, int width, int height) {
        if (autoResize && width > 0 && height > 0) {
            resizeScreen(clampSize(width), clampSize(height));
        }
    }

    /** Scrolls toward older output. */
    public EmbeddedTerminalRenderable scrollUp(int rows) {
        scrollHistory(-Math.max(0, rows));
        return this;
    }

    /** Scrolls toward the live screen. */
    public EmbeddedTerminalRenderable scrollDown(int rows) {
        scrollHistory(Math.max(0, rows));
        return this;
    }

    public EmbeddedTerminalRenderable scrollToBottom() {
        scrollHistory(Integer.MAX_VALUE);
        return this;
    }

    /** Scrolls the view, down for positive {@code rows}, and returns whether it moved. */
    private boolean scrollHistory(int rows) {
        return scrollHistory(rows, true);
    }

    private boolean scrollHistory(int rows, boolean recompose) {
        if (rows == 0 || isDestroyed()) {
            return false;
        }
        int before = terminal.viewport().offset();
        terminal.scroll(rows);
        // The offset counts rows back from the live screen, so text moves down the pane as it grows.
        int moved = terminal.viewport().offset() - before;
        if (moved == 0) {
            return false;
        }
        anchorShift += moved;
        if (recompose) {
            compose();
        }
        return true;
    }

    /** Where the view sits in the scrollback. */
    public TerminalViewport viewport() {
        return isDestroyed() ? new TerminalViewport(0, 0, 0) : terminal.viewport();
    }

    public TerminalCursor cursor() {
        return isDestroyed() ? NO_CURSOR : terminal.cursor();
    }

    /** The visible screen's text and the cursor. */
    public Screen screen() {
        if (isDestroyed()) {
            return new Screen("", List.of(), 0, 0, NO_CURSOR);
        }
        Capture capture = buffer.capture();
        List<String> lines = new ArrayList<>(capture.height());
        for (int y = 0; y < capture.height(); y++) {
            lines.add(capture.row(y).stripTrailing());
        }
        while (!lines.isEmpty() && lines.getLast().isEmpty()) {
            lines.removeLast();
        }
        return new Screen(String.join("\n", lines), lines, cols(), rows(), terminal.cursor());
    }

    // ---- keyboard, paste, and focus ---------------------------------------------------------------------------------

    /** Encodes a key the way the program asked; empty for a key it gets nothing for, such as most releases. */
    public byte[] encodeKey(KeyEvent key) {
        return isDestroyed() ? NO_BYTES : terminal.encodeKey(terminalKey(key));
    }

    /** Encodes a paste the way the program asked for, such as bracketed paste. */
    public byte[] encodePaste(String text) {
        return encodePaste(text.getBytes(StandardCharsets.UTF_8));
    }

    public byte[] encodePaste(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        return isDestroyed() ? NO_BYTES : terminal.encodePaste(bytes);
    }

    /** Sends the key to the program. Without an {@link #onData} handler, keys pass on to the app. */
    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        return send(encodeKey(key), DataSource.INPUT);
    }

    @Override
    protected boolean handlePaste(Cx cx, String text) {
        return send(encodePaste(text), DataSource.INPUT);
    }

    @Override
    protected void handleFocusChange(Cx cx, boolean focused) {
        if (isDestroyed()) {
            return;
        }
        if (focused) {
            // Painting finds where the pane moved to.
            addHooks(Hooks.RENDER_AFTER);
            Rect rect = layout();
            showCursor(rect.x(), rect.y());
        } else {
            removeHooks(Hooks.RENDER_AFTER);
            hideCursor();
        }
        send(terminal.encodeFocus(focused), DataSource.INPUT);
    }

    @Override
    protected void handleRenderAfter(Painter painter) {
        if (isFocused()) {
            showCursor(painter.originX(), painter.originY());
        }
    }

    /** Puts the terminal's cursor where the emulated one is, with the pane at {@code originX, originY}. */
    private void showCursor(int originX, int originY) {
        TerminalCursor cursor = terminal.cursor();
        int x = originX + (cursor.wideTail() && cursor.x() > 0 ? cursor.x() - 1 : cursor.x());
        int y = originY + cursor.y();
        if (!cursor.hasPosition() || !cursor.visible() || x < 0 || y < 0 || x >= app().width()
                || y >= app().height()) {
            hideCursor();
            return;
        }
        CursorStyle style = switch (cursor.shape()) {
            case OT_EMBEDDED_TERMINAL_CURSOR_BAR -> CursorStyle.LINE;
            case OT_EMBEDDED_TERMINAL_CURSOR_UNDERLINE -> CursorStyle.UNDERLINE;
            default -> CursorStyle.BLOCK;
        };
        ScreenCursor next = new ScreenCursor(x, y, style, cursor.blinking(), cursor.color());
        // Setting the cursor asks for a frame, so an unchanged one must not be set again while painting.
        if (next.equals(shownCursor)) {
            return;
        }
        shownCursor = next;
        app().setCursorPosition(x + 1, y + 1, true);
        app().setCursorStyle(style, cursor.blinking());
        if (cursor.color() != null) {
            app().setCursorColor(cursor.color());
        }
    }

    private void hideCursor() {
        if (shownCursor != null) {
            shownCursor = null;
            if (!app().isClosed()) {
                app().setCursorPosition(0, 0, false);
            }
        }
    }

    private static TerminalKey terminalKey(KeyEvent key) {
        KeyCode code = key.code();
        int mods = modifiers(key.modifiers());
        String text = isText(key.text()) ? key.text() : "";
        if (code == KeyCode.Special.LINE_FEED) {
            // The byte Ctrl+J sends without the Kitty keyboard protocol.
            code = KeyCode.character('j');
            mods |= OT_EMBEDDED_TERMINAL_MOD_CTRL;
            if ((mods & OT_EMBEDDED_TERMINAL_MOD_SHIFT) != 0) {
                text = "J";
            }
        } else if (code == KeyCode.Special.BACK_TAB) {
            code = KeyCode.Special.TAB;
            mods |= OT_EMBEDDED_TERMINAL_MOD_SHIFT;
        }
        int unshifted = 0;
        if (code instanceof KeyCode.Char character) {
            unshifted = character.lowercase();
            if (text.isEmpty() && isText(character.asString())) {
                text = character.asString();
            }
        }
        boolean shifted = (mods & OT_EMBEDDED_TERMINAL_MOD_SHIFT) != 0 && !text.isEmpty() && unshifted != 0
                && !text.equals(Character.toString(unshifted));
        TerminalKey.Action action = switch (key.kind()) {
            case PRESS -> TerminalKey.Action.PRESS;
            case REPEAT -> TerminalKey.Action.REPEAT;
            case RELEASE -> TerminalKey.Action.RELEASE;
        };
        return new TerminalKey(action, physicalKey(code), mods, shifted ? OT_EMBEDDED_TERMINAL_MOD_SHIFT : 0, text,
                unshifted, false);
    }

    private static boolean isText(String text) {
        return !text.isEmpty() && text.codePoints().noneMatch(Character::isISOControl);
    }

    private static int modifiers(Modifiers held) {
        int mods = 0;
        if (held.hasShift()) {
            mods |= OT_EMBEDDED_TERMINAL_MOD_SHIFT;
        }
        if (held.hasCtrl()) {
            mods |= OT_EMBEDDED_TERMINAL_MOD_CTRL;
        }
        if (held.hasAlt() || held.hasMeta()) {
            mods |= OT_EMBEDDED_TERMINAL_MOD_ALT;
        }
        if (held.hasSuper()) {
            mods |= OT_EMBEDDED_TERMINAL_MOD_SUPER;
        }
        if (held.contains(Modifiers.CAPS_LOCK)) {
            mods |= OT_EMBEDDED_TERMINAL_MOD_CAPS_LOCK;
        }
        if (held.contains(Modifiers.NUM_LOCK)) {
            mods |= OT_EMBEDDED_TERMINAL_MOD_NUM_LOCK;
        }
        return mods;
    }

    /** The key's W3C code, or empty when unknown. */
    private static String physicalKey(KeyCode code) {
        return switch (code) {
            case KeyCode.Char character -> {
                int c = character.lowercase();
                if (c >= 'a' && c <= 'z') {
                    yield "Key" + (char) (c - 'a' + 'A');
                }
                if (c >= '0' && c <= '9') {
                    yield "Digit" + (char) c;
                }
                yield c == ' ' ? "Space" : "";
            }
            case KeyCode.Function function -> "F" + function.number();
            case KeyCode.Other ignored -> "";
            case KeyCode.Special special -> switch (special) {
                case ENTER -> "Enter";
                case ESCAPE -> "Escape";
                case TAB, BACK_TAB -> "Tab";
                case BACKSPACE -> "Backspace";
                case INSERT -> "Insert";
                case DELETE -> "Delete";
                case LEFT -> "ArrowLeft";
                case RIGHT -> "ArrowRight";
                case UP -> "ArrowUp";
                case DOWN -> "ArrowDown";
                case PAGE_UP -> "PageUp";
                case PAGE_DOWN -> "PageDown";
                case HOME -> "Home";
                case END -> "End";
                case CAPS_LOCK -> "CapsLock";
                case SCROLL_LOCK -> "ScrollLock";
                case NUM_LOCK -> "NumLock";
                case PRINT_SCREEN -> "PrintScreen";
                case PAUSE -> "Pause";
                case MENU -> "ContextMenu";
                case KEYPAD_BEGIN -> "NumpadBegin";
                case LEFT_SHIFT -> "ShiftLeft";
                case LEFT_CONTROL -> "ControlLeft";
                case LEFT_ALT -> "AltLeft";
                case LEFT_SUPER -> "MetaLeft";
                case RIGHT_SHIFT -> "ShiftRight";
                case RIGHT_CONTROL -> "ControlRight";
                case RIGHT_ALT -> "AltRight";
                case RIGHT_SUPER -> "MetaRight";
                default -> "";
            };
        };
    }

    // ---- mouse ------------------------------------------------------------------------------------------------------

    /** Sends the event to the program if it tracks the mouse; else the wheel scrolls the history. */
    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (isDestroyed()) {
            return false;
        }
        MouseEventKind kind = event.kind();
        if (kind == MouseEventKind.DRAG_END || kind == MouseEventKind.DROP) {
            return false;
        }
        int button = mouseButton(event);
        if (kind == MouseEventKind.DOWN && button == OT_EMBEDDED_TERMINAL_BUTTON_LEFT) {
            focus();
            if (isDestroyed()) {
                return false;
            }
        }
        if (button == OT_EMBEDDED_TERMINAL_BUTTON_UNKNOWN) {
            return false;
        }
        TerminalMouse.Action action = switch (kind) {
            case UP -> TerminalMouse.Action.RELEASE;
            case MOVE, DRAG -> TerminalMouse.Action.MOTION;
            default -> TerminalMouse.Action.PRESS;
        };
        Rect rect = layout();
        byte[] output = terminal.encodeMouse(new TerminalMouse(action, button, modifiers(event.modifiers()),
                kind == MouseEventKind.DOWN || kind == MouseEventKind.DRAG, event.x() - rect.x(),
                event.y() - rect.y()));
        if (output.length > 0) {
            cx.preventDefault();
            cx.app().clearSelection();
            send(output, DataSource.INPUT);
            return true;
        }
        // At an end of the history the wheel passes on to an outer scroll box.
        return scrollHistory(event.scrollDeltaY() * ScrollBoxRenderable.WHEEL_ROWS);
    }

    private static int mouseButton(MouseEvent event) {
        return switch (event.kind()) {
            case SCROLL_UP -> OT_EMBEDDED_TERMINAL_BUTTON_FOUR;
            case SCROLL_DOWN -> OT_EMBEDDED_TERMINAL_BUTTON_FIVE;
            case SCROLL_LEFT -> OT_EMBEDDED_TERMINAL_BUTTON_SIX;
            case SCROLL_RIGHT -> OT_EMBEDDED_TERMINAL_BUTTON_SEVEN;
            case MOVE -> OT_EMBEDDED_TERMINAL_BUTTON_NONE;
            default -> switch (event.button()) {
                case LEFT -> OT_EMBEDDED_TERMINAL_BUTTON_LEFT;
                case MIDDLE -> OT_EMBEDDED_TERMINAL_BUTTON_MIDDLE;
                case RIGHT -> OT_EMBEDDED_TERMINAL_BUTTON_RIGHT;
                case BACK, FORWARD, NONE -> OT_EMBEDDED_TERMINAL_BUTTON_UNKNOWN;
            };
        };
    }

    // ---- selection --------------------------------------------------------------------------------------------------

    /** Whether dragging selects text; on by default. Turning it off clears the selection. */
    public EmbeddedTerminalRenderable selectable(boolean selectable) {
        this.selectable = selectable;
        if (!selectable) {
            dispatchClearSelection();
        }
        return this;
    }

    @Override
    public boolean isSelectable() {
        return selectable;
    }

    public boolean hasSelection() {
        return selection;
    }

    /** The selected text, the scrollback's included; empty without a selection. */
    @Override
    public String selectedText() {
        return selection && !isDestroyed() ? terminal.selectedText() : "";
    }

    @Override
    public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend, SelectionUnit unit) {
        if (isDestroyed()) {
            return;
        }
        Rect rect = layout();
        this.anchorX = anchorX - rect.x();
        this.anchorY = anchorY - rect.y();
        this.focusX = focusX - rect.x();
        this.focusY = focusY - rect.y();
        selectionUnit = unit;
        // Only a selection that starts here scrolls the history, and its anchor stays on the text it was pressed on.
        anchored = this.anchorX >= 0 && this.anchorX < rect.intWidth() && this.anchorY >= 0
                && this.anchorY < visibleRows();
        if (!extend) {
            anchorShift = 0;
            anchorSpan = null;
        }
        // A press alone selects no cell, but coming back to the anchor after dragging does.
        if (!selection && unit == SelectionUnit.CELL && anchorX == focusX && anchorY == focusY) {
            return;
        }
        applySelection();
        if (isDestroyed()) {
            return;
        }
        int outside = this.focusY < 0 ? -1 : this.focusY >= visibleRows() ? 1 : 0;
        setAutoScroll(anchored && app().isSelecting() ? outside : 0);
    }

    private int visibleRows() {
        return Math.clamp(height(), 1, rows());
    }

    /** Selects from the anchor to the focus, moving points outside the pane to its nearest end. */
    private void applySelection() {
        int lastRow = visibleRows() - 1;
        int startY = Math.clamp(anchorY, 0, lastRow);
        if (anchorSpan == null || !anchored) {
            anchorSpan = anchorY < 0 ? new Span(0, 0) : anchorY > lastRow ? new Span(cols() - 1, cols() - 1)
                    : span(anchorX, startY);
        }
        if (anchored) {
            startY += anchorShift;
        }
        int endY = Math.clamp(focusY, 0, lastRow);
        Span focus = focusY < 0 ? new Span(0, 0) : focusY > lastRow ? new Span(cols() - 1, cols() - 1)
                : span(focusX, endY);
        boolean forward = startY < endY || (startY == endY && anchorSpan.start() <= focus.start());
        terminal.setSelection(forward ? anchorSpan.start() : anchorSpan.end(), startY,
                forward ? focus.end() : focus.start(), endY);
        selection = true;
        compose();
    }

    /** What the selection's unit covers around a cell of the visible screen. */
    private Span span(int x, int y) {
        int column = Math.clamp(x, 0, cols() - 1);
        return switch (selectionUnit) {
            case CELL -> new Span(column, column);
            case LINE -> new Span(0, cols() - 1);
            case WORD -> {
                Capture capture = buffer.capture();
                int start = column;
                int end = column;
                if (isWordCell(capture, column, y)) {
                    while (start > 0 && isWordCell(capture, start - 1, y)) {
                        start--;
                    }
                    while (end < cols() - 1 && isWordCell(capture, end + 1, y)) {
                        end++;
                    }
                }
                yield new Span(start, end);
            }
        };
    }

    /** Whether the cell is part of a word: not blank. The second cell of a wide character has an empty symbol. */
    private static boolean isWordCell(Capture capture, int x, int y) {
        Cell cell = capture.cell(x, y);
        return cell != null && (cell.symbol().isEmpty() || !cell.symbol().isBlank());
    }

    @Override
    public void dispatchClearSelection() {
        setAutoScroll(0);
        anchorSpan = null;
        anchorShift = 0;
        if (selection && !isDestroyed()) {
            selection = false;
            terminal.clearSelection();
            compose();
        }
    }

    private void setAutoScroll(int direction) {
        if (direction == autoScroll) {
            return;
        }
        autoScrollRows = 0;
        if (direction == 0) {
            autoScroll = 0;
            Runnable stop = stopAutoScroll;
            stopAutoScroll = null;
            if (stop != null) {
                stop.run();
            }
        } else {
            if (stopAutoScroll == null) {
                stopAutoScroll = app().onAnimationTick(AUTO_SCROLL_FPS,
                        (cx, deltaMs, ticks, timeMs) -> autoScroll(deltaMs));
            }
            autoScroll = direction;
        }
    }

    private void autoScroll(double deltaMs) {
        if (!app().isSelecting() || !selection) {
            setAutoScroll(0);
            return;
        }
        autoScrollRows += autoScroll * AUTO_SCROLL_SPEED * deltaMs / 1000;
        int rows = (int) autoScrollRows;
        if (rows == 0) {
            return;
        }
        autoScrollRows -= rows;
        if (!scrollHistory(rows, false)) {
            setAutoScroll(0);
        } else if (!isDestroyed() && selection) {
            applySelection();
        } else if (!isDestroyed()) {
            compose();
        }
    }

    @Override
    protected void onDestroy() {
        setAutoScroll(0);
        hideCursor();
        selection = false;
        dataHandlers.clear();
        onTerminalResize = null;
        onScreenChange = null;
        try {
            if (!node().isClosed()) {
                node().setSurface(null);
            }
        } finally {
            try {
                buffer.close();
            } finally {
                terminal.close();
            }
        }
    }
}
