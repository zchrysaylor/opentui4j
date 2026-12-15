package io.github.zchrysaylor.opentui4j.parts.recipe;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.layout.Justify;
import io.github.zchrysaylor.opentui4j.parts.Decimals;
import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.PressDetails;
import io.github.zchrysaylor.opentui4j.parts.RovingGroupBox;
import io.github.zchrysaylor.opentui4j.parts.primitive.Accordion;
import io.github.zchrysaylor.opentui4j.parts.primitive.Button;
import io.github.zchrysaylor.opentui4j.parts.primitive.Checkbox;
import io.github.zchrysaylor.opentui4j.parts.primitive.CheckboxGroup;
import io.github.zchrysaylor.opentui4j.parts.primitive.Collapsible;
import io.github.zchrysaylor.opentui4j.parts.primitive.Dialog;
import io.github.zchrysaylor.opentui4j.parts.primitive.Input;
import io.github.zchrysaylor.opentui4j.parts.primitive.NumberField;
import io.github.zchrysaylor.opentui4j.parts.primitive.Radio;
import io.github.zchrysaylor.opentui4j.parts.primitive.RadioGroup;
import io.github.zchrysaylor.opentui4j.parts.primitive.Slider;
import io.github.zchrysaylor.opentui4j.parts.primitive.Switch;
import io.github.zchrysaylor.opentui4j.parts.primitive.Tabs;
import io.github.zchrysaylor.opentui4j.parts.primitive.Textarea;
import io.github.zchrysaylor.opentui4j.parts.primitive.Toggle;
import io.github.zchrysaylor.opentui4j.parts.primitive.ToggleGroup;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeStore;
import io.github.zchrysaylor.opentui4j.parts.theme.Themes;
import io.github.zchrysaylor.opentui4j.parts.theme.Tokens;
import io.github.zchrysaylor.opentui4j.renderable.AbstractBoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Theme-reactive factories for the registry's Core recipes, built from the primitives. Every recipe applies the
 * {@link ThemeStore}'s tokens (colors, glyphs, border style, density), restyles itself when the theme changes, and
 * unsubscribes when its root widget is destroyed. Callers mount the returned widget wherever they like.
 */
public final class Recipes {

    /** Button color roles. */
    public enum Variant {
        PRIMARY,
        SECONDARY,
        OUTLINE,
        GHOST,
        DESTRUCTIVE
    }

    /** One labeled item of a checkbox, toggle, or radio group. */
    public record Item(String value, String label, boolean disabled) {
        public Item {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(label, "label");
        }

        public Item(String value, String label) {
            this(value, label, false);
        }
    }

    /** One accordion section. */
    public record AccordionSection(String value, String title, Renderable<?> content, boolean disabled) {
        public AccordionSection {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(content, "content");
        }

        public AccordionSection(String value, String title, Renderable<?> content) {
            this(value, title, content, false);
        }
    }

    /** One tab and its panel content. */
    public record TabSection(String value, String label, Renderable<?> content, boolean disabled) {
        public TabSection {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(content, "content");
        }

        public TabSection(String value, String label, Renderable<?> content) {
            this(value, label, content, false);
        }
    }

    /**
     * A dialog recipe's parts: mount {@link #root()} (which holds the trigger) inline and {@link #portal()} on
     * {@code app.root()}.
     */
    public record DialogHandle(Dialog.Root root, Dialog.Trigger trigger, Dialog.Portal portal, Dialog.Popup popup,
            Dialog.Close closeButton, Dialog.DialogStore store) {
        public boolean open() {
            return store.setOpen(true);
        }

        public boolean close() {
            return store.setOpen(false);
        }

        public boolean isOpen() {
            return store.isOpen();
        }
    }

    private final ThemeStore theme;

    /** Recipes over {@link Themes#createDefaultStore()}. */
    public Recipes() {
        this(Themes.createDefaultStore());
    }

    public Recipes(ThemeStore theme) {
        this.theme = Objects.requireNonNull(theme, "theme");
    }

    public ThemeStore theme() {
        return theme;
    }

    /** Applies {@code apply} now and on every theme change until {@code addCleanup}'s owner is destroyed. */
    private void bind(Consumer<Runnable> addCleanup, Consumer<Tokens> apply) {
        apply.accept(theme.get());
        addCleanup.accept(theme.subscribe(apply));
    }

