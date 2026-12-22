package io.github.zchrysaylor.opentui4j.testing;

import java.util.HashMap;
import java.util.Map;

/**
 * Environments of common terminals, for testing what a Session detects from them. Pass one to
 * {@link io.github.zchrysaylor.opentui4j.nativeapi.Session#attachRenderer(int, int,
 * io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode, Map)} with a local remote mode: a remote Session ignores the
 * variables that identify a terminal.
 *
 * <p>These cover only what the environment tells. Features a terminal reports by answering queries, such as Kitty
 * graphics, stay undetected without a terminal. All maps are immutable.
 */
public final class TerminalCapabilitiesPresets {
    public static final Map<String, String> KITTY = Map.of(
            "TERM", "xterm-kitty",
            "COLORTERM", "truecolor",
            "TERM_PROGRAM", "kitty",
            "TERM_PROGRAM_VERSION", "0.47.2",
            "KITTY_WINDOW_ID", "1");

    public static final Map<String, String> GHOSTTY = Map.of(
            "TERM", "xterm-ghostty",
            "COLORTERM", "truecolor",
            "TERM_PROGRAM", "ghostty",
            "TERM_PROGRAM_VERSION", "1.3.1");

    public static final Map<String, String> ITERM2 = Map.of(
            "TERM", "xterm-256color",
            "COLORTERM", "truecolor",
            "TERM_PROGRAM", "iTerm.app",
            "TERM_PROGRAM_VERSION", "3.5.0",
            "LC_TERMINAL", "iTerm2");

    public static final Map<String, String> WEZTERM = Map.of(
            "TERM", "xterm-256color",
            "COLORTERM", "truecolor",
            "TERM_PROGRAM", "WezTerm",
            "TERM_PROGRAM_VERSION", "20240203-110809-5046fc22");

    public static final Map<String, String> ALACRITTY = Map.of(
            "TERM", "alacritty",
            "COLORTERM", "truecolor",
            "ALACRITTY_SOCKET", "/tmp/Alacritty.sock");

    public static final Map<String, String> TMUX = Map.of(
            "TERM", "tmux-256color",
            "COLORTERM", "truecolor",
            "TERM_PROGRAM", "tmux",
            "TERM_PROGRAM_VERSION", "3.6a",
            "TMUX", "/tmp/tmux-1000/default,1,0");

    /** A plain terminal with 256 colors; it does not say it has true color. */
    public static final Map<String, String> XTERM_256COLOR = Map.of("TERM", "xterm-256color");

    /** A terminal with no features to detect. */
    public static final Map<String, String> BASIC = Map.of("TERM", "dumb");

    private TerminalCapabilitiesPresets() {}

    /** {@code preset} with {@code overrides} added, replacing variables of the same name. */
    public static Map<String, String> with(Map<String, String> preset, Map<String, String> overrides) {
        Map<String, String> merged = new HashMap<>(preset);
        merged.putAll(overrides);
        return Map.copyOf(merged);
    }
}
