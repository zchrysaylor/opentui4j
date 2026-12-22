package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.RendererStats;
import io.github.zchrysaylor.opentui4j.input.Event;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.layout.Justify;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.PositionType;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.BoxSides;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Corner;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.ProgramResume;
import io.github.zchrysaylor.opentui4j.nativeapi.ProgramStatus;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineInfo;
import io.github.zchrysaylor.opentui4j.renderable.TextNodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import io.github.zchrysaylor.opentui4j.theme.TerminalColors;
import io.github.zchrysaylor.opentui4j.theme.TerminalPalette;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/** The app, base renderable, and text behavior that follows {@code @opentui/core}'s renderer. */
class CoreSpineParityTest {
    private static final Color WHITE = Color.hex(0xffffff);
    private static final Color RED = Color.hex(0xff0000);
    private static final Color BLUE = Color.hex(0x0000ff);

    // ---- options and theme ------------------------------------------------------------------------------------------

    @Test
    void defaultsMatchCore() {
        AppOptions options = AppOptions.defaults();
        assertSame(Theme.core(), options.theme());
        assertSame(Theme.CORE, Theme.defaultTheme());
        assertFalse(options.tabFocus());
        assertEquals(300, options.maxStatSamples());
        assertNull(options.backgroundColor());

        assertTrue(Theme.CORE.background().isTransparent());
        assertTrue(Theme.CORE.inputFocused().isTransparent());
        assertEquals(WHITE, Theme.CORE.border());
        assertEquals(Color.parse("#00AAFF"), Theme.CORE.focus());
        assertEquals(Color.parse("#334455"), Theme.CORE.selection());
        assertEquals(Color.parse("#FFFF00"), Theme.CORE.highlightForeground());

        assertSame(Theme.dark(), AppOptions.themed().theme());
        assertTrue(AppOptions.themed().tabFocus());
    }

    @Test
    void withMethodsChangeOneOption() {
        AppOptions options = AppOptions.themed().withBackgroundColor(RED).withSelectionBg(BLUE).withSelectionFg(WHITE)
                .withGatherStats(true).withMaxStatSamples(2).withTitle("t");
        assertEquals(RED, options.backgroundColor());
        assertEquals(BLUE, options.selectionBg());
        assertEquals(WHITE, options.selectionFg());
        assertTrue(options.gatherStats());
        assertEquals(2, options.maxStatSamples());
        assertEquals("t", options.title());
        assertSame(Theme.dark(), options.theme());
        assertThrows(IllegalArgumentException.class, () -> options.withMaxStatSamples(0));
    }

    @Test
    void tabMovesFocusOnlyWhenEnabled() {
        for (AppOptions options : List.of(AppOptions.defaults(), AppOptions.themed())) {
            try (TestApp test = TestApp.create(10, 2, options)) {
                test.root().add(new BoxRenderable(test.app()).focusable(true));
                test.pressKey("tab");
                assertEquals(options.tabFocus(), test.app().focused() != null);
            }
        }
    }

    // ---- terminal palette -------------------------------------------------------------------------------------------

    @Test
    void paletteQueriesAreCompleteOscPackets() {
        assertEquals("\u001b]4;0;?\u0007\u001b]4;1;?\u0007", ascii(TerminalPalette.paletteQuery(2, false)));
        assertEquals("\u001bPtmux;\u001b\u001b]4;0;?\u0007\u001b\\", ascii(TerminalPalette.paletteQuery(1, true)));
        assertEquals("\u001b]10;?\u0007\u001b]11;?\u0007\u001b]12;?\u0007", ascii(TerminalPalette.specialQuery(true)));
        assertTrue(ascii(TerminalPalette.specialQuery(false)).endsWith("\u001b]17;?\u0007\u001b]19;?\u0007"));
        // The native packet limit.
        assertTrue(TerminalPalette.paletteQuery(256, true).length <= 4096);
        assertThrows(IllegalArgumentException.class, () -> TerminalPalette.paletteQuery(257, false));
    }

    private static String ascii(byte[] bytes) {
        return new String(bytes, StandardCharsets.US_ASCII);
    }