    /** Restyles now, on every theme change, and on every state change reported through {@code onStateChange}. */
    private <S> void bindRestyle(Consumer<Runnable> addCleanup, Consumer<Consumer<S>> onStateChange,
            Runnable restyle) {
        bind(addCleanup, tokens -> restyle.run());
        onStateChange.accept(state -> restyle.run());
    }

    /** Adapts a value-only callback to a {@code (value, details)} handler; {@code null} stays {@code null}. */
    private static <T, D> BiConsumer<T, D> valueOnly(Consumer<? super T> callback) {
        return callback == null ? null : (value, details) -> callback.accept(value);
    }

    /**
     * Fills {@code group} with one item per entry, each built by {@code addItem} (which returns its restyle action),
     * spaces horizontal groups by {@code gap}, and restyles every item on theme changes.
     */
    private <G extends RovingGroupBox<G>> G group(G group, Orientation orientation, int gap, List<Item> items,
            Function<Item, Runnable> addItem) {
        group.gap(orientation == Orientation.HORIZONTAL ? gap : 0);
        List<Runnable> restyles = new ArrayList<>();
        for (Item item : items) {
            restyles.add(addItem.apply(item));
        }
        bind(group::addCleanup, tokens -> restyles.forEach(Runnable::run));
        return group;
    }

    /**
     * Builds the {@code <open>mark<close> label} row of a checkbox or radio inside {@code root}; returns the restyle
     * action.
     */
    private Runnable markRow(App app, Renderable<?> root, Supplier<? extends AbstractBoxRenderable<?>> indicator, String openGlyph,
            String closeGlyph, String label, Function<Tokens.Glyphs, String> markGlyph, BooleanSupplier disabled,
            BooleanSupplier focused) {
        root.row().gap(1).alignSelf(Align.START);
        BoxRenderable box = new BoxRenderable(app).row();
        TextRenderable open = new TextRenderable(app, openGlyph);
        BoxRenderable cell = new BoxRenderable(app).width(1);
        AbstractBoxRenderable<?> markHolder = indicator.get();
        TextRenderable mark = new TextRenderable(app, " ");
        markHolder.add(mark);
        cell.add(markHolder);
        TextRenderable close = new TextRenderable(app, closeGlyph);
        box.add(open, cell, close);
        TextRenderable text = new TextRenderable(app, label);
        root.add(box, text);
        return () -> {
            Tokens tokens = theme.get();
            Tokens.Colors c = tokens.colors();
            boolean isDisabled = disabled.getAsBoolean();
            boolean isFocused = focused.getAsBoolean();
            mark.text(markGlyph.apply(tokens.glyphs())).fg(isDisabled ? c.disabledForeground() : c.primary());
            Color frame = isDisabled ? c.disabledForeground() : isFocused ? c.focus() : c.border();
            open.fg(frame);
            close.fg(frame);
            text.fg(labelColor(c, isDisabled, isFocused));
        };
    }

    private static Color labelColor(Tokens.Colors c, boolean disabled, boolean focused) {
        return disabled ? c.disabledForeground() : focused ? c.focus() : c.foreground();
    }

    // ---- button & badge ------------------------------------------------------------------------------------------

    public Button button(App app, String label, Variant variant, Consumer<? super PressDetails> onPress) {
        Objects.requireNonNull(variant, "variant");
        Button button = new Button(app).onPress(onPress);
        TextRenderable text = new TextRenderable(app, label);
        button.row().alignSelf(Align.START).add(text);
        Runnable restyle = () -> {
            Tokens tokens = theme.get();
            Tokens.Colors c = tokens.colors();
            Button.ButtonState state = button.state();
            button.padding(0, tokens.density().paddingX());
            boolean outlined = variant == Variant.OUTLINE;
            if (outlined) {
                button.border(tokens.borderStyle()).borderColor(state.focused() ? c.focus() : c.border());
            }
            Color background;
            Color foreground;
            if (state.disabled()) {
                background = variant == Variant.GHOST || outlined ? null : c.disabled();
                foreground = c.disabledForeground();
            } else if (state.pressed()) {
                background = Themes.tint(c.focus(), c.foreground(), 0.3);
                foreground = c.primaryForeground();
            } else if (state.focused()) {
                background = c.focus();
                foreground = c.primaryForeground();
            } else {
                background = switch (variant) {
                    case PRIMARY -> c.primary();
                    case SECONDARY -> c.surface();
                    case DESTRUCTIVE -> c.destructive();
                    case OUTLINE, GHOST -> null;
                };
                foreground = switch (variant) {
                    case PRIMARY -> c.primaryForeground();
                    case DESTRUCTIVE -> c.destructiveForeground();
                    case SECONDARY, OUTLINE, GHOST -> c.foreground();
                };
            }
            if (background == null) {
                button.fill(false);
            } else {
                button.bg(background);
            }
            text.fg(foreground);
        };
        bindRestyle(button::addCleanup, button::onStateChange, restyle);
        return button;
    }

