package io.github.zchrysaylor.opentui4j.host;

import io.github.zchrysaylor.opentui4j.nativeapi.ContextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.KittyKeyboard;
import io.github.zchrysaylor.opentui4j.nativeapi.MouseTracking;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalOptions;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * How a {@link Host} creates its Context and Session and sets up its terminal. Immutable; change it with the
 * {@code with*} methods.
 *
 * @param context native Context limits
 * @param session output queue limits
 * @param terminal terminal modes; {@link #DEFAULT} uses interactive ones, unlike {@link TerminalOptions#DEFAULT}
 * @param remote whether the renderer may trust the local terminal environment
 * @param forwardedEnvNames names of environment variables forwarded to the renderer
 * @param capabilityWindow how long after setup replies to capability queries are expected
 * @param closeTimeout how long closing may go without writing a byte before queued frames are dropped
 * @param splitFooter with a row count, keep a footer of that many rows at the bottom of the main screen with
 *     scrollback written above it ({@link io.github.zchrysaylor.opentui4j.split.SplitFooter}) instead of taking the whole screen; the
 *     alternate screen is then off. {@code null} for none.
 */
public record HostOptions(ContextOptions context, SessionOptions session, TerminalOptions terminal, RemoteMode remote,
        List<String> forwardedEnvNames, Duration capabilityWindow, Duration closeTimeout, Integer splitFooter) {

    /** The environment variables the Rust host forwards to the renderer. */
    public static final List<String> FORWARDED_ENVIRONMENT = List.of(
            "TMPDIR", "SSH_CONNECTION", "SSH_CLIENT", "SSH_TTY", "MOSH_CONNECTION", "TMUX", "ZELLIJ",
            "ZELLIJ_SESSION_NAME", "ZELLIJ_PANE_ID", "TERM", "OPENTUI_GRAPHICS", "OPENTUI_IMAGE_PROTOCOL",
            "TERM_PROGRAM", "TERM_PROGRAM_VERSION", "TERM_FEATURES", "VTE_VERSION", "XTERM_VERSION",
            "KONSOLE_VERSION", "FORCE_HYPERLINK", "ALACRITTY_SOCKET", "ALACRITTY_LOG", "COLORTERM",
            "OPENTUI_FORCE_TRUECOLOR", "TERMUX_VERSION", "VHS_RECORD", "OPENTUI_FORCE_WCWIDTH",
            "OPENTUI_FORCE_UNICODE", "OPENTUI_FORCE_NOZWJ", "OPENTUI_FORCE_EXPLICIT_WIDTH",
            "OPENTUI_NOTIFICATION_PROTOCOL", "OPENTUI_NOTIFICATIONS", "WT_SESSION", "STY", "WSL_DISTRO_NAME",
            "WSL_INTEROP");

    private static final Duration DEFAULT_CAPABILITY_WINDOW = Duration.ofMillis(250);
    private static final Duration DEFAULT_CLOSE_TIMEOUT = Duration.ofSeconds(1);

    /** Alternate screen, button mouse tracking, and the Kitty keyboard flags Core enables by default. */
    public static final TerminalOptions DEFAULT_TERMINAL = new TerminalOptions(true, MouseTracking.BUTTONS, false,
            KittyKeyboard.DISAMBIGUATE.or(KittyKeyboard.ALTERNATE_KEYS), false);

    public static final HostOptions DEFAULT = new HostOptions(ContextOptions.DEFAULT, SessionOptions.DEFAULT,
            DEFAULT_TERMINAL, RemoteMode.AUTO, FORWARDED_ENVIRONMENT, DEFAULT_CAPABILITY_WINDOW,
            DEFAULT_CLOSE_TIMEOUT, null);

    public HostOptions {
        context = Objects.requireNonNullElse(context, ContextOptions.DEFAULT);
        session = Objects.requireNonNullElse(session, SessionOptions.DEFAULT);
        terminal = Objects.requireNonNullElse(terminal, DEFAULT_TERMINAL);
        remote = Objects.requireNonNullElse(remote, RemoteMode.AUTO);
        forwardedEnvNames = List.copyOf(Objects.requireNonNullElse(forwardedEnvNames, FORWARDED_ENVIRONMENT));
        capabilityWindow = Objects.requireNonNullElse(capabilityWindow, DEFAULT_CAPABILITY_WINDOW);
        closeTimeout = Objects.requireNonNullElse(closeTimeout, DEFAULT_CLOSE_TIMEOUT);
        if (capabilityWindow.isNegative() || closeTimeout.isNegative()) {
            throw new IllegalArgumentException("host durations must not be negative");
        }
        if (splitFooter != null && splitFooter < 1) {
            throw new IllegalArgumentException("a split footer needs at least one row");
        }
    }

    /** Options without a split footer. */
    public HostOptions(ContextOptions context, SessionOptions session, TerminalOptions terminal, RemoteMode remote,
            List<String> forwardedEnvNames, Duration capabilityWindow, Duration closeTimeout) {
        this(context, session, terminal, remote, forwardedEnvNames, capabilityWindow, closeTimeout, null);
    }

    public static HostOptions defaults() {
        return DEFAULT;
    }

    public HostOptions withContext(ContextOptions value) {
        return new HostOptions(value, session, terminal, remote, forwardedEnvNames, capabilityWindow, closeTimeout,
                splitFooter);
    }

    public HostOptions withSession(SessionOptions value) {
        return new HostOptions(context, value, terminal, remote, forwardedEnvNames, capabilityWindow, closeTimeout,
                splitFooter);
    }

    public HostOptions withTerminal(TerminalOptions value) {
        return new HostOptions(context, session, value, remote, forwardedEnvNames, capabilityWindow, closeTimeout,
                splitFooter);
    }

    public HostOptions withRemote(RemoteMode value) {
        return new HostOptions(context, session, terminal, value, forwardedEnvNames, capabilityWindow, closeTimeout,
                splitFooter);
    }

    public HostOptions withForwardedEnvNames(List<String> value) {
        return new HostOptions(context, session, terminal, remote, value, capabilityWindow, closeTimeout,
                splitFooter);
    }

    public HostOptions withCapabilityWindow(Duration value) {
        return new HostOptions(context, session, terminal, remote, forwardedEnvNames, value, closeTimeout,
                splitFooter);
    }

    public HostOptions withCloseTimeout(Duration value) {
        return new HostOptions(context, session, terminal, remote, forwardedEnvNames, capabilityWindow, value,
                splitFooter);
    }

    /** A split footer of {@code rows} rows, or {@code null} for the whole screen. */
    public HostOptions withSplitFooter(Integer rows) {
        return new HostOptions(context, session, terminal, remote, forwardedEnvNames, capabilityWindow, closeTimeout,
                rows);
    }

    public HostOptions withMouse(MouseTracking value) {
        return withTerminal(terminal.withMouse(value));
    }

    public HostOptions withAlternateScreen(boolean value) {
        return withTerminal(terminal.withAlternateScreen(value));
    }

    public HostOptions withKittyKeyboard(KittyKeyboard value) {
        return withTerminal(terminal.withKittyKeyboard(value));
    }
}