    @Test
    void paletteRepliesFillTheirColors() {
        TerminalColors colors = TerminalPalette.parse("noise\u001b]4;1;rgb:ffff/0000/8080\u0007"
                + "\u001b]4;255;rgb:f/0/8\u001b\\\u001b]4;2;#102030\u0007\u001b]4;256;#ffffff\u0007"
                + "\u001b]10;rgb:ff/ff/ff\u0007\u001b]11;#000000\u001b\\\u001b]12;rgb:1/2/3\u0007"
                + "\u001b]13;#010101\u0007\u001b]14;#020202\u0007\u001b]15;#030303\u0007\u001b]16;#040404\u0007"
                + "\u001b]17;#050505\u0007\u001b]19;#060606\u0007\u001b]18;#070707\u0007");
        assertEquals(256, colors.palette().size());
        assertNull(colors.color(0));
        assertEquals(Color.hex(0x000000), colors.colorOrDefault(0));
        assertEquals(Color.rgb(255, 0, 128), colors.color(1));
        assertEquals(Color.hex(0x102030), colors.color(2));
        assertEquals(Color.rgb(255, 0, 136), colors.color(255));
        assertThrows(IndexOutOfBoundsException.class, () -> colors.color(256));
        assertEquals(WHITE, colors.defaultForeground());
        assertEquals(Color.hex(0x000000), colors.defaultBackground());
        assertEquals(Color.rgb(17, 34, 51), colors.cursorColor());
        assertEquals(Color.hex(0x010101), colors.mouseForeground());
        assertEquals(Color.hex(0x020202), colors.mouseBackground());
        assertEquals(Color.hex(0x030303), colors.tekForeground());
        assertEquals(Color.hex(0x040404), colors.tekBackground());
        assertEquals(Color.hex(0x050505), colors.highlightBackground());
        assertEquals(Color.hex(0x060606), colors.highlightForeground());
        assertTrue(TerminalPalette.parse("\u001b]10;?\u0007").isEmpty());
    }

    @Test
    void paletteCollectorKnowsWhenItIsComplete() {
        TerminalPalette replies = new TerminalPalette(1, true);
        assertTrue(replies.accept("\u001b]4;0;#111111\u0007\u001b]10;#222222\u0007\u001b]11;#333333\u0007"));
        assertFalse(replies.accept("\u001b]4;0;#111111\u0007"));
        assertFalse(replies.isComplete());
        assertTrue(replies.accept("\u001b]12;#444444\u0007".getBytes(StandardCharsets.US_ASCII)));
        assertTrue(replies.isComplete());
    }

    @Test
    void headlessAppsHaveNoPalette() {
        App app = App.headless(4, 1);
        try (app) {
            assertSame(TerminalColors.EMPTY, app.getPalette().join());
            app.clearPaletteCache();
        }
        CompletableFuture<TerminalColors> closed = app.getPalette();
        assertTrue(closed.isCompletedExceptionally());
    }

    // ---- key input --------------------------------------------------------------------------------------------------

    @Test
    void keyInputRunsBeforeTheFocusedRenderable() {
        try (TestApp test = TestApp.create(10, 2)) {
            List<String> log = new ArrayList<>();
            test.root().add(new BoxRenderable(test.app()).focusable(true).onKey((cx, key) -> log.add("box")).focus());
            BoxRenderable box = (BoxRenderable) test.root().children().getFirst();
            box.focus();
            test.app().onKey((cx, key) -> log.add("app"));
            test.app().onKeyCapture((cx, key) -> log.add("capture"));
            HandlerId id = test.app().keyInput().onKeyPress((cx, key) -> log.add("input"));
            test.app().keyInput().onKeyRelease((cx, key) -> log.add("release"));

            test.pressKey("a");
            assertEquals(List.of("capture", "input", "box", "app"), log);

            log.clear();
            test.sendKey(new KeyEvent(new KeyCode.Char('a'), KeyEventKind.RELEASE, Modifiers.NONE, null, false, false));
            assertEquals(List.of("capture", "release", "box", "app"), log);

            log.clear();
            assertTrue(test.app().keyInput().removeHandler(id));
            assertFalse(test.app().keyInput().removeHandler(id));
            test.pressKey("a");
            assertEquals(List.of("capture", "box", "app"), log);
        }
    }

    @Test
    void keyInputPreventsOrStops() {
        try (TestApp test = TestApp.create(10, 2)) {
            List<String> log = new ArrayList<>();
            InputRenderable input = new InputRenderable(test.app());
            test.root().add(input);
            input.onKey((cx, key) -> log.add("input")).focus();
            HandlerId prevent = test.app().keyInput().onKeyPress((cx, key) -> cx.preventDefault());
            HandlerId second = test.app().keyInput().onKeyPress((cx, key) -> log.add("second"));

            test.pressKey("x");
            test.pressKey("ctrl+c");
            assertEquals(List.of("second", "second"), log);
            assertEquals("", input.value());
            assertFalse(test.app().isQuitting());

            log.clear();
            test.app().removeHandler(prevent);
            test.app().removeHandler(second);
            test.app().keyInput().onKeyPress((cx, key) -> cx.stopPropagation());
            test.app().keyInput().onKeyPress((cx, key) -> log.add("after"));
            test.pressKey("x");
            assertEquals(List.of(), log);
            assertEquals("", input.value());
        }
    }

