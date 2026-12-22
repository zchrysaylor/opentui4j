package io.github.zchrysaylor.opentui4j.app;

import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * App-wide key and paste listeners that run before the focused renderable, as {@code @opentui/core}'s
 * {@code renderer.keyInput} does. Get it from {@link App#keyInput()}.
 *
 * <p>{@link Cx#preventDefault()} lets the remaining listeners run, but keeps the event from the focused renderable and
 * its ancestors and from the app's default keys. {@link Cx#stopPropagation()} ends the event at once.
 */
public final class KeyInput {
    final Handlers<KeyEvent> keys = new Handlers<>();
    final Handlers<String> pastes = new Handlers<>();

    KeyInput() {}

    /** Runs for key presses and repeats. */
    public HandlerId onKeyPress(BiConsumer<Cx, KeyEvent> handler) {
        return onKey(false, handler);
    }

    /** Runs for key releases, which terminals report only with the Kitty keyboard protocol. */
    public HandlerId onKeyRelease(BiConsumer<Cx, KeyEvent> handler) {
        return onKey(true, handler);
    }

    private HandlerId onKey(boolean release, BiConsumer<Cx, KeyEvent> handler) {
        Objects.requireNonNull(handler, "handler");
        return keys.add((cx, key) -> {
            if ((key.kind() == KeyEventKind.RELEASE) == release) {
                handler.accept(cx, key);
            }
        });
    }

    public HandlerId onPaste(BiConsumer<Cx, String> handler) {
        return pastes.add(handler);
    }

    public boolean removeHandler(HandlerId id) {
        return keys.remove(id) || pastes.remove(id);
    }
}