    public Badge badge(App app, String label, Badge.Variant variant) {
        return new Badge(app, label, variant, theme);
    }

    // ---- checkbox ------------------------------------------------------------------------------------------------

    /** Builds the {@code [mark] label} row of a checkbox inside {@code root}; returns the restyle action. */
    private Runnable checkboxRow(App app, Checkbox.Root root, String label) {
        return markRow(app, root, () -> new Checkbox.Indicator(app, root), "[", "]", label, Tokens.Glyphs::check,
                () -> root.state().disabled(), () -> root.state().focused());
    }

    public Checkbox.Root checkbox(App app, String label, boolean defaultChecked,
            BiConsumer<? super Boolean, ? super PressDetails> onCheckedChange) {
        Checkbox.Root root = new Checkbox.Root(app, new Checkbox.CheckboxStore(defaultChecked));
        root.onCheckedChange(onCheckedChange);
        bindRestyle(root::addCleanup, root::onStateChange, checkboxRow(app, root, label));
        return root;
    }

    public CheckboxGroup checkboxGroup(App app, List<Item> items, List<String> defaultValues, Orientation orientation,
            Consumer<? super List<String>> onValueChange) {
        CheckboxGroup group = new CheckboxGroup(app, defaultValues, orientation);
        group.onValueChange(valueOnly(onValueChange));
        return group(group, orientation, 2, items, item -> {
            Checkbox.Root root = new Checkbox.Root(app, group, item.value(), item.disabled());
            Runnable restyle = checkboxRow(app, root, item.label());
            root.onStateChange(state -> restyle.run());
            group.add(root);
            return restyle;
        });
    }

    // ---- switch --------------------------------------------------------------------------------------------------

    public Switch.Root switchControl(App app, String label, boolean defaultChecked,
            BiConsumer<? super Boolean, ? super PressDetails> onCheckedChange) {
        int trackWidth = 3;
        Switch.Root root = new Switch.Root(app, new Switch.SwitchStore(defaultChecked));
        root.onCheckedChange(onCheckedChange);
        root.row().gap(1).alignSelf(Align.START);
        BoxRenderable track = new BoxRenderable(app).relative().width(trackWidth).height(1);
        TextRenderable trackText = new TextRenderable(app, "");
        Switch.Thumb thumb = new Switch.Thumb(app, root);
        thumb.absolute().top(0).width(1).height(1);
        TextRenderable thumbText = new TextRenderable(app, "");
        thumb.add(thumbText);
        track.add(trackText, thumb);
        TextRenderable text = new TextRenderable(app, label);
        root.add(track, text);
        Runnable restyle = () -> {
            Tokens tokens = theme.get();
            Tokens.Colors c = tokens.colors();
            Switch.SwitchState state = root.state();
            trackText.text(tokens.glyphs().track().repeat(trackWidth)).fg(state.checked() ? c.primary() : c.border());
            thumbText.text(tokens.glyphs().thumb())
                    .fg(state.disabled() ? c.disabledForeground() : state.checked() ? c.primary() : c.mutedForeground());
            thumb.left(state.checked() ? trackWidth - 1 : 0);
            text.fg(labelColor(c, state.disabled(), state.focused()));
        };
        bindRestyle(root::addCleanup, root::onStateChange, restyle);
        return root;
    }

    // ---- toggle --------------------------------------------------------------------------------------------------

    private Runnable toggleStyle(App app, Toggle toggle, String label) {
        TextRenderable text = new TextRenderable(app, label);
        toggle.row().alignSelf(Align.START).add(text);
        return () -> {
            Tokens tokens = theme.get();
            Tokens.Colors c = tokens.colors();
            Toggle.ToggleState state = toggle.state();
            toggle.padding(0, tokens.density().paddingX());
            if (state.disabled()) {
                toggle.fill(false);
                text.fg(c.disabledForeground());
            } else if (state.pressed()) {
                toggle.bg(state.focused() ? c.focus() : c.primary());
                text.fg(c.primaryForeground());
            } else if (state.focused()) {
                toggle.bg(c.surface());
                text.fg(c.focus());
            } else {
                toggle.fill(false);
                text.fg(c.foreground());
            }
        };
    }

