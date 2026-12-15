package io.github.zchrysaylor.opentui4j.animation;

/**
 * Maps a tween's progress through its duration, {@code t} from 0 to 1, to the share of the way between its ends.
 * {@code IN} easings start slowly, {@code OUT} easings end slowly, and {@code IN_OUT} easings do both.
 *
 * <p>The built-in easings follow OpenTUI Core: progress is clamped to 0 through 1, NaN counts as 0, and they return
 * exactly 0 at 0 and 1 at 1. In between, the back and elastic easings leave that range. Use {@link #clamped(Easing)}
 * to give a custom function the same edges.
 */
@FunctionalInterface
public interface Easing {
    double apply(double t);

    /** Core's overshoot for the back easings. */
    double BACK = 1.70158;

    Easing LINEAR = clamped(t -> t);
    Easing IN_QUAD = clamped(t -> t * t);
    Easing OUT_QUAD = clamped(t -> t * (2.0 - t));
    Easing IN_OUT_QUAD = clamped(t -> t < 0.5 ? 2.0 * t * t : -1.0 + (4.0 - 2.0 * t) * t);
    Easing IN_CUBIC = clamped(t -> t * t * t);
    Easing OUT_CUBIC = clamped(t -> {
        double u = t - 1.0;
        return u * u * u + 1.0;
    });
    Easing IN_OUT_CUBIC = clamped(t -> t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3) / 2.0);
    Easing IN_QUART = clamped(t -> t * t * t * t);
    Easing OUT_QUART = clamped(t -> 1.0 - Math.pow(1.0 - t, 4));
    Easing IN_OUT_QUART = clamped(t -> t < 0.5 ? 8.0 * t * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 4) / 2.0);
    Easing IN_SINE = clamped(t -> 1.0 - Math.cos(t * Math.PI / 2.0));
    Easing OUT_SINE = clamped(t -> Math.sin(t * Math.PI / 2.0));
    Easing IN_OUT_SINE = clamped(t -> -(Math.cos(Math.PI * t) - 1.0) / 2.0);
    Easing IN_EXPO = clamped(t -> Math.pow(2.0, 10.0 * (t - 1.0)));
    Easing OUT_EXPO = clamped(t -> 1.0 - Math.pow(2.0, -10.0 * t));
    Easing IN_OUT_EXPO = clamped(t -> t < 0.5
            ? Math.pow(2.0, 20.0 * t - 10.0) / 2.0
            : (2.0 - Math.pow(2.0, -20.0 * t + 10.0)) / 2.0);
    Easing IN_CIRC = clamped(t -> 1.0 - Math.sqrt(1.0 - t * t));
    Easing OUT_CIRC = clamped(t -> Math.sqrt(1.0 - (t - 1.0) * (t - 1.0)));
    Easing IN_OUT_CIRC = clamped(t -> {
        double u = t * 2.0;
        if (u < 1.0) {
            return -0.5 * (Math.sqrt(1.0 - u * u) - 1.0);
        }
        u -= 2.0;
        return 0.5 * (Math.sqrt(1.0 - u * u) + 1.0);
    });
    Easing IN_BACK = clamped(t -> t * t * ((BACK + 1.0) * t - BACK));
    Easing OUT_BACK = clamped(t -> {
        double u = t - 1.0;
        return u * u * ((BACK + 1.0) * u + BACK) + 1.0;
    });
    Easing IN_OUT_BACK = clamped(t -> {
        double s = BACK * 1.525;
        double u = t * 2.0;
        if (u < 1.0) {
            return 0.5 * (u * u * ((s + 1.0) * u - s));
        }
        u -= 2.0;
        return 0.5 * (u * u * ((s + 1.0) * u + s) + 2.0);
    });
    Easing OUT_BOUNCE = clamped(Easing::bounce);
    Easing IN_BOUNCE = clamped(t -> 1.0 - bounce(1.0 - t));
    Easing OUT_ELASTIC = clamped(t ->
            Math.pow(2.0, -10.0 * t) * Math.sin((t * 10.0 - 0.75) * (2.0 * Math.PI / 3.0)) + 1.0);

    /** Wraps {@code easing} so it returns exactly 0 for {@code t <= 0} or NaN and exactly 1 for {@code t >= 1}. */
    static Easing clamped(Easing easing) {
        return t -> {
            if (Double.isNaN(t) || t <= 0.0) {
                return 0.0;
            }
            if (t >= 1.0) {
                return 1.0;
            }
            return easing.apply(t);
        };
    }

    /** Core's bounce curve. */
    private static double bounce(double t) {
        final double n1 = 7.5625;
        final double d1 = 2.75;
        if (t < 1.0 / d1) {
            return n1 * t * t;
        }
        if (t < 2.0 / d1) {
            double u = t - 1.5 / d1;
            return n1 * u * u + 0.75;
        }
        if (t < 2.5 / d1) {
            double u = t - 2.25 / d1;
            return n1 * u * u + 0.9375;
        }
        double u = t - 2.625 / d1;
        return n1 * u * u + 0.984375;
    }
}
