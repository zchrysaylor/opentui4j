package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/** One centered row showing how long after the process started this renderable was first painted. */
public class TimeToFirstDrawRenderable extends Renderable<TimeToFirstDrawRenderable> {
    /** When the process started, on the {@link System#nanoTime()} clock. */
    private static final long PROCESS_START_NS = System.nanoTime() - processAgeNs();
    private static final int PRECISION_MAX = 100;

    private Color fg = Color.hex(0xaaaaaa);
    private String label = "Time to first draw";
    private int precision = 2;
    private Double runtimeMs;

    public TimeToFirstDrawRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        widthPercent(100);
        height(1);
        flexShrink(0);
        alignSelf(Align.CENTER);
        addHooks(Hooks.RENDER_SELF);
    }

    /** The process's age, or 0 if the platform does not tell when it started. */
    private static long processAgeNs() {
        return ProcessHandle.current().info().startInstant()
                .map(start -> Math.max(0, Duration.between(start, Instant.now()).toNanos()))
                .orElse(0L);
    }

    public TimeToFirstDrawRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TimeToFirstDrawRenderable fg(String color) {
        return fg(Color.parse(color));
    }

    public Color fg() {
        return fg;
    }

    public TimeToFirstDrawRenderable label(String label) {
        this.label = Objects.requireNonNull(label, "label");
        return rendered();
    }

    public String label() {
        return label;
    }

    /** The decimals to show, 2 by default; clamped to 0 through 100. */
    public TimeToFirstDrawRenderable precision(int decimals) {
        precision = Math.clamp(decimals, 0, PRECISION_MAX);
        return rendered();
    }

    public int precision() {
        return precision;
    }

    /** Milliseconds from the start of the process to the first paint, or {@code null} before it. */
    public Double runtimeMs() {
        return runtimeMs;
    }

    /** Forgets the time, so the next paint takes it again. */
    public TimeToFirstDrawRenderable reset() {
        runtimeMs = null;
        return rendered();
    }

    @Override
    protected void handlePaint(Painter painter) {
        if (runtimeMs == null) {
            runtimeMs = (System.nanoTime() - PROCESS_START_NS) / 1e6;
        }
        String text = label + ": " + String.format(Locale.ROOT, "%." + precision + "f", runtimeMs) + "ms";
        int x = Math.max(0, (painter.width() - painter.textWidth(text)) / 2);
        painter.drawText(text, x, 0, fg);
    }
}