    public Toggle toggle(App app, String label, boolean defaultPressed,
            BiConsumer<? super Boolean, ? super PressDetails> onPressedChange) {
        Toggle toggle = new Toggle(app, new Toggle.ToggleStore(defaultPressed));
        toggle.onPressedChange(onPressedChange);
        bindRestyle(toggle::addCleanup, toggle::onStateChange, toggleStyle(app, toggle, label));
        return toggle;
    }

    public ToggleGroup toggleGroup(App app, List<Item> items, List<String> defaultValues, boolean multiple,
            Orientation orientation, Consumer<? super List<String>> onValueChange) {
        ToggleGroup group = new ToggleGroup(app, defaultValues, multiple, orientation);
        group.onValueChange(valueOnly(onValueChange));
        return group(group, orientation, 1, items, item -> {
            Toggle toggle = new Toggle(app, group, item.value(), item.disabled());
            Runnable restyle = toggleStyle(app, toggle, item.label());
            toggle.onStateChange(state -> restyle.run());
            group.add(toggle);
            return restyle;
        });
    }

    // ---- radio group ---------------------------------------------------------------------------------------------

    public RadioGroup radioGroup(App app, List<Item> items, String defaultValue, Orientation orientation,
            Consumer<? super String> onValueChange) {
        RadioGroup group = new RadioGroup(app, defaultValue, orientation);
        group.onValueChange(valueOnly(onValueChange));
        return group(group, orientation, 2, items, item -> {
            Radio.Root radio = new Radio.Root(app, group, item.value(), item.disabled());
            Runnable restyle = markRow(app, radio, () -> new Radio.Indicator(app, radio), "(", ")", item.label(),
                    Tokens.Glyphs::radio, () -> radio.state().disabled(), () -> radio.state().focused());
            radio.onStateChange(state -> restyle.run());
            group.add(radio);
            return restyle;
        });
    }

    // ---- disclosure ----------------------------------------------------------------------------------------------

    private static String chevron(boolean open) {
        return open ? "▾" : "▸"; // ▾ ▸
    }

    public Collapsible.Root collapsible(App app, String triggerLabel, Renderable<?> content, boolean defaultOpen) {
        Collapsible.Root root = new Collapsible.Root(app, defaultOpen);
        Collapsible.Trigger trigger = new Collapsible.Trigger(app, root);
        TextRenderable text = new TextRenderable(app, "");
        trigger.row().alignSelf(Align.START).add(text);
        Collapsible.Panel panel = new Collapsible.Panel(app, root);
        panel.padding(Edge.LEFT, 2).add(content);
        root.add(trigger, panel);
        Runnable restyle = () -> {
            Tokens.Colors c = theme.get().colors();
            Collapsible.CollapsibleState state = root.state();
            text.text(chevron(state.open()) + " " + triggerLabel)
                    .fg(labelColor(c, state.disabled(), trigger.isFocused()));
        };
        bindRestyle(root::addCleanup, root::onStateChange, restyle);
        trigger.onFocus((cx, focused) -> restyle.run());
        return root;
    }

    public Accordion.Root accordion(App app, List<AccordionSection> sections, List<String> defaultOpen,
            boolean multiple) {
        Accordion.Root root = new Accordion.Root(app, defaultOpen, multiple);
        List<Runnable> restyles = new ArrayList<>();
        for (AccordionSection section : sections) {
            Accordion.Item item = new Accordion.Item(app, root, section.value(), section.disabled());
            Accordion.Trigger trigger = new Accordion.Trigger(app, item);
            TextRenderable text = new TextRenderable(app, "");
            trigger.row().add(text);
            Accordion.Panel panel = new Accordion.Panel(app, item);
            panel.padding(Edge.LEFT, 2).add(section.content());
            item.add(trigger, panel);
            root.add(item);
            Runnable restyle = () -> {
                Tokens.Colors c = theme.get().colors();
                text.text(chevron(item.isOpen()) + " " + section.title())
                        .fg(labelColor(c, item.isDisabled(), trigger.isFocused()));
            };
            trigger.onFocus((cx, focused) -> restyle.run());
            restyles.add(restyle);
        }
        Runnable all = () -> restyles.forEach(Runnable::run);
        bind(root::addCleanup, tokens -> all.run());
        root.onStateChange(state -> all.run());
        return root;
    }

    // ---- tabs ----------------------------------------------------------------------------------------------------

