package io.github.zchrysaylor.opentui4j.parts.theme;

import java.util.function.UnaryOperator;

/**
 * A named theme, as tuiparts' {@code ThemeDefinition}: shared overrides plus optional per-mode overlays. Each layer is
 * a transformation of the tokens below it, so a layer that changes only some colors leaves the rest alone (the deep
 * partial merge of the original). A {@code null} layer changes nothing.
 *
 * @param tokens applied in both modes, first
 * @param dark applied after {@code tokens} in dark mode
 * @param light applied after {@code tokens} in light mode
 */
public record ThemeDefinition(UnaryOperator<Tokens> tokens, UnaryOperator<Tokens> dark, UnaryOperator<Tokens> light) {

    private static final ThemeDefinition EMPTY = new ThemeDefinition(null, null, null);

    /** A definition that changes nothing: the base tokens as they are. */
    public static ThemeDefinition empty() {
        return EMPTY;
    }

    /** A definition with only shared overrides. */
    public static ThemeDefinition of(UnaryOperator<Tokens> tokens) {
        return new ThemeDefinition(tokens, null, null);
    }

    public ThemeDefinition withTokens(UnaryOperator<Tokens> layer) {
        return new ThemeDefinition(layer, dark, light);
    }

    public ThemeDefinition withDark(UnaryOperator<Tokens> layer) {
        return new ThemeDefinition(tokens, layer, light);
    }

    public ThemeDefinition withLight(UnaryOperator<Tokens> layer) {
        return new ThemeDefinition(tokens, dark, layer);
    }

    /** Resolves {@code base ⊕ tokens ⊕ mode overlay}. */
    public Tokens resolve(Tokens base, ThemeModeSetting mode) {
        Tokens result = base;
        if (tokens != null) {
            result = tokens.apply(result);
        }
        UnaryOperator<Tokens> overlay = mode == ThemeModeSetting.LIGHT ? light : dark;
        if (overlay != null) {
            result = overlay.apply(result);
        }
        return result;
    }
}
