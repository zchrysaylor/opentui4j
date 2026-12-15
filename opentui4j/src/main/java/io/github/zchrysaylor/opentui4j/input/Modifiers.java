package io.github.zchrysaylor.opentui4j.input;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/**
 * Modifier keys held during a key or mouse event, as the native {@code OT_INPUT_MOD_*} bit flags.
 *
 * <p>Immutable; combine values with {@link #or(Modifiers...)}.
 */
public final class Modifiers {
    public static final Modifiers NONE = new Modifiers(0);
    public static final Modifiers SHIFT = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_SHIFT);
    public static final Modifiers ALT = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_ALT);
    public static final Modifiers CTRL = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_CTRL);
    public static final Modifiers SUPER = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_SUPER);
    public static final Modifiers HYPER = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_HYPER);
    public static final Modifiers META = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_META);
    public static final Modifiers CAPS_LOCK = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_CAPS_LOCK);
    public static final Modifiers NUM_LOCK = new Modifiers(OpenTuiConstants.OT_INPUT_MOD_NUM_LOCK);

    private static final int LOCKS = OpenTuiConstants.OT_INPUT_MOD_CAPS_LOCK | OpenTuiConstants.OT_INPUT_MOD_NUM_LOCK;
    private static final String[] NAMES = {"shift", "alt", "ctrl", "super", "hyper", "meta", "caps_lock", "num_lock"};

    private final int bits;

    private Modifiers(int bits) {
        this.bits = bits & 0xff;
    }

    /** Decodes native modifier bits (only the low eight bits are kept). */
    public static Modifiers fromBits(int bits) {
        int masked = bits & 0xff;
        return masked == 0 ? NONE : new Modifiers(masked);
    }

    public int bits() {
        return bits;
    }

    /** The union of this and every given value. */
    public Modifiers or(Modifiers... others) {
        int result = bits;
        for (Modifiers other : others) {
            result |= other.bits;
        }
        return result == bits ? this : fromBits(result);
    }

    /** The bits of this value that are also in {@code other}. */
    public Modifiers and(Modifiers other) {
        return fromBits(bits & other.bits);
    }

    /** This value without the bits of {@code other}. */
    public Modifiers without(Modifiers other) {
        return fromBits(bits & ~other.bits);
    }

    /** Whether every bit of {@code other} is set here. */
    public boolean contains(Modifiers other) {
        return (bits & other.bits) == other.bits;
    }

    public boolean isEmpty() {
        return bits == 0;
    }

    public boolean hasShift() {
        return contains(SHIFT);
    }

    public boolean hasAlt() {
        return contains(ALT);
    }

    public boolean hasCtrl() {
        return contains(CTRL);
    }

    public boolean hasSuper() {
        return contains(SUPER);
    }

    public boolean hasHyper() {
        return contains(HYPER);
    }

    public boolean hasMeta() {
        return contains(META);
    }

    /** The modifiers that change a shortcut's meaning: Caps Lock and Num Lock removed. */
    public Modifiers withoutLocks() {
        return (bits & LOCKS) == 0 ? this : fromBits(bits & ~LOCKS);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Modifiers modifiers && modifiers.bits == bits;
    }

    @Override
    public int hashCode() {
        return bits;
    }

    /** Names such as {@code shift+ctrl}, or {@code NONE}. */
    @Override
    public String toString() {
        if (bits == 0) {
            return "NONE";
        }
        StringBuilder builder = new StringBuilder();
        for (int bit = 0; bit < NAMES.length; bit++) {
            if ((bits & (1 << bit)) != 0) {
                if (!builder.isEmpty()) {
                    builder.append('+');
                }
                builder.append(NAMES[bit]);
            }
        }
        return builder.toString();
    }
}
