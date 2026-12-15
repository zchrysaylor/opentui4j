package io.opentui.testing;

import io.opentui.app.App;
import io.opentui.app.AppOptions;
import io.opentui.input.Event;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.input.MouseEventKind;
import io.opentui.nativeapi.Capture;
import io.opentui.widget.View;
import java.time.Duration;
import java.util.Objects;

/**
 * A headless harness for widget tests, built on {@link App#headless(int, int, AppOptions)}: the same engine as a
 * terminal app, with synthetic input, a manual clock, and captured frames.
 *
 * <p>Mouse input paints a frame first when the app wants one, so hit tests see the current layout.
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

    public View root() {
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

    /** The most recent text copied to the clipboard in this headless app, or {@code null}. */
    public String lastCopiedText() {
        return app.lastCopiedText();
    }

    /** The text currently selected by mouse drag across selectable widgets, or {@code null}. */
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
        app.dispatch(new Event.Key(Objects.requireNonNull(key, "key")));
    }

    /** Presses the key a shortcut names, such as {@code "ctrl+c"}, {@code "tab"}, or {@code "shift+tab"}. */
    public void pressKey(String shortcut) {
        // The parsed shortcut is normalized, so "shift+tab" already gives BACK_TAB.
        sendKey(KeyEvent.fromShortcut(shortcut));
    }

    /** Types text, one key per character; {@code '\n'} is Enter and {@code '\t'} is Tab. */
    public void type(String text) {
        text.codePoints().forEach(codePoint -> {
            switch (codePoint) {
                case '\n', '\r' -> sendKey(KeyEvent.press(KeyCode.Special.ENTER));
                case '\t' -> sendKey(KeyEvent.press(KeyCode.Special.TAB));
                default -> {
                    boolean upper = Character.isUpperCase(codePoint);
                    sendKey(KeyEvent.character(codePoint, upper ? Modifiers.SHIFT : Modifiers.NONE));
                }
            }
        });
    }

    // ---- mouse ---------------------------------------------------------------------------------------------------

    public void sendMouse(MouseEvent event) {
        ensureFrame();
        app.dispatch(new Event.Mouse(Objects.requireNonNull(event, "event")));
    }

    /** A left press and release at a cell. */
    public void click(int x, int y) {
        mouseDown(x, y);
        mouseUp(x, y);
    }

    public void mouseDown(int x, int y) {
        sendMouse(new MouseEvent(MouseEventKind.DOWN, MouseButton.LEFT, x, y));
    }

    public void mouseUp(int x, int y) {
        sendMouse(new MouseEvent(MouseEventKind.UP, MouseButton.LEFT, x, y));
    }

    public void mouseMove(int x, int y) {
        sendMouse(new MouseEvent(MouseEventKind.MOVE, MouseButton.NONE, x, y));
    }

    public void mouseDrag(int x, int y) {
        sendMouse(new MouseEvent(MouseEventKind.DRAG, MouseButton.LEFT, x, y));
    }

    /** Scrolls the wheel {@code |deltaY|} steps, down for positive values. */
    public void scroll(int x, int y, int deltaY) {
        MouseEventKind kind = deltaY < 0 ? MouseEventKind.SCROLL_UP : MouseEventKind.SCROLL_DOWN;
        for (int step = 0; step < Math.abs(deltaY); step++) {
            sendMouse(new MouseEvent(kind, MouseButton.NONE, x, y));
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
