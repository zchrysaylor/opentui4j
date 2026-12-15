package io.github.zchrysaylor.opentui4j.nativeapi;

public enum DiagnosticLevel {
    ERROR,
    WARNING,
    INFO,
    DEBUG;

    static DiagnosticLevel fromRaw(int raw) {
        return switch (raw) {
            case 0 -> ERROR;
            case 1 -> WARNING;
            case 2 -> INFO;
            default -> DEBUG;
        };
    }
}
