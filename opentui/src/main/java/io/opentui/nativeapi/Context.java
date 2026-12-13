package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.Status;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtContextError;
import io.opentui.sys.OpenTuiStructs.OtContextOptions;
import io.opentui.sys.OpenTuiStructs.OtDiagnostic;
import io.opentui.sys.OpenTuiStructs.OtDiagnosticDrain;
import io.opentui.sys.OpenTuiStructs.OtUnicodeChar;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

/**
 * The native resource owner. Everything created from a Context belongs to it and, like the Context itself, must be
 * used only from the creating thread, as {@code opentui.h} requires. This is enforced: every native call through a
 * Context, and {@link #close()}, throws {@link WrongThreadException} on any other thread.
 *
 * <p>Closing the Context first closes every owner still open (nodes, views, buffers, sessions), newest first, so
 * native objects are always destroyed before their Context, as in the Rust binding; their own {@code close()} then
 * does nothing. While host
 * clipboard calls are in progress destruction is busy: {@link #close()} retries for up to two seconds, then leaks the
 * Context with a warning rather than free memory worker threads may still use.
 */
public final class Context implements AutoCloseable {
    private final MemorySegment pointer;
    private final Thread ownerThread = Thread.currentThread();
    private final LinkedHashSet<AutoCloseable> owned = new LinkedHashSet<>();
    private boolean closed;

    private Context(MemorySegment pointer) {
        this.pointer = pointer;
    }

    public static Context create() {
        return create(ContextOptions.DEFAULT);
    }

    public static Context create(ContextOptions options) {
        int version = OpenTuiSymbols.ot_context_abi_version();
        if (version != OpenTuiConstants.OT_CONTEXT_ABI_VERSION) {
            throw new OpenTuiException("ot_context_abi_version", OpenTuiConstants.OT_UNSUPPORTED_VERSION);
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtContextOptions.allocate(arena);
            raw.set(Native.U32, OtContextOptions.OBJECT_CAPACITY_OFFSET, options.objectCapacity());
            raw.set(Native.U32, OtContextOptions.RENDER_CELLS_MAX_OFFSET, options.renderCellsMax());
            MemorySegment out = arena.allocate(ValueLayout.ADDRESS);
            OpenTuiException.check("ot_context_create", OpenTuiSymbols.ot_context_create(raw, out));
            MemorySegment pointer = out.get(ValueLayout.ADDRESS, 0);
            if (pointer.equals(MemorySegment.NULL)) {
                throw new OpenTuiException("ot_context_create", OpenTuiConstants.OT_INTERNAL_ERROR);
            }
            return new Context(pointer);
        }
    }

    /** The raw {@code ot_context *}, for calls this layer does not wrap. Valid until {@link #close()}. */
    public MemorySegment raw() {
        checkThread();
        if (closed) {
            throw OpenTuiException.usage("Context is closed");
        }
        return pointer;
    }

    public boolean isClosed() {
        return closed;
    }

    /** The thread that created this Context: the only one that may use it and what it owns. */
    public Thread ownerThread() {
        return ownerThread;
    }

    /** Throws {@link WrongThreadException} unless called on {@link #ownerThread()}. */
    void checkThread() {
        Thread current = Thread.currentThread();
        if (current != ownerThread) {
            throw new WrongThreadException("OpenTUI Context and its resources must only be used on their creating UI"
                    + " thread (" + ownerThread.getName() + "), called from " + current.getName());
        }
    }

    void register(AutoCloseable owner) {
        owned.add(owner);
    }

    void unregister(AutoCloseable owner) {
        owned.remove(owner);
    }

