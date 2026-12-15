package io.github.zchrysaylor.opentui4j.input;

import io.github.zchrysaylor.opentui4j.style.Color;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Classifies terminal replies, following OpenTUI Core's {@code terminal-capability-detection.ts}. */
public final class TerminalReply {
    private static final byte ESC = 0x1b;
    private static final byte[] ST = {ESC, '\\'};
    private static final byte[] BEL = {0x07};

    private TerminalReply() {}

    /** Index after one or more ASCII digits starting at {@code start}, or -1 if there are none. */
    private static int digits(byte[] bytes, int to, int start) {
        int end = start;
        while (end < to && bytes[end] >= '0' && bytes[end] <= '9') {
            end++;
        }
        return end > start ? end : -1;
    }

    /** Index after {@code digits (; digits)*}, or -1. */
    private static int digitList(byte[] bytes, int to, int start) {
        int end = digits(bytes, to, start);
        while (end >= 0 && end < to && bytes[end] == ';') {
            end = digits(bytes, to, end + 1);
        }
        return end;
    }

    private static boolean startsWith(byte[] bytes, String prefix) {
        return bytes.length >= prefix.length() && equalsAscii(bytes, 0, prefix.length(), prefix);
    }

    private static boolean endsWith(byte[] bytes, int from, byte[] suffix) {
        int length = bytes.length - from;
        return length >= suffix.length
                && Arrays.equals(bytes, bytes.length - suffix.length, bytes.length, suffix, 0, suffix.length);
    }

    private static boolean equalsAscii(byte[] bytes, int from, int to, String text) {
        if (to - from != text.length()) {
            return false;
        }
        for (int index = 0; index < text.length(); index++) {
            if (bytes[from + index] != (byte) text.charAt(index)) {
                return false;
            }
        }
        return true;
    }

    /** The body of a string sequence {@code introducer ... terminator}, accepting BEL when {@code bel} is set. */
    private static byte[] stringBody(byte[] reply, String introducer, boolean bel) {
        if (!startsWith(reply, introducer)) {
            return null;
        }
        int start = introducer.length();
        if (endsWith(reply, start, ST)) {
            return Arrays.copyOfRange(reply, start, reply.length - ST.length);
        }
        if (bel && endsWith(reply, start, BEL)) {
            return Arrays.copyOfRange(reply, start, reply.length - 1);
        }
        return null;
    }

