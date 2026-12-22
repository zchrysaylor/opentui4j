package io.github.zchrysaylor.opentui4j.console;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Painter;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.text.BreakIterator;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A log panel over an app's screen, a port of OpenTUI Core's {@code TerminalConsole}. An app owns the terminal, so output
 * printed there would tear the screen; log here instead, and open the panel with {@link #toggle()}.
 *
 * <pre>{@code
 * TerminalConsole console = TerminalConsole.of(app);
 * console.info("connected");
 * app.onKey((cx, key) -> {
 *     if (key.matches("f12")) console.toggle();
 * });
 * }</pre>
 *
 * <p>It keeps entries while hidden. Lines the app captures from process stderr
 * ({@link io.github.zchrysaylor.opentui4j.app.AppOptions#captureStderr()}) are added as errors.
 *
 * <p>While the panel shows, the keys of {@link #keyBindings()} control it before the focused renderable sees them; other
 * keys work as usual. The logging methods may be called from any thread; use the rest on the UI thread.
 */
public final class TerminalConsole implements AutoCloseable {
    private static final int Z_INDEX = 10_000;
    private static final int INDENT = 2;
    private static final int SIZE_STEP = 5;
    /** The smallest size the resize keys give, as in Core. */
    private static final int KEY_MIN_SIZE = 10;
    private static final int WHEEL_LINES = 1;
    private static final String COPY_LABEL = "[Copy]";
    private static final Color COPY_COLOR = Color.rgb(0, 160, 255);
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT).withZone(ZoneId.systemDefault());

    /** An entry's severity, which decides its color. */
    public enum LogLevel { LOG, INFO, WARN, ERROR, DEBUG }

    /** What a key can do while the console shows. */
    public enum Action {
        SCROLL_UP, SCROLL_DOWN, PAGE_UP, PAGE_DOWN, SCROLL_TO_TOP, SCROLL_TO_BOTTOM,
        SIZE_INCREASE, SIZE_DECREASE, POSITION_PREVIOUS, POSITION_NEXT,
        COPY_LOGS, CLEAR, CLOSE
    }

    /**
     * One logged message.
     *
     * @param source the calling file and line, or {@code null} unless logged in {@link #debugMode(boolean) debug mode}
     */
    public record LogEntry(Instant time, LogLevel level, String message, String source) {}

    /** The default keys: Core's, plus paging, clearing, and closing. */
    public static final List<KeyBinding<Action>> DEFAULT_KEY_BINDINGS = List.of(
            KeyBinding.of("up", Action.SCROLL_UP),
            KeyBinding.of("down", Action.SCROLL_DOWN),
            KeyBinding.of("pageup", Action.PAGE_UP),
            KeyBinding.of("pagedown", Action.PAGE_DOWN),
            KeyBinding.of("shift+up", Action.SCROLL_TO_TOP),
            KeyBinding.of("shift+down", Action.SCROLL_TO_BOTTOM),
            KeyBinding.of("+", Action.SIZE_INCREASE),
            KeyBinding.of("shift+=", Action.SIZE_INCREASE),
            KeyBinding.of("-", Action.SIZE_DECREASE),
            KeyBinding.of("ctrl+p", Action.POSITION_PREVIOUS),
            KeyBinding.of("ctrl+o", Action.POSITION_NEXT),
            KeyBinding.of("ctrl+shift+c", Action.COPY_LOGS),
            KeyBinding.of("ctrl+l", Action.CLEAR),
            KeyBinding.of("escape", Action.CLOSE));

    /** A wrapped row of an entry. */
    private record Line(String text, LogLevel level) {}

    private final App app;
    private final CustomRenderable overlay;
    private final HandlerId stderrHandler;
    private final HandlerId resizeHandler;
    private final ArrayDeque<LogEntry> entries = new ArrayDeque<>();
    /** How many lines each entry takes, oldest first, for the entries in {@link #lines}. */
    private final ArrayDeque<Integer> lineCounts = new ArrayDeque<>();
    private final List<Line> lines = new ArrayList<>();
    /** The columns {@link #lines} are wrapped for, or -1 when they need wrapping again. */
    private int wrappedWidth = -1;
    private ConsoleOptions options;
    private volatile boolean debugMode;
    private KeyBinding.Table<Action> keyBindings = KeyBinding.Table.merge(DEFAULT_KEY_BINDINGS, List.of());
    private HandlerId keyHandler;
    /** The first line shown. */
    private int scrollTop;
    /** New entries keep the last line in view. */
    private boolean following = true;
    private boolean closed;

    private TerminalConsole(App app, ConsoleOptions options) {
        this.app = app;
        this.options = options;
        this.debugMode = options.startInDebugMode();
        this.overlay = new CustomRenderable(app, this::paint).absolute().zIndex(Z_INDEX).visible(false)
                .onMouse(this::mouse);
        app.root().add(overlay);
        this.stderrHandler = app.onStderr((cx, line) -> append(new LogEntry(Instant.now(), LogLevel.ERROR, line, null)));
        this.resizeHandler = app.onResize((cx, width, height) -> relayout());
        relayout();
    }

    /** The app's console, created hidden with {@link ConsoleOptions#DEFAULT} on first use. */
    public static TerminalConsole of(App app) {
        return of(app, ConsoleOptions.DEFAULT);
    }

    /** The app's console, created hidden with {@code options} on first use. A console that exists keeps its options. */
    public static TerminalConsole of(App app, ConsoleOptions options) {
        Objects.requireNonNull(options, "options");
        return app.attachment(TerminalConsole.class, owner -> new TerminalConsole(owner, options));
    }

    // ---- logging -----------------------------------------------------------------------------------------------------

    public void log(String message) {
        log(LogLevel.LOG, message);
    }

    public void info(String message) {
        log(LogLevel.INFO, message);
    }

    public void warn(String message) {
        log(LogLevel.WARN, message);
    }

    public void error(String message) {
        log(LogLevel.ERROR, message);
    }

    public void debug(String message) {
        log(LogLevel.DEBUG, message);
    }

    /** Adds an entry. From another thread, it is added when the app next runs posted work. */
    public void log(LogLevel level, String message) {
        LogEntry entry = new LogEntry(Instant.now(), Objects.requireNonNull(level, "level"), String.valueOf(message),
                debugMode ? callerSource() : null);
        if (Thread.currentThread() == app.context().ownerThread()) {
            append(entry);
        } else {
            app.proxy().post(() -> append(entry));
        }
    }

    private static String callerSource() {
        return StackWalker.getInstance().walk(frames -> frames
                .filter(frame -> !frame.getClassName().equals(TerminalConsole.class.getName()))
                .findFirst()
                .map(frame -> frame.getFileName() + ":" + frame.getLineNumber())
                .orElse(null));
    }

    private void append(LogEntry entry) {
        if (closed) {
            return;
        }
        entries.addLast(entry);
        // Hidden, the lines may stay behind; they are wrapped again when needed.
        boolean wrapped = isVisible() && wrappedWidth == bounds().intWidth();
        if (wrapped) {
            addLines(entry);
        } else {
            wrappedWidth = -1;
        }
        while (entries.size() > options.maxStoredLogs()) {
            entries.removeFirst();
            if (wrapped) {
                int removed = lineCounts.removeFirst();
                lines.subList(0, removed).clear();
                scrollTop = Math.max(0, scrollTop - removed);
            }
        }
        changed();
    }

    /** The kept entries, oldest first. */
    public List<LogEntry> entries() {
        return List.copyOf(entries);
    }

    /** Forgets every entry. */
    public void clear() {
        entries.clear();
        wrappedWidth = -1;
        scrollTop = 0;
        following = true;
        changed();
    }

    /**
     * Copies every entry to the clipboard as text, a line each, through {@link App#copyToClipboard(String)}. Returns
     * whether there was anything to copy and a way to.
     */
    public boolean copyLogs() {
        return app.copyToClipboard(entries.stream().map(this::format).collect(Collectors.joining("\n")));
    }

    private String format(LogEntry entry) {
        String source = debugMode ? " [" + Objects.requireNonNullElse(entry.source(), "unknown") + "]" : "";
        return "[" + TIME.format(entry.time()) + "] [" + entry.level() + "]" + source + " " + printable(entry.message());
    }

    /** The text with control characters other than line breaks and tabs written out, so they cannot reach the terminal. */
    private static String printable(String text) {
        String message = text.replace("\r\n", "\n");
        StringBuilder out = new StringBuilder(message.length());
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (Character.isISOControl(c) && c != '\n' && c != '\t') {
                out.append(String.format("\\x%02x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    // ---- visibility and layout ---------------------------------------------------------------------------------------

    /** Shows the console, scrolled to the end. */
    public void show() {
        ensureOpen();
        if (overlay.parent() == null) {
            // The app cleared its root.
            app.root().add(overlay);
        }
        if (isVisible()) {
            return;
        }
        keyHandler = app.keyInput().onKeyPress(this::key);
        overlay.visible(true);
        scrollToBottom();
    }

    public void hide() {
        if (!isVisible()) {
            return;
        }
        overlay.visible(false);
        app.keyInput().removeHandler(keyHandler);
        keyHandler = null;
    }

    /** Shows the console if hidden, else hides it. */
    public void toggle() {
        if (isVisible()) {
            hide();
        } else {
            show();
        }
    }

    public boolean isVisible() {
        return keyHandler != null;
    }

    public ConsolePosition position() {
        return options.position();
    }

    /** Moves the console to another screen edge. */
    public void position(ConsolePosition position) {
        options = options.withPosition(position);
        relayout();
    }

    public int sizePercent() {
        return options.sizePercent();
    }

    /** Sets the console's share of the screen, limited to 1 to 100 percent. */
    public void sizePercent(int percent) {
        options = options.withSizePercent(Math.clamp(percent, 1, 100));
        relayout();
    }

    /** The options in effect, with later position and size changes. */
    public ConsoleOptions options() {
        return options;
    }

    /** The screen cells the console covers when shown. */
    public Rect bounds() {
        int width = app.width();
        int height = app.height();
        double share = options.sizePercent() / 100.0;
        if (options.position().isVertical()) {
            int columns = Math.max(1, (int) (width * share));
            return screenRect(options.position() == ConsolePosition.LEFT ? 0 : width - columns, 0, columns, height);
        }
        int rows = Math.max(1, (int) (height * share));
        return screenRect(0, options.position() == ConsolePosition.TOP ? 0 : height - rows, width, rows);
    }

    private Rect screenRect(int x, int y, int width, int height) {
        return new Rect(x, y, app.width() - x - width, app.height() - y - height, width, height, x, y);
    }

    private void relayout() {
        if (closed || overlay.isDestroyed()) {
            return;
        }
        Rect bounds = bounds();
        overlay.left(bounds.x()).top(bounds.y()).size(bounds.width(), bounds.height());
        changed();
    }

    /** Whether entries note and show where they were logged. */
    public boolean isDebugMode() {
        return debugMode;
    }

    /** Notes the caller's file and line on new entries, and shows it on all. */
    public void debugMode(boolean enabled) {
        debugMode = enabled;
        wrappedWidth = -1;
        changed();
    }

    // ---- scrolling ---------------------------------------------------------------------------------------------------

    /** Scrolls toward older entries. New entries then no longer scroll the console. */
    public void scrollUp(int count) {
        scrollBy(-Math.max(0, count));
    }

    /** Scrolls toward newer entries; at the end, the console follows new entries again. */
    public void scrollDown(int count) {
        scrollBy(Math.max(0, count));
    }

    public void scrollToTop() {
        scrollTo(0);
    }

    public void scrollToBottom() {
        scrollTo(Integer.MAX_VALUE);
    }

    private void scrollBy(int count) {
        wrapLines();
        // Entries added since the last frame have not moved scrollTop yet.
        int from = following ? Math.max(0, lines.size() - logRows()) : scrollTop;
        scrollTo(from + count);
    }

    private void scrollTo(int line) {
        wrapLines();
        int end = Math.max(0, lines.size() - logRows());
        scrollTop = Math.clamp(line, 0, end);
        following = scrollTop == end;
        overlay.redraw();
    }

    private int logRows() {
        return Math.max(1, bounds().intHeight() - 1);
    }

    private void changed() {
        if (isVisible() && !overlay.isDestroyed()) {
            overlay.redraw();
        }
    }

    // ---- input -------------------------------------------------------------------------------------------------------

    /** The keys that control the console while it shows. */
    public KeyBinding.Table<Action> keyBindings() {
        return keyBindings;
    }

    /** Replaces the keys. */
    public void keyBindings(KeyBinding.Table<Action> bindings) {
        this.keyBindings = Objects.requireNonNull(bindings, "bindings");
    }

    /** Changes or {@linkplain KeyBinding#unbind(String) unbinds} some of {@link #DEFAULT_KEY_BINDINGS}. */
    public void keyBindings(List<KeyBinding<Action>> overrides) {
        keyBindings(KeyBinding.Table.merge(DEFAULT_KEY_BINDINGS, overrides));
    }

    private void key(Cx cx, KeyEvent key) {
        Optional<Action> action = keyBindings.match(key);
        if (action.isPresent()) {
            run(action.get());
            cx.stopPropagation();
        }
    }

    private void run(Action action) {
        switch (action) {
            case SCROLL_UP -> scrollUp(1);
            case SCROLL_DOWN -> scrollDown(1);
            case PAGE_UP -> scrollUp(logRows());
            case PAGE_DOWN -> scrollDown(logRows());
            case SCROLL_TO_TOP -> scrollToTop();
            case SCROLL_TO_BOTTOM -> scrollToBottom();
            case SIZE_INCREASE -> sizePercent(sizePercent() + SIZE_STEP);
            case SIZE_DECREASE -> sizePercent(Math.max(KEY_MIN_SIZE, sizePercent() - SIZE_STEP));
            case POSITION_PREVIOUS -> position(position().previous());
            case POSITION_NEXT -> position(position().next());
            case COPY_LOGS -> copyLogs();
            case CLEAR -> clear();
            case CLOSE -> hide();
        }
    }

    private void mouse(Cx cx, MouseEvent event) {
        if (event.kind() == MouseEventKind.SCROLL_UP) {
            scrollUp(WHEEL_LINES);
        } else if (event.kind() == MouseEventKind.SCROLL_DOWN) {
            scrollDown(WHEEL_LINES);
        } else if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT) {
            Rect bounds = bounds();
            int x = event.x() - bounds.x();
            int button = copyButtonX(bounds.intWidth());
            if (event.y() == bounds.y() && button >= 0 && x >= button && x < button + COPY_LABEL.length()) {
                copyLogs();
            }
        }
        // What is under the console must not react.
        cx.preventDefault();
        cx.stopPropagation();
    }

    /** The column of the copy button within the console, or negative when it does not fit. */
    private static int copyButtonX(int width) {
        return width - COPY_LABEL.length() - 1;
    }

    // ---- painting ----------------------------------------------------------------------------------------------------

    private void paint(Painter painter) {
        wrapLines();
        int width = painter.width();
        int rows = Math.max(1, painter.height() - 1);
        int end = Math.max(0, lines.size() - rows);
        scrollTop = following ? end : Math.min(scrollTop, end);
        following = scrollTop == end;

        painter.fillRect(0, 0, width, 1, options.titleBarColor());
        painter.fillRect(0, 1, width, painter.height() - 1, options.backgroundColor());
        int titleX = Math.max(0, (width - painter.textWidth(options.title())) / 2);
        painter.drawText(options.title(), titleX, 0, options.titleBarTextColor());
        int copyX = copyButtonX(width);
        if (copyX >= 0) {
            painter.drawText(COPY_LABEL, copyX, 0, COPY_COLOR);
        }
        for (int row = 0; row < rows && scrollTop + row < lines.size(); row++) {
            Line line = lines.get(scrollTop + row);
            painter.drawText(line.text(), 1, row + 1, color(line.level()));
        }
    }

    private Color color(LogLevel level) {
        return switch (level) {
            case LOG -> options.colorDefault();
            case INFO -> options.colorInfo();
            case WARN -> options.colorWarn();
            case ERROR -> options.colorError();
            case DEBUG -> options.colorDebug();
        };
    }

    // ---- wrapping ----------------------------------------------------------------------------------------------------

    private void wrapLines() {
        int width = bounds().intWidth();
        if (width == wrappedWidth) {
            return;
        }
        lines.clear();
        lineCounts.clear();
        wrappedWidth = width;
        for (LogEntry entry : entries) {
            addLines(entry);
        }
    }

    /** Wraps an entry's lines, indenting all but the first row. */
    private void addLines(LogEntry entry) {
        int before = lines.size();
        // The first column stays empty. Narrow consoles still take a cell per row.
        int first = Math.max(1, wrappedWidth - 1);
        int rest = Math.max(1, wrappedWidth - 1 - INDENT);
        WidthMethod method = app.widthMethod();
        for (String text : format(entry).replace("\t", "  ").split("\n", -1)) {
            boolean firstRow = lines.size() == before;
            addWrapped(text, entry.level(), firstRow ? first : rest, rest, method, before);
        }
        lineCounts.addLast(lines.size() - before);
    }

    private void addWrapped(String text, LogLevel level, int first, int rest, WidthMethod method, int entryStart) {
        BreakIterator graphemes = BreakIterator.getCharacterInstance(Locale.ROOT);
        graphemes.setText(text);
        StringBuilder row = new StringBuilder();
        int budget = first;
        int columns = 0;
        int start = graphemes.first();
        for (int end = graphemes.next(); end != BreakIterator.DONE; start = end, end = graphemes.next()) {
            String grapheme = text.substring(start, end);
            int cells = grapheme.length() == 1 && grapheme.charAt(0) < 0x80
                    ? 1
                    : app.context().textWidth(grapheme, method);
            if (columns + cells > budget && !row.isEmpty()) {
                addLine(row, level, entryStart);
                budget = rest;
                columns = 0;
            }
            row.append(grapheme);
            columns += cells;
        }
        // Empty text still takes a row, so blank lines show.
        addLine(row, level, entryStart);
    }

    private void addLine(StringBuilder row, LogLevel level, int entryStart) {
        lines.add(new Line((lines.size() == entryStart ? "" : " ".repeat(INDENT)) + row, level));
        row.setLength(0);
    }

    // ---- closing -----------------------------------------------------------------------------------------------------

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("the console is closed");
        }
    }

    /** Removes the console from the app; {@link #of(App)} then makes a new one. The app closes its console itself. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        hide();
        closed = true;
        app.removeHandler(stderrHandler);
        app.removeHandler(resizeHandler);
        overlay.destroy();
        app.removeAttachment(TerminalConsole.class);
    }
}
