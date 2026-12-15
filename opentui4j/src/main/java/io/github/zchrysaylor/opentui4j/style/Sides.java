package io.github.zchrysaylor.opentui4j.style;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;

/** Which sides of a box draw a border: an immutable set of {@code OT_BORDER_*} paint-mask bits. */
public record Sides(int bits) {
    public static final Sides NONE = new Sides(OpenTuiConstants.OT_BORDER_NONE);
    public static final Sides LEFT = new Sides(OpenTuiConstants.OT_BORDER_LEFT);
    public static final Sides BOTTOM = new Sides(OpenTuiConstants.OT_BORDER_BOTTOM);
    public static final Sides RIGHT = new Sides(OpenTuiConstants.OT_BORDER_RIGHT);
    public static final Sides TOP = new Sides(OpenTuiConstants.OT_BORDER_TOP);
    public static final Sides ALL = new Sides(OpenTuiConstants.OT_BORDER_ALL);
    /** Left and right, as {@code Edge.HORIZONTAL} means for margin and padding. */
    public static final Sides HORIZONTAL = new Sides(OpenTuiConstants.OT_BORDER_LEFT | OpenTuiConstants.OT_BORDER_RIGHT);
    /** Top and bottom, as {@code Edge.VERTICAL} means for margin and padding. */
    public static final Sides VERTICAL = new Sides(OpenTuiConstants.OT_BORDER_TOP | OpenTuiConstants.OT_BORDER_BOTTOM);

    /** Keeps only the four side bits. */
    public Sides {
        bits &= OpenTuiConstants.OT_BORDER_ALL;
    }

    public Sides or(Sides other) {
        return new Sides(bits | other.bits);
    }

    public Sides and(Sides other) {
        return new Sides(bits & other.bits);
    }

    public Sides without(Sides other) {
        return new Sides(bits & ~other.bits);
    }

    public boolean contains(Sides other) {
        return (bits & other.bits) == other.bits;
    }

    public boolean isEmpty() {
        return bits == 0;
    }
}
