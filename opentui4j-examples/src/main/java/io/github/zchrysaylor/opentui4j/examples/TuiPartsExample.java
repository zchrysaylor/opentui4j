package io.github.zchrysaylor.opentui4j.examples;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.parts.Decimals;
import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.primitive.Accordion;
import io.github.zchrysaylor.opentui4j.parts.primitive.Collapsible;
import io.github.zchrysaylor.opentui4j.parts.primitive.Switch;
import io.github.zchrysaylor.opentui4j.parts.primitive.Tabs;
import io.github.zchrysaylor.opentui4j.parts.primitive.ToggleGroup;
import io.github.zchrysaylor.opentui4j.parts.recipe.Badge;
import io.github.zchrysaylor.opentui4j.parts.recipe.Recipes;
import io.github.zchrysaylor.opentui4j.parts.recipe.Recipes.AccordionSection;
import io.github.zchrysaylor.opentui4j.parts.recipe.Recipes.Item;
import io.github.zchrysaylor.opentui4j.parts.recipe.Recipes.TabSection;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeModeSetting;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeStore;
import io.github.zchrysaylor.opentui4j.parts.theme.Themes;
import io.github.zchrysaylor.opentui4j.parts.theme.Tokens;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * An interactive tour of the tuiparts.sh primitives and recipes over a live {@link ThemeStore}: a theme picker and
 * dark/light switch in the header, tabs of controls, inputs, and disclosure widgets, and a modal dialog.
 *
 * <p>Keys: {@code t} cycles themes, Tab moves focus, Escape closes the dialog, and {@code q} (outside text fields) or
 * Ctrl+C quits.
 */
public final class TuiPartsExample {
    /** The preset themes, in cycling order. */
    static final List<String> THEMES = List.of(Themes.TERMINAL, Themes.CATPPUCCIN, Themes.COBALT_DEEP,
            Themes.GRUVBOX, Themes.ROSE_PINE, Themes.ASCII);

    static final String DIALOG_TRIGGER_ID = "dialog-trigger";
    static final String DIALOG_POPUP_ID = "dialog-popup";
    static final String DIALOG_TITLE = "Deploy to production?";

    private TuiPartsExample() {}

    public static void main(String[] args) {
        try (App app = App.create(AppOptions.defaults().withTabFocus(true).withTitle("opentui4j · tuiparts"))) {
            build(app);
            app.run();
        }
    }

    /** Mounts the tuiparts showcase on {@code app.root()} over a fresh default theme store. */
    public static void build(App app) {
        build(app, Themes.createDefaultStore());
    }

