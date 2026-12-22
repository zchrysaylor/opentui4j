package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.Status;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtContextError;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtContextOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtDiagnostic;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtDiagnosticDrain;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtUnicodeChar;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
    private final Scratch scratch = new Scratch();
    private final Map<String, Integer> singleGroupSets = new HashMap<>();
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

    /** Single-thread-confined scratch bump allocator owned by this Context. */
    Scratch scratch() {
        checkThread();
        if (closed) {
            throw OpenTuiException.usage("Context is closed");
        }
        return scratch;
    }

    /** Allocates a zeroed 16-byte {@code ot_handle} from this Context's handle pool. */
    MemorySegment allocateHandle() {
        checkThread();
        if (closed) {
            throw OpenTuiException.usage("Context is closed");
        }
        return scratch.allocateHandle();
    }

    /** Returns an {@code ot_handle} slot to this Context's pool once its native resource closes. */
    void releaseHandle(MemorySegment handle) {
        if (!closed) {
            scratch.releaseHandle(handle);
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
        MemorySegment ctx = raw();
        long mark = scratch.mark();
        try {
            MemorySegment error = OtContextError.allocate(scratch);
            OpenTuiException.check("ot_context_get_last_error", OpenTuiSymbols.ot_context_get_last_error(ctx, error));
            int status = error.get(Native.U32, OtContextError.STATUS_OFFSET);
            return status == Native.OK ? Optional.empty() : Optional.of(Status.fromCode(status));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Removes and returns queued native diagnostics, oldest first. */
    public List<Diagnostic> drainDiagnostics() {
        final int batch = 8;
        MemorySegment ctx = raw();
        List<Diagnostic> diagnostics = new ArrayList<>();
        long mark = scratch.mark();
        try {
            MemorySegment records = OtDiagnostic.allocateArray(scratch, batch);
            MemorySegment drain = OtDiagnosticDrain.allocate(scratch);
            while (true) {
                OtDiagnosticDrain.init(drain);
                OpenTuiException.check("ot_context_drain_diagnostics",
                        OpenTuiSymbols.ot_context_drain_diagnostics(ctx, records, batch, drain));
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
        } finally {
            scratch.reset(mark);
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
        MemorySegment ctx = raw();
        byte[] bytes = Native.utf8(text);
        long mark = scratch.mark();
        try {
            MemorySegment handle = Native.newHandle(scratch);
            OpenTuiException.check("ot_unicode_create", OpenTuiSymbols.ot_unicode_create(
                    ctx, Native.bytes(scratch, bytes), bytes.length, widthMethod.raw(), handle));
            try {
                MemorySegment total = Native.u32Out(scratch);
                OpenTuiException.check("ot_unicode_get",
                        OpenTuiSymbols.ot_unicode_get(ctx, handle, MemorySegment.NULL, 0, total));
                int count = Native.u32(total);
                if (count == 0) {
                    return 0;
                }
                MemorySegment glyphs = OtUnicodeChar.allocateArray(scratch, count);
                OpenTuiException.check("ot_unicode_get",
                        OpenTuiSymbols.ot_unicode_get(ctx, handle, glyphs, count, total));
                int width = 0;
                for (int i = 0; i < Math.min(count, Native.u32(total)); i++) {
                    width += OtUnicodeChar.slice(glyphs, i).get(Native.U32, OtUnicodeChar.WIDTH_OFFSET);
                }
                return width;
            } finally {
                Native.cleanup("ot_unicode_destroy", OpenTuiSymbols.ot_unicode_destroy(ctx, handle));
            }
        } finally {
            scratch.reset(mark);
        }
    }

    /**
     * Interns a single {@link SyntaxStyle} group name on this Context ({@code ot_context_group_set}) and caches its
     * id for {@link TextBuffer#setHighlightLayer}.
     */
    public int internGroupSet(String name) {
        MemorySegment ctx = raw();
        Integer cached = singleGroupSets.get(name);
        if (cached != null) {
            return cached;
        }
        byte[] bytes = Native.utf8(name);
        long mark = scratch.mark();
        try {
            MemorySegment nameSeg = Native.bytes(scratch, bytes);
            MemorySegment ends = scratch.allocate(ValueLayout.JAVA_INT);
            ends.set(ValueLayout.JAVA_INT, 0, bytes.length);
            MemorySegment out = Native.u32Out(scratch);
            OpenTuiException.check("ot_context_group_set",
                    OpenTuiSymbols.ot_context_group_set(ctx, nameSeg, bytes.length, ends, 1, out));
            int id = Native.u32(out);
            singleGroupSets.put(name, id);
            return id;
        } finally {
            scratch.reset(mark);
        }
    }

    /** The URL of an interned hyperlink, as stored in rendered cells. */
    public String linkUrl(int linkId) {
        MemorySegment ctx = raw();
        return Native.readString(this, "ot_context_get_link_url",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_context_get_link_url(ctx, linkId, bytes, capacity,
                        length));
    }

    /** As {@link #linkUrl(int)}, or empty for 0 and for an unknown or retired id. */
    public Optional<String> getLinkUrl(int linkId) {
        raw();
        if (linkId == 0) {
            return Optional.empty();
        }
        try {
            return Optional.of(linkUrl(linkId));
        } catch (OpenTuiException error) {
            if (error.rawCode() == OpenTuiConstants.OT_INVALID_ARGUMENT) {
                return Optional.empty();
            }
            throw error;
        }
    }

    /**
     * Context-wide selection colors for every text and editor view whose selection has none of its own; {@code null}
     * leaves a color unset.
     */
    public void setSelectionColors(SelectionColors colors) {
        MemorySegment ctx = raw();
        long mark = scratch.mark();
        try {
            OpenTuiException.check("ot_context_set_selection_colors", OpenTuiSymbols.ot_context_set_selection_colors(
                    ctx, Native.colorOrNull(scratch, colors.bg()), Native.colorOrNull(scratch, colors.fg())));
        } finally {
            scratch.reset(mark);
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
        try {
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
        } finally {
            closed = true;
            scratch.close();
        }
    }
}
