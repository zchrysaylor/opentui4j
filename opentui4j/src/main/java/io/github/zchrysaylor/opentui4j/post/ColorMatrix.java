package io.github.zchrysaylor.opentui4j.post;

import io.github.zchrysaylor.opentui4j.style.Color;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Arrays;
import java.util.Objects;

/**
 * A 4x4 matrix that transforms cell colors, as OpenTUI Core's post-processing matrices do. Immutable.
 *
 * <p>Each row gives one output channel (red, green, blue, alpha) as a weighted sum of the input red, green, blue,
 * and alpha, all from 0 to 1. The result is blended with the original color by {@link #strength()} and clamped.
 * Because the fourth column multiplies alpha, it acts as an offset for opaque colors. A transformed cell's colors
 * become RGB colors: palette and terminal-default colors are transformed through their fallback snapshots.
 */
public final class ColorMatrix implements Filter {
    private static final float[] LUMA = {0.299f, 0.587f, 0.114f, 0f};
    private static final float[] ZERO = {0f, 0f, 0f, 0f};

    public static final ColorMatrix IDENTITY = rgb(row(1, 0, 0, 0), row(0, 1, 0, 0), row(0, 0, 1, 0));
    public static final ColorMatrix SEPIA = rgb(
            row(0.393f, 0.769f, 0.189f, 0), row(0.349f, 0.686f, 0.168f, 0), row(0.272f, 0.534f, 0.131f, 0));
    public static final ColorMatrix GRAYSCALE = rgb(LUMA, LUMA, LUMA);
    public static final ColorMatrix INVERT = rgb(row(-1, 0, 0, 1), row(0, -1, 0, 1), row(0, 0, -1, 1));
    public static final ColorMatrix GREENSCALE = rgb(ZERO, LUMA, ZERO);
    public static final ColorMatrix ACHROMATOPSIA = GRAYSCALE;
    public static final ColorMatrix PROTANOPIA_SIMULATION = rgb(
            row(0.567f, 0.433f, 0, 0), row(0.558f, 0.442f, 0, 0), row(0, 0.242f, 0.758f, 0));
    public static final ColorMatrix DEUTERANOPIA_SIMULATION = rgb(
            row(0.625f, 0.375f, 0, 0), row(0.7f, 0.3f, 0, 0), row(0, 0.3f, 0.7f, 0));
    public static final ColorMatrix TRITANOPIA_SIMULATION = rgb(
            row(0.95f, 0.05f, 0, 0), row(0, 0.433f, 0.567f, 0), row(0, 0.475f, 0.525f, 0));
    public static final ColorMatrix PROTANOPIA_COMPENSATION = rgb(
            row(1, 0.2f, 0, 0), row(0, 0.9f, 0.1f, 0), row(0, 0.1f, 0.9f, 0));
    public static final ColorMatrix DEUTERANOPIA_COMPENSATION = rgb(
            row(0.9f, 0.1f, 0, 0), row(0.2f, 0.8f, 0, 0), row(0, 0, 1, 0));
    public static final ColorMatrix TRITANOPIA_COMPENSATION = rgb(
            row(1, 0, 0, 0), row(0, 0.9f, 0.1f, 0), row(0.1f, 0, 0.9f, 0));
    public static final ColorMatrix TECHNICOLOR = rgb(
            row(1.5f, -0.2f, -0.3f, 0), row(-0.3f, 1.4f, -0.1f, 0), row(-0.2f, -0.2f, 1.4f, 0));
    public static final ColorMatrix SOLARIZATION = rgb(
            row(-0.5f, 0.5f, 0.5f, 0), row(0.5f, -0.5f, 0.5f, 0), row(0.5f, 0.5f, -0.5f, 0));
    public static final ColorMatrix SYNTHWAVE = rgb(
            row(1, 0, 0.25f, 0), row(0.1f, 0.1f, 0.1f, 0), row(0.25f, 0, 1, 0));

    private final float[] values;
    private final float strength;
    private final Channels channels;

    private ColorMatrix(float[] values, float strength, Channels channels) {
        this.values = values;
        this.strength = strength;
        this.channels = channels;
    }

    private static float[] row(float r, float g, float b, float a) {
        return new float[] {r, g, b, a};
    }

    /** Rows 0 to 2 of a matrix that keeps alpha. */
    private static ColorMatrix rgb(float[] r, float[] g, float[] b) {
        float[] values = new float[16];
        System.arraycopy(r, 0, values, 0, 4);
        System.arraycopy(g, 0, values, 4, 4);
        System.arraycopy(b, 0, values, 8, 4);
        values[15] = 1f;
        return new ColorMatrix(values, 1f, Channels.BOTH);
    }

    /** A matrix that scales red, green, and blue by {@code s*} and adds the offsets {@code o*} for opaque colors. */
    private static ColorMatrix diag(float sr, float sg, float sb, float or, float og, float ob) {
        return rgb(row(sr, 0, 0, or), row(0, sg, 0, og), row(0, 0, sb, ob));
    }

    /** A matrix from 16 row-major values, at full strength on both channels. */
    public static ColorMatrix of(float... values) {
        if (values.length != 16) {
            throw new IllegalArgumentException("a color matrix has 16 values, got " + values.length);
        }
        return new ColorMatrix(values.clone(), 1f, Channels.BOTH);
    }

    /** A matrix from 16 row-major values with the given strength and channels. */
    public static ColorMatrix of(float[] values, float strength, Channels channels) {
        return of(values).strength(strength).channels(channels);
    }

    // ---- presets --------------------------------------------------------------------------------------------------

    public static ColorMatrix identity() {
        return IDENTITY;
    }

