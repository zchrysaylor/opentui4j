package io.github.zchrysaylor.opentui4j.parts.recipe;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.parts.PartBox;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeStore;
import io.github.zchrysaylor.opentui4j.parts.theme.Tokens;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;

/**
 * A small status label, as the registry's {@code badge} recipe: a padded box whose colors follow its variant and the
 * active theme, restyling live when the theme changes.
 */
public class Badge extends PartBox<Badge> {

    /** The badge's color role. */
    public enum Variant {
        /** Primary colors. */
        DEFAULT,
        /** Surface colors. */
        SECONDARY,
        /** No fill, a border in the theme's border style. */
        OUTLINE,
        DESTRUCTIVE,
        SUCCESS,
        WARNING
    }

    private final TextRenderable text;
    private final ThemeStore theme;
    private Variant variant;

    public Badge(App app, String label, Variant variant, ThemeStore theme) {
        super(app);
        this.theme = Objects.requireNonNull(theme, "theme");
        this.variant = Objects.requireNonNull(variant, "variant");
        this.text = new TextRenderable(app, label);
        row();
        add(text);
        apply(theme.get());
        addCleanup(theme.subscribe(this::apply));
    }

    public TextRenderable label() {
        return text;
    }

    public Variant variant() {
        return variant;
    }

    public Badge variant(Variant variant) {
        this.variant = Objects.requireNonNull(variant, "variant");
        apply(theme.get());
        return this;
    }

    public Badge label(String label) {
        text.text(label);
        return this;
    }

    private void apply(Tokens tokens) {
        if (isDestroyed()) {
            return;
        }
        Tokens.Colors c = tokens.colors();
        padding(0, tokens.density().paddingX());
        Color background = switch (variant) {
            case DEFAULT -> c.primary();
            case SECONDARY -> c.surface();
            case OUTLINE -> null;
            case DESTRUCTIVE -> c.destructive();
            case SUCCESS -> c.success();
            case WARNING -> c.warning();
        };
        Color foreground = switch (variant) {
            case DEFAULT -> c.primaryForeground();
            case SECONDARY, OUTLINE -> c.foreground();
            case DESTRUCTIVE -> c.destructiveForeground();
            case SUCCESS -> c.successForeground();
            case WARNING -> c.warningForeground();
        };
        if (background == null) {
            fill(false);
            border(tokens.borderStyle());
            borderColor(c.border());
        } else {
            noBorder();
            bg(background);
        }
        text.fg(foreground);
    }
}
