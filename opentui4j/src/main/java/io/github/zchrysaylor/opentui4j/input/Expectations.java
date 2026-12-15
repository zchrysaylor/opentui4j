package io.github.zchrysaylor.opentui4j.input;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** What replies the native input parser should expect, as {@code OT_INPUT_EXPECT_*} bit flags. Immutable. */
public final class Expectations {
    public static final Expectations NONE = new Expectations(0);
    public static final Expectations REPLIES = new Expectations(OpenTuiConstants.OT_INPUT_EXPECT_REPLIES);
    public static final Expectations KITTY_KEYBOARD = new Expectations(OpenTuiConstants.OT_INPUT_EXPECT_KITTY_KEYBOARD);
    public static final Expectations CURSOR_POSITION =
            new Expectations(OpenTuiConstants.OT_INPUT_EXPECT_CURSOR_POSITION);
    public static final Expectations SENTINEL = new Expectations(OpenTuiConstants.OT_INPUT_EXPECT_SENTINEL);
    public static final Expectations ESCAPE_PREFIX = new Expectations(OpenTuiConstants.OT_INPUT_EXPECT_ESCAPE_PREFIX);

    private final int bits;

    private Expectations(int bits) {
        this.bits = bits;
    }

    public static Expectations fromBits(int bits) {
        return bits == 0 ? NONE : new Expectations(bits);
    }

    public int bits() {
        return bits;
    }

    public Expectations or(Expectations... others) {
        int result = bits;
        for (Expectations other : others) {
            result |= other.bits;
        }
        return fromBits(result);
    }

    public Expectations without(Expectations other) {
        return fromBits(bits & ~other.bits);
    }

    public boolean contains(Expectations other) {
        return (bits & other.bits) == other.bits;
    }

    public boolean isEmpty() {
        return bits == 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Expectations expectations && expectations.bits == bits;
    }

    @Override
    public int hashCode() {
        return bits;
    }

    @Override
    public String toString() {
        return "Expectations[0x" + Integer.toHexString(bits) + "]";
    }
}
