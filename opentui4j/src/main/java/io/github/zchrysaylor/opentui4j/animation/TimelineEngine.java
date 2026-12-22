package io.github.zchrysaylor.opentui4j.animation;

import io.github.zchrysaylor.opentui4j.app.App;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Plays an app's {@link Timeline}s on its animation clock, a port of OpenTUI Core's {@code TimelineEngine}.
 *
 * <p>While a registered timeline plays, the engine ticks at the fastest playing timeline's
 * {@link Timeline#frameRate(double) frame rate}, at most {@link App#maxFps()}, and updates each timeline at its own. When
 * none plays it stops ticking, so the app can sleep. Use it on the UI thread; it closes with the app.
 */
public final class TimelineEngine implements AutoCloseable {
    /** Ticks are due at whole nanoseconds, so one this early is still on time. */
    private static final double DUE_SLACK_NS = 1_000;

    private static final class Entry {
        final Timeline timeline;
        boolean running;
        /** The app clock at the last update. */
        long lastNs;
        /** When the current frame interval began. It moves by whole intervals, which keeps the average rate. */
        double intervalStartNs;

        Entry(Timeline timeline) {
            this.timeline = timeline;
        }
    }

    private final App app;
    private final List<Entry> entries = new ArrayList<>();
    private int tickFps;
    private Runnable unsubscribe;

    private TimelineEngine(App app) {
        this.app = app;
    }

    /** The app's engine, created on first use. */
    public static TimelineEngine of(App app) {
        return app.attachment(TimelineEngine.class, TimelineEngine::new);
    }

    /** Creates, registers, and starts a timeline. It waits at 0 until it gets its first item. */
    public Timeline createTimeline() {
        return createTimeline(true, false, Timeline.DEFAULT_FRAME_RATE);
    }

    /** Creates and registers a timeline, playing it if {@code autoplay}. */
    public Timeline createTimeline(boolean autoplay, boolean loop, double frameRate) {
        Timeline timeline = new Timeline().autoplay(autoplay).loop(loop).frameRate(frameRate);
        register(timeline);
        return timeline;
    }

    /**
     * Drives {@code timeline} whenever it plays, starting it if it is set to {@link Timeline#autoplay(boolean) autoplay}
     * and has not finished. A nested timeline is driven by its parent instead. Registering it again changes nothing.
     *
     * @throws IllegalStateException if another engine has the timeline
     */
    public void register(Timeline timeline) {
        Objects.requireNonNull(timeline, "timeline");
        if (timeline.engine == this) {
            return;
        }
        if (timeline.engine != null) {
            throw new IllegalStateException("the timeline belongs to another engine; unregister it first");
        }
        timeline.engine = this;
        entries.add(new Entry(timeline));
        if (timeline.isAutoplay() && timeline.parent() == null && !timeline.isFinished()) {
            timeline.play();
        }
        timelineChanged();
    }

    /** Stops driving {@code timeline}, leaving its state. Returns whether it was registered here. */
    public boolean unregister(Timeline timeline) {
        if (timeline == null || timeline.engine != this) {
            return false;
        }
        timeline.engine = null;
        entries.removeIf(entry -> entry.timeline == timeline);
        timelineChanged();
        return true;
    }

    /** Unregisters every timeline. */
    public void clear() {
        for (Entry entry : entries) {
            entry.timeline.engine = null;
        }
        entries.clear();
        timelineChanged();
    }

    /** The registered timelines, in order. */
    public List<Timeline> timelines() {
        return entries.stream().map(entry -> entry.timeline).toList();
    }

    /** Whether the engine is ticking: a registered timeline is playing. */
    public boolean isRunning() {
        return tickFps > 0;
    }

    /** Subscribes to the app's animation clock at the rate the playing timelines need, or not at all. */
    void timelineChanged() {
        double rate = 0;
        for (Entry entry : entries) {
            boolean running = entry.timeline.needsUpdates();
            if (running && !entry.running) {
                entry.lastNs = app.nowNs();
                entry.intervalStartNs = entry.lastNs;
            }
            entry.running = running;
            if (running) {
                rate = Math.max(rate, entry.timeline.frameRate());
            }
        }
        int fps = rate == 0 ? 0 : (int) Math.clamp(Math.ceil(rate), 1.0, Math.max(1, app.maxFps()));
        if (fps == tickFps) {
            return;
        }
        if (unsubscribe != null) {
            unsubscribe.run();
            unsubscribe = null;
        }
        tickFps = 0;
        if (fps > 0) {
            unsubscribe = app.onAnimationTick(fps, (cx, deltaMs, ticks, timeMs) -> tick());
            tickFps = fps;
        }
    }

    private void tick() {
        long now = app.nowNs();
        for (Entry entry : List.copyOf(entries)) {
            // An earlier timeline's handlers may have stopped or unregistered this one.
            if (!entry.running || entry.timeline.engine != this) {
                continue;
            }
            double rate = entry.timeline.frameRate();
            if (rate < tickFps) {
                double interval = 1e9 / rate;
                double passed = Math.floor((now - entry.intervalStartNs + DUE_SLACK_NS) / interval);
                if (passed < 1) {
                    continue;
                }
                entry.intervalStartNs += passed * interval;
            } else {
                entry.intervalStartNs = now;
            }
            double elapsedMs = (now - entry.lastNs) / 1e6;
            entry.lastNs = now;
            entry.timeline.update(elapsedMs);
        }
    }

    /** Unregisters every timeline and stops ticking. The app closes its engine itself. */
    @Override
    public void close() {
        clear();
    }
}
