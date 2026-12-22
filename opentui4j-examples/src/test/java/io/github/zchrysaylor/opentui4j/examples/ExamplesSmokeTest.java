package io.github.zchrysaylor.opentui4j.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeModeSetting;
import io.github.zchrysaylor.opentui4j.parts.theme.ThemeStore;
import io.github.zchrysaylor.opentui4j.parts.theme.Themes;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.TabSelectRenderable;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Mounts each example headlessly, exactly as its {@code main} does, and drives it with synthetic input. */
class ExamplesSmokeTest {
    private static final int WIDTH = 100;
    private static final int HEIGHT = 32;
    /** The options the Hello and Showcase examples' {@code main} passes: the dark theme and Tab focus. */
    private static final AppOptions THEMED = AppOptions.themed();
    /** The options the TuiParts example's {@code main} passes: Core defaults with Tab focus. */
    private static final AppOptions PARTS = AppOptions.defaults().withTabFocus(true);

    /** The cell where {@code needle} first appears on screen; fails if it does not. */
    private static int[] locate(TestApp t, String needle) {
        List<String> rows = t.screenText().lines().toList();
        for (int y = 0; y < rows.size(); y++) {
            int x = rows.get(y).indexOf(needle);
            if (x >= 0) {
                return new int[] {x, y};
            }
        }
        return fail("not on screen: " + needle + "\n" + t.screenText());
    }

    /** Clicks the first cell of {@code needle}'s first appearance on screen. */
    private static void clickText(TestApp t, String needle) {
        int[] at = locate(t, needle);
        t.click(at[0], at[1]);
    }

    private static void assertOnScreen(TestApp t, String... needles) {
        String screen = t.screenText();
        for (String needle : needles) {
            assertTrue(screen.contains(needle), () -> "expected \"" + needle + "\" on screen:\n" + screen);
        }
    }

    private static <R extends Renderable<?>> R find(App app, Class<R> type) {
        return find(app, renderable -> type.isInstance(renderable), type);
    }

    private static Renderable<?> findById(App app, String id) {
        return find(app, renderable -> id.equals(renderable.id()), Renderable.class);
    }

    private static <R> R find(App app, Predicate<Renderable<?>> match, Class<R> type) {
        Deque<Renderable<?>> pending = new ArrayDeque<>(List.of(app.root()));
        while (!pending.isEmpty()) {
            Renderable<?> renderable = pending.removeFirst();
            if (match.test(renderable)) {
                return type.cast(renderable);
            }
            pending.addAll(renderable.children());
        }
        return fail("no matching renderable");
    }

    // ---- Hello ------------------------------------------------------------------------------------------------------

