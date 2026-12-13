package io.opentui.nativeapi;

/** The visible region of an editor or text view, in display cells. */
public record EditorViewport(int x, int y, int width, int height) {}
