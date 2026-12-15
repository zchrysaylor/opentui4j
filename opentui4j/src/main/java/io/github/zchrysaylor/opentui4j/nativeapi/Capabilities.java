package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Terminal capabilities detected by a Session.
 *
 * @param osc52 OSC 52 clipboard support, or {@code null} when unknown
 * @param kittyKeyboard requested Kitty keyboard flags, not confirmation the terminal enabled them
 * @param fromXtversion whether name and version came from an XTVERSION reply
 */
public record Capabilities(CapabilityFlags flags, WidthMethod widthMethod, Multiplexer multiplexer,
        ImageProtocol imageProtocol, Boolean osc52, KittyKeyboard kittyKeyboard, String terminalName,
        String terminalVersion, boolean fromXtversion) {}
