package io.opentui.term;

/** The POSIX signals a {@link Terminal} watches. */
public enum SignalKind {
    /** The window changed size. */
    WINCH("WINCH"),
    /** Interrupt, usually Ctrl+C outside raw mode. */
    INT("INT"),
    /** Termination request. */
    TERM("TERM"),
    /** The controlling terminal hung up. */
    HUP("HUP"),
    /** Stop request from the terminal, usually Ctrl+Z outside raw mode. */
    TSTP("TSTP"),
    /** The process continued after a stop. */
    CONT("CONT");

    private final String signalName;

    SignalKind(String signalName) {
        this.signalName = signalName;
    }

    /** The name without the {@code SIG} prefix, as {@code sun.misc.Signal} takes it. */
    public String signalName() {
        return signalName;
    }

    /** Whether the signal asks the program to end. */
    public boolean isTermination() {
        return this == INT || this == TERM || this == HUP;
    }
}
