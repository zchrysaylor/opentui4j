package io.github.zchrysaylor.opentui4j.term;

/** A terminal's size in cells. */
public record TerminalSize(int width, int height) {
    /** The size assumed when the terminal does not report one. */
    public static final TerminalSize DEFAULT = new TerminalSize(80, 24);

    public TerminalSize {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("negative terminal size: " + width + "x" + height);
        }
    }
}
