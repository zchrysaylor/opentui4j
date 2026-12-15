package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.io.ByteArrayOutputStream;
import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The host clipboard (Wayland or X11, macOS, or Win32) of the machine the process runs on. Operations run on native
 * worker threads; {@link #poll(Operation)} collects their outcomes on the Context's thread. One service per Context.
 */
public final class ClipboardService implements AutoCloseable {
    /** A started operation; poll it until it has an outcome, or cancel it. */
    public record Operation(MemorySegment handle) {}

    private static final String[] START_ERRORS = {
        "",
        "the clipboard service is invalid",
        "the clipboard service is shutting down",
        "too many clipboard operations are in progress",
        "invalid clipboard operation",
        "out of memory for a clipboard operation",
    };

    private final Context context;
    private final int maxImagePixels;
    private final int maxConversionBytes;
    private final List<MemorySegment> retired = new ArrayList<>();
    private boolean active;
    private boolean closed;

    private ClipboardService(Context context, int maxImagePixels, int maxConversionBytes) {
        this.context = context;
        this.maxImagePixels = maxImagePixels;
        this.maxConversionBytes = maxConversionBytes;
        context.register(this);
    }

    public static ClipboardService create(Context context) {
        return create(context, 16, 16, 64 * 1024 * 1024, 512 * 1024 * 1024);
    }

    public static ClipboardService create(Context context, int maxOperations, int maxProviderTransfers,
            int maxImagePixels, int maxConversionBytes) {
        int created = OpenTuiSymbols.ot_clipboard_service_create(context.raw(), maxOperations, maxProviderTransfers,
                MemorySegment.NULL, 0);
        if (created != 0) {
            throw OpenTuiException.usage("the Context already has a clipboard service, or it could not start");
        }
        return new ClipboardService(context, maxImagePixels, maxConversionBytes);
    }

    private MemorySegment ctx() {
        if (closed) {
            throw OpenTuiException.usage("ClipboardService is closed");
        }
        return context.raw();
    }

    private static Operation started(byte status, MemorySegment handle) {
        if (status == OpenTuiConstants.OT_CLIPBOARD_START_OK) {
            return new Operation(handle);
        }
        int index = Byte.toUnsignedInt(status);
        throw OpenTuiException.usage("opentui: " + (index < START_ERRORS.length ? START_ERRORS[index] : START_ERRORS[1]));
    }

    private static int millis(Duration timeout) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, timeout.toMillis()));
    }

    /** Reads the first available of {@code mimeTypes}, at most {@code maxBytes}. */
    public Operation read(List<String> mimeTypes, ClipboardSelection selection, int maxBytes, Duration timeout) {
        if (mimeTypes.isEmpty()) {
            throw OpenTuiException.usage("a clipboard read needs at least one type");
        }
        ByteArrayOutputStream request = new ByteArrayOutputStream();
        request.writeBytes(le(mimeTypes.size()));
        for (String type : mimeTypes) {
            byte[] bytes = Native.utf8(type);
            request.writeBytes(le(bytes.length));
            request.writeBytes(bytes);
        }
        byte[] encoded = request.toByteArray();
        MemorySegment handle = Native.newHandle();
        return Native.withBytes(context, encoded, (allocator, bytes, length) -> started(
                OpenTuiSymbols.ot_clipboard_read_operation_start(ctx(), bytes, length, (byte) selection.raw(), maxBytes,
                        maxImagePixels, maxConversionBytes, millis(timeout), handle), handle));
    }

    private static byte[] le(int value) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array();
    }

    public Operation writeText(String text, ClipboardSelection selection, Duration timeout) {
        MemorySegment handle = Native.newHandle();
        return Native.withBytes(context, Native.utf8(text), (allocator, bytes, length) -> started(
                OpenTuiSymbols.ot_clipboard_write_operation_start(ctx(), bytes, length, (byte) selection.raw(),
                        millis(timeout), handle), handle));
    }

    public Operation clear(ClipboardSelection selection, Duration timeout) {
        MemorySegment handle = Native.newHandle();
        byte status = OpenTuiSymbols.ot_clipboard_clear_operation_start(ctx(), (byte) selection.raw(),
                millis(timeout), handle);
        return started(status, handle);
    }

    /** The operation's outcome, releasing it, or {@code null} while it is pending. */
    public ClipboardOutcome poll(Operation operation) {
        MemorySegment ctx = ctx();
        MemorySegment handle = operation.handle();
        int status = Byte.toUnsignedInt(OpenTuiSymbols.ot_clipboard_operation_poll(ctx, handle));
        ClipboardOutcome outcome;
        if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_PENDING) {
            return null;
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_READ) {
            byte[] mime = copy(handle, Kind.MIME);
            byte[] data = copy(handle, Kind.DATA);
            outcome = mime != null && data != null
                    ? new ClipboardOutcome.Read(Native.string(mime), data)
                    : new ClipboardOutcome.Failed(0, "could not copy the clipboard data");
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_EMPTY) {
            outcome = new ClipboardOutcome.Empty();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_WRITTEN) {
            outcome = new ClipboardOutcome.Written();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_CLEARED) {
            outcome = new ClipboardOutcome.Cleared();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_UNSUPPORTED) {
            outcome = new ClipboardOutcome.Unsupported();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_CANCELLED) {
            outcome = new ClipboardOutcome.Cancelled();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_TIMED_OUT) {
            outcome = new ClipboardOutcome.TimedOut();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_LIMIT_EXCEEDED) {
            outcome = new ClipboardOutcome.LimitExceeded();
        } else if (status == OpenTuiConstants.OT_CLIPBOARD_OPERATION_FAILED) {
            Scratch scratch = context.scratch();
            long mark = scratch.mark();
            try {
                MemorySegment code = Native.u32Out(scratch);
                OpenTuiSymbols.ot_clipboard_operation_result_error_code(ctx, handle, code);
                byte[] message = copy(handle, Kind.DIAGNOSTIC);
                outcome = new ClipboardOutcome.Failed(Native.u32(code), message == null ? "" : Native.string(message));
            } finally {
                scratch.reset(mark);
            }
        } else {
            outcome = new ClipboardOutcome.Failed(0, "the operation is invalid");
        }
        release(handle);
        return outcome;
    }

    private enum Kind { MIME, DATA, DIAGNOSTIC }

    private byte[] copy(MemorySegment handle, Kind kind) {
        MemorySegment ctx = ctx();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment count = Native.u32Out(scratch);
            byte status = switch (kind) {
                case MIME -> OpenTuiSymbols.ot_clipboard_operation_result_mime_length(ctx, handle, count);
                case DATA -> OpenTuiSymbols.ot_clipboard_operation_result_data_length(ctx, handle, count);
                case DIAGNOSTIC -> OpenTuiSymbols.ot_clipboard_operation_result_diagnostic_length(ctx, handle, count);
            };
            if (Byte.toUnsignedInt(status) != OpenTuiConstants.OT_CLIPBOARD_COPY_OK) {
                return null;
            }
            int n = Native.u32(count);
            MemorySegment bytes = n > 0 ? scratch.allocate(n, 8) : Native.EMPTY_SEGMENT;
            status = switch (kind) {
                case MIME -> OpenTuiSymbols.ot_clipboard_operation_result_mime_copy(ctx, handle, bytes, n);
                case DATA -> OpenTuiSymbols.ot_clipboard_operation_result_data_copy(ctx, handle, bytes, n);
                case DIAGNOSTIC -> OpenTuiSymbols.ot_clipboard_operation_result_diagnostic_copy(ctx, handle, bytes, n);
            };
            return Byte.toUnsignedInt(status) == OpenTuiConstants.OT_CLIPBOARD_COPY_OK ? Native.toArray(bytes, n) : null;
        } finally {
            scratch.reset(mark);
        }
    }

    public void cancel(Operation operation) {
        OpenTuiSymbols.ot_clipboard_operation_cancel(ctx(), operation.handle());
        release(operation.handle());
    }

    private void release(MemorySegment handle) {
        int status = Byte.toUnsignedInt(OpenTuiSymbols.ot_clipboard_operation_destroy(ctx(), handle));
        if (status == OpenTuiConstants.OT_CLIPBOARD_DESTROY_NOT_READY) {
            retired.add(handle);
        }
    }

    private void retryRetired(MemorySegment ctx) {
        for (Iterator<MemorySegment> it = retired.iterator(); it.hasNext();) {
            int status = Byte.toUnsignedInt(OpenTuiSymbols.ot_clipboard_operation_destroy(ctx, it.next()));
            if (status != OpenTuiConstants.OT_CLIPBOARD_DESTROY_NOT_READY) {
                it.remove();
            }
        }
    }

    /** Runs finished platform work on this thread. Returns whether operations are still active. */
    public boolean drain() {
        MemorySegment ctx = ctx();
        active = OpenTuiSymbols.ot_clipboard_service_drain(ctx) == 1;
        retryRetired(ctx);
        return active;
    }

    public boolean needsDrain() {
        return active || !retired.isEmpty();
    }

    /** Shuts the service down, waiting up to about two seconds for platform calls to return. Idempotent. */
    @Override
    public void close() {
        if (closed || context.isClosed()) {
            closed = true;
            return;
        }
        MemorySegment ctx = context.raw();
        closed = true;
        context.unregister(this);
        OpenTuiSymbols.ot_clipboard_service_begin_shutdown(ctx);
        for (int i = 0; i < 2000; i++) {
            retryRetired(ctx);
            boolean ready = Byte.toUnsignedInt(OpenTuiSymbols.ot_clipboard_service_poll_shutdown(ctx))
                    == OpenTuiConstants.OT_CLIPBOARD_SHUTDOWN_READY;
            if (ready && retired.isEmpty()) {
                OpenTuiSymbols.ot_clipboard_service_destroy(ctx);
                return;
            }
            try {
                Thread.sleep(1);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
