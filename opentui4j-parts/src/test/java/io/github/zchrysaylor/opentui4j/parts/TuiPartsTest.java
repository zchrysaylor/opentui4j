package io.github.zchrysaylor.opentui4j.parts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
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
import io.github.zchrysaylor.opentui4j.parts.recipe.Badge;
import io.github.zchrysaylor.opentui4j.parts.recipe.Recipes;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeDefinition;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeModeSetting;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeStore;
import io.github.zchrysaylor.opentui4j.parts.theme.Themes;
import io.github.zchrysaylor.opentui4j.parts.theme.Tokens;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TuiPartsTest {
    private TestApp t;
    private App app;

    @BeforeEach
    void setUp() {
        // Core leaves Tab to the app (tabFocus off by default); these tests exercise Tab traversal across parts.
        t = TestApp.create(60, 24, AppOptions.defaults().withTabFocus(true));
        app = t.app();
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private void click(Renderable<?> renderable) {
        t.render();
        Rect rect = renderable.bounds();
        t.click(rect.x(), rect.y());
    }

    private static TextRenderable label(App app, String text) {
        return new TextRenderable(app, text);
    }

    // ---- theme ---------------------------------------------------------------------------------------------------

    @Nested
    class ThemeTests {
        @Test
        void terminalBaseIsAnsiIndexed() {
            Tokens tokens = Themes.terminal();
            assertEquals(Color.DEFAULT_BG, tokens.colors().background());
            assertEquals(Color.DEFAULT_FG, tokens.colors().foreground());
            assertEquals(Color.indexed(8), tokens.colors().surface());
            assertEquals(Color.indexed(12), tokens.colors().focus());
            assertEquals(Color.indexed(4), tokens.colors().primary());
            assertEquals(Color.indexed(0), tokens.colors().warningForeground());
            assertEquals("✓", tokens.glyphs().check());
            assertEquals("●", tokens.glyphs().radio());
            assertEquals("─", tokens.glyphs().track());
            assertEquals(BorderStyle.SINGLE, tokens.borderStyle());
            assertEquals(new Tokens.Density(1, 2), tokens.density());
        }

        @Test
        void defaultStoreRegistersEveryPreset() {
            ThemeStore store = Themes.createDefaultStore();
            assertEquals(List.of("terminal", "catppuccin", "cobaltDeep", "gruvbox", "rosePine", "ascii"),
                    List.copyOf(store.registeredThemes()));
            assertEquals("terminal", store.activeName());
            assertEquals(ThemeModeSetting.SYSTEM, store.mode());
            assertEquals(ThemeModeSetting.DARK, store.resolvedMode());
            assertEquals(Themes.terminal(), store.get());
            assertFalse(store.setActive("nope"));
        }

        @Test
        void presetsCarryUpstreamValuesInBothModes() {
            ThemeStore store = Themes.createDefaultStore();
            store.setMode(ThemeModeSetting.DARK);
            assertTrue(store.setActive("catppuccin"));
            assertEquals(Color.hex(0x1E1E2E), store.get().colors().background());
            assertEquals(Color.hex(0x89B4FA), store.get().colors().primary());
            store.setMode(ThemeModeSetting.LIGHT);
            assertEquals(Color.hex(0xEFF1F5), store.get().colors().background());
            assertEquals(Color.hex(0x1E66F5), store.get().colors().primary());

            store.setActive("gruvbox");
            assertEquals(Color.hex(0xFBF1C7), store.get().colors().background());
            store.setMode(ThemeModeSetting.DARK);
            assertEquals(Color.hex(0x282828), store.get().colors().background());
            assertEquals(Color.hex(0x8EC07C), store.get().colors().focus());

            store.setActive("rosePine");
            assertEquals(Color.hex(0x191724), store.get().colors().background());
            store.setMode(ThemeModeSetting.LIGHT);
            assertEquals(Color.hex(0xFAF4ED), store.get().colors().background());

            store.setActive("cobaltDeep");
            assertEquals(Color.hex(0xF6F8FA), store.get().colors().background());
            // The light overlay leaves focus and destructive to the shared layer.
            assertEquals(Color.hex(0xFFC94D), store.get().colors().focus());
            assertEquals(Color.hex(0xE5484D), store.get().colors().destructive());
            store.setMode(ThemeModeSetting.DARK);
            assertEquals(Color.hex(0x0D1117), store.get().colors().background());
            assertEquals(Color.hex(0xFFB000), store.get().colors().primary());
            // Glyphs stay the terminal ones.
            assertEquals("✓", store.get().glyphs().check());

            store.setActive("ascii");
            assertEquals(new Tokens.Glyphs("x", "*", "*", "-"), store.get().glyphs());
            assertEquals(BorderStyle.SINGLE, store.get().borderStyle());
            assertEquals(Color.indexed(4), store.get().colors().primary());
        }

        @Test
        void systemModeFollowsDetection() {
            ThemeStore store = Themes.createDefaultStore();
            store.setActive("catppuccin");
            List<Tokens> seen = new ArrayList<>();
            Runnable off = store.subscribe(seen::add);
            assertEquals(Color.hex(0x1E1E2E), store.get().colors().background());
            store.setDetectedMode(ThemeMode.LIGHT);
            assertEquals(ThemeModeSetting.LIGHT, store.resolvedMode());
            assertEquals(Color.hex(0xEFF1F5), store.get().colors().background());
            assertEquals(1, seen.size());
            // Explicit dark ignores detection.
            store.setMode(ThemeModeSetting.DARK);
            assertEquals(Color.hex(0x1E1E2E), store.get().colors().background());
            // Re-setting to the same resolved mode does not notify.
            store.setMode(ThemeModeSetting.DARK);
            assertEquals(2, seen.size());
            off.run();
            store.setMode(ThemeModeSetting.LIGHT);
            assertEquals(2, seen.size());
        }

        @Test
        void snapshotIsStableAndOverridesLayerOnTop() {
            ThemeStore store = Themes.createDefaultStore();
            Tokens first = store.get();
            assertSame(first, store.get());
            store.override(tokens -> tokens.withColors(c -> c.withPrimary(Color.hex(0x123456))));
            assertEquals(Color.hex(0x123456), store.get().colors().primary());
            store.setActive("gruvbox");
            assertEquals(Color.hex(0x123456), store.get().colors().primary());
            assertEquals(Color.hex(0x282828), store.get().colors().background());
            store.override(null);
            assertEquals(Color.hex(0x83A598), store.get().colors().primary());
        }

        @Test
        void registeringTheActiveThemeReResolves() {
            ThemeStore store = Themes.createDefaultStore();
            AtomicInteger notified = new AtomicInteger();
            store.subscribe(tokens -> notified.incrementAndGet());
            store.register("custom", ThemeDefinition.of(tokens -> tokens.withBorderStyle(BorderStyle.ROUNDED)));
            assertEquals(0, notified.get());
            store.setActive("custom");
            assertEquals(BorderStyle.ROUNDED, store.get().borderStyle());
            store.register("custom", ThemeDefinition.of(tokens -> tokens.withBorderStyle(BorderStyle.DOUBLE)));
            assertEquals(BorderStyle.DOUBLE, store.get().borderStyle());
            assertEquals(2, notified.get());
        }

        @Test
        void tintBlendsSnapshots() {
            Color mixed = Themes.tint(Color.rgb(0, 0, 0), Color.rgb(200, 100, 50), 0.5);
            assertEquals(Color.rgb(100, 50, 25), mixed);
        }

        @Test
        void recipesRestyleLiveAndUnsubscribeOnDestroy() {
            ThemeStore store = Themes.createDefaultStore();
            store.setMode(ThemeModeSetting.DARK);
            Recipes recipes = new Recipes(store);
            Badge badge = recipes.badge(app, "New", Badge.Variant.DEFAULT);
            Checkbox.Root checkbox = recipes.checkbox(app, "Accept", true, null);
            t.root().add(badge, checkbox);
            assertTrue(t.screenText().contains("[✓] Accept"));
            assertEquals(Color.indexed(4), badge.paint().background());
            store.setActive("catppuccin");
            assertEquals(Color.hex(0x89B4FA), badge.paint().background());
            assertEquals(Color.hex(0x1E1E2E), badge.label().textOptions().fg());
            store.setActive("ascii");
            assertTrue(t.screenText().contains("[x] Accept"), t.screenText());
            badge.destroy();
            checkbox.destroy();
            // Destroyed recipes no longer listen.
            store.setActive("gruvbox");
            assertTrue(badge.isDestroyed());
        }
    }

    // ---- button --------------------------------------------------------------------------------------------------

    @Nested
    class ButtonTests {
        @Test
        void spaceEnterClickAndImperativePress() {
            List<PressDetails> presses = new ArrayList<>();
            Button button = new Button(app).onPress(presses::add);
            button.add(label(app, "Go"));
            t.root().add(button);
            button.focus();
            assertTrue(button.isFocused());
            t.pressKey("space");
            t.pressKey("enter");
            click(button);
            assertTrue(button.press());
            assertEquals(List.of(PressDetails.KEYBOARD, PressDetails.KEYBOARD, PressDetails.POINTER,
                    PressDetails.IMPERATIVE), presses);
            assertTrue(button.state().focused());
        }

        @Test
        void modifiedKeysDoNotPress() {
            AtomicInteger presses = new AtomicInteger();
            Button button = new Button(app).onPress(d -> presses.incrementAndGet());
            t.root().add(button.add(label(app, "Go")));
            button.focus();
            t.pressKey("ctrl+space");
            t.pressKey("shift+enter");
            assertEquals(0, presses.get());
        }

        @Test
        void disabledBlocksEverything() {
            AtomicInteger presses = new AtomicInteger();
            Button button = new Button(app).onPress(d -> presses.incrementAndGet());
            t.root().add(button.add(label(app, "Go")));
            button.focus();
            button.disabled(true);
            assertFalse(button.isFocused());
            assertFalse(button.isFocusable());
            button.focus();
            assertFalse(button.isFocused());
            t.pressKey("space");
            click(button);
            assertFalse(button.press());
            assertEquals(0, presses.get());
            button.disabled(false);
            assertTrue(button.isFocusable());
        }

        @Test
        void pointerPressedStateAndReleaseOutside() {
            AtomicInteger presses = new AtomicInteger();
            List<Button.ButtonState> states = new ArrayList<>();
            Button button = new Button(app).onPress(d -> presses.incrementAndGet()).onStateChange(states::add);
            button.width(4).height(1);
            t.root().add(button.add(label(app, "Go")));
            t.render();
            Rect rect = button.bounds();
            t.mouseDown(rect.x(), rect.y());
            assertTrue(button.isPressed());
            assertTrue(button.state().pressed());
            t.mouseUp(rect.x() + 30, rect.y() + 10);
            assertFalse(button.isPressed());
            assertEquals(0, presses.get());
            assertFalse(states.isEmpty());
        }
    }

    // ---- checkbox ------------------------------------------------------------------------------------------------

    @Nested
    class CheckboxTests {
        @Test
        void standaloneToggles() {
            List<Boolean> changes = new ArrayList<>();
            Checkbox.Root root = new Checkbox.Root(app).onCheckedChange((checked, details) -> changes.add(checked));
            Checkbox.Indicator indicator = new Checkbox.Indicator(app, root);
            indicator.add(label(app, "x"));
            root.row().add(indicator, label(app, " Agree"));
            t.root().add(root);
            assertFalse(indicator.isVisible());
            root.focus();
            t.pressKey("space");
            assertTrue(root.isChecked());
            assertTrue(indicator.isVisible());
            assertTrue(t.screenText().contains("x Agree"));
            click(root);
            assertFalse(root.isChecked());
            assertEquals(List.of(true, false), changes);
            assertTrue(root.state().tabbable());
        }

        @Test
        void controlledOnlyRequests() {
            Checkbox.Root root = new Checkbox.Root(app, Checkbox.CheckboxStore.controlled(false));
            AtomicReference<Boolean> requested = new AtomicReference<>();
            root.onCheckedChange((checked, details) -> requested.set(checked));
            t.root().add(root);
            root.press();
            assertEquals(true, requested.get());
            assertFalse(root.isChecked());
            root.checked(true);
            assertTrue(root.isChecked());
        }

        @Test
        void groupRovingFocusAndMultiSelection() {
            List<List<String>> changes = new ArrayList<>();
            CheckboxGroup group = new CheckboxGroup(app, List.of("b"), Orientation.VERTICAL)
                    .onValueChange((value, details) -> changes.add(value));
            Checkbox.Root a = group.item("a");
            Checkbox.Root b = group.item("b");
            Checkbox.Root c = new Checkbox.Root(app, group, "c", true);
            group.add(c);
            Checkbox.Root d = group.item("d");
            for (Checkbox.Root item : List.of(a, b, c, d)) {
                item.add(label(app, item.value()));
            }
            t.root().add(group);
            assertTrue(b.isChecked());
            // A single tab stop: Tab reaches only the first enabled item.
            assertEquals(List.of(a), app.focusOrder());
            t.pressKey("tab");
            assertTrue(a.isFocused());
            t.pressKey("space");
            assertEquals(List.of("b", "a"), group.value());
            t.pressKey("down");
            assertTrue(b.isFocused());
            assertTrue(b.state().tabbable());
            assertFalse(a.state().tabbable());
            t.pressKey("down");
            // c is disabled and skipped.
            assertTrue(d.isFocused());
            t.pressKey("enter");
            assertEquals(List.of("b", "a", "d"), group.value());
            t.pressKey("home");
            assertTrue(a.isFocused());
            t.pressKey("end");
            assertTrue(d.isFocused());
            t.pressKey("down");
            assertTrue(a.isFocused(), "focus loops by default");
            t.pressKey("up");
            assertTrue(d.isFocused());
            t.pressKey("space");
            assertEquals(List.of("b", "a"), group.value());
            assertEquals(3, changes.size());
            assertEquals(List.of(d), app.focusOrder());
        }

        @Test
        void groupDisabledBlocksItems() {
            CheckboxGroup group = new CheckboxGroup(app);
            Checkbox.Root a = group.item("a");
            t.root().add(group);
            group.disabled(true);
            assertTrue(a.isDisabled());
            assertTrue(app.focusOrder().isEmpty());
            a.press();
            assertTrue(group.value().isEmpty());
            group.disabled(false);
            assertEquals(List.of(a), app.focusOrder());
        }
    }

    // ---- switch --------------------------------------------------------------------------------------------------

    @Nested
    class SwitchTests {
        @Test
        void togglesAndKeepsThumbMounted() {
            Switch.Root root = new Switch.Root(app);
            Switch.Thumb thumb = new Switch.Thumb(app, root);
            List<Boolean> thumbStates = new ArrayList<>(List.of(thumb.state().checked()));
            thumb.onStateChange(state -> {
                if (thumbStates.isEmpty() || thumbStates.getLast() != state.checked()) {
                    thumbStates.add(state.checked());
                }
            });
            TextRenderable text = label(app, "off");
            thumb.add(text);
            root.add(thumb);
            root.onStateChange(state -> text.text(state.checked() ? "on" : "off"));
            t.root().add(root);
            assertTrue(t.screenText().contains("off"));
            root.focus();
            t.pressKey("space");
            assertTrue(root.isChecked());
            assertTrue(thumb.isVisible());
            assertTrue(thumb.state().checked());
            assertTrue(t.screenText().contains("on"));
            click(root);
            assertFalse(root.isChecked());
            assertTrue(thumb.isVisible());
            assertEquals(List.of(false, true, false), thumbStates);
        }

        @Test
        void recipeMovesThumb() {
            Recipes recipes = new Recipes();
            Switch.Root sw = recipes.switchControl(app, "Wifi", false, null);
            t.root().add(sw);
            assertTrue(t.screenText().contains("●── Wifi"), t.screenText());
            sw.press();
            assertTrue(t.screenText().contains("──● Wifi"), t.screenText());
        }
    }

    // ---- toggle --------------------------------------------------------------------------------------------------

    @Nested
    class ToggleTests {
        @Test
        void standaloneToggle() {
            Toggle toggle = new Toggle(app);
            List<Boolean> changes = new ArrayList<>();
            toggle.onPressedChange((pressed, details) -> changes.add(pressed));
            t.root().add(toggle.add(label(app, "B")));
            toggle.focus();
            t.pressKey("enter");
            assertTrue(toggle.isOn());
            toggle.press();
            assertFalse(toggle.isOn());
            assertEquals(List.of(true, false), changes);
        }

        @Test
        void singleModeDeselectsOnRepress() {
            ToggleGroup group = new ToggleGroup(app, List.of(), false, Orientation.HORIZONTAL);
            Toggle left = group.item("left");
            Toggle center = group.item("center");
            Toggle right = group.item("right");
            t.root().add(group);
            left.press();
            assertEquals(List.of("left"), group.value());
            center.press();
            assertEquals(List.of("center"), group.value());
            assertTrue(center.isOn());
            assertFalse(left.isOn());
            center.press();
            assertEquals(List.of(), group.value());
            left.focus();
            t.pressKey("right");
            assertTrue(center.isFocused());
            t.pressKey("left");
            t.pressKey("left");
            assertTrue(right.isFocused(), "loops to the end");
            // Vertical arrows do nothing in a horizontal group.
            t.pressKey("down");
            assertTrue(right.isFocused());
        }

        @Test
        void multipleModeAccumulatesAndLoopFocusOff() {
            ToggleGroup group = new ToggleGroup(app, List.of("bold"), true, Orientation.HORIZONTAL).loopFocus(false);
            Toggle bold = group.item("bold");
            Toggle italic = group.item("italic");
            Toggle underline = group.item("underline");
            t.root().add(group);
            italic.press();
            underline.press();
            assertEquals(List.of("bold", "italic", "underline"), group.value());
            bold.press();
            assertEquals(List.of("italic", "underline"), group.value());
            underline.focus();
            t.pressKey("right");
            assertTrue(underline.isFocused(), "no wrap without loopFocus");
            t.pressKey("home");
            assertTrue(bold.isFocused());
            t.pressKey("left");
            assertTrue(bold.isFocused());
        }
    }

    // ---- radio ---------------------------------------------------------------------------------------------------

    @Nested
    class RadioTests {
        private RadioGroup group;
        private Radio.Root a;
        private Radio.Root b;
        private Radio.Root c;
        private Radio.Root d;

        @BeforeEach
        void build() {
            group = new RadioGroup(app, "b", Orientation.VERTICAL);
            a = group.item("a");
            b = group.item("b");
            c = new Radio.Root(app, group, "c", true);
            group.add(c);
            d = group.item("d");
            for (Radio.Root radio : List.of(a, b, c, d)) {
                Radio.Indicator indicator = new Radio.Indicator(app, radio);
                indicator.add(label(app, "*"));
                radio.row().add(indicator, label(app, radio.value()));
            }
            t.root().add(group);
        }

        @Test
        void tabStopIsCheckedItem() {
            assertEquals(List.of(b), app.focusOrder());
            t.pressKey("tab");
            assertTrue(b.isFocused());
            assertTrue(t.screenText().contains("*b"));
        }

        @Test
        void arrowsSelectAndMoveFocusSkippingDisabled() {
            List<String> changes = new ArrayList<>();
            group.onValueChange((value, details) -> changes.add(value));
            b.focus();
            t.pressKey("down");
            assertTrue(d.isFocused());
            assertEquals("d", group.value());
            assertTrue(d.isChecked());
            assertFalse(b.isChecked());
            t.pressKey("right");
            assertTrue(a.isFocused());
            assertEquals("a", group.value());
            t.pressKey("up");
            assertEquals("d", group.value());
            t.pressKey("home");
            assertEquals("a", group.value());
            t.pressKey("end");
            assertEquals("d", group.value());
            assertEquals(List.of("d", "a", "d", "a", "d"), changes);
            assertEquals(List.of(d), app.focusOrder());
            c.press();
            assertEquals("d", group.value(), "a disabled radio does not select");
        }

        @Test
        void hidingTheFocusedItemFallsBack() {
            b.focus();
            assertTrue(b.isFocused());
            b.visible(false);
            assertTrue(d.isFocused(), "the nearest available item after it takes focus");
            assertEquals(List.of(d), app.focusOrder());
            b.visible(true);
            t.render();
            assertTrue(d.isFocused());
        }

        @Test
        void clickSelects() {
            click(a);
            assertEquals("a", group.value());
            assertTrue(a.isFocused());
            assertEquals(List.of(a), app.focusOrder());
        }
    }

    // ---- collapsible & accordion ---------------------------------------------------------------------------------

    @Test
    void collapsibleTriggerTogglesPanel() {
        Collapsible.Root root = new Collapsible.Root(app);
        Collapsible.Trigger trigger = new Collapsible.Trigger(app, root);
        trigger.add(label(app, "More"));
        Collapsible.Panel panel = new Collapsible.Panel(app, root);
        panel.add(label(app, "Hidden details"));
        root.add(trigger, panel);
        t.root().add(root);
        assertFalse(panel.isVisible());
        assertFalse(t.screenText().contains("Hidden details"));
        trigger.focus();
        t.pressKey("enter");
        assertTrue(root.isOpen());
        assertTrue(panel.isVisible());
        assertTrue(t.screenText().contains("Hidden details"));
        click(trigger);
        assertFalse(root.isOpen());
        assertFalse(t.screenText().contains("Hidden details"));
        root.disabled(true);
        trigger.press();
        assertFalse(root.isOpen());
    }

    private record AccordionParts(Accordion.Root root, List<Accordion.Trigger> triggers, List<Accordion.Panel> panels) {}

    private AccordionParts accordion(boolean multiple) {
        Accordion.Root root = new Accordion.Root(app, List.of(), multiple);
        List<Accordion.Trigger> triggers = new ArrayList<>();
        List<Accordion.Panel> panels = new ArrayList<>();
        for (String value : List.of("one", "two", "three")) {
            Accordion.Item item = new Accordion.Item(app, root, value);
            Accordion.Trigger trigger = new Accordion.Trigger(app, item);
            trigger.add(label(app, "T-" + value));
            Accordion.Panel panel = new Accordion.Panel(app, item);
            panel.add(label(app, "P-" + value));
            item.add(trigger, panel);
            root.add(item);
            triggers.add(trigger);
            panels.add(panel);
        }
        t.root().add(root);
        return new AccordionParts(root, triggers, panels);
    }

    @Test
    void accordionSingleExpansion() {
        AccordionParts parts = accordion(false);
        parts.triggers().get(0).press();
        assertEquals(List.of("one"), parts.root().value());
        assertTrue(parts.panels().get(0).isVisible());
        parts.triggers().get(1).press();
        assertEquals(List.of("two"), parts.root().value());
        assertFalse(parts.panels().get(0).isVisible());
        assertTrue(parts.panels().get(1).isVisible());
        String screen = t.screenText();
        assertTrue(screen.contains("P-two") && !screen.contains("P-one"));
        parts.triggers().get(1).press();
        assertEquals(List.of(), parts.root().value());
    }

    @Test
    void accordionMultipleExpansionAndNavigation() {
        AccordionParts parts = accordion(true);
        List<Accordion.Trigger> triggers = parts.triggers();
        assertEquals(List.of(triggers.get(0)), app.focusOrder());
        t.pressKey("tab");
        assertTrue(triggers.get(0).isFocused());
        t.pressKey("space");
        t.pressKey("down");
        assertTrue(triggers.get(1).isFocused());
        t.pressKey("enter");
        assertEquals(List.of("one", "two"), parts.root().value());
        t.pressKey("end");
        assertTrue(triggers.get(2).isFocused());
        t.pressKey("home");
        assertTrue(triggers.get(0).isFocused());
        t.pressKey("up");
        assertTrue(triggers.get(2).isFocused());
        // Left/right are not accordion keys.
        t.pressKey("right");
        assertTrue(triggers.get(2).isFocused());
        parts.root().store().setDisabled(true);
        triggers.get(2).press();
        assertEquals(List.of("one", "two"), parts.root().value());
    }

    // ---- tabs ----------------------------------------------------------------------------------------------------

    private record TabParts(Tabs.Root root, List<Tabs.Tab> tabs, List<Tabs.Panel> panels) {}

    private TabParts tabs(Tabs.ActivationMode mode) {
        Tabs.Root root = new Tabs.Root(app, null, mode);
        Tabs.List list = new Tabs.List(app, root);
        root.add(list);
        List<Tabs.Tab> tabs = new ArrayList<>();
        List<Tabs.Panel> panels = new ArrayList<>();
        for (String value : List.of("a", "b", "c")) {
            Tabs.Tab tab = new Tabs.Tab(app, root, value);
            tab.add(label(app, "[" + value + "]"));
            list.add(tab);
            tabs.add(tab);
        }
        for (String value : List.of("a", "b", "c")) {
            Tabs.Panel panel = new Tabs.Panel(app, root, value);
            panel.add(label(app, "panel " + value));
            root.add(panel);
            panels.add(panel);
        }
        t.root().add(root);
        return new TabParts(root, tabs, panels);
    }

    @Test
    void tabsAutomaticSelectsOnNavigation() {
        TabParts parts = tabs(Tabs.ActivationMode.AUTOMATIC);
        assertEquals("a", parts.root().value(), "the first tab is selected by default");
        assertTrue(parts.panels().get(0).isVisible());
        assertFalse(parts.panels().get(1).isVisible());
        t.pressKey("tab");
        assertTrue(parts.tabs().get(0).isFocused());
        t.pressKey("right");
        assertTrue(parts.tabs().get(1).isFocused());
        assertEquals("b", parts.root().value());
        assertTrue(parts.panels().get(1).isVisible());
        assertFalse(parts.panels().get(0).isVisible());
        assertTrue(t.screenText().contains("panel b"));
        t.pressKey("left");
        t.pressKey("left");
        assertEquals("c", parts.root().value());
        assertTrue(parts.tabs().get(2).state().selected());
    }

    @Test
    void tabsManualSelectsOnlyOnPress() {
        TabParts parts = tabs(Tabs.ActivationMode.MANUAL);
        parts.tabs().get(0).focus();
        t.pressKey("right");
        assertTrue(parts.tabs().get(1).isFocused());
        assertEquals("a", parts.root().value());
        t.pressKey("enter");
        assertEquals("b", parts.root().value());
        t.pressKey("end");
        assertTrue(parts.tabs().get(2).isFocused());
        t.pressKey("space");
        assertEquals("c", parts.root().value());
        click(parts.tabs().get(0));
        assertEquals("a", parts.root().value());
        assertTrue(t.screenText().contains("panel a"));
        // After blur, the selected tab is the tab stop.
        app.blur();
        assertEquals(List.of(parts.tabs().get(0)), app.focusOrder());
    }

    // ---- slider --------------------------------------------------------------------------------------------------

    private Slider.Track slider(Slider.SliderStore store, int width) {
        Slider.Root root = new Slider.Root(app, store);
        Slider.Track track = new Slider.Track(app, root);
        track.width(width).height(1);
        root.add(track);
        t.root().add(root);
        return track;
    }

    @Test
    void sliderDecimalSafeSteps() {
        Slider.SliderStore store = new Slider.SliderStore(0, 1, 0.1, 0.1, 0.5,
                Orientation.HORIZONTAL);
        Slider.Track track = slider(store, 11);
        List<Double> commits = new ArrayList<>();
        store.setOnValueCommit((value, details) -> commits.add(value));
        track.focus();
        t.pressKey("right");
        assertEquals(0.2, store.state().value());
        t.pressKey("right");
        assertEquals(0.3, store.state().value(), "0.1 + 0.1 + 0.1 is exactly 0.3");
        assertEquals(0.3, Decimals.add(0.1, 0.2));
        t.pressKey("shift+right");
        assertEquals(0.8, store.state().value());
        t.pressKey("pageup");
        assertEquals(1.0, store.state().value());
        t.pressKey("home");
        assertEquals(0.0, store.state().value());
        t.pressKey("end");
        assertEquals(1.0, store.state().value());
        t.pressKey("pagedown");
        assertEquals(0.5, store.state().value());
        t.pressKey("left");
        assertEquals(0.4, store.state().value());
        // Vertical keys do nothing on a horizontal slider.
        t.pressKey("up");
        assertEquals(0.4, store.state().value());
        assertEquals(List.of(0.2, 0.3, 0.8, 1.0, 0.0, 1.0, 0.5, 0.4), commits);
        assertTrue(store.state().focused());
    }

    @Test
    void sliderReadOnlyAndDisabled() {
        Slider.SliderStore store = new Slider.SliderStore(0, 100, 50, 1);
        Slider.Track track = slider(store, 21);
        track.focus();
        store.setReadOnly(true);
        t.pressKey("right");
        assertEquals(50.0, store.state().value());
        assertTrue(track.isFocused(), "read-only keeps focus");
        click(track);
        assertEquals(50.0, store.state().value());
        store.setReadOnly(false);
        store.setDisabled(true);
        assertFalse(track.isFocused());
        assertFalse(track.isFocusable());
        t.pressKey("right");
        assertEquals(50.0, store.state().value());
    }

    @Test
    void sliderPointerPressAndDrag() {
        Slider.SliderStore store = new Slider.SliderStore(0, 100, 0, 10);
        Slider.Track track = slider(store, 11);
        List<Slider.SliderChangeDetails> commits = new ArrayList<>();
        store.setOnValueCommit((value, details) -> commits.add(details));
        t.render();
        Rect rect = track.bounds();
        t.click(rect.x() + 5, rect.y());
        assertEquals(50.0, store.state().value());
        assertTrue(track.isFocused());
        t.mouseDown(rect.x() + 2, rect.y());
        assertEquals(20.0, store.state().value());
        t.mouseDrag(rect.x() + 8, rect.y());
        assertTrue(store.state().dragging());
        assertEquals(80.0, store.state().value());
        t.mouseDrag(rect.x() + 40, rect.y());
        assertEquals(100.0, store.state().value());
        t.mouseUp(rect.x() + 40, rect.y());
        assertFalse(store.state().dragging());
        assertEquals(2, commits.size());
        assertEquals(Slider.Reason.DRAG, commits.get(1).reason());
    }

    @Test
    void sliderRecipeRenders() {
        Recipes recipes = new Recipes();
        List<Double> values = new ArrayList<>();
        Slider.Root root = recipes.slider(app, "Volume", 0, 100, 50, 5, values::add);
        t.root().add(root);
        String screen = t.screenText();
        assertTrue(screen.contains("Volume: 50"), screen);
        assertTrue(screen.contains("●"), screen);
        root.store().stepByKey(KeyEvent.fromShortcut("right"));
        assertTrue(t.screenText().contains("Volume: 55"));
        assertEquals(List.of(55.0), values);
    }

    // ---- number field --------------------------------------------------------------------------------------------

    private record NumberParts(NumberField.Root root, NumberField.InputField input, NumberField.Decrement minus,
            NumberField.Increment plus, NumberField.ScrubArea scrub) {}

    private NumberParts numberField(NumberField.NumberFieldStore store) {
        NumberField.Root root = new NumberField.Root(app, store);
        NumberField.ScrubArea scrub = new NumberField.ScrubArea(app, root);
        scrub.add(label(app, "Qty"));
        NumberField.Decrement minus = new NumberField.Decrement(app, root);
        minus.add(label(app, "-"));
        NumberField.InputField input = new NumberField.InputField(app, root);
        input.width(8);
        NumberField.Increment plus = new NumberField.Increment(app, root);
        plus.add(label(app, "+"));
        root.gap(1).add(scrub, minus, input, plus);
        t.root().add(root);
        return new NumberParts(root, input, minus, plus, scrub);
    }

    @Test
    void numberFieldButtonsAndClamping() {
        NumberParts parts = numberField(new NumberField.NumberFieldStore(0.8, 0.0, 1.0, 0.1));
        NumberField.NumberFieldStore store = parts.root().store();
        assertEquals("0.8", parts.input().value());
        click(parts.plus());
        assertEquals(0.9, store.state().value());
        assertFalse(parts.plus().isFocused(), "step buttons do not take focus");
        parts.plus().press();
        assertEquals(1.0, store.state().value());
        assertTrue(parts.plus().isDisabled(), "at max");
        assertFalse(parts.plus().press());
        assertEquals("1", parts.input().value());
        parts.minus().press();
        parts.minus().press();
        assertEquals(0.8, store.state().value());
        assertEquals(List.of(), app.focusOrder().stream().filter(w -> w instanceof NumberField.StepButton<?>).toList());
    }

    @Test
    void numberFieldKeysDraftAndCommit() {
        NumberParts parts = numberField(new NumberField.NumberFieldStore(5.0, 0.0, 100.0, 1, 10));
        NumberField.NumberFieldStore store = parts.root().store();
        List<Double> commits = new ArrayList<>();
        store.setOnValueCommit((value, details) -> commits.add(value));
        parts.input().focus();
        t.pressKey("up");
        assertEquals(6.0, store.state().value());
        t.pressKey("down");
        t.pressKey("down");
        assertEquals(4.0, store.state().value());
        t.pressKey("pageup");
        assertEquals(14.0, store.state().value());
        t.pressKey("shift+down");
        assertEquals(4.0, store.state().value());
        t.pressKey("end");
        assertEquals(100.0, store.state().value());
        t.pressKey("home");
        assertEquals(0.0, store.state().value());
        assertEquals("0", parts.input().value());

        // Type a draft past the max: the draft keeps it, Enter clamps and reformats.
        parts.input().value("");
        store.editInput("");
        t.type("250");
        assertEquals("250", store.state().draft());
        t.pressKey("enter");
        assertEquals(100.0, store.state().value());
        assertEquals("100", parts.input().value());
        // Non-numeric characters are rejected.
        t.type("x");
        assertEquals("100", parts.input().value());
        // A draft commits on blur.
        t.type(".5");
        assertEquals("100.5", store.state().draft());
        app.blur();
        assertEquals(100.0, store.state().value());
        assertEquals("100", store.state().draft());
        assertTrue(commits.contains(100.0));
    }

    @Test
    void numberFieldScrubbing() {
        NumberParts parts = numberField(new NumberField.NumberFieldStore(10.0, 0.0, 20.0, 0.5));
        NumberField.NumberFieldStore store = parts.root().store();
        List<Double> commits = new ArrayList<>();
        store.setOnValueCommit((value, details) -> commits.add(value));
        t.render();
        Rect rect = parts.scrub().bounds();
        t.mouseDown(rect.x(), rect.y());
        assertTrue(store.state().scrubbing());
        t.mouseDrag(rect.x() + 4, rect.y());
        assertEquals(12.0, store.state().value());
        t.mouseDrag(rect.x() + 3, rect.y());
        assertEquals(11.5, store.state().value());
        t.mouseUp(rect.x() + 3, rect.y());
        assertFalse(store.state().scrubbing());
        assertEquals(List.of(11.5), commits);
        assertEquals("11.5", parts.input().value());
    }

    // ---- dialog --------------------------------------------------------------------------------------------------

    private record DialogParts(Dialog.Root root, Dialog.Trigger trigger, Dialog.Portal portal,
            Dialog.Backdrop backdrop, Dialog.Popup popup, Button action, Dialog.Close close) {}

    private DialogParts dialog(String name) {
        Dialog.Root root = new Dialog.Root(app);
        Dialog.Trigger trigger = new Dialog.Trigger(app, root);
        trigger.add(label(app, "Open " + name));
        root.add(trigger);
        Dialog.Portal portal = new Dialog.Portal(app, root);
        portal.widthPercent(100).heightPercent(100);
        Dialog.Backdrop backdrop = new Dialog.Backdrop(app, root);
        backdrop.absolute().top(0).left(0).widthPercent(100).heightPercent(100);
        Dialog.Popup popup = new Dialog.Popup(app, root);
        popup.absolute().top(5).left(10).width(30).height(8).bg(Color.BLUE);
        Button action = new Button(app);
        action.add(label(app, "Action " + name));
        Dialog.Close close = new Dialog.Close(app, root);
        close.add(label(app, "Close " + name));
        popup.add(new Dialog.Title(app, "Title " + name), new Dialog.Description(app, "Desc " + name), action,
                close);
        portal.add(backdrop, popup);
        t.root().add(root);
        t.root().add(portal);
        return new DialogParts(root, trigger, portal, backdrop, popup, action, close);
    }

    @Test
    void dialogOpensFocusesTrapsAndRestores() {
        Button outside = new Button(app);
        outside.add(label(app, "Outside"));
        t.root().add(outside);
        DialogParts d = dialog("A");
        assertFalse(d.portal().isVisible());
        assertFalse(t.screenText().contains("Title A"));
        d.trigger().focus();
        t.pressKey("enter");
        assertTrue(d.root().isOpen());
        assertTrue(d.portal().isVisible());
        assertTrue(d.backdrop().isVisible());
        assertTrue(d.popup().isVisible());
        assertTrue(t.screenText().contains("Title A"));
        assertTrue(t.screenText().contains("Desc A"));
        assertTrue(d.action().isFocused(), "focus moves to the popup's first focusable descendant");
        assertEquals(1000, d.portal().paint().zIndex());
        assertEquals(1001, d.backdrop().paint().zIndex());
        assertEquals(1002, d.popup().paint().zIndex());
        t.pressKey("tab");
        assertTrue(d.close().isFocused());
        t.pressKey("tab");
        assertTrue(d.action().isFocused(), "Tab wraps inside the popup");
        t.pressKey("shift+tab");
        assertTrue(d.close().isFocused());
        t.pressKey("escape");
        assertFalse(d.root().isOpen());
        assertFalse(d.portal().isVisible());
        assertTrue(d.trigger().isFocused(), "focus returns to the trigger");
        assertFalse(t.screenText().contains("Title A"));
    }

    @Test
    void dialogPreventDefaultCancelsDismissal() {
        DialogParts d = dialog("A");
        List<Dialog.Reason> reasons = new ArrayList<>();
        AtomicReference<Boolean> block = new AtomicReference<>(true);
        d.root().onOpenChange((open, details) -> {
            reasons.add(details.reason());
            if (!open && block.get()) {
                details.preventDefault();
            }
        });
        d.trigger().press();
        assertTrue(d.root().isOpen());
        t.pressKey("escape");
        assertTrue(d.root().isOpen(), "prevented");
        d.close().press();
        assertTrue(d.root().isOpen());
        // A programmatic change is not cancelable.
        assertTrue(d.root().store().setOpen(false));
        assertFalse(d.root().isOpen());
        assertEquals(List.of(Dialog.Reason.TRIGGER, Dialog.Reason.ESCAPE, Dialog.Reason.CLOSE,
                Dialog.Reason.PROGRAMMATIC), reasons);
    }

    @Test
    void dialogBackdropClickDismissesAndPopupClickDoesNot() {
        DialogParts d = dialog("A");
        List<Dialog.Reason> reasons = new ArrayList<>();
        d.root().onOpenChange((open, details) -> reasons.add(details.reason()));
        d.trigger().press();
        t.render();
        Rect popup = d.popup().bounds();
        t.click(popup.x() + 1, popup.y() + 6);
        assertTrue(d.root().isOpen(), "a click inside the popup keeps it open");
        t.click(1, 22);
        assertFalse(d.root().isOpen());
        assertEquals(List.of(Dialog.Reason.TRIGGER, Dialog.Reason.OUTSIDE), reasons);
    }

    @Test
    void stackedDialogsOrderAndEscapeTopmostFirst() {
        DialogParts first = dialog("A");
        DialogParts second = dialog("B");
        first.trigger().press();
        assertTrue(first.action().isFocused());
        second.trigger().press();
        assertTrue(second.action().isFocused());
        assertEquals(List.of(first.root().store(), second.root().store()), Dialog.openDialogs(app));
        assertEquals(1000, first.portal().paint().zIndex());
        assertEquals(1010, second.portal().paint().zIndex());
        assertEquals(1012, second.popup().paint().zIndex());
        t.pressKey("tab");
        assertTrue(second.close().isFocused(), "Tab stays in the topmost popup");
        t.pressKey("tab");
        assertTrue(second.action().isFocused());
        t.pressKey("escape");
        assertFalse(second.root().isOpen());
        assertTrue(first.root().isOpen());
        assertTrue(first.action().isFocused() || second.trigger().isFocused());
        t.pressKey("escape");
        assertFalse(first.root().isOpen());
        assertTrue(Dialog.openDialogs(app).isEmpty());
    }

    @Test
    void dialogRecipeHandle() {
        Recipes recipes = new Recipes();
        Recipes.DialogHandle handle = recipes.dialog(app, "Delete", "Delete file?", "This cannot be undone.",
                null, "Cancel");
        t.root().add(handle.root());
        t.root().add(handle.portal());
        assertTrue(t.screenText().contains("Delete"));
        assertTrue(handle.open());
        String screen = t.screenText();
        assertTrue(screen.contains("Delete file?"), screen);
        assertTrue(screen.contains("This cannot be undone."));
        assertTrue(handle.closeButton().isFocused());
        t.pressKey("enter");
        assertFalse(handle.isOpen());
        assertTrue(handle.trigger().isFocused() || app.focused() == null);
    }

    // ---- input & textarea ----------------------------------------------------------------------------------------

    @Test
    void inputDisabledGatingAndFocusablePreservation() {
        Input input = new Input(app);
        List<String> submits = new ArrayList<>();
        List<String> parentClicks = new ArrayList<>();
        BoxRenderable parent = new BoxRenderable(app).onMouseDown((cx, ev) -> parentClicks.add("parent"));
        input.onSubmit((cx, value) -> submits.add(value));
        input.width(20);
        parent.add(input);
        t.root().add(parent);
        input.focus();
        t.type("hi");
        assertEquals("hi", input.value());

        input.disabled(true);
        assertFalse(input.isFocused());
        assertFalse(input.isFocusable());
        input.focus();
        assertFalse(input.isFocused());
        t.type("x");
        t.paste("yz");
        assertEquals("hi", input.value());
        // Disabled mouse click is consumed and does not bubble to parent or focus input.
        t.click(1, 0);
        assertTrue(parentClicks.isEmpty(), "disabled input swallows non-scroll mouse events");
        assertFalse(input.isFocused());

        input.disabled(false);
        assertTrue(input.isFocusable());
        input.focus();
        t.pressKey("enter");
        assertEquals(List.of("hi"), submits);

        // Explicit focusable(false) is preserved across disabled toggle.
        input.focusable(false);
        input.disabled(true);
        input.disabled(false);
        assertFalse(input.isFocusable());
    }

    @Test
    void textareaDisabledGating() {
        Textarea textarea = new Textarea(app);
        textarea.width(20).height(3);
        t.root().add(textarea);
        textarea.focus();
        t.type("ab");
        assertEquals("ab", textarea.text());
        textarea.disabled(true);
        assertFalse(textarea.isFocused());
        t.paste("zz");
        textarea.focus();
        t.type("c");
        assertEquals("ab", textarea.text());
        textarea.disabled(false);
        textarea.focus();
        t.paste("!");
        assertEquals("ab!", textarea.text());
    }

    // ---- recipes -------------------------------------------------------------------------------------------------

    @Test
    void recipesRender() {
        Recipes recipes = new Recipes();
        List<String> events = new ArrayList<>();
        BoxRenderable column = new BoxRenderable(app).column();
        Button button = recipes.button(app, "Save", Recipes.Variant.PRIMARY, d -> events.add("save"));
        Badge badge = recipes.badge(app, "Beta", Badge.Variant.WARNING);
        RadioGroup radios = recipes.radioGroup(app, List.of(new Recipes.Item("s", "Small"),
                new Recipes.Item("l", "Large")), "l", Orientation.HORIZONTAL, events::add);
        ToggleGroup toggles = recipes.toggleGroup(app, List.of(new Recipes.Item("b", "B"),
                new Recipes.Item("i", "I")), List.of(), true, Orientation.HORIZONTAL, v -> events.add(v.toString()));
        CheckboxGroup checks = recipes.checkboxGroup(app, List.of(new Recipes.Item("x", "Ex"),
                new Recipes.Item("y", "Why", true)), List.of("x"), Orientation.HORIZONTAL, null);
        column.add(button, badge, radios, toggles, checks);
        t.root().add(column);
        String screen = t.screenText();
        assertTrue(screen.lines().anyMatch(line -> line.equals(" Save")), screen);
        assertTrue(screen.lines().anyMatch(line -> line.equals(" Beta")), screen);
        assertTrue(screen.contains(" B   I"), screen);
        assertTrue(screen.contains("( ) Small  (●) Large"), screen);
        assertTrue(screen.contains("[✓] Ex  [ ] Why"), screen);
        button.press();
        radios.store().requestValue("s", PressDetails.IMPERATIVE);
        assertTrue(t.screenText().contains("(●) Small  ( ) Large"));
        assertEquals(List.of("save", "s"), events);
        Tokens.Colors c = recipes.theme().get().colors();
        assertEquals(c.primary(), button.paint().background());
        button.focus();
        assertEquals(c.focus(), button.paint().background());
        assertEquals(c.warning(), badge.paint().background());
    }

    @Test
    void disclosureRecipesRender() {
        Recipes recipes = new Recipes();
        Collapsible.Root collapsible = recipes.collapsible(app, "Details", label(app, "Secret"), false);
        Accordion.Root accordion = recipes.accordion(app, List.of(
                new Recipes.AccordionSection("a", "Alpha", label(app, "alpha body")),
                new Recipes.AccordionSection("b", "Beta", label(app, "beta body"))), List.of("b"), false);
        Tabs.Root tabs = recipes.tabs(app, List.of(new Recipes.TabSection("one", "One", label(app, "first")),
                new Recipes.TabSection("two", "Two", label(app, "second"))), "two", Tabs.ActivationMode.AUTOMATIC);
        t.root().add(collapsible, accordion, tabs);
        String screen = t.screenText();
        assertTrue(screen.contains("▸ Details"), screen);
        assertFalse(screen.contains("Secret"));
        assertTrue(screen.contains("▸ Alpha"), screen);
        assertTrue(screen.contains("▾ Beta"), screen);
        assertTrue(screen.contains("beta body"));
        assertTrue(screen.contains("second") && !screen.contains("first"), screen);
        collapsible.store().requestToggle(PressDetails.IMPERATIVE);
        assertTrue(t.screenText().contains("▾ Details"));
        assertTrue(t.screenText().contains("Secret"));
    }

    @Test
    void numberFieldAndTextRecipesRender() {
        Recipes recipes = new Recipes();
        NumberField.Root field = recipes.numberField(app, "Count", 0.0, 10.0, 3, 1, null);
        Input input = recipes.input(app, "Name", "Ada");
        input.width(10);
        Textarea textarea = recipes.textarea(app, "Notes", "hello");
        textarea.width(20);
        t.root().add(field, input, textarea);
        String screen = t.screenText();
        assertTrue(screen.contains("Count [-] 3"), screen);
        assertTrue(screen.contains("[+]"), screen);
        assertTrue(screen.contains("Ada"));
        assertTrue(screen.contains("hello"));
        recipes.theme().setActive("ascii");
        assertTrue(t.screenText().contains("Count [-] 3"));
    }

    // ---- roving collection ---------------------------------------------------------------------------------------

    @Test
    void rovingCollectionNavigationRules() {
        RovingCollection collection = new RovingCollection(Orientation.HORIZONTAL);
        List<String> focused = new ArrayList<>();
        List<RovingCollection.ItemRegistration> regs = new ArrayList<>();
        boolean[] available = {true, true, true};
        for (int i = 0; i < 3; i++) {
            int index = i;
            regs.add(collection.register("v" + i, false, new RovingCollection.Item() {
                @Override
                public void focus() {
                    focused.add("v" + index);
                    regs.get(index).setActive(true);
                }

                @Override
                public boolean isAvailable() {
                    return available[index];
                }
            }));
        }
        assertSame(regs.get(0), collection.tabStop().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> collection.register("v1", false, () -> {}));
        assertEquals(regs.get(1), collection.navigationTarget(regs.get(0), RovingCollection.Direction.NEXT).orElseThrow());
        assertEquals(regs.get(2), collection.navigationTarget(regs.get(0), RovingCollection.Direction.PREVIOUS)
                .orElseThrow());
        collection.setLoopFocus(false);
        assertTrue(collection.navigationTarget(regs.get(0), RovingCollection.Direction.PREVIOUS).isEmpty());
        regs.get(1).setDisabled(true);
        assertEquals(regs.get(2), collection.navigationTarget(regs.get(0), RovingCollection.Direction.NEXT).orElseThrow());
        regs.get(2).focus();
        assertSame(regs.get(2), collection.tabStop().orElseThrow());
        available[2] = false;
        regs.get(2).refreshAvailability();
        assertEquals(List.of("v2", "v0"), focused, "fallback goes to the nearest available item");
        assertSame(regs.get(0), collection.tabStop().orElseThrow());
        collection.setDisabled(true);
        assertTrue(collection.tabStop().isEmpty());
    }

    @Test
    void standaloneCheckboxAndToggleInsideTabs() {
        Recipes ui = new Recipes();
        Checkbox.Root cb = ui.checkbox(app, "Accept terms", false, null);
        Toggle toggle = ui.toggle(app, "Bold", false, null);
        BoxRenderable panel = new BoxRenderable(app).column().children(cb, toggle);
        Tabs.Root tabs = ui.tabs(app, List.of(new Recipes.TabSection("main", "Main", panel)),
                "main", Tabs.ActivationMode.AUTOMATIC);
        t.root().add(tabs);
        String screen = t.screenText();
        assertTrue(screen.contains("Accept terms"), screen);
        assertTrue(screen.contains("Bold"), screen);
        cb.focus();
        t.pressKey("space");
        assertTrue(cb.isChecked());
        toggle.focus();
        t.pressKey("space");
        assertTrue(toggle.isOn());
    }

    @Test
    void partBoxFluentChainingUniformReleaseAndTabsOrientation() {
        // PartBox / RovingGroupBox fluent chaining preserves concrete subclass type.
        Tabs.Root tabs = new Tabs.Root(app, "a", Tabs.ActivationMode.AUTOMATIC, Orientation.VERTICAL)
                .padding(1)
                .loopFocus(false);
        Tabs.List list = new Tabs.List(app, tabs).gap(1);
        Tabs.Tab ta = new Tabs.Tab(app, tabs, "a");
        Tabs.Tab tb = new Tabs.Tab(app, tabs, "b", true);
        Tabs.Tab tc = new Tabs.Tab(app, tabs, "c");
        list.add(ta, tb, tc);
        tabs.add(list);
        t.root().add(tabs);

        ta.focus();
        t.pressKey("down");
        assertEquals("c", tabs.value(), "vertical tabs use Down and skip disabled tab");

        // Dynamic orientation change updates layout direction too.
        tabs.store().setOrientation(Orientation.HORIZONTAL);
        t.pressKey("left");
        assertEquals("a", tabs.value());

        // Controlled + uniform release() works across stores.
        tabs.store().setValue("c");
        assertEquals("c", tabs.value());
        ta.press();
        assertEquals("c", tabs.value(), "controlled ignores press");
        tabs.store().release();
        ta.press();
        assertEquals("a", tabs.value(), "released store updates again");

        Collapsible.CollapsibleStore collapsible = new Collapsible.CollapsibleStore(false);
        collapsible.setOpen(true);
        collapsible.requestToggle(PressDetails.IMPERATIVE);
        assertTrue(collapsible.state().open());
        collapsible.release();
        collapsible.requestToggle(PressDetails.IMPERATIVE);
        assertFalse(collapsible.state().open());
    }

    @Test
    void dialogDisabledTriggerCtrlTabPassthroughPortalDestroyAndConcurrency() throws Exception {
        Dialog.Root root = new Dialog.Root(app).padding(1);
        Dialog.Trigger trigger = new Dialog.Trigger(app, root).disabled(true);
        Dialog.Portal portal = new Dialog.Portal(app, root);
        Dialog.Popup popup = new Dialog.Popup(app, root);
        Dialog.Close close = new Dialog.Close(app, root).disabled(true);
        Button initial = new Button(app);
        popup.initialFocus(initial).add(initial, close);
        portal.add(popup);
        root.add(trigger);
        t.root().add(root, portal);

        assertFalse(trigger.press(), "disabled trigger ignores press");
        trigger.disabled(false);
        assertTrue(trigger.press());
        assertTrue(root.isOpen());
        assertTrue(initial.isFocused(), "Popup.initialFocus receives focus on open");
        assertFalse(close.press(), "disabled close ignores press");

        // Ctrl+Tab is NOT trapped by the dialog Tab cycle.
        List<String> ctrlTabs = new ArrayList<>();
        app.onKey((cx, k) -> {
            if (k.matches("ctrl+tab")) {
                ctrlTabs.add("ctrl+tab");
            }
        });
        t.pressKey("ctrl+tab");
        assertEquals(List.of("ctrl+tab"), ctrlTabs);

        // Destroying an open Portal restores focus to the trigger.
        portal.destroy();
        assertTrue(trigger.isFocused(), "destroying open portal restores focus to trigger");

        // Two Apps with dialogs on two threads concurrently must not race on a shared static map.
        Runnable dialogSession = () -> {
            try (TestApp other = TestApp.create(40, 12)) {
                Dialog.Root r = new Dialog.Root(other.app());
                Dialog.Trigger tr = new Dialog.Trigger(other.app(), r);
                Dialog.Portal p = new Dialog.Portal(other.app(), r);
                Dialog.Popup pop = new Dialog.Popup(other.app(), r);
                p.add(pop);
                r.add(tr);
                other.root().add(r, p);
                tr.press();
                assertTrue(r.isOpen());
                other.pressKey("escape");
                assertFalse(r.isOpen());
            }
        };
        Thread t1 = Thread.ofPlatform().start(dialogSession);
        Thread t2 = Thread.ofPlatform().start(dialogSession);
        t1.join(5000);
        t2.join(5000);
        assertFalse(t1.isAlive());
        assertFalse(t2.isAlive());
    }

    @Test
    void sliderPointerClickAtCurrentValueDoesNotEmitChangeOrCommit() {
        Slider.Root slider = new Slider.Root(app, new Slider.SliderStore(0, 10, 0, 1));
        List<Double> changes = new ArrayList<>();
        List<Double> commits = new ArrayList<>();
        slider.onValueChange((v, d) -> changes.add(v)).onValueCommit((v, d) -> commits.add(v));
        Slider.Track track = new Slider.Track(app, slider).width(11).height(1);
        slider.add(track);
        t.root().add(slider);
        t.render();
        // Clicking at x=0 (ratio 0.0 -> value 0.0, unchanged) should not fire callbacks.
        t.click(0, 0);
        assertTrue(changes.isEmpty(), changes.toString());
        assertTrue(commits.isEmpty(), commits.toString());
    }
}
