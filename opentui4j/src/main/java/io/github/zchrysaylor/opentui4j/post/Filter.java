package io.github.zchrysaylor.opentui4j.post;

import io.github.zchrysaylor.opentui4j.nativeapi.MutableGrid;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * Post-processing for a frame: it changes the cells of a {@link Surface} after native code paints them and before
 * the frame is presented, as OpenTUI Core's post-process functions do.
 *
 * <p>Implement it for your own filters, or pass a lambda. A {@link ColorMatrix} is a filter that transforms every
 * cell of the surface.
 */
@FunctionalInterface
public interface Filter {
    /**
     * Changes the surface's cells. {@code elapsedMs} is the animation time since the filter's previous frame; it
     * stays 0 unless {@link #animated()} is true.
     */
    void apply(Surface surface, double elapsedMs);

    /**
     * Whether the filter changes over time. While an animated filter is attached, the app paints frames
     * continuously and passes their time to {@link #apply(Surface, double)}.
     */
    default boolean animated() {
        return false;
    }

    /** This filter marked as animated. */
    default Filter asAnimated() {
        Filter self = this;
        return new Filter() {
            @Override
            public void apply(Surface surface, double elapsedMs) {
                self.apply(surface, elapsedMs);
            }

            @Override
            public boolean animated() {
                return true;
            }
        };
    }

    /** Runs this filter, then {@code next}. The result is animated if either is. */
    default Filter andThen(Filter next) {
        Filter self = this;
        return new Filter() {
            @Override
            public void apply(Surface surface, double elapsedMs) {
                self.apply(surface, elapsedMs);
                next.apply(surface, elapsedMs);
            }

            @Override
            public boolean animated() {
                return self.animated() || next.animated();
            }
        };
    }

    /** A per-cell weight from 0 (unchanged) to 1 (fully transformed), by column and row within the surface. */
    @FunctionalInterface
    interface CellWeight {
        float weight(int x, int y);
    }

    /**
     * The frame cells a filter changes, implemented by {@link MutableGrid}. It is valid only during
     * {@link #apply(Surface, double)}. Coordinates outside it throw {@link IndexOutOfBoundsException}.
     */
    interface Surface {
        /** Width in cells. */
        int width();

        /** Height in cells. */
        int height();

        /**
         * The cell's code point, 0 for a cell never written, or {@link MutableGrid#NOT_A_CODE_POINT} for part of a wide
         * or multi-code-point glyph and for an image cell.
         */
        int codePoint(int x, int y);

        /** Replaces the cell's character with a single-cell one, or 0 for none, keeping its colors and attributes. */
        void setCodePoint(int x, int y, int cp);

        Color fg(int x, int y);

        void setFg(int x, int y, Color color);

        Color bg(int x, int y);

        void setBg(int x, int y, Color color);

        Attributes attributes(int x, int y);

        /** Replaces the cell's text attributes, keeping its hyperlink. */
        void setAttributes(int x, int y, Attributes value);

        /** Transforms every cell's colors with {@code matrix}, in native code. */
        void colorMatrix(ColorMatrix matrix);

        /** Transforms cells with {@code matrix}, each weighted by {@code weight}. */
        void colorMatrixWeighted(ColorMatrix matrix, CellWeight weight);
    }
}
