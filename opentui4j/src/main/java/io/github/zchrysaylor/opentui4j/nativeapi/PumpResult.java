package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * What the host should do after {@link Session#pump(long)}.
 *
 * @param kind the next step
 * @param deadlineNs for {@link Kind#WAIT_UNTIL}, the monotonic time to pump again; otherwise 0
 */
public record PumpResult(Kind kind, long deadlineNs) {
    public enum Kind {
        /** No work is ready. */
        IDLE,
        /** Pump again on a later turn. */
        AGAIN,
        /** Deliver output, then pump again. */
        OUTPUT_PENDING,
        /** Pump again at {@link PumpResult#deadlineNs()}. */
        WAIT_UNTIL,
        /** Graceful shutdown finished. */
        CLOSED
    }

    static PumpResult fromRaw(String operation, int status, long deadlineNs) {
        Kind kind = switch (status) {
            case OpenTuiConstants.OT_PUMP_IDLE -> Kind.IDLE;
            case OpenTuiConstants.OT_PUMP_AGAIN -> Kind.AGAIN;
            case OpenTuiConstants.OT_PUMP_OUTPUT_PENDING -> Kind.OUTPUT_PENDING;
            case OpenTuiConstants.OT_PUMP_WAIT_UNTIL -> Kind.WAIT_UNTIL;
            case OpenTuiConstants.OT_PUMP_CLOSED -> Kind.CLOSED;
            default -> throw new OpenTuiException(operation, status);
        };
        return new PumpResult(kind, kind == Kind.WAIT_UNTIL ? deadlineNs : 0);
    }

    public boolean isIdle() {
        return kind == Kind.IDLE;
    }

    public boolean isClosed() {
        return kind == Kind.CLOSED;
    }
}
