package io.github.zchrysaylor.opentui4j;

import static io.github.zchrysaylor.opentui4j.style.StyledText.bgBlue;
import static io.github.zchrysaylor.opentui4j.style.StyledText.bold;
import static io.github.zchrysaylor.opentui4j.style.StyledText.brightRed;
import static io.github.zchrysaylor.opentui4j.style.StyledText.cyan;
import static io.github.zchrysaylor.opentui4j.style.StyledText.fg;
import static io.github.zchrysaylor.opentui4j.style.StyledText.link;
import static io.github.zchrysaylor.opentui4j.style.StyledText.red;
import static io.github.zchrysaylor.opentui4j.style.StyledText.reverse;
import static io.github.zchrysaylor.opentui4j.style.StyledText.t;
import static io.github.zchrysaylor.opentui4j.style.StyledText.underline;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.input.KeyAliasMap;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.KeyEventKind;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.nativeapi.EditBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.EditCommand;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.plugin.CorePluginRegistry;
import io.github.zchrysaylor.opentui4j.plugin.Plugin;
import io.github.zchrysaylor.opentui4j.plugin.PluginErrorEvent;
import io.github.zchrysaylor.opentui4j.plugin.PluginErrorPhase;
import io.github.zchrysaylor.opentui4j.plugin.SlotMode;
import io.github.zchrysaylor.opentui4j.plugin.SlotRenderable;
import io.github.zchrysaylor.opentui4j.plugin.SlotRenderer;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.ExtmarksController;
import io.github.zchrysaylor.opentui4j.renderable.ExtmarksController.Extmark;
import io.github.zchrysaylor.opentui4j.renderable.ExtmarksController.Options;
import io.github.zchrysaylor.opentui4j.renderable.LineInfo;
import io.github.zchrysaylor.opentui4j.renderable.LineInfoProvider;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.renderable.ScrollAcceleration;
import io.github.zchrysaylor.opentui4j.renderable.TextNodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.LinkDetector;
import io.github.zchrysaylor.opentui4j.style.LinkDetector.DetectedLink;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtEditHighlight;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class CoreBuildingBlocksTest {

    // ---- StyledText -------------------------------------------------------------------------------------------------

    @Test
    void styledTextJoinsStringsSpansAndObjects() {
        StyledText text = StyledText.of("Hello ", bold(fg("#0ff", "world")), " ",
                link("https://opentui.com", underline(cyan("docs"))), 42);
        assertEquals("Hello world docs42", text.plainText());
        assertEquals(List.of(
                Span.plain("Hello "),
                Span.of("world", Color.rgb(0, 255, 255)).bold(),
                Span.plain(" "),
                Span.of("docs", Color.CYAN).underline().link("https://opentui.com"),
                Span.plain("42")), text.chunks());
        assertEquals(text, t(text));
        assertEquals("null", StyledText.of((Object) null).plainText());
    }

    @Test
    void styledTextHelpersPatchTheInnerStyle() {
        Span span = red(bgBlue(reverse(brightRed("x"))));
        assertEquals(new Style(Color.RED, Color.BLUE, Attributes.INVERSE, null), span.style());
        assertThrows(IllegalArgumentException.class, () -> fg("no-such-color", "x"));
    }

    @Test
    void styledTextIsImmutableAndConcatenates() {
        List<Span> spans = new ArrayList<>(List.of(Span.plain("a")));
        StyledText text = new StyledText(spans);
        spans.clear();
        assertEquals("a", text.plainText());
        assertThrows(UnsupportedOperationException.class, () -> text.chunks().clear());
        assertEquals("ab", text.concat(StyledText.of("b")).plainText());
        assertSame(text, text.concat(StyledText.empty()));
        assertTrue(StyledText.of("", "").isEmpty());
        assertTrue(StyledText.of(bold("")).isEmpty());
        assertFalse(text.isEmpty());
    }

    // ---- LinkDetector -----------------------------------------------------------------------------------------------

    private static List<String> urls(String text) {
        return LinkDetector.detectLinks(text).stream().map(DetectedLink::url).toList();
    }

    @Test
    void linkDetectorFindsBareUrlsWithoutTrailingPunctuation() {
        assertEquals(List.of("HtTpS://one.test/path", "http://two.test/a_(b)"),
                urls("ftp://ignored.test mailto:user@test See HtTpS://one.test/path, then (http://two.test/a_(b))."));
        assertEquals(List.of("https://example.test/it's-valid", "https://example.test/quoted"),
                urls("Visit https://example.test/it's-valid or 'https://example.test/quoted'."));
        assertEquals(List.of("https://auto.test", "https://bare.test"), urls("<https://auto.test> https://bare.test"));
        assertEquals(List.of(), urls("nothing here"));
        assertEquals(new DetectedLink(4, 18, "https://a.test", "https://a.test"),
                LinkDetector.detectLinks("see https://a.test!").getFirst());
    }

    @Test
    void linkifyLinksUrlsAcrossSpansAndKeepsOtherLinks() {
        assertEquals(StyledText.of("see ", link("https://a.test", "https://a.test"), "."),
                LinkDetector.linkify("see https://a.test."));

        StyledText split = LinkDetector.linkify(StyledText.of(red("x https://a."), bold("test/p y"),
                link("custom:1", "https://b.test")));
        assertEquals(StyledText.of(
                red("x "),
                link("https://a.test/p", red("https://a.")),
                link("https://a.test/p", bold("test/p")),
                bold(" y"),
                link("custom:1", "https://b.test")), split);

        StyledText plain = StyledText.of("no links");
        assertSame(plain, LinkDetector.linkify(plain));
        assertEquals("https://a.test/a*b", LinkDetector.normalizeMarkdownLinkTarget("https://a.test/a\\*b"));
    }

    // ---- LineInfo ---------------------------------------------------------------------------------------------------

    @Test
    void lineInfoCopiesItsArraysAndComparesByValue() {
        int[] sources = {0, 0, 1};
        LineInfo info = new LineInfo(new int[] {0, 5, 8}, new int[] {5, 3, 2}, 5, sources, new int[] {0, 1, 0});
        sources[0] = 9;
        info.lineSources()[1] = 9;
        assertArrayEquals(new int[] {0, 0, 1}, info.lineSources());
        assertEquals(3, info.visualLineCount());
        assertEquals(info, new LineInfo(new int[] {0, 5, 8}, new int[] {5, 3, 2}, 5, new int[] {0, 0, 1},
                new int[] {0, 1, 0}));
        assertNotEquals(info, LineInfo.EMPTY);
        assertEquals(0, LineInfo.EMPTY.visualLineCount());

        LineInfoProvider provider = new LineInfoProvider() {
            @Override
            public LineInfo lineInfo() {
                return info;
            }

            @Override
            public int lineCount() {
                return 2;
            }

            @Override
            public int virtualLineCount() {
                return 3;
            }

            @Override
            public int scrollY() {
                return 0;
            }
        };
        assertArrayEquals(new int[] {0, 1}, provider.getLineSources(1, 10));
        assertArrayEquals(new int[] {0}, provider.getLineSources(0, 1));
        assertArrayEquals(new int[0], provider.getLineSources(7, Integer.MAX_VALUE));
        assertFalse(provider.removeLineInfoChangeListener(provider.addLineInfoChangeListener(() -> {})));
    }

    // ---- TextNodeRenderable -----------------------------------------------------------------------------------------

    @Test
    void textNodesInheritColorsAndLinksAndAddAttributes() {
        TextNodeRenderable root = new TextNodeRenderable("a").fg("red").bg(Color.BLACK).bold().link("https://p.test");
        root.add(new TextNodeRenderable("b").fg(Color.GREEN).italic());
        root.add(Span.plain("c").link("https://c.test"));
        root.add(StyledText.of("d", bold("e")));

        Style inherited = Style.empty().underline().fg(Color.BLUE);
        Style own = new Style(Color.RED, Color.BLACK, Attributes.BOLD.or(Attributes.UNDERLINE), "https://p.test");
        assertEquals(List.of(
                new Span("a", own),
                new Span("b", own.fg(Color.GREEN).italic()),
                new Span("c", own.link("https://c.test")),
                new Span("d", own),
                new Span("e", own)), root.toSpans(inherited));
        assertEquals("abcde", root.toStyledText(null).plainText());

        root.fg((String) null);
        assertEquals(Color.BLUE, root.toSpans(inherited).getFirst().style().fg());
    }

    @Test
    void textNodeChildrenCanBeInsertedMovedReplacedAndRemoved() {
        TextNodeRenderable a = new TextNodeRenderable("a").id("a");
        TextNodeRenderable b = new TextNodeRenderable("b").id("b");
        TextNodeRenderable root = TextNodeRenderable.fromNodes(a, b);
        root.insertBefore("-", b).insert(0, Span.plain("<")).insertBefore(StyledText.of("1", "2"), a);
        assertEquals("<12a-b", root.toStyledText().plainText());
        assertSame(b, root.getRenderable("b"));

        root.insertBefore(b, a);
        assertEquals("<12ba-", root.toStyledText().plainText());
        root.add(b);
        assertEquals("<12a-b", root.toStyledText().plainText());

        TextNodeRenderable other = new TextNodeRenderable().add(a);
        assertSame(other, a.parent());
        assertEquals("<12-b", root.toStyledText().plainText());

        root.replace(0, b);
        assertEquals("b12-", root.toStyledText().plainText());
        root.replace(0, "x");
        assertNull(b.parent());
        root.replace(0, StyledText.of("y", "z"));
        assertEquals("yz12-", root.toStyledText().plainText());

        assertThrows(IllegalArgumentException.class, () -> a.add(other));
        assertThrows(IllegalArgumentException.class, () -> a.add(a));
        assertThrows(IllegalArgumentException.class, () -> root.insertBefore("x", a));
        assertThrows(UnsupportedOperationException.class, () -> root.children().clear());
        other.remove(a).remove(a);
        assertNull(a.parent());
        assertTrue(root.clear().toSpans().isEmpty());
    }

    @Test
    void textNodeChangesMarkAncestorsDirty() {
        TextNodeRenderable leaf = new TextNodeRenderable("x");
        TextNodeRenderable sibling = new TextNodeRenderable("y");
        TextNodeRenderable root = TextNodeRenderable.fromNodes(TextNodeRenderable.fromNodes(leaf), sibling);
        int[] calls = {0};
        root.onDirty(() -> calls[0]++);
        root.clearDirty();
        assertFalse(root.isDirty() || leaf.isDirty() || sibling.isDirty());

        long revision = root.dirtyRevision();
        leaf.bold();
        assertTrue(root.isDirty() && leaf.isDirty() && leaf.parent().isDirty());
        assertFalse(sibling.isDirty());
        assertEquals(1, calls[0]);
        assertEquals(revision + 1, root.dirtyRevision());

        root.toSpans();
        assertTrue(root.isDirty());
        root.clearDirty();
        assertFalse(root.isDirty() || leaf.isDirty());

        root.remove(sibling);
        assertEquals(2, calls[0]);
        sibling.italic();
        assertEquals(2, calls[0]);
    }

    // ---- ScrollAcceleration -----------------------------------------------------------------------------------------

    @Test
    void linearScrollingNeverAccelerates() {
        ScrollAcceleration linear = ScrollAcceleration.linear();
        for (long now = 0; now < 50; now += 10) {
            assertEquals(1.0, linear.tick(now));
        }
    }

    @Test
    void macOSScrollingAcceleratesInStreaks() {
        ScrollAcceleration accel = ScrollAcceleration.macOS();
        assertEquals(1.0, accel.tick(0));
        assertEquals(1 + 0.8 * (Math.exp(1.0 / 3) - 1), accel.tick(100), 1e-9);
        // The average of 100 and 50 ms.
        assertEquals(1 + 0.8 * (Math.exp(100 / 75.0 / 3) - 1), accel.tick(150), 1e-9);
        // Too close to count, and does not move the streak's last tick.
        assertEquals(1.0, accel.tick(154));
        assertEquals(1 + 0.8 * (Math.exp(100 / (200 / 3.0) / 3) - 1), accel.tick(200), 1e-9);
        // Only the last three intervals count: 50, 50, 50.
        assertEquals(1 + 0.8 * (Math.exp(2.0 / 3) - 1), accel.tick(250), 1e-9);
        assertEquals(1.0, accel.tick(401));
        for (long now = 411; now < 500; now += 10) {
            accel.tick(now);
        }
        assertEquals(6.0, accel.tick(505));
        accel.reset();
        assertEquals(1.0, accel.tick(515));

        ScrollAcceleration custom = new ScrollAcceleration.MacOSScrollAccel(1, 1, 2);
        custom.tick(0);
        assertEquals(2.0, custom.tick(10));
    }

    // ---- key bindings -----------------------------------------------------------------------------------------------

    private enum Action { UNDO, REDO, SUBMIT, NEWLINE, HELP }

    private static KeyEvent key(String shortcut) {
        return KeyEvent.fromShortcut(shortcut);
    }

    @Test
    void keyBindingsParseShortcuts() {
        assertEquals(new KeyBinding<>("z", true, true, false, false, Action.REDO),
                KeyBinding.of("Ctrl+shift+z", Action.REDO));
        assertEquals(KeyBinding.of("left", false, false, true, true, Action.UNDO),
                KeyBinding.of("option+cmd+left", Action.UNDO));
        assertEquals("+", KeyBinding.of("+", Action.UNDO).name());
        assertEquals("ctrl++", KeyBinding.of("ctrl++", Action.UNDO).shortcut());
        assertEquals("shift+a", KeyBinding.of("A", Action.UNDO).shortcut());
        assertEquals("space", KeyBinding.of(" ", Action.UNDO).name());
        assertTrue(KeyBinding.unbind("ctrl+z").isUnbind());
        for (String bad : List.of("", "ctrl+", "ctlr+z", "++", "ctrl+++")) {
            assertThrows(IllegalArgumentException.class, () -> KeyBinding.of(bad, Action.UNDO), bad);
        }
    }

    @Test
    void keyBindingTablesMergeUnbindAndMatch() {
        List<KeyBinding<Action>> defaults = List.of(
                KeyBinding.of("ctrl+z", Action.UNDO),
                KeyBinding.of("ctrl+shift+z", Action.REDO),
                KeyBinding.of("return", Action.NEWLINE),
                KeyBinding.of("alt+return", Action.SUBMIT),
                KeyBinding.of("?", Action.HELP));
        KeyBinding.Table<Action> table = KeyBinding.Table.merge(defaults, List.of());
        assertEquals(defaults, table.bindings());
        assertEquals(Optional.of(Action.UNDO), table.match(key("ctrl+z")));
        assertEquals(Optional.of(Action.REDO), table.match(key("ctrl+shift+z")));
        assertEquals(Optional.of(Action.REDO),
                table.match(KeyEvent.character('z', Modifiers.CTRL.or(Modifiers.SHIFT, Modifiers.CAPS_LOCK))));
        assertEquals(Optional.empty(), table.match(key("ctrl+alt+z")));
        assertEquals(Optional.empty(), table.match(key("ctrl+z").withKind(KeyEventKind.RELEASE)));
        assertEquals(Optional.of(Action.UNDO), table.match(key("ctrl+z").withKind(KeyEventKind.REPEAT)));
        assertEquals(Optional.of(Action.SUBMIT),
                table.match(KeyEvent.press(KeyCode.Special.ENTER, Modifiers.META)));
        assertEquals(Optional.of(Action.HELP), table.match(KeyEvent.character('?', Modifiers.SHIFT)));

        KeyBinding.Table<Action> custom = KeyBinding.Table.merge(defaults, List.of(
                KeyBinding.of("enter", Action.SUBMIT),
                KeyBinding.unbind("ctrl+z"),
                KeyBinding.of("shift+tab", Action.HELP)));
        assertEquals(Optional.of(Action.SUBMIT), custom.match(key("return")));
        assertEquals(Optional.empty(), custom.match(key("ctrl+z")));
        assertEquals(Optional.of(Action.HELP), custom.match(KeyEvent.press(KeyCode.Special.BACK_TAB)));
        assertFalse(custom.bindings().stream().anyMatch(binding -> binding.name().equals("z") && !binding.shift()));

        assertEquals(Optional.empty(),
                KeyBinding.Table.merge(defaults, List.of(KeyBinding.unbind("enter"))).match(key("return")));
        assertEquals(Optional.of(Action.NEWLINE),
                KeyBinding.Table.merge(defaults, List.of(KeyBinding.unbind("enter")), KeyAliasMap.EMPTY)
                        .match(key("return")));
        // Last binding wins within one layer, and kpenter resolves transitively to return.
        KeyBinding.Table<Action> sameLayer = KeyBinding.Table.merge(
                List.of(KeyBinding.of("enter", Action.SUBMIT), KeyBinding.unbind("return")), List.of());
        assertEquals(Optional.empty(), sameLayer.match(key("return")));
        assertTrue(sameLayer.bindings().isEmpty());
        KeyBinding.Table<Action> kpEnter = KeyBinding.Table.merge(
                List.of(KeyBinding.of("kpenter", Action.SUBMIT)), List.of());
        assertEquals(Optional.of(Action.SUBMIT), kpEnter.match(key("return")));
    }

    @Test
    void keyAliasesAddToTheDefaults() {
        assertEquals("return", KeyAliasMap.DEFAULT.resolve("enter"));
        assertEquals("escape", KeyAliasMap.DEFAULT.resolve("esc"));
        assertEquals("enter", KeyAliasMap.DEFAULT.resolve("kpenter"));
        assertEquals("q", KeyAliasMap.DEFAULT.resolve("q"));
        KeyAliasMap aliases = KeyAliasMap.withDefaults(Map.of("del", "delete", "esc", "q"));
        assertEquals("q", aliases.resolve("esc"));
        assertEquals("return", aliases.resolve("enter"));
        assertEquals(Optional.of(Action.UNDO), KeyBinding.Table.merge(List.of(KeyBinding.of("del", Action.UNDO)),
                List.of(), aliases).match(key("delete")));
    }

    // ---- ExtmarksController -----------------------------------------------------------------------------------------

    private static void withBuffer(String text, Consumer<EditBuffer> test) {
        try (TestApp app = TestApp.create(20, 5);
                EditBuffer buffer = EditBuffer.create(app.app().context(), WidthMethod.UNICODE)) {
            buffer.setText(text);
            test.accept(buffer);
        }
    }

    private static String range(ExtmarksController marks, int id) {
        Extmark mark = marks.get(id);
        return mark == null ? null : mark.start() + ".." + mark.end();
    }

    /** The highlights of a line as {@code start..end#style}. */
    private static List<String> highlights(EditBuffer buffer, int line) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtEditHighlight.allocateArray(arena, 16);
            MemorySegment count = arena.allocate(ValueLayout.JAVA_INT);
            OpenTuiException.check("ot_edit_buffer_get_highlights", OpenTuiSymbols.ot_edit_buffer_get_highlights(
                    buffer.context().raw(), buffer.rawHandle(), line, raw, 16, count));
            List<String> found = new ArrayList<>();
            for (int i = 0; i < count.get(ValueLayout.JAVA_INT, 0); i++) {
                MemorySegment highlight = OtEditHighlight.slice(raw, i);
                found.add(OtEditHighlight.start(highlight) + ".." + OtEditHighlight.end(highlight) + "#"
                        + OtEditHighlight.styleId(highlight));
            }
            return found;
        }
    }

    @Test
    void extmarksAreCreatedQueriedAndDeleted() {
        withBuffer("Hello World", buffer -> {
            ExtmarksController marks = new ExtmarksController(buffer);
            int mention = marks.registerType("mention");
            assertEquals(mention, marks.registerType("mention"));
            assertEquals(mention, marks.getTypeId("mention"));
            assertEquals("mention", marks.getTypeName(mention));
            assertNull(marks.getTypeId("other"));

            int second = marks.create(Options.range(6, 11).virtual(true).typeId(mention).data("w").metadata(7));
            int first = marks.create(0, 7);
            assertEquals(1, second);
            assertEquals(new Extmark(1, 6, 11, true, 0, 0, mention, "w"), marks.get(second));
            assertEquals(7, marks.getMetadataFor(second));
            assertNull(marks.getMetadataFor(first));
            assertEquals(List.of(marks.get(first), marks.get(second)), marks.getAll());
            assertEquals(List.of(marks.get(second)), marks.getVirtual());
            assertEquals(List.of(marks.get(second)), marks.getAllForTypeId(mention));
            assertEquals(2, marks.getAtOffset(6).size());
            assertEquals(List.of(), marks.getAtOffset(11));

            assertEquals(0, marks.create(5, 4));
            assertEquals(0, marks.create(-1, 4));
            assertThrows(IllegalArgumentException.class,
                    () -> marks.create(Options.range(0, 1).styleId(1).priority(256)));
            assertTrue(marks.delete(first));
            assertFalse(marks.delete(first));
            assertNull(marks.get(first));
            marks.clear();
            assertEquals(3, marks.create(0, 1));
            marks.destroy();
            assertEquals(List.of(), marks.getAll());
            assertThrows(IllegalStateException.class, () -> marks.create(0, 1));
        });
    }

    @Test
    void extmarksMoveWithEdits() {
        withBuffer("0123456789", buffer -> {
            ExtmarksController marks = new ExtmarksController(buffer);
            int plain = marks.create(4, 8);
            int virtual = marks.create(Options.range(4, 8).virtual(true));
            marks.adjustForInsert(4, 2);
            assertEquals("6..10", range(marks, plain));
            assertEquals("6..10", range(marks, virtual));
            marks.adjustForInsert(10, 3);
            assertEquals("6..10", range(marks, plain));
            marks.adjustForDelete(0, 6);
            assertEquals("0..4", range(marks, virtual));
            marks.adjustForInsert(2, 1);
            assertEquals("0..5", range(marks, plain));
            assertNull(marks.get(virtual));

            int cut = marks.create(Options.range(3, 9).virtual(true));
            marks.adjustForDelete(4, 2);
            assertEquals("0..4", range(marks, plain));
            assertNull(marks.get(cut));
            int shifted = marks.create(5, 9);
            marks.adjustForDelete(3, 4);
            assertEquals("0..3", range(marks, plain));
            assertEquals("3..5", range(marks, shifted));
            marks.adjustForDelete(3, 2);
            assertNull(marks.get(shifted));
            assertThrows(IllegalArgumentException.class, () -> marks.adjustForInsert(-1, 2));
        });
    }

    @Test
    void cursorStepsOverVirtualExtmarks() {
        withBuffer("abcdefgh", buffer -> {
            ExtmarksController marks = new ExtmarksController(buffer);
            marks.create(0, 8);
            int chip = marks.create(Options.range(3, 6).virtual(true));
            assertEquals(2, marks.resolveCursorOffset(1, 2));
            // Moving onto the mark steps over it at once, as native Right does.
            assertEquals(6, marks.resolveCursorOffset(2, 3));
            assertEquals(6, marks.resolveCursorOffset(3, 4));
            assertEquals(6, marks.resolveCursorOffset(0, 5));
            assertEquals(2, marks.resolveCursorOffset(6, 5));
            assertEquals(1, marks.resolveCursorOffset(2, 1));
            assertEquals(3, marks.resolveCursorOffset(4, 4));
            assertEquals(6, marks.resolveCursorOffset(5, 5));

            assertEquals(chip, marks.virtualToDelete(6, false).id());
            assertEquals(chip, marks.virtualToDelete(3, true).id());
            assertNull(marks.virtualToDelete(3, false));
            assertNull(marks.virtualToDelete(6, true));
            assertNull(marks.virtualToDelete(0, false));

            // Marks that touch are separate steps; marks that overlap are one.
            marks.clear();
            marks.create(Options.range(2, 4).virtual(true));
            marks.create(Options.range(4, 6).virtual(true));
            assertEquals(4, marks.resolveCursorOffset(6, 5));
            marks.clear();
            marks.create(Options.range(2, 5).virtual(true));
            marks.create(Options.range(4, 6).virtual(true));
            assertEquals(1, marks.resolveCursorOffset(6, 5));
            marks.clear();
            marks.create(Options.range(0, 3).virtual(true));
            assertEquals(0, marks.resolveCursorOffset(3, 2));
        });
    }

    @Test
    void extmarksFollowUndoAndRedoOfTheBuffer() {
        withBuffer("ab @file cd", buffer -> {
            ExtmarksController marks = new ExtmarksController(buffer);
            int chip = marks.create(Options.range(3, 8).virtual(true).data("file"));

            Extmark mark = marks.virtualToDelete(8, false);
            marks.saveSnapshot();
            buffer.deleteRange(0, mark.start(), 0, mark.end());
            marks.adjustForDelete(mark.start(), mark.end() - mark.start());
            assertEquals("ab  cd", buffer.getText());
            assertNull(marks.get(chip));

            assertTrue(buffer.undo());
            assertTrue(marks.undo());
            assertEquals("ab @file cd", buffer.getText());
            assertEquals("file", marks.get(chip).data());
            assertTrue(buffer.redo());
            assertTrue(marks.redo());
            assertNull(marks.get(chip));
            assertFalse(marks.redo());

            assertTrue(marks.undo());
            ExtmarksController.Snapshot snapshot = marks.snapshot();
            marks.saveSnapshot();
            marks.clear();
            assertFalse(marks.redo());
            assertEquals(chip + 1, marks.create(0, 1));
            marks.restoreSnapshot(snapshot);
            assertEquals(snapshot.extmarks(), marks.getAll());
            // An id is not used again after its mark went away.
            assertEquals(chip + 2, marks.create(0, 1));
        });
    }

    @Test
    void styledExtmarksHighlightTheBuffer() {
        withBuffer("ab\ncd\nef", buffer -> {
            try (SyntaxStyle styles = SyntaxStyle.create(buffer.context())) {
                int style = styles.register("chip", Color.RED, null, Attributes.NONE);
                buffer.setSyntaxStyle(styles);
                buffer.addHighlight(0, 1, style, 0, 5);
                ExtmarksController marks = new ExtmarksController(buffer);
                String own = "0..1#" + style;

                // Offsets count line breaks: 4 is 'd', and 4..7 is "d\ne".
                int id = marks.create(Options.range(4, 7).styleId(style).priority(3));
                assertEquals(List.of(own), highlights(buffer, 0));
                assertEquals(List.of("1..2#" + style), highlights(buffer, 1));
                assertEquals(List.of("0..1#" + style), highlights(buffer, 2));

                int temporary = marks.create(Options.range(1, 2).styleId(style));
                assertEquals(2, highlights(buffer, 0).size());
                marks.delete(temporary);
                assertEquals(List.of(own), highlights(buffer, 0));
                assertEquals(List.of("1..2#" + style), highlights(buffer, 1));

                buffer.setCursor(0, 0);
                buffer.command(EditCommand.NEW_LINE);
                marks.adjustForInsert(0, 1);
                assertEquals("5..8", range(marks, id));
                assertEquals(List.of("1..2#" + style), highlights(buffer, 2));
                assertEquals(List.of("0..1#" + style), highlights(buffer, 3));

                marks.delete(id);
                assertEquals(List.of(), highlights(buffer, 2));
                assertEquals(List.of(), highlights(buffer, 3));
                buffer.setSyntaxStyle(null);
            }
        });
    }

    // ---- plugins ----------------------------------------------------------------------------------------------------

    private record Host(String name) {}

    private static final Host HOST = new Host("host");

    private record TestPlugin(String id, int order, Map<String, SlotRenderer<Host>> slots, List<String> log)
            implements Plugin<Host> {
        @Override
        public void setup(Host ctx, App app) {
            assertNotNull(app);
            log.add(id + " setup " + ctx.name());
        }

        @Override
        public void dispose() {
            log.add(id + " dispose");
        }
    }

    private static TestPlugin plugin(String id, int order, SlotRenderer<Host> bar) {
        return new TestPlugin(id, order, Map.of("bar", bar), new ArrayList<>());
    }

    private static SlotRenderer<Host> text(App app, String text) {
        return (ctx, props) -> new TextRenderable(app, text).id(text);
    }

    private static List<String> ids(Renderable<?> renderable) {
        return renderable.children().stream().<String>map(Renderable::id).toList();
    }

    @Test
    void registryOrdersPluginsAndRunsTheirLifecycle() {
        TestPlugin b;
        try (TestApp test = TestApp.create(20, 5)) {
            App app = test.app();
            CorePluginRegistry<Host> registry = CorePluginRegistry.of(app, HOST);
            assertSame(registry, CorePluginRegistry.of(app, HOST));
            assertThrows(IllegalStateException.class, () -> CorePluginRegistry.of(app, new Host("other")));

            int[] changes = {0};
            var listener = registry.addChangeListener(() -> changes[0]++);
            TestPlugin a = plugin("a", 10, text(app, "a"));
            b = plugin("b", 0, text(app, "b"));
            Runnable unregisterA = registry.register(a);
            registry.register(b);
            registry.register(plugin("c", 10, text(app, "c")));
            assertEquals(List.of("a setup host"), a.log());
            assertEquals(List.of("b", "a", "c"), registry.pluginIds());
            assertEquals(3, registry.resolve("bar").size());
            assertEquals(List.of(), registry.resolve("other"));
            assertThrows(IllegalArgumentException.class, () -> registry.register(a));
            assertEquals(3, changes[0]);

            assertTrue(registry.updateOrder("c", -1));
            assertFalse(registry.updateOrder("missing", 1));
            assertEquals(List.of("c", "b", "a"), registry.pluginIds());
            registry.batch(() -> {
                unregisterA.run();
                unregisterA.run();
                registry.unregister("b");
            });
            assertEquals(5, changes[0]);
            assertEquals(List.of("a setup host", "a dispose"), a.log());
            assertFalse(registry.unregister("a"));
            assertTrue(registry.removeChangeListener(listener));

            registry.register(b);
            b.log().clear();
        }
        // Closing the app closes its registry.
        assertEquals(List.of("b dispose"), b.log());
    }

    @Test
    void registryReportsPluginErrors() {
        try (TestApp test = TestApp.create(20, 5)) {
            CorePluginRegistry<Host> registry = new CorePluginRegistry<>(test.app(), HOST);
            List<PluginErrorEvent> events = new ArrayList<>();
            registry.addErrorListener(events::add);
            registry.register(new Plugin<>() {
                @Override
                public String id() {
                    return "bad-setup";
                }

                @Override
                public void setup(Host ctx, App app) {
                    throw new IllegalStateException("no");
                }
            }).run();
            assertEquals(List.of(), registry.pluginIds());
            registry.register(new Plugin<>() {
                @Override
                public String id() {
                    return "bad-dispose";
                }

                @Override
                public void dispose() {
                    throw new IllegalStateException("no");
                }
            });
            registry.clear();
            assertEquals(List.of("bad-setup", "bad-dispose"), events.stream().map(PluginErrorEvent::pluginId).toList());
            assertEquals(List.of(PluginErrorPhase.SETUP, PluginErrorPhase.DISPOSE),
                    events.stream().map(PluginErrorEvent::phase).toList());
            assertNull(events.getFirst().slot());
            assertEquals(PluginErrorEvent.SOURCE_REGISTRY, events.getFirst().source());
            assertEquals(events, registry.errors());
            registry.maxErrors(1);
            assertEquals(events.subList(1, 2), registry.errors());
        }
    }

    @Test
    void slotsFollowTheRegistryInEveryMode() {
        try (TestApp test = TestApp.create(20, 5)) {
            App app = test.app();
            CorePluginRegistry<Host> registry = CorePluginRegistry.of(app, HOST);
            int[] fallbacks = {0};
            SlotRenderable<Host> slot = new SlotRenderable<>(registry, "bar",
                    SlotRenderable.Options.<Host>defaults().fallback(() -> {
                        fallbacks[0]++;
                        return new TextRenderable(app, "none").id("none");
                    }));
            test.root().add(slot);
            assertEquals(List.of("none"), ids(slot));
            assertEquals("none", test.row(0).stripTrailing());

            registry.register(plugin("b", 1, text(app, "b")));
            Runnable unregisterA = registry.register(plugin("a", 0, text(app, "a")));
            assertEquals(List.of("none", "a", "b"), ids(slot));
            assertEquals("a", test.row(1).stripTrailing());
            Renderable<?> a = slot.children().get(1);

            slot.mode(SlotMode.REPLACE);
            assertEquals(List.of("a", "b"), ids(slot));
            assertSame(a, slot.children().getFirst());
            registry.updateOrder("b", -1);
            assertEquals(List.of("b", "a"), ids(slot));
            assertSame(a, slot.children().getLast());

            slot.mode(SlotMode.SINGLE_WINNER);
            assertEquals(List.of("b"), ids(slot));
            assertTrue(a.isDestroyed());
            registry.updateOrder("b", 5);
            assertEquals(List.of("a"), ids(slot));
            unregisterA.run();
            assertEquals(List.of("b"), ids(slot));
            registry.clear();
            assertEquals(List.of("none"), ids(slot));
            assertEquals(1, fallbacks[0]);

            Renderable<?> fallback = slot.children().getFirst();
            slot.destroy();
            assertTrue(fallback.isDestroyed());
            TestPlugin late = plugin("late", 0, (ctx, props) -> {
                throw new AssertionError("a destroyed slot must not render");
            });
            registry.register(late);
            assertEquals(List.of(), registry.errors());
        }
    }

    @Test
    void slotsRenderPluginsAgainOnlyForNewProps() {
        try (TestApp test = TestApp.create(20, 5)) {
            App app = test.app();
            CorePluginRegistry<Host> registry = CorePluginRegistry.of(app, HOST);
            List<Object> seen = new ArrayList<>();
            registry.register(plugin("a", 0, (ctx, props) -> {
                seen.add(props.get("label"));
                return new TextRenderable(app, ctx.name() + props.get("label"));
            }));
            SlotRenderable<Host> slot = new SlotRenderable<>(registry, "bar",
                    SlotRenderable.Options.<Host>defaults().props(Map.of("label", 1)));
            test.root().add(slot);
            slot.refresh();
            registry.updateOrder("a", 3);
            Renderable<?> first = slot.children().getFirst();
            slot.props(Map.of("label", 2));
            assertEquals(List.of(1, 2), seen);
            assertTrue(first.isDestroyed());
            assertEquals("host2", test.row(0).stripTrailing());
        }
    }

    @Test
    void slotsShowPlaceholdersOrTheFallbackForFailedPlugins() {
        try (TestApp test = TestApp.create(20, 5)) {
            App app = test.app();
            CorePluginRegistry<Host> registry = CorePluginRegistry.of(app, HOST);
            BoxRenderable elsewhere = new BoxRenderable(app);
            TextRenderable attached = new TextRenderable(app, "x");
            elsewhere.add(attached);
            registry.register(plugin("throws", 0, (ctx, props) -> {
                throw new IllegalStateException("boom");
            }));
            registry.register(plugin("null", 1, (ctx, props) -> null));
            registry.register(plugin("attached", 2, (ctx, props) -> attached));

            SlotRenderable<Host> plain = new SlotRenderable<>(registry, "bar", SlotRenderable.Options.<Host>defaults()
                    .mode(SlotMode.REPLACE).fallback(new TextRenderable(app, "none").id("none")));
            assertEquals(List.of("none"), ids(plain));
            assertEquals(List.of("throws", "null", "attached"),
                    registry.errors().stream().map(PluginErrorEvent::pluginId).toList());
            PluginErrorEvent error = registry.errors().getFirst();
            assertEquals("bar", error.slot());
            assertEquals(PluginErrorPhase.RENDER, error.phase());
            assertEquals("boom", error.error().getMessage());
            assertFalse(attached.isDestroyed());
            plain.refresh();
            assertEquals(3, registry.errors().size());
            plain.destroy();
            registry.clearErrors();

            SlotRenderable<Host> slot = new SlotRenderable<>(registry, "bar", SlotRenderable.Options.<Host>defaults()
                    .mode(SlotMode.REPLACE).errorPlaceholder((event, ctx) -> {
                        if (event.pluginId().equals("null")) {
                            throw new IllegalStateException("placeholder");
                        }
                        return new TextRenderable(app, "!").id("!" + event.pluginId());
                    }));
            assertEquals(List.of("!throws", "!attached"), ids(slot));
            assertEquals(1, registry.errors().stream()
                    .filter(event -> event.phase() == PluginErrorPhase.ERROR_PLACEHOLDER).count());
        }
    }

    @Test
    void managedSlotContentIsDetachedButNotDestroyed() {
        try (TestApp test = TestApp.create(20, 5)) {
            App app = test.app();
            CorePluginRegistry<Host> registry = CorePluginRegistry.of(app, HOST);
            TextRenderable kept = new TextRenderable(app, "kept").id("kept");
            List<String> log = new ArrayList<>();
            SlotRenderer<Host> managed = new SlotRenderer<>() {
                @Override
                public Renderable<?> render(Host ctx, Map<String, Object> props) {
                    log.add("render");
                    return kept;
                }

                @Override
                public boolean isManaged() {
                    return true;
                }

                @Override
                public void onActivate(Host ctx) {
                    log.add("activate");
                }

                @Override
                public void onDeactivate(Host ctx) {
                    log.add("deactivate");
                }

                @Override
                public void onDispose(Host ctx) {
                    log.add("dispose");
                }
            };
            registry.register(plugin("m", 0, managed));
            registry.register(plugin("other", 1, text(app, "other")));
            SlotRenderable<Host> slot = new SlotRenderable<>(registry, "bar",
                    SlotRenderable.Options.<Host>defaults().mode(SlotMode.SINGLE_WINNER));
            assertEquals(List.of("kept"), ids(slot));
            registry.updateOrder("m", 2);
            assertEquals(List.of("other"), ids(slot));
            assertNull(kept.parent());
            registry.updateOrder("m", 0);
            assertEquals(List.of("kept"), ids(slot));
            assertEquals(List.of("render", "activate", "deactivate", "render", "activate"), log);

            slot.destroy();
            assertFalse(kept.isDestroyed());
            assertNull(kept.parent());
            assertEquals(List.of("deactivate", "dispose"), log.subList(5, 7));
        }
    }

    @Test
    void registryChangesDuringARenderAreAppliedAfterIt() {
        try (TestApp test = TestApp.create(20, 5)) {
            App app = test.app();
            CorePluginRegistry<Host> registry = CorePluginRegistry.of(app, HOST);
            registry.register(plugin("a", 0, (ctx, props) -> {
                registry.register(plugin("nested", 1, text(app, "nested")));
                return new TextRenderable(app, "a").id("a");
            }));
            SlotRenderable<Host> slot = new SlotRenderable<>(registry, "bar");
            assertEquals(List.of("a", "nested"), ids(slot));
            assertEquals(Arrays.asList("a", "nested"), registry.pluginIds());
        }
    }
}
