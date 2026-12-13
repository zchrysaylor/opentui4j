package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.layout.Rect;
import io.opentui.split.SplitSnapshot;
import io.opentui.style.Color;
import io.opentui.sys.OpenTuiCallbacks;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtOutputTicket;
import io.opentui.sys.OpenTuiStructs.OtSceneCursorState;
import io.opentui.sys.OpenTuiStructs.OtSceneFrameGeometry;
import io.opentui.sys.OpenTuiStructs.OtSceneFrameOptions;
import io.opentui.sys.OpenTuiStructs.OtSceneFrameRequest;
import io.opentui.sys.OpenTuiStructs.OtScenePaintSlot;
import io.opentui.sys.OpenTuiStructs.OtSceneStats;
import io.opentui.sys.OpenTuiStructs.OtSessionCapabilities;
import io.opentui.sys.OpenTuiStructs.OtSessionControlOptions;
import io.opentui.sys.OpenTuiStructs.OtSessionCursorUpdate;
import io.opentui.sys.OpenTuiStructs.OtSessionOptions;
import io.opentui.sys.OpenTuiStructs.OtSessionPumpResult;
import io.opentui.sys.OpenTuiStructs.OtSessionRendererEnvOptions;
import io.opentui.sys.OpenTuiStructs.OtSessionRendererState;
import io.opentui.sys.OpenTuiStructs.OtSessionTerminalOptions;
import io.opentui.sys.OpenTuiStructs.OtSplitControl;
import io.opentui.sys.OpenTuiStructs.OtSplitSnapshot;
import io.opentui.sys.OpenTuiSymbols;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.Consumer;

/**
 * An ordered output queue, terminal state, renderer, and scene within a {@link Context}.
 *
 * <p>Graceful shutdown is {@link #closeSession()}, then pumping and delivering output until
 * {@link PumpResult.Kind#CLOSED}. {@link #close()} destroys the native Session, cancelling outstanding work if it is
 * still busy; it cannot restore a terminal.
 */
public final class Session extends NativeResource {
    /** The work budget {@link #pump(long)} passes, as the Rust host does. */
    public static final int DEFAULT_PUMP_BUDGET = 64;

    private Session(Context context, MemorySegment handle) {
        super(context, handle);
    }

    public static Session create(Context context) {
        return create(context, SessionOptions.DEFAULT);
    }

    public static Session create(Context context, SessionOptions options) {
        Objects.requireNonNull(options, "options");
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSessionOptions.allocate(arena);
            raw.set(Native.U32, OtSessionOptions.CHUNK_SIZE_OFFSET, options.chunkSize());
            raw.set(Native.U32, OtSessionOptions.SPAN_CAPACITY_OFFSET, options.spanCapacity());
            raw.set(Native.U64, OtSessionOptions.MAX_BYTES_OFFSET, options.maxBytes());
            raw.set(Native.U32, OtSessionOptions.CONTROL_CAPACITY_OFFSET, options.controlCapacity());
            OpenTuiException.check("ot_session_create", OpenTuiSymbols.ot_session_create(context.raw(), raw, handle));
        }
        return new Session(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        int status = OpenTuiSymbols.ot_session_destroy(ctx, handle);
        if (status == OpenTuiConstants.OT_CONTEXT_BUSY) {
            // Pending output or an unrestored terminal blocks destruction; cancellation is the fallback.
            Native.cleanup("ot_session_cancel", OpenTuiSymbols.ot_session_cancel(ctx, handle));
            Native.cleanup("ot_session_destroy", OpenTuiSymbols.ot_session_destroy(ctx, handle));
        } else {
            Native.cleanup("ot_session_destroy", status);
        }
    }

    // ---- renderer and terminal -------------------------------------------------------------------------------------

    /** Attaches a renderer with no environment hints. */
    public void attachRenderer(int width, int height, RemoteMode remote) {
        attachRenderer(width, height, remote, Map.of());
    }

    /**
     * Attaches a renderer of {@code width} by {@code height} cells. No terminal output or setup happens yet.
     * {@code environment} supplies terminal hints such as {@code TERM} and {@code COLORTERM}; native code never reads
     * the process environment. Entries are encoded as {@code [u32 keyLen][u32 valLen][key][value]}, little-endian.
     */
    public void attachRenderer(int width, int height, RemoteMode remote, Map<String, String> environment) {
        final String operation = "ot_session_attach_renderer_with_env";
        if (environment.size() > OpenTuiConstants.OT_SESSION_ENV_ENTRIES_MAX) {
            throw new OpenTuiException(operation, OpenTuiConstants.OT_INVALID_ARGUMENT);
        }
        List<byte[][]> entries = new ArrayList<>(environment.size());
        long total = 0;
        for (Map.Entry<String, String> entry : environment.entrySet()) {
            byte[] key = Native.utf8(entry.getKey());
            byte[] value = Native.utf8(entry.getValue());
            total += 8L + key.length + value.length;
            entries.add(new byte[][] {key, value});
        }
        if (total > Integer.toUnsignedLong(OpenTuiConstants.OT_SESSION_ENV_BYTES_MAX)) {
            throw new OpenTuiException(operation, OpenTuiConstants.OT_INVALID_ARGUMENT);
        }
        ByteBuffer encoded = ByteBuffer.allocate((int) total).order(ByteOrder.LITTLE_ENDIAN);
        for (byte[][] entry : entries) {
            encoded.putInt(entry[0].length).putInt(entry[1].length).put(entry[0]).put(entry[1]);
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment options = OtSessionRendererEnvOptions.allocate(arena);
            options.set(Native.U32, OtSessionRendererEnvOptions.WIDTH_OFFSET, width);
            options.set(Native.U32, OtSessionRendererEnvOptions.HEIGHT_OFFSET, height);
            options.set(Native.U32, OtSessionRendererEnvOptions.REMOTE_MODE_OFFSET, remote.raw());
            options.set(Native.U32, OtSessionRendererEnvOptions.ENTRY_COUNT_OFFSET, entries.size());
            options.set(Native.U32, OtSessionRendererEnvOptions.BYTE_COUNT_OFFSET, (int) total);
            MemorySegment bytes = Native.bytes(arena, encoded.array());
            OpenTuiException.check(operation,
                    OpenTuiSymbols.ot_session_attach_renderer_with_env(ctx(), h(), options, bytes));
        }
    }

