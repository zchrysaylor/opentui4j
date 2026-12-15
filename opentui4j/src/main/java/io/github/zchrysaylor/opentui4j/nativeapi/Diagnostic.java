package io.github.zchrysaylor.opentui4j.nativeapi;

/** One native diagnostic message. */
public record Diagnostic(DiagnosticLevel level, String message, boolean truncated) {}
