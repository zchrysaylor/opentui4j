package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import java.util.List;

/**
 * A multi-line text editor over a native editor node, as {@code @opentui/core}'s {@code TextareaRenderable}. Text
 * wraps at word boundaries by default.
 *
 * <p>Keys are {@link #defaultTextareaKeyBindings()}, which {@link #keyBindings(List)} changes; PageUp and PageDown
 * move by a page, with Shift selecting, and Tab inserts a tab. The wheel scrolls, and dragging past an edge scrolls at
 * {@link #scrollSpeed(int)}. While the textarea has focus, native paint keeps the terminal cursor on its caret.
 */
public class TextareaRenderable extends EditBufferRenderable<TextareaRenderable> {
    private static final List<KeyBinding<TextareaAction>> DEFAULT_BINDINGS = List.of(
            KeyBinding.of("left", TextareaAction.MOVE_LEFT),
            KeyBinding.of("right", TextareaAction.MOVE_RIGHT),
            KeyBinding.of("up", TextareaAction.MOVE_UP),
            KeyBinding.of("down", TextareaAction.MOVE_DOWN),
            KeyBinding.of("shift+left", TextareaAction.SELECT_LEFT),
            KeyBinding.of("shift+right", TextareaAction.SELECT_RIGHT),
            KeyBinding.of("shift+up", TextareaAction.SELECT_UP),
            KeyBinding.of("shift+down", TextareaAction.SELECT_DOWN),
            KeyBinding.of("home", TextareaAction.BUFFER_HOME),
            KeyBinding.of("end", TextareaAction.BUFFER_END),
            KeyBinding.of("shift+home", TextareaAction.SELECT_BUFFER_HOME),
            KeyBinding.of("shift+end", TextareaAction.SELECT_BUFFER_END),
            KeyBinding.of("ctrl+a", TextareaAction.LINE_HOME),
            KeyBinding.of("ctrl+e", TextareaAction.LINE_END),
            KeyBinding.of("ctrl+shift+a", TextareaAction.SELECT_LINE_HOME),
            KeyBinding.of("ctrl+shift+e", TextareaAction.SELECT_LINE_END),
            KeyBinding.of("meta+a", TextareaAction.VISUAL_LINE_HOME),
            KeyBinding.of("meta+e", TextareaAction.VISUAL_LINE_END),
            KeyBinding.of("meta+shift+a", TextareaAction.SELECT_VISUAL_LINE_HOME),
            KeyBinding.of("meta+shift+e", TextareaAction.SELECT_VISUAL_LINE_END),
            KeyBinding.of("ctrl+f", TextareaAction.MOVE_RIGHT),
            KeyBinding.of("ctrl+b", TextareaAction.MOVE_LEFT),
            KeyBinding.of("ctrl+w", TextareaAction.DELETE_WORD_BACKWARD),
            KeyBinding.of("ctrl+backspace", TextareaAction.DELETE_WORD_BACKWARD),
            KeyBinding.of("meta+d", TextareaAction.DELETE_WORD_FORWARD),
            KeyBinding.of("meta+delete", TextareaAction.DELETE_WORD_FORWARD),
            KeyBinding.of("ctrl+delete", TextareaAction.DELETE_WORD_FORWARD),
            KeyBinding.of("ctrl+shift+d", TextareaAction.DELETE_LINE),
            KeyBinding.of("ctrl+k", TextareaAction.DELETE_TO_LINE_END),
            KeyBinding.of("ctrl+u", TextareaAction.DELETE_TO_LINE_START),
            KeyBinding.of("backspace", TextareaAction.BACKSPACE),
            KeyBinding.of("shift+backspace", TextareaAction.BACKSPACE),
            KeyBinding.of("ctrl+d", TextareaAction.DELETE),
            KeyBinding.of("delete", TextareaAction.DELETE),
            KeyBinding.of("shift+delete", TextareaAction.DELETE),
            KeyBinding.of("return", TextareaAction.NEWLINE),
            KeyBinding.of("kpenter", TextareaAction.NEWLINE),
            KeyBinding.of("linefeed", TextareaAction.NEWLINE),
            KeyBinding.of("meta+return", TextareaAction.SUBMIT),
            KeyBinding.of("meta+kpenter", TextareaAction.SUBMIT),
            KeyBinding.of("ctrl+-", TextareaAction.UNDO),
            KeyBinding.of("ctrl+.", TextareaAction.REDO),
            KeyBinding.of("super+z", TextareaAction.UNDO),
            KeyBinding.of("super+shift+z", TextareaAction.REDO),
            KeyBinding.of("meta+f", TextareaAction.WORD_FORWARD),
            KeyBinding.of("meta+b", TextareaAction.WORD_BACKWARD),
            KeyBinding.of("meta+right", TextareaAction.WORD_FORWARD),
            KeyBinding.of("meta+left", TextareaAction.WORD_BACKWARD),
            KeyBinding.of("ctrl+right", TextareaAction.WORD_FORWARD),
            KeyBinding.of("ctrl+left", TextareaAction.WORD_BACKWARD),
            KeyBinding.of("meta+shift+f", TextareaAction.SELECT_WORD_FORWARD),
            KeyBinding.of("meta+shift+b", TextareaAction.SELECT_WORD_BACKWARD),
            KeyBinding.of("meta+shift+right", TextareaAction.SELECT_WORD_FORWARD),
            KeyBinding.of("meta+shift+left", TextareaAction.SELECT_WORD_BACKWARD),
            KeyBinding.of("meta+backspace", TextareaAction.DELETE_WORD_BACKWARD),
            KeyBinding.of("super+left", TextareaAction.VISUAL_LINE_HOME),
            KeyBinding.of("super+right", TextareaAction.VISUAL_LINE_END),
            KeyBinding.of("super+up", TextareaAction.BUFFER_HOME),
            KeyBinding.of("super+down", TextareaAction.BUFFER_END),
            KeyBinding.of("super+backspace", TextareaAction.DELETE_TO_LINE_START),
            KeyBinding.of("super+shift+left", TextareaAction.SELECT_VISUAL_LINE_HOME),
            KeyBinding.of("super+shift+right", TextareaAction.SELECT_VISUAL_LINE_END),
            KeyBinding.of("super+shift+up", TextareaAction.SELECT_BUFFER_HOME),
            KeyBinding.of("super+shift+down", TextareaAction.SELECT_BUFFER_END),
            KeyBinding.of("super+a", TextareaAction.SELECT_ALL),
            KeyBinding.of("ctrl+z", TextareaAction.UNDO),
            KeyBinding.of("ctrl+shift+z", TextareaAction.REDO),
            KeyBinding.of("ctrl+y", TextareaAction.REDO),
            KeyBinding.of("ctrl+home", TextareaAction.BUFFER_HOME),
            KeyBinding.of("ctrl+end", TextareaAction.BUFFER_END),
            KeyBinding.of("ctrl+shift+home", TextareaAction.SELECT_BUFFER_HOME),
            KeyBinding.of("ctrl+shift+end", TextareaAction.SELECT_BUFFER_END),
            KeyBinding.of("ctrl+shift+left", TextareaAction.SELECT_WORD_BACKWARD),
            KeyBinding.of("ctrl+shift+right", TextareaAction.SELECT_WORD_FORWARD),
            KeyBinding.of("ctrl+return", TextareaAction.SUBMIT),
            KeyBinding.of("super+return", TextareaAction.SUBMIT),
            KeyBinding.of("shift+return", TextareaAction.NEWLINE));

