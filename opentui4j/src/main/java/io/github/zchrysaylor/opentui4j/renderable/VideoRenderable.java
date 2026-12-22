package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageCrop;
import io.github.zchrysaylor.opentui4j.nativeapi.ImageFit;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.VideoInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.VideoState;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/**
 * Plays an MP4 (H.264/AAC) file in a native video node. Decoding, the media clock, and frame drawing are native; this
 * renderable sends control calls and reads the playback state on the app's animation clock while playing.
 *
 * <p>Opening a source reports to {@link #onReady} or {@link #onError} and starts requested playback after the current
 * event, so handlers and options may be set after the source. Failures go to {@link #onError}; only invalid arguments
 * throw. Each callback setter replaces the previous callback, and {@code null} removes it.
 */
public class VideoRenderable extends Renderable<VideoRenderable> {
    private static final double AV_SYNC_OFFSET_MS_MAX = 60_000;
    private static final int FPS_MAX = 120;

    private String source;
    private ImageFit fit = ImageFit.FIT;
    private ImageCrop crop;
    private boolean autoplay;
    private boolean loop;
    private boolean audio = true;
    private boolean muted;
    private float volume = 1;
    private double avSyncOffsetMs;
    private int maxFps = 30;
    /** The open source's metadata, or null without a player. */
    private VideoInfo metadata;
    /** Playback asked for but not started natively: before a source opens, or until the open's deferred report. */
    private boolean playRequested;
    /** Whether playback started and its end was not reported yet. */
    private boolean endPending;
    private Runnable stopTick;
    /** Counts opens, so only the latest one reports. */
    private long opens;
    private String lastError = "";

    private Consumer<VideoInfo> onReady;
    private Consumer<Throwable> onError;
    private Runnable onEnd;
    private Runnable onPlay;
    private Runnable onPause;
    private DoubleConsumer onSeek;
    private DoubleConsumer onTimeUpdate;

    public VideoRenderable(App app) {
        super(app, NodeKind.VIDEO);
        node().setVideo(fit, null);
    }

    // ---- source -----------------------------------------------------------------------------------------------------

    /**
     * Opens a file, or closes the player with {@code null} or an empty path. Playback goes on with the new source if the
     * previous one was playing. The same source opens again only after its playback failed.
     */
    public VideoRenderable source(String path) {
        String next = path == null || path.isEmpty() ? null : path;
        if (!isDestroyed() && (!Objects.equals(next, source) || failed())) {
            open(next, isPlaying());
        }
        return this;
    }

    public VideoRenderable source(Path path) {
        return source(path == null ? null : path.toString());
    }

    /** The source's path, or {@code null}. */
    public String source() {
        return source;
    }

    private void open(String path, boolean resume) {
        opens++;
        source = path;
        metadata = null;
        endPending = false;
        playRequested = resume;
        lastError = "";
        boolean opened = false;
        try {
            VideoInfo info = node().videoOpen(path, audio);
            if (info == null) {
                playRequested = false;
                return;
            }
            opened = true;
            metadata = info;
            playRequested = resume || autoplay;
            node().videoSetLoop(loop);
            node().videoSetMuted(muted);
            node().videoSetVolume(volume);
            node().videoSetAvSyncOffset(offsetUs(avSyncOffsetMs));
            node().videoSetMaxFps(maxFps);
            afterOpen(() -> opened(info));
        } catch (RuntimeException error) {
            if (opened && !node().isClosed()) {
                try {
                    node().videoOpen(null, false);
                } catch (RuntimeException ignored) { }
            }
            metadata = null;
            playRequested = false;
            Throwable described = describe(error, errorDetail());
            lastError = described.getMessage();
            afterOpen(() -> reportError(described));
        } finally {
            syncPlayback(true);
            requestRender();
        }
    }

    private void opened(VideoInfo info) {
        long open = opens;
        if (onReady != null) {
            onReady.accept(info);
        }
        if (open != opens || isDestroyed()) {
            return;
        }
        startRequested();
        if (open == opens && crop != null) {
            try {
                crop.checkBounds(info.width(), info.height());
            } catch (IllegalArgumentException outside) {
                reportError(outside);
            }
        }
    }