    /** Requests terminal setup. Pump and deliver output until {@link TerminalState#ACTIVE} before the first frame. */
    public void setupTerminal(TerminalOptions options) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSessionTerminalOptions.allocate(arena);
            raw.set(Native.U32, OtSessionTerminalOptions.FLAGS_OFFSET, options.flags());
            raw.set(Native.U32, OtSessionTerminalOptions.KITTY_KEYBOARD_FLAGS_OFFSET, options.kittyKeyboard().bits());
            OpenTuiException.check("ot_session_setup_terminal", OpenTuiSymbols.ot_session_setup_terminal(ctx(), h(), raw));
        }
    }

    public void resize(int width, int height) {
        OpenTuiException.check("ot_session_resize_renderer",
                OpenTuiSymbols.ot_session_resize_renderer(ctx(), h(), width, height));
    }

    /** Requests suspension, for example before stopping the process on Ctrl-Z. Pump until suspended. */
    public void suspendTerminal() {
        OpenTuiException.check("ot_session_suspend", OpenTuiSymbols.ot_session_suspend(ctx(), h()));
    }

    /** Requests resumption with the original setup options. Pump until active, then paint a new frame. */
    public void resumeTerminal() {
        OpenTuiException.check("ot_session_resume", OpenTuiSymbols.ot_session_resume(ctx(), h()));
    }

    /** Stops new writes ({@code ot_session_close}). Keep pumping and delivering until closed to restore the terminal. */
    public void closeSession() {
        OpenTuiException.check("ot_session_close", OpenTuiSymbols.ot_session_close(ctx(), h()));
    }

    /** Discards pending output after the transport is gone. Does not restore the terminal. */
    public void cancel() {
        OpenTuiException.check("ot_session_cancel", OpenTuiSymbols.ot_session_cancel(ctx(), h()));
    }

    /** Closes if needed, then discards output queued before the close except a copy in flight. */
    public void dropOutput() {
        OpenTuiException.check("ot_session_drop_output", OpenTuiSymbols.ot_session_drop_output(ctx(), h()));
    }

    // ---- pumping and output ----------------------------------------------------------------------------------------

    /** Does bounded native work with {@link #DEFAULT_PUMP_BUDGET}. {@code nowNs} must never go backwards. */
    public PumpResult pump(long nowNs) {
        return pump(nowNs, DEFAULT_PUMP_BUDGET);
    }

    public PumpResult pump(long nowNs, int workBudget) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = OtSessionPumpResult.allocate(arena);
            OpenTuiException.check("ot_session_pump", OpenTuiSymbols.ot_session_pump(ctx(), h(), nowNs, workBudget, result));
            return PumpResult.fromRaw("ot_session_pump", result.get(Native.U32, OtSessionPumpResult.STATUS_OFFSET),
                    result.get(Native.U64, OtSessionPumpResult.DEADLINE_NS_OFFSET));
        }
    }

    /** Process-exit fallback: one restoration step without cursor-settle waits. */
    public PumpResult pumpExit() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment status = Native.u32Out(arena);
            OpenTuiException.check("ot_session_pump_exit", OpenTuiSymbols.ot_session_pump_exit(ctx(), h(), status));
            return PumpResult.fromRaw("ot_session_pump_exit", Native.u32(status), 0);
        }
    }

    /** Copies all bytes into the queue, or rejects the whole write. */
    public void write(byte[] bytes) {
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_session_write",
                    OpenTuiSymbols.ot_session_write(ctx(), h(), Native.bytes(arena, bytes), bytes.length));
        }
    }

    /** The largest ordinary write an empty queue accepts. */
    public long writeLimit() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_LONG);
            OpenTuiException.check("ot_session_get_write_limit", OpenTuiSymbols.ot_session_get_write_limit(ctx(), h(), out));
            return out.get(ValueLayout.JAVA_LONG, 0);
        }
    }

    /**
     * Passes queued bytes to {@code writer} through {@code ot_session_drain_output}. Returns the bytes delivered. An
     * {@link InterruptedIOException} counts as backpressure; any other exception stops the transport and is rethrown
     * here after the native call returns ({@link IOException}s wrapped in {@link UncheckedIOException}).
     */
    public int drainOutput(OutputWriter writer, int maxBytes) {
        Objects.requireNonNull(writer, "writer");
        Throwable[] failure = new Throwable[1];
        int status;
        int written;
        try (Arena arena = Arena.ofConfined()) {
            byte[][] scratch = {new byte[0]};
            MemorySegment stub = OpenTuiCallbacks.outputWriteStub((userData, bytes, count) -> {
                if (failure[0] != null) {
                    return -1L;
                }
                try {
                    if (scratch[0].length < count) {
                        scratch[0] = new byte[count];
                    }
                    if (count > 0) {
                        MemorySegment.copy(bytes, Native.U8, 0, scratch[0], 0, count);
                    }
                    int delivered = writer.write(scratch[0], 0, count);
                    return Math.max(0, Math.min(delivered, count));
                } catch (InterruptedIOException backpressure) {
                    return 0L;
                } catch (Throwable error) {
                    failure[0] = error;
                    return -1L;
                }
            }, arena);
            MemorySegment out = Native.u32Out(arena);
            status = OpenTuiSymbols.ot_session_drain_output(ctx(), h(), maxBytes, out, MemorySegment.NULL, stub);
            written = Native.u32(out);
        }
        if (failure[0] != null) {
            Throwable error = failure[0];
            if (error instanceof IOException io) {
                throw new UncheckedIOException(io);
            }
            if (error instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (error instanceof Error fatal) {
                throw fatal;
            }
            throw new RuntimeException(error);
        }
        OpenTuiException.check("ot_session_drain_output", status);
        return written;
    }

    /** Drains up to {@code maxBytes} of queued output into a byte array, for headless hosts and tests. */
    public byte[] drainOutputBytes(int maxBytes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        drainOutput((bytes, offset, length) -> {
            out.write(bytes, offset, length);
            return length;
        }, maxBytes);
        return out.toByteArray();
    }

    /**
     * Copies queued output into {@code dest}. Deliver all {@code ticket.length()} bytes, then complete the ticket. Only
     * one ticket can be outstanding. Returns {@code null} when nothing is queued.
     */
    public OutputTicket copyOutput(byte[] dest) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment buffer = arena.allocate(Math.max(1, dest.length), 8);
            MemorySegment ticket = OtOutputTicket.allocate(Arena.ofAuto());
            OpenTuiException.check("ot_session_read_output",
                    OpenTuiSymbols.ot_session_read_output(ctx(), h(), buffer, dest.length, ticket));
            OutputTicket result = new OutputTicket(ticket);
            if (result.isEmpty()) {
                return null;
            }
            MemorySegment.copy(buffer, Native.U8, 0, dest, 0, Math.min(result.length(), dest.length));
            return result;
        }
    }

    /** Records delivery of a copied ticket, or a transport failure, which stops output without replay. */
    public void completeOutput(OutputTicket ticket, boolean delivered) {
        if (ticket.isCompleted()) {
            throw OpenTuiException.usage("output ticket already completed");
        }
        OpenTuiException.check("ot_session_complete_output",
                OpenTuiSymbols.ot_session_complete_output(ctx(), h(), ticket.raw, Native.bool(delivered)));
        ticket.markCompleted();
    }

    /**
     * Writes up to {@code maxBytes} queued bytes directly to process stdout through Context I/O
     * ({@code ot_session_drain_stdout}), with no upcall or Java-side copy. Returns the bytes written: zero means the
     * queue is empty or closed, or a nonblocking stdout is full (retry once it is writable). A failed write throws
     * {@link OpenTuiException} with {@code OUTPUT_FAILED} and stops the transport without replay. A blocking stdout can
     * block this call. {@code maxBytes} must be at least four for Windows consoles.
     */
    public int drainStdout(int maxBytes) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = Native.u32Out(arena);
            OpenTuiException.check("ot_session_drain_stdout", OpenTuiSymbols.ot_session_drain_stdout(ctx(), h(), maxBytes, out));
            return Native.u32(out);
        }
    }

    // ---- state queries ---------------------------------------------------------------------------------------------

    public SessionState sessionState() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = Native.u32Out(arena);
            OpenTuiException.check("ot_session_get_state", OpenTuiSymbols.ot_session_get_state(ctx(), h(), out));
            return SessionState.fromRaw(Native.u32(out));
        }
    }

    public TerminalState terminalState() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = Native.u32Out(arena);
            OpenTuiException.check("ot_session_get_terminal_state",
                    OpenTuiSymbols.ot_session_get_terminal_state(ctx(), h(), out));
            return TerminalState.fromRaw(Native.u32(out));
        }
    }

    public Capabilities capabilities() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSessionCapabilities.allocate(arena);
            OpenTuiException.check("ot_session_get_capabilities", OpenTuiSymbols.ot_session_get_capabilities(ctx(), h(), raw));
            int nameCapacity = (int) (OtSessionCapabilities.TERM_VERSION_OFFSET - OtSessionCapabilities.TERM_NAME_OFFSET);
            int versionCapacity = OtSessionCapabilities.SIZE - (int) OtSessionCapabilities.TERM_VERSION_OFFSET;
            int osc52 = raw.get(Native.U32, OtSessionCapabilities.OSC52_SUPPORT_OFFSET);
            return new Capabilities(
                    new CapabilityFlags(raw.get(Native.U32, OtSessionCapabilities.FLAGS_OFFSET)),
                    WidthMethod.fromRaw(raw.get(Native.U32, OtSessionCapabilities.WIDTH_METHOD_OFFSET)),
                    Multiplexer.fromRaw(raw.get(Native.U32, OtSessionCapabilities.MULTIPLEXER_OFFSET)),
                    ImageProtocol.fromRaw(raw.get(Native.U32, OtSessionCapabilities.IMAGE_PROTOCOL_OFFSET)),
                    osc52 == 1 ? Boolean.TRUE : osc52 == 2 ? Boolean.FALSE : null,
                    new KittyKeyboard(raw.get(Native.U32, OtSessionCapabilities.KITTY_KEYBOARD_FLAGS_OFFSET)),
                    Native.string(raw, OtSessionCapabilities.TERM_NAME_OFFSET,
                            Math.min(raw.get(Native.U32, OtSessionCapabilities.TERM_NAME_LEN_OFFSET), nameCapacity)),
                    Native.string(raw, OtSessionCapabilities.TERM_VERSION_OFFSET,
                            Math.min(raw.get(Native.U32, OtSessionCapabilities.TERM_VERSION_LEN_OFFSET), versionCapacity)),
                    raw.get(Native.U32, OtSessionCapabilities.TERM_FROM_XTVERSION_OFFSET) != 0);
        }
    }

    public RendererState rendererState() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSessionRendererState.allocate(arena);
            OpenTuiException.check("ot_session_get_renderer_state",
                    OpenTuiSymbols.ot_session_get_renderer_state(ctx(), h(), raw));
            return new RendererState(
                    raw.get(Native.U32, OtSessionRendererState.WIDTH_OFFSET),
                    raw.get(Native.U32, OtSessionRendererState.HEIGHT_OFFSET),
                    raw.get(Native.U64, OtSessionRendererState.FRAME_COUNT_OFFSET),
                    raw.get(Native.U32, OtSessionRendererState.FRAME_PENDING_OFFSET) != 0,
                    raw.get(Native.U32, OtSessionRendererState.IMAGE_UPLOADS_PENDING_OFFSET),
                    raw.get(Native.U32, OtSessionRendererState.DROPPED_FRAMES_OFFSET),
                    raw.get(Native.U32, OtSessionRendererState.DROPPED_FRAME_BYTES_OFFSET));
        }
    }

    public FrameStats stats() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSceneStats.allocate(arena);
            OpenTuiException.check("ot_scene_get_stats", OpenTuiSymbols.ot_scene_get_stats(ctx(), h(), raw));
            return new FrameStats(
                    raw.get(Native.F64, OtSceneStats.LAST_FRAME_TIME_OFFSET),
                    raw.get(Native.F64, OtSceneStats.AVERAGE_FRAME_TIME_OFFSET),
                    raw.get(Native.U32, OtSceneStats.RENDER_TIME_VALID_OFFSET) != 0
                            ? OptionalDouble.of(raw.get(Native.F64, OtSceneStats.RENDER_TIME_OFFSET))
                            : OptionalDouble.empty(),
                    raw.get(Native.U32, OtSceneStats.STDOUT_WRITE_TIME_VALID_OFFSET) != 0
                            ? OptionalDouble.of(raw.get(Native.F64, OtSceneStats.STDOUT_WRITE_TIME_OFFSET))
                            : OptionalDouble.empty(),
                    raw.get(Native.U64, OtSceneStats.FRAME_COUNT_OFFSET),
                    raw.get(Native.U32, OtSceneStats.CELLS_UPDATED_OFFSET),
                    raw.get(Native.U32, OtSceneStats.AVERAGE_CELLS_UPDATED_OFFSET));
        }
    }

    /** The scene's cursor: one-based position and visibility. */
    public CursorPosition cursorState() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSceneCursorState.allocate(arena);
            OpenTuiException.check("ot_scene_get_cursor_state", OpenTuiSymbols.ot_scene_get_cursor_state(ctx(), h(), raw));
            return new CursorPosition(raw.get(Native.U32, OtSceneCursorState.X_OFFSET),
                    raw.get(Native.U32, OtSceneCursorState.Y_OFFSET),
                    raw.get(Native.U32, OtSceneCursorState.VISIBLE_OFFSET) != 0);
        }
    }

    // ---- terminal control ------------------------------------------------------------------------------------------

    /** Sends one {@code ot_session_control} request: an {@code OT_CONTROL_*} kind, its argument, and payload. */
    public void control(int kind, int argument, byte[] payload) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment options = OtSessionControlOptions.allocate(arena);
            options.set(Native.U32, OtSessionControlOptions.KIND_OFFSET, kind);
            options.set(Native.U32, OtSessionControlOptions.ARGUMENT_OFFSET, argument);
            OpenTuiException.check("ot_session_control",
                    OpenTuiSymbols.ot_session_control(ctx(), h(), options, Native.bytes(arena, payload), payload.length));
        }
    }

    /** One complete capability reply read from the terminal, at most 4096 bytes. */
    public void sendCapabilityResponse(byte[] reply) {
        control(OpenTuiConstants.OT_CONTROL_CAPABILITY_RESPONSE, 0, reply);
    }

    /** Window title: UTF-8 without control characters, at most 4091 bytes. */
    public void setTitle(String title) {
        control(OpenTuiConstants.OT_CONTROL_TITLE, 0, Native.utf8(title));
    }

    public void setMouseTracking(MouseTracking mode) {
        control(OpenTuiConstants.OT_CONTROL_MOUSE, mode.controlArgument(), new byte[0]);
    }

    public void setKittyKeyboard(KittyKeyboard flags) {
        control(OpenTuiConstants.OT_CONTROL_KITTY_KEYBOARD_FLAGS, flags.bits(), new byte[0]);
    }

    public void restoreModes() {
        control(OpenTuiConstants.OT_CONTROL_RESTORE_MODES, 0, new byte[0]);
    }

    public void queryPixelResolution() {
        control(OpenTuiConstants.OT_CONTROL_QUERY_PIXEL_RESOLUTION, 0, new byte[0]);
    }

    public void queryThemeColors() {
        control(OpenTuiConstants.OT_CONTROL_QUERY_THEME_COLORS, 0, new byte[0]);
    }

    public void setCursor(CursorUpdate update) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtSessionCursorUpdate.allocate(arena);
            update.encode(raw);
            control(OpenTuiConstants.OT_CONTROL_CURSOR, 0, Native.toArray(raw, OtSessionCursorUpdate.SIZE));
        }
    }

    public void resetBackground() {
        control(OpenTuiConstants.OT_CONTROL_RESET_BACKGROUND, 0, new byte[0]);
    }

    /** A bounded OSC palette query packet. */
    public void paletteQuery(byte[] packet) {
        control(OpenTuiConstants.OT_CONTROL_PALETTE_QUERY, 0, packet);
    }

    /** Sets the {@code OT_SCENE_DEBUG_*} switches. The session needs a root node and no frame in progress. */
    public void setDebugFlags(int flags) {
        OpenTuiException.check("ot_scene_set_debug_flags", OpenTuiSymbols.ot_scene_set_debug_flags(ctx(), h(), flags));
    }

    /** Shows native frame statistics in a corner of the screen, or hides them. */
    public void setDebugOverlay(boolean enabled, Corner corner) {
        OpenTuiException.check("ot_session_set_debug_overlay",
                OpenTuiSymbols.ot_session_set_debug_overlay(ctx(), h(), Native.bool(enabled), corner.ordinal()));
    }

    /** Sets the terminal's size in cells and pixels, for images. All four positive, or all zero to forget. */
    public void setImageResolution(int columns, int rows, int pixelWidth, int pixelHeight) {
        OpenTuiException.check("ot_session_set_image_resolution",
                OpenTuiSymbols.ot_session_set_image_resolution(ctx(), h(), columns, rows, pixelWidth, pixelHeight));
    }

    /** Writes a clipboard selection through the terminal (OSC 52). Returns {@code false} without support. */
    public boolean setClipboard(ClipboardSelection selection, byte[] text) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment written = Native.u32Out(arena);
            OpenTuiException.check("ot_session_clipboard", OpenTuiSymbols.ot_session_clipboard(
                    ctx(), h(), selection.raw(), Native.bytes(arena, text), text.length, written));
            return Native.u32(written) != 0;
        }
    }

    /** Sends a desktop notification; {@code title} may be {@code null}. Returns {@code false} without support. */
    public boolean notify(String message, String title) {
        try (Arena arena = Arena.ofConfined()) {
            byte[] body = Native.utf8(message);
            byte[] heading = title == null ? null : Native.utf8(title);
            MemorySegment written = Native.u32Out(arena);
            OpenTuiException.check("ot_session_notification", OpenTuiSymbols.ot_session_notification(ctx(), h(),
                    Native.bytes(arena, body), body.length,
                    heading == null ? MemorySegment.NULL : Native.bytes(arena, heading),
                    heading == null ? 0 : heading.length, written));
            return Native.u32(written) != 0;
        }
    }

    // ---- input feeding (for the input parser) ----------------------------------------------------------------------

    /** Sets the {@code OT_INPUT_EXPECT_*} flags: the replies the host waits for. */
    public void inputExpect(int flags) {
        OpenTuiException.check("ot_session_input_expect", OpenTuiSymbols.ot_session_input_expect(ctx(), h(), flags));
    }

    /**
     * Parses terminal input that arrived at {@code nowNs} into caller-owned {@code ot_input_event} records and
     * payload, writing the {@code ot_input_drain} record to {@code outResult}.
     */
    public void inputFeed(byte[] bytes, int offset, int length, long nowNs, MemorySegment eventsBuf, int maxEvents,
            MemorySegment payloadBuf, int payloadCap, MemorySegment outResult) {
        Objects.checkFromIndexSize(offset, length, bytes.length);
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_session_input_feed", OpenTuiSymbols.ot_session_input_feed(ctx(), h(),
                    Native.bytes(arena, bytes, offset, length), length, nowNs, eventsBuf, maxEvents, payloadBuf,
                    payloadCap, outResult));
        }
    }

    /** As {@link #inputFeed(byte[], int, int, long, MemorySegment, int, MemorySegment, int, MemorySegment)} with bytes in native memory. */
    public void inputFeed(MemorySegment bytes, int length, long nowNs, MemorySegment eventsBuf, int maxEvents,
            MemorySegment payloadBuf, int payloadCap, MemorySegment outResult) {
        OpenTuiException.check("ot_session_input_feed", OpenTuiSymbols.ot_session_input_feed(ctx(), h(), bytes,
                length, nowNs, eventsBuf, maxEvents, payloadBuf, payloadCap, outResult));
    }

    /** Drops a partial input unit and the mouse button state; flags are {@code OT_INPUT_RESET_*}. */
    public void inputReset(int flags) {
        OpenTuiException.check("ot_session_input_reset", OpenTuiSymbols.ot_session_input_reset(ctx(), h(), flags));
    }

    // ---- scene -----------------------------------------------------------------------------------------------------

    /** Paints the scene without host hooks and keeps the result as a {@link Draft}. */
    public Draft paint(Color background, boolean hitGrid, int excludedHit) {
        MemorySegment request = OtSceneFrameRequest.allocate(Arena.ofAuto());
        int status;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment bg = arena.allocate(8, 2);
            Native.color(bg, 0, background);
            status = OpenTuiSymbols.ot_scene_paint(ctx(), h(), bg, Native.bool(hitGrid), excludedHit, request);
        }
        MeasureSupport.rethrowPending();
        OpenTuiException.check("ot_scene_paint", status);
        return new Draft(this, request);
    }

    /** Paints with a transparent background, the hit grid on, and nothing excluded. */
    public Draft paint() {
        return paint(Color.TRANSPARENT, true, 0);
    }

    /**
     * Prepares and paints a frame, calling {@code handler} for every hook request in order. Hooks run between native
     * calls, before any cell is painted. An exception from the handler cancels the attempt and propagates; accepted
     * scene changes stay.
     */
    public Draft frame(FrameOptions options, Consumer<HostRequest> handler) {
        Objects.requireNonNull(handler, "handler");
        MemorySegment ctx = ctx();
        MemorySegment session = h();
        long frameId = -1;
        boolean live = false;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rawOptions = OtSceneFrameOptions.allocate(arena);
            Native.color(rawOptions, OtSceneFrameOptions.BACKGROUND_OFFSET, options.background());
            rawOptions.set(Native.U32, OtSceneFrameOptions.USE_MOUSE_OFFSET, Native.bool(options.hitGrid()));
            rawOptions.set(Native.U32, OtSceneFrameOptions.EXCLUDED_HIT_NUM_OFFSET, options.excludedHit());
            rawOptions.set(Native.U32, OtSceneFrameOptions.MAX_LAYOUT_ROUNDS_OFFSET, options.maxLayoutRounds());
            rawOptions.set(Native.U32, OtSceneFrameOptions.MAX_HOST_REQUESTS_OFFSET, options.maxHostRequests());
            rawOptions.set(Native.U32, OtSceneFrameOptions.PRESERVE_UNWRITTEN_OFFSET,
                    Native.bool(options.preserveUnwritten()));
            MemorySegment request = OtSceneFrameRequest.allocate(arena);
            MemorySegment previous = OtSceneFrameRequest.allocate(arena);
            MemorySegment geometry = OtSceneFrameGeometry.allocate(arena);
            boolean hasPrevious = false;
            Recorder recorder = new Recorder();
            boolean recorded = false;
            MemorySegment recording = MemorySegment.NULL;
            long bound = Integer.toUnsignedLong(options.maxHostRequests()) + 2;
            for (long step = 0; step <= bound; step++) {
                OtSceneFrameRequest.init(request);
                OtSceneFrameGeometry.init(geometry);
                MemorySegment recordingArg = MemorySegment.NULL;
                int recordingLength = 0;
                if (recorded) {
                    byte[] bytes = recorder.toBytes();
                    if (recording.byteSize() < bytes.length) {
                        recording = arena.allocate(Math.max(bytes.length, 2L * recording.byteSize()), 8);
                    }
                    MemorySegment.copy(bytes, 0, recording, Native.U8, 0, bytes.length);
                    recordingArg = recording;
                    recordingLength = bytes.length;
                }
                int status = OpenTuiSymbols.ot_scene_frame_step_with_geometry(ctx, session,
                        hasPrevious ? previous : MemorySegment.NULL, rawOptions, recordingArg, recordingLength,
                        request, geometry);
                MeasureSupport.rethrowPending();
                OpenTuiException.check("ot_scene_frame_step_with_geometry", status);
                frameId = request.get(Native.U64, OtSceneFrameRequest.FRAME_ID_OFFSET);
                live = true;
                recorded = false;
                int kind = request.get(Native.U32, OtSceneFrameRequest.KIND_OFFSET);
                NativeHandle node = NativeHandle.read(request, OtSceneFrameRequest.NODE_OFFSET);
                int num = request.get(Native.U32, OtSceneFrameRequest.NUM_OFFSET);
                int width = request.get(Native.U32, OtSceneFrameRequest.WIDTH_OFFSET);
                int height = request.get(Native.U32, OtSceneFrameRequest.HEIGHT_OFFSET);
                switch (kind) {
                    case OpenTuiConstants.OT_SCENE_FRAME_DONE -> {
                        MemorySegment kept = OtSceneFrameRequest.allocate(Arena.ofAuto());
                        MemorySegment.copy(request, 0, kept, 0, OtSceneFrameRequest.SIZE);
                        live = false;
                        return new Draft(this, kept);
                    }
                    case OpenTuiConstants.OT_SCENE_FRAME_UPDATE -> handler.accept(new HostRequest.Update(node, num));
                    case OpenTuiConstants.OT_SCENE_FRAME_RESIZE ->
                        handler.accept(new HostRequest.Resize(node, num, width, height));
                    case OpenTuiConstants.OT_SCENE_FRAME_LAYOUT_CHANGED ->
                        handler.accept(new HostRequest.LayoutChanged(width, height));
                    case OpenTuiConstants.OT_SCENE_FRAME_RECORD -> {
                        List<PaintSlot> slots = readSlots(arena, ctx, session, request);
                        recorder.reset();
                        handler.accept(new HostRequest.Record(slots, recorder));
                        recorded = !recorder.isEmpty();
                    }
                    case OpenTuiConstants.OT_SCENE_FRAME_SCROLL -> handler.accept(new HostRequest.Scroll(node, num));
                    default -> throw OpenTuiException.usage("native scene returned an unknown frame request " + kind);
                }
                MemorySegment.copy(request, 0, previous, 0, OtSceneFrameRequest.SIZE);
                hasPrevious = true;
            }
            throw OpenTuiException.usage("frame attempt exceeded its host request bound");
        } finally {
            if (live && !context.isClosed()) {
                // Failed steps already cancel natively, so a stale frame here is expected.
                OpenTuiSymbols.ot_scene_frame_cancel(ctx, session, frameId);
            }
        }
    }

    private static List<PaintSlot> readSlots(Arena arena, MemorySegment ctx, MemorySegment session,
            MemorySegment request) {
        MemorySegment total = Native.u32Out(arena);
        OpenTuiException.check("ot_scene_frame_get_paint_slots",
                OpenTuiSymbols.ot_scene_frame_get_paint_slots(ctx, session, request, MemorySegment.NULL, 0, total));
        int count = Native.u32(total);
        if (count == 0) {
            return List.of();
        }
        MemorySegment raw = OtScenePaintSlot.allocateArray(arena, count);
        OpenTuiException.check("ot_scene_frame_get_paint_slots",
                OpenTuiSymbols.ot_scene_frame_get_paint_slots(ctx, session, request, raw, count, total));
        int filled = Math.min(count, Native.u32(total));
        List<PaintSlot> slots = new ArrayList<>(filled);
        for (int i = 0; i < filled; i++) {
            MemorySegment slot = OtScenePaintSlot.slice(raw, i);
            slots.add(new PaintSlot(i,
                    NativeHandle.read(slot, OtScenePaintSlot.NODE_OFFSET),
                    slot.get(Native.U32, OtScenePaintSlot.NUM_OFFSET),
                    new Hooks(slot.get(Native.U32, OtScenePaintSlot.HOOKS_OFFSET)),
                    slot.get(Native.U32, OtScenePaintSlot.CLIP_X_OFFSET),
                    slot.get(Native.U32, OtScenePaintSlot.CLIP_Y_OFFSET),
                    slot.get(Native.U32, OtScenePaintSlot.CLIP_WIDTH_OFFSET),
                    slot.get(Native.U32, OtScenePaintSlot.CLIP_HEIGHT_OFFSET),
                    slot.get(Native.F32, OtScenePaintSlot.OPACITY_OFFSET),
                    Rect.fromSegment(slot.asSlice(OtScenePaintSlot.PAINT_OFFSET, 48))));
        }
        return Collections.unmodifiableList(slots);
    }

    /**
     * Submits immediate drawing without a scene draft. The frame has no scene hits.
     */
    public RenderOutcome render(boolean force) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outcome = Native.u32Out(arena);
            OpenTuiException.check("ot_session_render", OpenTuiSymbols.ot_session_render(ctx(), h(), Native.bool(force), outcome));
            return RenderOutcome.fromRaw(Native.u32(outcome));
        }
    }

    /** Copies the presented cells. Fails while a frame is in progress or its output is pending. */
    public Capture capturePresented() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment snapshot = io.opentui.sys.OpenTuiStructs.OtBufferLeaseSnapshot.allocate(arena);
            OpenTuiException.check("ot_session_acquire_buffer_lease", OpenTuiSymbols.ot_session_acquire_buffer_lease(
                    ctx(), h(), OpenTuiConstants.OT_SESSION_BUFFER_CURRENT, snapshot));
            return Capture.fromLease(ctx(), snapshot);
        }
    }

    /** The public number of the node presented at a cell from the last completed presentation, or 0 for none. */
    public int hitTest(int x, int y) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment num = Native.u32Out(arena);
            OpenTuiException.check("ot_scene_hit_test", OpenTuiSymbols.ot_scene_hit_test(ctx(), h(), x, y, num));
            return Native.u32(num);
        }
    }

    /** As {@link #hitTest(int, int)}, ignoring node {@code excludedNum}. */
    public int hitTestExcluding(int x, int y, int excludedNum) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment num = Native.u32Out(arena);
            OpenTuiException.check("ot_scene_hit_test_excluding",
                    OpenTuiSymbols.ot_scene_hit_test_excluding(ctx(), h(), x, y, excludedNum, num));
            return Native.u32(num);
        }
    }

    /** The hyperlink id stored in a presented cell, or 0; resolve it with {@link Context#linkUrl(int)}. */
    public int linkId(int x, int y) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment link = Native.u32Out(arena);
            OpenTuiException.check("ot_session_get_link_id", OpenTuiSymbols.ot_session_get_link_id(ctx(), h(), x, y, link));
            return Native.u32(link);
        }
    }

    /** Runs layout for the scene under {@code root} without painting. */
    public void measureLayout(Node root) {
        int status = OpenTuiSymbols.ot_scene_measure_layout(ctx(), h(), root.h());
        MeasureSupport.rethrowPending();
        OpenTuiException.check("ot_scene_measure_layout", status);
    }

    // ---- split footer ----------------------------------------------------------------------------------------------

    /** The most snapshots one {@link #renderSplit} call takes. */
    public static final int SPLIT_SNAPSHOTS_MAX = OpenTuiConstants.OT_SPLIT_SNAPSHOTS_MAX;

    /**
     * Appends {@code snapshots} to the scrollback above the footer and presents {@code draft} as the footer, in one
     * frame ({@code ot_session_render_split}). With a {@code null} draft only the snapshots go out; then
     * {@link RenderOutcome#PENDING} may describe an earlier submission, and no snapshot was taken.
     *
     * <p>A returned outcome consumes the draft, whatever it is; an exception leaves it live for a retry. The
     * snapshots' buffers must belong to this Session's Context and stay open for the call only.
     */
    public RenderOutcome renderSplit(Draft draft, List<SplitSnapshot> snapshots, int pinnedRenderOffset,
            boolean force) {
        final String operation = "ot_session_render_split";
        Objects.requireNonNull(snapshots, "snapshots");
        if (snapshots.size() > SPLIT_SNAPSHOTS_MAX) {
            throw new OpenTuiException(operation, OpenTuiConstants.OT_INVALID_ARGUMENT);
        }
        MemorySegment request = MemorySegment.NULL;
        if (draft != null) {
            if (draft.session() != this) {
                throw OpenTuiException.usage("the draft belongs to another Session");
            }
            request = draft.raw();
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = MemorySegment.NULL;
            if (!snapshots.isEmpty()) {
                raw = OtSplitSnapshot.allocateArray(arena, snapshots.size());
                for (int i = 0; i < snapshots.size(); i++) {
                    SplitSnapshot snapshot = snapshots.get(i);
                    Buffer buffer = snapshot.buffer();
                    if (buffer.context() != context) {
                        throw OpenTuiException.usage("a split snapshot must belong to the Session's Context");
                    }
                    MemorySegment slot = OtSplitSnapshot.slice(raw, i);
                    MemorySegment.copy(buffer.rawHandle(), 0, slot, OtSplitSnapshot.BUFFER_OFFSET, 16);
                    slot.set(Native.U32, OtSplitSnapshot.ROW_COLUMNS_OFFSET, snapshot.rowColumns());
                    slot.set(Native.U32, OtSplitSnapshot.FLAGS_OFFSET,
                            (snapshot.startOnNewLine() ? 1 : 0) | (snapshot.trailingNewline() ? 2 : 0));
                }
            }
            MemorySegment outcome = Native.u32Out(arena);
            OpenTuiException.check(operation, OpenTuiSymbols.ot_session_render_split(ctx(), h(), request, raw,
                    snapshots.size(), pinnedRenderOffset, Native.bool(force), outcome));
            if (draft != null) {
                draft.consume();
            }
            return RenderOutcome.fromRaw(Native.u32(outcome));
        }
    }

    /**
     * Runs a split scrollback command ({@code ot_session_split_control}) and returns its row offset. Commands and
     * their arguments are {@link io.opentui.split.SplitControl}'s; unused arguments are zero, at most six.
     */
    public int splitControl(int command, int... args) {
        if (args.length > 6) {
            throw new OpenTuiException("ot_session_split_control", OpenTuiConstants.OT_INVALID_ARGUMENT);
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment control = OtSplitControl.allocate(arena);
            control.set(Native.U32, OtSplitControl.COMMAND_OFFSET, command);
            for (int i = 0; i < args.length; i++) {
                control.set(Native.U32, OtSplitControl.ARGUMENTS_OFFSET + 4L * i, args[i]);
            }
            MemorySegment offset = Native.u32Out(arena);
            OpenTuiException.check("ot_session_split_control",
                    OpenTuiSymbols.ot_session_split_control(ctx(), h(), control, offset));
            return Native.u32(offset);
        }
    }

    /**
     * Changes the screen mode and the renderer size together, writing {@code trailingOutput} after the mode change
     * ({@code ot_session_set_screen}). The mode packet and the output must fit in 4096 bytes.
     */
    public void setScreen(boolean alternate, int width, int height, byte[] trailingOutput) {
        byte[] bytes = trailingOutput == null ? new byte[0] : trailingOutput;
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_session_set_screen", OpenTuiSymbols.ot_session_set_screen(ctx(), h(),
                    Native.bool(alternate), width, height, Native.bytes(arena, bytes), bytes.length));
        }
    }

    /** Copies a parent Session's detected terminal state, such as its width method, into this detached one. */
    public void syncDetached(Session parent) {
        Objects.requireNonNull(parent, "parent");
        OpenTuiException.check("ot_session_sync_detached",
                OpenTuiSymbols.ot_session_sync_detached(ctx(), h(), parent.h()));
    }
}
