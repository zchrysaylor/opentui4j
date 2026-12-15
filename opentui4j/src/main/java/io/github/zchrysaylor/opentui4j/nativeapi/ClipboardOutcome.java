package io.github.zchrysaylor.opentui4j.nativeapi;

/** How a host clipboard operation ended. */
public sealed interface ClipboardOutcome {
    record Read(String mimeType, byte[] data) implements ClipboardOutcome {}

    record Empty() implements ClipboardOutcome {}

    record Written() implements ClipboardOutcome {}

    record Cleared() implements ClipboardOutcome {}

    record Unsupported() implements ClipboardOutcome {}

    record Cancelled() implements ClipboardOutcome {}

    record TimedOut() implements ClipboardOutcome {}

    record LimitExceeded() implements ClipboardOutcome {}

    record Failed(int code, String message) implements ClipboardOutcome {}
}
