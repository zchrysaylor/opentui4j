package io.opentui.layout;

import io.opentui.sys.OpenTuiConstants;

/**
 * A layout length in terminal cells or percent, with its native {@code OT_UNIT_*} encoding.
 *
 * @param unit {@code OT_UNIT_UNDEFINED}, {@code OT_UNIT_POINT}, {@code OT_UNIT_PERCENT}, or {@code OT_UNIT_AUTO}
 * @param value the amount; {@code NaN} for undefined and auto
 */
public record Length(int unit, float value) {
    /** Clears the property. */
    public static final Length UNDEFINED = new Length(OpenTuiConstants.OT_UNIT_UNDEFINED, Float.NaN);
    /** Lets layout choose. Supported for width, height, flex basis, margin, and position. */
    public static final Length AUTO = new Length(OpenTuiConstants.OT_UNIT_AUTO, Float.NaN);

    public Length {
        if (unit != OpenTuiConstants.OT_UNIT_POINT && unit != OpenTuiConstants.OT_UNIT_PERCENT) {
            if (unit != OpenTuiConstants.OT_UNIT_UNDEFINED && unit != OpenTuiConstants.OT_UNIT_AUTO) {
                throw new IllegalArgumentException("unknown unit " + unit);
            }
            value = Float.NaN;
        }
    }

    /** Terminal cells. */
    public static Length cells(float value) {
        return new Length(OpenTuiConstants.OT_UNIT_POINT, value);
    }

    /** Percent of the parent, 0 through 100. */
    public static Length percent(float value) {
        return new Length(OpenTuiConstants.OT_UNIT_PERCENT, value);
    }

    public static Length auto() {
        return AUTO;
    }

    public static Length undefined() {
        return UNDEFINED;
    }

    /** The length native code reports; unknown units decode as {@link #UNDEFINED}. */
    public static Length decode(int unit, float value) {
        if (unit == OpenTuiConstants.OT_UNIT_POINT) {
            return cells(value);
        }
        if (unit == OpenTuiConstants.OT_UNIT_PERCENT) {
            return percent(value);
        }
        if (unit == OpenTuiConstants.OT_UNIT_AUTO) {
            return AUTO;
        }
        return UNDEFINED;
    }

    public boolean isUndefined() {
        return unit == OpenTuiConstants.OT_UNIT_UNDEFINED;
    }

    public boolean isAuto() {
        return unit == OpenTuiConstants.OT_UNIT_AUTO;
    }

    public boolean isCells() {
        return unit == OpenTuiConstants.OT_UNIT_POINT;
    }

    public boolean isPercent() {
        return unit == OpenTuiConstants.OT_UNIT_PERCENT;
    }

    @Override
    public String toString() {
        return switch (unit) {
            case OpenTuiConstants.OT_UNIT_POINT -> "Length[" + value + " cells]";
            case OpenTuiConstants.OT_UNIT_PERCENT -> "Length[" + value + "%]";
            case OpenTuiConstants.OT_UNIT_AUTO -> "Length[auto]";
            default -> "Length[undefined]";
        };
    }
}
