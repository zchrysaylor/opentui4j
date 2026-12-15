package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Where the view sits in the active screen's rows.
 *
 * @param offset rows from the live screen: 0 there
 * @param total every row, the visible ones included
 */
public record TerminalViewport(int offset, int total, int visible) {
    public boolean atLive() {
        return offset == 0;
    }

    public boolean atTop() {
        return offset >= Math.max(0, total - visible);
    }
}
