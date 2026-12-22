package io.github.zchrysaylor.opentui4j.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Plays {@link Tween}s, callbacks, and nested timelines at positions along a time line, a port of OpenTUI Core's
 * {@code Timeline}. Drive it with explicit {@link #update(double)} calls, or let an app's {@link TimelineEngine} do it.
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
 *
 * <p>A timeline added to another with {@link #add(double, Timeline)} belongs to it: the parent starts it at its position,
 * advances, pauses, seeks, and resets it. One that loops never ends, so neither does its parent.
 */
public final class Timeline {
    /** {@link #frameRate()} unless set, as in Core. */
    public static final double DEFAULT_FRAME_RATE = 60.0;

    /** Added-up frame times this close to the end reach it. */
    private static final double END_SLACK_MS = 1e-5;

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

    private static final class ChildItem {
        final double positionMs;
        final Timeline timeline;
        /** This pass reached the child's position. */
        boolean started;
        /** The child was playing when its parent paused, so it resumes with the parent. */
        boolean held;

        ChildItem(double positionMs, Timeline timeline) {
            this.positionMs = positionMs;
            this.timeline = timeline;
        }
    }

    private final List<TweenItem> tweens = new ArrayList<>();
    private final List<CallItem> calls = new ArrayList<>();
    private final List<ChildItem> children = new ArrayList<>();
    private Timeline parent;
    /** The engine this timeline is registered with, or {@code null}. */
    TimelineEngine engine;
    private double timeMs;
    private boolean playing;
    private boolean finished;
    private boolean looping;
    private boolean autoplay;
    private double frameRate = DEFAULT_FRAME_RATE;
    private Runnable onComplete = () -> {};
    private Runnable onPause = () -> {};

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
        changed();
        return this;
    }

    /** Adds a nested timeline at position 0. */
    public Timeline add(Timeline child) {
        return add(0.0, child);
    }

    /**
     * Adds a nested timeline that starts from its beginning when this one reaches {@code positionMs}. The child is reset
     * and from then on driven by this timeline; its own {@link #frameRate()} no longer counts.
     *
     * @throws IllegalStateException if {@code child} already has a parent, or is this timeline or one that contains it
     */
    public Timeline add(double positionMs, Timeline child) {
        double at = position(positionMs);
        Objects.requireNonNull(child, "child");
        if (child.parent != null) {
            throw new IllegalStateException("the timeline is already part of another one");
        }
        for (Timeline ancestor = this; ancestor != null; ancestor = ancestor.parent) {
            if (ancestor == child) {
                throw new IllegalStateException("a timeline cannot contain itself");
            }
        }
        child.reset();
        child.parent = this;
        child.changed();
        children.add(new ChildItem(at, child));
        finished = false;
        changed();
        return this;
    }

    /** Runs {@code action} once each pass, when the timeline reaches {@code positionMs}. */
    public Timeline call(double positionMs, Runnable action) {
        calls.add(new CallItem(position(positionMs), Objects.requireNonNull(action, "action")));
        finished = false;
        changed();
        return this;
    }

    /** Runs when the timeline finishes; a looping timeline never does. */
    public Timeline onComplete(Runnable handler) {
        this.onComplete = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** Runs when {@link #pause()} stops a playing timeline, including when a parent's pause does. */
    public Timeline onPause(Runnable handler) {
        this.onPause = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** Whether the timeline starts over when it reaches its end. */
    public Timeline loop(boolean loop) {
        this.looping = loop;
        return this;
    }

    /** Whether {@link TimelineEngine#register(Timeline)} starts the timeline. Off by default. */
    public Timeline autoplay(boolean autoplay) {
        this.autoplay = autoplay;
        return this;
    }

    /**
     * Updates per second when a {@link TimelineEngine} drives the timeline, {@link #DEFAULT_FRAME_RATE} by default. It
     * does not change how fast time passes, nor limit explicit {@link #update(double)} calls. Infinity means as often as
     * the app paints.
     */
    public Timeline frameRate(double fps) {
        if (!(fps > 0.0)) {
            throw new IllegalArgumentException("frameRate must be above 0, got " + fps);
        }
        this.frameRate = fps;
        changed();
        return this;
    }

    private static double position(double positionMs) {
        if (!(positionMs >= 0.0) || Double.isInfinite(positionMs)) {
            throw new IllegalArgumentException("position must be finite and at least 0, got " + positionMs);
        }
        return positionMs;
    }

    // ---- control --------------------------------------------------------------------------------------------------

    private long stateVersion;

    /** Starts or resumes playing. A finished timeline starts over. */
    public Timeline play() {
        if (finished) {
            return restart();
        }
        stateVersion++;
        playing = true;
        for (ChildItem child : List.copyOf(children)) {
            if (child.held) {
                child.held = false;
                child.timeline.play();
            }
        }
        changed();
        return this;
    }

    /** Stops at the current time, pausing nested timelines too. Does nothing unless playing. */
    public Timeline pause() {
        if (!playing) {
            return this;
        }
        stateVersion++;
        playing = false;
        for (ChildItem child : List.copyOf(children)) {
            if (child.started && child.timeline.playing) {
                child.held = true;
                child.timeline.pause();
            }
        }
        try {
            onPause.run();
        } finally {
            changed();
        }
        return this;
    }

    /** Resets every item and plays from 0. */
    public Timeline restart() {
        reset();
        stateVersion++;
        playing = true;
        changed();
        return this;
    }

    /**
     * Jumps to {@code ms}, clamped to the timeline's span, and moves every tween and nested timeline there. Handlers
     * other than updates do not run, and callbacks at or before {@code ms} count as having run.
     */
    public Timeline seek(double ms) {
        double duration = durationMs();
        double target;
        if (Double.isNaN(ms) || ms <= 0.0) {
            target = 0.0;
        } else if (Double.isInfinite(ms)) {
            if (!Double.isFinite(duration)) {
                throw new IllegalArgumentException("cannot seek an infinite timeline to " + ms);
            }
            target = duration;
        } else {
            target = Math.min(ms, duration);
        }
        stateVersion++;
        moveTo(target, playing);
        changed();
        return this;
    }

    private void moveTo(double target, boolean play) {
        resetItems();
        timeMs = target;
        finished = !looping && target >= durationMs();
        playing = play && !finished;
        for (CallItem call : List.copyOf(calls)) {
            call.fired = call.positionMs <= target;
        }
        for (ChildItem child : List.copyOf(children)) {
            if (target >= child.positionMs) {
                child.started = true;
                child.timeline.moveTo(child.timeline.wrap(target - child.positionMs), play);
                child.held = !play && !child.timeline.finished;
            }
        }
        evaluate(target, false);
    }

    /** Where a timeline that has run for {@code ms} stands. */
    private double wrap(double ms) {
        if (!Double.isFinite(ms) || ms <= 0.0) {
            return 0.0;
        }
        double duration = durationMs();
        return looping && duration > 0.0 && Double.isFinite(duration) ? ms % duration : Math.min(ms, duration);
    }

    /** Advances a playing timeline by {@code deltaMs}, running handlers for everything that happened. */
    public void update(double deltaMs) {
        if (!playing || finished) {
            return;
        }
        if (!(deltaMs >= 0.0)) {
            deltaMs = 0.0;
        }
        long v = stateVersion;
        double duration = durationMs();
        double target = timeMs + deltaMs;
        if (target < duration - END_SLACK_MS || Double.isInfinite(duration)) {
            advanceTo(target, v);
            return;
        }
        // The pass ends in this update.
        advanceTo(duration, v);
        if (stateVersion != v || !playing || finished) {
            return;
        }
        if (looping && duration > 0.0) {
            double remaining = Math.max(0.0, target - duration) % duration;
            resetItems();
            timeMs = 0.0;
            advanceTo(remaining, v);
            return;
        }
        finished = true;
        playing = false;
        try {
            onComplete.run();
        } finally {
            changed();
        }
    }

    private void advanceTo(double target, long v) {
        double delta = target - timeMs;
        timeMs = target;
        for (ChildItem child : List.copyOf(children)) {
            if (stateVersion != v || !playing) {
                return;
            }
            if (child.started) {
                child.timeline.update(delta);
            } else if (target >= child.positionMs) {
                child.started = true;
                child.timeline.playing = true;
                child.timeline.update(target - child.positionMs);
            }
        }
        for (CallItem call : List.copyOf(calls)) {
            if (stateVersion != v || !playing) {
                return;
            }
            if (!call.fired && call.positionMs <= target) {
                call.fired = true;
                call.action.run();
            }
        }
        if (stateVersion != v || !playing) {
            return;
        }
        evaluate(target, true);
    }

    private void evaluate(double time, boolean notify) {
        for (TweenItem item : List.copyOf(tweens)) {
            item.tween().advance(time - item.positionMs() - item.tween().delayMs(), notify);
        }
    }

    /** Back to a paused timeline at 0, without running handlers. */
    private void reset() {
        stateVersion++;
        resetItems();
        timeMs = 0.0;
        finished = false;
        playing = false;
    }

    private void resetItems() {
        for (TweenItem item : tweens) {
            item.tween().reset();
        }
        for (CallItem call : calls) {
            call.fired = false;
        }
        for (ChildItem child : children) {
            child.started = false;
            child.held = false;
            child.timeline.reset();
        }
    }

    /** Tells the engine that whether or how often this timeline needs updates may have changed. */
    private void changed() {
        if (engine != null) {
            engine.timelineChanged();
        }
    }

    /** Whether an engine must update this timeline: it plays, has items to play, and has no parent to drive it. */
    boolean needsUpdates() {
        return playing && !finished && parent == null
                && !(tweens.isEmpty() && calls.isEmpty() && children.isEmpty());
    }

    // ---- state ----------------------------------------------------------------------------------------------------

    /**
     * The end of the last item, nested timelines included: infinite with a forever tween or a looping nested timeline, 0
     * when empty.
     */
    public double durationMs() {
        double end = 0.0;
        for (TweenItem item : tweens) {
            end = Math.max(end, item.positionMs() + item.tween().totalMs());
        }
        for (CallItem call : calls) {
            end = Math.max(end, call.positionMs);
        }
        for (ChildItem child : children) {
            double length = child.timeline.durationMs();
            end = Math.max(end, child.timeline.looping && length > 0.0
                    ? Double.POSITIVE_INFINITY
                    : child.positionMs + length);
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

    public boolean isAutoplay() {
        return autoplay;
    }

    /** Updates per second when an engine drives this timeline. */
    public double frameRate() {
        return frameRate;
    }

    /** The timeline this one was added to, or {@code null}. */
    public Timeline parent() {
        return parent;
    }
}
