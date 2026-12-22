package io.github.zchrysaylor.opentui4j.theme;

import io.github.zchrysaylor.opentui4j.style.Color;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds the OSC queries for a terminal's colors and collects the replies into {@link TerminalColors}, as OpenTUI Core's
 * {@code terminal-palette.ts} does. One instance collects the replies to one round of queries.
 */
public final class TerminalPalette {
    /** Codes of the special colors, in the order of the {@link TerminalColors} components. */
    private static final int[] SPECIAL = {10, 11, 12, 13, 14, 15, 16, 17, 19};
    /** tmux answers only these. */
    private static final int[] SPECIAL_TMUX = {10, 11, 12};
    private static final String ESC = "\u001b";
    private static final String BEL = "\u0007";
    /** Groups 1-2: an OSC 4 reply and its slot, or 3: a special code; 4-6: channels, or 7: {@code #rrggbb} digits. */
    private static final Pattern REPLY = Pattern.compile(
            "\u001b\\](?:(4);(\\d{1,3})|(\\d{1,3}));"
                    + "(?:rgb:([0-9a-fA-F]{1,4})/([0-9a-fA-F]{1,4})/([0-9a-fA-F]{1,4})|#([0-9a-fA-F]{6}))"
                    + "(?:\u0007|\u001b\\\\)");

    private final Color[] palette = new Color[TerminalColors.PALETTE_SIZE];
    private final Color[] special = new Color[SPECIAL.length];
    private final int size;
    private final boolean tmux;

    public TerminalPalette() {
        this(TerminalColors.PALETTE_SIZE, false);
    }

    /**
     * @param size how many palette slots were queried
     * @param tmux whether only the special colors tmux answers were queried
     */
    public TerminalPalette(int size, boolean tmux) {
        this.size = checkSize(size);
        this.tmux = tmux;
    }

    private static int checkSize(int size) {
        if (size < 1 || size > TerminalColors.PALETTE_SIZE) {
            throw new IllegalArgumentException("palette size must be from 1 to 256, got " + size);
        }
        return size;
    }

    // ---- queries ----------------------------------------------------------------------------------------------------

    /**
     * The OSC 4 queries for palette slots 0 to {@code size - 1}, in one packet.
     *
     * @param legacyTmux wrap the packet in tmux's DCS passthrough, which tmux before 3.6 needs
     */
    public static byte[] paletteQuery(int size, boolean legacyTmux) {
        StringBuilder out = new StringBuilder();
        for (int index = 0; index < checkSize(size); index++) {
            out.append(ESC).append("]4;").append(index).append(";?").append(BEL);
        }
        String packet = out.toString();
        if (legacyTmux) {
            packet = ESC + "Ptmux;" + packet.replace(ESC, ESC + ESC) + ESC + "\\";
        }
        return packet.getBytes(StandardCharsets.US_ASCII);
    }

    /** The queries for the special colors, OSC 10-17 and 19, or those tmux answers: OSC 10-12. */
    public static byte[] specialQuery(boolean tmux) {
        StringBuilder out = new StringBuilder();
        for (int code : tmux ? SPECIAL_TMUX : SPECIAL) {
            out.append(ESC).append(']').append(code).append(";?").append(BEL);
        }
        return out.toString().getBytes(StandardCharsets.US_ASCII);
    }

    // ---- replies ----------------------------------------------------------------------------------------------------

    /** Collects every complete color reply in {@code sequence}. Returns whether a color changed. */
    public boolean accept(String sequence) {
        boolean changed = false;
        Matcher reply = REPLY.matcher(sequence);
        while (reply.find()) {
            Color[] target;
            int index;
            if (reply.group(1) != null) {
                target = palette;
                index = Integer.parseInt(reply.group(2));
            } else {
                target = special;
                index = Arrays.binarySearch(SPECIAL, Integer.parseInt(reply.group(3)));
            }
            if (index < 0 || index >= target.length) {
                continue;
            }
            Color color = reply.group(7) != null
                    ? Color.hex(Integer.parseInt(reply.group(7), 16))
                    : Color.rgb(channel(reply.group(4)), channel(reply.group(5)), channel(reply.group(6)));
            changed |= !color.equals(target[index]);
            target[index] = color;
        }
        return changed;
    }

    /** As {@link #accept(String)}, for the raw bytes of one or more replies. */
    public boolean accept(byte[] replies) {
        return accept(new String(Objects.requireNonNull(replies, "replies"), StandardCharsets.ISO_8859_1));
    }

    /** Scales 1 to 4 hex digits to 0 through 255. */
    private static int channel(String digits) {
        int max = (1 << (4 * digits.length())) - 1;
        return (Integer.parseInt(digits, 16) * 255 + max / 2) / max;
    }

    /** Whether every queried color has been reported. */
    public boolean isComplete() {
        int specials = tmux ? SPECIAL_TMUX.length : SPECIAL.length;
        return Arrays.stream(palette, 0, size).allMatch(Objects::nonNull)
                && Arrays.stream(special, 0, specials).allMatch(Objects::nonNull);
    }

    /** The colors collected so far. */
    public TerminalColors colors() {
        return new TerminalColors(Arrays.asList(palette.clone()), special[0], special[1], special[2], special[3],
                special[4], special[5], special[6], special[7], special[8]);
    }

    /** The colors in {@code replies}, which may hold any number of replies. */
    public static TerminalColors parse(String replies) {
        TerminalPalette collector = new TerminalPalette();
        collector.accept(replies);
        return collector.colors();
    }
}
