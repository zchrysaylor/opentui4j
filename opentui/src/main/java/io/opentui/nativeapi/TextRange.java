package io.opentui.nativeapi;

/** A half-open range: {@code start} inclusive, {@code end} exclusive. */
public record TextRange(int start, int end) {
    public boolean isEmpty() {
        return start == end;
    }
}
