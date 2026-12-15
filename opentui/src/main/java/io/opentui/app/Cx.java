package io.opentui.app;

import io.opentui.widget.Widget;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The context an event handler runs in: its app, and the event flow it can stop or whose default it can prevent.
 * Each dispatched event gets a new context.
 */
public final class Cx {
    private final App app;
    private boolean stopped;
    private boolean prevented;

    Cx(App app) {
        this.app = app;
    }

    public App app() {
        return app;
    }

    /** Ends the event loop after the current turn. */
    public void quit() {
        app.quit();
    }

    public boolean isQuitting() {
        return app.isQuitting();
    }

    /** Restores the terminal and stops the process (as Ctrl+Z does) after the current turn. */
    public void suspend() {
        app.suspend();
    }

    /** Restores the terminal, runs {@code task} while another program owns it, then resumes the app. */
    public void releaseTerminal(Consumer<Cx> task) {
        app.releaseTerminal(task);
    }

    /** Stops the event from reaching further widgets, the app's handlers, and the default behavior. */
    public void stopPropagation() {
        stopped = true;
    }

    public boolean isStopped() {
        return stopped;
    }

    /** Keeps widgets' built-in behavior and the app's default (Tab focus, Ctrl+C quit) from handling the event. */
    public void preventDefault() {
        prevented = true;
    }

    public boolean isDefaultPrevented() {
        return prevented;
    }

    public void focus(Widget<?> widget) {
        app.focus(widget);
    }

    public void blur() {
        app.blur();
    }

    public Widget<?> focused() {
        return app.focused();
    }

    public void requestRender() {
        app.requestRender();
    }

    public TimerId setTimeout(Duration delay, Consumer<Cx> callback) {
        return app.setTimeout(delay, callback);
    }

    public TimerId setInterval(Duration interval, Consumer<Cx> callback) {
        return app.setInterval(interval, callback);
    }

    public boolean cancelTimer(TimerId timer) {
        return app.cancelTimer(timer);
    }

    public void setTitle(String title) {
        app.setTitle(title);
    }

    /** {@link App#spawn(Supplier, BiConsumer)}. */
    public <T> CompletableFuture<T> spawn(Supplier<T> backgroundTask, BiConsumer<Cx, T> onSuccess) {
        return app.spawn(backgroundTask, onSuccess);
    }

    /** {@link App#spawn(Supplier, BiConsumer, BiConsumer)}. */
    public <T> CompletableFuture<T> spawn(Supplier<T> backgroundTask, BiConsumer<Cx, T> onSuccess,
            BiConsumer<Cx, Throwable> onError) {
        return app.spawn(backgroundTask, onSuccess, onError);
    }

    /** {@link App#spawn(Runnable, Consumer)}. */
    public CompletableFuture<Void> spawn(Runnable backgroundTask, Consumer<Cx> onDone) {
        return app.spawn(backgroundTask, onDone);
    }
}
