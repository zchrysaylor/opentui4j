package io.github.zchrysaylor.opentui4j.testing;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import java.time.Duration;
import java.util.Objects;

/**
 * A headless harness for renderable tests, built on {@link App#headless(int, int, AppOptions)}: the same engine as a
 * terminal app, with synthetic input, a manual clock, and captured frames.
 *
 * <p>Mouse and key input paint a frame first when the app wants one, so hit tests and key handlers see the current layout.
 */
public final class TestApp implements AutoCloseable {
    private final App app;

    private TestApp(App app) {
        this.app = app;
    }

    public static TestApp create(int width, int height) {
        return create(width, height, AppOptions.DEFAULT);
    }

    public static TestApp create(int width, int height, AppOptions options) {
        return new TestApp(App.headless(width, height, options));
    }

    public App app() {
        return app;
    }

    public BoxRenderable root() {
        return app.root();
    }

    /** Paints and presents a frame and returns its cells. */
    public Capture render() {
        return app.renderCapture();
    }

    /** Renders and returns the screen as text, one line per row. */
    public String screenText() {
        return render().text();
    }

    /** Renders and returns one row of the screen. */
    public String row(int y) {
        return render().row(y);
    }

    /**
     * Renders and returns the screen as styled spans: each row's adjacent cells with equal colors and attributes. The
     * trailing cells of wide characters count toward a span's width but add no text.
     */
    public CapturedFrame captureSpans() {
        return CapturedFrame.of(render(), app.session().cursorState());
    }

    /** The most recent text copied to the clipboard in this headless app, or {@code null}. */
    public String lastCopiedText() {
        return app.lastCopiedText();
    }

    /** The text currently selected by mouse drag across selectable renderables, or {@code null}. */
    public String selectedText() {
        return app.selectedText();
    }

    private void ensureFrame() {
        if (app.needsRender() || app.lastCapture() == null) {
            render();
        }
    }

    // ---- keys ----------------------------------------------------------------------------------------------------

    public void sendKey(KeyEvent key) {
        ensureFrame();
        app.dispatch(new Event.Key(Objects.requireNonNull(key, "key")));
    }

    /** Presses the key a shortcut names, such as {@code "ctrl+c"}, {@code "tab"}, or {@code "shift+tab"}. */
    public void pressKey(String shortcut) {
        // The parsed shortcut is normalized, so "shift+tab" already gives BACK_TAB.
        sendKey(KeyEvent.fromShortcut(shortcut));
    }

    /** Types text, one key per character; {@code '\n'} is Enter, {@code '\t'} is Tab, {@code '\b'} is Backspace, {@code '\u001b'} is Escape. */
    public void type(String text) {
        int[] codePoints = text.codePoints().toArray();
        for (int i = 0; i < codePoints.length; i++) {
            int codePoint = codePoints[i];
            if (codePoint == '\r' && i + 1 < codePoints.length && codePoints[i + 1] == '\n') {
                i++;
                sendKey(KeyEvent.press(KeyCode.Special.ENTER));
                continue;
            }
            switch (codePoint) {
                case '\n', '\r' -> sendKey(KeyEvent.press(KeyCode.Special.ENTER));
                case '\t' -> sendKey(KeyEvent.press(KeyCode.Special.TAB));
                case '\b' -> sendKey(KeyEvent.press(KeyCode.Special.BACKSPACE));
                case '\u001b' -> sendKey(KeyEvent.press(KeyCode.Special.ESCAPE));
                default -> {
                    boolean upper = Character.isUpperCase(codePoint);
                    sendKey(KeyEvent.character(codePoint, upper ? Modifiers.SHIFT : Modifiers.NONE));
                }
            }
        }
    }

    // ---- mouse ---------------------------------------------------------------------------------------------------

    public void sendMouse(MouseEvent event) {
        ensureFrame();
        app.dispatch(new Event.Mouse(Objects.requireNonNull(event, "event")));
    }

    /** A single left press and release at a cell (resets multi-click streak so consecutive clicks stay single clicks). */
    public void click(int x, int y) {
        click(x, y, Modifiers.NONE);
    }

    /** A single left press and release at a cell with {@code modifiers}. */
    public void click(int x, int y, Modifiers modifiers) {
        click(x, y, MouseButton.LEFT, modifiers);
    }

    /** A single press and release of {@code button} at a cell. */
    public void click(int x, int y, MouseButton button) {
        click(x, y, button, Modifiers.NONE);
    }

    /** A single press and release of {@code button} at a cell with {@code modifiers}. */
    public void click(int x, int y, MouseButton button, Modifiers modifiers) {
        app.resetClickStreak();
        mouseDown(x, y, button, modifiers);
        mouseUp(x, y, button, modifiers);
    }

