package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditorViewport;
import java.lang.foreign.MemorySegment;

/** The visible region of an editor or text view, in display cells. */
public record EditorViewport(int x, int y, int width, int height) {
    /** Writes this viewport into an {@code ot_editor_viewport}. */
    void writeTo(MemorySegment raw) {
        raw.set(Native.U32, OtEditorViewport.X_OFFSET, x);
        raw.set(Native.U32, OtEditorViewport.Y_OFFSET, y);
        raw.set(Native.U32, OtEditorViewport.WIDTH_OFFSET, width);
        raw.set(Native.U32, OtEditorViewport.HEIGHT_OFFSET, height);
    }

    /** Reads an {@code ot_editor_viewport}. */
    static EditorViewport readFrom(MemorySegment raw) {
        return new EditorViewport(raw.get(Native.U32, OtEditorViewport.X_OFFSET),
                raw.get(Native.U32, OtEditorViewport.Y_OFFSET), raw.get(Native.U32, OtEditorViewport.WIDTH_OFFSET),
                raw.get(Native.U32, OtEditorViewport.HEIGHT_OFFSET));
    }
}
