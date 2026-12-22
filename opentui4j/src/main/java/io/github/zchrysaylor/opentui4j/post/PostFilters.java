package io.github.zchrysaylor.opentui4j.post;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.nativeapi.MutableGrid;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/**
 * Ready-made {@link Filter}s, a port of OpenTUI Core's {@code post/filters.ts}. Add them with {@code App.addFilter}.
 *
 * <p>{@link PostEffects} has the effects that keep state between frames.
 */
public final class PostFilters {
    /** Characters from dark to bright. */
    public static final String ASCII_RAMP =
            " .'`^\"\",:;Il!i><~+_-?][}{1)(|\\/tfjrxnuvczXYUJCLQ0OZmwqpdbkhao*#MW&8%B@$";

    private static final Filter NOTHING = (surface, elapsedMs) -> { };

    private PostFilters() {}

    // ---- colors ------------------------------------------------------------------------------------------------------

    static float channel(int value) {
        return value / 255f;
    }

    static float luminance(Color color) {
        return 0.299f * channel(color.r()) + 0.587f * channel(color.g()) + 0.114f * channel(color.b());
    }

    /** An RGB color with {@code base}'s alpha; channels are clamped. */
    static Color withRgb(Color base, float r, float g, float b) {
        return Color.rgba(Color.floatToByte(r), Color.floatToByte(g), Color.floatToByte(b), base.a());
    }

    // ---- filters -----------------------------------------------------------------------------------------------------

    /** {@link #scanlines(float, int)} that dims every other row to 80%, Core's defaults. */
    public static Filter scanlines() {
        return scanlines(0.8f, 2);
    }

    /**
     * Multiplies the background of every {@code step}th row, from the first, by {@code strength}: 1 changes nothing and 0
     * is black. Text keeps its colors. A {@code step} below 1 changes nothing.
     */
    public static Filter scanlines(float strength, int step) {
        if (strength == 1f || step < 1) {
            return NOTHING;
        }
        ColorMatrix dim = ColorMatrix.scale(strength).channels(Channels.BACKGROUND);
        return (surface, elapsedMs) -> surface.colorMatrixWeighted(dim, (x, y) -> y % step == 0 ? 1f : 0f);
    }

    /** Mixes colors toward their negative by {@code strength}, from 0 (unchanged) to 1 (inverted). */
    public static Filter invert(float strength) {
        return strength == 0f ? NOTHING : ColorMatrix.INVERT.strength(strength);
    }

    /** {@link #noise(float, RandomGenerator)} that differs in every run. */
    public static Filter noise(float strength) {
        return noise(strength, null);
    }

    /**
     * Brightens or dims each cell by a random share, up to {@code strength}, of its brightness, anew in every frame.
     * {@code random} makes it repeatable; {@code null} picks one.
     */
    public static Filter noise(float strength, RandomGenerator random) {
        if (strength == 0f) {
            return NOTHING;
        }
        ColorMatrix brighten = ColorMatrix.scale(1f + strength);
        ColorMatrix dim = ColorMatrix.scale(1f - strength);
        return ((Filter) (surface, elapsedMs) -> {
            RandomGenerator source = random != null ? random : ThreadLocalRandom.current();
            int width = surface.width();
            float[] amounts = new float[width * surface.height()];
            for (int i = 0; i < amounts.length; i++) {
                amounts[i] = (source.nextFloat() - 0.5f) * 2f;
            }
            // Cell weights cannot be negative, so the dimmed cells take a pass of their own.
            surface.colorMatrixWeighted(brighten, (x, y) -> Math.max(0f, amounts[y * width + x]));
            surface.colorMatrixWeighted(dim, (x, y) -> Math.max(0f, -amounts[y * width + x]));
        }).asAnimated();
    }

    /** {@link #chromaticAberration(int)} with Core's default strength of 1. */
    public static Filter chromaticAberration() {
        return chromaticAberration(1);
    }

