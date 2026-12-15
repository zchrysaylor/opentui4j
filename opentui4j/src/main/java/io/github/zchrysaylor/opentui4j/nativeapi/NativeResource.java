package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import java.lang.foreign.MemorySegment;

/**
 * A Context-owned native object named by an {@code ot_handle}. {@link #close()} is idempotent and never throws.
 * The Context tracks every open owner and closes it before destroying itself.
 */
abstract class NativeResource implements AutoCloseable {
    final Context context;
    final MemorySegment handle;
    private boolean closed;
    private long closedContextId;
    private int closedSlot;
    private int closedGeneration;

    NativeResource(Context context, MemorySegment handle) {
        this.context = context;
        this.handle = handle;
        context.register(this);
    }

    /** Destroys the native object. Called at most once, and only while the Context is open. */
    abstract void destroy(MemorySegment contextPointer, MemorySegment handle);

    /** Frees Java-side state, such as upcall arenas. Called once by {@link #close()}, after any native destroy. */
    void released() {}

    /** The Context pointer, checking that this object and its Context are open. */
    final MemorySegment ctx() {
        ensureOpen();
        return context.raw();
    }

    final MemorySegment h() {
        ensureOpen();
        return handle;
    }

    /** The owning Context's confined scratch allocator, checking that this object and its Context are open. */
    final Scratch scratch() {
        ensureOpen();
        return context.scratch();
    }

    final void ensureOpen() {
        if (closed) {
            throw OpenTuiException.usage(getClass().getSimpleName() + " is closed");
        }
        if (context.isClosed()) {
            throw OpenTuiException.usage("the Context of this " + getClass().getSimpleName() + " is closed");
        }
    }

    /** The handle of an optional resource: a NULL pointer for {@code null}. */
    static MemorySegment opt(NativeResource resource) {
        return resource == null ? MemorySegment.NULL : resource.h();
    }

    public final Context context() {
        return context;
    }

    /** The copied handle value. */
    public final NativeHandle nativeHandle() {
        if (closed) {
            return new NativeHandle(closedContextId, closedSlot, closedGeneration);
        }
        return NativeHandle.read(handle, 0);
    }

    /**
     * The raw 16-byte {@code ot_handle} segment, for calls this layer does not wrap. The segment is backed by the
     * Context's pooled handle table and recycled on {@link #close()}; do not retain it past the resource's lifetime
     * (use {@link #nativeHandle()} for an immutable value copy).
     */
    public final MemorySegment rawHandle() {
        return h();
    }

    public final boolean isClosed() {
        return closed;
    }

    @Override
    public final void close() {
        if (closed) {
            return;
        }
        if (!context.isClosed()) {
            NativeHandle snap = NativeHandle.read(handle, 0);
            closedContextId = snap.contextId();
            closedSlot = snap.slot();
            closedGeneration = snap.generation();
        }
        closed = true;
        context.unregister(this);
        try {
            if (!context.isClosed()) {
                destroy(context.raw(), handle);
            }
        } catch (Throwable error) {
            System.err.println("opentui: native cleanup of " + getClass().getSimpleName() + " failed: " + error);
        } finally {
            try {
                released();
            } finally {
                context.releaseHandle(handle);
            }
        }
    }
}