    @Test
    void keyInputInterceptsPastes() {
        try (TestApp test = TestApp.create(10, 2)) {
            InputRenderable input = new InputRenderable(test.app());
            test.root().add(input);
            input.focus();
            List<String> pasted = new ArrayList<>();
            HandlerId id = test.app().keyInput().onPaste((cx, text) -> {
                pasted.add(text);
                cx.preventDefault();
            });
            test.paste("one");
            assertEquals(List.of("one"), pasted);
            assertEquals("", input.value());
            test.app().removeHandler(id);
            test.paste("two");
            assertEquals("two", input.value());
        }
    }

    // ---- colors, stats, terminal reports ----------------------------------------------------------------------------

    @Test
    void backgroundColorOverridesTheTheme() {
        try (TestApp test = TestApp.create(4, 1, AppOptions.defaults().withBackgroundColor(BLUE))) {
            assertEquals(BLUE, test.render().cell(0, 0).bg());
            test.app().setBackgroundColor("#ff0000");
            assertEquals(RED, test.app().backgroundColor());
            assertEquals(RED, test.render().cell(0, 0).bg());
            test.app().setTheme(Theme.dark());
            assertEquals(RED, test.render().cell(0, 0).bg());
            test.app().setBackgroundColor((Color) null);
            assertEquals(Theme.dark().background(), test.render().cell(0, 0).bg());
        }
    }

    @Test
    void selectionColorsApplyToText() {
        try (TestApp test = TestApp.create(10, 1)) {
            assertEquals(Theme.CORE.selection(), test.app().selectionBg());
            test.app().setSelectionColors(BLUE, RED);
            test.root().add(new TextRenderable(test.app(), "hello"));
            test.render();
            test.drag(0, 0, 3, 0);
            Capture capture = test.render();
            assertEquals(BLUE, capture.cell(1, 0).bg());
            assertEquals(RED, capture.cell(1, 0).fg());
            test.app().setSelectionColors(null, null);
            assertEquals(Theme.CORE.selectionForeground(), test.app().selectionFg());
        }
    }

    @Test
    void debugOverlayDrawsInItsCorner() {
        try (TestApp test = TestApp.create(60, 20)) {
            assertFalse(test.app().isDebugOverlayEnabled());
            assertFalse(test.screenText().contains("FPS"));
            test.app().toggleDebugOverlay();
            assertTrue(test.app().isDebugOverlayEnabled());
            assertTrue(test.screenText().contains("FPS"));
            test.app().configureDebugOverlay(true, Corner.TOP_LEFT);
            test.render();
            assertTrue(test.screenText().lines().limit(4).anyMatch(line -> line.contains("FPS")));
            test.app().toggleDebugOverlay();
            assertFalse(test.app().isDebugOverlayEnabled());
            assertFalse(test.screenText().contains("FPS"));
        }
    }

    @Test
    void statsCountFramesAndGatherTimesOnRequest() {
        try (TestApp test = TestApp.create(10, 2, AppOptions.defaults().withMaxStatSamples(2))) {
            test.render();
            assertEquals(1, test.app().getStats().frameCount());
            assertEquals(List.of(), test.app().getStats().frameTimes());
            assertEquals(0, test.app().getStats().minFrameTimeMs());

            test.app().setGatherStats(true);
            for (int i = 0; i < 10; i++) {
                test.advanceTime(Duration.ofMillis(100));
                test.render();
            }
            RendererStats stats = test.app().getStats();
            assertEquals(11, stats.frameCount());
            assertEquals(11, stats.fps(), 1);
            assertEquals(2, stats.frameTimes().size());
            assertTrue(stats.minFrameTimeMs() > 0);
            assertTrue(stats.minFrameTimeMs() <= stats.averageFrameTimeMs());
            assertTrue(stats.averageFrameTimeMs() <= stats.maxFrameTimeMs());
            assertEquals(11, stats.nativeStats().frameCount());

            test.app().resetStats();
            assertEquals(0, test.app().getStats().frameCount());
            assertEquals(List.of(), test.app().getStats().frameTimes());
        }
    }

    @Test
    void terminalReportsNeedAnActiveTerminal() {
        App app = App.headless(4, 1);
        ProgramResume resume = ProgramResume.of("app", "--resume");
        try (app) {
            assertFalse(app.triggerNotification("done"));
            assertFalse(app.triggerNotification("done", "title"));
            assertFalse(app.setProgramStatus(ProgramStatus.working("busy")));
            assertFalse(app.setProgramResume(resume));
            assertFalse(app.clearProgramResume());
            app.setProgramResumeToken("0123456789abcdef0123456789abcdef");
            assertFalse(app.setProgramResume(resume));
            assertFalse(app.clearProgramResume());
        }
        assertFalse(app.setProgramResume(resume));
        assertFalse(app.triggerNotification("done"));
    }

