package io.github.zchrysaylor.opentui4j.renderable;

import java.util.Arrays;

/**
 * How text is laid out in visual lines. The arrays have one element per visual line; they are copied in and out, so an
 * instance never changes.
 *
 * @param lineStartCols display-column offset of each visual line's start
 * @param lineWidthCols display-column width of each visual line
 * @param lineWidthColsMax the widest visual line's width
 * @param lineSources zero-based logical line of each visual line
 * @param lineWraps wrap index of each visual line within its logical line, 0 for the first
 */
public record LineInfo(int[] lineStartCols, int[] lineWidthCols, int lineWidthColsMax, int[] lineSources,
        int[] lineWraps) {
    private static final int[] NONE = {};
    public static final LineInfo EMPTY = new LineInfo(NONE, NONE, 0, NONE, NONE);

    public LineInfo {
        lineStartCols = lineStartCols.clone();
        lineWidthCols = lineWidthCols.clone();
        lineSources = lineSources.clone();
        lineWraps = lineWraps.clone();
    }

    @Override
    public int[] lineStartCols() {
        return lineStartCols.clone();
    }

    @Override
    public int[] lineWidthCols() {
        return lineWidthCols.clone();
    }

    @Override
    public int[] lineSources() {
        return lineSources.clone();
    }

    @Override
    public int[] lineWraps() {
        return lineWraps.clone();
    }

    /** The number of visual lines. */
    public int visualLineCount() {
        return lineSources.length;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LineInfo info
                && lineWidthColsMax == info.lineWidthColsMax
                && Arrays.equals(lineStartCols, info.lineStartCols)
                && Arrays.equals(lineWidthCols, info.lineWidthCols)
                && Arrays.equals(lineSources, info.lineSources)
                && Arrays.equals(lineWraps, info.lineWraps);
    }

    @Override
    public int hashCode() {
        int hash = lineWidthColsMax;
        hash = 31 * hash + Arrays.hashCode(lineStartCols);
        hash = 31 * hash + Arrays.hashCode(lineWidthCols);
        hash = 31 * hash + Arrays.hashCode(lineSources);
        return 31 * hash + Arrays.hashCode(lineWraps);
    }

    @Override
    public String toString() {
        return "LineInfo[lineStartCols=" + Arrays.toString(lineStartCols)
                + ", lineWidthCols=" + Arrays.toString(lineWidthCols)
                + ", lineWidthColsMax=" + lineWidthColsMax
                + ", lineSources=" + Arrays.toString(lineSources)
                + ", lineWraps=" + Arrays.toString(lineWraps) + "]";
    }
}