    private static int indexOf(byte[] haystack, int from, byte[] needle) {
        outer:
        for (int index = from; index + needle.length <= haystack.length; index++) {
            for (int offset = 0; offset < needle.length; offset++) {
                if (haystack[index + offset] != needle[offset]) {
                    continue outer;
                }
            }
            return index;
        }
        return -1;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    /** Whether a complete reply carries terminal capability information native code should receive. */
    public static boolean isCapabilityResponse(byte[] reply) {
        if (reply == null) {
            return false;
        }
        int length = reply.length;
        if (startsWith(reply, "\u001b[?")) {
            int start = 3;
            // DECRPM: ESC [ ? digits (; digits)* $ y
            int end = digitList(reply, length, start);
            if (end >= 0 && equalsAscii(reply, end, length, "$y")) {
                return true;
            }
            // Kitty keyboard query: ESC [ ? digits (; digits)? u
            end = digits(reply, length, start);
            if (end >= 0) {
                if (end < length && reply[end] == ';') {
                    end = digits(reply, length, end + 1);
                }
                if (end >= 0 && equalsAscii(reply, end, length, "u")) {
                    return true;
                }
            }
            // DA1: ESC [ ? [0-9;]* c
            if (isDeviceAttributes(reply)) {
                return true;
            }
        }
        // Explicit-width probe on row 2: ESC [ 2 ; 2 R or ESC [ 2 ; 3 R.
        if (equalsAscii(reply, 0, length, "\u001b[2;2R") || equalsAscii(reply, 0, length, "\u001b[2;3R")) {
            return true;
        }
        byte[] body = stringBody(reply, "\u001bP", false);
        if (body != null) {
            // XTVERSION
            if (startsWith(body, ">|")) {
                return true;
            }
            // XTGETTCAP for Ms (OSC 52 clipboard), RGB and Tc (24-bit color).
            String lower = new String(body, StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
            if (lower.equals("0+r")) {
                return true;
            }
            if (lower.length() >= 3) {
                String answer = lower.substring(0, 3);
                String rest = lower.substring(3);
                if (answer.equals("1+r") || answer.equals("0+r")) {
                    for (String name : new String[] {"4d73", "524742", "5463"}) {
                        if (rest.startsWith(name)) {
                            String value = rest.substring(name.length());
                            if (value.isEmpty() || (answer.equals("1+r") && value.charAt(0) == '=')) {
                                return true;
                            }
                            break;
                        }
                    }
                }
            }
        }
        // Kitty graphics.
        if (stringBody(reply, "\u001b_G", false) != null) {
            return true;
        }
        // Kitty notification capability reply.
        body = stringBody(reply, "\u001b]99;", true);
        if (body != null) {
            int start = indexOf(body, 0, ascii("i=opentui-notifications"));
            if (start >= 0 && indexOf(body, start, ascii("p=?")) >= 0) {
                return true;
            }
        }
        // Program status query reply: ESC ] 7501 ; ? [: pairs] ST
        body = stringBody(reply, "\u001b]7501;", true);
        if (body != null) {
            for (byte value : body) {
                if (value != ' ') {
                    if (value == '?') {
                        return true;
                    }
                    break;
                }
            }
        }
        // iTerm2 feature report.
        return stringBody(reply, "\u001b]1337;Capabilities=", true) != null;
    }

    /** Whether a reply is a cursor position report, {@code ESC [ row ; column R}. */
    public static boolean isCursorReport(byte[] reply) {
        if (reply == null || !startsWith(reply, "\u001b[")) {
            return false;
        }
        int length = reply.length;
        int end = digits(reply, length, 2);
        if (end < 0 || end >= length || reply[end] != ';') {
            return false;
        }
        end = digits(reply, length, end + 1);
        return end >= 0 && equalsAscii(reply, end, length, "R");
    }

    /**
     * Whether a reply is a primary device attributes report, {@code ESC [ ? ... c}. Every terminal answers that
     * query, so it marks the end of the replies to queries sent before it.
     */
    public static boolean isDeviceAttributes(byte[] reply) {
        if (reply == null || !startsWith(reply, "\u001b[?") || reply.length < 4 || reply[reply.length - 1] != 'c') {
            return false;
        }
        for (int index = 3; index < reply.length - 1; index++) {
            byte value = reply[index];
            if (!(value >= '0' && value <= '9') && value != ';') {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether a reply is the terminal's notice that its color scheme changed, {@code ESC [ ? 997 ; 1 n} (dark) or
     * {@code ; 2 n} (light), sent while mode 2031 is on.
     */
    public static boolean isColorSchemeNotice(byte[] reply) {
        return parseColorSchemeNotice(reply).isPresent();
    }

    /** Whether a color scheme notice says the scheme is light ({@code true}) or dark; empty for other replies. */
    public static Optional<Boolean> parseColorSchemeNotice(byte[] reply) {
        if (reply == null) {
            return Optional.empty();
        }
        if (equalsAscii(reply, 0, reply.length, "\u001b[?997;1n")) {
            return Optional.of(Boolean.FALSE);
        }
        if (equalsAscii(reply, 0, reply.length, "\u001b[?997;2n")) {
            return Optional.of(Boolean.TRUE);
        }
        return Optional.empty();
    }

    /**
     * Parses a reply to an OSC 10 (default foreground) color query, such as {@code ESC ] 10 ; rgb:RRRR/GGGG/BBBB BEL}
     * (1 to 4 hex digits per channel) or {@code #rrggbb}, terminated by BEL or ST.
     */
    public static Optional<Color> parseForegroundColor(byte[] reply) {
        return parseOscColor(reply, "10;");
    }

    /**
     * Parses a reply to an OSC 11 (default background) color query, such as {@code ESC ] 11 ; rgb:RRRR/GGGG/BBBB BEL}
     * (1 to 4 hex digits per channel) or {@code #rrggbb}, terminated by BEL or ST.
     */
    public static Optional<Color> parseBackgroundColor(byte[] reply) {
        return parseOscColor(reply, "11;");
    }

    private static Optional<Color> parseOscColor(byte[] reply, String prefix) {
        if (reply == null) {
            return Optional.empty();
        }
        byte[] body = stringBody(reply, "\u001b]", true);
        if (body == null || !startsWith(body, prefix)) {
            return Optional.empty();
        }
        return Optional.ofNullable(parseColorSpec(body, prefix.length(), body.length));
    }

    /** Parses an X11 {@code rgb:R/G/B} (1 to 4 hex digits per channel) or {@code #rrggbb} color spec. */
    private static Color parseColorSpec(byte[] body, int from, int to) {
        int len = to - from;
        if (len >= 4 && equalsAscii(body, from, from + 4, "rgb:")) {
            int pos = from + 4;
            int[] channels = new int[3];
            for (int i = 0; i < 3; i++) {
                int sep = i < 2 ? indexOfByte(body, pos, to, (byte) '/') : to;
                if (sep < 0) {
                    return null;
                }
                int digits = sep - pos;
                if (digits < 1 || digits > 4) {
                    return null;
                }
                int value = parseHex(body, pos, sep);
                if (value < 0) {
                    return null;
                }
                int max = (1 << (4 * digits)) - 1;
                channels[i] = (value * 255 + max / 2) / max;
                pos = sep + 1;
            }
            return Color.rgb(channels[0], channels[1], channels[2]);
        }
        if (len == 7 && body[from] == '#') {
            int hex = parseHex(body, from + 1, to);
            return hex < 0 ? null : Color.hex(hex);
        }
        return null;
    }

    private static int indexOfByte(byte[] bytes, int from, int to, byte target) {
        for (int i = from; i < to; i++) {
            if (bytes[i] == target) {
                return i;
            }
        }
        return -1;
    }

    private static int parseHex(byte[] bytes, int from, int to) {
        int value = 0;
        for (int i = from; i < to; i++) {
            int b = bytes[i];
            int d;
            if (b >= '0' && b <= '9') {
                d = b - '0';
            } else if (b >= 'a' && b <= 'f') {
                d = 10 + (b - 'a');
            } else if (b >= 'A' && b <= 'F') {
                d = 10 + (b - 'A');
            } else {
                return -1;
            }
            value = (value << 4) | d;
        }
        return value;
    }

    /**
     * Parses a reply to the pixel size query {@code CSI 14 t}, {@code ESC [ 4 ; height ; width t}, into
     * {@code {width, height}}. A size of zero or above {@link Integer#MAX_VALUE} gives {@code {0, 0}}: the terminal
     * answered without a usable size. Returns {@code null} for any other reply.
     */
    public static int[] parsePixelResolution(byte[] reply) {
        if (reply == null || !startsWith(reply, "\u001b[4;") || reply.length < 5 || reply[reply.length - 1] != 't') {
            return null;
        }
        int to = reply.length - 1;
        int start = 4;
        int heightEnd = digits(reply, to, start);
        if (heightEnd < 0 || heightEnd >= to || reply[heightEnd] != ';') {
            return null;
        }
        int widthEnd = digits(reply, to, heightEnd + 1);
        if (widthEnd != to) {
            return null;
        }
        long height = size(reply, start, heightEnd);
        long width = size(reply, heightEnd + 1, widthEnd);
        if (height <= 0 || width <= 0) {
            return new int[] {0, 0};
        }
        return new int[] {(int) width, (int) height};
    }

    /** The decimal digits in range as a size in 1..Integer.MAX_VALUE, or 0. */
    private static long size(byte[] bytes, int from, int to) {
        long value = 0;
        for (int index = from; index < to; index++) {
            value = value * 10 + (bytes[index] - '0');
            if (value > Integer.MAX_VALUE) {
                return 0;
            }
        }
        return value;
    }
}
