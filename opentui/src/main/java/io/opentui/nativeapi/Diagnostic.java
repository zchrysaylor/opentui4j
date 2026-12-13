package io.opentui.nativeapi;

/** One native diagnostic message. */
public record Diagnostic(DiagnosticLevel level, String message, boolean truncated) {}
