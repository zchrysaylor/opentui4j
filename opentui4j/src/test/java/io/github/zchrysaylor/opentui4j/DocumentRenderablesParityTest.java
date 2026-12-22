package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Cell;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownBlock;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.BuiltinSyntaxHighlighter;
import io.github.zchrysaylor.opentui4j.renderable.CodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable.DiffGutterOptions;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable.DiffView;
import io.github.zchrysaylor.opentui4j.renderable.LineInfo;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable.LineColorConfig;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable.LineSign;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable.MarkdownTableOptions;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable.TableStyle;
import io.github.zchrysaylor.opentui4j.renderable.SyntaxHighlighter.Highlight;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable.ColumnFitter;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable.ColumnWidthMode;
import io.github.zchrysaylor.opentui4j.renderable.TreeSitterClient;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DocumentRenderablesParityTest {
    private static final Color RED = Color.rgb(200, 10, 10);
    private static final Color GREEN = Color.rgb(10, 200, 10);
    private static final Color BLUE = Color.rgb(10, 10, 200);
    private static final Color GUTTER = Color.rgb(60, 0, 0);
    private static final Color CONTENT = Color.rgb(0, 0, 70);

    private static String row(Capture capture, int y) {
        return capture.row(y).stripTrailing();
    }

    private static void assertRgb(Color expected, Color actual) {
        assertNotNull(actual, "color");
        assertEquals(expected.rgbValue(), actual.rgbValue(), () -> "expected " + expected + " but was " + actual);
    }

    private static Color keywordColor(TestApp t) {
        return BuiltinSyntaxHighlighter.defaultStyles(t.app().theme().mode()).get("keyword").fg();
    }

    private static Color stringColor(TestApp t) {
        return BuiltinSyntaxHighlighter.defaultStyles(t.app().theme().mode()).get("string").fg();
    }

    /** A client whose replies the test completes by hand. */
    private static final class ManualClient implements TreeSitterClient {
        final List<CompletableFuture<List<Highlight>>> requests = new ArrayList<>();
        final List<String> contents = new ArrayList<>();

        @Override
        public CompletableFuture<List<Highlight>> highlightOnce(String content, String filetype) {
            CompletableFuture<List<Highlight>> future = new CompletableFuture<>();
            requests.add(future);
            contents.add(content);
            return future;
        }
    }

    // ---- LineNumberRenderable ---------------------------------------------------------------------------------------

    @Nested
    class LineNumbers {
        @Test
        void wrappedCodeRowsShowTheirNumberOnTheFirstRowOnly() {
            try (TestApp t = TestApp.create(20, 8)) {
                CodeRenderable code = new CodeRenderable(t.app(), "one\nalpha beta gamma delta\nthree", "")
                        .wrapMode(WrapMode.WORD);
                LineNumberRenderable lines = new LineNumberRenderable(t.app(), code);
                t.root().add(lines);
                Capture capture = t.render();
                assertEquals(" 1 one", row(capture, 0));
                assertEquals(" 2 alpha beta gamma", row(capture, 1));
                assertEquals("   delta", row(capture, 2));
                assertEquals(" 3 three", row(capture, 3));
                assertEquals(3, lines.gutterWidth());
                assertSame(code, lines.target());
            }
        }

        @Test
        void wrapsTextRenderablesToo() {
            try (TestApp t = TestApp.create(16, 6)) {
                TextRenderable text = new TextRenderable(t.app(), "first line wraps here\nsecond");
                LineNumberRenderable lines = new LineNumberRenderable(t.app(), text);
                t.root().add(lines);
                Capture capture = t.render();
                assertEquals(" 1 first line", row(capture, 0));
                assertEquals("   wraps here", row(capture, 1));
                assertEquals(" 2 second", row(capture, 2));
            }
        }

        @Test
        void signsSitBeforeAndAfterTheNumberInTheirColors() {
            try (TestApp t = TestApp.create(20, 4)) {
                CodeRenderable code = new CodeRenderable(t.app(), "a\nb\nc", "");
                LineNumberRenderable lines = new LineNumberRenderable(t.app(), code)
                        .setLineSign(1, LineSign.of("!", RED, "+", GREEN))
                        .setLineSign(2, LineSign.before(">>", null));
                t.root().add(lines);
                Capture capture = t.render();
                // Before column 2 wide, number column 3 wide, after column 1 wide.
                assertEquals(6, lines.gutterWidth());
                assertEquals("   1  a", row(capture, 0));
                assertEquals(" ! 2+ b", row(capture, 1));
                assertEquals(">> 3  c", row(capture, 2));
                Cell before = capture.cell(1, 1);
                assertEquals("!", before.symbol());
                assertRgb(RED, before.fg());
                Cell after = capture.cell(4, 1);
                assertEquals("+", after.symbol());
                assertRgb(GREEN, after.fg());
                assertRgb(lines.fg(), capture.cell(0, 2).fg());
            }
        }

        @Test
        void gutterAndContentColorsPaintBehindTheirRows() {
            try (TestApp t = TestApp.create(20, 4)) {
                CodeRenderable code = new CodeRenderable(t.app(), "a\nwide wrapped line here\nc", "");
                LineNumberRenderable lines = new LineNumberRenderable(t.app(), code)
                        .setLineColor(1, LineColorConfig.both(GUTTER, CONTENT))
                        .setLineColor(2, RED);
                t.root().add(lines);
                Capture capture = t.render();
                assertRgb(GUTTER, capture.cell(0, 1).bg());
                assertRgb(CONTENT, capture.cell(10, 1).bg());
                // The wrapped continuation row keeps the line's colors.
                assertRgb(GUTTER, capture.cell(0, 2).bg());
                assertRgb(CONTENT, capture.cell(15, 2).bg());
                // A single color darkens by 20% behind the content.
                assertRgb(RED, capture.cell(0, 3).bg());
                assertRgb(RED.darken(0.2f), capture.cell(8, 3).bg());
                assertTrue(capture.cell(8, 0).bg().isTransparent());
                assertEquals(Map.of(1, CONTENT, 2, RED.darken(0.2f)), lines.contentLineColors());
                lines.clearAllLineColors();
                assertTrue(t.render().cell(0, 1).bg().isTransparent());
            }
        }

        @Test
        void hiddenAndRemappedNumbersAndOffset() {
            try (TestApp t = TestApp.create(20, 4)) {
                CodeRenderable code = new CodeRenderable(t.app(), "a\nb\nc\nd", "");
                LineNumberRenderable lines = new LineNumberRenderable(t.app(), code).lineNumberOffset(9);
                t.root().add(lines);
                Capture capture = t.render();
                assertEquals(" 10 a", row(capture, 0));
                lines.hideLineNumber(1).setLineNumber(2, 500).lineNumbers(Map.of(2, 500, 3, 7));
                capture = t.render();
                assertEquals("  10 a", row(capture, 0));
                assertEquals("     b", row(capture, 1));
                assertEquals(" 500 c", row(capture, 2));
                assertEquals("   7 d", row(capture, 3));
                lines.hideLineNumbers(Set.of()).showLineNumbers(false);
                capture = t.render();
                assertEquals("a", row(capture, 0));
            }
        }

        @Test
        void followsTheTargetsScrolling() {
            try (TestApp t = TestApp.create(20, 6)) {
                CodeRenderable code = new CodeRenderable(t.app(), "l1\nl2\nl3\nl4\nl5\nl6", "");
                LineNumberRenderable lines = new LineNumberRenderable(t.app(), code).height(3);
                t.root().add(lines);
                t.render();
                code.scrollY(2);
                Capture capture = t.render();
                assertEquals(" 3 l3", row(capture, 0));
                assertEquals(" 5 l5", row(capture, 2));
                assertEquals(2, code.scrollY());
            }
        }

        @Test
        void acceptsOneLineInfoProviderAsItsTarget() {
            try (TestApp t = TestApp.create(20, 4)) {
                LineNumberRenderable lines = new LineNumberRenderable(t.app());
                assertThrows(UnsupportedOperationException.class, () -> lines.add(new BoxRenderable(t.app())));
                TextRenderable text = new TextRenderable(t.app(), "x");
                lines.add(text);
                assertSame(text, lines.target());
                assertThrows(UnsupportedOperationException.class, () -> lines.add(new TextRenderable(t.app())));
                lines.remove(text);
                assertNull(lines.target());
                assertFalse(text.isDestroyed());
                lines.target(text);
                text.destroy();
                t.root().add(lines);
                t.render();
                assertNull(lines.target());
            }
        }
    }

    // ---- TextTableRenderable ----------------------------------------------------------------------------------------

    @Nested
    class TextTables {
        private TextTableRenderable table(TestApp t) {
            return new TextTableRenderable(t.app()).rows(List.of(
                    List.of("Name", "Description"),
                    List.of("a", "the quick brown fox jumps over the lazy dog"),
                    List.of("bb", "short")));
        }

        @Test
        void drawsAGridWithJunctionsAndWrapsCells() {
            try (TestApp t = TestApp.create(30, 12)) {
                TextTableRenderable table = table(t);
                t.root().add(table);
                Capture capture = t.render();
                assertTrue(row(capture, 0).startsWith("┌────┬"));
                assertTrue(row(capture, 0).endsWith("┐"));
                assertTrue(row(capture, 1).startsWith("│Name│Description"));
                assertTrue(row(capture, 2).startsWith("├────┼"));
                assertTrue(row(capture, 2).endsWith("┤"));
                assertTrue(row(capture, 3).startsWith("│a   │the quick brown fox"));
                assertTrue(row(capture, 4).startsWith("│    │"));
                assertEquals(30, table.tableSize()[0]);
                assertEquals('└', row(capture, table.tableSize()[1] - 1).charAt(0));
                assertTrue(row(capture, table.tableSize()[1] - 1).contains("┴"));
                table.borderStyle(BorderStyle.DOUBLE);
                assertTrue(row(t.render(), 0).startsWith("╔════╦"));
            }
        }

        @Test
        void styledCellsKeepTheirSpans() {
            try (TestApp t = TestApp.create(30, 6)) {
                TextTableRenderable table = new TextTableRenderable(t.app()).content(List.of(
                        List.of(new StyledText(List.of(Span.of("hot", Style.of(RED).bold()))),
                                StyledText.of("plain"))));
                t.root().add(table);
                Capture capture = t.render();
                Cell hot = capture.cell(1, 1);
                assertEquals("h", hot.symbol());
                assertRgb(RED, hot.fg());
                assertTrue(hot.attributes().contains(Attributes.BOLD));
                table.cell(0, 1, "changed");
                assertTrue(row(t.render(), 1).contains("changed"));
                assertEquals("changed", table.cellText(0, 1));
            }
        }

        @Test
        void contentAndFullWidthModes() {
            try (TestApp t = TestApp.create(40, 8)) {
                TextTableRenderable table = new TextTableRenderable(t.app())
                        .rows(List.of(List.of("ab", "cd"), List.of("e", "f")));
                t.root().add(table);
                t.render();
                assertEquals(40, table.tableSize()[0]);
                int[] full = table.columnWidths();
                assertEquals(37, full[0] + full[1]);
                table.columnWidthMode(ColumnWidthMode.CONTENT);
                t.render();
                assertEquals(List.of(2, 2), List.of(table.columnWidths()[0], table.columnWidths()[1]));
                assertEquals(7, table.tableSize()[0]);
                table.cellPaddingX(1);
                t.render();
                assertEquals(4, table.columnWidths()[0]);
                assertEquals("│ ab │ cd │", row(t.render(), 1));
            }
        }

        @Test
        void proportionalAndBalancedFittersShrinkDifferently() {
            try (TestApp t = TestApp.create(30, 20)) {
                List<List<String>> rows = List.of(List.of("x".repeat(4), "y".repeat(40), "z".repeat(10)));
                TextTableRenderable table = new TextTableRenderable(t.app()).rows(rows).wrapMode(WrapMode.CHAR);
                t.root().add(table);
                t.render();
                int[] proportional = table.columnWidths();
                assertEquals(26, proportional[0] + proportional[1] + proportional[2]);
                table.columnFitter(ColumnFitter.BALANCED);
                t.render();
                int[] balanced = table.columnWidths();
                assertEquals(26, balanced[0] + balanced[1] + balanced[2]);
                assertEquals(4, balanced[0], "a narrow column keeps its width");
                assertFalse(java.util.Arrays.equals(proportional, balanced));
                assertEquals(ColumnFitter.BALANCED, table.columnFitter());
            }
        }

        @Test
        void borderlessColumnsUseTheGap() {
            try (TestApp t = TestApp.create(30, 6)) {
                TextTableRenderable table = new TextTableRenderable(t.app())
                        .rows(List.of(List.of("a", "b"), List.of("cc", "d")))
                        .columnWidthMode(ColumnWidthMode.CONTENT).border(false).columnGap(2)
                        .columnAlignments(List.of(Alignment.RIGHT));
                t.root().add(table);
                Capture capture = t.render();
                assertEquals(" a  b", row(capture, 0));
                assertEquals("cc  d", row(capture, 1));
                table.outerBorder(true);
                capture = t.render();
                assertEquals("┌─────┐", row(capture, 0));
            }
        }

        @Test
        void selectsOneCellAColumnOrAGrid() {
            try (TestApp t = TestApp.create(40, 12)) {
                TextTableRenderable table = table(t).columnWidthMode(ColumnWidthMode.CONTENT)
                        .wrapMode(WrapMode.NONE);
                t.root().add(table);
                t.render();
                t.mouseDown(6, 3);
                t.mouseDrag(10, 3);
                t.mouseUp(10, 3);
                assertEquals("the q", table.selectedText());

                t.mouseDown(1, 1);
                t.mouseDrag(2, 5);
                t.mouseUp(2, 5);
                assertEquals("Name\na\nbb", table.selectedText());

                t.mouseDown(1, 1);
                t.mouseDrag(8, 3);
                t.mouseUp(8, 3);
                assertEquals("Name\tDescription\na\tthe", table.selectedText());
                assertTrue(table.hasSelection());

                t.render();
                Cell selected = t.render().cell(1, 1);
                assertRgb(t.app().selectionBg(), selected.bg());
                table.selectionBg(BLUE);
                t.mouseDown(1, 1);
                t.mouseDrag(3, 1);
                t.mouseUp(3, 1);
                assertRgb(BLUE, t.render().cell(1, 1).bg());
                table.dispatchClearSelection();
                assertNull(table.selectedText());
            }
        }
    }

    // ---- CodeRenderable ---------------------------------------------------------------------------------------------

    @Nested
    class Code {
        @Test
        void pluggableClientsHighlight() {
            try (TestApp t = TestApp.create(30, 3)) {
                TreeSitterClient client = (content, filetype) -> CompletableFuture.completedFuture(
                        List.of(new Highlight(0, 3, "keyword"), new Highlight(4, 7, "string")));
                CodeRenderable code = new CodeRenderable(t.app(), "abc def ghi", "custom").treeSitterClient(client);
                t.root().add(code);
                Capture capture = t.render();
                assertRgb(keywordColor(t), capture.cell(0, 0).fg());
                assertRgb(stringColor(t), capture.cell(5, 0).fg());
                assertRgb(code.textOptions().fg(), capture.cell(9, 0).fg());
                assertEquals(2, code.highlights().size());
            }
        }

        @Test
        void builtinCoversManyLanguagesAndAliases() {
            BuiltinSyntaxHighlighter builtin = BuiltinSyntaxHighlighter.shared();
            for (String name : List.of("java", "ts", "tsx", "js", "jsx", "py", "rust", "rs", "go", "c", "cpp", "h",
                    "json", "yml", "sh", "zsh", "html", "xml", "css", "sql", "md")) {
                assertTrue(BuiltinSyntaxHighlighter.supports(name), name);
            }
            assertFalse(BuiltinSyntaxHighlighter.supports("cobol"));
            assertEquals(List.of(), builtin.highlightSync("anything", "cobol"));
            assertTrue(groups(builtin, "def f(self): return None  # c", "py")
                    .containsAll(List.of("keyword", "function", "variable", "constant", "comment")));
            assertTrue(groups(builtin, "fn main() { let s: &str = \"x\"; }", "rust")
                    .containsAll(List.of("keyword", "function", "type", "string")));
            assertTrue(groups(builtin, "func main() { x := `raw` }", "go").containsAll(List.of("keyword", "string")));
            assertTrue(groups(builtin, "const a: number = 1; // c", "ts")
                    .containsAll(List.of("keyword", "type", "number", "comment")));
            assertTrue(groups(builtin, "SELECT a FROM t WHERE b = 'x'", "sql").containsAll(List.of("keyword", "string")));
            assertTrue(groups(builtin, ".a { color: #fff; }", "css").containsAll(List.of("tag", "property", "number")));
            assertTrue(groups(builtin, "# T\n**b** `c`", "markdown")
                    .containsAll(List.of("markup.heading", "markup.strong", "markup.raw", "conceal")));
            // No pathological backtracking on unterminated literals.
            assertNotNull(builtin.highlightSync("\"" + "a\\\"".repeat(20_000), "java"));
        }

        private static Set<String> groups(BuiltinSyntaxHighlighter builtin, String source, String language) {
            return builtin.highlightSync(source, language).stream().map(Highlight::group).collect(Collectors.toSet());
        }

        @Test
        void sharedStylesAreNotClosedAndRestyleInPlace() {
            try (TestApp t = TestApp.create(30, 3)) {
                SyntaxStyle shared = SyntaxStyle.create(t.app().context());
                shared.register("keyword", RED, null, Attributes.NONE);
                CodeRenderable code = new CodeRenderable(t.app(), "int x;", "java").syntaxStyle(shared);
                t.root().add(code);
                assertRgb(RED, t.render().cell(0, 0).fg());
                shared.register("keyword", GREEN, null, Attributes.NONE);
                assertRgb(GREEN, t.render().cell(0, 0).fg());
                code.destroy();
                assertFalse(shared.isClosed());
                shared.close();
            }
        }

        @Test
        void onHighlightAndOnChunksTransform() {
            try (TestApp t = TestApp.create(30, 3)) {
                CodeRenderable code = new CodeRenderable(t.app(), "int x = 1;", "java")
                        .onHighlight((highlights, context) -> {
                            assertEquals("java", context.filetype());
                            List<Highlight> out = new ArrayList<>(highlights);
                            out.add(new Highlight(4, 5, "string"));
                            return out;
                        });
                t.root().add(code);
                Capture capture = t.render();
                assertRgb(stringColor(t), capture.cell(4, 0).fg());
                code.onChunks((spans, context) -> {
                    List<Span> out = new ArrayList<>();
                    for (Span span : spans) {
                        out.add(span.text().equals("int") ? span.fg(BLUE) : span);
                    }
                    return out;
                });
                capture = t.render();
                assertRgb(BLUE, capture.cell(0, 0).fg());
                assertRgb(stringColor(t), capture.cell(4, 0).fg());
            }
        }

        @Test
        void streamingKeepsShownStylesWhileTheNextHighlightRuns() {
            try (TestApp t = TestApp.create(30, 3)) {
                ManualClient client = new ManualClient();
                CodeRenderable code = new CodeRenderable(t.app()).treeSitterClient(client).filetype("x")
                        .streaming(true).content("abc");
                t.root().add(code);
                t.render();
                assertTrue(code.isHighlighting());
                client.requests.get(0).complete(List.of(new Highlight(0, 3, "keyword")));
                assertRgb(keywordColor(t), t.render().cell(0, 0).fg());
                code.content("abc def");
                Capture capture = t.render();
                assertEquals("abc def", row(capture, 0));
                assertRgb(keywordColor(t), capture.cell(0, 0).fg());
                assertEquals(2, client.requests.size());
                client.requests.get(1).complete(List.of(new Highlight(0, 3, "keyword"), new Highlight(4, 7, "string")));
                capture = t.render();
                assertRgb(stringColor(t), capture.cell(4, 0).fg());
                assertFalse(code.isHighlighting());
            }
        }

        @Test
        void staleRepliesAreDroppedAndUnstyledTextCanBeHidden() {
            try (TestApp t = TestApp.create(30, 3)) {
                ManualClient client = new ManualClient();
                CodeRenderable code = new CodeRenderable(t.app()).treeSitterClient(client).filetype("x")
                        .drawUnstyledText(false).content("first");
                t.root().add(code);
                assertEquals("", row(t.render(), 0));
                code.content("second");
                client.requests.get(0).complete(List.of(new Highlight(0, 5, "keyword")));
                Capture capture = t.render();
                assertEquals("", row(capture, 0), "a stale reply does not show");
                assertEquals("second", client.contents.get(1));
                client.requests.get(1).complete(List.of());
                assertEquals("second", row(t.render(), 0));
            }
        }

        @Test
        void concealHidesMarkersAndMapsLines() {
            try (TestApp t = TestApp.create(30, 6)) {
                CodeRenderable code = new CodeRenderable(t.app(), "# Title\n```java\nint y;\n```\n**b**", "md");
                t.root().add(code);
                Capture capture = t.render();
                assertEquals("Title", row(capture, 0));
                assertEquals("int y;", row(capture, 1));
                assertEquals("b", row(capture, 2));
                LineInfo info = code.lineInfo();
                assertEquals(List.of(0, 2, 4), java.util.Arrays.stream(info.lineSources()).boxed().toList());
                code.conceal(false);
                assertEquals("# Title", row(t.render(), 0));
                assertEquals(5, code.lineCount());
            }
        }

        @Test
        void selectsWithTheAppSelectionColors() {
            try (TestApp t = TestApp.create(30, 3)) {
                CodeRenderable code = new CodeRenderable(t.app(), "hello world", "");
                t.root().add(code);
                t.render();
                t.mouseDown(0, 0);
                t.mouseDrag(4, 0);
                t.mouseUp(4, 0);
                assertEquals("hello", code.selectedText());
                assertRgb(t.app().selectionBg(), t.render().cell(1, 0).bg());
            }
        }
    }

    // ---- DiffRenderable ---------------------------------------------------------------------------------------------

    @Nested
    class Diffs {
        private static final String DIFF = "--- a/x.java\n+++ b/x.java\n@@ -1,3 +1,3 @@\n int a = 1;\n-int b = 2;\n"
                + "+int b = 3;\n int c;\n";

        @Test
        void unifiedViewShowsSignsNumbersAndHighlighting() {
            try (TestApp t = TestApp.create(40, 6)) {
                DiffRenderable diff = new DiffRenderable(t.app()).filetype("java").diff(DIFF);
                t.root().add(diff);
                Capture capture = t.render();
                assertEquals(" 1   int a = 1;", row(capture, 0));
                assertEquals(" 2 - int b = 2;", row(capture, 1));
                assertEquals(" 2 + int b = 3;", row(capture, 2));
                assertEquals(" 3   int c;", row(capture, 3));
                assertEquals(1, diff.added());
                assertEquals(1, diff.removed());
                assertEquals(List.of(0), diff.hunkStartLines());
                assertRgb(keywordColor(t), capture.cell(5, 0).fg());
                assertRgb(Color.hex(0xef4444), capture.cell(3, 1).fg());
                assertRgb(Color.hex(0x22c55e), capture.cell(3, 2).fg());
                assertRgb(Color.hex(0x4d1a1a), capture.cell(20, 1).bg());
                assertRgb(Color.hex(0x1a4d1a), capture.cell(20, 2).bg());
            }
        }

        @Test
        void splitViewPairsChangesAndAlignsWrappedRows() {
            try (TestApp t = TestApp.create(60, 8)) {
                String diffText = "@@ -1,3 +1,3 @@\n a\n-b\n+b and a much longer replacement line that wraps\n c\n";
                DiffRenderable diff = new DiffRenderable(t.app()).diff(diffText).view(DiffView.SPLIT)
                        .wrapMode(WrapMode.WORD);
                t.root().add(diff);
                Capture capture = t.render();
                assertTrue(row(capture, 0).startsWith(" 1   a"));
                assertTrue(row(capture, 0).indexOf(" 1   a", 20) >= 0);
                assertTrue(row(capture, 1).startsWith(" 2 - b"));
                assertTrue(row(capture, 1).contains("2 + b and"));
                int contextRow = -1;
                for (int y = 2; y < 8; y++) {
                    if (row(capture, y).startsWith(" 3   c")) {
                        contextRow = y;
                    }
                }
                assertTrue(contextRow > 2, "the left side pads to the wrapped right side");
                assertTrue(row(capture, contextRow).indexOf("3   c", 20) >= 0, row(capture, contextRow));
                assertSame(diff, diff.rightSide().parent());
                diff.view(DiffView.UNIFIED);
                t.render();
                assertNull(diff.rightSide().parent());
            }
        }

        @Test
        void compareComputesTheLineDiff() {
            try (TestApp t = TestApp.create(40, 6)) {
                DiffRenderable diff = new DiffRenderable(t.app()).compare("a\nb\nc\n", "a\nB\nc\nd\n");
                t.root().add(diff);
                Capture capture = t.render();
                assertEquals(2, diff.added());
                assertEquals(1, diff.removed());
                assertEquals(" 1   a", row(capture, 0));
                assertEquals(" 2 - b", row(capture, 1));
                assertEquals(" 2 + B", row(capture, 2));
                assertEquals(" 4 + d", row(capture, 4));
            }
        }

        @Test
        void gutterOptionsAndColors() {
            try (TestApp t = TestApp.create(40, 6)) {
                DiffRenderable diff = new DiffRenderable(t.app()).diff(DIFF)
                        .gutter(new DiffGutterOptions(2, 1, 3))
                        .addedLineNumberBg(GUTTER).addedContentBg(CONTENT).removedBg("#102030")
                        .contextContentBg(BLUE).addedSignColor(RED).lineNumberFg(GREEN);
                t.root().add(diff);
                Capture capture = t.render();
                assertEquals("    1   int a = 1;", row(capture, 0));
                assertRgb(GUTTER, capture.cell(0, 2).bg());
                assertRgb(CONTENT, capture.cell(25, 2).bg());
                assertRgb(Color.hex(0x102030), capture.cell(25, 1).bg());
                assertRgb(BLUE, capture.cell(25, 0).bg());
                assertEquals("+", capture.cell(6, 2).symbol());
                assertRgb(RED, capture.cell(6, 2).fg());
                assertRgb(GREEN, capture.cell(4, 0).fg());
                diff.showLineNumbers(false);
                assertEquals("int a = 1;", row(t.render(), 0));
            }
        }

        @Test
        void selectsCodeAndSyncsSplitScrolling() {
            try (TestApp t = TestApp.create(40, 3)) {
                StringBuilder text = new StringBuilder("@@ -1,6 +1,6 @@\n");
                for (int i = 1; i <= 6; i++) {
                    text.append(' ').append("line").append(i).append('\n');
                }
                DiffRenderable diff = new DiffRenderable(t.app()).diff(text.toString()).height(3)
                        .view(DiffView.SPLIT).syncScroll(true);
                t.root().add(diff);
                t.render();
                diff.leftCode().scrollY(2);
                Capture capture = t.render();
                assertEquals(2, diff.rightCode().scrollY());
                assertTrue(row(capture, 0).startsWith(" 3 line3"), row(capture, 0));
                assertTrue(row(capture, 0).indexOf("3 line3", 20) >= 0, row(capture, 0));
                t.mouseDown(3, 0);
                t.mouseDrag(7, 0);
                t.mouseUp(7, 0);
                assertEquals("line3", t.selectedText());
            }
        }

        @Test
        void malformedDiffsShowAnError() {
            try (TestApp t = TestApp.create(40, 4)) {
                DiffRenderable diff = new DiffRenderable(t.app()).diff("@@ nonsense");
                t.root().add(diff);
                assertEquals("Error parsing diff", row(t.render(), 0));
                diff.diff(DIFF);
                assertEquals(" 1   int a = 1;", row(t.render(), 0));
            }
        }
    }

    // ---- MarkdownRenderable -----------------------------------------------------------------------------------------

    @Nested
    class Markdown {
        private static final String TABLE = "| A | B |\n|---|--:|\n| *x* | 22 |\n";

        @Test
        void tablesRenderAsTextTables() {
            try (TestApp t = TestApp.create(30, 8)) {
                MarkdownRenderable md = new MarkdownRenderable(t.app(), TABLE);
                t.root().add(md);
                Capture capture = t.render();
                assertTrue(row(capture, 0).startsWith("┌"));
                assertTrue(row(capture, 1).startsWith("│A"));
                assertTrue(row(capture, 1).endsWith("B│"), "right-aligned column");
                assertTrue(row(capture, 3).startsWith("│x"));
                assertTrue(capture.cell(1, 3).attributes().contains(Attributes.ITALIC));
                assertTrue(capture.cell(1, 1).attributes().contains(Attributes.BOLD), "header in heading style");
                md.tableOptions(MarkdownTableOptions.DEFAULT.withStyle(TableStyle.COLUMNS));
                capture = t.render();
                assertEquals("A   B", row(capture, 0));
                assertEquals("x  22", row(capture, 1));
                md.tableOptions(MarkdownTableOptions.DEFAULT.withBorderStyle(BorderStyle.ROUNDED).withCellPaddingX(1));
                assertTrue(row(t.render(), 0).startsWith("╭───"));
            }
        }

        @Test
        void renderBlockReplacesOrWrapsTopLevelBlocks() {
            try (TestApp t = TestApp.create(30, 8)) {
                List<String> sources = new ArrayList<>();
                MarkdownRenderable md = new MarkdownRenderable(t.app()).renderBlock((block, context) -> {
                    sources.add(context.source().strip());
                    if (block.kind() == 0) {
                        return new TextRenderable(t.app(), "[" + context.source().strip() + "]");
                    }
                    if (block.kind() == 1) {
                        return new BoxRenderable(t.app()).paddingLeft(2f).add(context.defaultRender());
                    }
                    return null;
                });
                md.content("# Head\n\npara\n\n- item\n");
                t.root().add(md);
                Capture capture = t.render();
                assertEquals("  Head", row(capture, 0));
                assertEquals("[para]", row(capture, 2));
                assertEquals("- item", row(capture, 4));
                assertTrue(sources.contains("para"));
                md.renderBlock(null);
                assertEquals("para", row(t.render(), 2));
            }
        }

        @Test
        void inlineHooksRewriteMatchingBlocks() {
            try (TestApp t = TestApp.create(30, 12)) {
                MarkdownRenderable md = new MarkdownRenderable(t.app(), "see #12 now\n\nplain text\n\n| c |\n|---|\n| #3 |\n")
                        .inlineHook(spans -> {
                            List<Span> out = new ArrayList<>();
                            for (Span span : spans) {
                                out.add(Span.of(span.text().replace("#", "issue "), span.style()));
                            }
                            return out;
                        })
                        .inlineHookFilter(List.of("#"));
                t.root().add(md);
                Capture capture = t.render();
                assertEquals("see issue 12 now", row(capture, 0));
                assertEquals("plain text", row(capture, 2));
                assertTrue(row(capture, 7).contains("issue 3"), row(capture, 7));
            }
        }

        @Test
        void concealAndTaskMarkers() {
            try (TestApp t = TestApp.create(30, 8)) {
                MarkdownRenderable md = new MarkdownRenderable(t.app(), "**bold**\n\n- [ ] todo\n- [x] done\n");
                t.root().add(md);
                Capture capture = t.render();
                assertEquals("bold", row(capture, 0));
                assertTrue(capture.cell(0, 0).attributes().contains(Attributes.BOLD));
                assertEquals("- ☐ todo", row(capture, 2));
                assertEquals("- ☑ done", row(capture, 3));
                md.taskMarkers("[ ]", "[x]");
                assertEquals("- [x] done", row(t.render(), 3));
                md.conceal(false);
                capture = t.render();
                assertEquals("**bold**", row(capture, 0));
                assertEquals("- [ ] todo", row(capture, 2));
                assertFalse(md.conceal());
            }
        }

        @Test
        void streamingAppendsAndFinishes() {
            try (TestApp t = TestApp.create(30, 8)) {
                MarkdownRenderable md = new MarkdownRenderable(t.app()).streaming(true);
                t.root().add(md);
                String full = "# Stream\n\n```py\nprint(1)\n```\n\ntail **b";
                Renderable0 heading = new Renderable0();
                for (int end = 1; end <= full.length(); end += 5) {
                    md.content(full.substring(0, end));
                    t.render();
                    if (heading.value == null && md.blocks().size() > 0 && md.blocks().getFirst().kind() == 1) {
                        heading.value = md.blockRenderable(0);
                    }
                }
                md.content(full);
                Capture capture = t.render();
                assertEquals("Stream", row(capture, 0));
                assertEquals(" print(1)", row(capture, 2));
                assertEquals("tail b", row(capture, 4), "an open emphasis draws as if closed while streaming");
                assertSame(heading.value, md.blockRenderable(0), "unchanged blocks keep their renderables");
                md.streaming(false);
                assertEquals("tail **b", row(t.render(), 4));
                assertEquals(full, md.source());
            }
        }

        @Test
        void mathAndCallerStyles() {
            try (TestApp t = TestApp.create(30, 6)) {
                SyntaxStyle style = SyntaxStyle.create(t.app().context());
                MarkdownRenderable.registerDefaultStyles(style, t.app().theme());
                style.register("markup.strong", RED, null, Attributes.BOLD);
                MarkdownRenderable md = new MarkdownRenderable(t.app(), "**b** $x^2$").syntaxStyle(style);
                t.root().add(md);
                Capture capture = t.render();
                assertRgb(RED, capture.cell(0, 0).fg());
                assertEquals("b $x^2$", row(capture, 0));
                md.math(true);
                assertEquals("b x^2", row(t.render(), 0));
                List<MarkdownBlock> blocks = md.blocks();
                assertEquals(1, blocks.size());
                md.destroy();
                assertFalse(style.isClosed());
                style.close();
            }
        }

        @Test
        void fencedCodeUsesTheClientAndConcealCode() {
            try (TestApp t = TestApp.create(30, 6)) {
                List<String> seen = new ArrayList<>();
                TreeSitterClient client = (content, filetype) -> {
                    seen.add(filetype);
                    return CompletableFuture.completedFuture(List.of(new Highlight(0, 1, "keyword")));
                };
                MarkdownRenderable md = new MarkdownRenderable(t.app()).treeSitterClient(client)
                        .content("```kt\nval x\n```\n");
                t.root().add(md);
                Capture capture = t.render();
                assertEquals(" val x", row(capture, 0));
                assertTrue(seen.contains("kt"));
                assertRgb(keywordColor(t), capture.cell(1, 0).fg());
                assertTrue(md.concealCode());
            }
        }
    }

    @Test
    void lineNumberRendersWhenScrolledInsideScrollBoxAndDiffHandlesRepeatedErrors() {
        try (TestApp t = TestApp.create(30, 4)) {
            StringBuilder src = new StringBuilder();
            for (int i = 1; i <= 10; i++) {
                if (i > 1) src.append('\n');
                src.append("line").append(i);
            }
            CodeRenderable code = new CodeRenderable(t.app(), src.toString(), "");
            LineNumberRenderable lines = new LineNumberRenderable(t.app(), code)
                    .setLineColor(7, CONTENT);
            io.github.zchrysaylor.opentui4j.renderable.ScrollBoxRenderable scroll =
                    new io.github.zchrysaylor.opentui4j.renderable.ScrollBoxRenderable(t.app()).size(30, 4).add(lines);
            t.root().add(scroll);
            t.render();
            scroll.scrollTo(0, 6);
            Capture scrolled = t.render();
            assertEquals("  7 line7", row(scrolled, 0));
            assertEquals("  8 line8", row(scrolled, 1));
            assertRgb(CONTENT.darken(0.2f), scrolled.cell(10, 1).bg());

            // Diff entering error from SPLIT resets width and updates on repeated broken diffs.
            scroll.detach();
            DiffRenderable diff = new DiffRenderable(t.app()).size(30, 4).view(DiffView.SPLIT)
                    .diff("@@ -1,1 +1,1 @@\n-a\n+b\n");
            t.root().add(diff);
            t.render();
            diff.diff("@@ broken1");
            Capture err1 = t.render();
            assertEquals("Error parsing diff", row(err1, 0));
            assertEquals("@@ broken1", row(err1, 1));
            diff.diff("@@ broken2");
            Capture err2 = t.render();
            assertEquals("@@ broken2", row(err2, 1));
        }
    }

    /** A mutable holder. */
    private static final class Renderable0 {
        Object value;
    }
}