    public static ColorMatrix grayscale() {
        return GRAYSCALE;
    }

    public static ColorMatrix sepia() {
        return SEPIA;
    }

    /** A photographic negative of opaque colors: each channel becomes one minus itself. */
    public static ColorMatrix invert() {
        return INVERT;
    }

    /** Adds {@code amount} to each channel of opaque colors: positive brightens, negative darkens. */
    public static ColorMatrix brightness(float amount) {
        return diag(1, 1, 1, amount, amount, amount);
    }

    /** Multiplies each channel by {@code gain}, at least 0. */
    public static ColorMatrix gain(float gain) {
        return scale(Math.max(gain, 0f));
    }

    /**
     * Scales contrast around mid-gray for opaque colors: 0 is flat gray, 1 leaves colors, larger values increase
     * contrast. Negative values count as 0.
     */
    public static ColorMatrix contrast(float contrast) {
        float c = Math.max(contrast, 0f);
        float offset = 0.5f * (1f - c);
        return diag(c, c, c, offset, offset, offset);
    }

    /**
     * Scales saturation: 0 is luminance gray, 1 leaves colors, and larger values saturate them. Negative values count
     * as 0.
     */
    public static ColorMatrix saturation(float saturation) {
        float s = Math.max(saturation, 0f);
        float r = 0.299f * (1f - s);
        float g = 0.587f * (1f - s);
        float b = 0.114f * (1f - s);
        return rgb(row(r + s, g, b, 0), row(r, g + s, b, 0), row(r, g, b + s, 0));
    }

    /** Mixes opaque colors toward {@code color}'s snapshot by {@code amount}, from 0 (unchanged) to 1 (the color). */
    public static ColorMatrix tint(Color color, float amount) {
        float keep = 1f - amount;
        return diag(keep, keep, keep,
                color.r() / 255f * amount, color.g() / 255f * amount, color.b() / 255f * amount);
    }

    /** Multiplies red, green, and blue by {@code factor}, without clamping it. */
    public static ColorMatrix scale(float factor) {
        return diag(factor, factor, factor, 0, 0, 0);
    }

    // ---- composition ----------------------------------------------------------------------------------------------

    /**
     * The matrix product {@code this × other}: applying the result equals applying {@code other} and then this matrix
     * (both at full strength). The result keeps this matrix's strength and channels.
     */
    public ColorMatrix multiply(ColorMatrix other) {
        float[] out = new float[16];
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                float sum = 0f;
                for (int k = 0; k < 4; k++) {
                    sum += values[row * 4 + k] * other.values[k * 4 + col];
                }
                out[row * 4 + col] = sum;
            }
        }
        return new ColorMatrix(out, strength, channels);
    }

    /** Applying {@code next} after this matrix: {@code next.multiply(this)}, keeping this strength and channels. */
    public ColorMatrix then(ColorMatrix next) {
        return new ColorMatrix(next.multiply(this).values, strength, channels);
    }

    /** Sets the strength: 0 keeps the original colors and 1 applies the matrix fully. */
    public ColorMatrix strength(float strength) {
        return new ColorMatrix(values, strength, channels);
    }

    /** Sets which colors change. */
    public ColorMatrix channels(Channels channels) {
        return new ColorMatrix(values, strength, Objects.requireNonNull(channels, "channels"));
    }

    // ---- accessors ------------------------------------------------------------------------------------------------

    public float strength() {
        return strength;
    }

    public Channels channels() {
        return channels;
    }

    /** The value at {@code row} (output channel) and {@code col} (input channel). */
    public float get(int row, int col) {
        Objects.checkIndex(row, 4);
        Objects.checkIndex(col, 4);
        return values[row * 4 + col];
    }

    /** The matrix as 16 row-major floats, as native code takes it. Returns a copy. */
    public float[] values() {
        return values.clone();
    }

    /** Writes the 16 row-major floats at {@code offset}. */
    public void writeTo(MemorySegment seg, long offset) {
        for (int i = 0; i < 16; i++) {
            seg.set(ValueLayout.JAVA_FLOAT_UNALIGNED, offset + 4L * i, values[i]);
        }
    }

    // ---- application ----------------------------------------------------------------------------------------------

    /**
     * Transforms one color at full weight, with the arithmetic native code uses: float channels from 0 to 1, blended
     * by {@link #strength()}, clamped, and rounded to bytes. The result is an RGB color. {@link #channels()} does not
     * apply here.
     */
    public Color apply(Color color) {
        return applyWeighted(color, 1f);
    }

    /** As {@link #apply(Color)}, for a cell whose mask weight is {@code weight}. */
    public Color applyWeighted(Color color, float weight) {
        float[] in = {color.r() / 255f, color.g() / 255f, color.b() / 255f, color.a() / 255f};
        float s = weight * strength;
        int[] out = new int[4];
        for (int ch = 0; ch < 4; ch++) {
            int base = ch * 4;
            float transformed = values[base] * in[0] + values[base + 1] * in[1] + values[base + 2] * in[2]
                    + values[base + 3] * in[3];
            out[ch] = Color.floatToByte(in[ch] + (transformed - in[ch]) * s);
        }
        return Color.rgba(out[0], out[1], out[2], out[3]);
    }

    @Override
    public void apply(Filter.Surface surface, double elapsedMs) {
        surface.colorMatrix(this);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ColorMatrix that
                && Arrays.equals(values, that.values)
                && Float.compare(strength, that.strength) == 0
                && channels == that.channels;
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(values), strength, channels);
    }

    @Override
    public String toString() {
        return "ColorMatrix[" + Arrays.toString(values) + ", strength " + strength + ", " + channels + "]";
    }
}
