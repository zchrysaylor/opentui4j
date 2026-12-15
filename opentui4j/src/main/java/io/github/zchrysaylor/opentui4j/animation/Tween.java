package io.github.zchrysaylor.opentui4j.animation;

import java.util.Objects;
import java.util.function.DoubleConsumer;

/**
 * A number moving from one end to the other, for {@link Timeline#add(Tween)}.
 *
 * <p>A tween lasts 1000 ms unless {@link #durationMs(double)} says otherwise, starts after its
 * {@link #delayMs(double) delay}, eases linearly, and runs once. Its update handler gets the value on every timeline
 * update while it runs, including the exact end value when it finishes. Before its start and after it completes,
 * the tween leaves the value alone. Builder methods change this tween and return it.
 *
 * <pre>{@code
 * Tween fade = new Tween(0, 1).durationMs(400).easing(Easing.OUT_QUAD).onUpdate(card::opacity);
 * }</pre>
 */
public final class Tween {
    private static final DoubleConsumer NO_UPDATE = value -> {};
    private static final Runnable NOTHING = () -> {};

    private final double from;
    private final double to;
    private double durationMs = 1000.0;
    private double delayMs;
    private Easing easing = Easing.LINEAR;
    /** Runs in all, at least 1; 0 repeats forever. */
    private long loops = 1;
    private double loopDelayMs;
    private boolean alternate;
    private DoubleConsumer onUpdate = NO_UPDATE;
    private Runnable onStart = NOTHING;
    private Runnable onLoop = NOTHING;
    private Runnable onComplete = NOTHING;

    // Playback state, owned by the timeline playing the tween.
    private boolean started;
    private boolean completed;
    private long run;

    public Tween(double from, double to) {
        this.from = from;
        this.to = to;
    }

    public static Tween of(double from, double to) {
        return new Tween(from, to);
    }

    // ---- configuration --------------------------------------------------------------------------------------------

    /** How long one run takes. A zero duration jumps to the end value when the tween starts. */
    public Tween durationMs(double durationMs) {
        this.durationMs = nonNegative("durationMs", durationMs);
        return this;
    }

    /** How long after its timeline position the tween starts. */
    public Tween delayMs(double delayMs) {
        this.delayMs = nonNegative("delayMs", delayMs);
        return this;
    }

    public Tween easing(Easing easing) {
        this.easing = Objects.requireNonNull(easing, "easing");
        return this;
    }

    /** Runs {@code loops} times in all, at least 1. */
    public Tween loops(long loops) {
        if (loops < 1) {
            throw new IllegalArgumentException("loops must be at least 1, got " + loops);
        }
        this.loops = loops;
        return this;
    }

    /** Repeats forever. */
    public Tween forever() {
        this.loops = 0;
        return this;
    }

    /** The pause between runs, holding the end value of the run before it. */
    public Tween loopDelayMs(double loopDelayMs) {
        this.loopDelayMs = nonNegative("loopDelayMs", loopDelayMs);
        return this;
    }

    /** Whether every other run goes backwards, from {@code to} to {@code from}. */
    public Tween alternate(boolean alternate) {
        this.alternate = alternate;
        return this;
    }

    public Tween onUpdate(DoubleConsumer handler) {
        this.onUpdate = Objects.requireNonNull(handler, "handler");
        return this;
    }

    public Tween onStart(Runnable handler) {
        this.onStart = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** Runs at the start of every run after the first. */
    public Tween onLoop(Runnable handler) {
        this.onLoop = Objects.requireNonNull(handler, "handler");
        return this;
    }

    public Tween onComplete(Runnable handler) {
        this.onComplete = Objects.requireNonNull(handler, "handler");
        return this;
    }

    private static double nonNegative(String name, double value) {
        if (!(value >= 0.0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be finite and at least 0, got " + value);
        }
        return value;
    }

    // ---- accessors ------------------------------------------------------------------------------------------------

    public double from() {
        return from;
    }

    public double to() {
        return to;
    }

    public double durationMs() {
        return durationMs;
    }

    public double delayMs() {
        return delayMs;
    }

    public Easing easing() {
        return easing;
    }

    /** Runs in all, or 0 for forever. */
    public long loops() {
        return loops;
    }

    public double loopDelayMs() {
        return loopDelayMs;
    }

    public boolean alternate() {
        return alternate;
    }

    public boolean isForever() {
        return loops == 0 && durationMs > 0;
    }

    /** From the start (after the delay) to the end of the last run; infinite for a forever tween. */
    public double lengthMs() {
        if (durationMs == 0) {
            return 0;
        }
        if (loops == 0) {
            return Double.POSITIVE_INFINITY;
        }
        return durationMs * loops + loopDelayMs * (loops - 1);
    }

    /** From the timeline position to the end of the last run, including the delay. */
    public double totalMs() {
        return delayMs + lengthMs();
    }

    /** The value the tween ends on: {@code to}, or {@code from} when an alternating tween ends on a backward run. */
    public double endValue() {
        if (alternate && loops != 0 && (loops - 1) % 2 == 1) {
            return from;
        }
        return to;
    }

    /**
     * The value at {@code localMs} after the tween's start (its timeline position plus delay), clamped to the tween's
     * span: {@code from} before it, {@link #endValue()} after it.
     */
    public double valueAt(double localMs) {
        if (!(localMs > 0.0)) {
            return durationMs == 0 ? endValue() : from;
        }
        if (localMs >= lengthMs()) {
            return endValue();
        }
        long index = cycleIndex(localMs);
        double within = localMs - index * cycleMs();
        double progress = within >= durationMs ? 1.0 : within / durationMs;
        return valueForRun(index, progress);
    }

    /** One run plus the delay after it. */
    private double cycleMs() {
        return durationMs + loopDelayMs;
    }

    /** The zero-based cycle {@code localMs} falls in, counting past the last run. */
    private long cycleIndex(double localMs) {
        return (long) Math.floor(localMs / cycleMs());
    }

    private long runAt(double localMs) {
        long index = cycleIndex(localMs);
        return loops == 0 ? index : Math.min(index, loops - 1);
    }

    private double valueForRun(long index, double progress) {
        boolean backwards = alternate && index % 2 == 1;
        double eased = easing.apply(progress);
        double a = backwards ? to : from;
        double b = backwards ? from : to;
        return eased == 1.0 ? b : a + (b - a) * eased;
    }

    // ---- playback (driven by Timeline) ----------------------------------------------------------------------------

    void reset() {
        started = false;
        completed = false;
        run = 0;
    }

    boolean isCompleted() {
        return completed;
    }

    /** Moves the tween to {@code localMs} after its start, calling handlers when {@code notify} is set. */
    void advance(double localMs, boolean notify) {
        if (localMs < 0.0) {
            if (started && !notify) {
                reset();
            }
            return;
        }
        if (completed) {
            return;
        }
        if (!started) {
            started = true;
            run = 0;
            if (notify) {
                onStart.run();
            }
        }
        if (localMs >= lengthMs()) {
            completed = true;
            onUpdate.accept(endValue());
            if (notify) {
                onComplete.run();
            }
            return;
        }
        long index = runAt(localMs);
        if (index > run) {
            run = index;
            if (notify) {
                onLoop.run();
            }
        }
        onUpdate.accept(valueAt(localMs));
    }

    @Override
    public String toString() {
        return "Tween[" + from + " -> " + to + ", " + durationMs + " ms, delay " + delayMs + " ms, loops "
                + (loops == 0 ? "forever" : loops) + (alternate ? ", alternate" : "") + "]";
    }
}