    /** The status of the most recent failed call on this Context, if any. */
    public Optional<Status> lastError() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment error = OtContextError.allocate(arena);
            OpenTuiException.check("ot_context_get_last_error", OpenTuiSymbols.ot_context_get_last_error(raw(), error));
            int status = error.get(Native.U32, OtContextError.STATUS_OFFSET);
            return status == Native.OK ? Optional.empty() : Optional.of(Status.fromCode(status));
        }
    }

    /** Removes and returns queued native diagnostics, oldest first. */
    public List<Diagnostic> drainDiagnostics() {
        final int batch = 8;
        List<Diagnostic> diagnostics = new ArrayList<>();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment records = OtDiagnostic.allocateArray(arena, batch);
            MemorySegment drain = OtDiagnosticDrain.allocate(arena);
            while (true) {
                OtDiagnosticDrain.init(drain);
                OpenTuiException.check("ot_context_drain_diagnostics",
                        OpenTuiSymbols.ot_context_drain_diagnostics(raw(), records, batch, drain));
                int count = drain.get(Native.U32, OtDiagnosticDrain.COUNT_OFFSET);
                int remaining = drain.get(Native.U32, OtDiagnosticDrain.REMAINING_OFFSET);
                for (int i = 0; i < Math.min(count, batch); i++) {
                    MemorySegment record = OtDiagnostic.slice(records, i);
                    int capacity = OtDiagnostic.SIZE - (int) OtDiagnostic.MESSAGE_OFFSET;
                    int length = Math.min(record.get(Native.U32, OtDiagnostic.MESSAGE_LEN_OFFSET), capacity);
                    diagnostics.add(new Diagnostic(
                            DiagnosticLevel.fromRaw(record.get(Native.U32, OtDiagnostic.LEVEL_OFFSET)),
                            Native.string(record, OtDiagnostic.MESSAGE_OFFSET, length),
                            (record.get(Native.U32, OtDiagnostic.FLAGS_OFFSET)
                                    & OpenTuiConstants.OT_DIAGNOSTIC_TRUNCATED) != 0));
                }
                if (remaining == 0 || count == 0) {
                    return diagnostics;
                }
            }
        }
    }

    /**
     * The display width of one row of text in terminal cells, as native drawing measures it. Printable ASCII is
     * measured in Java; anything else uses one native object slot during the call.
     */
    public int textWidth(String text, WidthMethod widthMethod) {
        boolean ascii = true;
        for (int i = 0; i < text.length() && ascii; i++) {
            char c = text.charAt(i);
            ascii = c >= 0x20 && c < 0x7f;
        }
        if (ascii) {
            return text.length();
        }
        byte[] bytes = Native.utf8(text);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment handle = arena.allocate(16, 8);
            handle.fill((byte) 0);
            OpenTuiException.check("ot_unicode_create", OpenTuiSymbols.ot_unicode_create(
                    raw(), Native.bytes(arena, bytes), bytes.length, widthMethod.raw(), handle));
            try {
                MemorySegment total = Native.u32Out(arena);
                OpenTuiException.check("ot_unicode_get",
                        OpenTuiSymbols.ot_unicode_get(raw(), handle, MemorySegment.NULL, 0, total));
                int count = Native.u32(total);
                if (count == 0) {
                    return 0;
                }
                MemorySegment glyphs = OtUnicodeChar.allocateArray(arena, count);
                OpenTuiException.check("ot_unicode_get",
                        OpenTuiSymbols.ot_unicode_get(raw(), handle, glyphs, count, total));
                int width = 0;
                for (int i = 0; i < Math.min(count, Native.u32(total)); i++) {
                    width += OtUnicodeChar.slice(glyphs, i).get(Native.U32, OtUnicodeChar.WIDTH_OFFSET);
                }
                return width;
            } finally {
                Native.cleanup("ot_unicode_destroy", OpenTuiSymbols.ot_unicode_destroy(raw(), handle));
            }
        }
    }

    /** The URL of an interned hyperlink, as stored in rendered cells. */
    public String linkUrl(int linkId) {
        return Native.readString("ot_context_get_link_url",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_context_get_link_url(raw(), linkId, bytes, capacity,
                        length));
    }

    /**
     * Context-wide selection colors for every text and editor view whose selection has none of its own; {@code null}
     * leaves a color unset.
     */
    public void setSelectionColors(SelectionColors colors) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment bg = MemorySegment.NULL;
            MemorySegment fg = MemorySegment.NULL;
            if (colors.bg() != null) {
                bg = arena.allocate(8, 2);
                Native.color(bg, 0, colors.bg());
            }
            if (colors.fg() != null) {
                fg = arena.allocate(8, 2);
                Native.color(fg, 0, colors.fg());
            }
            OpenTuiException.check("ot_context_set_selection_colors",
                    OpenTuiSymbols.ot_context_set_selection_colors(raw(), bg, fg));
        }
    }

    /**
     * Destroys the native Context. Idempotent. Retries for up to two seconds while host clipboard calls keep it busy,
     * then leaks it with a warning.
     */
    @Override
    public void close() {
        checkThread();
        if (closed) {
            return;
        }
        List<AutoCloseable> owners = new ArrayList<>(owned);
        Collections.reverse(owners);
        for (AutoCloseable owner : owners) {
            try {
                owner.close();
            } catch (Throwable error) {
                System.err.println("opentui: closing " + owner.getClass().getSimpleName() + " failed: " + error);
            }
        }
        owned.clear();
        for (int attempt = 0; attempt < 400; attempt++) {
            int status = OpenTuiSymbols.ot_context_destroy(pointer);
            if (status != OpenTuiConstants.OT_CONTEXT_BUSY) {
                closed = true;
                Native.cleanup("ot_context_destroy", status);
                return;
            }
            try {
                Thread.sleep(5);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        closed = true;
        System.err.println("opentui: native cleanup leaked a busy Context: host clipboard calls did not return");
    }
}
