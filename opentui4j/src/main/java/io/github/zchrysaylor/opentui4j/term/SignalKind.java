package io.github.zchrysaylor.opentui4j.term;

/** The POSIX signals a {@link Terminal} watches. */
public enum SignalKind {
    /** The window changed size. */
    WINCH,
    /** Interrupt, usually Ctrl+C outside raw mode. */
    INT,
    /** Termination request. */
    TERM,
    /** The controlling terminal hung up. */
    HUP,
    /** Stop request from the terminal, usually Ctrl+Z outside raw mode. */
    TSTP,
    /** The process continued after a stop. */
    CONT;

    /** The name without the {@code SIG} prefix, as {@code sun.misc.Signal} takes it. */
    public String signalName() {
        return name();
    }

    /** Whether the signal asks the program to end. */
    public boolean isTermination() {
        return this == INT || this == TERM || this == HUP;
    }
}