    @Test
    void linksAreFoundWherePresented() {
        try (TestApp test = TestApp.create(20, 1)) {
            test.root().add(new TextRenderable(test.app(),
                    StyledText.of("see ", StyledText.link("https://x.test", "here"))));
            test.render();
            assertEquals(0, test.app().getLinkIdAt(0, 0));
            assertNotEquals(0, test.app().getLinkIdAt(5, 0));
            assertEquals(Optional.of("https://x.test"), test.app().getLinkAt(5, 0));
            assertEquals(Optional.empty(), test.app().getLinkAt(0, 0));
            assertEquals(Optional.empty(), test.app().getLinkAt(-1, 99));
        }
    }

    // ---- animation --------------------------------------------------------------------------------------------------

    @Test
    void animationTicksShareTheAppClock() {
        try (TestApp test = TestApp.create(4, 1)) {
            App app = test.app();
            List<String> log = new ArrayList<>();
            List<Double> deltas = new ArrayList<>();
            Runnable stopA = app.onAnimationTick(10, (cx, delta, ticks, time) -> {
                log.add("a" + Math.round(time));
                deltas.add(delta);
                assertEquals(1, ticks);
            });
            test.advanceTime(Duration.ofMillis(30));
            Runnable stopB = app.onAnimationTick(10, (cx, delta, ticks, time) -> log.add("b" + Math.round(time)));
            Runnable stopC = app.onAnimationTick(4, (cx, delta, ticks, time) -> log.add("c" + Math.round(time)));
            assertTrue(app.isLive());

            test.advanceTime(Duration.ofMillis(270));
            assertEquals(List.of("a100", "b100", "a200", "b200", "c250", "a300", "b300"), log);
            assertEquals(100, deltas.getLast(), 1e-3);

            log.clear();
            stopA.run();
            stopA.run();
            test.advanceTime(Duration.ofMillis(100));
            assertEquals(List.of("b400"), log);
            stopB.run();
            assertTrue(app.isLive());
            stopC.run();
            assertFalse(app.isLive());
            test.advanceTime(Duration.ofSeconds(1));
            assertEquals(List.of("b400"), log);
            assertThrows(IllegalArgumentException.class, () -> app.onAnimationTick(0, (cx, d, n, t) -> {}));
        }
    }

    @Test
    void animationTicksRateIsExact() {
        try (TestApp test = TestApp.create(4, 1)) {
            int[] ticks = {0, 0};
            test.app().onAnimationTick(60, (cx, delta, count, time) -> ticks[0] += count);
            test.app().onAnimationTick(7, (cx, delta, count, time) -> ticks[1] += count);
            test.advanceTime(Duration.ofSeconds(10));
            assertArrayEquals(new int[] {600, 70}, ticks);
        }
    }

    @Test
    void animationFramesRunOnceInTheNextFrame() {
        try (TestApp test = TestApp.create(4, 1)) {
            App app = test.app();
            test.render();
            List<String> log = new ArrayList<>();
            app.requestAnimationFrame(cx -> {
                log.add("first");
                cx.app().requestAnimationFrame(next -> log.add("nested"));
            });
            HandlerId cancelled = app.requestAnimationFrame(cx -> log.add("cancelled"));
            assertTrue(app.cancelAnimationFrame(cancelled));
            assertFalse(app.cancelAnimationFrame(cancelled));
            assertTrue(app.isLive());
            test.advanceTime(Duration.ofMillis(16));
            assertEquals(List.of(), log);
            test.render();
            assertEquals(List.of("first"), log);
            test.render();
            assertEquals(List.of("first", "nested"), log);
            assertFalse(app.isLive());
        }
    }

    // ---- renderable properties --------------------------------------------------------------------------------------

    @Test
    void layoutAliasesReachYoga() {
        try (TestApp test = TestApp.create(40, 20)) {
            BoxRenderable a = new BoxRenderable(test.app()).size(4, 2);
            BoxRenderable b = new BoxRenderable(test.app()).size(4, 2);
            BoxRenderable row = new BoxRenderable(test.app()).row().size(40, 10)
                    .paddingTop(1).paddingLeft(Length.cells(2)).paddingRight(3).paddingBottom(Length.cells(1))
                    .columnGap(Length.cells(5)).justifyContent(Justify.END).add(a, b);
            test.root().add(row);
            test.render();
            assertRect(24, 1, a.layout());
            assertRect(33, 1, b.layout());

            row.justifyContent(Justify.START).paddingX(0).paddingY(Length.cells(0)).padding(0)
                    .paddingLeft(0).paddingRight(0).paddingTop(0).paddingBottom(0);
            a.marginTop(3).marginLeft(Length.cells(1)).marginRight(2).marginBottom(Length.cells(1));
            b.position(PositionType.ABSOLUTE).left(7).top(8);
            test.render();
            assertRect(1, 3, a.layout());
            assertRect(7, 8, b.layout());

            BoxRenderable column = new BoxRenderable(test.app()).column().gap(Length.cells(2))
                    .add(new BoxRenderable(test.app()).height(1), new BoxRenderable(test.app()).height(1)
                            .marginX(3).marginY(Length.cells(1)));
            test.root().clearChildren().add(column);
            test.render();
            assertRect(3, 4, column.children().get(1).layout());
            column.rowGap(Length.cells(0));
            test.render();
            assertRect(3, 2, column.children().get(1).layout());
        }
    }