    public Tabs.Root tabs(App app, List<TabSection> sections, String defaultValue, Tabs.ActivationMode mode) {
        Tabs.Root root = new Tabs.Root(app, defaultValue, mode);
        root.gap(1);
        Tabs.List list = new Tabs.List(app, root);
        list.gap(1);
        root.add(list);
        List<Runnable> restyles = new ArrayList<>();
        for (TabSection section : sections) {
            Tabs.Tab tab = new Tabs.Tab(app, root, section.value(), section.disabled());
            TextRenderable text = new TextRenderable(app, section.label());
            tab.row().add(text);
            list.add(tab);
            Runnable restyle = () -> {
                Tokens tokens = theme.get();
                Tokens.Colors c = tokens.colors();
                Tabs.TabState state = tab.state();
                tab.padding(0, tokens.density().paddingX());
                if (state.selected()) {
                    tab.bg(c.primary());
                } else if (state.focused()) {
                    tab.bg(c.surface());
                } else {
                    tab.fill(false);
                }
                text.fg(state.disabled() ? c.disabledForeground()
                        : state.selected() ? c.primaryForeground() : c.foreground());
            };
            tab.onStateChange(state -> restyle.run());
            restyles.add(restyle);
        }
        for (TabSection section : sections) {
            Tabs.Panel panel = new Tabs.Panel(app, root, section.value());
            panel.add(section.content());
            root.add(panel);
        }
        bind(root::addCleanup, tokens -> restyles.forEach(Runnable::run));
        return root;
    }

    // ---- slider & number field -----------------------------------------------------------------------------------

    public Slider.Root slider(App app, String label, double min, double max, double defaultValue, double step,
            Consumer<? super Double> onValueChange) {
        int trackSize = 20;
        Slider.Root root = new Slider.Root(app, new Slider.SliderStore(min, max, defaultValue, step));
        root.onValueChange(valueOnly(onValueChange));
        root.column().alignSelf(Align.START);
        TextRenderable labelText = new TextRenderable(app, "");
        Slider.Track track = new Slider.Track(app, root);
        track.relative().width(trackSize).height(1);
        TextRenderable trackText = new TextRenderable(app, "");
        trackText.absolute().left(0).top(0);
        Slider.Range range = new Slider.Range(app, root);
        range.absolute().left(0).top(0).height(1);
        TextRenderable rangeText = new TextRenderable(app, "");
        range.add(rangeText);
        Slider.Thumb thumb = new Slider.Thumb(app, root);
        thumb.absolute().top(0).width(1).height(1);
        TextRenderable thumbText = new TextRenderable(app, "");
        thumb.add(thumbText);
        track.add(trackText, range, thumb);
        root.add(labelText, track);
        Runnable restyle = () -> {
            Tokens tokens = theme.get();
            Tokens.Colors c = tokens.colors();
            Slider.SliderState state = root.state();
            int offset = (int) Math.round(state.ratio() * (trackSize - 1));
            String mark = tokens.glyphs().track();
            trackText.text(mark.repeat(trackSize)).fg(c.border());
            rangeText.text(mark.repeat(offset + 1)).fg(state.disabled() ? c.disabledForeground() : c.primary());
            range.width(offset + 1);
            thumb.left(offset);
            thumbText.text(tokens.glyphs().thumb()).fg(state.disabled() ? c.disabledForeground() : c.primary());
            labelText.text(label + ": " + Decimals.format(state.value()))
                    .fg(labelColor(c, state.disabled(), state.focused()));
        };
        bindRestyle(root::addCleanup, root::onStateChange, restyle);
        return root;
    }

    public NumberField.Root numberField(App app, String label, Double min, Double max, double defaultValue,
            double step, Consumer<? super Double> onValueChange) {
        NumberField.Root root = new NumberField.Root(app,
                new NumberField.NumberFieldStore(defaultValue, min, max, step));
        root.onValueChange(valueOnly(onValueChange));
        root.row().gap(1).alignSelf(Align.START);
        NumberField.ScrubArea scrub = new NumberField.ScrubArea(app, root);
        TextRenderable labelText = new TextRenderable(app, label);
        scrub.add(labelText);
        NumberField.Decrement decrement = new NumberField.Decrement(app, root);
        TextRenderable minus = new TextRenderable(app, "[-]");
        decrement.add(minus);
        NumberField.Input input = new NumberField.Input(app, root);
        input.width(8);
        NumberField.Increment increment = new NumberField.Increment(app, root);
        TextRenderable plus = new TextRenderable(app, "[+]");
        increment.add(plus);
        root.add(scrub, decrement, input, increment);
        Runnable restyle = () -> {
            Tokens.Colors c = theme.get().colors();
            NumberField.NumberFieldState state = root.state();
            labelText.fg(labelColor(c, state.disabled(), state.focused()));
            minus.fg(decrement.isDisabled() ? c.disabledForeground() : c.primary());
            plus.fg(increment.isDisabled() ? c.disabledForeground() : c.primary());
            input.fg(state.disabled() ? c.disabledForeground() : c.foreground()).textBg(c.surface())
                    .focusedFg(c.foreground()).focusedBg(c.surface()).cursorColor(c.focus());
        };
        bindRestyle(root::addCleanup, root::onStateChange, restyle);
        return root;
    }

