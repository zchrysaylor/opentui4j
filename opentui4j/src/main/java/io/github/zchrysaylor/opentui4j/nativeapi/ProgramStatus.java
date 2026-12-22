package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSessionProgramStatus;
import java.lang.foreign.MemorySegment;
import java.util.Objects;

/**
 * One OSC 7501 Program Status Protocol report. Each report replaces its record: a field missing from the report is
 * missing from the record afterwards. {@link State#CLEAR} removes the addressed record and every record beneath it.
 *
 * @param kind what a {@link State#BLOCKED} program waits for, or {@code null}
 * @param progress 0 to 100 for {@link State#WORKING} and {@link State#BLOCKED}, or {@code null}
 * @param id the record's path, such as {@code build/test}; {@code null} addresses the root record
 * @param app a stable program identifier such as {@code cargo}, or {@code null}
 * @param title a short label, at most 192 UTF-8 bytes, or {@code null}
 * @param message one line on what the record is doing, waiting for, or finished, at most 2048 UTF-8 bytes, or
 *     {@code null}
 */
public record ProgramStatus(State state, Kind kind, Integer progress, String id, String app, String title,
        String message) {
    /** What the program is doing. */
    public enum State {
        IDLE(OpenTuiConstants.OT_PROGRAM_STATE_IDLE),
        WORKING(OpenTuiConstants.OT_PROGRAM_STATE_WORKING),
        BLOCKED(OpenTuiConstants.OT_PROGRAM_STATE_BLOCKED),
        DONE(OpenTuiConstants.OT_PROGRAM_STATE_DONE),
        ERROR(OpenTuiConstants.OT_PROGRAM_STATE_ERROR),
        /** Removes the record. */
        CLEAR(OpenTuiConstants.OT_PROGRAM_STATE_CLEAR);

        private final int raw;

        State(int raw) {
            this.raw = raw;
        }

        public int raw() {
            return raw;
        }
    }

    /** What a blocked program waits for. */
    public enum Kind {
        PERMISSION(OpenTuiConstants.OT_PROGRAM_KIND_PERMISSION),
        QUESTION(OpenTuiConstants.OT_PROGRAM_KIND_QUESTION),
        AUTH(OpenTuiConstants.OT_PROGRAM_KIND_AUTH);

        private final int raw;

        Kind(int raw) {
            this.raw = raw;
        }

        public int raw() {
            return raw;
        }
    }

    public ProgramStatus {
        Objects.requireNonNull(state, "state");
        if (kind != null && state != State.BLOCKED) {
            throw new IllegalArgumentException("a program status kind requires BLOCKED, got " + state);
        }
        if (progress != null) {
            if (state != State.WORKING && state != State.BLOCKED) {
                throw new IllegalArgumentException("program status progress requires WORKING or BLOCKED, got " + state);
            }
            if (progress < 0 || progress > 100) {
                throw new IllegalArgumentException("program status progress must be 0-100, got " + progress);
            }
        }
        // The wire record encodes an absent id as zero bytes, so an empty one would silently address the root.
        if (id != null && id.isEmpty()) {
            throw new IllegalArgumentException("a program status id must not be empty; use null for the root record");
        }
        if (state == State.CLEAR && (app != null || title != null || message != null)) {
            throw new IllegalArgumentException("a CLEAR program status takes only an id");
        }
    }

    private static ProgramStatus of(State state, String message) {
        return new ProgramStatus(state, null, null, null, null, null, message);
    }

    public static ProgramStatus idle() {
        return of(State.IDLE, null);
    }

    public static ProgramStatus working(String message) {
        return of(State.WORKING, message);
    }

    public static ProgramStatus working(String message, int progress) {
        return of(State.WORKING, message).withProgress(progress);
    }

    public static ProgramStatus blocked(Kind kind, String message) {
        return new ProgramStatus(State.BLOCKED, kind, null, null, null, null, message);
    }

    public static ProgramStatus done(String message) {
        return of(State.DONE, message);
    }

    public static ProgramStatus error(String message) {
        return of(State.ERROR, message);
    }

    /** Removes every record. */
    public static ProgramStatus clear() {
        return of(State.CLEAR, null);
    }

    /** Removes the record at {@code id} and every record beneath it. */
    public static ProgramStatus clear(String id) {
        return clear().withId(id);
    }

    public ProgramStatus withProgress(Integer value) {
        return new ProgramStatus(state, kind, value, id, app, title, message);
    }

    public ProgramStatus withId(String value) {
        return new ProgramStatus(state, kind, progress, value, app, title, message);
    }

    public ProgramStatus withApp(String value) {
        return new ProgramStatus(state, kind, progress, id, value, title, message);
    }

    public ProgramStatus withTitle(String value) {
        return new ProgramStatus(state, kind, progress, id, app, value, message);
    }

    public ProgramStatus withMessage(String value) {
        return new ProgramStatus(state, kind, progress, id, app, title, value);
    }

    /** The {@code OT_CONTROL_PROGRAM_STATUS} payload: the record, then the id, app, title, and message bytes. */
    byte[] payload() {
        byte[][] text = {Native.utf8(id), Native.utf8(app), Native.utf8(title), Native.utf8(message)};
        MemorySegment header = MemorySegment.ofArray(new byte[OtSessionProgramStatus.SIZE]);
        header.set(Native.U32, OtSessionProgramStatus.STATE_OFFSET, state.raw());
        header.set(Native.U32, OtSessionProgramStatus.KIND_OFFSET, kind == null ? 0 : kind.raw());
        if (progress != null) {
            header.set(Native.U32, OtSessionProgramStatus.FIELDS_OFFSET, OpenTuiConstants.OT_PROGRAM_STATUS_PROGRESS);
            header.set(Native.U32, OtSessionProgramStatus.PROGRESS_OFFSET, progress);
        }
        header.set(Native.U32, OtSessionProgramStatus.ID_LEN_OFFSET, text[0].length);
        header.set(Native.U32, OtSessionProgramStatus.APP_LEN_OFFSET, text[1].length);
        header.set(Native.U32, OtSessionProgramStatus.TITLE_LEN_OFFSET, text[2].length);
        header.set(Native.U32, OtSessionProgramStatus.MESSAGE_LEN_OFFSET, text[3].length);
        return Native.concat(Native.heapBytes(header), text);
    }
}