    private static void assertRect(int x, int y, Rect rect) {
        assertEquals(List.of(x, y), List.of(rect.x(), rect.y()));
    }

    @Test
    void paintAliasesAcceptColorNames() {
        try (TestApp test = TestApp.create(10, 4)) {
            BoxRenderable box = new BoxRenderable(test.app()).size(6, 3);
            test.root().add(box);
            box.borderStyle(BorderStyle.DOUBLE);
            assertEquals(Sides.ALL, box.paint().border());
            box.border(false);
            assertEquals(Sides.NONE, box.paint().border());
            box.border(true);
            assertEquals(BorderStyle.DOUBLE, box.paint().borderStyle());
            box.border(Sides.TOP, BorderStyle.SINGLE).borderStyle(BorderStyle.HEAVY);
            assertEquals(Sides.TOP, box.paint().border());

            box.border(true).borderColor("#ff0000").focusedBorderColor("#0000ff").backgroundColor("#ffffff");
            assertEquals(RED, box.paint().borderColor());
            assertEquals(BLUE, box.paint().focusedBorderColor());
            assertEquals(WHITE, box.paint().background());
            assertEquals(BLUE, box.bg("#0000ff").paint().background());
            assertFalse(box.shouldFill(false).paint().fill());
            box.title("T").titleColor("#0000ff");
            Capture capture = test.render();
            assertEquals("┏", capture.cell(0, 0).symbol());
            assertEquals(RED, capture.cell(0, 0).fg());
            assertThrows(IllegalArgumentException.class, () -> box.bg("no-such-color"));
        }
    }

    @Test
    void boxSidesOverrideStyleAndColor() {
        try (TestApp test = TestApp.create(10, 4)) {
            BoxRenderable box = new BoxRenderable(test.app()).size(6, 3).border().borderColor(WHITE)
                    .borderTopStyle(BorderStyle.DOUBLE).borderTopColor(RED)
                    .borderBottomStyle(BorderStyle.HEAVY).borderBottomColor("#0000ff")
                    .borderLeftStyle(BorderStyle.HEAVY).borderLeftColor("#00ff00")
                    .borderRightStyle(BorderStyle.DOUBLE).borderRightColor("#ff00ff");
            test.root().add(box);
            Capture capture = test.render();
            assertEquals("═", capture.cell(2, 0).symbol());
            assertEquals(RED, capture.cell(2, 0).fg());
            assertEquals("━", capture.cell(2, 2).symbol());
            assertEquals(BLUE, capture.cell(2, 2).fg());
            assertEquals("┃", capture.cell(0, 1).symbol());
            assertEquals(Color.hex(0x00ff00), capture.cell(0, 1).fg());
            assertEquals("║", capture.cell(5, 1).symbol());
            assertEquals(Color.hex(0xff00ff), capture.cell(5, 1).fg());

            box.boxSides(BoxSides.NONE);
            assertEquals("─", test.render().cell(2, 0).symbol());
            box.borderTopStyle(BorderStyle.HEAVY).borderTopStyle(null).borderTopColor((Color) null);
            assertTrue(box.boxSides().isEmpty());
        }
    }

    // ---- paint and frame hooks --------------------------------------------------------------------------------------

    @Test
    void paintPhasesRunInOrder() {
        try (TestApp test = TestApp.create(10, 1)) {
            List<String> log = new ArrayList<>();
            CustomRenderable custom = new CustomRenderable(test.app(), painter -> {
                log.add("self");
                painter.drawText("SS", 1, 0, WHITE);
            }).size(4, 1);
            custom.renderBefore(painter -> {
                log.add("before");
                painter.drawText("BBBB+clipped", 0, 0, WHITE);
            }).renderAfter(painter -> {
                log.add("after");
                painter.drawText("A", 2, 0, WHITE);
            });
            test.root().add(custom);
            assertEquals("BSAB", test.row(0).stripTrailing());
            assertEquals(List.of("before", "self", "after"), log);

            log.clear();
            custom.renderBefore(null).renderAfter(null);
            assertEquals(Hooks.RENDER_SELF, custom.hooks());
            assertEquals(" SS", test.row(0).stripTrailing());
            assertEquals(List.of("self"), log);
        }
    }

