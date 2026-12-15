package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.util.Objects;

/**
 * Terminal modes for {@link Session#setupTerminal(TerminalOptions)}.
 *
 * @param alternateScreen use the alternate screen
 * @param mouse mouse reporting
 * @param clearOnClose clear the claimed surface on close and suspend
 * @param kittyKeyboard requested Kitty keyboard flags
 * @param hostMultiplexer the app runs inside tmux, screen, or Zellij
 */
public record TerminalOptions(boolean alternateScreen, MouseTracking mouse, boolean clearOnClose,
        KittyKeyboard kittyKeyboard, boolean hostMultiplexer) {
    /** Every mode off. */
    public static final TerminalOptions DEFAULT =
            new TerminalOptions(false, MouseTracking.OFF, false, KittyKeyboard.OFF, false);

    public TerminalOptions {
        mouse = Objects.requireNonNullElse(mouse, MouseTracking.OFF);
        kittyKeyboard = Objects.requireNonNullElse(kittyKeyboard, KittyKeyboard.OFF);
    }

    /** Alternate screen, motion tracking, clear on close, and disambiguated Kitty keys. */
    public static TerminalOptions interactive() {
        return new TerminalOptions(true, MouseTracking.MOTION, true, KittyKeyboard.DISAMBIGUATE, false);
    }

    public TerminalOptions withMouse(MouseTracking value) {
        return new TerminalOptions(alternateScreen, value, clearOnClose, kittyKeyboard, hostMultiplexer);
    }

    public TerminalOptions withAlternateScreen(boolean value) {
        return new TerminalOptions(value, mouse, clearOnClose, kittyKeyboard, hostMultiplexer);
    }

    public TerminalOptions withKittyKeyboard(KittyKeyboard value) {
        return new TerminalOptions(alternateScreen, mouse, clearOnClose, value, hostMultiplexer);
    }

    int flags() {
        int flags = 0;
        if (alternateScreen) {
            flags |= OpenTuiConstants.OT_TERMINAL_ALTERNATE_SCREEN;
        }
        switch (mouse) {
            case BUTTONS -> flags |= OpenTuiConstants.OT_TERMINAL_MOUSE;
            case MOTION -> flags |= OpenTuiConstants.OT_TERMINAL_MOUSE | OpenTuiConstants.OT_TERMINAL_MOUSE_MOVEMENT;
            default -> { }
        }
        if (clearOnClose) {
            flags |= OpenTuiConstants.OT_TERMINAL_CLEAR_ON_CLOSE;
        }
        if (hostMultiplexer) {
            flags |= OpenTuiConstants.OT_TERMINAL_HOST_MULTIPLEXER;
        }
        return flags;
    }
}