    /**
     * Pulls the red and blue of text apart, more toward the edges: at the far edge each comes from a cell about
     * {@code strength} columns away.
     */
    public static Filter chromaticAberration(int strength) {
        if (strength == 0) {
            return NOTHING;
        }
        return (surface, elapsedMs) -> {
            int width = surface.width();
            int height = surface.height();
            float centerX = width / 2f;
            float centerY = height / 2f;
            Color[] row = new Color[width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    row[x] = surface.fg(x, y);
                }
                for (int x = 0; x < width; x++) {
                    double distance = Math.hypot(x - centerX, y - centerY);
                    int offset = (int) Math.round(distance / Math.max(centerX, centerY) * strength);
                    Color red = row[Math.clamp(x - offset, 0, width - 1)];
                    Color blue = row[Math.clamp(x + offset, 0, width - 1)];
                    Color own = row[x];
                    Color shifted = Color.rgba(red.r(), own.g(), blue.b(), own.a());
                    if (shifted.rgbValue() != own.rgbValue()) {
                        surface.setFg(x, y, shifted);
                    }
                }
            }
        };
    }

    /** {@link #asciiArt(String, Color, Color)} with {@link #ASCII_RAMP} in white on black. */
    public static Filter asciiArt() {
        return asciiArt(ASCII_RAMP, Color.rgb(255, 255, 255), Color.rgb(0, 0, 0));
    }

    /**
     * Replaces every cell's character with one from {@code ramp}, which goes from dark to bright, by the brightness of
     * the cell's background, and paints all cells in {@code fg} on {@code bg}. Image cells keep their content.
     */
    public static Filter asciiArt(String ramp, Color fg, Color bg) {
        int[] characters = Objects.requireNonNull(ramp, "ramp").codePoints().toArray();
        if (characters.length == 0) {
            throw new IllegalArgumentException("the ramp needs at least one character");
        }
        ColorMatrix foreground = solid(fg).channels(Channels.FOREGROUND);
        ColorMatrix background = solid(bg).channels(Channels.BACKGROUND);
        return (surface, elapsedMs) -> {
            for (int y = 0; y < surface.height(); y++) {
                for (int x = 0; x < surface.width(); x++) {
                    int index = (int) (luminance(surface.bg(x, y)) * characters.length);
                    int character = characters[Math.min(characters.length - 1, index)];
                    try {
                        surface.setCodePoint(x, y, character);
                    } catch (OpenTuiException error) {
                        // Only cells that hold an image, or a glyph in a frame with images, may refuse.
                        if (surface.codePoint(x, y) != MutableGrid.NOT_A_CODE_POINT) {
                            throw error;
                        }
                    }
                }
            }
            surface.colorMatrix(foreground);
            surface.colorMatrix(background);
        };
    }

    /** A matrix that turns every opaque color into {@code color}. */
    private static ColorMatrix solid(Color color) {
        return ColorMatrix.tint(color, 1f);
    }

    /** Adds {@code amount} to every channel: positive brightens, negative darkens. */
    public static Filter brightness(float amount) {
        return amount == 0f ? NOTHING : ColorMatrix.brightness(amount);
    }

    /** Multiplies every channel by {@code gain}, at least 0. */
    public static Filter gain(float gain) {
        return gain == 1f ? NOTHING : ColorMatrix.gain(gain);
    }

    /** Scales saturation: 0 is gray, 1 changes nothing, and more saturates. */
    public static Filter saturation(float saturation) {
        return saturation == 1f ? NOTHING : ColorMatrix.saturation(saturation);
    }

    /** Makes bright cells glow onto the cells around them. */
    public static final class BloomEffect implements Filter {
        private float threshold;
        private float strength;
        private int radius;

        /** Core's defaults: threshold 0.8, strength 0.2, radius 2. */
        public BloomEffect() {
            this(0.8f, 0.2f, 2);
        }

        public BloomEffect(float threshold, float strength, int radius) {
            threshold(threshold);
            strength(strength);
            radius(radius);
        }

        public float threshold() {
            return threshold;
        }

        /** The brightness, from 0 to 1, above which a cell glows. */
        public BloomEffect threshold(float threshold) {
            this.threshold = Float.isNaN(threshold) ? 0f : Math.clamp(threshold, 0f, 1f);
            return this;
        }

        public float strength() {
            return strength;
        }

        /** How much light the brightest cells add next to them, at least 0. */
        public BloomEffect strength(float strength) {
            this.strength = Float.isNaN(strength) ? 0f : Math.max(0f, strength);
            return this;
        }

        public int radius() {
            return radius;
        }

        /** How many cells the glow reaches, at least 0. */
        public BloomEffect radius(int radius) {
            this.radius = Math.max(0, radius);
            return this;
        }

        @Override
        public void apply(Surface surface, double elapsedMs) {
            if (strength <= 0f || radius <= 0) {
                return;
            }
            int width = surface.width();
            int height = surface.height();
            float[] light = new float[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    float brightness = Math.max(luminance(surface.fg(x, y)), luminance(surface.bg(x, y)));
                    if (brightness > threshold) {
                        spread(light, width, height, x, y, (brightness - threshold) / (1f - threshold + 1e-6f));
                    }
                }
            }
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    float add = light[y * width + x];
                    if (add > 0f) {
                        surface.setFg(x, y, lit(surface.fg(x, y), add));
                        surface.setBg(x, y, lit(surface.bg(x, y), add));
                    }
                }
            }
        }

        private void spread(float[] light, int width, int height, int x, int y, float intensity) {
            long radiusSquared = (long) radius * radius;
            for (int dy = -radius; dy <= radius; dy++) {
                int toY = y + dy;
                if (toY < 0 || toY >= height) {
                    continue;
                }
                for (int dx = -radius; dx <= radius; dx++) {
                    int toX = x + dx;
                    if (toX < 0 || toX >= width) {
                        continue;
                    }
                    long distanceSquared = (long) dx * dx + (long) dy * dy;
                    if (distanceSquared == 0 || distanceSquared > radiusSquared) {
                        continue;
                    }
                    light[toY * width + toX] += intensity * strength * (1f - (float) distanceSquared / radiusSquared);
                }
            }
        }

        private static Color lit(Color color, float add) {
            return withRgb(color, channel(color.r()) + add, channel(color.g()) + add, channel(color.b()) + add);
        }
    }
}
