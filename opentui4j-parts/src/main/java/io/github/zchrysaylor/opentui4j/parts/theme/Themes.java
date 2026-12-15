package io.github.zchrysaylor.opentui4j.parts.theme;

import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The tuiparts theme presets: the ANSI-indexed {@link #terminal()} base and the registry themes, with exact values
 * from {@code registry/theme/theme.ts} and {@code registry/theme/themes/*.ts}.
 */
public final class Themes {
    /** Registry name of {@link #terminal()}. */
    public static final String TERMINAL = "terminal";
    public static final String CATPPUCCIN = "catppuccin";
    public static final String COBALT_DEEP = "cobaltDeep";
    public static final String GRUVBOX = "gruvbox";
    public static final String ROSE_PINE = "rosePine";
    public static final String ASCII = "ascii";

    private Themes() {}

    /**
     * The default theme, built from ANSI-indexed colors so recipes inherit whatever palette (and transparency) the
     * terminal user configured.
     */
    public static Tokens terminal() {
        return new Tokens(
                new Tokens.Colors(
                        Color.DEFAULT_BG, // background: the terminal's default background
                        Color.indexed(8), // surface: bright black
                        Color.DEFAULT_FG, // foreground: the terminal's default foreground
                        Color.indexed(7), // mutedForeground: white
                        Color.indexed(8), // border: bright black
                        Color.indexed(12), // focus: bright blue
                        Color.indexed(4), // primary: blue
                        Color.indexed(15), // primaryForeground: bright white
                        Color.indexed(1), // destructive: red
                        Color.indexed(15), // destructiveForeground: bright white
                        Color.indexed(2), // success: green
                        Color.indexed(15), // successForeground: bright white
                        Color.indexed(3), // warning: yellow
                        Color.indexed(0), // warningForeground: black
                        Color.indexed(0), // disabled: black
                        Color.indexed(8)), // disabledForeground: bright black
                new Tokens.Glyphs("\u2713", "\u25cf", "\u25cf", "\u2500"), // ✓ ● ● ─
                BorderStyle.SINGLE,
                new Tokens.Density(1, 2));
    }

    /** Catppuccin: Mocha in dark mode, Latte in light mode; ported from the opencode TUI theme. */
    public static ThemeDefinition catppuccin() {
        return new ThemeDefinition(
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0x1E1E2E))
                        .withSurface(Color.hex(0x313244))
                        .withForeground(Color.hex(0xCDD6F4))
                        .withMutedForeground(Color.hex(0x9399B2))
                        .withBorder(Color.hex(0x45475A))
                        .withFocus(Color.hex(0xF5C2E7))
                        .withPrimary(Color.hex(0x89B4FA))
                        .withPrimaryForeground(Color.hex(0x1E1E2E))
                        .withDestructive(Color.hex(0xF38BA8))
                        .withDestructiveForeground(Color.hex(0x1E1E2E))
                        .withSuccess(Color.hex(0xA6E3A1))
                        .withSuccessForeground(Color.hex(0x1E1E2E))
                        .withWarning(Color.hex(0xF9E2AF))
                        .withWarningForeground(Color.hex(0x1E1E2E))
                        .withDisabled(Color.hex(0x181825))
                        .withDisabledForeground(Color.hex(0x585B70))),
                null,
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0xEFF1F5))
                        .withSurface(Color.hex(0xCCD0DA))
                        .withForeground(Color.hex(0x4C4F69))
                        .withMutedForeground(Color.hex(0x7C7F93))
                        .withBorder(Color.hex(0xBCC0CC))
                        .withFocus(Color.hex(0xEA76CB))
                        .withPrimary(Color.hex(0x1E66F5))
                        .withPrimaryForeground(Color.hex(0xFFFFFF))
                        .withDestructive(Color.hex(0xD20F39))
                        .withDestructiveForeground(Color.hex(0xFFFFFF))
                        .withSuccess(Color.hex(0x40A02B))
                        .withSuccessForeground(Color.hex(0xFFFFFF))
                        .withWarning(Color.hex(0xDF8E1D))
                        .withWarningForeground(Color.hex(0xFFFFFF))
                        .withDisabled(Color.hex(0xE6E9EF))
                        .withDisabledForeground(Color.hex(0xACB0BE))));
    }

    /** Cobalt Deep: the truecolor tuiparts.sh brand palette, trading terminal-native color for exact fidelity. */
    public static ThemeDefinition cobaltDeep() {
        return new ThemeDefinition(
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0x0D1117))
                        .withSurface(Color.hex(0x161B22))
                        .withForeground(Color.hex(0xE8E4D9))
                        .withMutedForeground(Color.hex(0xA8A296))
                        .withBorder(Color.hex(0x30363D))
                        .withFocus(Color.hex(0xFFC94D))
                        .withPrimary(Color.hex(0xFFB000))
                        .withPrimaryForeground(Color.hex(0x0D1117))
                        .withDestructive(Color.hex(0xE5484D))
                        .withDestructiveForeground(Color.hex(0xFBF8F0))
                        .withSuccess(Color.hex(0x3FB950))
                        .withSuccessForeground(Color.hex(0x0D1117))
                        .withWarning(Color.hex(0xD29922))
                        .withWarningForeground(Color.hex(0x0D1117))
                        .withDisabled(Color.hex(0x161B22))
                        .withDisabledForeground(Color.hex(0x6C675D))),
                null,
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0xF6F8FA))
                        .withSurface(Color.hex(0xEAEEF2))
                        .withForeground(Color.hex(0x1F2328))
                        .withMutedForeground(Color.hex(0x57606A))
                        .withBorder(Color.hex(0xD0D7DE))
                        .withPrimaryForeground(Color.hex(0xFFFFFF))
                        .withPrimary(Color.hex(0xB58500))
                        .withSuccess(Color.hex(0x1A7F37))
                        .withSuccessForeground(Color.hex(0xFFFFFF))
                        .withWarning(Color.hex(0x9A6700))
                        .withWarningForeground(Color.hex(0xFFFFFF))
                        .withDisabled(Color.hex(0xEAEEF2))
                        .withDisabledForeground(Color.hex(0x8C959F))));
    }

    /** Gruvbox: the dark and light hard-contrast pair; ported from the opencode TUI theme. */
    public static ThemeDefinition gruvbox() {
        return new ThemeDefinition(
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0x282828))
                        .withSurface(Color.hex(0x3C3836))
                        .withForeground(Color.hex(0xEBDBB2))
                        .withMutedForeground(Color.hex(0x928374))
                        .withBorder(Color.hex(0x665C54))
                        .withFocus(Color.hex(0x8EC07C))
                        .withPrimary(Color.hex(0x83A598))
                        .withPrimaryForeground(Color.hex(0x282828))
                        .withDestructive(Color.hex(0xFB4934))
                        .withDestructiveForeground(Color.hex(0x282828))
                        .withSuccess(Color.hex(0xB8BB26))
                        .withSuccessForeground(Color.hex(0x282828))
                        .withWarning(Color.hex(0xFE8019))
                        .withWarningForeground(Color.hex(0x282828))
                        .withDisabled(Color.hex(0x3C3836))
                        .withDisabledForeground(Color.hex(0x7C6F64))),
                null,
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0xFBF1C7))
                        .withSurface(Color.hex(0xEBDBB2))
                        .withForeground(Color.hex(0x3C3836))
                        .withMutedForeground(Color.hex(0x7C6F64))
                        .withBorder(Color.hex(0xBDAE93))
                        .withFocus(Color.hex(0x427B58))
                        .withPrimary(Color.hex(0x076678))
                        .withPrimaryForeground(Color.hex(0xFBF1C7))
                        .withDestructive(Color.hex(0x9D0006))
                        .withDestructiveForeground(Color.hex(0xFBF1C7))
                        .withSuccess(Color.hex(0x79740E))
                        .withSuccessForeground(Color.hex(0xFBF1C7))
                        .withWarning(Color.hex(0xAF3A03))
                        .withWarningForeground(Color.hex(0xFBF1C7))
                        .withDisabled(Color.hex(0xEBDBB2))
                        .withDisabledForeground(Color.hex(0xBDAE93))));
    }

    /** Rosé Pine: main in dark mode, Dawn in light mode; ported from the opencode TUI theme. */
    public static ThemeDefinition rosePine() {
        return new ThemeDefinition(
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0x191724))
                        .withSurface(Color.hex(0x26233A))
                        .withForeground(Color.hex(0xE0DEF4))
                        .withMutedForeground(Color.hex(0x6E6A86))
                        .withBorder(Color.hex(0x403D52))
                        .withFocus(Color.hex(0xEBBCBA))
                        .withPrimary(Color.hex(0x9CCFD8))
                        .withPrimaryForeground(Color.hex(0x191724))
                        .withDestructive(Color.hex(0xEB6F92))
                        .withDestructiveForeground(Color.hex(0x191724))
                        .withSuccess(Color.hex(0x31748F))
                        .withSuccessForeground(Color.hex(0xE0DEF4))
                        .withWarning(Color.hex(0xF6C177))
                        .withWarningForeground(Color.hex(0x191724))
                        .withDisabled(Color.hex(0x1F1D2E))
                        .withDisabledForeground(Color.hex(0x524F67))),
                null,
                tokens -> tokens.withColors(c -> c
                        .withBackground(Color.hex(0xFAF4ED))
                        .withSurface(Color.hex(0xF2E9E1))
                        .withForeground(Color.hex(0x575279))
                        .withMutedForeground(Color.hex(0x9893A5))
                        .withBorder(Color.hex(0xDFDAD9))
                        .withFocus(Color.hex(0xD7827E))
                        .withPrimary(Color.hex(0x31748F))
                        .withPrimaryForeground(Color.hex(0xFAF4ED))
                        .withDestructive(Color.hex(0xB4637A))
                        .withDestructiveForeground(Color.hex(0xFAF4ED))
                        .withSuccess(Color.hex(0x286983))
                        .withSuccessForeground(Color.hex(0xFAF4ED))
                        .withWarning(Color.hex(0xEA9D34))
                        .withWarningForeground(Color.hex(0xFAF4ED))
                        .withDisabled(Color.hex(0xF2E9E1))
                        .withDisabledForeground(Color.hex(0xCECACD))));
    }

    /** ASCII-only glyphs for fonts and terminals without Unicode coverage, with single-line borders. */
    public static ThemeDefinition ascii() {
        return ThemeDefinition.of(tokens -> tokens
                .withGlyphs(new Tokens.Glyphs("x", "*", "*", "-"))
                .withBorderStyle(BorderStyle.SINGLE));
    }

    /** Every preset by registry name, {@link #TERMINAL} first; the terminal entry adds nothing to the base. */
    public static Map<String, ThemeDefinition> presets() {
        Map<String, ThemeDefinition> presets = new LinkedHashMap<>();
        presets.put(TERMINAL, ThemeDefinition.empty());
        presets.put(CATPPUCCIN, catppuccin());
        presets.put(COBALT_DEEP, cobaltDeep());
        presets.put(GRUVBOX, gruvbox());
        presets.put(ROSE_PINE, rosePine());
        presets.put(ASCII, ascii());
        return presets;
    }

    /** A store over {@link #terminal()} with every preset registered, {@code "terminal"} active, in system mode. */
    public static ThemeStore createDefaultStore() {
        return new ThemeStore(terminal(), presets(), TERMINAL, ThemeModeSetting.SYSTEM);
    }

    /**
     * Blends {@code overlay} into {@code base} by {@code alpha} (0 to 1) through their RGB snapshots, keeping the
     * base's alpha, as the registry's {@code tint}.
     */
    public static Color tint(Color base, Color overlay, double alpha) {
        double t = Math.clamp(alpha, 0.0, 1.0);
        return Color.rgba(mix(base.r(), overlay.r(), t), mix(base.g(), overlay.g(), t), mix(base.b(), overlay.b(), t),
                base.a());
    }

    private static int mix(int from, int to, double t) {
        return Math.clamp(Math.round(from + (to - from) * t), 0, 255);
    }
}
