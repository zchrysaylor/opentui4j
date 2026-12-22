package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneFrameRequest;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A painted frame that has not been submitted. {@link #close()} cancels it if it is still live, so drafts work with
 * try-with-resources.
 */
public final class Draft implements AutoCloseable {
    private final Session session;
    private final MemorySegment request;
    private final long frameId;
    private boolean live = true;

    Draft(Session session, MemorySegment request) {
        this.session = session;
        this.request = request;
        this.frameId = request.get(Native.U64, OtSceneFrameRequest.FRAME_ID_OFFSET);
    }

    private MemorySegment live(String operation) {
        if (!live) {
            throw new OpenTuiException(operation, OpenTuiConstants.OT_STALE_FRAME);
        }
        return request;
    }

    public Session session() {
        return session;
    }

    /** The native frame id. */
    public long frameId() {
        return frameId;
    }

    /** The raw {@code ot_scene_frame_request}, while live. */
    public MemorySegment raw() {
        return live("ot_scene_frame_request");
    }

    /** Whether the draft can still be committed or captured. */
    public boolean isLive() {
        return live;
    }

    /** Submits the frame. A returned outcome consumes the draft; an exception keeps it for a retry. */
    public RenderOutcome commit(boolean force) {
        MemorySegment request = live("ot_scene_frame_commit");
        int outcome = Native.queryU32(session.context(), "ot_scene_frame_commit",
                out -> OpenTuiSymbols.ot_scene_frame_commit(session.ctx(), session.h(), request, Native.bool(force),
                        out));
        live = false;
        return RenderOutcome.fromRaw(outcome);
    }

    /** Marks the draft consumed by a native call that took it, such as {@link Session#renderSplit}. */
    void consume() {
        live = false;
    }

    /**
     * Copies the painted cells into {@code target}, a buffer of the frame's size in the same Context, without
     * presenting them ({@code ot_scene_frame_copy_buffer}). The draft stays live.
     */
    public void copyToBuffer(Buffer target) {
        Objects.requireNonNull(target, "target");
        if (target.context() != session.context()) {
            throw new OpenTuiException("ot_scene_frame_copy_buffer", OpenTuiConstants.OT_WRONG_CONTEXT);
        }
        MemorySegment request = live("ot_scene_frame_copy_buffer");
        OpenTuiException.check("ot_scene_frame_copy_buffer", OpenTuiSymbols.ot_scene_frame_copy_buffer(
                session.ctx(), session.h(), request, target.rawHandle()));
    }

    /** Cancels the frame. Idempotent. */
    public void cancel() {
        if (!live) {
            return;
        }
        live = false;
        if (session.isClosed() || session.context().isClosed()) {
            return;
        }
        int status = OpenTuiSymbols.ot_scene_frame_cancel(session.context().raw(), session.handle, frameId());
        // Session shutdown may already have cancelled the draft.
        if (status != OpenTuiConstants.OT_STALE_FRAME) {
            Native.cleanup("ot_scene_frame_cancel", status);
        }
    }

    /** Copies the painted cells. Like any access to them, this makes the next frame repaint in full. */
    public Capture capture() {
        MemorySegment request = live("ot_scene_frame_acquire_buffer_lease");
        MemorySegment ctx = session.ctx();
        Scratch scratch = session.context().scratch();
        long mark = scratch.mark();
        try {
            MemorySegment snapshot = Native.lease(scratch, "ot_scene_frame_acquire_buffer_lease", out ->
                    OpenTuiSymbols.ot_scene_frame_acquire_buffer_lease(ctx, session.h(), request,
                            OpenTuiConstants.OT_SESSION_BUFFER_NEXT, out));
            return Capture.fromLease(session.context(), ctx, snapshot);
        } finally {
            scratch.reset(mark);
        }
    }

    /**
     * Transforms the painted colors with a matrix. {@code mask} holds {@code (x, y, weight)} triples, each weight
     * scaling the matrix's strength; {@code null} transforms every cell.
     */
    public void colorMatrix(ColorMatrix matrix, float[] mask) {
        MemorySegment request = live("ot_buffer_color_matrix");
        MutableGrid.applyColorMatrix(session.context(), session.h(), request, matrix, mask);
    }

    /**
     * Lends the painted cells to {@code action} for direct reads and writes before the frame is presented. Commit,
     * cancel, or close the draft only after {@code action} returns. Like {@link #capture()}, this makes the next frame
     * repaint in full.
     */
    public void withNextBuffer(Consumer<MutableGrid> action) {
        Objects.requireNonNull(action, "action");
        MemorySegment request = live("ot_scene_frame_acquire_buffer_lease");
        MemorySegment ctx = session.ctx();
        Scratch scratch = session.context().scratch();
        long mark = scratch.mark();
        try {
            MemorySegment snapshot = Native.lease(scratch, "ot_scene_frame_acquire_buffer_lease", out ->
                    OpenTuiSymbols.ot_scene_frame_acquire_buffer_lease(ctx, session.h(), request,
                            OpenTuiConstants.OT_SESSION_BUFFER_NEXT, out));
            MutableGrid.lend(session.context(), ctx, session.h(), request, snapshot, action);
        } finally {
            scratch.reset(mark);
        }
    }

    /**
     * Draws a rectangle of packed cells: per cell, background then foreground as four native-endian {@code f32}
     * channels each, a {@code u32} character, and 12 padding bytes (48 bytes).
     */
    public void drawPacked(byte[] cells, int x, int y, int width, int height) {
        MemorySegment request = live("ot_buffer_draw_packed");
        Native.withBytes(session.context(), "ot_buffer_draw_packed", cells, (bytes, length) ->
                OpenTuiSymbols.ot_buffer_draw_packed(session.ctx(), session.h(), request, bytes, length, x, y, width,
                        height));
    }

    /** Cancels the draft if it is still live. */
    @Override
    public void close() {
        cancel();
    }
}
