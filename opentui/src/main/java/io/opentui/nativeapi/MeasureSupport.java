package io.opentui.nativeapi;

/**
 * Holds an exception a {@link MeasureCallback} raised inside native layout, so it can be rethrown once the native
 * call returns instead of unwinding through native frames.
 */
final class MeasureSupport {
    private static final ThreadLocal<Throwable> PENDING = new ThreadLocal<>();

    private MeasureSupport() {}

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
