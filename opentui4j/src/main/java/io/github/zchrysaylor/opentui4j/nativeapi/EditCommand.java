package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** A buffer edit or cursor movement for {@link EditBuffer#command(EditCommand, int)}. */
public enum EditCommand {
    DELETE_FORWARD(OpenTuiConstants.OT_EDIT_DELETE_FORWARD),
    BACKSPACE(OpenTuiConstants.OT_EDIT_BACKSPACE),
    NEW_LINE(OpenTuiConstants.OT_EDIT_NEW_LINE),
    DELETE_LINE(OpenTuiConstants.OT_EDIT_DELETE_LINE),
    /** One cursor stop left; the argument may be {@code OT_EDIT_ATOMIC}. */
    MOVE_LEFT(OpenTuiConstants.OT_EDIT_MOVE_LEFT),
    /** One cursor stop right; the argument may be {@code OT_EDIT_ATOMIC}. */
    MOVE_RIGHT(OpenTuiConstants.OT_EDIT_MOVE_RIGHT),
    MOVE_UP(OpenTuiConstants.OT_EDIT_MOVE_UP),
    MOVE_DOWN(OpenTuiConstants.OT_EDIT_MOVE_DOWN),
    /** The argument is a zero-based logical line. */
    GOTO_LINE(OpenTuiConstants.OT_EDIT_GOTO_LINE),
    /** The argument is a document display-cell offset, one per newline. */
    CURSOR_OFFSET(OpenTuiConstants.OT_EDIT_CURSOR_OFFSET),
    CLEAR(OpenTuiConstants.OT_EDIT_CLEAR),
    CLEAR_HISTORY(OpenTuiConstants.OT_EDIT_CLEAR_HISTORY);

    private final int raw;

    EditCommand(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
