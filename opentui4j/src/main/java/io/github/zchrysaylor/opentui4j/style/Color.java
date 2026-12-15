package io.github.zchrysaylor.opentui4j.style;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * A terminal color: an RGBA snapshot plus the intent native code encodes.
 *
 * <p>The snapshot is the color itself for {@link Intent#RGB}. For indexed and default colors it is the fallback used
 * for blending and for terminals without the matching capability.
 *
 * <p>On the wire a color is {@code uint16_t[4]}: each word's low byte holds R, G, B, A; the high byte of word 0 holds
 * the palette slot and the high byte of word 1 holds the intent ({@code OT_COLOR_RGB}, {@code OT_COLOR_INDEXED},
 * {@code OT_COLOR_DEFAULT}).
 *
 * @param r red, 0-255
 * @param g green, 0-255
 * @param b blue, 0-255
 * @param a alpha, 0-255
 * @param intent how the terminal should interpret the color
 * @param paletteSlot the palette slot for {@link Intent#INDEXED}, otherwise 0
 */
public record Color(int r, int g, int b, int a, Intent intent, int paletteSlot) {

    /** How the terminal should interpret a {@link Color}. */
    public enum Intent {
        /** A literal RGB color. */
        RGB(OpenTuiConstants.OT_COLOR_RGB),
        /** A palette slot. Terminals with a palette use their own color for the slot. */
        INDEXED(OpenTuiConstants.OT_COLOR_INDEXED),
        /** The terminal's default foreground or background. */
        DEFAULT(OpenTuiConstants.OT_COLOR_DEFAULT);

        private final int raw;

        Intent(int raw) {
            this.raw = raw;
        }

        public int raw() {
            return raw;
        }

        /** The intent for a raw value; unknown values decode as {@link #RGB}. */
        public static Intent fromRaw(int raw) {
            return switch (raw) {
                case OpenTuiConstants.OT_COLOR_INDEXED -> INDEXED;
                case OpenTuiConstants.OT_COLOR_DEFAULT -> DEFAULT;
                default -> RGB;
            };
        }
    }

    private static final int SHIFT = OpenTuiConstants.OT_COLOR_META_SHIFT;
    private static final int MASK = OpenTuiConstants.OT_COLOR_CHANNEL_MASK;

    /** The palette snapshots {@code opentui.h} defines, as {@code 0xRRGGBB}. */
    private static final int[] ANSI16 = {
        OpenTuiConstants.OT_COLOR_ANSI_0, OpenTuiConstants.OT_COLOR_ANSI_1, OpenTuiConstants.OT_COLOR_ANSI_2,
        OpenTuiConstants.OT_COLOR_ANSI_3, OpenTuiConstants.OT_COLOR_ANSI_4, OpenTuiConstants.OT_COLOR_ANSI_5,
        OpenTuiConstants.OT_COLOR_ANSI_6, OpenTuiConstants.OT_COLOR_ANSI_7, OpenTuiConstants.OT_COLOR_ANSI_8,
        OpenTuiConstants.OT_COLOR_ANSI_9, OpenTuiConstants.OT_COLOR_ANSI_10, OpenTuiConstants.OT_COLOR_ANSI_11,
        OpenTuiConstants.OT_COLOR_ANSI_12, OpenTuiConstants.OT_COLOR_ANSI_13, OpenTuiConstants.OT_COLOR_ANSI_14,
        OpenTuiConstants.OT_COLOR_ANSI_15,
    };

    public static final Color TRANSPARENT = rgba(0, 0, 0, 0);
    /** The terminal's default foreground, with white as its fallback snapshot. */
    public static final Color DEFAULT_FG = defaultWith(255, 255, 255);
    /** The terminal's default background, with black as its fallback snapshot. */
    public static final Color DEFAULT_BG = defaultWith(0, 0, 0);

    public static final Color BLACK = indexed(0);
    public static final Color RED = indexed(1);
    public static final Color GREEN = indexed(2);
    public static final Color YELLOW = indexed(3);
    public static final Color BLUE = indexed(4);
    public static final Color MAGENTA = indexed(5);
    public static final Color CYAN = indexed(6);
    public static final Color WHITE = indexed(7);
    /** Palette slot 8, "bright black". */
    public static final Color GRAY = indexed(8);
    public static final Color BRIGHT_BLACK = GRAY;
    public static final Color BRIGHT_RED = indexed(9);
    public static final Color BRIGHT_GREEN = indexed(10);
    public static final Color BRIGHT_YELLOW = indexed(11);
    public static final Color BRIGHT_BLUE = indexed(12);
    public static final Color BRIGHT_MAGENTA = indexed(13);
    public static final Color BRIGHT_CYAN = indexed(14);
    public static final Color BRIGHT_WHITE = indexed(15);

    public Color {
        r = checkByte("r", r);
        g = checkByte("g", g);
        b = checkByte("b", b);
        a = checkByte("a", a);
        if (intent == null) {
            throw new NullPointerException("intent");
        }
        if (intent == Intent.INDEXED) {
            paletteSlot = checkByte("paletteSlot", paletteSlot);
        } else {
            paletteSlot = 0;
        }
    }

    private static int checkByte(String name, int value) {
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException(name + " must be 0-255, got " + value);
        }
        return value;
    }

    // ---- factories ------------------------------------------------------------------------------------------------

    public static Color rgb(int r, int g, int b) {
        return rgba(r, g, b, 255);
    }

    public static Color rgba(int r, int g, int b, int a) {
        return new Color(r, g, b, a, Intent.RGB, 0);
    }

    /** An opaque color from {@code 0xRRGGBB}. */
    public static Color hex(int value) {
        return rgb((value >>> 16) & 0xff, (value >>> 8) & 0xff, value & 0xff);
    }

    /** An RGB color from channels 0 to 1; values are clamped and rounded. */
    public static Color fromFloats(float r, float g, float b, float a) {
        return rgba(floatToByte(r), floatToByte(g), floatToByte(b), floatToByte(a));
    }

    /**
     * Native code's float-to-byte conversion: non-finite values become 0, others clamp to 0..1, scale by 255, and
     * round half up.
     */
    public static int floatToByte(float value) {
        if (!Float.isFinite(value)) {
            return 0;
        }
        float scaled = Math.clamp(value, 0f, 1f) * 255f;
        int whole = (int) scaled;
        return whole + (scaled - whole >= 0.5f ? 1 : 0);
    }

    /** A palette slot whose fallback snapshot is the standard xterm color for that slot. */
    public static Color indexed(int slot) {
        checkByte("slot", slot);
        int rgb = ansi256(slot);
        return new Color((rgb >>> 16) & 0xff, (rgb >>> 8) & 0xff, rgb & 0xff, 255, Intent.INDEXED, slot);
    }

    /** A terminal default color with the given fallback snapshot. */
    public static Color defaultWith(int r, int g, int b) {
        return new Color(r, g, b, 255, Intent.DEFAULT, 0);
    }

    public static Color defaultFg() {
        return DEFAULT_FG;
    }

    public static Color defaultBg() {
        return DEFAULT_BG;
    }

    /** The xterm snapshot of a 256-color palette slot, as {@code 0xRRGGBB}. */
    public static int ansi256(int slot) {
        checkByte("slot", slot);
        if (slot < 16) {
            return ANSI16[slot];
        }
        if (slot < 232) {
            int cube = slot - 16;
            return (cubeLevel(cube / 36) << 16) | (cubeLevel(cube / 6 % 6) << 8) | cubeLevel(cube % 6);
        }
        int value = OpenTuiConstants.OT_COLOR_GRAY_BASE + (slot - 232) * OpenTuiConstants.OT_COLOR_GRAY_STEP;
        return (value << 16) | (value << 8) | value;
    }

    private static int cubeLevel(int n) {
        return n == 0 ? 0 : OpenTuiConstants.OT_COLOR_CUBE_BASE + OpenTuiConstants.OT_COLOR_CUBE_STEP * n;
    }

    /** Decodes native color words. Unknown intents decode as RGB. */
    public static Color fromRaw(short w0, short w1, short w2, short w3) {
        Intent intent = Intent.fromRaw((Short.toUnsignedInt(w1) >>> SHIFT) & MASK);
        int slot = (Short.toUnsignedInt(w0) >>> SHIFT) & MASK;
        return new Color(w0 & MASK, w1 & MASK, w2 & MASK, w3 & MASK, intent, slot);
    }

    /** Decodes native color words from a four-element array. */
    public static Color fromRaw(short[] raw) {
        if (raw.length != 4) {
            throw new IllegalArgumentException("a color is four words, got " + raw.length);
        }
        return fromRaw(raw[0], raw[1], raw[2], raw[3]);
    }

    /** Reads the four native color words at {@code offset}. */
    public static Color readFrom(MemorySegment seg, long offset) {
        return fromRaw(
                seg.get(ValueLayout.JAVA_SHORT_UNALIGNED, offset),
                seg.get(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 2),
                seg.get(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 4),
                seg.get(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 6));
    }

    // ---- parsing --------------------------------------------------------------------------------------------------

    private static final Map<String, Color> NAMED = Map.ofEntries(
            Map.entry("transparent", TRANSPARENT),
            Map.entry("default", DEFAULT_FG),
            Map.entry("black", BLACK),
            Map.entry("red", RED),
            Map.entry("green", GREEN),
            Map.entry("yellow", YELLOW),
            Map.entry("blue", BLUE),
            Map.entry("magenta", MAGENTA),
            Map.entry("cyan", CYAN),
            Map.entry("white", WHITE),
            Map.entry("gray", GRAY),
            Map.entry("grey", GRAY),
            Map.entry("brightblack", BRIGHT_BLACK),
            Map.entry("brightred", BRIGHT_RED),
            Map.entry("brightgreen", BRIGHT_GREEN),
            Map.entry("brightyellow", BRIGHT_YELLOW),
            Map.entry("brightblue", BRIGHT_BLUE),
            Map.entry("brightmagenta", BRIGHT_MAGENTA),
            Map.entry("brightcyan", BRIGHT_CYAN),
            Map.entry("brightwhite", BRIGHT_WHITE),
            // CSS names that are not ANSI names, as literal RGB.
            Map.entry("orange", hex(0xffa500)),
            Map.entry("purple", hex(0x800080)),
            Map.entry("pink", hex(0xffc0cb)),
            Map.entry("brown", hex(0xa52a2a)),
            Map.entry("silver", hex(0xc0c0c0)),
            Map.entry("navy", hex(0x000080)),
            Map.entry("teal", hex(0x008080)),
            Map.entry("olive", hex(0x808000)),
            Map.entry("maroon", hex(0x800000)),
            Map.entry("lime", hex(0x00ff00)),
            Map.entry("aqua", hex(0x00ffff)),
            Map.entry("fuchsia", hex(0xff00ff)),
            Map.entry("indigo", hex(0x4b0082)),
            Map.entry("violet", hex(0xee82ee)),
            Map.entry("gold", hex(0xffd700)),
            Map.entry("coral", hex(0xff7f50)),
            Map.entry("salmon", hex(0xfa8072)),
            Map.entry("crimson", hex(0xdc143c)),
            Map.entry("lightgray", hex(0xd3d3d3)),
            Map.entry("lightgrey", hex(0xd3d3d3)),
            Map.entry("darkgray", hex(0xa9a9a9)),
            Map.entry("darkgrey", hex(0xa9a9a9)));

    /**
     * Parses {@code #rgb}, {@code #rgba}, {@code #rrggbb}, or {@code #rrggbbaa} (the {@code #} is optional), as Core's
     * {@code RGBA.fromHex} does for valid input, or a color name.
     *
     * <p>Names are case-insensitive and ignore {@code -}, {@code _}, and spaces. The ANSI names ({@code black},
     * {@code red}, ..., {@code white}, {@code gray}, and {@code bright-*}) are palette slots, so they follow the
     * terminal's palette; {@code transparent} is {@link #TRANSPARENT}, {@code default} is {@link #DEFAULT_FG}, and
     * other CSS names such as {@code orange} are literal RGB.
     *
     * @throws IllegalArgumentException if the text is not a color
     */
    public static Color parse(String text) {
        return tryParse(text).orElseThrow(() -> new IllegalArgumentException(
                "expected a color as #rgb, #rgba, #rrggbb, #rrggbbaa, or a name, got \"" + text + "\""));
    }

    /** As {@link #parse(String)}, returning empty instead of throwing. */
    public static Optional<Color> tryParse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String trimmed = text.strip();
        boolean hash = trimmed.startsWith("#");
        String digits = hash ? trimmed.substring(1) : trimmed;
        Optional<Color> hex = parseHex(digits);
        if (hex.isPresent() || hash) {
            return hex;
        }
        String name = trimmed.toLowerCase(Locale.ROOT).replace("-", "").replace("_", "").replace(" ", "");
        return Optional.ofNullable(NAMED.get(name));
    }

    private static Optional<Color> parseHex(String digits) {
        int length = digits.length();
        if (length != 3 && length != 4 && length != 6 && length != 8) {
            return Optional.empty();
        }
        long value = 0;
        for (int i = 0; i < length; i++) {
            int digit = Character.digit(digits.charAt(i), 16);
            if (digit < 0) {
                return Optional.empty();
            }
            value = (value << 4) | digit;
        }
        int v = (int) value;
        return Optional.of(switch (length) {
            case 3 -> rgb(nibble(v, 8), nibble(v, 4), nibble(v, 0));
            case 4 -> rgba(nibble(v, 12), nibble(v, 8), nibble(v, 4), nibble(v, 0));
            case 6 -> hex(v);
            default -> rgba((v >>> 24) & 0xff, (v >>> 16) & 0xff, (v >>> 8) & 0xff, v & 0xff);
        });
    }

    private static int nibble(int value, int shift) {
        return ((value >>> shift) & 0xf) * 17;
    }

    // ---- operations -----------------------------------------------------------------------------------------------

    /** This color with another alpha; the intent stays. */
    public Color withAlpha(int a) {
        return new Color(r, g, b, a, intent, paletteSlot);
    }

    /**
     * Mixes {@code overlay} over this color: {@code alpha} of the way from this snapshot to the overlay's, weighted
     * by the overlay's own alpha. 0 returns this color unchanged, and a full-weight opaque overlay returns the overlay
     * unchanged; colors in between are RGB.
     */
    public Color blend(Color overlay, double alpha) {
        double weight = Math.clamp(alpha, 0.0, 1.0) * (overlay.a / 255.0);
        if (weight <= 0.0) {
            return this;
        }
        if (weight >= 1.0) {
            return overlay;
        }
        return rgba(mix(r, overlay.r, weight), mix(g, overlay.g, weight), mix(b, overlay.b, weight),
                mix(a, 255, weight));
    }

    /** Alias of {@link #blend(Color, double)}. */
    public Color tint(Color overlay, double alpha) {
        return blend(overlay, alpha);
    }

    /**
     * The color {@code t} of the way from this color to {@code to}, mixing all four channels without regard to alpha.
     * The ends keep their own intent; colors in between are RGB.
     */
    public Color interpolate(Color to, double t) {
        if (t == 0.0) {
            return this;
        }
        if (t == 1.0) {
            return to;
        }
        return rgba(mix(r, to.r, t), mix(g, to.g, t), mix(b, to.b, t), mix(a, to.a, t));
    }

    /** An RGB color with each channel scaled down by {@code amount}, from 0 (unchanged) to 1 (black). Alpha stays. */
    public Color darken(float amount) {
        float scale = 1f - Math.clamp(amount, 0f, 1f);
        return rgba(Math.round(r * scale), Math.round(g * scale), Math.round(b * scale), a);
    }

    private static int mix(int from, int to, double t) {
        return Math.clamp(Math.round(from + (to - from) * t), 0, 255);
    }

    public boolean isTransparent() {
        return a == 0;
    }

    /** The snapshot as {@code 0xRRGGBB}. */
    public int rgbValue() {
        return (r << 16) | (g << 8) | b;
    }

    // ---- wire encoding --------------------------------------------------------------------------------------------

    public short word0() {
        return (short) (r | (paletteSlot << SHIFT));
    }

    public short word1() {
        return (short) (g | (intent.raw() << SHIFT));
    }

    public short word2() {
        return (short) b;
    }

    public short word3() {
        return (short) a;
    }

    /** The native color words: RGBA bytes in the low bytes, palette slot and intent in the high bytes. */
    public short[] toRaw() {
        return new short[] {word0(), word1(), word2(), word3()};
    }

    /** Writes the four native color words at {@code offset}. */
    public void writeTo(MemorySegment seg, long offset) {
        seg.set(ValueLayout.JAVA_SHORT_UNALIGNED, offset, word0());
        seg.set(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 2, word1());
        seg.set(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 4, word2());
        seg.set(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 6, word3());
    }

    @Override
    public String toString() {
        String hex = String.format(Locale.ROOT, "#%02x%02x%02x%02x", r, g, b, a);
        return switch (intent) {
            case RGB -> "Color(" + hex + ")";
            case INDEXED -> "Color(indexed " + paletteSlot + ", " + hex + ")";
            case DEFAULT -> "Color(default, " + hex + ")";
        };
    }
}
