package io.github.zchrysaylor.opentui4j.nativeapi;

/** The terminal multiplexer the Session runs inside. */
public enum Multiplexer {
    NONE,
    TMUX,
    ZELLIJ,
    /** GNU Screen. */
    SCREEN,
    /** A multiplexer native code does not name. */
    UNKNOWN;

    static Multiplexer fromRaw(int raw) {
        return switch (raw) {
            case 0 -> NONE;
            case 1 -> TMUX;
            case 2 -> ZELLIJ;
            case 3 -> SCREEN;
            default -> UNKNOWN;
        };
    }
}
