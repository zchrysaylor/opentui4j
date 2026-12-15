package io.github.zchrysaylor.opentui4j.parts;

import java.math.BigDecimal;

/** Decimal-safe arithmetic for stepped values: {@code 0.1 + 0.2} is {@code 0.3}, as tuiparts' {@code addDecimal}. */
public final class Decimals {
    private Decimals() {}

    /** {@code value + delta} computed on the shortest decimal representations of both. */
    public static double add(double value, double delta) {
        return BigDecimal.valueOf(value).add(BigDecimal.valueOf(delta)).doubleValue();
    }

    /** {@code value * factor} computed on the shortest decimal representations of both. */
    public static double multiply(double value, double factor) {
        return BigDecimal.valueOf(value).multiply(BigDecimal.valueOf(factor)).doubleValue();
    }

    /** {@code base + index * step}, decimal-safe. */
    public static double offset(double base, long index, double step) {
        return BigDecimal.valueOf(base).add(BigDecimal.valueOf(step).multiply(BigDecimal.valueOf(index))).doubleValue();
    }

    /** Formats a value without a trailing {@code .0} for whole numbers and without float noise. */
    public static String format(double value) {
        BigDecimal decimal = BigDecimal.valueOf(value).stripTrailingZeros();
        return decimal.scale() <= 0 ? decimal.toBigInteger().toString() : decimal.toPlainString();
    }
}
