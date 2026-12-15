package io.github.zchrysaylor.opentui4j.style;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * Text attributes: an immutable set of {@code OT_ATTR_*} bits. Native code accepts the low eight bits; a packed
 * attribute word also carries a hyperlink id above {@code OT_ATTR_LINK_SHIFT}.
 */
public record Attributes(int bits) {
    public static final Attributes NONE = new Attributes(0);
    public static final Attributes BOLD = new Attributes(OpenTuiConstants.OT_ATTR_BOLD);
    public static final Attributes DIM = new Attributes(OpenTuiConstants.OT_ATTR_DIM);
    public static final Attributes ITALIC = new Attributes(OpenTuiConstants.OT_ATTR_ITALIC);
    public static final Attributes UNDERLINE = new Attributes(OpenTuiConstants.OT_ATTR_UNDERLINE);
    public static final Attributes BLINK = new Attributes(OpenTuiConstants.OT_ATTR_BLINK);
    public static final Attributes INVERSE = new Attributes(OpenTuiConstants.OT_ATTR_INVERSE);
    public static final Attributes HIDDEN = new Attributes(OpenTuiConstants.OT_ATTR_HIDDEN);
    public static final Attributes STRIKETHROUGH = new Attributes(OpenTuiConstants.OT_ATTR_STRIKETHROUGH);

    private static final int BASE = OpenTuiConstants.OT_ATTR_BASE_MASK;
    private static final int LINK_SHIFT = OpenTuiConstants.OT_ATTR_LINK_SHIFT;
    private static final int LINK_MASK = OpenTuiConstants.OT_ATTR_LINK_MASK;

    /** Keeps only the low eight attribute bits. */
    public Attributes {
        bits &= BASE;
    }

    public static Attributes of(Attributes... attributes) {
        int bits = 0;
        for (Attributes attribute : attributes) {
            bits |= attribute.bits;
        }
        return new Attributes(bits);
    }

    public static Attributes fromBits(int bits) {
        return new Attributes(bits);
    }

    public Attributes or(Attributes other) {
        return new Attributes(bits | other.bits);
    }

    public Attributes and(Attributes other) {
        return new Attributes(bits & other.bits);
    }

    /** These attributes without {@code other}'s. */
    public Attributes without(Attributes other) {
        return new Attributes(bits & ~other.bits);
    }

    public boolean contains(Attributes other) {
        return (bits & other.bits) == other.bits;
    }

    public boolean isEmpty() {
        return bits == 0;
    }

    /** The packed native attribute word: these bits plus {@code linkId} (24 bits) above {@code OT_ATTR_LINK_SHIFT}. */
    public int packWithLink(int linkId) {
        if ((linkId & ~LINK_MASK) != 0) {
            throw new IllegalArgumentException("link id must fit in 24 bits, got " + linkId);
        }
        return bits | (linkId << LINK_SHIFT);
    }

    /** The attribute bits of a packed native attribute word. */
    public static Attributes fromPacked(int packed) {
        return new Attributes(packed & BASE);
    }

    /** The hyperlink id of a packed native attribute word; 0 means no link. */
    public static int linkIdFromPacked(int packed) {
        return (packed >>> LINK_SHIFT) & LINK_MASK;
    }

    @Override
    public String toString() {
        if (bits == 0) {
            return "Attributes[NONE]";
        }
        StringBuilder out = new StringBuilder("Attributes[");
        String[] names = {"BOLD", "DIM", "ITALIC", "UNDERLINE", "BLINK", "INVERSE", "HIDDEN", "STRIKETHROUGH"};
        boolean first = true;
        for (int i = 0; i < names.length; i++) {
            if ((bits & (1 << i)) != 0) {
                if (!first) {
                    out.append('|');
                }
                out.append(names[i]);
                first = false;
            }
        }
        return out.append(']').toString();
    }
}
