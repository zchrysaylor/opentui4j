package io.github.zchrysaylor.opentui4j.post;

import static io.github.zchrysaylor.opentui4j.post.PostFilters.channel;
import static io.github.zchrysaylor.opentui4j.post.PostFilters.withRgb;

import io.github.zchrysaylor.opentui4j.nativeapi.MutableGrid;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * {@link Filter}s that keep state between frames, a port of OpenTUI Core's {@code post/effects.ts}. Use one instance per
 * app. Parameters can change while an effect is attached; setters clamp them and return the effect.
 */
public final class PostEffects {
    /** Turns colors black, keeping alpha; a cell's weight is how much it darkens. */
    private static final ColorMatrix BLACK = ColorMatrix.scale(0f);

    private PostEffects() {}

    private static float unit(float value) {
        return Float.isNaN(value) ? 0f : Math.clamp(value, 0f, 1f);
    }

    private static float nonNegative(float value) {
        return Float.isNaN(value) ? 0f : Math.max(0f, value);
    }

    /** Darkens the screen toward its corners. */
    public static final class VignetteEffect implements Filter {
        private float strength;
        /** Each cell's attenuation at the cached size, or {@code null} once the strength changes. */
        private float[] attenuation;
        private int cachedWidth;
        private int cachedHeight;

        public VignetteEffect() {
            this(0.5f);
        }

        public VignetteEffect(float strength) {
            strength(strength);
        }

        public float strength() {
            return strength;
        }

        /** How much the corners darken, at least 0; 1 makes them black. */
        public VignetteEffect strength(float strength) {
            this.strength = nonNegative(strength);
            this.attenuation = null;
            return this;
        }

        @Override
        public void apply(Surface surface, double elapsedMs) {
            int width = surface.width();
            int height = surface.height();
            if (attenuation == null || width != cachedWidth || height != cachedHeight) {
                computeAttenuation(width, height);
            }
            float[] weights = keepGlyphRunsWhole(surface);
            surface.colorMatrixWeighted(BLACK, (x, y) -> weights[y * width + x]);
        }