    @Test
    void helloRendersCountsAndQuits() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, THEMED)) {
            HelloExample.build(t.app());
            assertOnScreen(t, "opentui4j", "Hello, terminal from Java 27!", "Pressed 0 times", "Waiting for input");

            // Keyboard: Tab focuses the only focusable widget, Enter presses it.
            t.pressKey("tab");
            t.pressKey("enter");
            assertOnScreen(t, "Pressed 1 time ", "Last key: return");
            t.pressKey("space");
            assertOnScreen(t, "Pressed 2 times");

            // Mouse: clicking the button presses it and the status line reports it.
            int[] at = locate(t, "Pressed 2 times");
            t.click(at[0] + 2, at[1]);
            assertOnScreen(t, "Pressed 3 times", "Last mouse: up at " + (at[0] + 2) + "," + at[1]);

            assertFalse(t.app().isQuitting());
            t.pressKey("q");
            assertTrue(t.app().isQuitting(), "q quits");
        }
    }

    @Test
    void helloQuitsOnCtrlC() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, THEMED)) {
            HelloExample.build(t.app());
            t.render();
            t.pressKey("ctrl+c");
            assertTrue(t.app().isQuitting());
        }
    }

    // ---- Showcase ---------------------------------------------------------------------------------------------------

    @Test
    void showcaseRendersEveryTab() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, THEMED)) {
            ShowcaseExample.build(t.app());
            TabSelectRenderable tabs = find(t.app(), TabSelectRenderable.class);
            assertTrue(tabs.isFocused(), "the tab bar starts focused");
            assertOnScreen(t, "opentui4j", "Form", "Data", "Code & Diff", "Markdown",
                    "Tab: focus", "Left/Right: switch tabs", "q: quit");

            // Form
            assertEquals(0, tabs.selectedIndex());
            assertOnScreen(t, "Name", "Notes", "Volume: 50", "Priority", "Low", "Critical",
                    "Summary: anonymous · volume 50 · priority Low");

            // Data
            t.pressKey("right");
            assertEquals(1, tabs.selectedIndex());
            assertOnScreen(t, "Renderables", "Renderable", "Kind", "Lines", "Status", "TabSelect", "TextTable",
                    "Markdown", "Log", "Loaded 10 renderables", "Switched to tab Data", "╭", "┼");

            // Code & Diff
            t.pressKey("right");
            assertEquals(2, tabs.selectedIndex());
            assertOnScreen(t, "Main.java", "public final class Main", "Point.java", "Math.addExact");
            assertOnScreen(t, "  1 package demo;", "▶  9 ", " 12 }");

            // Markdown
            t.pressKey("right");
            assertEquals(3, tabs.selectedIndex());
            String markdown = t.screenText();
            assertOnScreen(t, "opentui4j", "Features", "Flexbox layout through Yoga", "app.run();", "Focusable");
            assertFalse(markdown.contains("**Markdown**"), "inline markup is concealed");

            // Wraps around and back.
            t.pressKey("right");
            assertEquals(0, tabs.selectedIndex());
            t.pressKey("left");
            assertEquals(3, tabs.selectedIndex());

            t.pressKey("q");
            assertTrue(t.app().isQuitting());
        }
    }

    @Test
    void showcaseFormUpdatesSummary() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, THEMED)) {
            ShowcaseExample.build(t.app());
            t.pressKey("tab"); // tab bar -> name input
            t.type("Ada q");
            assertFalse(t.app().isQuitting(), "q types into the focused input");
            assertOnScreen(t, "Summary: Ada q · volume 50");
        }
    }

    // ---- TuiParts ---------------------------------------------------------------------------------------------------

    @Test
    void tuiPartsRendersSwitchesThemesAndRunsTheDialog() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, PARTS)) {
            ThemeStore theme = Themes.createDefaultStore();
            TuiPartsExample.build(t.app(), theme);
            assertOnScreen(t, "tuiparts.sh", "theme: terminal", "dark", "Light mode",
                    "Controls", "Inputs", "Disclosure",
                    "Primary", "Secondary", "Outline", "Destructive",
                    "Accept terms", "Notifications", "Email", "Medium", "Underline", "Open dialog");

            // `t` cycles through every preset, then wraps.
            for (String name : TuiPartsExample.THEMES.subList(1, TuiPartsExample.THEMES.size())) {
                t.pressKey("t");
                assertEquals(name, theme.activeName());
                assertOnScreen(t, "theme: " + name);
            }
            t.pressKey("t");
            assertEquals(Themes.TERMINAL, theme.activeName());

            // Dialog: open from its trigger, trap focus inside, Escape dismisses and restores focus.
            Renderable<?> trigger = findById(t.app(), TuiPartsExample.DIALOG_TRIGGER_ID);
            trigger.focus();
            t.pressKey("enter");
            assertOnScreen(t, TuiPartsExample.DIALOG_TITLE, "Escape dismisses", "Don't ask again", "Deploy", "Cancel");
            Renderable<?> popup = findById(t.app(), TuiPartsExample.DIALOG_POPUP_ID);
            for (int i = 0; i < 4; i++) {
                assertNotNull(t.app().focused());
                assertTrue(t.app().focused().isWithin(popup), "focus stays inside the dialog");
                t.pressKey("tab");
            }
            t.pressKey("escape");
            assertFalse(t.screenText().contains(TuiPartsExample.DIALOG_TITLE));
            assertOnScreen(t, "Dialog closed (ESCAPE)");
            assertTrue(trigger.isFocused(), "focus returns to the trigger");

            assertFalse(t.app().isQuitting());
            t.pressKey("q");
            assertTrue(t.app().isQuitting());
        }
    }

    @Test
    void tuiPartsLightSwitchAndTabs() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, PARTS)) {
            ThemeStore theme = Themes.createDefaultStore();
            TuiPartsExample.build(t.app(), theme);
            clickText(t, "Light mode");
            assertEquals(ThemeModeSetting.LIGHT, theme.resolvedMode());
            assertOnScreen(t, "light", "Mode: light");

            clickText(t, "Inputs");
            assertOnScreen(t, "Volume: 40", "Replicas", "Project name");
            assertFalse(t.screenText().contains("Accept terms"));

            clickText(t, "Disclosure");
            assertOnScreen(t, "What is a collapsible?", "Primitives", "Recipes", "Themes",
                    "Recipes style primitives");
        }
    }

    @Test
    void tuiPartsDefaultBuildRenders() {
        try (TestApp t = TestApp.create(WIDTH, HEIGHT, PARTS)) {
            TuiPartsExample.build(t.app());
            assertOnScreen(t, "tuiparts.sh", "theme: terminal");
        }
    }
}