    /**
     * The default bindings: those of {@code @opentui/core}'s {@code defaultTextareaKeybindings} (Ctrl+A goes to the
     * line's start; Super+A selects all), with Ctrl+Z / Ctrl+Shift+Z / Ctrl+Y undo and redo, Ctrl+Home / Ctrl+End,
     * Ctrl+Shift+Left / Right word selection, Ctrl+Enter and Super+Enter submitting, and Shift+Enter a line break.
     */
    public static List<KeyBinding<TextareaAction>> defaultTextareaKeyBindings() {
        return DEFAULT_BINDINGS;
    }

    public TextareaRenderable(App app) {
        this(app, "");
    }

    public TextareaRenderable(App app, String initialValue) {
        super(app, false);
        if (initialValue != null && !initialValue.isEmpty()) {
            core.setText(initialValue);
        }
    }

    /** Replaces the text without undo history and moves the cursor to the end. */
    public TextareaRenderable text(String text) {
        core.setText(text);
        return this;
    }

    /** Alias for {@link #text(String)}. */
    public TextareaRenderable value(String text) {
        return text(text);
    }

    /** The same as {@link #text(String)}. */
    public TextareaRenderable setText(String text) {
        return text(text);
    }

    public String text() {
        return core.text();
    }

    /** Alias for {@link #text()}. */
    public String value() {
        return text();
    }

    /** How lines wrap: {@link WrapMode#WORD} by default. */
    public TextareaRenderable wrapMode(WrapMode mode) {
        core.wrap(mode);
        return this;
    }

    /** Alias for {@link #wrapMode(WrapMode)}. */
    public TextareaRenderable wrap(WrapMode mode) {
        return wrapMode(mode);
    }

    /** Display cells per tab stop. */
    public TextareaRenderable tabWidth(int width) {
        core.tabWidth(width);
        return this;
    }

    /** The share of the view kept between the cursor and the edge while scrolling, 0 to 0.5; 0.2 by default. */
    public TextareaRenderable scrollMargin(float margin) {
        core.scrollMargin(margin);
        return this;
    }

    /** Whether a plain Enter submits instead of inserting a line break. */
    public TextareaRenderable submitOnEnter(boolean submit) {
        core.submitOnEnter(submit);
        return this;
    }
}