        private void computeAttenuation(int width, int height) {
            attenuation = new float[width * height];
            float centerX = width / 2f;
            float centerY = height / 2f;
            float cornerSquared = centerX * centerX + centerY * centerY;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    float dx = x - centerX;
                    float dy = y - centerY;
                    attenuation[y * width + x] = Math.min(1f, (dx * dx + dy * dy) / cornerSquared) * strength;
                }
            }
            cachedWidth = width;
            cachedHeight = height;
        }

        /**
         * The weights with one value for each run of multi-code-point glyphs: a style change inside a run can break how
         * terminals shape complex scripts.
         */
        private float[] keepGlyphRunsWhole(Surface surface) {
            float[] weights = attenuation;
            for (int y = 0; y < cachedHeight; y++) {
                for (int x = 0; x < cachedWidth; x++) {
                    int start = x;
                    while (x < cachedWidth && surface.codePoint(x, y) == MutableGrid.NOT_A_CODE_POINT) {
                        x++;
                    }
                    if (x == start) {
                        continue;
                    }
                    if (weights == attenuation) {
                        weights = attenuation.clone();
                    }
                    int row = y * cachedWidth;
                    float middle = attenuation[row + start + (x - start) / 2];
                    Arrays.fill(weights, row + start, row + x, middle);
                }
            }
            return weights;
        }
    }

    /** Now and then shifts, mirrors, or recolors a few rows for a moment. */
    public static final class DistortionEffect implements Filter {
        private enum GlitchKind { SHIFT, FLIP, COLOR }

        private record Glitch(int y, GlitchKind kind, int shift) {}

        private final RandomGenerator random;
        private float glitchChancePerSecond = 0.5f;
        private int maxGlitchLines = 3;
        private float minGlitchDuration = 0.05f;
        private float maxGlitchDuration = 0.2f;
        private int maxShiftAmount = 10;
        private float shiftFlipRatio = 0.6f;
        private float colorGlitchChance = 0.2f;

        private double sinceGlitchSeconds;
        private double glitchSeconds;
        private List<Glitch> active = List.of();

        public DistortionEffect() {
            this(RandomGenerator.getDefault());
        }

        /** An effect that takes its chances from {@code random}, for repeatable glitches. */
        public DistortionEffect(RandomGenerator random) {
            this.random = Objects.requireNonNull(random, "random");
        }

        public float glitchChancePerSecond() {
            return glitchChancePerSecond;
        }

        /** How many bursts of glitches start per second, on average. */
        public DistortionEffect glitchChancePerSecond(float chance) {
            this.glitchChancePerSecond = Math.max(0f, chance);
            return this;
        }

        public int maxGlitchLines() {
            return maxGlitchLines;
        }

        /** The most rows one burst changes, at least 1. */
        public DistortionEffect maxGlitchLines(int lines) {
            this.maxGlitchLines = Math.max(1, lines);
            return this;
        }

        public float minGlitchDuration() {
            return minGlitchDuration;
        }

        public float maxGlitchDuration() {
            return maxGlitchDuration;
        }

        /** How long a burst lasts, in seconds. */
        public DistortionEffect glitchDuration(float min, float max) {
            if (!(min >= 0f && max >= min)) {
                throw new IllegalArgumentException("glitch durations must satisfy 0 <= min <= max: " + min + ", " + max);
            }
            this.minGlitchDuration = min;
            this.maxGlitchDuration = max;
            return this;
        }

        public int maxShiftAmount() {
            return maxShiftAmount;
        }

        /** The most columns a row shifts by. */
        public DistortionEffect maxShiftAmount(int columns) {
            this.maxShiftAmount = Math.max(0, columns);
            return this;
        }

        public float shiftFlipRatio() {
            return shiftFlipRatio;
        }

        /** The share of glitches other than color ones that shift a row; the rest mirror it. */
        public DistortionEffect shiftFlipRatio(float ratio) {
            this.shiftFlipRatio = unit(ratio);
            return this;
        }

        public float colorGlitchChance() {
            return colorGlitchChance;
        }

        /** The share of glitches that recolor part of a row. */
        public DistortionEffect colorGlitchChance(float chance) {
            this.colorGlitchChance = unit(chance);
            return this;
        }

        @Override
        public boolean animated() {
            return true;
        }

        @Override
        public void apply(Surface surface, double elapsedMs) {
            if (surface.width() <= 0 || surface.height() <= 0) {
                return;
            }
            double seconds = elapsedMs / 1000.0;
            sinceGlitchSeconds += seconds;
            if (!active.isEmpty() && sinceGlitchSeconds >= glitchSeconds) {
                active = List.of();
            }
            if (active.isEmpty() && random.nextDouble() < glitchChancePerSecond * seconds) {
                startBurst(surface.height());
            }
            for (Glitch glitch : active) {
                if (glitch.y() >= surface.height()) {
                    continue;
                }
                switch (glitch.kind()) {
                    case SHIFT -> moveCells(surface, glitch.y(), glitch.shift(), false);
                    case FLIP -> moveCells(surface, glitch.y(), 0, true);
                    case COLOR -> recolor(surface, glitch.y());
                }
            }
        }

        private void startBurst(int height) {
            sinceGlitchSeconds = 0;
            glitchSeconds = minGlitchDuration + random.nextDouble() * (maxGlitchDuration - minGlitchDuration);
            int count = 1 + random.nextInt(maxGlitchLines);
            List<Glitch> burst = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int y = random.nextInt(height);
                GlitchKind kind;
                int shift = 0;
                if (random.nextFloat() < colorGlitchChance) {
                    kind = GlitchKind.COLOR;
                } else if (random.nextFloat() < shiftFlipRatio) {
                    kind = GlitchKind.SHIFT;
                    shift = (int) Math.floor((random.nextDouble() - 0.5) * 2 * maxShiftAmount);
                } else {
                    kind = GlitchKind.FLIP;
                }
                if (burst.stream().noneMatch(glitch -> glitch.y() == y)) {
                    burst.add(new Glitch(y, kind, shift));
                }
            }
            active = burst;
        }

        /**
         * Shifts a row around its ends, or mirrors it. Glyphs that are not a single code point cannot move between cells,
         * so in a row that has one only the colors and attributes do.
         */
        private static void moveCells(Surface surface, int y, int shift, boolean flip) {
            int width = surface.width();
            int[] characters = new int[width];
            Color[] fg = new Color[width];
            Color[] bg = new Color[width];
            Attributes[] attributes = new Attributes[width];
            boolean moveCharacters = true;
            for (int x = 0; x < width; x++) {
                characters[x] = surface.codePoint(x, y);
                fg[x] = surface.fg(x, y);
                bg[x] = surface.bg(x, y);
                attributes[x] = surface.attributes(x, y);
                moveCharacters &= characters[x] != MutableGrid.NOT_A_CODE_POINT;
            }
            for (int x = 0; x < width; x++) {
                int from = flip ? width - 1 - x : Math.floorMod(x - shift, width);
                if (moveCharacters) {
                    surface.setCodePoint(x, y, characters[from]);
                }
                surface.setFg(x, y, fg[from]);
                surface.setBg(x, y, bg[from]);
                surface.setAttributes(x, y, attributes[from]);
            }
        }

        private void recolor(Surface surface, int y) {
            int width = surface.width();
            int start = random.nextInt(width);
            int longest = width - start;
            // One in five is a short burst.
            int length = 1 + (random.nextFloat() < 0.2f ? random.nextInt(Math.max(1, width / 4)) : random.nextInt(longest));
            int end = start + Math.min(length, longest);
            for (int x = start; x < end; x++) {
                float[] fg;
                float[] bg;
                float mode = random.nextFloat();
                if (mode < 0.33f) {
                    fg = new float[] {random.nextFloat(), random.nextFloat(), random.nextFloat()};
                    bg = new float[] {random.nextFloat(), random.nextFloat(), random.nextFloat()};
                } else if (mode < 0.66f) {
                    fg = emphasized();
                    bg = random.nextBoolean() ? inverse(fg) : darker(fg);
                } else {
                    fg = new float[] {random.nextInt(2), random.nextInt(2), random.nextInt(2)};
                    bg = inverse(fg);
                }
                surface.setFg(x, y, withRgb(surface.fg(x, y), fg[0], fg[1], fg[2]));
                surface.setBg(x, y, withRgb(surface.bg(x, y), bg[0], bg[1], bg[2]));
            }
        }

        /** A shade of red, green, or blue, or full magenta, cyan, or yellow. */
        private float[] emphasized() {
            float[] color = new float[3];
            int channel = random.nextInt(4);
            if (channel < 3) {
                color[channel] = random.nextFloat();
                return color;
            }
            Arrays.fill(color, 1f);
            color[random.nextInt(3)] = 0f;
            return color;
        }

        private float[] darker(float[] color) {
            float[] out = new float[3];
            for (int i = 0; i < 3; i++) {
                out[i] = color[i] * (random.nextFloat() * 0.5f + 0.2f);
            }
            return out;
        }

        private static float[] inverse(float[] color) {
            return new float[] {1f - color[0], 1f - color[1], 1f - color[2]};
        }
    }

    /** 3D gradient noise from a shuffled permutation table, as Core's. */
    private static final class PerlinNoise {
        private static final int[][] GRADIENTS = {
            {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
            {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1},
        };

        private final int[] permutation = new int[512];

        PerlinNoise(RandomGenerator random) {
            for (int i = 0; i < 256; i++) {
                permutation[i] = i;
            }
            for (int i = 255; i > 0; i--) {
                int other = random.nextInt(i + 1);
                int swapped = permutation[i];
                permutation[i] = permutation[other];
                permutation[other] = swapped;
            }
            System.arraycopy(permutation, 0, permutation, 256, 256);
        }

        /**
         * Layers {@code octaves} of noise, each at twice the frequency and half the weight, moved along x by
         * {@code offset}. From 0 to 1.
         */
        double fractal(double x, double y, double offset, double z, int octaves) {
            double sum = 0;
            double amplitude = 1;
            double total = 0;
            for (int octave = 0; octave < octaves; octave++) {
                double frequency = 1 << octave;
                sum += noise(x * frequency + offset, y * frequency, z) * amplitude;
                total += amplitude;
                amplitude *= 0.5;
            }
            return (sum / total + 1) * 0.5;
        }

        /** The noise at a point, from -1 to 1. */
        double noise(double x, double y, double z) {
            int cellX = (int) ((long) Math.floor(x) & 255);
            int cellY = (int) ((long) Math.floor(y) & 255);
            int cellZ = (int) ((long) Math.floor(z) & 255);
            double fx = x - Math.floor(x);
            double fy = y - Math.floor(y);
            double fz = z - Math.floor(z);
            double u = fade(fx);
            double v = fade(fy);
            int a = permutation[cellX] + cellY;
            int aa = permutation[a] + cellZ;
            int ab = permutation[a + 1] + cellZ;
            int b = permutation[cellX + 1] + cellY;
            int ba = permutation[b] + cellZ;
            int bb = permutation[b + 1] + cellZ;
            double near = mix(
                    mix(gradient(aa, fx, fy, fz), gradient(ba, fx - 1, fy, fz), u),
                    mix(gradient(ab, fx, fy - 1, fz), gradient(bb, fx - 1, fy - 1, fz), u), v);
            double far = mix(
                    mix(gradient(aa + 1, fx, fy, fz - 1), gradient(ba + 1, fx - 1, fy, fz - 1), u),
                    mix(gradient(ab + 1, fx, fy - 1, fz - 1), gradient(bb + 1, fx - 1, fy - 1, fz - 1), u), v);
            return mix(near, far, fade(fz));
        }

        private double gradient(int hash, double x, double y, double z) {
            int[] g = GRADIENTS[permutation[hash] % GRADIENTS.length];
            return g[0] * x + g[1] * y + g[2] * z;
        }

        private static double mix(double a, double b, double t) {
            return a + (b - a) * t;
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6 - 15) + 10);
        }
    }

    /** Drifting cloud shadows that darken backgrounds. */
    public static final class CloudsEffect implements Filter {
        private final PerlinNoise noise;
        private float scale;
        private float speed;
        private float density;
        private float darkness;
        private double time;

        /** Core's defaults: scale 0.02, speed 0.5, density 0.6, darkness 0.7. */
        public CloudsEffect() {
            this(0.02f, 0.5f, 0.6f, 0.7f);
        }

        public CloudsEffect(float scale, float speed, float density, float darkness) {
            this(scale, speed, density, darkness, RandomGenerator.getDefault());
        }

        /** Clouds whose shape comes from {@code random}. */
        public CloudsEffect(float scale, float speed, float density, float darkness, RandomGenerator random) {
            this.noise = new PerlinNoise(random);
            scale(scale);
            speed(speed);
            density(density);
            darkness(darkness);
        }

        public float scale() {
            return scale;
        }

        /** Smaller values make larger clouds; at least 0.001. */
        public CloudsEffect scale(float scale) {
            this.scale = Math.max(0.001f, scale);
            return this;
        }

        public float speed() {
            return speed;
        }

        /** Noise units per millisecond, as in Core, at least 0. About 0.001 drifts gently; the default flickers. */
        public CloudsEffect speed(float speed) {
            this.speed = Math.max(0f, speed);
            return this;
        }

        public float density() {
            return density;
        }

        /** How much of the sky the clouds cover, from 0 to 1. */
        public CloudsEffect density(float density) {
            this.density = unit(density);
            return this;
        }

        public float darkness() {
            return darkness;
        }

        /** How dark the shadows are, from 0 to 1. */
        public CloudsEffect darkness(float darkness) {
            this.darkness = unit(darkness);
            return this;
        }

        @Override
        public boolean animated() {
            return true;
        }

        @Override
        public void apply(Surface surface, double elapsedMs) {
            time += elapsedMs * speed;
            surface.colorMatrixWeighted(BLACK.channels(Channels.BACKGROUND),
                    (x, y) -> (float) (Math.max(0, cloud(x, y) - (1 - density)) * darkness));
        }

        private double cloud(int x, int y) {
            return noise.fractal(x * scale * 0.5, y * scale * 0.5, time * 0.5, time * 0.3, 4);
        }
    }

    /** Flames that rise from the bottom behind the text. They show on opaque backgrounds only. */
    public static final class FlamesEffect implements Filter {
        private final PerlinNoise noise;
        private float scale;
        private float speed;
        private float intensity;
        private double time;

        /** Core's defaults: scale 0.03, speed 0.02, intensity 0.8. */
        public FlamesEffect() {
            this(0.03f, 0.02f, 0.8f);
        }

        public FlamesEffect(float scale, float speed, float intensity) {
            this(scale, speed, intensity, RandomGenerator.getDefault());
        }

        /** Flames whose shape comes from {@code random}. */
        public FlamesEffect(float scale, float speed, float intensity, RandomGenerator random) {
            this.noise = new PerlinNoise(random);
            scale(scale);
            speed(speed);
            intensity(intensity);
        }

        public float scale() {
            return scale;
        }

        /** Smaller values make larger flames; at least 0.001. */
        public FlamesEffect scale(float scale) {
            this.scale = Math.max(0.001f, scale);
            return this;
        }

        public float speed() {
            return speed;
        }

        /** Noise units per millisecond, as in Core, at least 0. */
        public FlamesEffect speed(float speed) {
            this.speed = Math.max(0f, speed);
            return this;
        }

        public float intensity() {
            return intensity;
        }

        /** How bright and high the flames are, from 0 to 1. */
        public FlamesEffect intensity(float intensity) {
            this.intensity = unit(intensity);
            return this;
        }

        @Override
        public boolean animated() {
            return true;
        }

        @Override
        public void apply(Surface surface, double elapsedMs) {
            time += elapsedMs * speed;
            int height = surface.height();
            for (int y = 0; y < height; y++) {
                float reach = (1f - (float) (height - 1 - y) / height) * intensity;
                for (int x = 0; x < surface.width(); x++) {
                    float heat = reach
                            * (float) noise.fractal(x * scale * 0.5, (height - y) * scale, time * 0.5, time * 2, 3);
                    if (heat > 0f) {
                        surface.setBg(x, y, lit(surface.bg(x, y), heat));
                    }
                }
            }
        }

        /** The background with the flame over it: yellow-white where hottest, then orange, then red. */
        private static Color lit(Color bg, float heat) {
            float r = 1f;
            float g;
            float b = 0f;
            if (heat > 0.7f) {
                g = 1f;
                b = 0.3f + (heat - 0.7f) * 2.3f;
            } else if (heat > 0.4f) {
                g = 0.5f + (heat - 0.4f) * 1.67f;
            } else {
                r = 0.3f + heat * 1.75f;
                g = heat * 0.5f;
            }
            return withRgb(bg, Math.max(channel(bg.r()), r * heat), Math.max(channel(bg.g()), g * heat),
                    Math.max(channel(bg.b()), b * heat));
        }
    }

    /** A brighter bar that rolls down the screen, as on a filmed CRT. */
    public static final class CRTRollingBarEffect implements Filter {
        private float speed;
        private float height;
        private float intensity;
        private float fadeDistance;
        private double position;

        /** Core's defaults: speed 0.5, height 0.15, intensity 0.3, fade distance 0.3. */
        public CRTRollingBarEffect() {
            this(0.5f, 0.15f, 0.3f, 0.3f);
        }

        public CRTRollingBarEffect(float speed, float height, float intensity, float fadeDistance) {
            speed(speed);
            height(height);
            intensity(intensity);
            fadeDistance(fadeDistance);
        }

        public float speed() {
            return speed;
        }

        /** Rows per second; negative values roll up. */
        public CRTRollingBarEffect speed(float speed) {
            this.speed = speed;
            return this;
        }

        public float height() {
            return height;
        }

        /** The bar's share of the screen height, from 0.01 to 0.5. */
        public CRTRollingBarEffect height(float height) {
            this.height = Math.clamp(height, 0.01f, 0.5f);
            return this;
        }

        public float intensity() {
            return intensity;
        }

        /** How much brighter the middle of the bar is, from 0 to 1. */
        public CRTRollingBarEffect intensity(float intensity) {
            this.intensity = unit(intensity);
            return this;
        }

        public float fadeDistance() {
            return fadeDistance;
        }

        /** How far the bar's edges fade out, as a share of its height from 0 to 1. */
        public CRTRollingBarEffect fadeDistance(float fadeDistance) {
            this.fadeDistance = unit(fadeDistance);
            return this;
        }

        @Override
        public boolean animated() {
            return true;
        }

        @Override
        public void apply(Surface surface, double elapsedMs) {
            int rows = surface.height();
            if (rows <= 0 || surface.width() <= 0) {
                return;
            }
            double barRows = height * rows;
            double cycle = rows + barRows * 2;
            position = (position + elapsedMs / 1000.0 * speed) % cycle;
            if (position < 0) {
                position += cycle;
            }
            double reach = barRows / 2 + fadeDistance * barRows;
            double center = position - reach + barRows / 2;
            for (int y = 0; y < rows; y++) {
                double distance = Math.abs(y - center);
                if (distance > reach) {
                    continue;
                }
                double glow = Math.cos(distance / reach * Math.PI / 2);
                if (glow <= 0.001) {
                    continue;
                }
                float gain = (float) (1 + intensity * glow);
                for (int x = 0; x < surface.width(); x++) {
                    surface.setFg(x, y, brighter(surface.fg(x, y), gain));
                    surface.setBg(x, y, brighter(surface.bg(x, y), gain));
                }
            }
        }

        private static Color brighter(Color color, float gain) {
            return withRgb(color, channel(color.r()) * gain, channel(color.g()) * gain, channel(color.b()) * gain);
        }
    }
}
