package io.github.zchrysaylor.opentui4j;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * An error from native code or from breaking a rule of this binding.
 *
 * <p>Native failures carry the {@link #operation()} that failed, its {@link #status()}, and the {@link #rawCode()}
 * native code returned. Usage errors (see {@link #usage(String)}) have no operation and a status of
 * {@link Status#INVALID_ARGUMENT}.
 */
public class OpenTuiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String operation;
    private final Status status;
    private final int rawCode;

    public OpenTuiException(String operation, int rawCode) {
        this(operation, rawCode, null);
    }

    public OpenTuiException(String operation, int rawCode, Throwable cause) {
        super(nativeMessage(operation, rawCode), cause);
        this.operation = operation;
        this.status = Status.fromCode(rawCode);
        this.rawCode = rawCode;
    }

    private OpenTuiException(String message) {
        super(message);
        this.operation = null;
        this.status = Status.INVALID_ARGUMENT;
        this.rawCode = OpenTuiConstants.OT_INVALID_ARGUMENT;
    }

    private static String nativeMessage(String operation, int rawCode) {
        Status status = Status.fromCode(rawCode);
        return operation + " failed: " + status.description() + " (" + rawCode + ")";
    }

    /** Throws an {@code OpenTuiException} if {@code statusCode} is not {@code OT_OK}. */
    public static void check(String operation, int statusCode) {
        if (statusCode != OpenTuiConstants.OT_OK) {
            throw new OpenTuiException(operation, statusCode);
        }
    }

    /** An exception for host code that broke a rule of this binding, for example by exceeding a fixed bound. */
    public static OpenTuiException usage(String message) {
        return new OpenTuiException(message);
    }

    /** The native call that failed, or {@code null} for a usage error. */
    public String operation() {
        return operation;
    }

    public Status status() {
        return status;
    }

    /** The exact code native code returned, even when {@link #status()} is {@link Status#UNKNOWN}. */
    public int rawCode() {
        return rawCode;
    }

    /** Whether this is a usage error rather than a native failure. */
    public boolean isUsage() {
        return operation == null;
    }
}
