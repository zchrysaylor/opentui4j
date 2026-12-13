package io.opentui.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Plays {@link Tween}s and callbacks at positions along a time line, a port of OpenTUI Core's {@code Timeline}
 * driven by explicit {@link #update(double)} calls.
 *
 * <p>A timeline starts paused at 0. {@link #play()} starts it; each {@link #update(double)} advances it by a frame's
 * time and moves every tween, calling their handlers. It finishes at the end of its last item unless it
 * {@link #loop(boolean) loops}, in which case it starts over. A timeline with a forever tween never finishes.
 *
 * <pre>{@code
 * Timeline timeline = new Timeline()
 *     .add(new Tween(0, 1).durationMs(400).easing(Easing.OUT_QUAD).onUpdate(card::opacity))
 *     .add(400, new Tween(0, 10).durationMs(600).onUpdate(bar::value))
 *     .call(1000, () -> System.out.println("done"))
 *     .play();
 * // Every frame:
 * timeline.update(deltaMs);
 * }</pre>
 */
public final class Timeline {
    private record TweenItem(double positionMs, Tween tween) {}

    private static final class CallItem {
        final double positionMs;
        final Runnable action;
        boolean fired;

        CallItem(double positionMs, Runnable action) {
            this.positionMs = positionMs;
            this.action = action;
        }
    }

    private final List<TweenItem> tweens = new ArrayList<>();
    private final List<CallItem> calls = new ArrayList<>();
    private double timeMs;
    private boolean playing;
    private boolean finished;
    private boolean looping;
    private boolean begun;
    private Runnable onComplete = () -> {};

    public Timeline() {}

    // ---- building -------------------------------------------------------------------------------------------------

    /** Adds a tween at position 0; it starts after its own delay. */
    public Timeline add(Tween tween) {
        return add(0.0, tween);
    }

    /** Adds a tween at {@code positionMs}; it starts after its own delay. */
    public Timeline add(double positionMs, Tween tween) {
        tweens.add(new TweenItem(position(positionMs), Objects.requireNonNull(tween, "tween")));
        finished = false;
        return this;
    }

    /** Runs {@code action} once each pass, when the timeline reaches {@code positionMs}. */
    public Timeline call(double positionMs, Runnable action) {
        calls.add(new CallItem(position(positionMs), Objects.requireNonNull(action, "action")));
        finished = false;
        return this;
    }

    /** Runs when the timeline finishes; a looping timeline never does. */
    public Timeline onComplete(Runnable handler) {
        this.onComplete = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** Whether the timeline starts over when it reaches its end. */
    public Timeline loop(boolean loop) {
        this.looping = loop;
        return this;
    }

    private static double position(double positionMs) {
        if (!(positionMs >= 0.0) || Double.isInfinite(positionMs)) {
            throw new IllegalArgumentException("position must be finite and at least 0, got " + positionMs);
        }
        return positionMs;
    }

    // ---- control --------------------------------------------------------------------------------------------------

    /** Starts or resumes playing. A finished timeline starts over. */
    public Timeline play() {
        if (finished) {
            restart();
            return this;
        }
        playing = true;
        return this;
    }

    public Timeline pause() {
        playing = false;
        return this;
    }

    /** Resets every item and plays from 0. */
    public Timeline restart() {
        resetItems();
        timeMs = 0.0;
        finished = false;
        begun = false;
        playing = true;
        return this;
    }

    /**
     * Jumps to {@code ms}, clamped to the timeline's span, and moves every tween there. Handlers other than updates do
     * not run, and callbacks at or before {@code ms} count as having run.
     */
    public Timeline seek(double ms) {
        double target = Math.clamp(Double.isNaN(ms) ? 0.0 : ms, 0.0, durationMs());
        resetItems();
        timeMs = target;
        finished = false;
        begun = true;
        for (CallItem call : calls) {
            call.fired = call.positionMs <= target;
        }
        evaluate(target, false);
        if (!looping && target >= durationMs() && Double.isFinite(durationMs())) {
            finished = true;
            playing = false;
        }
        return this;
    }

    /** Advances a playing timeline by {@code deltaMs}, running handlers for everything that happened. */
    public void update(double deltaMs) {
        if (!playing || finished) {
            return;
        }
        if (!(deltaMs >= 0.0)) {
            deltaMs = 0.0;
        }
        double duration = durationMs();
        double target = timeMs + deltaMs;
        if (!begun) {
            begun = true;
        }
        if (target < duration || Double.isInfinite(duration)) {
            advanceTo(target);
            return;
        }
        // The pass ends in this update.
        advanceTo(duration);
        if (looping && duration > 0.0) {
            double remaining = target - duration;
            remaining %= duration;
            resetItems();
            timeMs = 0.0;
            advanceTo(remaining);
            return;
        }
        finished = true;
        playing = false;
        onComplete.run();
    }

    private void advanceTo(double target) {
        timeMs = target;
        for (CallItem call : calls) {
            if (!call.fired && call.positionMs <= target) {
                call.fired = true;
                call.action.run();
            }
        }
        evaluate(target, true);
    }

    private void evaluate(double time, boolean notify) {
        for (TweenItem item : tweens) {
            item.tween().advance(time - item.positionMs() - item.tween().delayMs(), notify);
        }
    }

    private void resetItems() {
        for (TweenItem item : tweens) {
            item.tween().reset();
        }
        for (CallItem call : calls) {
            call.fired = false;
        }
    }

    // ---- state ----------------------------------------------------------------------------------------------------

    /** The end of the last item: infinite with a forever tween, 0 when empty. */
    public double durationMs() {
        double end = 0.0;
        for (TweenItem item : tweens) {
            end = Math.max(end, item.positionMs() + item.tween().totalMs());
        }
        for (CallItem call : calls) {
            end = Math.max(end, call.positionMs);
        }
        return end;
    }

    public double currentTimeMs() {
        return timeMs;
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean isFinished() {
        return finished;
    }

    public boolean isLooping() {
        return looping;
    }
}
