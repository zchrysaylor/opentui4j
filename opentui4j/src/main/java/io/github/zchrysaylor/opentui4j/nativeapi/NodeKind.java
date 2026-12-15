package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** The built-in node kinds of the native scene. */
public enum NodeKind {
    /** The top of a Session's scene. Creating it creates the scene. */
    ROOT(OpenTuiConstants.OT_SCENE_ROOT),
    /** A flexbox container with optional border, background, and titles. */
    BOX(OpenTuiConstants.OT_SCENE_BOX),
    /** Text with its own private buffer and view. */
    TEXT(OpenTuiConstants.OT_SCENE_TEXT),
    SLIDER(OpenTuiConstants.OT_SCENE_SLIDER),
    ARROW(OpenTuiConstants.OT_SCENE_ARROW),
    /** An editor view bound with {@link Node#setEditorView(EditorView)}. */
    EDITOR(OpenTuiConstants.OT_SCENE_EDITOR),
    /** A node the host paints through paint hooks or a bound surface. */
    CUSTOM(OpenTuiConstants.OT_SCENE_CUSTOM),
    /** A shared text buffer view bound with {@link Node#setTextView(TextView)}. */
    TEXT_VIEW(OpenTuiConstants.OT_SCENE_TEXT_VIEW),
    IMAGE(OpenTuiConstants.OT_SCENE_IMAGE),
    VIDEO(OpenTuiConstants.OT_SCENE_VIDEO);

    private final int raw;

    NodeKind(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }
}