    @Test
    void paintHooksSurroundNativeContent() {
        try (TestApp test = TestApp.create(10, 1)) {
            TextRenderable text = new TextRenderable(test.app(), "text").width(6);
            text.renderBefore(painter -> painter.drawText("bbbbbb", 0, 0, WHITE));
            text.renderAfter(painter -> painter.drawText("a", 0, 0, WHITE));
            test.root().add(text);
            assertEquals("aextbb", test.row(0).stripTrailing());
        }
    }

    @Test
    void aPaintHookMayDestroyItsRenderable() {
        try (TestApp test = TestApp.create(10, 1)) {
            List<String> log = new ArrayList<>();
            CustomRenderable custom = new CustomRenderable(test.app(), painter -> log.add("self")).size(4, 1);
            custom.renderBefore(painter -> custom.destroy());
            test.root().add(custom);
            test.render();
            assertEquals(List.of(), log);
        }
    }

    @Test
    void updateAndSizeCallbacksRunDuringFrames() {
        try (TestApp test = TestApp.create(10, 4)) {
            List<Double> deltas = new ArrayList<>();
            int[] sizes = {0};
            BoxRenderable box = new BoxRenderable(test.app()).size(4, 1)
                    .onUpdate((cx, delta) -> deltas.add(delta)).onSizeChange(cx -> sizes[0]++);
            test.root().add(box);
            test.render();
            test.advanceTime(Duration.ofMillis(20));
            test.render();
            assertEquals(List.of(0.0, 20.0), deltas);
            assertEquals(1, sizes[0]);
            box.width(5).onUpdate(null);
            test.render();
            assertEquals(2, deltas.size());
            assertEquals(2, sizes[0]);
            assertEquals(Hooks.RESIZE, box.hooks());
        }
    }

    @Test
    void bufferedRenderablesKeepTheirCells() {
        try (TestApp test = TestApp.create(12, 2)) {
            TextRenderable text = new TextRenderable(test.app(), "abcdef").size(6, 1);
            CustomRenderable custom = new CustomRenderable(test.app(), p -> p.drawText("p", 0, 0, WHITE)).size(6, 1);
            test.root().add(text, custom);
            for (var renderable : List.of(text, custom)) {
                renderable.buffered(true);
                assertTrue(renderable.isBuffered());
            }
            test.render();
            assertEquals(6, text.frameBuffer().width());
            text.frameBuffer().drawText("X", 2, 0, WHITE, null, Attributes.NONE);
            custom.frameBuffer().drawText("YZ", 0, 0, WHITE, null, Attributes.NONE);
            for (int i = 0; i < 2; i++) {
                assertTrue(test.row(0).startsWith("abXdef"), test.row(0));
                assertEquals("pZ", test.row(1).stripTrailing());
            }
            text.width(8);
            test.render();
            assertEquals(8, text.frameBuffer().width());
            text.buffered(false);
            custom.buffered(false);
            assertNull(text.frameBuffer());
            assertTrue(text.hooks().isEmpty());
            assertEquals("abcdef", test.row(0).stripTrailing());
            assertEquals("p", test.row(1).stripTrailing());
            text.buffered(true).destroy();
            assertFalse(text.isBuffered());
            assertThrows(UnsupportedOperationException.class, () -> test.root().buffered(true));
        }
    }

    // ---- live and animated renderables ------------------------------------------------------------------------------

    @Test
    void liveRenderablesHoldTheAppLiveWhileShown() {
        try (TestApp test = TestApp.create(10, 4)) {
            App app = test.app();
            BoxRenderable live = new BoxRenderable(app).live(true);
            BoxRenderable parent = new BoxRenderable(app).add(live);
            assertTrue(live.isLive());
            assertFalse(app.isLive());
            test.root().add(parent);
            assertTrue(app.isLive());

            parent.visible(false);
            assertFalse(app.isLive());
            live.visible(false);
            parent.visible(true);
            assertFalse(app.isLive());
            live.visible(true);
            assertTrue(app.isLive());

            BoxRenderable other = new BoxRenderable(app);
            test.root().add(other);
            other.add(live);
            assertTrue(app.isLive());
            other.detach();
            assertFalse(app.isLive());
            test.root().add(other);
            BoxRenderable second = new BoxRenderable(app).live(true);
            other.add(second);
            live.live(false);
            assertTrue(app.isLive());
            live.live(true);
            second.destroy();
            assertTrue(app.isLive());
            other.destroyRecursively();
            assertTrue(live.isDestroyed());
            assertFalse(app.isLive());
        }
    }

    @Test
    void animatedRenderablesTickWhileShown() {
        try (TestApp test = TestApp.create(10, 4)) {
            int[] ticks = {0};
            BoxRenderable box = new BoxRenderable(test.app()).animationFps(10)
                    .onAnimationTick((cx, delta, count, time) -> ticks[0] += count);
            test.advanceTime(Duration.ofSeconds(1));
            assertEquals(0, ticks[0]);
            test.root().add(box);
            test.advanceTime(Duration.ofSeconds(1));
            assertEquals(10, ticks[0]);
            box.visible(false);
            test.advanceTime(Duration.ofSeconds(1));
            assertEquals(10, ticks[0]);
            box.visible(true).animationFps(20);
            test.advanceTime(Duration.ofSeconds(1));
            assertEquals(30, ticks[0]);
            box.destroy();
            assertFalse(test.app().isLive());
        }
    }

