package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import java.util.List;

/**
 * A single-line text input over a native editor node, as {@code @opentui/core}'s {@code InputRenderable}: line breaks
 * typed or pasted are dropped, and Enter submits once the value is at least {@link #minLength(int)} long.
 *
 * <p>Keys are those of {@link TextareaRenderable#defaultTextareaKeyBindings()} with {@link #defaultInputKeyBindings()}
 * over them; {@link #keyBindings(List)} changes them. While the input has focus, native paint keeps the terminal
 * cursor on its caret.
 */
public class InputRenderable extends EditBufferRenderable<InputRenderable> {
    private static final List<KeyBinding<TextareaAction>> INPUT_BINDINGS = List.of(
            KeyBinding.of("return", TextareaAction.SUBMIT),
            KeyBinding.of("kpenter", TextareaAction.SUBMIT),
            KeyBinding.of("linefeed", TextareaAction.SUBMIT));

    /** The bindings an input puts over the textarea's: Enter submits. */
    public static List<KeyBinding<TextareaAction>> defaultInputKeyBindings() {
        return INPUT_BINDINGS;
    }

    public InputRenderable(App app) {
        super(app, true);
        height(1);
    }

    /** Replaces the value without undo history, dropping line breaks, and moves the cursor to the end. */
    public InputRenderable value(String value) {
        core.setText(value);
        return this;
    }

    public String value() {
        return core.text();
    }

    /** Alias for {@link #insertText(String)}. */
    public InputRenderable insert(String text) {
        return insertText(text);
    }

    /** The fewest characters a submitted value has; a shorter one does not submit. 0 by default. */
    public InputRenderable minLength(int min) {
        core.minLength(min);
        return this;
    }

    public int minLength() {
        return core.minLength();
    }
}