    /** Runs {@code report} after the current event unless another open or the destruction comes first. */
    private void afterOpen(Runnable report) {
        long open = opens;
        app().defer(cx -> {
            if (open == opens && !isDestroyed()) {
                report.run();
            }
        });
    }

    /** The open source's metadata, or {@code null} without one. */
    public VideoInfo metadata() {
        return metadata;
    }

    // ---- options ----------------------------------------------------------------------------------------------------

    public VideoRenderable fit(ImageFit fit) {
        Objects.requireNonNull(fit, "fit");
        node().setVideo(fit, null);
        this.fit = fit;
        return rendered();
    }

    public ImageFit fit() {
        return fit;
    }

    /**
     * Shows only a region of the video, in source pixels, or all of it with {@code null}. The fit applies to the region.
     * The crop stays when the source changes; a source that does not contain it shows whole and reports to
     * {@link #onError}.
     *
     * @throws IllegalArgumentException if the region lies outside the open source
     */
    public VideoRenderable crop(ImageCrop crop) {
        if (crop != null && metadata != null) {
            crop.checkBounds(metadata.width(), metadata.height());
        }
        node().setCrop(crop);
        this.crop = crop;
        return rendered();
    }

    public VideoRenderable crop(int left, int top, int width, int height) {
        return crop(new ImageCrop(left, top, width, height));
    }

    /** The shown region, or {@code null} for the whole video. */
    public ImageCrop crop() {
        return crop;
    }

    /** Whether each source plays once it opens. Also starts an open source that has not started yet. */
    public VideoRenderable autoplay(boolean autoplay) {
        if (autoplay == this.autoplay || isDestroyed()) {
            return this;
        }
        this.autoplay = autoplay;
        if (autoplay && metadata != null && control(() -> {
            VideoState state = node().videoState();
            if (state.isPlaying() || state.isEnded() || state.currentTimeUs() != 0) {
                return false;
            }
            playRequested = true;
            return true;
        })) {
            afterOpen(this::startRequested);
        }
        return this;
    }

    public boolean isAutoplay() {
        return autoplay;
    }

    public VideoRenderable loop(boolean loop) {
        if (loop != this.loop && applyOption(() -> node().videoSetLoop(loop))) {
            this.loop = loop;
        }
        return this;
    }

    public boolean isLoop() {
        return loop;
    }

    /**
     * Whether to play the audio track; on by default. Without it no audio device opens and playback follows the wall
     * clock. Changing it opens the source again.
     */
    public VideoRenderable audio(boolean audio) {
        if (audio != this.audio && !isDestroyed()) {
            this.audio = audio;
            if (metadata != null) {
                open(source, isPlaying());
            }
        }
        return this;
    }

    public boolean isAudio() {
        return audio;
    }

    public VideoRenderable muted(boolean muted) {
        if (muted != this.muted && applyOption(() -> node().videoSetMuted(muted))) {
            this.muted = muted;
        }
        return this;
    }

    public boolean isMuted() {
        return muted;
    }

    /** @param volume a finite gain of at least 0; 1, the default, plays unchanged */
    public VideoRenderable volume(float volume) {
        if (!Float.isFinite(volume) || volume < 0) {
            throw new IllegalArgumentException("volume must be finite and not negative: " + volume);
        }
        if (volume != this.volume && applyOption(() -> node().videoSetVolume(volume))) {
            this.volume = volume;
        }
        return this;
    }

    public float volume() {
        return volume;
    }

    /** @param offsetMs how much earlier than the audio to show frames, from -60000 to 60000 milliseconds */
    public VideoRenderable avSyncOffsetMs(double offsetMs) {
        if (!Double.isFinite(offsetMs) || Math.abs(offsetMs) > AV_SYNC_OFFSET_MS_MAX) {
            throw new IllegalArgumentException("avSyncOffsetMs must be from -60000 to 60000: " + offsetMs);
        }
        if (offsetMs != avSyncOffsetMs && applyOption(() -> node().videoSetAvSyncOffset(offsetUs(offsetMs)))) {
            avSyncOffsetMs = offsetMs;
        }
        return this;
    }

    public double avSyncOffsetMs() {
        return avSyncOffsetMs;
    }

    private static long offsetUs(double offsetMs) {
        return Math.round(offsetMs * 1000);
    }

