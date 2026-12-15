package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextLine;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;

/**
 * One wrapped line of text.
 *
 * @param sourceLine the zero-based logical line this row belongs to
 * @param wrapIndex zero for a line's first row, then one more for each wrapped row
 */
public record VisualLine(int startColumn, int width, int sourceLine, int wrapIndex) {
    /** Reads one {@code ot_scene_text_line}. */
    static VisualLine read(MemorySegment line) {
        return new VisualLine(line.get(Native.U32, OtSceneTextLine.START_COLS_OFFSET),
                line.get(Native.U32, OtSceneTextLine.WIDTH_COLS_OFFSET),
                line.get(Native.U32, OtSceneTextLine.SOURCE_LINE_OFFSET),
                line.get(Native.U32, OtSceneTextLine.WRAP_INDEX_OFFSET));
    }

    /** Reads the first {@code filled} records of an {@code ot_scene_text_line} array into an immutable list. */
    static List<VisualLine> readLines(MemorySegment lines, int filled) {
        List<VisualLine> out = new ArrayList<>(Math.max(0, filled));
        for (int i = 0; i < filled; i++) {
            out.add(read(OtSceneTextLine.slice(lines, i)));
        }
        return List.copyOf(out);
    }
}
