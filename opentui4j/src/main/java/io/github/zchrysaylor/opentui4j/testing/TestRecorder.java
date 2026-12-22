package io.github.zchrysaylor.opentui4j.testing;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Records the frames a headless app presents, a port of OpenTUI Core's {@code TestRecorder}. Between {@link #start()} and
 * {@link #stop()} every presented frame is recorded; {@link #record()} renders and records one at any time.
 *
 * <p>Timestamps are milliseconds on the app's clock since {@link #start()}, so with a manual clock they are exact.
 */
public final class TestRecorder implements AutoCloseable {
    /**
     * One recorded frame.
     *
     * @param timestampMs milliseconds since recording started
     * @param text the screen's text, one line per row without trailing spaces
     * @param spans the screen with its styles
     */
    public record RecordedFrame(long timestampMs, String text, CapturedFrame spans) {}

    private final App app;
    private final List<RecordedFrame> frames = new ArrayList<>();
    private HandlerId captureListener;
    private boolean recording;
    private long startNs;
    private Capture lastRecorded;

    public TestRecorder(TestApp test) {
        this(test.app());
    }

    /** @throws IllegalArgumentException if {@code app} is not headless, as only headless apps keep their frames */
    public TestRecorder(App app) {
        this.app = Objects.requireNonNull(app, "app");
        if (!app.isHeadless()) {
            throw new IllegalArgumentException("TestRecorder needs a headless app");
        }
        this.startNs = app.nowNs();
    }

    /** Drops earlier frames and records every frame from now on. Does nothing while recording. */
    public void start() {
        if (recording) {
            return;
        }
        recording = true;
        clear();
        startNs = app.nowNs();
        lastRecorded = app.lastCapture();
        captureListener = app.onCapture(this::onCaptured);
    }

    /** Stops recording and keeps the frames. */
    public void stop() {
        if (!recording) {
            return;
        }
        recording = false;
        app.removeCaptureListener(captureListener);
        captureListener = null;
    }

    @Override
    public void close() {
        stop();
    }

    public boolean isRecording() {
        return recording;
    }

    /** Renders a frame, records it, and returns it, whether or not recording was started. */
    public RecordedFrame record() {
        add(app.renderCapture());
        return frames.getLast();
    }

    /** The recorded frames, oldest first. */
    public List<RecordedFrame> frames() {
        return List.copyOf(frames);
    }

    /** Forgets the recorded frames; recording goes on if it was. */
    public void clear() {
        frames.clear();
    }

    private void onCaptured(Capture capture) {
        if (recording && capture != null) {
            add(capture);
        }
    }

    private void add(Capture capture) {
        if (capture == lastRecorded) {
            return;
        }
        lastRecorded = capture;
        frames.add(new RecordedFrame((app.nowNs() - startNs) / 1_000_000, capture.text(),
                CapturedFrame.of(capture, app.session().cursorState())));
    }
}