    /** Caps the presented frame rate, from 1 to 120; 30 by default. */
    public VideoRenderable maxFps(int fps) {
        if (fps < 1 || fps > FPS_MAX) {
            throw new IllegalArgumentException("maxFps must be from 1 to 120: " + fps);
        }
        if (fps != maxFps && applyOption(() -> node().videoSetMaxFps(fps))) {
            maxFps = fps;
            syncPlayback(true);
        }
        return this;
    }

    public int maxFps() {
        return maxFps;
    }

    // ---- playback ---------------------------------------------------------------------------------------------------

    /** Plays the source, or the next one to open. After a failed open, opens the source again. */
    public VideoRenderable play() {
        if (isDestroyed() || playRequested) {
            return this;
        }
        if (metadata == null) {
            if (source != null) {
                open(source, true);
            } else {
                playRequested = true;
            }
            return this;
        }
        if (control(() -> !node().videoState().isPlaying() && startNative())) {
            run(onPlay);
        }
        return this;
    }

    private boolean startNative() {
        node().videoPlay();
        endPending = true;
        return true;
    }

    private void startRequested() {
        if (playRequested) {
            playRequested = false;
            if (control(this::startNative)) {
                run(onPlay);
            }
        }
    }

    public VideoRenderable pause() {
        if (isDestroyed()) {
            return this;
        }
        boolean requested = playRequested;
        playRequested = false;
        if (metadata == null || !control(() -> {
            if (requested) {
                return true;
            }
            if (!node().videoState().isPlaying()) {
                return false;
            }
            node().videoPause();
            return true;
        })) {
            return this;
        }
        double time = currentTime();
        run(onPause);
        emit(onTimeUpdate, time);
        return this;
    }

    /** Moves an open source to a time in seconds. */
    public VideoRenderable seek(double seconds) {
        if (!Double.isFinite(seconds) || Math.abs(seconds) > Long.MAX_VALUE / 1e6) {
            throw new IllegalArgumentException("video time must be finite: " + seconds);
        }
        long timeUs = Math.round(seconds * 1e6);
        if (metadata == null || isDestroyed() || !control(() -> {
            node().videoSeek(timeUs);
            return true;
        })) {
            return this;
        }
        double position = currentTime();
        emit(onSeek, position);
        emit(onTimeUpdate, position);
        return this;
    }

    /** The playback state, or {@code null} without an open source. */
    public VideoState state() {
        return metadata == null || isDestroyed() ? null : node().videoState();
    }

    /** Whether the source plays, or will once it is open. */
    public boolean isPlaying() {
        if (isDestroyed()) {
            return false;
        }
        VideoState state = playRequested ? null : state();
        return playRequested || (state != null && state.isPlaying());
    }

    public boolean isEnded() {
        VideoState state = state();
        return state != null && state.isEnded();
    }

    /** The playback position in seconds; 0 without an open source. */
    public double currentTime() {
        VideoState state = state();
        return state == null ? 0 : state.currentTimeSeconds();
    }

    /** The length in seconds; 0 when unknown or without an open source. */
    public double duration() {
        return metadata == null ? 0 : metadata.durationSeconds();
    }

    /** The message of the last failure since the source was opened; empty without one. */
    public String lastError() {
        return lastError;
    }

    /** Whether the source opened but its playback failed since. */
    private boolean failed() {
        if (metadata == null) {
            return false;
        }
        try {
            return node().videoState().hasError();
        } catch (RuntimeException error) {
            return true;
        }
    }

    /** Applies an option to the player. Without one it waits for the next open. Returns whether to keep the new value. */
    private boolean applyOption(Runnable call) {
        if (isDestroyed()) {
            return false;
        }
        return metadata == null || control(() -> {
            call.run();
            return true;
        });
    }

    /** Runs a player call and catches up with its effect. Returns false when it did, or when it failed and was reported. */
    private boolean control(BooleanSupplier call) {
        boolean done = false;
        RuntimeException failure = null;
        try {
            done = call.getAsBoolean();
        } catch (RuntimeException error) {
            failure = error;
        }
        syncPlayback(failure == null);
        requestRender();
        if (failure != null) {
            reportError(describe(failure, errorDetail()));
        }
        return done;
    }

