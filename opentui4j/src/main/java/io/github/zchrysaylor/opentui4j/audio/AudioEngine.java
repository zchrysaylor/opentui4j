package io.github.zchrysaylor.opentui4j.audio;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtHandle;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Decodes sounds and mixes up to 32 voices at 48 kHz. After {@link #start()} the default playback device's own thread
 * mixes; after {@link #startNoDevice()} only {@link #mix} does, and no device opens.
 *
 * <p>Like everything a {@link Context} owns, an engine must be used only on the Context's thread. Closing the Context
 * also stops the engine and frees its sounds. Volumes are gains from 0 to 4, where 1 leaves a sound unchanged.
 */
public final class AudioEngine implements AutoCloseable {
    /** The rate {@link #mix} produces frames at, in frames per second. */
    public static final int SAMPLE_RATE = 48_000;

    /** A decoded sound, valid until its engine closes. */
    public record SoundId(int value) {}

    /** One playing sound. It ends with the sound or when stopped, and never names a later voice. */
    public record VoiceId(int value) {}

    private final Context context;
    private final MemorySegment handle;
    private MemorySegment mixBuffer = MemorySegment.NULL;
    private boolean closed;

    private AudioEngine(Context context, MemorySegment handle) {
        this.context = context;
        this.handle = handle;
    }

    /** Creates a stopped engine. No device opens until {@link #start()}. */
    public static AudioEngine create(Context context) {
        // Closing the Context destroys the engine without telling this object, so the handle is garbage collected.
        MemorySegment handle = Arena.ofAuto().allocate(OtHandle.LAYOUT);
        OpenTuiException.check("ot_audio_create", OpenTuiSymbols.ot_audio_create(context.raw(), handle));
        return new AudioEngine(context, handle);
    }

    private MemorySegment ctx() {
        if (closed) {
            throw OpenTuiException.usage("AudioEngine is closed");
        }
        return context.raw();
    }

    public Context context() {
        return context;
    }

    /** Whether the engine or its Context is closed. */
    public boolean isClosed() {
        return closed || context.isClosed();
    }

    /** Starts or resumes playback on the default device. */
    public void start() {
        OpenTuiException.check("ot_audio_start", OpenTuiSymbols.ot_audio_start(ctx(), handle, 0));
    }

    /** Starts or resumes without a device: {@link #mix} produces the output. Stop first if a device plays. */
    public void startNoDevice() {
        OpenTuiException.check("ot_audio_start",
                OpenTuiSymbols.ot_audio_start(ctx(), handle, OpenTuiConstants.OT_AUDIO_START_NO_DEVICE));
    }

    /** Silences the engine and releases its device. */
    public void stop() {
        OpenTuiException.check("ot_audio_stop", OpenTuiSymbols.ot_audio_stop(ctx(), handle));
    }

    /** Decodes a whole WAV, MP3, or FLAC file. */
    public SoundId load(byte[] bytes) {
        MemorySegment ctx = ctx();
        try (Arena arena = Arena.ofConfined()) {
            // One spare byte keeps the pointer valid for empty input, which native code rejects.
            MemorySegment data = arena.allocate(bytes.length + 1L);
            MemorySegment.copy(bytes, 0, data, ValueLayout.JAVA_BYTE, 0, bytes.length);
            MemorySegment sound = arena.allocate(ValueLayout.JAVA_INT);
            OpenTuiException.check("ot_audio_load",
                    OpenTuiSymbols.ot_audio_load(ctx, handle, data, bytes.length, sound));
            return new SoundId(sound.get(ValueLayout.JAVA_INT, 0));
        }
    }

    /** Reads and decodes a WAV, MP3, or FLAC file. */
    public SoundId loadFile(Path path) throws IOException {
        return load(Files.readAllBytes(path));
    }

    /** Plays a sound from its start at unchanged volume. */
    public VoiceId play(SoundId sound) {
        return play(sound, 1f);
    }

    /** Plays a sound from its start. */
    public VoiceId play(SoundId sound, float volume) {
        MemorySegment ctx = ctx();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment voice = arena.allocate(ValueLayout.JAVA_INT);
            OpenTuiException.check("ot_audio_play",
                    OpenTuiSymbols.ot_audio_play(ctx, handle, sound.value(), volume, voice));
            return new VoiceId(voice.get(ValueLayout.JAVA_INT, 0));
        }
    }

    /** Stops a voice. Fails with {@code STALE_HANDLE} if it already ended. */
    public void stopVoice(VoiceId voice) {
        OpenTuiException.check("ot_audio_stop_voice",
                OpenTuiSymbols.ot_audio_stop_voice(ctx(), handle, voice.value()));
    }

    /** Sets the volume of the whole mix. */
    public void setVolume(float volume) {
        OpenTuiException.check("ot_audio_set_volume", OpenTuiSymbols.ot_audio_set_volume(ctx(), handle, volume));
    }

    /**
     * Writes the next {@code frameCount} frames of 1 or 2 interleaved channels to the start of
     * {@code interleavedOut}: the mix after {@link #startNoDevice()}, or silence while stopped. Fails while a device
     * plays.
     */
    public void mix(float[] interleavedOut, int frameCount, int channels) {
        MemorySegment ctx = ctx();
        if (channels != 1 && channels != 2) {
            throw new IllegalArgumentException("channels must be 1 or 2, got " + channels);
        }
        int samples = Math.multiplyExact(frameCount, channels);
        Objects.checkFromIndexSize(0, samples, interleavedOut.length);
        long byteSize = Math.max(4L, samples * 4L);
        if (mixBuffer.byteSize() < byteSize) {
            mixBuffer = Arena.ofAuto().allocate(byteSize, 4);
        }
        OpenTuiException.check("ot_audio_mix",
                OpenTuiSymbols.ot_audio_mix(ctx, handle, mixBuffer, frameCount, channels));
        if (samples > 0) {
            MemorySegment.copy(mixBuffer, ValueLayout.JAVA_FLOAT, 0, interleavedOut, 0, samples);
        }
    }

    /** Stops playback and frees every sound. Idempotent. */
    @Override
    public void close() {
        if (isClosed()) {
            closed = true;
            return;
        }
        MemorySegment ctx = context.raw();
        closed = true;
        int status = OpenTuiSymbols.ot_audio_destroy(ctx, handle);
        if (status != OpenTuiConstants.OT_OK) {
            System.err.println("opentui: native cleanup ot_audio_destroy failed with status " + status);
        }
    }
}
