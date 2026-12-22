package io.github.zchrysaylor.opentui4j.renderable;

/** Turns the timing of wheel events into a multiplier for the scroll distance. */
public interface ScrollAcceleration {

    /** The multiplier for a wheel event at {@code nowMs}, in milliseconds of any clock that only moves forward. */
    double tick(long nowMs);

    /** The multiplier for a wheel event now. */
    default double tick() {
        return tick(System.nanoTime() / 1_000_000);
    }

    /** Forgets the current streak. */
    void reset();

    static ScrollAcceleration linear() {
        return new LinearScrollAccel();
    }

    static ScrollAcceleration macOS() {
        return new MacOSScrollAccel();
    }

    /** No acceleration: every event scrolls the same distance. */
    final class LinearScrollAccel implements ScrollAcceleration {
        @Override
        public double tick(long nowMs) {
            return 1;
        }

        @Override
        public void reset() {}
    }

    /**
     * macOS-like acceleration: the faster the last few events followed each other, the larger the multiplier, on the
     * curve {@code 1 + a * (exp(velocity / tau) - 1)}, where 100 ms between events is a velocity of 1. The first event
     * after a pause has multiplier 1.
     */
    final class MacOSScrollAccel implements ScrollAcceleration {
        public static final double DEFAULT_A = 0.8;
        public static final double DEFAULT_TAU = 3;
        public static final double DEFAULT_MAX_MULTIPLIER = 6;

        private static final int HISTORY_SIZE = 3;
        private static final long STREAK_TIMEOUT_MS = 150;
        /**
         * Some terminals, such as Ghostty, send several events about 4 ms apart for one step of the wheel
         * (https://github.com/ghostty-org/ghostty/discussions/7577). Closer events than this do not count.
         */
        private static final long MIN_TICK_INTERVAL_MS = 6;
        private static final double REFERENCE_INTERVAL_MS = 100;

        private final double a;
        private final double tau;
        private final double maxMultiplier;
        private final long[] intervals = new long[HISTORY_SIZE];
        private int intervalCount;
        private boolean started;
        private long lastTickMs;

        public MacOSScrollAccel() {
            this(DEFAULT_A, DEFAULT_TAU, DEFAULT_MAX_MULTIPLIER);
        }

        /**
         * @param a the strength of the acceleration; 0 turns it off
         * @param tau how fast scrolling must be before it accelerates; larger values accelerate later
         * @param maxMultiplier the largest multiplier
         */
        public MacOSScrollAccel(double a, double tau, double maxMultiplier) {
            if (!(a >= 0) || !Double.isFinite(a)) {
                throw new IllegalArgumentException("a must be finite and non-negative: " + a);
            }
            if (!(tau > 0) || !Double.isFinite(tau)) {
                throw new IllegalArgumentException("tau must be finite and positive: " + tau);
            }
            if (!(maxMultiplier >= 1) || Double.isNaN(maxMultiplier)) {
                throw new IllegalArgumentException("maxMultiplier must be at least 1: " + maxMultiplier);
            }
            this.a = a;
            this.tau = tau;
            this.maxMultiplier = maxMultiplier;
        }

        @Override
        public double tick(long nowMs) {
            long interval = nowMs - lastTickMs;
            if (!started || interval > STREAK_TIMEOUT_MS || interval < 0) {
                started = true;
                lastTickMs = nowMs;
                intervalCount = 0;
                return 1;
            }
            if (interval < MIN_TICK_INTERVAL_MS) {
                return 1;
            }
            lastTickMs = nowMs;
            if (intervalCount == HISTORY_SIZE) {
                System.arraycopy(intervals, 1, intervals, 0, HISTORY_SIZE - 1);
                intervalCount--;
            }
            intervals[intervalCount++] = interval;

            double total = 0;
            for (int i = 0; i < intervalCount; i++) {
                total += intervals[i];
            }
            if (a == 0) {
                return 1;
            }
            double velocity = REFERENCE_INTERVAL_MS / (total / intervalCount);
            return Math.min(1 + a * (Math.exp(velocity / tau) - 1), maxMultiplier);
        }

        @Override
        public void reset() {
            started = false;
            intervalCount = 0;
        }
    }
}
