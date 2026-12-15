package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * Reports a leaf node's size during layout. It runs inside native layout: it may read scene state but must not change
 * it. An exception it throws is held and rethrown once the native call that ran layout returns; the node then
 * measures as zero.
 */
@FunctionalInterface
public interface MeasureCallback {
    /** How layout constrains one axis. */
    enum Mode {
        /** Any size: report the natural size. */
        UNDEFINED,
        /** Exactly the given size. */
        EXACTLY,
        /** At most the given size. */
        AT_MOST;

        static Mode fromRaw(int raw) {
            if (raw == OpenTuiConstants.OT_MEASURE_EXACTLY) return EXACTLY;
            if (raw == OpenTuiConstants.OT_MEASURE_AT_MOST) return AT_MOST;
            return UNDEFINED;
        }

        /** Fits a natural size into the constraint {@code limit}. */
        public float apply(float limit, float natural) {
            return switch (this) {
                case UNDEFINED -> natural;
                case EXACTLY -> limit;
                case AT_MOST -> Math.min(natural, limit);
            };
        }
    }

    /** A measured size in cells. */
    record Size(float width, float height) {}

    Size measure(float width, Mode widthMode, float height, Mode heightMode);
}
