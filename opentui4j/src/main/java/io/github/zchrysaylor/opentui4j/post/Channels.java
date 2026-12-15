package io.github.zchrysaylor.opentui4j.post;

/**
 * Which colors of a cell a {@link ColorMatrix} changes. The raw values are the channel mask native color-matrix
 * calls take ({@code opentui.h} defines no named constants for them): 1 foreground, 2 background, 3 both.
 */
public enum Channels {
    /** Text colors only. */
    FOREGROUND(1),
    /** Background colors only. */
    BACKGROUND(2),
    /** Both colors. The default. */
    BOTH(3);

    private final int raw;

    Channels(int raw) {
        this.raw = raw;
    }

    public int raw() {
        return raw;
    }

    public static Channels fromRaw(int raw) {
        for (Channels channels : values()) {
            if (channels.raw == raw) {
                return channels;
            }
        }
        throw new IllegalArgumentException("unknown channel mask " + raw);
    }
}