    // ---- filters ----------------------------------------------------------------------------------------------------

    @Test
    void filtersReadAndWriteCells() {
        try (TestApp test = TestApp.create(6, 2)) {
            test.root().add(new TextRenderable(test.app(), "abc").fg("#ff0000"));
            List<Object> seen = new ArrayList<>();
            test.app().addFilter((surface, elapsed) -> {
                seen.addAll(List.of(surface.width(), surface.height(), surface.codePoint(0, 0), surface.fg(0, 0),
                        surface.attributes(0, 0)));
                surface.setCodePoint(0, 0, 'Z');
                surface.setFg(0, 0, BLUE);
                surface.setBg(0, 0, WHITE);
                surface.setAttributes(0, 0, Attributes.BOLD);
                assertEquals(WHITE, surface.bg(0, 0));
                surface.colorMatrixWeighted(ColorMatrix.INVERT, (x, y) -> x == 1 ? 1 : 0);
            });
            Capture capture = test.render();
            assertEquals(List.of(6, 2, (int) 'a', RED, Attributes.NONE), seen);
            assertEquals("Zbc", capture.row(0).stripTrailing());
            assertEquals(BLUE, capture.cell(0, 0).fg());
            assertEquals(WHITE, capture.cell(0, 0).bg());
            assertEquals(Attributes.BOLD, capture.cell(0, 0).attributes());
            assertEquals(Color.hex(0x00ffff), capture.cell(1, 0).fg());
            assertEquals(RED, capture.cell(2, 0).fg());
        }
    }

    @Test
    void aFailingFilterLeavesTheAppUsable() {
        try (TestApp test = TestApp.create(6, 1)) {
            HandlerId unused = test.app().keyInput().onKeyPress((cx, key) -> {});
            assertTrue(test.app().removeHandler(unused));
            io.github.zchrysaylor.opentui4j.post.Filter failing = (surface, elapsed) -> surface.codePoint(6, 0);
            test.app().addFilter(failing);
            assertThrows(IndexOutOfBoundsException.class, test::render);
            test.app().removeFilter(failing);
            test.root().add(new TextRenderable(test.app(), "ok"));
            assertEquals("ok", test.row(0).stripTrailing());
        }
    }

    // ---- text -------------------------------------------------------------------------------------------------------

    @Test
    void textTakesStyledTextAndColorNames() {
        try (TestApp test = TestApp.create(12, 2)) {
            TextRenderable text = new TextRenderable(test.app(), StyledText.of("a", StyledText.fg("#ff0000", "b")))
                    .fg("#0000ff").textBg("#ffffff").inverse().blink().strikethrough().hidden();
            assertEquals(Attributes.of(Attributes.INVERSE, Attributes.BLINK, Attributes.STRIKETHROUGH,
                    Attributes.HIDDEN), text.textOptions().attributes());
            text.attributes(Attributes.NONE);
            test.root().add(text);
            Capture capture = test.render();
            assertEquals(BLUE, capture.cell(0, 0).fg());
            assertEquals(RED, capture.cell(1, 0).fg());
            assertEquals(WHITE, capture.cell(0, 0).bg());

            text.content(StyledText.of("x\ty")).tabIndicator("→").tabIndicatorColor("#ff0000");
            assertEquals("x\ty", text.content());
            capture = test.render();
            assertEquals("→", capture.cell(1, 0).symbol());
            assertEquals(RED, capture.cell(1, 0).fg());
            text.tabIndicator(0).tabIndicatorColor((Color) null);
            assertEquals(" ", test.render().cell(1, 0).symbol());
        }
    }