    // ---- dialog --------------------------------------------------------------------------------------------------

    public DialogHandle dialog(App app, String triggerLabel, String title, String description, Renderable<?> body,
            String closeLabel) {
        Dialog.Root root = new Dialog.Root(app);
        root.alignSelf(Align.START);
        Dialog.Trigger trigger = new Dialog.Trigger(app, root);
        TextRenderable triggerText = new TextRenderable(app, triggerLabel);
        trigger.row().add(triggerText);
        root.add(trigger);

        Dialog.Portal portal = new Dialog.Portal(app, root);
        portal.widthPercent(100).heightPercent(100).justify(Justify.CENTER).alignItems(Align.CENTER);
        Dialog.Backdrop backdrop = new Dialog.Backdrop(app, root);
        backdrop.absolute().top(0).left(0).widthPercent(100).heightPercent(100);
        Dialog.Popup popup = new Dialog.Popup(app, root);
        popup.column().gap(1).padding(0, 1).minWidth(24);
        Dialog.Title titleText = new Dialog.Title(app, title);
        titleText.bold();
        Dialog.Description descriptionText = new Dialog.Description(app, description);
        Dialog.Close close = new Dialog.Close(app, root);
        TextRenderable closeText = new TextRenderable(app, closeLabel);
        close.row().alignSelf(Align.END).add(closeText);
        popup.add(titleText, descriptionText);
        if (body != null) {
            popup.add(body);
        }
        popup.add(close);
        portal.add(backdrop, popup);

        Runnable restyle = () -> {
            Tokens tokens = theme.get();
            Tokens.Colors c = tokens.colors();
            triggerText.fg(trigger.isFocused() ? c.primaryForeground() : c.foreground());
            trigger.padding(0, tokens.density().paddingX());
            trigger.bg(trigger.isFocused() ? c.focus() : c.surface());
            backdrop.bg(c.background());
            popup.bg(c.surface()).border(tokens.borderStyle()).borderColor(c.border());
            titleText.fg(c.foreground());
            descriptionText.fg(c.mutedForeground());
            close.padding(0, tokens.density().paddingX());
            close.bg(close.isFocused() ? c.focus() : c.primary());
            closeText.fg(c.primaryForeground());
        };
        bind(root::addCleanup, tokens -> restyle.run());
        portal.addCleanup(theme.subscribe(tokens -> restyle.run()));
        trigger.onFocus((cx, focused) -> restyle.run());
        close.onFocus((cx, focused) -> restyle.run());
        return new DialogHandle(root, trigger, portal, popup, close, root.store());
    }

    // ---- text entry ----------------------------------------------------------------------------------------------

    public Input input(App app, String placeholder, String initialValue) {
        Input input = new Input(app);
        input.placeholder(placeholder);
        if (initialValue != null) {
            input.value(initialValue);
        }
        bind(input::addCleanup, tokens -> {
            Tokens.Colors c = tokens.colors();
            input.fg(c.foreground()).textBg(c.surface()).focusedFg(c.foreground()).focusedBg(c.surface())
                    .placeholderColor(c.mutedForeground()).cursorColor(c.focus());
        });
        return input;
    }

    public Textarea textarea(App app, String placeholder, String initialValue) {
        Textarea textarea = new Textarea(app);
        textarea.placeholder(placeholder);
        if (initialValue != null) {
            textarea.text(initialValue);
        }
        textarea.height(4);
        bind(textarea::addCleanup, tokens -> {
            Tokens.Colors c = tokens.colors();
            textarea.fg(c.foreground()).textBg(c.surface()).focusedFg(c.foreground()).focusedBg(c.surface())
                    .placeholderColor(c.mutedForeground()).cursorColor(c.focus());
        });
        return textarea;
    }
}