    /** Mounts the tuiparts showcase on {@code app.root()}, styled by {@code theme}. */
    public static void build(App app, ThemeStore theme) {
        theme.setMode(ThemeModeSetting.DARK);
        Recipes ui = new Recipes(theme);
        BoxRenderable root = app.root();
        root.column();

        // Plain texts restyled together on each theme change.
        List<Consumer<Tokens.Colors>> restyles = new ArrayList<>();
        TextRenderable status = new TextRenderable(app, "Ready.");
        restyles.add(c -> status.fg(c.mutedForeground()));
        Consumer<String> report = status::text;

        // ---- header --------------------------------------------------------------------------------------------
        TextRenderable title = new TextRenderable(app, "tuiparts.sh").bold();
        TextRenderable subtitle = new TextRenderable(app, "· opentui4j recipes");
        restyles.add(c -> {
            title.fg(c.primary());
            subtitle.fg(c.mutedForeground());
        });
        Badge themeBadge = ui.badge(app, themeLabel(theme), Badge.Variant.DEFAULT);
        Badge modeBadge = ui.badge(app, modeLabel(theme), Badge.Variant.SECONDARY);
        Badge hint = ui.badge(app, "t: next theme", Badge.Variant.OUTLINE);
        BoxRenderable titleRow = new BoxRenderable(app).row().gap(1).alignItems(Align.CENTER)
                .children(title, subtitle, themeBadge, modeBadge, hint);

        ToggleGroup themePicker = ui.toggleGroup(app,
                THEMES.stream().map(name -> new Item(name, name)).toList(),
                List.of(theme.activeName()), false, Orientation.HORIZONTAL,
                values -> {
                    if (!values.isEmpty()) {
                        theme.setActive(values.getFirst());
                    }
                    report.accept("Theme picker: " + theme.activeName());
                });

        Switch.Root lightSwitch = ui.switchControl(app, "Light mode", false, (checked, details) -> {
            theme.setMode(checked ? ThemeModeSetting.LIGHT : ThemeModeSetting.DARK);
            report.accept("Mode: " + modeLabel(theme));
        });
        TextRenderable pickerLabel = new TextRenderable(app, "Theme");
        restyles.add(c -> pickerLabel.fg(c.mutedForeground()));
        BoxRenderable pickerRow = new BoxRenderable(app).row().gap(2).alignItems(Align.CENTER)
                .children(pickerLabel, themePicker, lightSwitch);

        BoxRenderable header = new BoxRenderable(app).column().children(titleRow, pickerRow);

        // ---- tabs ----------------------------------------------------------------------------------------------
        Tabs.Root tabs = ui.tabs(app, List.of(
                new TabSection("controls", "Controls", controlsPanel(app, ui, report)),
                new TabSection("inputs", "Inputs", inputsPanel(app, ui, report)),
                new TabSection("disclosure", "Disclosure", disclosurePanel(app, ui, restyles))),
                "controls", Tabs.ActivationMode.AUTOMATIC);
        tabs.grow(1);
        tabs.onValueChange((value, details) -> report.accept("Tab: " + value));

        // ---- dialog --------------------------------------------------------------------------------------------
        BoxRenderable dialogBody = new BoxRenderable(app).column().gap(1).children(
                ui.checkbox(app, "Don't ask again", false, (checked, d) -> report.accept("Don't ask again: " + checked)),
                ui.button(app, "Deploy", Recipes.Variant.PRIMARY, details -> report.accept("Deployed!")));
        Recipes.DialogHandle dialog = ui.dialog(app, "Open dialog", DIALOG_TITLE,
                "Tab cycles inside the dialog; Escape dismisses it.", dialogBody, "Cancel");
        dialog.trigger().id(DIALOG_TRIGGER_ID);
        dialog.popup().id(DIALOG_POPUP_ID);
        dialog.root().onOpenChange((open, details) ->
                report.accept(open ? "Dialog opened" : "Dialog closed (" + details.reason() + ")"));

        TextRenderable footer = new TextRenderable(app, "Tab: focus · Enter/Space: press · t: theme · Esc: close dialog · q: quit");
        restyles.add(c -> footer.fg(c.mutedForeground()));
        BoxRenderable bottom = new BoxRenderable(app).column().children(status, footer);

        BoxRenderable main = new BoxRenderable(app).column().grow(1).padding(0, 1).gap(1)
                .children(header, tabs, dialog.root(), bottom);
        // The portal floats over everything, so it mounts on the app root, last.
        root.add(main, dialog.portal());

        Consumer<Tokens> apply = tokens -> {
            Tokens.Colors c = tokens.colors();
            root.bg(c.background());
            restyles.forEach(restyle -> restyle.accept(c));
            themeBadge.label(themeLabel(theme));
            modeBadge.label(modeLabel(theme));
            // Controlled: the store is the source of truth, so `t` and the picker stay in sync.
            themePicker.store().setValue(List.of(theme.activeName()));
        };
        apply.accept(theme.get());
        theme.subscribe(apply);

        app.onKey((cx, key) -> {
            if (!key.isPress()) {
                return;
            }
            if (key.matches("q")) {
                cx.quit();
            } else if (key.matches("t")) {
                int next = (THEMES.indexOf(theme.activeName()) + 1) % THEMES.size();
                theme.setActive(THEMES.get(next));
                report.accept("Theme: " + theme.activeName());
                cx.stopPropagation();
            }
        });
    }