    @Test
    void textNodesInheritStyleAndFlushBeforeLayout() {
        try (TestApp test = TestApp.create(20, 2)) {
            TextRenderable text = new TextRenderable(test.app(), "Hi ").bold();
            TextRenderable next = new TextRenderable(test.app(), "|");
            test.root().add(new BoxRenderable(test.app()).row().add(text, next));
            test.render();
            TextNodeRenderable inner = new TextNodeRenderable("in").fg("#0000ff");
            TextNodeRenderable outer = new TextNodeRenderable("out").fg("#ff0000").underline().add(inner);
            text.add(outer).add("!");
            assertTrue(test.app().needsRender());
            Capture capture = test.render();
            assertEquals("Hi outin!|", capture.row(0).stripTrailing());
            assertFalse(text.textNode().isDirty());
            assertEquals(WHITE, capture.cell(0, 0).fg());
            assertEquals(RED, capture.cell(3, 0).fg());
            assertEquals(BLUE, capture.cell(6, 0).fg());
            assertEquals(Attributes.of(Attributes.BOLD, Attributes.UNDERLINE), capture.cell(6, 0).attributes());

            inner.clear().add("IN");
            assertEquals("Hi outIN!|", test.row(0).stripTrailing());
            text.insertBefore(Span.plain("<"), outer).insertBefore("^", outer).remove(outer);
            assertEquals("Hi <^!", text.content());
            assertEquals("Hi <^!|", test.row(0).stripTrailing());

            text.attributes(Attributes.NONE);
            assertEquals(Attributes.NONE, test.render().cell(0, 0).attributes());

            text.content("new").add(StyledText.of(" more"));
            assertEquals("new more|", test.row(0).stripTrailing());
            text.clear();
            // Empty text still measures one column.
            assertEquals(" |", test.row(0).stripTrailing());
            assertEquals(List.of(), text.textNode().children());

            text.add("late").destroy();
            outer.add("x");
            assertEquals("|", test.row(0).stripTrailing());
        }
    }

    @Test
    void textReportsItsLines() {
        try (TestApp test = TestApp.create(20, 6)) {
            TextRenderable text = new TextRenderable(test.app(), "one two three\nfour").width(8);
            int[] changes = {0};
            HandlerId id = text.addLineInfoChangeListener(() -> changes[0]++);
            test.root().add(text);
            test.render();
            assertTrue(changes[0] > 0);
            assertEquals(2, text.lineCount());
            assertEquals(3, text.virtualLineCount());
            assertEquals(0, text.scrollY());
            LineInfo info = text.lineInfo();
            assertArrayEquals(new int[] {0, 0, 1}, info.lineSources());
            assertArrayEquals(new int[] {0, 1, 0}, info.lineWraps());
            assertArrayEquals(new int[] {1}, text.getLineSources(2, 5));
            assertArrayEquals(new int[] {}, text.getLineSources(9, 5));
            assertEquals(3, info.visualLineCount());

            int before = changes[0];
            text.wrap(WrapMode.NONE);
            text.add("\nfive");
            assertEquals(3, text.lineCount());
            assertEquals(3, text.virtualLineCount());
            assertEquals(13, text.lineInfo().lineWidthColsMax());
            assertTrue(changes[0] >= before + 2);

            assertTrue(text.removeLineInfoChangeListener(id));
            assertFalse(text.removeLineInfoChangeListener(id));
            before = changes[0];
            text.content("x");
            assertEquals(before, changes[0]);
        }
    }

    @Test
    void lifecyclePassesRunBeforeLayout() {
        try (TestApp test = TestApp.create(10, 2)) {
            int[] passes = {0};
            BoxRenderable box = new BoxRenderable(test.app()) {
                @Override
                protected void handleLifecyclePass(io.github.zchrysaylor.opentui4j.app.Cx cx) {
                    passes[0]++;
                    width(passes[0]);
                }
            };
            test.root().add(box);
            test.app().registerLifecyclePass(box);
            test.render();
            test.render();
            assertEquals(2, passes[0]);
            assertEquals(2, box.width());
            test.app().unregisterLifecyclePass(box);
            test.render();
            assertEquals(2, passes[0]);
            test.app().dispatch(new Event.Focus(true));
        }
    }

    @Test
    void textRenderableResetsDirtyTreeBeforeLineInfoListenersAndGuardsSurfaceBuffering() {
        try (TestApp test = TestApp.create(20, 4)) {
            TextRenderable text = new TextRenderable(test.app(), "initial");
            text.add(" more");
            assertTrue(text.textNode().isDirty());
            String[] seenInListener = new String[1];
            text.addLineInfoChangeListener(() -> seenInListener[0] = text.content());
            text.text("replaced");
            assertEquals("replaced", seenInListener[0]);
            assertEquals("replaced", text.content());

            io.github.zchrysaylor.opentui4j.renderable.FrameBufferRenderable fb =
                    new io.github.zchrysaylor.opentui4j.renderable.FrameBufferRenderable(test.app(), 4, 2);
            assertThrows(UnsupportedOperationException.class, () -> fb.buffered(true));

            // Removing a filter inside apply() does not throw ConcurrentModificationException.
            io.github.zchrysaylor.opentui4j.post.Filter[] self = new io.github.zchrysaylor.opentui4j.post.Filter[1];
            self[0] = (surface, elapsed) -> test.app().removeFilter(self[0]);
            test.app().addFilter(self[0]);
            test.render();
            assertTrue(test.app().filters().isEmpty());
            test.app().addFilter((surface, elapsed) -> {});
            test.app().clearFilters();
            assertTrue(test.app().filters().isEmpty());
        }
    }
}
