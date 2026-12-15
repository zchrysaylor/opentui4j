package io.github.zchrysaylor.opentui4j.parts.theme;

import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * The semantic token contract shared by every recipe, as tuiparts' {@code Tokens}: colors, glyphs, the border
 * style, and density. Immutable; derive variants with the {@code with*} methods.
 */
public record Tokens(Colors colors, Glyphs glyphs, BorderStyle borderStyle, Density density) {

    public Tokens {
        Objects.requireNonNull(colors, "colors");
        Objects.requireNonNull(glyphs, "glyphs");
        Objects.requireNonNull(borderStyle, "borderStyle");
        Objects.requireNonNull(density, "density");
    }

    public Tokens withColors(Colors value) {
        return new Tokens(value, glyphs, borderStyle, density);
    }

    /** These tokens with their colors transformed. */
    public Tokens withColors(UnaryOperator<Colors> change) {
        return withColors(change.apply(colors));
    }

    public Tokens withGlyphs(Glyphs value) {
        return new Tokens(colors, value, borderStyle, density);
    }

    public Tokens withGlyphs(UnaryOperator<Glyphs> change) {
        return withGlyphs(change.apply(glyphs));
    }

    public Tokens withBorderStyle(BorderStyle value) {
        return new Tokens(colors, glyphs, value, density);
    }

    public Tokens withDensity(Density value) {
        return new Tokens(colors, glyphs, borderStyle, value);
    }

    /** The semantic color roles. */
    public record Colors(Color background, Color surface, Color foreground, Color mutedForeground, Color border, Color focus, Color primary, Color primaryForeground, Color destructive, Color destructiveForeground, Color success, Color successForeground, Color warning, Color warningForeground, Color disabled, Color disabledForeground) {
        public Colors {
            Objects.requireNonNull(background, "background");
            Objects.requireNonNull(surface, "surface");
            Objects.requireNonNull(foreground, "foreground");
            Objects.requireNonNull(mutedForeground, "mutedForeground");
            Objects.requireNonNull(border, "border");
            Objects.requireNonNull(focus, "focus");
            Objects.requireNonNull(primary, "primary");
            Objects.requireNonNull(primaryForeground, "primaryForeground");
            Objects.requireNonNull(destructive, "destructive");
            Objects.requireNonNull(destructiveForeground, "destructiveForeground");
            Objects.requireNonNull(success, "success");
            Objects.requireNonNull(successForeground, "successForeground");
            Objects.requireNonNull(warning, "warning");
            Objects.requireNonNull(warningForeground, "warningForeground");
            Objects.requireNonNull(disabled, "disabled");
            Objects.requireNonNull(disabledForeground, "disabledForeground");
        }

        public Colors withBackground(Color value) {
            return new Colors(value, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withSurface(Color value) {
            return new Colors(background, value, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withForeground(Color value) {
            return new Colors(background, surface, value, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withMutedForeground(Color value) {
            return new Colors(background, surface, foreground, value, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withBorder(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, value, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withFocus(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, value, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withPrimary(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, value, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withPrimaryForeground(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, value, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withDestructive(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, value, destructiveForeground, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withDestructiveForeground(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, value, success, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withSuccess(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, value, successForeground, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withSuccessForeground(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, value, warning, warningForeground, disabled, disabledForeground);
        }
        public Colors withWarning(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, value, warningForeground, disabled, disabledForeground);
        }
        public Colors withWarningForeground(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, value, disabled, disabledForeground);
        }
        public Colors withDisabled(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, value, disabledForeground);
        }
        public Colors withDisabledForeground(Color value) {
            return new Colors(background, surface, foreground, mutedForeground, border, focus, primary, primaryForeground, destructive, destructiveForeground, success, successForeground, warning, warningForeground, disabled, value);
        }
    }

    /** Single-cell marks: the checkbox check, the radio dot, and the slider/switch thumb and track. */
    public record Glyphs(String check, String radio, String thumb, String track) {
        public Glyphs {
            Objects.requireNonNull(check, "check");
            Objects.requireNonNull(radio, "radio");
            Objects.requireNonNull(thumb, "thumb");
            Objects.requireNonNull(track, "track");
        }

        public Glyphs withCheck(String value) {
            return new Glyphs(value, radio, thumb, track);
        }
        public Glyphs withRadio(String value) {
            return new Glyphs(check, value, thumb, track);
        }
        public Glyphs withThumb(String value) {
            return new Glyphs(check, radio, value, track);
        }
        public Glyphs withTrack(String value) {
            return new Glyphs(check, radio, thumb, value);
        }
    }

    /** Horizontal padding for compact and comfortable sizes. */
    public record Density(int paddingX, int comfortablePaddingX) {
        public Density {
            if (paddingX < 0 || comfortablePaddingX < 0) {
                throw new IllegalArgumentException("padding must not be negative");
            }
        }
    }
}
