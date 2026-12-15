package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Holds an exception a {@link MeasureCallback} raised inside native layout, so it can be rethrown once the native
 * call returns instead of unwinding through native frames.
 */
final class MeasureSupport {
    private static final ThreadLocal<Throwable> PENDING = new ThreadLocal<>();
    private static final ThreadLocal<Integer> DEPTH = new ThreadLocal<>();

    private MeasureSupport() {}

    static void enterMeasure() {
        Integer depth = DEPTH.get();
        DEPTH.set(depth == null ? 1 : depth + 1);
    }

    static void exitMeasure() {
        Integer depth = DEPTH.get();
        if (depth == null || depth <= 1) {
            DEPTH.remove();
        } else {
            DEPTH.set(depth - 1);
        }
    }

    static boolean isMeasuring() {
        Integer depth = DEPTH.get();
        return depth != null && depth > 0;
    }

    static void record(Throwable error) {
        if (PENDING.get() == null) {
            PENDING.set(error);
        }
    }

    static void rethrowPending() {
        Throwable error = PENDING.get();
        if (error == null) {
            return;
        }
        PENDING.remove();
        if (error instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (error instanceof Error fatal) {
            throw fatal;
        }
        throw new RuntimeException("measure callback failed", error);
    }
}