    /** Two consecutive left clicks at a cell within the double-click window. */
    public void doubleClick(int x, int y) {
        app.resetClickStreak();
        mouseDown(x, y);
        mouseUp(x, y);
        mouseDown(x, y);
        mouseUp(x, y);
    }

    /** Three consecutive left clicks at a cell within the triple-click window. */
    public void tripleClick(int x, int y) {
        app.resetClickStreak();
        for (int i = 0; i < 3; i++) {
            mouseDown(x, y);
            mouseUp(x, y);
        }
    }

    /** Presses at {@code (fromX, fromY)}, drags to {@code (toX, toY)}, and releases there. */
    public void drag(int fromX, int fromY, int toX, int toY) {
        drag(fromX, fromY, toX, toY, MouseButton.LEFT);
    }

    /** Presses {@code button} at {@code (fromX, fromY)}, drags to {@code (toX, toY)}, and releases there. */
    public void drag(int fromX, int fromY, int toX, int toY, MouseButton button) {
        app.resetClickStreak();
        mouseDown(fromX, fromY, button, Modifiers.NONE);
        mouseDrag(toX, toY, button);
        mouseUp(toX, toY, button, Modifiers.NONE);
    }

    public void mouseDown(int x, int y) {
        mouseDown(x, y, Modifiers.NONE);
    }

    public void mouseDown(int x, int y, Modifiers modifiers) {
        mouseDown(x, y, MouseButton.LEFT, modifiers);
    }

    public void mouseDown(int x, int y, MouseButton button, Modifiers modifiers) {
        sendMouse(new MouseEvent(MouseEventKind.DOWN, button, x, y, modifiers));
    }

    public void mouseUp(int x, int y) {
        mouseUp(x, y, Modifiers.NONE);
    }

    public void mouseUp(int x, int y, Modifiers modifiers) {
        mouseUp(x, y, MouseButton.LEFT, modifiers);
    }

    public void mouseUp(int x, int y, MouseButton button, Modifiers modifiers) {
        sendMouse(new MouseEvent(MouseEventKind.UP, button, x, y, modifiers));
    }

    public void mouseMove(int x, int y) {
        sendMouse(new MouseEvent(MouseEventKind.MOVE, MouseButton.NONE, x, y));
    }

    public void mouseDrag(int x, int y) {
        mouseDrag(x, y, MouseButton.LEFT);
    }

    public void mouseDrag(int x, int y, MouseButton button) {
        sendMouse(new MouseEvent(MouseEventKind.DRAG, button, x, y));
    }

    /** Scrolls the wheel vertically {@code |deltaY|} steps, down for positive values. */
    public void scroll(int x, int y, int deltaY) {
        scroll(x, y, deltaY, Modifiers.NONE);
    }

    /** Scrolls the wheel vertically {@code |deltaY|} steps with {@code modifiers}. */
    public void scroll(int x, int y, int deltaY, Modifiers modifiers) {
        MouseEventKind kind = deltaY < 0 ? MouseEventKind.SCROLL_UP : MouseEventKind.SCROLL_DOWN;
        for (int step = 0; step < Math.abs(deltaY); step++) {
            sendMouse(new MouseEvent(kind, MouseButton.NONE, x, y, modifiers));
        }
    }

    /** Scrolls the wheel horizontally {@code |deltaX|} steps, right for positive values. */
    public void scrollHorizontal(int x, int y, int deltaX) {
        scrollHorizontal(x, y, deltaX, Modifiers.NONE);
    }

    /** Scrolls the wheel horizontally {@code |deltaX|} steps with {@code modifiers}. */
    public void scrollHorizontal(int x, int y, int deltaX, Modifiers modifiers) {
        MouseEventKind kind = deltaX < 0 ? MouseEventKind.SCROLL_LEFT : MouseEventKind.SCROLL_RIGHT;
        for (int step = 0; step < Math.abs(deltaX); step++) {
            sendMouse(new MouseEvent(kind, MouseButton.NONE, x, y, modifiers));
        }
    }

    // ---- other input ---------------------------------------------------------------------------------------------

    public void paste(String text) {
        app.dispatch(new Event.Paste(Objects.requireNonNull(text, "text")));
    }

    public void focusTerminal(boolean focused) {
        app.dispatch(new Event.Focus(focused));
    }

    public void resize(int width, int height) {
        app.resize(width, height);
    }

    /** Moves the manual clock forward, firing timers as they come due, then runs work posted from other threads. */
    public void advanceTime(Duration by) {
        app.advanceTime(by);
        app.drainProxy();
    }

    /** Runs work posted through the app's proxy. */
    public void runPending() {
        app.drainProxy();
        app.drainDeferred();
    }

    @Override
    public void close() {
        app.close();
    }
}
