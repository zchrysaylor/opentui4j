package io.github.zchrysaylor.opentui4j.post;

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

    /** The rectangle of frame cells a filter changes, implemented by the renderer. */
    interface Surface {
        /** Width in cells. */
        int width();

        /** Height in cells. */
        int height();

        /** Transforms every cell's colors with {@code matrix}, in native code. */
        void colorMatrix(ColorMatrix matrix);

        /** Transforms cells with {@code matrix}, each weighted by {@code weight}. */
        void colorMatrixWeighted(ColorMatrix matrix, CellWeight weight);
    }
}