    /** Ticks at {@link #maxFps()} from the native start until playback ends or stops. */
    private void syncPlayback(boolean report) {
        if (isDestroyed()) {
            return;
        }
        boolean active = false;
        RuntimeException failure = null;
        if (metadata != null && !playRequested) {
            try {
                VideoState state = node().videoState();
                // A playback that ended meanwhile gets one more tick, which reports the end.
                active = state.isPlaying() || (state.isEnded() && endPending);
            } catch (RuntimeException error) {
                failure = error;
            }
        }
        stopTicking();
        if (active) {
            stopTick = app().onAnimationTick(maxFps, (cx, deltaMs, ticks, timeMs) -> poll());
        }
        if (failure != null && report) {
            reportError(describe(failure, errorDetail()));
        }
    }

    private void stopTicking() {
        if (stopTick != null) {
            stopTick.run();
            stopTick = null;
        }
    }

    private void poll() {
        if (metadata == null || isDestroyed()) {
            return;
        }
        VideoState state;
        try {
            state = node().videoState();
        } catch (RuntimeException error) {
            stopTicking();
            reportError(describe(error, errorDetail()));
            return;
        }
        // Stop before the callbacks, so that one that plays again keeps its new ticks.
        if (!state.isPlaying()) {
            stopTicking();
        }
        if (state.hasError()) {
            stopTicking();
            endPending = false;
            String detail = errorDetail();
            reportError(new IllegalStateException(detail.isEmpty() ? "video playback failed" : detail));
            return;
        }
        // Painting shows the frame that is due.
        if (state.isPlaying() || state.isEnded()) {
            requestRender();
        }
        boolean ended = state.isEnded() && endPending;
        if (ended) {
            endPending = false;
        }
        long open = opens;
        emit(onTimeUpdate, state.currentTimeSeconds());
        if (ended && open == opens && !isDestroyed() && !isPlaying()) {
            run(onEnd);
        }
    }

    // ---- callbacks --------------------------------------------------------------------------------------------------

    /** Runs with the metadata after a source opened. */
    public VideoRenderable onReady(Consumer<VideoInfo> handler) {
        onReady = handler;
        return this;
    }

    /** Runs when opening, controlling, or playing the source fails. */
    public VideoRenderable onError(Consumer<Throwable> handler) {
        onError = handler;
        return this;
    }

    /** Runs when playback reaches the end; not while looping. */
    public VideoRenderable onEnd(Runnable handler) {
        onEnd = handler;
        return this;
    }

    public VideoRenderable onPlay(Runnable handler) {
        onPlay = handler;
        return this;
    }

    public VideoRenderable onPause(Runnable handler) {
        onPause = handler;
        return this;
    }

    /** Runs with the new position in seconds after {@link #seek(double)}. */
    public VideoRenderable onSeek(DoubleConsumer handler) {
        onSeek = handler;
        return this;
    }

    /** Runs with the position in seconds at {@link #maxFps()} while playing, and after a pause or seek. */
    public VideoRenderable onTimeUpdate(DoubleConsumer handler) {
        onTimeUpdate = handler;
        return this;
    }

    private static void run(Runnable handler) {
        if (handler != null) {
            handler.run();
        }
    }

    private static void emit(DoubleConsumer handler, double value) {
        if (handler != null) {
            handler.accept(value);
        }
    }

    private void reportError(Throwable error) {
        lastError = Objects.requireNonNullElse(error.getMessage(), error.toString());
        if (onError != null) {
            onError.accept(error);
        }
    }

    private String errorDetail() {
        try {
            return isDestroyed() ? "" : node().videoError();
        } catch (RuntimeException error) {
            return "";
        }
    }

    /** {@code error}, with the native detail in its message if that lacks it. */
    private static Throwable describe(RuntimeException error, String detail) {
        String message = Objects.requireNonNullElse(error.getMessage(), error.toString());
        return detail.isEmpty() || message.contains(detail) ? error
                : new IllegalStateException(message + ": " + detail, error);
    }

    @Override
    protected void onDestroy() {
        // Closing the node closes its player.
        stopTicking();
        opens++;
        metadata = null;
        playRequested = false;
        endPending = false;
        onReady = null;
        onError = null;
        onEnd = null;
        onPlay = null;
        onPause = null;
        onSeek = null;
        onTimeUpdate = null;
    }
}