    private static String themeLabel(ThemeStore theme) {
        return "theme: " + theme.activeName();
    }

    private static String modeLabel(ThemeStore theme) {
        return theme.resolvedMode() == ThemeModeSetting.LIGHT ? "light" : "dark";
    }

    // ---- panels -------------------------------------------------------------------------------------------------

    private static BoxRenderable controlsPanel(App app, Recipes ui, Consumer<String> report) {
        BoxRenderable buttons = new BoxRenderable(app).row().gap(1).children(
                ui.button(app, "Primary", Recipes.Variant.PRIMARY, d -> report.accept("Pressed Primary")),
                ui.button(app, "Secondary", Recipes.Variant.SECONDARY, d -> report.accept("Pressed Secondary")),
                ui.button(app, "Outline", Recipes.Variant.OUTLINE, d -> report.accept("Pressed Outline")),
                ui.button(app, "Destructive", Recipes.Variant.DESTRUCTIVE, d -> report.accept("Pressed Destructive")));

        BoxRenderable toggles = new BoxRenderable(app).column().children(
                ui.checkbox(app, "Accept terms", false,
                        (checked, d) -> report.accept("Terms accepted: " + checked)),
                ui.switchControl(app, "Notifications", true,
                        (checked, d) -> report.accept("Notifications: " + checked)));

        BoxRenderable groups = new BoxRenderable(app).row().gap(4).children(
                ui.checkboxGroup(app,
                        List.of(new Item("email", "Email"), new Item("sms", "SMS"), new Item("push", "Push"),
                                new Item("fax", "Fax", true)),
                        List.of("email"), Orientation.VERTICAL, values -> report.accept("Channels: " + values)),
                ui.radioGroup(app,
                        List.of(new Item("s", "Small"), new Item("m", "Medium"), new Item("l", "Large")),
                        "m", Orientation.VERTICAL, value -> report.accept("Size: " + value)),
                ui.toggleGroup(app,
                        List.of(new Item("b", "Bold"), new Item("i", "Italic"), new Item("u", "Underline")),
                        List.of("b"), true, Orientation.HORIZONTAL, values -> report.accept("Format: " + values)));

        return new BoxRenderable(app).column().gap(1).children(buttons, toggles, groups);
    }

    private static BoxRenderable inputsPanel(App app, Recipes ui, Consumer<String> report) {
        var name = ui.input(app, "Project name", null).width(32);
        name.onSubmit((cx, value) -> report.accept("Project: " + value));
        var notes = ui.textarea(app, "Release notes…", null).width(48);
        return new BoxRenderable(app).column().gap(1).children(
                ui.slider(app, "Volume", 0, 100, 40, 5, value -> report.accept("Volume: " + Decimals.format(value))),
                ui.numberField(app, "Replicas", 1.0, 10.0, 3, 1, value -> report.accept("Replicas: " + value)),
                name,
                notes);
    }

    private static BoxRenderable disclosurePanel(App app, Recipes ui, List<Consumer<Tokens.Colors>> restyles) {
        TextRenderable details = new TextRenderable(app, "Collapsibles show and hide one region of content.");
        TextRenderable one = new TextRenderable(app, "Primitives are unstyled, accessible building blocks.");
        TextRenderable two = new TextRenderable(app, "Recipes style primitives with the active theme's tokens.");
        TextRenderable three = new TextRenderable(app, "A ThemeStore resolves base, theme, mode, and overrides.");
        restyles.add(c -> List.of(details, one, two, three).forEach(text -> text.fg(c.foreground())));
        Collapsible.Root collapsible = ui.collapsible(app, "What is a collapsible?", details, true);
        Accordion.Root accordion = ui.accordion(app, List.of(
                new AccordionSection("primitives", "Primitives", one),
                new AccordionSection("recipes", "Recipes", two),
                new AccordionSection("themes", "Themes", three)), List.of("recipes"), false);
        return new BoxRenderable(app).column().gap(1).children(collapsible, accordion);
    }
}
