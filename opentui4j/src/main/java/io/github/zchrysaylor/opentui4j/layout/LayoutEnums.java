package io.github.zchrysaylor.opentui4j.layout;

import java.util.function.ToIntFunction;

/** The native-value lookup shared by the layout enums. */
final class LayoutEnums {
    private LayoutEnums() {}

    /**
     * The constant among {@code values} whose native value is {@code value}.
     *
     * @throws IllegalArgumentException {@code "unknown <name> <value>"} when none matches
     */
    static <E extends Enum<E>> E fromRaw(E[] values, ToIntFunction<E> raw, int value, String name) {
        for (E constant : values) {
            if (raw.applyAsInt(constant) == value) {
                return constant;
            }
        }
        throw new IllegalArgumentException("unknown " + name + " " + value);
    }
}
